package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.OptIn
import androidx.exifinterface.media.ExifInterface
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "MediaUploadCompressor"
private const val CACHE_CONTROL_IMMUTABLE = "public, max-age=31536000, immutable"

data class CompressedWebpResult(
  val bytes: ByteArray,
  val width: Int,
  val height: Int,
  val contentType: String = "image/webp",
)

data class TranscodedVideoResult(
  val videoFile: File,
  val thumbnailBytes: ByteArray,
  val durationMs: Long,
)

data class UploadedVideoResult(
  val videoUrl: String,
  val thumbnailUrl: String,
)

data class UploadedStoryResult(
  val mediaUrl: String,
  val thumbnailUrl: String,
  val isVideo: Boolean,
)

object MediaUploadCompressor {

  private fun webpFormat(): Bitmap.CompressFormat =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      Bitmap.CompressFormat.WEBP_LOSSY
    } else {
      @Suppress("DEPRECATION")
      Bitmap.CompressFormat.WEBP
    }

  private fun immutableMetadata(contentType: String): StorageMetadata =
    StorageMetadata.Builder()
      .setContentType(contentType)
      .setCacheControl(CACHE_CONTROL_IMMUTABLE)
      .build()

  private fun scaleDownBitmap(src: Bitmap, maxDimension: Int): Bitmap {
    val w = src.width.coerceAtLeast(1)
    val h = src.height.coerceAtLeast(1)
    if (w <= maxDimension && h <= maxDimension) return src
    val ratio = min(maxDimension.toFloat() / w.toFloat(), maxDimension.toFloat() / h.toFloat())
    val targetW = (w * ratio).roundToInt().coerceAtLeast(1)
    val targetH = (h * ratio).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, targetW, targetH, true)
  }

  private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
    val matrix = Matrix()
    when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
      ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
      ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
      ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
      ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
      ExifInterface.ORIENTATION_TRANSPOSE -> {
        matrix.postRotate(90f)
        matrix.preScale(-1f, 1f)
      }
      ExifInterface.ORIENTATION_TRANSVERSE -> {
        matrix.postRotate(270f)
        matrix.preScale(-1f, 1f)
      }
      else -> return bitmap
    }
    return try {
      val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
      if (rotated !== bitmap) bitmap.recycle()
      rotated
    } catch (_: Throwable) {
      bitmap
    }
  }

  /**
   * Decodes an image Uri, honors EXIF orientation, strips all EXIF metadata by re-encoding
   * fresh pixel buffers, downscales to [maxDimension], and encodes as WebP at [quality] (~80–180 KB).
   */
  suspend fun compressImageToWebp(
    context: Context,
    uri: Uri,
    maxDimension: Int = 1280,
    quality: Int = 78,
  ): CompressedWebpResult =
    withContext(Dispatchers.IO) {
      val resolver = context.contentResolver
      val exifOrientation =
        runCatching {
          resolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
              ExifInterface.TAG_ORIENTATION,
              ExifInterface.ORIENTATION_NORMAL,
            )
          } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      val rawMax = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
      var sampleSize = 1
      if (rawMax > maxDimension * 2) {
        while ((rawMax / (sampleSize * 2)) >= maxDimension) {
          sampleSize *= 2
        }
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded =
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: error("Unable to read image from gallery.")

      val oriented = applyExifOrientation(decoded, exifOrientation)
      compressBitmapToWebp(bitmap = oriented, maxDimension = maxDimension, quality = quality, recycleSource = true)
    }

  /**
   * Compresses an in-memory [Bitmap] into a clean, EXIF-free WebP payload capped at [maxDimension].
   */
  fun compressBitmapToWebp(
    bitmap: Bitmap,
    maxDimension: Int = 1280,
    quality: Int = 78,
    recycleSource: Boolean = false,
  ): CompressedWebpResult {
    val scaled = scaleDownBitmap(bitmap, maxDimension.coerceAtLeast(64))
    val out = ByteArrayOutputStream()
    val clampedQuality = quality.coerceIn(40, 95)
    scaled.compress(webpFormat(), clampedQuality, out)
    val outW = scaled.width
    val outH = scaled.height
    if (scaled !== bitmap) {
      scaled.recycle()
    }
    if (recycleSource && !bitmap.isRecycled) {
      bitmap.recycle()
    }
    return CompressedWebpResult(
      bytes = out.toByteArray(),
      width = outW,
      height = outH,
    )
  }

  /**
   * Checks whether [uri] points to a video MIME type using [ContentResolver].
   */
  fun isVideoUri(context: Context, uri: Uri): Boolean {
    val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
    return mime.startsWith("video/")
  }

  /**
   * Uses Android Media3 Transformer (1.11.0) to transcode a user-picked video into a compact
   * 720p H.264/AAC MP4 (~3 Mbps, capped at 60s) inside app cache, and extracts Frame #1 as a ~30 KB WebP thumbnail.
   */
  @OptIn(UnstableApi::class)
  suspend fun transcodeVideoWithMedia3(
    context: Context,
    sourceUri: Uri,
    maxDurationMs: Long = 60_000L,
  ): TranscodedVideoResult {
    val thumbAndDuration =
      withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
          retriever.setDataSource(context, sourceUri)
          val durationMs =
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
              ?.toLongOrNull()
              ?.coerceAtMost(maxDurationMs)
              ?: 0L
          val firstFrame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
          val thumbBytes =
            if (firstFrame != null) {
              compressBitmapToWebp(
                bitmap = firstFrame,
                maxDimension = 720,
                quality = 68,
                recycleSource = true,
              ).bytes
            } else {
              ByteArray(0)
            }
          durationMs to thumbBytes
        } finally {
          runCatching { retriever.release() }
        }
      }

    val cacheDir = File(context.cacheDir, "media_uploads").apply { mkdirs() }
    val outputFile = File(cacheDir, "vid_${UUID.randomUUID()}.mp4")

    return try {
      withContext(Dispatchers.Main) {
        suspendCancellableCoroutine { cont ->
          val mediaItem =
            MediaItem.Builder()
              .setUri(sourceUri)
              .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                  .setStartPositionMs(0L)
                  .setEndPositionMs(maxDurationMs)
                  .build()
              )
              .build()

          val editedMediaItem =
            EditedMediaItem.Builder(mediaItem)
              .setEffects(
                Effects(
                  emptyList(),
                  listOf(Presentation.createForHeight(720)),
                )
              )
              .build()

          val encoderFactory =
            DefaultEncoderFactory.Builder(context)
              .setRequestedVideoEncoderSettings(
                VideoEncoderSettings.Builder()
                  .setBitrate(3_000_000)
                  .build()
              )
              .build()

          val transformer =
            Transformer.Builder(context)
              .setVideoMimeType(MimeTypes.VIDEO_H264)
              .setAudioMimeType(MimeTypes.AUDIO_AAC)
              .setEncoderFactory(encoderFactory)
              .addListener(
                object : Transformer.Listener {
                  override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (cont.isActive) {
                      cont.resume(
                        TranscodedVideoResult(
                          videoFile = outputFile,
                          thumbnailBytes = thumbAndDuration.second,
                          durationMs = if (exportResult.durationMs > 0L) exportResult.durationMs else thumbAndDuration.first,
                        )
                      )
                    }
                  }

                  override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException,
                  ) {
                    runCatching { outputFile.delete() }
                    if (cont.isActive) {
                      cont.resumeWithException(exportException)
                    }
                  }
                }
              )
              .build()

          cont.invokeOnCancellation {
            runCatching { transformer.cancel() }
            runCatching { outputFile.delete() }
          }

          transformer.start(editedMediaItem, outputFile.absolutePath)
        }
      }
    } catch (t: Throwable) {
      runCatching { outputFile.delete() }
      throw t
    }
  }

  private suspend fun putWebpBytes(
    storagePath: String,
    webpBytes: ByteArray,
  ): String =
    withContext(Dispatchers.IO) {
      if (com.example.data.PilotAuthenticityGuard.isAutomatedTestLabEnvironment()) return@withContext ""
      val ref = FirebaseStorage.getInstance().reference.child(storagePath)
      val metadata = immutableMetadata("image/webp")
      ref.putBytes(webpBytes, metadata).await()
      ref.downloadUrl.await().toString()
    }

  private suspend fun putVideoFileResumable(
    storagePath: String,
    videoFile: File,
    onProgress: (Float) -> Unit = {},
  ): String =
    withContext(Dispatchers.IO) {
      if (com.example.data.PilotAuthenticityGuard.isAutomatedTestLabEnvironment()) return@withContext ""
      val ref = FirebaseStorage.getInstance().reference.child(storagePath)
      val metadata = immutableMetadata("video/mp4")
      val task = ref.putFile(Uri.fromFile(videoFile), metadata)
      task.addOnProgressListener { snap ->
        val total = snap.totalByteCount.coerceAtLeast(1L)
        onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f))
      }
      task.await()
      ref.downloadUrl.await().toString()
    }

  suspend fun uploadPostImage(
    context: Context,
    uid: String,
    uri: Uri,
  ): String {
    val compressed = compressImageToWebp(context, uri, maxDimension = 1280, quality = 78)
    val path = "posts/images/$uid/${UUID.randomUUID()}.webp"
    return putWebpBytes(path, compressed.bytes)
  }

  suspend fun uploadPostImageBitmap(
    uid: String,
    bitmap: Bitmap,
  ): String {
    val compressed = withContext(Dispatchers.IO) {
      compressBitmapToWebp(bitmap, maxDimension = 1280, quality = 78, recycleSource = false)
    }
    val path = "posts/images/$uid/${UUID.randomUUID()}.webp"
    return putWebpBytes(path, compressed.bytes)
  }

  suspend fun uploadPostVideo(
    context: Context,
    uid: String,
    sourceUri: Uri,
    onProgress: (Float) -> Unit = {},
  ): UploadedVideoResult {
    val transcoded = transcodeVideoWithMedia3(context, sourceUri, maxDurationMs = 60_000L)
    return try {
      val id = UUID.randomUUID().toString()
      val thumbUrl =
        if (transcoded.thumbnailBytes.isNotEmpty()) {
          putWebpBytes("posts/images/$uid/${id}_thumb.webp", transcoded.thumbnailBytes)
        } else {
          ""
        }
      val videoUrl =
        putVideoFileResumable(
          storagePath = "posts/videos/$uid/$id.mp4",
          videoFile = transcoded.videoFile,
          onProgress = onProgress,
        )
      UploadedVideoResult(videoUrl = videoUrl, thumbnailUrl = thumbUrl)
    } finally {
      val deleted = runCatching { transcoded.videoFile.delete() }.getOrDefault(false)
      Log.d(TAG, "Cleaned up temp video cache (${transcoded.videoFile.name}): $deleted")
    }
  }

  suspend fun uploadStoryMedia(
    context: Context,
    uid: String,
    uri: Uri,
    onProgress: (Float) -> Unit = {},
  ): UploadedStoryResult {
    if (isVideoUri(context, uri)) {
      val transcoded = transcodeVideoWithMedia3(context, uri, maxDurationMs = 60_000L)
      return try {
        val id = UUID.randomUUID().toString()
        val thumbUrl =
          if (transcoded.thumbnailBytes.isNotEmpty()) {
            putWebpBytes("stories/$uid/${id}_thumb.webp", transcoded.thumbnailBytes)
          } else {
            ""
          }
        val videoUrl =
          putVideoFileResumable(
            storagePath = "stories/$uid/$id.mp4",
            videoFile = transcoded.videoFile,
            onProgress = onProgress,
          )
        UploadedStoryResult(mediaUrl = videoUrl, thumbnailUrl = thumbUrl, isVideo = true)
      } finally {
        runCatching { transcoded.videoFile.delete() }
      }
    } else {
      val compressed = compressImageToWebp(context, uri, maxDimension = 1280, quality = 78)
      val imageUrl = putWebpBytes("stories/$uid/${UUID.randomUUID()}.webp", compressed.bytes)
      return UploadedStoryResult(mediaUrl = imageUrl, thumbnailUrl = imageUrl, isVideo = false)
    }
  }

  suspend fun uploadStoryBitmap(
    uid: String,
    bitmap: Bitmap,
  ): UploadedStoryResult {
    val compressed = withContext(Dispatchers.IO) {
      compressBitmapToWebp(bitmap, maxDimension = 1280, quality = 78, recycleSource = false)
    }
    val url = putWebpBytes("stories/$uid/${UUID.randomUUID()}.webp", compressed.bytes)
    return UploadedStoryResult(mediaUrl = url, thumbnailUrl = url, isVideo = false)
  }

  suspend fun uploadDmImage(
    context: Context,
    uid: String,
    uri: Uri,
  ): String {
    val compressed = compressImageToWebp(context, uri, maxDimension = 1280, quality = 78)
    return putWebpBytes("dms/$uid/${UUID.randomUUID()}.webp", compressed.bytes)
  }

  suspend fun uploadDmImageBitmap(
    uid: String,
    bitmap: Bitmap,
  ): String {
    val compressed = withContext(Dispatchers.IO) {
      compressBitmapToWebp(bitmap, maxDimension = 1280, quality = 78, recycleSource = false)
    }
    return putWebpBytes("dms/$uid/${UUID.randomUUID()}.webp", compressed.bytes)
  }

  suspend fun uploadAvatar(
    context: Context,
    uid: String,
    uri: Uri,
  ): String {
    val compressed = compressImageToWebp(context, uri, maxDimension = 256, quality = 78)
    return putWebpBytes("avatars/$uid/${UUID.randomUUID()}.webp", compressed.bytes)
  }
}
