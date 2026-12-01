package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ElectricBike
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.webkit.WebViewAssetLoader
import com.example.R
import com.example.core.PevBatteryPhysics
import com.example.data.VoltOnlinePlayer
import com.example.data.VoltTownMultiplayerClient
import com.example.hardware.VoiceAudioManager
import com.example.hardware.VoltCountyPevAudioEngine
import com.example.ui.components.distUnitLabel
import com.example.ui.components.formatDistValue
import com.example.ui.components.formatSpeedValue
import com.example.ui.components.speedUnitLabel
import com.example.ui.theme.LocalTacticalSettings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.json.JSONArray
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
  // Downtown Volt Town Core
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
  // East Riverfront District (Across Mill Creek Steel Bridge)
  TownPoi("store_riverbend", "STORE", "Riverbend General & Bait", 224f, -12.2f),
  TownPoi("charge_river", "CHARGE", "Creekside Solar Fast Charge", 224f, 16.4f),
  TownPoi("house_river", "HOUSE", "Riverside Timber Cabin", 224f, -69.3f),
  TownPoi("house_bluff", "HOUSE", "Bluffview River Estate", 224f, 69.3f),
  // West Farmland & Trailhead District
  TownPoi("store_farm", "STORE", "Valley Farm & Feed Market", -224f, -12.2f),
  TownPoi("repair_west", "REPAIR", "Trailhead Wrench Garage", -224f, 11.7f),
  TownPoi("house_orchard", "HOUSE", "Orchard Farmhouse", -224f, -69.3f),
  TownPoi("house_barn", "HOUSE", "Red Barn Homestead", -224f, 69.3f),
  // North Ridge Highway District
  TownPoi("store_lumber", "STORE", "Pine Valley Lumber & Supply", -34f, -172.2f),
  TownPoi("charge_summit", "CHARGE", "Summit Overlook Super-Hub", 34f, -177.6f),
  TownPoi("house_eagle", "HOUSE", "Eagle Creek Lodge", -102f, -174.3f),
  // South Route 9 Highway District
  TownPoi("bike_shop_south", "BIKE_SHOP", "Route 9 Moto Outfitter", -34f, 172.2f),
  TownPoi("charge_south", "CHARGE", "Route 9 Travel Charge Plaza", 34f, 176.4f),
  TownPoi("house_willow", "HOUSE", "Willow Creek Manor", -102f, 174.3f),
  // County Parks & Scenic Trailheads
  TownPoi("park_riverfront", "PARK", "Riverfront Greenway Park", 168f, -69f),
  TownPoi("park_pinecrest", "PARK", "Pinecrest Trailhead Park", -132f, 121f),
  TownPoi("park_oakhollow", "PARK", "Oak Hollow Pond & Park", 64f, 271f),
  // Shady Pines Mobile & Manufactured Home Park (SW County)
  TownPoi("mobile_shady1", "HOUSE", "Shady Pines Lot 1 (Single-Wide)", -242f, 244.7f),
  TownPoi("mobile_shady2", "HOUSE", "Shady Pines Lot 2 (Single-Wide)", -282f, 244.7f),
  TownPoi("mobile_shady3", "HOUSE", "Shady Pines Lot 3 (Single-Wide)", -322f, 244.7f),
  TownPoi("mfg_shady4", "HOUSE", "Shady Pines Lot 4 (Double-Wide Mfg)", -248f, 265.1f),
  TownPoi("mfg_shady5", "HOUSE", "Shady Pines Lot 5 (Double-Wide Mfg)", -298f, 265.1f),
  // Creekview Manufactured & Mobile Estates (NE County)
  TownPoi("mfg_creek1", "HOUSE", "Creekview Lot A (Manufactured Home)", 245f, -220.9f),
  TownPoi("mfg_creek2", "HOUSE", "Creekview Lot B (Manufactured Home)", 298f, -220.9f),
  TownPoi("mobile_creek3", "HOUSE", "Creekview Lot C (Single-Wide Mobile)", 245f, -241.3f),
  TownPoi("mobile_creek4", "HOUSE", "Creekview Lot D (Single-Wide Mobile)", 292f, -241.3f),
  // Outer County Ring Districts
  TownPoi("store_north_outpost", "STORE", "Timberline Trail Outpost", -285f, -352.2f),
  TownPoi("charge_north_loop", "CHARGE", "North County Megacharger", 270f, -353.6f),
  TownPoi("repair_east_ridge", "REPAIR", "East Ridge PEV Fabricators", 355f, 14.2f),
  TownPoi("house_west_pine", "HOUSE", "West Pine Log Ranch", -412f, -39.3f),
  TownPoi("house_south_valley", "HOUSE", "South Valley Homestead", 265f, 353.3f),
  // Pine Lake & Marina Resort (Deep NW County)
  TownPoi("park_pinelake", "PARK", "Pine Lake & Marina Boardwalk", -620f, -580f),
  TownPoi("store_marina", "STORE", "Pine Lake Bait & Tackle", -695f, -535f),
  TownPoi("charge_marina", "CHARGE", "Lakeside Solar Fast-Charge", -555f, -535f),
  TownPoi("house_lakehouse1", "HOUSE", "Pine Lake Cedar Chalet", -765f, -640f),
  TownPoi("house_lakehouse2", "HOUSE", "Cove Dockside Cabin", -545f, -685f),
  // Volt County Regional Airstrip (Deep SE County)
  TownPoi("park_airstrip", "PARK", "Volt County Airstrip & Trails", 620f, 560f),
  TownPoi("repair_hangar", "REPAIR", "Hangar 4 Aviation & PEV Shop", 690f, 510f),
  TownPoi("charge_airstrip", "CHARGE", "Runway Solar Superhub", 560f, 510f),
  TownPoi("store_airfield", "STORE", "Propwash Aero Cafe & Mart", 620f, 645f),
  // Eagle Summit Overlook 4th Park (Deep NE County)
  TownPoi("park_overlook", "PARK", "Eagle Summit Overlook Park", 640f, -600f),
  TownPoi("house_summit_chalet", "HOUSE", "Eagle Summit Panorama Lodge", 725f, -660f),
  // Sunset Ridge Manufactured & Mobile Home Park (Deep SW County)
  TownPoi("mfg_sunset1", "HOUSE", "Sunset Ridge Double-Wide 1", -700f, 580f),
  TownPoi("mfg_sunset2", "HOUSE", "Sunset Ridge Double-Wide 2", -770f, 580f),
  TownPoi("mobile_sunset3", "HOUSE", "Sunset Ridge Single-Wide 3", -700f, 622f),
  // Deep County Outer Highway 9 Homesteads & Markets
  TownPoi("house_deep_west", "HOUSE", "Cottonwood Creek Homestead", -815f, 45f),
  TownPoi("store_east_gate", "STORE", "East Valley Country Market", 780f, -35f),
  TownPoi("house_east_ranch", "HOUSE", "Whispering Pines Estate", 815f, 185f),
  TownPoi("charge_south_loop", "CHARGE", "South County Hwy 9 Charger", 0f, 755f),
  TownPoi("house_south_farm", "HOUSE", "Copper Creek Farmhouse", -125f, 795f),
)

private val DEALERSHIP_RIGS = listOf(
  DealershipRig(
    id = "ebike_fat",
    name = "Aventon Aventure.2 Fat eBike",
    blueprintType = "EBIKE_FAT_ALLTERRAIN",
    topMph = 32,
    price = 0,
    bodyRgb = "[45, 79, 56]",
    accentRgb = "[184, 192, 204]",
    specs = "48V 15Ah • 32 MPH • All-Terrain Town Cruiser",
  ),
  DealershipRig(
    id = "emoto_surron",
    name = "Sur-Ron Ultra Bee eMoto",
    blueprintType = "EMOTO_MX_DIRT",
    topMph = 46,
    price = 0,
    bodyRgb = "[28, 31, 38]",
    accentRgb = "[234, 179, 8]",
    specs = "74V 55Ah • 46 MPH • Trail & Street Dual-Sport",
  ),
  DealershipRig(
    id = "scooter_hyper",
    name = "Dualtron X Limited Hyper",
    blueprintType = "SCOOTER_DUAL_STEM_OFFROAD",
    topMph = 56,
    price = 180,
    bodyRgb = "[28, 31, 38]",
    accentRgb = "[185, 28, 28]",
    specs = "84V 60Ah • 56 MPH • Dual-Motor Street Rocket",
  ),
  DealershipRig(
    id = "scrambler_onyx",
    name = "Onyx RCR 72V Cafe Racer",
    blueprintType = "EBIKE_SCRAMBLER_MOPED",
    topMph = 54,
    price = 240,
    bodyRgb = "[71, 78, 89]",
    accentRgb = "[212, 175, 55]",
    specs = "72V 41Ah • 54 MPH • Classic Town Cafe Racer",
  ),
  DealershipRig(
    id = "euc_sherman",
    name = "Veteran Sherman-L EUC",
    blueprintType = "EUC_ARMORED_ROLLCAGE",
    topMph = 52,
    price = 320,
    bodyRgb = "[71, 78, 89]",
    accentRgb = "[212, 175, 55]",
    specs = "151V 4000Wh • 52 MPH • Long-Range Self-Balancing",
  ),
  DealershipRig(
    id = "stealth_bomber",
    name = "Stealth B-52 Bomber Pro",
    blueprintType = "EMOTO_STEALTH_MONOCOQUE",
    topMph = 64,
    price = 450,
    bodyRgb = "[28, 31, 38]",
    accentRgb = "[185, 28, 28]",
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
  val view = LocalView.current
  val haptics = LocalHapticFeedback.current
  val settings = LocalTacticalSettings.current
  val distUnit = settings.distanceUnit
  val spdUnit = speedUnitLabel(distUnit)
  val distLbl = distUnitLabel(distUnit)

  // Force Landscape + True Immersive Fullscreen while playing Volt County, restoring cleanly on exit
  DisposableEffect(Unit) {
    val act = ctx.findActivity()
    val prevOrientation = act?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
    val window = act?.window
    val controller = if (window != null) WindowCompat.getInsetsController(window, view) else null
    controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    controller?.hide(WindowInsetsCompat.Type.systemBars())
    onDispose {
      controller?.show(WindowInsetsCompat.Type.systemBars())
      act?.requestedOrientation = prevOrientation
    }
  }

  val pevAudio = remember { VoltCountyPevAudioEngine() }
  var audioMuted by remember { mutableStateOf(false) }
  DisposableEffect(Unit) {
    pevAudio.start()
    onDispose { pevAudio.stop() }
  }

  var webViewRef by remember { mutableStateOf<WebView?>(null) }
  var paused by remember { mutableStateOf(false) }
  var showDealership by remember { mutableStateOf(false) }
  var showTownDirectory by remember { mutableStateOf(false) }
  var showKnowledgeTest by remember { mutableStateOf(false) }
  var showMultiplayerLobby by remember { mutableStateOf(false) }
  var multiplayerEnabled by remember { mutableStateOf(true) }
  var activeRoomCode by remember { mutableStateOf("VOLT_PUBLIC") }
  var roomCodeDraft by remember { mutableStateOf("VOLT_PUBLIC") }
  val multiplayerClient = remember(ctx) { VoltTownMultiplayerClient(ctx) }
  val remotePlayers by multiplayerClient.remotePlayers.collectAsStateWithLifecycle()
  val mpStatusLabel by multiplayerClient.statusLabel.collectAsStateWithLifecycle()
  val mpOnlineReady by multiplayerClient.isOnlineReady.collectAsStateWithLifecycle()
  var timeOfDay by remember { mutableStateOf("DAY") }
  var weatherMode by remember { mutableStateOf("CLEAR") }
  var camModeIdx by remember { mutableIntStateOf(0) } // 0=CHASE, 1=FPV 1ST-PERSON, 2=FORK, 3=DRONE
  var highBeamOn by remember { mutableStateOf(false) }
  var cruiseOn by remember { mutableStateOf(false) }
  var showQuickTools by remember { mutableStateOf(false) }
  var liveWatts by remember { mutableIntStateOf(0) }
  var bestTrapMph by remember { mutableIntStateOf(0) }
  var lastTrapSeq by remember { mutableIntStateOf(0) }

  // Purchasable hardware performance upgrades wired into 3D physics
  var batteryPackTier by remember { mutableIntStateOf(0) } // +40% range per tier
  var ceramicBrakeTier by remember { mutableIntStateOf(0) } // +30% stopping power
  var knobbyTireTier by remember { mutableIntStateOf(0) } // +20% grip & accel
  var regenInverterTier by remember { mutableIntStateOf(0) } // +55% regen brake recovery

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
  var toastBanner by remember { mutableStateOf("Welcome to Volt County! Tap CAM for 1st-Person FPV • Pickup at ${makeNextDelivery(0).storeName}.") }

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
    val oemFinish = Pev3dEngine.finishForModel(rig.name, "", 72)
    val variant = when (rig.id) {
      "ebike_fat" -> "AVENTON_AVENTURE2"
      "emoto_surron" -> "SURRON_ULTRA_BEE"
      "scooter_hyper" -> "DUALTRON_X_TITAN"
      "scrambler_onyx" -> "ONYX_RCR_CAFE"
      "euc_sherman" -> "VETERAN_SHERMAN_L"
      else -> "STEALTH_B52"
    }
    val hasWood = rig.id == "scrambler_onyx" || oemFinish.hasWoodTank
    val hasRollCage = rig.id == "euc_sherman" || oemFinish.hasRollCage
    val hasDualHl = rig.id == "scooter_hyper" || oemFinish.hasDualHeadlights
    val hasRgb = rig.id == "scooter_hyper" || oemFinish.hasRgbDeckStrip
    val seatRgb = if (rig.id == "scrambler_onyx") "[92, 58, 33]" else "[24, 26, 32]"
    val safeName = rig.name.replace("'", "")
    val cfg = """{"modelName":"$safeName","variant":"$variant","blueprintType":"${rig.blueprintType}","bodyRgb":${rig.bodyRgb},"accentRgb":${rig.accentRgb},"caliperRgb":[220,38,38],"secondaryRgb":[55,62,74],"frameRgb":[32,36,44],"seatRgb":$seatRgb,"rimRgb":[30,34,42],"paintMetallic":${oemFinish.paintMetallic},"hasWoodTank":$hasWood,"hasRollCage":$hasRollCage,"hasDualHeadlights":$hasDualHl,"hasRgbDeckStrip":$hasRgb,"hasRearRack":${rig.id == "ebike_fat" || oemFinish.hasRearRack},"wheelbaseMm":${oemFinish.wheelbaseMm},"frontWheelIn":${oemFinish.frontWheelIn},"rearWheelIn":${oemFinish.rearWheelIn},"tireWidthMm":${oemFinish.tireWidthMm},"seatHeightMm":${oemFinish.seatHeightMm},"groundClearanceMm":${oemFinish.groundClearanceMm},"rakeAngleDeg":${oemFinish.rakeAngleDeg},"barWidthMm":${oemFinish.barWidthMm},"deckHeightMm":${oemFinish.deckHeightMm},"pedalHeightMm":${oemFinish.pedalHeightMm},"frameStyle":"${oemFinish.frameStyle}","forkStyle":"${oemFinish.forkStyle}"}"""
    pushJs("window.VoltTown && window.VoltTown.setVehicle('$cfg', ${rig.topMph + bonusMph});")
  }

  fun syncUpgradesToEngine() {
    val batMult = 1.0 + batteryPackTier * 0.40
    val brkMult = 1.0 + ceramicBrakeTier * 0.30
    val gripMult = 1.0 + knobbyTireTier * 0.20
    val regenMult = 1.0 + regenInverterTier * 0.55
    pushJs("window.VoltTown && window.VoltTown.setUpgrades($batMult,$brkMult,$gripMult,$regenMult);")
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

  LaunchedEffect(paused, showDealership, showTownDirectory, showKnowledgeTest, showMultiplayerLobby, audioMuted) {
    val freeze = paused || showDealership || showTownDirectory || showKnowledgeTest || showMultiplayerLobby
    pevAudio.setMuted(audioMuted || freeze)
    pushJs("window.VoltTown && window.VoltTown.setPaused(${if (freeze) "true" else "false"});")
  }

  // Live Firestore Multiplayer lifecycle
  DisposableEffect(multiplayerEnabled, activeRoomCode) {
    if (multiplayerEnabled) {
      multiplayerClient.startListening(activeRoomCode)
    } else {
      multiplayerClient.leaveRoomAndStop()
    }
    onDispose {
      multiplayerClient.leaveRoomAndStop()
    }
  }

  // Push remote live players into the 3D WebGL engine whenever they move
  LaunchedEffect(remotePlayers, webViewRef) {
    val arr = JSONArray()
    remotePlayers.forEach { rp ->
      arr.put(
        JSONObject().apply {
          put("uid", rp.uid)
          put("callsign", rp.callsign)
          put("x", rp.x.toDouble())
          put("z", rp.z.toDouble())
          put("headingDeg", rp.headingDeg.toDouble())
          put("speedMph", rp.speedMph.toDouble())
          put("blueprintType", rp.blueprintType)
          put("rigName", rp.rigName)
        }
      )
    }
    val quoted = JSONObject.quote(arr.toString())
    pushJs("window.VoltTown && window.VoltTown.syncRemotePlayers($quoted);")
  }

  LaunchedEffect(activeMission) {
    syncMissionBeacon(activeMission)
  }

  BackHandler {
    when {
      showMultiplayerLobby -> showMultiplayerLobby = false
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
          toastBanner = "$nearPoiName — No active package for this home right now."
        }
      }
      "PARK" -> {
        pushJs("window.VoltTown && window.VoltTown.refillBattery();")
        totalScore += 50
        toastBanner = "Enjoyed the trails & solar rest stop at $nearPoiName! Battery topped off (+50 pts)."
        voiceAudio.playTouchSound(settings.touchSoundsEnabled, settings.touchSoundPack, VoiceAudioManager.TouchCue.SUCCESS_CHIME, settings.globalVolume)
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
            loadsImagesAutomatically = true
            blockNetworkImage = false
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
                    camModeIdx = o.optInt("camMode", camModeIdx)
                    liveWatts = o.optInt("watts", 0)
                    cruiseOn = o.optBoolean("cruiseOn", false)
                    highBeamOn = o.optBoolean("highBeam", highBeamOn)
                    val isRough = weatherMode == "RAIN" ||
                      currentStreet.contains("Trail", ignoreCase = true) ||
                      currentStreet.contains("Park", ignoreCase = true) ||
                      currentStreet.contains("Open", ignoreCase = true)
                    pevAudio.setTelemetry(
                      speedMph = speedMph.toFloat(),
                      throttle = if (throttleHeld || cruiseOn) 1f else 0f,
                      brake = if (brakeHeld) 1f else 0f,
                      boost = boostHeld,
                      roughSurface = isRough,
                    )
                    if (multiplayerEnabled) {
                      multiplayerClient.publishStateThrottled(
                        callsign = callsign,
                        x = playerX,
                        z = playerZ,
                        headingDeg = headingDeg,
                        speedMph = speedMph.toFloat(),
                        blueprintType = activeRig.blueprintType,
                        rigName = activeRig.name,
                      )
                    }
                    val tSeq = o.optInt("trapSeq", 0)
                    if (tSeq > lastTrapSeq) {
                      lastTrapSeq = tSeq
                      val tMph = o.optInt("trapMph", 0)
                      val tName = o.optString("trapName", "Speed Trap")
                      val bonus = (tMph / 2).coerceIn(10, 60)
                      voltCash += bonus
                      totalScore += tMph * 5
                      if (tMph > bestTrapMph) bestTrapMph = tMph
                      toastBanner = "RADAR TRAP: $tMph MPH at $tName! +$$bonus Speed Bonus!"
                      voiceAudio.playTouchSound(settings.touchSoundsEnabled, settings.touchSoundPack, VoiceAudioManager.TouchCue.SUCCESS_CHIME, settings.globalVolume)
                    }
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
              syncUpgradesToEngine()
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
    // LANDSCAPE HUD OVERLAY — SLEEK UNOBSTRUCTED MOTORSPORT TOP BAR
    // =========================================================================
    Row(
      modifier = Modifier
        .align(Alignment.TopCenter)
        .fillMaxWidth()
        .safeDrawingPadding()
        .padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      // TOP-LEFT: COMPACT 86dp MINIMAP + SINGLE-LINE STREET BADGE
      Column(
        modifier = Modifier.width(86.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = Color(0xCC0B1324),
          border = BorderStroke(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
          modifier = Modifier
            .size(86.dp)
            .clickable { showTownDirectory = true }
            .testTag("volt_town_minimap"),
        ) {
          TownMinimapCanvas(
            playerX = playerX,
            playerZ = playerZ,
            headingDeg = headingDeg,
            targetPoiId = activeMission?.let { if (it.pickedUp) it.houseId else it.storeId },
            remotePlayers = remotePlayers,
          )
        }
        Surface(
          shape = RoundedCornerShape(7.dp),
          color = Color(0xD00B1324),
          border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.rural_erides_icon),
              contentDescription = "Rural ERides GO Logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(13.dp).clip(CircleShape),
            )
            Text(
              text = currentStreet,
              color = Color(0xFF38BDF8),
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      // TOP-CENTER: SINGLE-LINE FROSTED TELEMETRY STRIP (NEVER WRAPS OVER RIDER) + COMPACT MISSION PILL
      Column(
        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(11.dp),
          color = Color(0xCC09101E),
          border = BorderStroke(1.dp, Color(0xFF39FF14).copy(alpha = 0.50f)),
        ) {
          Row(
            modifier = Modifier
              .horizontalScroll(rememberScrollState())
              .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              "${"%.0f".format(speedDisplay)} $spdUnit",
              color = Color(0xFF39FF14),
              fontWeight = FontWeight.Black,
              fontSize = 13.5.sp,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              "BAT ${batteryPct.toInt()}%",
              color = if (batteryPct < 25) Color(0xFFF43F5E) else Color(0xFF4ADE80),
              fontWeight = FontWeight.Bold,
              fontSize = 11.sp,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              if (liveWatts < 0) "+${-liveWatts}W" else "${liveWatts}W",
              color = if (liveWatts < 0) Color(0xFF22C55E) else Color(0xFF38BDF8),
              fontWeight = FontWeight.Bold,
              fontSize = 10.5.sp,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              "$$voltCash",
              color = Color(0xFFFACC15),
              fontWeight = FontWeight.Black,
              fontSize = 11.5.sp,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              "${"%.1f".format(distDisplay)}$distLbl",
              color = Color.White,
              fontWeight = FontWeight.SemiBold,
              fontSize = 10.5.sp,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              "RIG ${durabilityPct}%",
              color = if (durabilityPct < 50) Color(0xFFF59E0B) else Color(0xFF93C5FD),
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              maxLines = 1,
              softWrap = false,
            )
            Text(
              "DEL $deliveriesDone${if (bestTrapMph > 0) " • ${bestTrapMph}MPH" else ""}",
              color = Color(0xFFD8B4FE),
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        activeMission?.let { m ->
          val stepText = if (!m.pickedUp) {
            "PICKUP: ${m.storeName} (${m.cargo})"
          } else {
            "DELIVER: ${m.houseName} (+$${m.rewardCash})"
          }
          val distTag = if (distToTargetM >= 0) " • ${distToTargetM}m" else ""
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = Color(0xBF0B1220),
            border = BorderStroke(0.9.dp, if (m.pickedUp) Color(0xFF39FF14) else Color(0xFFF59E0B)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = if (m.pickedUp) Icons.Default.LocalShipping else Icons.Default.Storefront,
                contentDescription = null,
                tint = if (m.pickedUp) Color(0xFF39FF14) else Color(0xFFF59E0B),
                modifier = Modifier.size(12.dp),
              )
              Text(
                text = "$stepText$distTag",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }

        if (toastBanner.isNotBlank()) {
          Surface(
            shape = RoundedCornerShape(7.dp),
            color = Color(0xA60B1220),
          ) {
            Text(
              text = toastBanner,
              color = Color(0xFFE2E8F0),
              fontSize = 9.5.sp,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
        }
      }

      // TOP-RIGHT: STREAMLINED SINGLE-ROW CONTROLS + EXPANDABLE QUICK TOOLS DRAWER
      Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
          val camLabel = when (camModeIdx) {
            1 -> "1ST PERSON"
            2 -> "FORK CAM"
            3 -> "DRONE"
            else -> "CHASE"
          }
          Surface(
            onClick = {
              camModeIdx = (camModeIdx + 1) % 4
              pushJs("window.VoltTown && window.VoltTown.setCameraMode($camModeIdx);")
              toastBanner = "Camera View: $camLabel"
            },
            shape = RoundedCornerShape(10.dp),
            color = if (camModeIdx == 1) Color(0xFF0EA5E9) else Color(0xCC0B1324),
            border = BorderStroke(1.dp, Color(0xFF38BDF8)),
            modifier = Modifier.height(38.dp).testTag("volt_town_cam_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.Videocam, contentDescription = "Switch Camera Mode", tint = if (camModeIdx == 1) Color.Black else Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
              Text(camLabel, color = if (camModeIdx == 1) Color.Black else Color.White, fontWeight = FontWeight.Black, fontSize = 9.5.sp, maxLines = 1, softWrap = false)
            }
          }
          Surface(
            onClick = { showMultiplayerLobby = true },
            shape = RoundedCornerShape(10.dp),
            color = if (mpOnlineReady && multiplayerEnabled) Color(0xD9052E16) else Color(0xCC0B1324),
            border = BorderStroke(1.dp, if (mpOnlineReady && multiplayerEnabled) Color(0xFF39FF14) else Color(0xFF94A3B8)),
            modifier = Modifier.height(38.dp).testTag("volt_town_online_btn"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(Icons.Default.Groups, contentDescription = "Online Multiplayer Lobby", tint = Color(0xFF39FF14), modifier = Modifier.size(15.dp))
              Text(
                if (multiplayerEnabled) "LIVE (${remotePlayers.size + 1})" else "SOLO",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 9.5.sp,
                maxLines = 1,
                softWrap = false,
              )
            }
          }
          HudCircleBtn(
            icon = Icons.Default.Map,
            contentDesc = "Town Locations Directory",
            tint = Color(0xFF39FF14),
            tag = "volt_town_map_btn",
            sizeDp = 38.dp,
          ) {
            showTownDirectory = true
          }
          HudCircleBtn(
            icon = Icons.Default.Tune,
            contentDesc = "Quick Tools (Weather, Time, Cruise, Horn, Quiz)",
            tint = if (showQuickTools) Color(0xFFFACC15) else Color(0xFF38BDF8),
            tag = "volt_town_tools_btn",
            sizeDp = 38.dp,
          ) {
            showQuickTools = !showQuickTools
          }
          HudCircleBtn(
            icon = Icons.Default.Pause,
            contentDesc = "Pause or Exit",
            tint = Color.White,
            tag = "volt_town_pause_btn",
            sizeDp = 38.dp,
          ) {
            paused = true
          }
        }

        if (showQuickTools) {
          Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            HudCircleBtn(
              icon = when (timeOfDay) {
                "SUNSET" -> Icons.Default.WbTwilight
                "NIGHT" -> Icons.Default.NightsStay
                else -> Icons.Default.WbSunny
              },
              contentDesc = "Cycle Day/Sunset/Night",
              tint = Color(0xFFFACC15),
              tag = "volt_town_time_btn",
              sizeDp = 38.dp,
            ) {
              timeOfDay = when (timeOfDay) {
                "DAY" -> "SUNSET"
                "SUNSET" -> "NIGHT"
                else -> "DAY"
              }
              pushJs("window.VoltTown && window.VoltTown.setTimeOfDay('$timeOfDay');")
            }
            HudCircleBtn(
              icon = Icons.Default.WaterDrop,
              contentDesc = "Toggle Rain Weather",
              tint = if (weatherMode == "RAIN") Color(0xFF38BDF8) else Color(0xFF94A3B8),
              tag = "volt_town_rain_btn",
              sizeDp = 38.dp,
            ) {
              weatherMode = if (weatherMode == "RAIN") "CLEAR" else "RAIN"
              pushJs("window.VoltTown && window.VoltTown.setWeather('$weatherMode');")
              toastBanner = if (weatherMode == "RAIN") "Rain storm rolling in — slick wet asphalt!" else "Skies cleared over Volt County."
            }
            HudCircleBtn(
              icon = Icons.Default.FlashlightOn,
              contentDesc = "Toggle High Beam Headlight",
              tint = if (highBeamOn) Color(0xFFFACC15) else Color(0xFF94A3B8),
              tag = "volt_town_beam_btn",
              sizeDp = 38.dp,
            ) {
              highBeamOn = !highBeamOn
              pushJs("window.VoltTown && window.VoltTown.setHighBeam(${if (highBeamOn) "true" else "false"});")
              toastBanner = if (highBeamOn) "High-Beam LED Headlight ON" else "Headlight Auto"
            }
            HudCircleBtn(
              icon = Icons.Default.Speed,
              contentDesc = "Toggle Cruise Control",
              tint = if (cruiseOn) Color(0xFF39FF14) else Color(0xFF94A3B8),
              tag = "volt_town_cruise_btn",
              sizeDp = 38.dp,
            ) {
              pushJs("window.VoltTown && window.VoltTown.toggleCruise();")
            }
            HudCircleBtn(
              icon = Icons.Default.Campaign,
              contentDesc = "Honk PEV Horn",
              tint = Color(0xFFF59E0B),
              tag = "volt_town_horn_btn",
              sizeDp = 38.dp,
            ) {
              pushJs("window.VoltTown && window.VoltTown.honkHorn();")
              voiceAudio.playTouchSound(settings.touchSoundsEnabled, settings.touchSoundPack, VoiceAudioManager.TouchCue.ACTION_CONFIRM, settings.globalVolume)
              toastBanner = "BEEP-BEEP! Nearby traffic yielded."
            }
            HudCircleBtn(
              icon = if (audioMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
              contentDesc = if (audioMuted) "Unmute PEV Motor Audio" else "Mute PEV Motor Audio",
              tint = if (audioMuted) Color(0xFF94A3B8) else Color(0xFF39FF14),
              tag = "volt_town_audio_btn",
              sizeDp = 38.dp,
            ) {
              audioMuted = !audioMuted
              toastBanner = if (audioMuted) "PEV Motor & Wind Audio Muted" else "PEV Motor & Wind Audio Active"
            }
            HudCircleBtn(
              icon = Icons.Default.Quiz,
              contentDesc = "PEV Knowledge Test",
              tint = Color(0xFFE879F9),
              tag = "volt_town_quiz_btn",
              sizeDp = 38.dp,
            ) {
              showKnowledgeTest = true
            }
          }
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
        "PARK" -> Triple("SOLAR PARK REST & CHARGE", Color(0xFF10B981), Icons.Default.Park)
        else -> Triple("INTERACT", Color(0xFF38BDF8), Icons.Default.Storefront)
      }

      Button(
        onClick = { interactWithNearbyPoi() },
        colors = ButtonDefaults.buttonColors(containerColor = ctaColor, contentColor = Color.Black),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .safeDrawingPadding()
          .padding(bottom = 14.dp)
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
        .safeDrawingPadding()
        .padding(start = 16.dp, bottom = 14.dp),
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
        .safeDrawingPadding()
        .padding(end = 16.dp, bottom = 14.dp),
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
              item {
                Spacer(Modifier.height(6.dp))
                Text("PERFORMANCE HARDWARE UPGRADES (APPLIES LIVE TO PHYSICS)", color = Color(0xFF38BDF8), fontWeight = FontWeight.Black, fontSize = 12.sp)
              }
              item {
                val upgrades = listOf(
                  Triple("21700 Long-Range Battery Pack (Lv $batteryPackTier/3)", "+40% real range per tier • $90", Pair(90, batteryPackTier < 3)),
                  Triple("4-Piston Ceramic Hydraulic Brakes (Lv $ceramicBrakeTier/3)", "+30% stopping force & wet control • $75", Pair(75, ceramicBrakeTier < 3)),
                  Triple("Knobby Trail Tires & Suspension (Lv $knobbyTireTier/3)", "+20% cornering grip & launch accel • $85", Pair(85, knobbyTireTier < 3)),
                  Triple("Pro Sine-Wave Regen Inverter (Lv $regenInverterTier/3)", "+55% battery recovery on braking • $95", Pair(95, regenInverterTier < 3)),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  upgrades.forEachIndexed { idx, (title, sub, costAvail) ->
                    val (cost, canBuy) = costAvail
                    Surface(
                      shape = RoundedCornerShape(10.dp),
                      color = Color(0xFF1E293B),
                      border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.25f)),
                    ) {
                      Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                          Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                          Text(sub, color = Color(0xFF94A3B8), fontSize = 10.sp)
                        }
                        Button(
                          enabled = canBuy && voltCash >= cost,
                          onClick = {
                            voltCash -= cost
                            when (idx) {
                              0 -> batteryPackTier++
                              1 -> ceramicBrakeTier++
                              2 -> knobbyTireTier++
                              3 -> regenInverterTier++
                            }
                            syncUpgradesToEngine()
                            toastBanner = "Installed $title (-$$cost)!"
                          },
                          colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color.Black),
                        ) {
                          Text(if (!canBuy) "MAX" else "INSTALL $$cost", fontWeight = FontWeight.Black, fontSize = 10.sp)
                        }
                      }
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
                  "PARK" -> Color(0xFF10B981)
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
    // MODAL 3B: LIVE ONLINE MULTIPLAYER LOBBY (REAL FIRESTORE CO-OP RIDE TOGETHER)
    // =========================================================================
    if (showMultiplayerLobby) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xC0050914))
          .clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color(0xF50F172A),
          border = BorderStroke(1.5.dp, Color(0xFF39FF14)),
          modifier = Modifier
            .fillMaxWidth(0.80f)
            .fillMaxHeight(0.86f)
            .padding(10.dp),
        ) {
          Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Image(
                  painter = painterResource(id = R.drawable.rural_erides_icon),
                  contentDescription = "Rural ERides GO",
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(38.dp).clip(CircleShape),
                )
                Column {
                  Text("VOLT COUNTY ONLINE MULTIPLAYER", color = Color(0xFF39FF14), fontWeight = FontWeight.Black, fontSize = 15.sp)
                  Text("$mpStatusLabel • ${remotePlayers.size + 1} rider(s) in room", color = Color(0xFF38BDF8), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
              }
              OutlinedButton(onClick = { showMultiplayerLobby = false }) { Text("Close") }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              OutlinedTextField(
                value = roomCodeDraft,
                onValueChange = { roomCodeDraft = it.uppercase().take(18) },
                label = { Text("Lobby / Crew Room Code", fontSize = 11.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = {
                  activeRoomCode = VoltTownMultiplayerClient.sanitizeRoomCode(roomCodeDraft)
                  roomCodeDraft = activeRoomCode
                  multiplayerEnabled = true
                  toastBanner = "Joined live online room: $activeRoomCode"
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF39FF14), contentColor = Color.Black),
              ) { Text("JOIN ROOM", fontWeight = FontWeight.Black, fontSize = 11.sp) }
              OutlinedButton(
                onClick = {
                  val invite = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(
                      Intent.EXTRA_TEXT,
                      "Join me online in Rural ERides GO — Volt County! Open Volt Game -> Online Lobby -> Enter Room Code: $activeRoomCode (Pilot @$callsign)",
                    )
                  }
                  ctx.startActivity(Intent.createChooser(invite, "Invite Friends to Volt County"))
                },
              ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Invite", fontSize = 11.sp)
              }
            }

            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              if (!mpOnlineReady) {
                item {
                  Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF1E293B)) {
                    Text(
                      "Sign in with Google / verified email in Settings to broadcast your live PEV position and ride together with other real players in real time.",
                      color = Color(0xFFE2E8F0),
                      fontSize = 12.sp,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                }
              } else if (remotePlayers.isEmpty()) {
                item {
                  Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFF1E293B)) {
                    Text(
                      "You are live in room $activeRoomCode! Tap Invite above to send your room code to friends — as soon as they join, their real 3D PEV & callsign appear on the roads and minimap.",
                      color = Color(0xFFE2E8F0),
                      fontSize = 12.sp,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                }
              }
              items(remotePlayers, key = { it.uid }) { rp ->
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = Color(0xFF1E293B),
                  border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f)),
                ) {
                  Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(Modifier.weight(1f)) {
                      Text("@${rp.callsign} • ONLINE", color = Color(0xFF39FF14), fontWeight = FontWeight.Black, fontSize = 13.sp)
                      Text("${rp.rigName} • ${rp.speedMph.toInt()} MPH", color = Color(0xFF94A3B8), fontSize = 11.sp)
                    }
                    Button(
                      onClick = {
                        pushJs("window.VoltTown && window.VoltTown.teleportToCoords(${rp.x + 3.5f}, ${rp.z + 3.5f});")
                        toastBanner = "Joined @${rp.callsign} on the road!"
                        showMultiplayerLobby = false
                      },
                      colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8), contentColor = Color.Black),
                    ) { Text("RIDE TO FRIEND", fontWeight = FontWeight.Black, fontSize = 10.sp) }
                  }
                }
              }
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
            Image(
              painter = painterResource(id = R.drawable.rural_erides_icon),
              contentDescription = "Rural ERides GO Logo",
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(56.dp).clip(CircleShape),
            )
            Text("RURAL ERIDES GO • VOLT COUNTY", color = Color(0xFF39FF14), fontWeight = FontWeight.Black, fontSize = 16.sp)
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
  sizeDp: androidx.compose.ui.unit.Dp = 42.dp,
  onClick: () -> Unit,
) {
  Surface(
    shape = CircleShape,
    color = Color(0xCC0B1324),
    border = BorderStroke(1.dp, tint.copy(alpha = 0.6f)),
    modifier = Modifier.size(sizeDp).testTag(tag),
  ) {
    IconButton(onClick = onClick) {
      Icon(icon, contentDescription = contentDesc, tint = tint, modifier = Modifier.size(19.dp))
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
  remotePlayers: List<VoltOnlinePlayer> = emptyList(),
) {
  Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
    val w = size.width
    val h = size.height
    fun mapX(wx: Float): Float = ((wx + 960f) / 1920f).coerceIn(0f, 1f) * w
    fun mapY(wz: Float): Float = ((wz + 880f) / 1760f).coerceIn(0f, 1f) * h

    // Draw County Park green zones (Inner + Outer Mountain Overlook & Lake Park)
    val parkCol = Color(0xFF065F46).copy(alpha = 0.65f)
    drawRect(parkCol, topLeft = Offset(mapX(148f), mapY(-120f)), size = androidx.compose.ui.geometry.Size(mapX(202f) - mapX(148f), mapY(-60f) - mapY(-120f)))
    drawRect(parkCol, topLeft = Offset(mapX(-170f), mapY(72f)), size = androidx.compose.ui.geometry.Size(mapX(-90f) - mapX(-170f), mapY(144f) - mapY(72f)))
    drawRect(parkCol, topLeft = Offset(mapX(36f), mapY(222f)), size = androidx.compose.ui.geometry.Size(mapX(126f) - mapX(36f), mapY(298f) - mapY(222f)))
    drawRect(parkCol, topLeft = Offset(mapX(560f), mapY(-680f)), size = androidx.compose.ui.geometry.Size(mapX(740f) - mapX(560f), mapY(-520f) - mapY(-680f)))

    // Draw Mill Creek River, Oak Hollow Pond & Huge Pine Lake
    drawLine(Color(0xFF1D4ED8), Offset(mapX(135f), 0f), Offset(mapX(135f), h), strokeWidth = 3.5f)
    drawCircle(Color(0xFF2563EB), radius = 3.2f, center = Offset(mapX(94f), mapY(260f)))
    drawCircle(Color(0xFF2563EB), radius = 9.5f, center = Offset(mapX(-640f), mapY(-615f)))

    // Draw Volt County Regional Airstrip Runway strip
    drawLine(Color(0xFF94A3B8), Offset(mapX(510f), mapY(560f)), Offset(mapX(790f), mapY(560f)), strokeWidth = 2.8f)

    // Draw off-road gravel & dirt PEV trails
    val trailCol = Color(0xFFB45309).copy(alpha = 0.80f)
    drawLine(trailCol, Offset(mapX(-195f), mapY(105f)), Offset(mapX(-132f), mapY(121f)), strokeWidth = 1.2f)
    drawLine(trailCol, Offset(mapX(-132f), mapY(121f)), Offset(mapX(-238f), mapY(222f)), strokeWidth = 1.2f)
    drawLine(trailCol, Offset(mapX(175f), mapY(-92f)), Offset(mapX(272f), mapY(-230f)), strokeWidth = 1.2f)
    drawLine(trailCol, Offset(mapX(64f), mapY(271f)), Offset(mapX(160f), mapY(340f)), strokeWidth = 1.2f)
    drawLine(trailCol, Offset(mapX(-380f), mapY(-340f)), Offset(mapX(-580f), mapY(-560f)), strokeWidth = 1.2f)
    drawLine(trailCol, Offset(mapX(380f), mapY(-340f)), Offset(mapX(620f), mapY(-580f)), strokeWidth = 1.2f)
    drawLine(trailCol, Offset(mapX(380f), mapY(340f)), Offset(mapX(580f), mapY(520f)), strokeWidth = 1.2f)
    drawLine(trailCol, Offset(mapX(-380f), mapY(340f)), Offset(mapX(-680f), mapY(560f)), strokeWidth = 1.2f)

    // Draw massively expanded 1920m x 1760m Volt County road grid & outer county beltway
    val roadCol = Color(0xFF475569)
    for (rz in listOf(-720f, -340f, -160f, 0f, 160f, 340f, 720f)) {
      drawLine(roadCol, Offset(mapX(-840f), mapY(rz)), Offset(mapX(840f), mapY(rz)), strokeWidth = if (rz == 0f || rz == -720f || rz == 720f) 2.2f else 1.4f)
    }
    for (rx in listOf(-760f, -380f, -195f, 0f, 195f, 380f, 760f)) {
      drawLine(roadCol, Offset(mapX(rx), mapY(-780f)), Offset(mapX(rx), mapY(780f)), strokeWidth = if (rx == 0f || rx == -760f || rx == 760f) 2.2f else 1.4f)
    }
    for (r in listOf(-60f, 60f)) {
      drawLine(roadCol, Offset(mapX(-105f), mapY(r)), Offset(mapX(105f), mapY(r)), strokeWidth = 1.3f)
      drawLine(roadCol, Offset(mapX(r), mapY(-105f)), Offset(mapX(r), mapY(105f)), strokeWidth = 1.3f)
    }
    // Mobile / Manufactured Park loop streets
    drawLine(roadCol, Offset(mapX(-340f), mapY(255f)), Offset(mapX(-210f), mapY(255f)), strokeWidth = 1.1f)
    drawLine(roadCol, Offset(mapX(215f), mapY(-231f)), Offset(mapX(335f), mapY(-231f)), strokeWidth = 1.1f)
    drawLine(roadCol, Offset(mapX(-790f), mapY(600f)), Offset(mapX(-650f), mapY(600f)), strokeWidth = 1.1f)

    // Draw all County POIs
    for (poi in TOWN_POIS) {
      val c = when (poi.type) {
        "CHARGE" -> Color(0xFF39FF14)
        "REPAIR" -> Color(0xFF38BDF8)
        "BIKE_SHOP" -> Color(0xFF22C55E)
        "STORE" -> Color(0xFFF59E0B)
        "PARK" -> Color(0xFF10B981)
        else -> Color(0xFFF43F5E)
      }
      val px = mapX(poi.x)
      val py = mapY(poi.z)
      drawCircle(c, radius = if (poi.id == targetPoiId) 4.2f else 1.8f, center = Offset(px, py))
      if (poi.id == targetPoiId) {
        drawCircle(Color.White, radius = 6.8f, center = Offset(px, py), style = Stroke(width = 1.5f))
      }
    }

    // Draw live online multiplayer riders on the minimap
    for (rp in remotePlayers) {
      val rpx = mapX(rp.x)
      val rpy = mapY(rp.z)
      drawCircle(Color(0xFF38BDF8), radius = 3.6f, center = Offset(rpx, rpy))
      drawCircle(Color.White, radius = 5.4f, center = Offset(rpx, rpy), style = Stroke(width = 1.2f))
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
