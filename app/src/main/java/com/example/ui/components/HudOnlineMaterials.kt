package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Physical hardware housing materials streamed live from Poly Haven's CC0 PBR API
 * (`https://api.polyhaven.com/files/<assetId>`) and cached locally as tileable BitmapShaders.
 */
enum class HudSurfaceMaterial(
  val primaryAssetId: String,
  val fallbackAssetIds: List<String>,
  val darkGain: Float,
  val contrastBoost: Float,
) {
  /** Carbon-kevlar / dark twill weave for hyper-scooter, moto, F1, and sport TFT housings. */
  CARBON_WEAVE(
    primaryAssetId = "fabric_pattern_07",
    fallbackAssetIds = listOf("denim_fabric", "metal_plate"),
    darkGain = 0.24f,
    contrastBoost = 1.45f,
  ),
  /** Machined CNC aluminum / steel alloy for clamps, bezels, screw collars, and pro clusters. */
  BRUSHED_ALLOY(
    primaryAssetId = "metal_plate",
    fallbackAssetIds = listOf("corrugated_iron", "blue_metal_plate"),
    darkGain = 0.42f,
    contrastBoost = 1.35f,
  ),
  /** Matte bead-blasted dark ABS / powder-coated magnesium chassis for handlebar LCD pods. */
  MATTE_CHASSIS(
    primaryAssetId = "blue_metal_plate",
    fallbackAssetIds = listOf("metal_plate", "concrete_floor_02"),
    darkGain = 0.20f,
    contrastBoost = 1.20f,
  ),
}

object HudOnlineMaterials {
  private val client: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(8, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .build()
  }

  private val memoryBrushes = ConcurrentHashMap<HudSurfaceMaterial, ShaderBrush>()
  private val loadMutex = Mutex()
  @Volatile private var discoveredMetalAssets: List<String>? = null

  suspend fun getOrFetchMaterialBrush(
    context: Context,
    material: HudSurfaceMaterial,
  ): ShaderBrush? {
    memoryBrushes[material]?.let { return it }
    return withContext(Dispatchers.IO) {
      memoryBrushes[material]?.let { return@withContext it }
      loadMutex.withLock {
        memoryBrushes[material]?.let { return@withLock it }
        val cacheDir = File(context.cacheDir, "hud_materials").apply { mkdirs() }
        val cachedFile = File(cacheDir, "${material.name.lowercase()}_512.jpg")
        val rawBitmap =
          if (cachedFile.exists() && cachedFile.length() > 4096L) {
            decodeTileBitmap(cachedFile.readBytes())
          } else {
            val bytes = fetchPolyHavenDiffuseBytes(material)
            if (bytes != null && bytes.size > 4096) {
              runCatching { cachedFile.writeBytes(bytes) }
              decodeTileBitmap(bytes)
            } else {
              null
            }
          } ?: return@withLock null

        val graded = gradeHardwareTile(rawBitmap, material)
        if (graded !== rawBitmap) rawBitmap.recycle()
        val shader = BitmapShader(graded, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        ShaderBrush(shader).also { memoryBrushes[material] = it }
      }
    }
  }

  private fun fetchPolyHavenDiffuseBytes(material: HudSurfaceMaterial): ByteArray? {
    val candidates = LinkedHashSet<String>().apply {
      add(material.primaryAssetId)
      addAll(material.fallbackAssetIds)
      if (material != HudSurfaceMaterial.CARBON_WEAVE) {
        addAll(discoverPolyHavenMetalIds())
      }
    }
    for (assetId in candidates) {
      val jsonBody = getUrlString("https://api.polyhaven.com/files/$assetId") ?: continue
      val root = runCatching { JSONObject(jsonBody) }.getOrNull() ?: continue
      val diffUrl =
        extractResUrl(root.optJSONObject("Diffuse"))
          ?: extractResUrl(root.optJSONObject("diff"))
          ?: extractResUrl(root.optJSONObject("albedo"))
          ?: continue
      val bytes = getUrlBytes(diffUrl)
      if (bytes != null && bytes.size > 4096) return bytes
    }
    return null
  }

  private fun discoverPolyHavenMetalIds(): List<String> {
    discoveredMetalAssets?.let { return it }
    val body = getUrlString("https://api.polyhaven.com/assets?t=textures&c=metal") ?: return emptyList()
    val json = runCatching { JSONObject(body) }.getOrNull() ?: return emptyList()
    val list = mutableListOf<String>()
    val keys = json.keys()
    while (keys.hasNext() && list.size < 8) {
      list.add(keys.next())
    }
    discoveredMetalAssets = list
    return list
  }

  private fun extractResUrl(mapObj: JSONObject?): String? {
    if (mapObj == null) return null
    for (res in listOf("1k", "2k")) {
      val resObj = mapObj.optJSONObject(res) ?: continue
      val jpgObj = resObj.optJSONObject("jpg") ?: continue
      val url = jpgObj.optString("url", "")
      if (url.startsWith("http")) return url
    }
    return null
  }

  private fun getUrlString(url: String): String? =
    runCatching {
      client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
        if (!resp.isSuccessful) return null
        resp.body?.string()
      }
    }.getOrNull()

  private fun getUrlBytes(url: String): ByteArray? =
    runCatching {
      client.newCall(Request.Builder().url(url).build()).execute().use { resp ->
        if (!resp.isSuccessful) return null
        resp.body?.bytes()
      }
    }.getOrNull()

  private fun decodeTileBitmap(bytes: ByteArray): Bitmap? =
    runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
      var sample = 1
      while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) {
        sample *= 2
      }
      val opts = BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
      if (bmp.width > 360 || bmp.height > 360) {
        val scaled = Bitmap.createScaledBitmap(bmp, 320, 320, true)
        if (scaled !== bmp) bmp.recycle()
        scaled
      } else {
        bmp
      }
    }.getOrNull()

  private fun gradeHardwareTile(src: Bitmap, material: HudSurfaceMaterial): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(out)
    val cm = ColorMatrix().apply {
      setSaturation(if (material == HudSurfaceMaterial.BRUSHED_ALLOY) 0.10f else 0.14f)
    }
    val gain = material.darkGain * material.contrastBoost
    val bias = -26f * (material.contrastBoost - 1f)
    val tone = ColorMatrix(
      floatArrayOf(
        gain, 0f, 0f, 0f, bias + 10f,
        0f, gain, 0f, 0f, bias + 12f,
        0f, 0f, gain, 0f, bias + 16f,
        0f, 0f, 0f, 1f, 0f,
      ),
    )
    cm.postConcat(tone)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
      colorFilter = ColorMatrixColorFilter(cm)
    }
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
  }
}

@Composable
fun rememberHudMaterialBrush(material: HudSurfaceMaterial): Brush? {
  val context = LocalContext.current
  var brush by remember(material) { mutableStateOf<Brush?>(null) }
  LaunchedEffect(material) {
    brush = HudOnlineMaterials.getOrFetchMaterialBrush(context, material)
  }
  return brush
}

/**
 * Draws real streamed Poly Haven material texture onto a HUD chassis bezel together with
 * machined top-left catchlights and bottom-right ambient occlusion chamfer strokes.
 */
fun Modifier.hardwareHousingSurface(
  materialBrush: Brush?,
  cornerRadius: Dp = 14.dp,
  textureAlpha: Float = 0.72f,
  baseTop: Color = Color(0xFF1D222D),
  baseBottom: Color = Color(0xFF0A0D12),
  accentRim: Color? = null,
): Modifier =
  this.drawBehind {
    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    drawRoundRect(
      brush = Brush.verticalGradient(listOf(baseTop, baseBottom)),
      cornerRadius = cr,
    )
    if (materialBrush != null) {
      drawRoundRect(
        brush = materialBrush,
        cornerRadius = cr,
        alpha = textureAlpha,
      )
    }
    // Subtle machined anodized top highlight bevel
    drawRoundRect(
      brush =
        Brush.verticalGradient(
          listOf(
            Color.White.copy(alpha = 0.22f),
            Color.Transparent,
            Color.Black.copy(alpha = 0.55f),
          ),
        ),
      cornerRadius = cr,
      style = Stroke(width = 1.6.dp.toPx()),
    )
    if (accentRim != null) {
      drawRoundRect(
        color = accentRim.copy(alpha = 0.35f),
        topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
        size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
        cornerRadius = CornerRadius((cornerRadius - 1.dp).coerceAtLeast(1.dp).toPx()),
        style = Stroke(width = 0.9.dp.toPx()),
      )
    }
  }

/**
 * Simulates real multi-layer Gorilla Glass / anti-reflective polycarbonate screen optics:
 * 1) Recessed inner bezel shadow cavity (top-left undercut dark + bottom-right rim catchlight)
 * 2) Subtle diagonal anti-reflective glass reflection sweep
 * 3) Micro LCD polarizer matrix grid on matte backlit/reflective panels
 */
fun Modifier.lcdGlassOptics(
  cornerRadius: Dp = 8.dp,
  glareAlpha: Float = 0.11f,
  showPolarizerGrid: Boolean = true,
  backlightEdgeTint: Color? = null,
): Modifier =
  this.drawWithContent {
    drawContent()
    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())

    if (showPolarizerGrid) {
      val step = 3.2.dp.toPx()
      var y = step
      while (y < size.height) {
        drawLine(
          color = Color.Black.copy(alpha = 0.045f),
          start = Offset(0f, y),
          end = Offset(size.width, y),
          strokeWidth = 0.65f,
        )
        y += step
      }
    }

    if (backlightEdgeTint != null) {
      drawRoundRect(
        brush =
          Brush.radialGradient(
            colors = listOf(Color.Transparent, backlightEdgeTint.copy(alpha = 0.14f)),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.maxDimension * 0.65f,
          ),
        cornerRadius = cr,
      )
    }

    // Crisp anti-reflective glass specular sweep
    val glarePath = Path().apply {
      moveTo(0f, 0f)
      lineTo(size.width * 0.52f, 0f)
      lineTo(size.width * 0.12f, size.height)
      lineTo(0f, size.height * 0.72f)
      close()
    }
    drawPath(
      path = glarePath,
      brush =
        Brush.linearGradient(
          colors = listOf(Color.White.copy(alpha = glareAlpha), Color.Transparent),
          start = Offset(0f, 0f),
          end = Offset(size.width * 0.48f, size.height * 0.68f),
        ),
    )

    // Thin razor catchlight along bottom-right edge + deep top-left recess shadow
    drawLine(
      color = Color.Black.copy(alpha = 0.58f),
      start = Offset(2f, 1.5.dp.toPx()),
      end = Offset(size.width - 2f, 1.5.dp.toPx()),
      strokeWidth = 2.4.dp.toPx(),
    )
    drawLine(
      color = Color.Black.copy(alpha = 0.42f),
      start = Offset(1.5.dp.toPx(), 2f),
      end = Offset(1.5.dp.toPx(), size.height - 2f),
      strokeWidth = 2.dp.toPx(),
    )
    drawRoundRect(
      brush =
        Brush.verticalGradient(
          listOf(Color.Black.copy(alpha = 0.48f), Color.Transparent, Color.White.copy(alpha = 0.14f)),
        ),
      cornerRadius = cr,
      style = Stroke(width = 1.4.dp.toPx()),
    )
  }

/** Machined CNC recessed Torx/Hex socket screw head for instrument bezels. */
@Composable
fun MachinedHexScrew(
  modifier: Modifier = Modifier,
  sizeDp: Dp = 8.dp,
) {
  Canvas(modifier = modifier.size(sizeDp)) {
    val c = Offset(size.width * 0.5f, size.height * 0.5f)
    val r = size.minDimension * 0.48f
    drawCircle(
      brush =
        Brush.linearGradient(
          listOf(Color(0xFF94A3B8), Color(0xFF334155), Color(0xFF0F172A)),
          start = Offset(0f, 0f),
          end = Offset(size.width, size.height),
        ),
      radius = r,
      center = c,
    )
    drawCircle(Color(0xFFCBD5E1).copy(alpha = 0.55f), radius = r * 0.92f, center = c, style = Stroke(0.75.dp.toPx()))
    // Hex socket recess
    val hexR = r * 0.46f
    val hex = Path().apply {
      for (i in 0 until 6) {
        val a = Math.toRadians((i * 60).toDouble())
        val x = c.x + (hexR * kotlin.math.cos(a)).toFloat()
        val y = c.y + (hexR * kotlin.math.sin(a)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
      }
      close()
    }
    drawPath(hex, Color(0xFF06080D))
  }
}
