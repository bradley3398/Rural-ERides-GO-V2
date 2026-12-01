package com.example.ui.screens

import android.annotation.SuppressLint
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
import org.json.JSONArray
import org.json.JSONObject

/**
 * Primary Hardware-Accelerated Three.js r187 (0.187.0) WebGL 2 PBR Showroom Viewport.
 * Serves local `.glb` PEV archetypes and offline Three.js ES modules via AndroidX WebViewAssetLoader
 * (`https://appassets.androidplatform.net/assets/`) with zero CORS errors and clean lifecycle
 * pause/resume/destroy handling so GPU/battery resources never leak.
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
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val mainHandler = remember { Handler(Looper.getMainLooper()) }
  val latestOnPartTapped by rememberUpdatedState(onPartTapped)
  val latestOnBackendChanged by rememberUpdatedState(onBackendChanged)

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var pageReady by remember { mutableStateOf(false) }

  val assetLoader = remember(context) {
    WebViewAssetLoader.Builder()
      .setDomain("appassets.androidplatform.net")
      .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
      .build()
  }

  val glbFile = remember(archetype) { Pev3dEngine.glbAssetFileName(archetype) }

  val stateJson = remember(
    glbFile,
    modelName,
    archetype,
    renderMode,
    lightingPreset,
    yawDeg,
    pitchDeg,
    zoom,
    explodePct,
    throttlePct,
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
                latestOnBackendChanged("THREE.JS r187 • WEBGL2 PBR")
              }
            }
          }

          addJavascriptInterface(
            object {
              @JavascriptInterface
              fun onModelReady(assetName: String) {
                mainHandler.post {
                  latestOnBackendChanged("THREE.JS r187 • WEBGL2 PBR")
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
