package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ElectricBike
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.WebViewAssetLoader
import com.example.core.PevBatteryPhysics
import com.example.hardware.VoiceAudioManager
import com.example.ui.components.distUnitLabel
import com.example.ui.components.formatDistValue
import com.example.ui.components.formatSpeedValue
import com.example.ui.components.speedUnitLabel
import com.example.ui.theme.LocalTacticalSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.json.JSONObject

private data class TownPoi(
  val id: String,
  val type: String,
  val name: String,
  val x: Float,
  val z: Float,
)

private data class DeliveryContract(
  val id: Int,
  val storeId: String,
  val storeName: String,
  val houseId: String,
  val houseName: String,
  val cargo: String,
  val rewardCash: Int,
  val pickedUp: Boolean = false,
)

private data class DealershipRig(
  val id: String,
  val name: String,
  val blueprintType: String,
  val topMph: Int,
  val price: Int,
  val bodyRgb: String,
  val accentRgb: String,
  val specs: String,
)

private val TOWN_POIS = listOf(
  TownPoi("store_general", "STORE", "Mill Creek General Store", -30f, -12.2f),
  TownPoi("store_coffee", "STORE", "Oak Ridge Coffee & Bakery", 30f, -12.2f),
  TownPoi("store_hardware", "STORE", "Country Hardware & Feed", -30f, 47.8f),
  TownPoi("repair_barn", "REPAIR", "Barn Wrench PEV Repair", 30f, 11.7f),
  TownPoi("bike_shop", "BIKE_SHOP", "Rural E-Rides Dealership", -30f, 11.7f),
  TownPoi("charge_main", "CHARGE", "Main St Fast Charge Plaza", 24f, -43.6f),
  TownPoi("charge_park", "CHARGE", "Pine Park Solar Charge Hub", -36f, -43.6f),
  TownPoi("house_maple", "HOUSE", "Maple St Farmhouse", -88f, -14.7f),
  TownPoi("house_cedar", "HOUSE", "Cedar Lane Porch", -88f, 16.7f),
  TownPoi("house_oakview", "HOUSE", "Oakview Cottage", 88f, -14.7f),
  TownPoi("house_hillcrest", "HOUSE", "Hillcrest Ranch", 88f, 16.4f),
  TownPoi("house_millpond", "HOUSE", "Millpond Homestead", -28f, -76.7f),
  TownPoi("house_sunset", "HOUSE", "Sunset Bungalow", 32f, -76.7f),
  TownPoi("house_meadow", "HOUSE", "Meadowbrook Cabin", 32f, 74.7f),
)

private val DEALERSHIP_RIGS = listOf(
  DealershipRig(
    id = "ebike_fat",
    name = "Aventon Aventure Fat eBike",
    blueprintType = "EBIKE_FAT_ALLTERRAIN",
    topMph = 32,
    price = 0,
    bodyRgb = "[34, 84, 61]",
    accentRgb = "[250, 204, 21]",
    specs = "48V 15Ah • 32 MPH • All-Terrain Town Cruiser",
  ),
  DealershipRig(
    id = "emoto_surron",
    name = "Sur-Ron Ultra Bee eMoto",
    blueprintType = "EMOTO_MX_DIRT",
    topMph = 46,
    price = 0,
    bodyRgb = "[30, 41, 59]",
    accentRgb = "[57, 255, 20]",
    specs = "74V 55Ah • 46 MPH • Trail & Street Dual-Sport",
  ),
  DealershipRig(
    id = "scooter_hyper",
    name = "Dualtron X Limited Hyper",
    blueprintType = "SCOOTER_DUAL_STEM_OFFROAD",
    topMph = 56,
    price = 180,
    bodyRgb = "[24, 24, 27]",
    accentRgb = "[56, 189, 248]",
    specs = "84V 60Ah • 56 MPH • Dual-Motor Street Rocket",
  ),
  DealershipRig(
    id = "scrambler_onyx",
    name = "Onyx RCR Scrambler Cafe",
    blueprintType = "EBIKE_SCRAMBLER_MOPED",
    topMph = 54,
    price = 240,
    bodyRgb = "[124, 45, 18]",
    accentRgb = "[245, 158, 11]",
    specs = "72V 41Ah • 54 MPH • Classic Town Cafe Racer",
  ),
  DealershipRig(
    id = "euc_sherman",
    name = "Veteran Sherman-L EUC",
    blueprintType = "EUC_ARMORED_ROLLCAGE",
    topMph = 52,
    price = 320,
    bodyRgb = "[38, 38, 46]",
    accentRgb = "[239, 68, 68]",
    specs = "151V 4000Wh • 52 MPH • Long-Range Self-Balancing",
  ),
  DealershipRig(
    id = "stealth_bomber",
    name = "Stealth B-52 Bomber Pro",
    blueprintType = "EMOTO_STEALTH_MONOCOQUE",
    topMph = 64,
    price = 450,
    bodyRgb = "[15, 23, 42]",
    accentRgb = "[34, 197, 94]",
    specs = "72V 12kW • 64 MPH • Apex Delivery Champion",
  ),
)

private val CARGO_ITEMS = listOf(
  "Fresh Roasted Coffee & Pies",
  "Hardware Bolts & 21700 Cells",
  "Country Groceries & Farm Eggs",
  "Hot Sourdough & Honey Jars",
  "Hydraulic Brake Bleed Kit",
  "Solar Lantern & Trail Supplies",
)

private fun Context.findActivity(): Activity? {
  var c: Context? = this
  while (c is ContextWrapper) {
    if (c is Activity) return c
    c = c.baseContext
  }
  return null
}

private fun makeNextDelivery(id: Int): DeliveryContract {
  val stores = TOWN_POIS.filter { it.type == "STORE" }
  val houses = TOWN_POIS.filter { it.type == "HOUSE" }
  val store = stores[id % stores.size]
  val house = houses[(id * 3 + 1) % houses.size]
  val cargo = CARGO_ITEMS[id % CARGO_ITEMS.size]
  val reward = 55 + ((id * 17) % 45)
  return DeliveryContract(
    id = id,
    storeId = store.id,
    storeName = store.name,
    houseId = house.id,
    houseName = house.name,
    cargo = cargo,
    rewardCash = reward,
    pickedUp = false,
  )
}

/**
 * Full-Viewport Landscape Open-World Rural Town 3D Sandbox: "VOLT TOWN SANDBOX".
 * Powered by local Three.js r187 WebGL2 + pev_builder.js PBR PEV models with navigable
 * real-world town streets, stores, repair shop, bike dealership, fast-charge stations,
 * rural houses, and live delivery missions.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GravelVoltGameScreen(
  callsign: String,
  vehicleName: String,
  voiceAudio: VoiceAudioManager,
  onShareHighScore: (score: Int, miles: Double) -> Unit = { _, _ -> },
  onBack: () -> Unit,
) {
  val ctx = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val settings = LocalTacticalSettings.current
  val distUnit = settings.distanceUnit
  val spdUnit = speedUnitLabel(distUnit)
  val distLbl = distUnitLabel(distUnit)

  // Force Landscape while playing Volt Town Sandbox and cleanly restore on exit
  DisposableEffect(Unit) {
    val act = ctx.findActivity()
    val prevOrientation = act?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    onDispose {
      act?.requestedOrientation = prevOrientation
    }
  }

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var paused by remember { mutableStateOf(false) }
  var showDealership by remember { mutableStateOf(false) }
  var showTownDirectory by remember { mutableStateOf(false) }
  var showKnowledgeTest by remember { mutableStateOf(false) }
  var timeOfDay by remember { mutableStateOf("DAY") }

  // Live telemetry bridged from 3D town engine
  var playerX by remember { mutableFloatStateOf(0f) }
  var playerZ by remember { mutableFloatStateOf(10f) }
  var headingDeg by remember { mutableFloatStateOf(0f) }
  var speedMph by remember { mutableDoubleStateOf(0.0) }
  var batteryPct by remember { mutableDoubleStateOf(100.0) }
  var durabilityPct by remember { mutableIntStateOf(100) }
  var milesRidden by remember { mutableDoubleStateOf(0.0) }
  var currentStreet by remember { mutableStateOf("Main St") }
  var nearPoiId by remember { mutableStateOf("") }
  var nearPoiType by remember { mutableStateOf("") }
  var nearPoiName by remember { mutableStateOf("") }
  var distToTargetM by remember { mutableIntStateOf(-1) }

  // Sandbox progression & missions
  var voltCash by remember { mutableIntStateOf(120) }
  var deliveriesDone by remember { mutableIntStateOf(0) }
  var totalScore by remember { mutableIntStateOf(0) }
  var speedUpgradeMph by remember { mutableIntStateOf(0) }
  var ownedRigIds by remember { mutableStateOf(setOf("ebike_fat", "emoto_surron")) }
  var activeRig by remember {
    mutableStateOf(
      if (vehicleName.contains("scooter", ignoreCase = true)) DEALERSHIP_RIGS[2]
      else if (vehicleName.contains("euc", ignoreCase = true) || vehicleName.contains("sherman", ignoreCase = true)) DEALERSHIP_RIGS[4]
      else if (vehicleName.contains("ebike", ignoreCase = true) || vehicleName.contains("bike", ignoreCase = true)) DEALERSHIP_RIGS[0]
      else DEALERSHIP_RIGS[1]
    )
  }
  var nextContractId by remember { mutableIntStateOf(1) }
  var activeMission by remember { mutableStateOf<DeliveryContract?>(makeNextDelivery(0)) }
  var toastBanner by remember { mutableStateOf("Welcome to Volt Town! Ride to ${makeNextDelivery(0).storeName} for your first delivery.") }

  // Multi-touch press-and-hold controls
  var throttleHeld by remember { mutableStateOf(false) }
  var brakeHeld by remember { mutableStateOf(false) }
  var steerLeftHeld by remember { mutableStateOf(false) }
  var steerRightHeld by remember { mutableStateOf(false) }
  var boostHeld by remember { mutableStateOf(false) }

  fun pushJs(js: String) {
    webViewRef?.post { webViewRef?.evaluateJavascript(js, null) }
  }

  fun syncControlsToEngine() {
    val thr = if (throttleHeld) 1 else 0
    val brk = if (brakeHeld) 1 else 0
    val str = (if (steerRightHeld) 1 else 0) - (if (steerLeftHeld) 1 else 0)
    val bst = if (boostHeld) "true" else "false"
    pushJs("window.VoltTown && window.VoltTown.setControls($thr,$brk,$str,$bst);")
  }

  fun equipRigInEngine(rig: DealershipRig, bonusMph: Int) {
    val cfg = """{"blueprintType":"${rig.blueprintType}","bodyRgb":${rig.bodyRgb},"accentRgb":${rig.accentRgb},"caliperRgb":[239,68,68],"secondaryRgb":[51,65,85],"frameRgb":[28,32,40],"seatRgb":[22,24,30],"rimRgb":[30,34,42],"paintMetallic":0.64}"""
    pushJs("window.VoltTown && window.VoltTown.setVehicle('$cfg', ${rig.topMph + bonusMph});")
  }

  fun syncMissionBeacon(mission: DeliveryContract?) {
    if (mission == null) {
      pushJs("window.VoltTown && window.VoltTown.setMissionTarget('', 0x39ff14);")
    } else if (!mission.pickedUp) {
      pushJs("window.VoltTown && window.VoltTown.setMissionTarget('${mission.storeId}', 0xf59e0b);")
    } else {
      pushJs("window.VoltTown && window.VoltTown.setMissionTarget('${mission.houseId}', 0x39ff14);")
    }
  }

  LaunchedEffect(throttleHeld, brakeHeld, steerLeftHeld, steerRightHeld, boostHeld) {
    syncControlsToEngine()
  }

  LaunchedEffect(paused, showDealership, showTownDirectory, showKnowledgeTest) {
    val freeze = paused || showDealership || showTownDirectory || showKnowledgeTest
    pushJs("window.VoltTown && window.VoltTown.setPaused(${if (freeze) "true" else "false"});")
  }

  LaunchedEffect(activeMission) {
    syncMissionBeacon(activeMission)
  }

  BackHandler {
    when {
      showKnowledgeTest -> showKnowledgeTest = false
      showDealership -> showDealership = false
      showTownDirectory -> showTownDirectory = false
      paused -> paused = false
      else -> paused = true
    }
  }

  // Handle contextual interaction with nearby building (Store, Repair, Bike Shop, Charge, House)
  fun interactWithNearbyPoi() {
    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    when (nearPoiType) {
      "CHARGE" -> {
        pushJs("window.VoltTown && window.VoltTown.refillBattery();")
        toastBanner = "Fast-charged to 100% at $nearPoiName!"
        voiceAudio.playTouchSound(settings.touchSoundsEnabled, settings.touchSoundPack, VoiceAudioManager.TouchCue.SUCCESS_CHIME, settings.globalVolume)
      }
      "REPAIR" -> {
        if (durabilityPct < 100 && voltCash >= 25) {
          voltCash -= 25
          pushJs("window.VoltTown && window.VoltTown.repairRig();")
          toastBanner = "Rig fully repaired & brakes tuned at Barn Wrench (-$25)."
        } else if (voltCash >= 120 && speedUpgradeMph < 18) {
          voltCash -= 120
          speedUpgradeMph += 6
          equipRigInEngine(activeRig, speedUpgradeMph)
          toastBanner = "FOC Controller Tuned! +6 MPH top speed unlocked (-$120)."
        } else {
          toastBanner = if (durabilityPct >= 100) "Rig is at 100% health! Need $120 for +6 MPH FOC tune." else "Need $25 to repair — complete a delivery first!"
        }
      }
      "BIKE_SHOP" -> {
        showDealership = true
      }
      "STORE" -> {
        val m = activeMission
        if (m != null && !m.pickedUp && m.storeId == nearPoiId) {
          activeMission = m.copy(pickedUp = true)
          toastBanner = "Picked up ${m.cargo}! Deliver to ${m.houseName} for +$${m.rewardCash}."
          voiceAudio.playTouchSound(settings.touchSoundsEnabled, settings.touchSoundPack, VoiceAudioManager.TouchCue.SUCCESS_CHIME, settings.globalVolume)
        } else if (m == null) {
          val next = makeNextDelivery(nextContractId++).copy(storeId = nearPoiId, storeName = nearPoiName, pickedUp = true)
          activeMission = next
          toastBanner = "Accepted rush delivery: ${next.cargo} -> ${next.houseName} (+$${next.rewardCash})!"
        } else if (voltCash >= 15 && batteryPct < 90.0) {
          voltCash -= 15
          pushJs("window.VoltTown && window.VoltTown.refillBattery();")
          toastBanner = "Bought portable range pack at $nearPoiName (-$15, Battery 100%)."
        } else {
          toastBanner = "Active pickup is at ${m.storeName} -> ${m.houseName}."
        }
      }
      "HOUSE" -> {
        val m = activeMission
        if (m != null && m.pickedUp && m.houseId == nearPoiId) {
          voltCash += m.rewardCash
          deliveriesDone += 1
          totalScore += m.rewardCash * 10 + 250
          val next = makeNextDelivery(nextContractId++)
          activeMission = next
          toastBanner = "Delivered ${m.cargo} to ${m.houseName}! +$${m.rewardCash} earned. Next pickup: ${next.storeName}."
          voiceAudio.playTouchSound(settings.touchSoundsEnabled, settings.touchSoundPack, VoiceAudioManager.TouchCue.SUCCESS_CHIME, settings.globalVolume)
        } else {
          toastBanner = "$nearPoiName — No active package for this house right now."
        }
      }
    }
  }

  val speedDisplay = formatSpeedValue(speedMph / PevBatteryPhysics.MI_PER_KM, distUnit)
  val distDisplay = formatDistValue(PevBatteryPhysics.milesToKm(milesRidden), distUnit)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Color(0xFF0A111D))
      .testTag("volt_town_sandbox_screen"),
  ) {
    // FULL-BLEED 3D OPEN-WORLD TOWN WEBVIEW
    AndroidView(
      modifier = Modifier.fillMaxSize(),
      factory = { context ->
        val assetLoader = WebViewAssetLoader.Builder()
          .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
          .build()

        WebView(context).apply {
          layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
          )
          setBackgroundColor(android.graphics.Color.parseColor("#0D1624"))
          this.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
          }
          addJavascriptInterface(
            object {
              @JavascriptInterface
              fun onTelemetry(json: String) {
                try {
                  val o = JSONObject(json)
                  post {
                    playerX = o.optDouble("x", 0.0).toFloat()
                    playerZ = o.optDouble("z", 10.0).toFloat()
                    headingDeg = o.optDouble("headingDeg", 0.0).toFloat()
                    speedMph = o.optDouble("speedMph", 0.0)
                    batteryPct = o.optDouble("batteryPct", 100.0)
                    durabilityPct = o.optInt("durabilityPct", 100)
                    milesRidden = o.optDouble("miles", 0.0)
                    currentStreet = o.optString("street", "Main St")
                    nearPoiId = o.optString("nearId", "")
                    nearPoiType = o.optString("nearType", "")
                    nearPoiName = o.optString("nearName", "")
                    distToTargetM = o.optInt("distToTargetM", -1)
                  }
                } catch (_: Throwable) {}
              }
            },
            "AndroidVoltBridge",
          )
          webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
              view: WebView,
              request: WebResourceRequest,
            ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

            override fun onPageFinished(view: WebView?, url: String?) {
              super.onPageFinished(view, url)
              equipRigInEngine(activeRig, speedUpgradeMph)
              syncMissionBeacon(activeMission)
            }
          }
          loadUrl("https://appassets.androidplatform.net/assets/three/volt_town.html")
          webViewRef = this
        }
      },
      onRelease = { wv ->
        wv.onPause()
        wv.destroy()
        if (webViewRef === wv) webViewRef = null
      },
    )

    // =========================================================================
    // LANDSCAPE HUD OVERLAY — TOP BAR (MINIMAP + MISSION BANNER + QUICK ACTIONS)
    // =========================================================================
    Row(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      // TOP-LEFT: LIVE TOWN MINIMAP + STREET BADGE
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xCC0B1324),
          border = BorderStroke(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
          modifier = Modifier
            .size(106.dp)
            .clickable { showTownDirectory = true }
            .testTag("volt_town_minimap"),
        ) {
          TownMinimapCanvas(
            playerX = playerX,
            playerZ = playerZ,
            headingDeg = headingDeg,
            targetPoiId = activeMission?.let { if (it.pickedUp) it.houseId else it.storeId },
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = Color(0xCC0B1324),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
        ) {
          Text(
            text = currentStreet,
            color = Color(0xFF38BDF8),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      // TOP-CENTER: DELIVERY MISSION TRACKER + LIVE TELEMETRY STRIP
      Column(
        modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = Color(0xD90B1324),
          border = BorderStroke(1.dp, Color(0xFF39FF14).copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "${"%.0f".format(speedDisplay)} $spdUnit",
              color = Color(0xFF39FF14),
              fontWeight = FontWeight.Black,
              fontSize = 15.sp,
            )
            Text(
              "BAT ${batteryPct.toInt()}%",
              color = if (batteryPct < 25) Color(0xFFF43F5E) else Color(0xFF4ADE80),
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
            Text(
              "RIG ${durabilityPct}%",
              color = if (durabilityPct < 50) Color(0xFFF59E0B) else Color(0xFF38BDF8),
              fontWeight = FontWeight.Bold,
              fontSize = 12.sp,
            )
            Text(
              "$$voltCash",
              color = Color(0xFFFACC15),
              fontWeight = FontWeight.Black,
              fontSize = 13.sp,
            )
            Text(
              "${"%.2f".format(distDisplay)} $distLbl",
              color = Color.White,
              fontWeight = FontWeight.SemiBold,
              fontSize = 11.sp,
            )
            Text(
              "DELIVERIES: $deliveriesDone",
              color = Color(0xFFA855F7),
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
            )
          }
        }

        activeMission?.let { m ->
          val stepText = if (!m.pickedUp) {
            "PICKUP: ${m.storeName} (${m.cargo})"
          } else {
            "DELIVER TO: ${m.houseName} (+$${m.rewardCash})"
          }
          val distTag = if (distToTargetM >= 0) " • ${distToTargetM}m" else ""
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = Color(0xCC111827),
            border = BorderStroke(1.dp, if (m.pickedUp) Color(0xFF39FF14) else Color(0xFFF59E0B)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = if (m.pickedUp) Icons.Default.LocalShipping else Icons.Default.Storefront,
                contentDescription = null,
                tint = if (m.pickedUp) Color(0xFF39FF14) else Color(0xFFF59E0B),
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = "$stepText$distTag",
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (toastBanner.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xB80F172A),
          ) {
            Text(
              text = toastBanner,
              color = Color(0xFFE2E8F0),
              fontSize = 10.sp,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
        }
      }

      // TOP-RIGHT: TIME OF DAY, CAMERA, TOWN MAP, PEV QUIZ, PAUSE
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        HudCircleBtn(
          icon = when (timeOfDay) {
            "SUNSET" -> Icons.Default.WbTwilight
            "NIGHT" -> Icons.Default.NightsStay
            else -> Icons.Default.WbSunny
          },
          contentDesc = "Cycle Day/Sunset/Night",
          tint = Color(0xFFFACC15),
          tag = "volt_town_time_btn",
        ) {
          timeOfDay = when (timeOfDay) {
            "DAY" -> "SUNSET"
            "SUNSET" -> "NIGHT"
            else -> "DAY"
          }
          pushJs("window.VoltTown && window.VoltTown.setTimeOfDay('$timeOfDay');")
        }
        HudCircleBtn(
          icon = Icons.Default.Videocam,
          contentDesc = "Switch Camera Angle",
          tint = Color(0xFF38BDF8),
          tag = "volt_town_cam_btn",
        ) {
          pushJs("window.VoltTown && window.VoltTown.cycleCamera();")
        }
        HudCircleBtn(
          icon = Icons.Default.Map,
          contentDesc = "Town Locations Directory",
          tint = Color(0xFF39FF14),
          tag = "volt_town_map_btn",
        ) {
          showTownDirectory = true
        }
        HudCircleBtn(
          icon = Icons.Default.Quiz,
          contentDesc = "PEV Knowledge Test",
          tint = Color(0xFFE879F9),
          tag = "volt_town_quiz_btn",
        ) {
          showKnowledgeTest = true
        }
        HudCircleBtn(
          icon = Icons.Default.Pause,
          contentDesc = "Pause or Exit",
          tint = Color.White,
          tag = "volt_town_pause_btn",
        ) {
          paused = true
        }
      }
    }

    // =========================================================================
    // CONTEXTUAL INTERACTION PROMPT WHEN PARKED AT A TOWN SHOP / CHARGE / HOUSE
    // =========================================================================
    if (nearPoiId.isNotBlank() && !paused && !showDealership && !showTownDirectory && !showKnowledgeTest) {
      val (ctaLabel, ctaColor, ctaIcon) = when (nearPoiType) {
        "CHARGE" -> Triple("FAST CHARGE 100% (FREE)", Color(0xFF39FF14), Icons.Default.BatteryChargingFull)
        "REPAIR" -> Triple(
          if (durabilityPct < 100) "REPAIR RIG ($25)" else "TUNE +6 MPH ($120)",
          Color(0xFF38BDF8),
          Icons.Default.Build,
        )
        "BIKE_SHOP" -> Triple("OPEN PEV DEALERSHIP", Color(0xFF22C55E), Icons.Default.ElectricBike)
        "STORE" -> {
          val m = activeMission
          if (m != null && !m.pickedUp && m.storeId == nearPoiId) {
            Triple("PICK UP: ${m.cargo}", Color(0xFFF59E0B), Icons.Default.LocalShipping)
          } else {
            Triple("BUY RANGE PACK ($15) / NEW JOB", Color(0xFFF59E0B), Icons.Default.Storefront)
          }
        }
        "HOUSE" -> {
          val m = activeMission
          if (m != null && m.pickedUp && m.houseId == nearPoiId) {
            Triple("DROP OFF DELIVERY (+$${m.rewardCash})", Color(0xFF39FF14), Icons.Default.Home)
          } else {
            Triple("VISIT $nearPoiName", Color(0xFF94A3B8), Icons.Default.Home)
          }
        }
        else -> Triple("INTERACT", Color(0xFF38BDF8), Icons.Default.Storefront)
      }

      Button(
        onClick = { interactWithNearbyPoi() },
        colors = ButtonDefaults.buttonColors(containerColor = ctaColor, contentColor = Color.Black),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(bottom = 18.dp)
          .heightIn(min = 50.dp)
          .testTag("volt_town_interact_btn"),
      ) {
        Icon(ctaIcon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(ctaLabel, fontWeight = FontWeight.Black, fontSize = 13.sp)
      }
    }

    // =========================================================================
    // LANDSCAPE DRIVING CONTROLS — BOTTOM LEFT (STEER) & BOTTOM RIGHT (GAS/BRAKE/BOOST)
    // =========================================================================
    Row(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .navigationBarsPadding()
        .padding(start = 18.dp, bottom = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      HoldControlPad(
        label = "LEFT",
        icon = Icons.Default.KeyboardArrowLeft,
        accent = Color(0xFF38BDF8),
        active = steerLeftHeld,
        tag = "volt_ctrl_left",
        onHoldChanged = { steerLeftHeld = it },
      )
      HoldControlPad(
        label = "RIGHT",
        icon = Icons.Default.KeyboardArrowRight,
        accent = Color(0xFF38BDF8),
        active = steerRightHeld,
        tag = "volt_ctrl_right",
        onHoldChanged = { steerRightHeld = it },
      )
    }

    Row(
      modifier = Modifier
        .align(Alignment.BottomEnd)
        .navigationBarsPadding()
        .padding(end = 18.dp, bottom = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      HoldControlPad(
        label = "REV/BRK",
        icon = null,
        accent = Color(0xFFF43F5E),
        active = brakeHeld,
        tag = "volt_ctrl_brake",
        onHoldChanged = { brakeHeld = it },
      )
      HoldControlPad(
        label = "BOOST",
        icon = Icons.Default.Bolt,
        accent = Color(0xFFFACC15),
        active = boostHeld,
        tag = "volt_ctrl_boost",
        onHoldChanged = { boostHeld = it },
      )
      HoldControlPad(
        label = "GAS",
        icon = null,
        accent = Color(0xFF39FF14),
        active = throttleHeld,
        large = true,
        tag = "volt_ctrl_gas",
        onHoldChanged = { throttleHeld = it },
      )
    }

    // =========================================================================
    // MODAL 1: RURAL E-RIDES BIKE SHOP DEALERSHIP
    // =========================================================================
    if (showDealership) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xB8050914))
          .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xF50F172A),
          border = BorderStroke(1.5.dp, Color(0xFF22C55E)),
          modifier = Modifier
            .fillMaxWidth(0.78f)
            .fillMaxHeight(0.86f)
            .padding(10.dp),
        ) {
          Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column {
                Text("RURAL E-RIDES DEALERSHIP", color = Color(0xFF22C55E), fontWeight = FontWeight.Black, fontSize = 16.sp)
                Text("Wallet: $$voltCash • Active: ${activeRig.name} (${activeRig.topMph + speedUpgradeMph} MPH)", color = Color(0xFFFACC15), fontSize = 12.sp, fontWeight = FontWeight.Bold)
              }
              OutlinedButton(onClick = { showDealership = false }) { Text("Close") }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              items(DEALERSHIP_RIGS, key = { it.id }) { rig ->
                val owned = rig.id in ownedRigIds
                val equipped = activeRig.id == rig.id
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = if (equipped) Color(0xFF14532D).copy(alpha = 0.55f) else Color(0xFF1E293B),
                  border = BorderStroke(1.dp, if (equipped) Color(0xFF39FF14) else Color.White.copy(alpha = 0.14f)),
                ) {
                  Row(
                    Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(Modifier.weight(1f)) {
                      Text(rig.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                      Text(rig.specs, color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                      onClick = {
                        if (owned) {
                          activeRig = rig
                          equipRigInEngine(rig, speedUpgradeMph)
                          toastBanner = "Rolled out on ${rig.name}!"
                          showDealership = false
                        } else if (voltCash >= rig.price) {
                          voltCash -= rig.price
                          ownedRigIds = ownedRigIds + rig.id
                          activeRig = rig
                          equipRigInEngine(rig, speedUpgradeMph)
                          toastBanner = "Purchased & equipped ${rig.name} (-$${rig.price})!"
                          showDealership = false
                        } else {
                          toastBanner = "Need $${rig.price} to buy ${rig.name} — complete deliveries!"
                        }
                      },
                      colors = ButtonDefaults.buttonColors(
                        containerColor = if (equipped) Color(0xFF38BDF8) else if (owned) Color(0xFF39FF14) else Color(0xFFFACC15),
                        contentColor = Color.Black,
                      ),
                    ) {
                      Text(
                        when {
                          equipped -> "EQUIPPED"
                          owned -> "RIDE"
                          else -> "BUY $${rig.price}"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp,
                      )
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // =========================================================================
    // MODAL 2: TOWN GPS DIRECTORY (FAST-TRAVEL / ROUTE TO ANY SHOP OR HOUSE)
    // =========================================================================
    if (showTownDirectory) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xB8050914))
          .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xF50F172A),
          border = BorderStroke(1.5.dp, Color(0xFF38BDF8)),
          modifier = Modifier
            .fillMaxWidth(0.76f)
            .fillMaxHeight(0.84f)
            .padding(10.dp),
        ) {
          Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Text("VOLT TOWN DIRECTORY & GPS", color = Color(0xFF38BDF8), fontWeight = FontWeight.Black, fontSize = 16.sp)
              OutlinedButton(onClick = { showTownDirectory = false }) { Text("Close") }
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              items(TOWN_POIS, key = { it.id }) { poi ->
                val tagColor = when (poi.type) {
                  "CHARGE" -> Color(0xFF39FF14)
                  "REPAIR" -> Color(0xFF38BDF8)
                  "BIKE_SHOP" -> Color(0xFF22C55E)
                  "STORE" -> Color(0xFFF59E0B)
                  else -> Color(0xFFF43F5E)
                }
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xFF1E293B),
                  border = BorderStroke(1.dp, tagColor.copy(alpha = 0.45f)),
                ) {
                  Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(Modifier.weight(1f)) {
                      Text(poi.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                      Text(poi.type.replace('_', ' '), color = tagColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      OutlinedButton(
                        onClick = {
                          pushJs("window.VoltTown && window.VoltTown.setMissionTarget('${poi.id}', 0x38bdf8);")
                          toastBanner = "GPS Beacon set to ${poi.name}."
                          showTownDirectory = false
                        },
                      ) { Text("Pin GPS", fontSize = 11.sp) }
                      Button(
                        onClick = {
                          pushJs("window.VoltTown && window.VoltTown.teleportTo('${poi.id}');")
                          toastBanner = "Arrived at ${poi.name}."
                          showTownDirectory = false
                        },
                      ) { Text("Ride Here", fontSize = 11.sp) }
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    // =========================================================================
    // MODAL 3: PEV KNOWLEDGE CERTIFICATION TEST
    // =========================================================================
    if (showKnowledgeTest) {
      Surface(
        color = Color(0xF5050814),
        modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding(),
      ) {
        Column(Modifier.fillMaxSize().padding(12.dp)) {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("PEV KNOWLEDGE & CERTIFICATION TEST", color = Color(0xFFE879F9), fontWeight = FontWeight.Black)
            OutlinedButton(onClick = { showKnowledgeTest = false }) { Text("Back to Town") }
          }
          Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.fillMaxSize().widthIn(max = 760.dp)) {
              PevKnowledgeTestView(
                activeVehicleName = activeRig.name,
                activeVoltage = 72,
                onShareScoreToBoard = { scorePct, _, _ ->
                  onShareHighScore(scorePct * 100, milesRidden.coerceAtLeast(1.0))
                },
              )
            }
          }
        }
      }
    }

    // =========================================================================
    // MODAL 4: PAUSE & SHARE OVERLAY
    // =========================================================================
    if (paused) {
      Box(
        modifier = Modifier.fillMaxSize().background(Color(0xB8050914)),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xF50F172A),
          border = BorderStroke(1.5.dp, Color(0xFF39FF14)),
          modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(0.7f),
        ) {
          Column(
            Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text("VOLT TOWN SANDBOX — PAUSED", color = Color(0xFF39FF14), fontWeight = FontWeight.Black, fontSize = 16.sp)
            Text(
              "Pilot $callsign • ${activeRig.name}\nCash: $$voltCash • Deliveries: $deliveriesDone • ${"%.2f".format(distDisplay)} $distLbl",
              color = Color.White,
              fontSize = 12.sp,
            )
            Button(
              onClick = { paused = false },
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF39FF14), contentColor = Color.Black),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("volt_town_resume_btn"),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Resume Riding", fontWeight = FontWeight.Black)
            }
            if (totalScore > 0 || milesRidden >= 0.1) {
              OutlinedButton(
                onClick = {
                  onShareHighScore(totalScore.coerceAtLeast(voltCash * 5), milesRidden)
                  toastBanner = "Shared Volt Town stats to Porch Talk!"
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
              ) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Post Volt Town Score to Porch Talk")
              }
            }
            OutlinedButton(
              onClick = onBack,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("volt_town_exit_btn"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Exit to Studio")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HudCircleBtn(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDesc: String,
  tint: Color,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = CircleShape,
    color = Color(0xCC0B1324),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.6f)),
    modifier = Modifier.size(48.dp).testTag(tag),
  ) {
    IconButton(onClick = onClick) {
      Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(22.dp))
    }
  }
}

@Composable
private fun HoldControlPad(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector?,
  accent: Color,
  active: Boolean,
  large: Boolean = false,
  tag: String,
  onHoldChanged: (Boolean) -> Unit,
) {
  val widthDp = if (large) 86.dp else 72.dp
  val heightDp = if (large) 76.dp else 64.dp
  Surface(
    shape = RoundedCornerShape(18.dp),
    color = if (active) accent.copy(alpha = 0.85f) else Color(0xB80B1324),
    border = BorderStroke(1.5.dp, accent.copy(alpha = if (active) 1f else 0.72f)),
    modifier = Modifier
      .size(width = widthDp, height = heightDp)
      .clip(RoundedCornerShape(18.dp))
      .testTag(tag)
      .pointerInput(tag) {
        awaitEachGesture {
          awaitFirstDown(requireUnconsumed = false)
          onHoldChanged(true)
          waitForUpOrCancellation()
          onHoldChanged(false)
        }
      },
  ) {
    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      if (icon != null) {
        Icon(
          icon,
          contentDescription = label,
          tint = if (active) Color.Black else accent,
          modifier = Modifier.size(26.dp),
        )
      }
      Text(
        text = label,
        color = if (active) Color.Black else Color.White,
        fontWeight = FontWeight.Black,
        fontSize = if (large) 13.sp else 10.sp,
      )
    }
  }
}

@Composable
private fun TownMinimapCanvas(
  playerX: Float,
  playerZ: Float,
  headingDeg: Float,
  targetPoiId: String?,
) {
  Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
    val w = size.width
    val h = size.height
    fun mapX(wx: Float): Float = ((wx + 125f) / 250f).coerceIn(0f, 1f) * w
    fun mapY(wz: Float): Float = ((wz + 125f) / 250f).coerceIn(0f, 1f) * h

    // Draw town roads grid
    val roadCol = Color(0xFF475569)
    for (r in listOf(-60f, 0f, 60f)) {
      drawLine(roadCol, Offset(0f, mapY(r)), Offset(w, mapY(r)), strokeWidth = 5f)
      drawLine(roadCol, Offset(mapX(r), 0f), Offset(mapX(r), h), strokeWidth = 5f)
    }

    // Draw all Town POIs
    for (poi in TOWN_POIS) {
      val c = when (poi.type) {
        "CHARGE" -> Color(0xFF39FF14)
        "REPAIR" -> Color(0xFF38BDF8)
        "BIKE_SHOP" -> Color(0xFF22C55E)
        "STORE" -> Color(0xFFF59E0B)
        else -> Color(0xFFF43F5E)
      }
      val px = mapX(poi.x)
      val py = mapY(poi.z)
      drawCircle(c, radius = if (poi.id == targetPoiId) 4.8f else 3.0f, center = Offset(px, py))
      if (poi.id == targetPoiId) {
        drawCircle(Color.White, radius = 7.5f, center = Offset(px, py), style = Stroke(width = 1.6f))
      }
    }

    // Draw player heading arrow
    val ux = mapX(playerX)
    val uy = mapY(playerZ)
    val rad = (headingDeg * PI / 180.0)
    val dx = sin(rad).toFloat()
    val dy = -cos(rad).toFloat()
    val tip = Offset(ux + dx * 7f, uy + dy * 7f)
    val left = Offset(ux - dx * 4f - dy * 4.5f, uy - dy * 4f + dx * 4.5f)
    val right = Offset(ux - dx * 4f + dy * 4.5f, uy - dy * 4f - dx * 4.5f)
    val path = Path().apply {
      moveTo(tip.x, tip.y)
      lineTo(left.x, left.y)
      lineTo(right.x, right.y)
      close()
    }
    drawPath(path, color = Color.White)
  }
}
