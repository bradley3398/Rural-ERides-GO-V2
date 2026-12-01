package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.webkit.WebViewAssetLoader
import com.example.data.PilotAuthenticityGuard
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.coroutines.resume

/**
 * 3-Tier Ultra-HD Per-Model `.glb` Resolution & Local Cache Pipeline:
 * 1. Instant offline check: `filesDir/hd_models/{modelId}.glb` or bundled `assets/models/{modelId}.glb`
 * 2. Cloud on-demand cache: Firebase Cloud Storage `3d_models/{modelId}.glb` -> atomic disk cache with progress
 * 3. Seamless fallback: Millimeter-accurate high-poly Three.js procedural builder (zero blank screens)
 */
internal object Pev3dHdModelResolver {
  private const val HD_MODELS_DIR = "hd_models"
  private val knownMissingCloudSlugs = mutableSetOf<String>()

  fun localCacheDir(context: Context): File =
    File(context.filesDir, HD_MODELS_DIR).apply { if (!exists()) mkdirs() }

  fun resolveBundledOrCachedUrl(context: Context, modelId: String): String? {
    val safeSlug = modelId.replace(Regex("[^a-z0-9_]+"), "_").trim('_')
    if (safeSlug.isBlank()) return null

    // Tier 1A: Local app storage cache (`filesDir/hd_models/{modelId}.glb`)
    val cachedFile = File(localCacheDir(context), "$safeSlug.glb")
    if (cachedFile.exists() && cachedFile.length() > 256L) {
      return "https://appassets.androidplatform.net/hd_models/$safeSlug.glb"
    }

    // Tier 1B: Bundled per-model asset (`assets/models/{modelId}.glb`)
    val hasBundled = runCatching {
      context.assets.list("models")?.contains("$safeSlug.glb") == true
    }.getOrDefault(false)
    if (hasBundled) {
      return "https://appassets.androidplatform.net/assets/models/$safeSlug.glb"
    }
    return null
  }

  /**
   * Tier 2: Checks Firebase Cloud Storage (`3d_models/{modelId}.glb`) and caches locally to disk
   * with live download progress (0..100). Silently returns null when offline, in Test Lab, or if
   * a custom sculpted `.glb` has not been uploaded for that model yet.
   */
  suspend fun fetchFromCloudIfAvailable(
    context: Context,
    modelId: String,
    onProgress: (Int?) -> Unit,
  ): String? = withContext(Dispatchers.IO) {
    val safeSlug = modelId.replace(Regex("[^a-z0-9_]+"), "_").trim('_')
    if (safeSlug.isBlank()) return@withContext null

    // Instant check again in case another coroutine cached it
    resolveBundledOrCachedUrl(context, safeSlug)?.let { return@withContext it }

    // Respect Firebase Test Lab & known 404s cleanly with zero noise
    if (PilotAuthenticityGuard.isAutomatedTestLabEnvironment(context)) return@withContext null
    if (knownMissingCloudSlugs.contains(safeSlug)) return@withContext null

    val targetFile = File(localCacheDir(context), "$safeSlug.glb")
    val tempFile = File(localCacheDir(context), "$safeSlug.glb.part")

    runCatching {
      val ref = FirebaseStorage.getInstance().reference.child("3d_models/$safeSlug.glb")
      val downloaded = suspendCancellableCoroutine<Boolean> { cont ->
        val task = ref.getFile(tempFile)
        task.addOnProgressListener { snap ->
          val total = snap.totalByteCount
          if (total > 0L) {
            val pct = ((snap.bytesTransferred * 100L) / total).toInt().coerceIn(1, 99)
            onProgress(pct)
          }
        }.addOnSuccessListener {
          if (cont.isActive) cont.resume(true)
        }.addOnFailureListener { err ->
          if (err is StorageException && err.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND) {
            knownMissingCloudSlugs.add(safeSlug)
          }
          if (cont.isActive) cont.resume(false)
        }
        cont.invokeOnCancellation {
          runCatching { task.cancel() }
          runCatching { if (tempFile.exists()) tempFile.delete() }
        }
      }
      onProgress(null)
      if (downloaded && tempFile.exists() && tempFile.length() > 256L) {
        if (targetFile.exists()) targetFile.delete()
        if (tempFile.renameTo(targetFile)) {
          return@withContext "https://appassets.androidplatform.net/hd_models/$safeSlug.glb"
        }
      }
      runCatching { if (tempFile.exists()) tempFile.delete() }
      null
    }.getOrNull()
  }
}

/**
 * Primary Hardware-Accelerated Three.js r187 (0.187.0) WebGL 2 PBR Showroom Viewport.
 * Serves local `.glb` PEV archetypes, cached per-model HD `.glb` files (`/hd_models/`), and
 * offline Three.js ES modules via AndroidX WebViewAssetLoader with zero CORS errors and clean
 * lifecycle pause/resume/destroy handling.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun Pev3dWebGlViewport(
  archetype: Pev3dArchetype,
  modelName: String,
  renderMode: Pev3dRenderMode,
  lightingPreset: Pev3dLightingPreset,
  yawDeg: Float,
  pitchDeg: Float,
  zoom: Float,
  explodePct: Float,
  wheelSpinDeg: Float,
  throttlePct: Float,
  lightsOn: Boolean,
  turnSignalMode: Pev3dTurnSignalMode,
  selectedPartKey: String?,
  accentRgb: FloatArray,
  bodyRgb: FloatArray,
  caliperRgb: FloatArray,
  ambientTempC: Float = 22f,
  raycastTapRequest: Pair<Int, Pair<Float, Float>>? = null,
  onPartTapped: (String) -> Unit = {},
  onBackendChanged: (String) -> Unit,
  modifier: Modifier = Modifier,
  finish: Pev3dModelFinish = Pev3dModelFinish(
    bodyRgb = bodyRgb,
    accentRgb = accentRgb,
    caliperRgb = caliperRgb,
  ),
  paintRoughness: Float = 0.17f,
  paintClearcoat: Float = 1.0f,
  suspensionBounceSeq: Int = 0,
  brakeTestActive: Boolean = false,
  onHdModelDownloadProgress: (Int?) -> Unit = {},
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val mainHandler = remember { Handler(Looper.getMainLooper()) }
  val latestOnPartTapped by rememberUpdatedState(onPartTapped)
  val latestOnBackendChanged by rememberUpdatedState(onBackendChanged)
  val latestOnDownloadProgress by rememberUpdatedState(onHdModelDownloadProgress)

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var pageReady by remember { mutableStateOf(false) }

  val modelIdSlug = remember(modelName) { Pev3dEngine.modelIdSlug(modelName) }
  var resolvedHdGlbUrl by remember(modelIdSlug) {
    mutableStateOf(Pev3dHdModelResolver.resolveBundledOrCachedUrl(context, modelIdSlug))
  }

  // Tier 2 background check for Firebase Cloud Storage HD `.glb` (non-blocking; Tier 3 renders immediately!)
  LaunchedEffect(modelIdSlug) {
    if (resolvedHdGlbUrl == null) {
      val cloudUrl = Pev3dHdModelResolver.fetchFromCloudIfAvailable(
        context = context,
        modelId = modelIdSlug,
        onProgress = { pct -> mainHandler.post { latestOnDownloadProgress(pct) } },
      )
      if (cloudUrl != null) {
        resolvedHdGlbUrl = cloudUrl
      }
      mainHandler.post { latestOnDownloadProgress(null) }
    }
  }

  val assetLoader = remember(context) {
    WebViewAssetLoader.Builder()
      .setDomain("appassets.androidplatform.net")
      .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
      .addPathHandler(
        "/hd_models/",
        WebViewAssetLoader.InternalStoragePathHandler(context, Pev3dHdModelResolver.localCacheDir(context)),
      )
      .build()
  }

  val glbFile = remember(archetype) { Pev3dEngine.glbAssetFileName(archetype) }

  val stateJson = remember(
    glbFile,
    resolvedHdGlbUrl,
    modelIdSlug,
    modelName,
    archetype,
    renderMode,
    lightingPreset,
    explodePct,
    lightsOn,
    turnSignalMode,
    selectedPartKey,
    ambientTempC,
    finish,
    paintRoughness,
    paintClearcoat,
    suspensionBounceSeq,
    brakeTestActive,
  ) {
    JSONObject().apply {
      put("glbFile", glbFile)
      put("hdGlbUrl", resolvedHdGlbUrl.orEmpty())
      put("modelId", modelIdSlug)
      put("modelName", modelName)
      put("archetype", archetype.name)
      put("blueprintType", finish.blueprintType.name)
      put("variant", finish.variant)
      put("renderMode", renderMode.name)
      put("lightingPreset", lightingPreset.name)
      put("yawDeg", yawDeg.toDouble())
      put("pitchDeg", pitchDeg.toDouble())
      put("zoom", zoom.toDouble())
      put("explodePct", explodePct.toDouble())
      put("throttlePct", throttlePct.toDouble())
      put("lightsOn", lightsOn)
      put("turnSignalMode", turnSignalMode.name)
      put("selectedPartKey", selectedPartKey.orEmpty())
      put("ambientTempC", ambientTempC.toDouble())
      put("wheelScale", finish.wheelScale.toDouble())
      put("tireWidthScale", finish.tireWidthScale.toDouble())
      put("bodyLengthScale", finish.bodyLengthScale.toDouble())
      put("wheelbaseMm", finish.wheelbaseMm)
      put("frontWheelIn", finish.frontWheelIn.toDouble())
      put("rearWheelIn", finish.rearWheelIn.toDouble())
      put("tireWidthMm", finish.tireWidthMm)
      put("seatHeightMm", finish.seatHeightMm)
      put("groundClearanceMm", finish.groundClearanceMm)
      put("rakeAngleDeg", finish.rakeAngleDeg.toDouble())
      put("barWidthMm", finish.barWidthMm)
      put("deckHeightMm", finish.deckHeightMm)
      put("pedalHeightMm", finish.pedalHeightMm)
      put("frameStyle", finish.frameStyle)
      put("forkStyle", finish.forkStyle)
      put("paintMetallic", finish.paintMetallic.toDouble())
      put("paintRoughness", paintRoughness.toDouble())
      put("paintClearcoat", paintClearcoat.toDouble())
      put("suspensionBounceSeq", suspensionBounceSeq)
      put("brakeTestActive", brakeTestActive)
      put("bodyRgb", JSONArray(finish.bodyRgb.map { it.toDouble() }))
      put("accentRgb", JSONArray(finish.accentRgb.map { it.toDouble() }))
      put("caliperRgb", JSONArray(finish.caliperRgb.map { it.toDouble() }))
      put("secondaryRgb", JSONArray(finish.secondaryRgb.map { it.toDouble() }))
      put("frameRgb", JSONArray(finish.frameRgb.map { it.toDouble() }))
      put("seatRgb", JSONArray(finish.seatRgb.map { it.toDouble() }))
      put("rimRgb", JSONArray(finish.rimRgb.map { it.toDouble() }))
      put("hasWindscreen", finish.hasWindscreen)
      put("hasDualHeadlights", finish.hasDualHeadlights)
      put("hasRoundHeadlight", finish.hasRoundHeadlight)
      put("hasRgbDeckStrip", finish.hasRgbDeckStrip)
      put("hasRollCage", finish.hasRollCage)
      put("hasRearRack", finish.hasRearRack)
      put("hasWoodTank", finish.hasWoodTank)
      put("hasSolidDiscWheels", finish.hasSolidDiscWheels)
      put("hasHollowFrame", finish.hasHollowFrame)
    }.toString()
  }

  // Lifecycle pause/resume/destroy wiring to prevent WebGL GPU/battery drain across tabs
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      val wv = webViewRef ?: return@LifecycleEventObserver
      when (event) {
        Lifecycle.Event.ON_PAUSE -> {
          runCatching {
            wv.evaluateJavascript("if(window.pauseShowroom)window.pauseShowroom();", null)
            wv.onPause()
          }
        }
        Lifecycle.Event.ON_RESUME -> {
          runCatching {
            wv.onResume()
            wv.evaluateJavascript("if(window.resumeShowroom)window.resumeShowroom();", null)
          }
        }
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      val wv = webViewRef
      webViewRef = null
      if (wv != null) {
        runCatching {
          wv.evaluateJavascript("if(window.disposeShowroom)window.disposeShowroom();", null)
          wv.stopLoading()
          wv.loadUrl("about:blank")
          wv.onPause()
          wv.destroy()
        }
      }
    }
  }

  LaunchedEffect(stateJson, pageReady) {
    if (!pageReady) return@LaunchedEffect
    val wv = webViewRef ?: return@LaunchedEffect
    val quoted = JSONObject.quote(stateJson)
    wv.evaluateJavascript("if(window.updateShowroomState)window.updateShowroomState($quoted);", null)
  }

  LaunchedEffect(yawDeg, pitchDeg, zoom, throttlePct, pageReady) {
    if (!pageReady) return@LaunchedEffect
    val wv = webViewRef ?: return@LaunchedEffect
    wv.evaluateJavascript("if(window.setShowroomMotion)window.setShowroomMotion($yawDeg,$pitchDeg,$zoom,$throttlePct);", null)
  }

  LaunchedEffect(raycastTapRequest, pageReady) {
    val req = raycastTapRequest ?: return@LaunchedEffect
    if (!pageReady) return@LaunchedEffect
    val wv = webViewRef ?: return@LaunchedEffect
    val (nx, ny) = req.second
    wv.evaluateJavascript("if(window.raycastTap)window.raycastTap($nx,$ny);", null)
  }

  Box(modifier = modifier.fillMaxSize()) {
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { ctx ->
        WebView(ctx).apply {
          layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
          setBackgroundColor(android.graphics.Color.TRANSPARENT)
          setLayerType(View.LAYER_TYPE_HARDWARE, null)
          isHorizontalScrollBarEnabled = false
          isVerticalScrollBarEnabled = false

          settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
          }

          webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
              view: WebView?,
              request: WebResourceRequest?,
            ): WebResourceResponse? {
              val uri = request?.url ?: return null
              return assetLoader.shouldInterceptRequest(uri)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
              super.onPageFinished(view, url)
              mainHandler.post {
                pageReady = true
                latestOnBackendChanged("THREE.JS r187 • 2K PBR")
              }
            }
          }

          addJavascriptInterface(
            object {
              @JavascriptInterface
              fun onModelReady(assetName: String) {
                mainHandler.post {
                  val label = if (assetName.startsWith("HD_GLB:")) {
                    "THREE.JS r187 • ULTRA-HD GLB"
                  } else {
                    "THREE.JS r187 • 2K PBR"
                  }
                  latestOnBackendChanged(label)
                }
              }

              @JavascriptInterface
              fun onPartTapped(partKey: String) {
                if (partKey.isNotBlank()) {
                  mainHandler.post { latestOnPartTapped(partKey) }
                }
              }

              @JavascriptInterface
              fun onError(msg: String) {
                mainHandler.post {
                  latestOnBackendChanged("THREE.JS r187 • Fallback")
                }
              }
            },
            "AndroidThreeBridge",
          )

          webViewRef = this
          loadUrl("https://appassets.androidplatform.net/assets/three/showroom.html")
        }
      },
    )
  }
}
