package com.example.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.location.GnssStatus
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.Process
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.data.LiveTelemetrySnapshot
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "TelemetryEngine"

internal enum class CrashDetectionStage {
  IDLE,
  IMPACT_DETECTED,
  TUMBLE_CONFIRMED,
  IMMOBILITY_WATCH,
}

internal class CrashImpactDetector(
  private val gracePeriodMs: Long = 3_000L,
  private val sampleWindowMs: Long = 350L,
  private val cooldownMs: Long = 5_000L,
  private val tumbleWindowMs: Long = 2_500L,
  private val immobilityDurationMs: Long = 3_500L,
) {
  private var consecutiveHighSamples = 0
  private var firstHighSampleMs = 0L
  private var cooldownUntilMs = 0L

  // 3-Stage smart SOS state
  var currentStage: CrashDetectionStage = CrashDetectionStage.IDLE
    private set
  private var lastMovingSpeedMs: Long = 0L
  private var impactTimestampMs: Long = 0L
  private var immobilityStartMs: Long = 0L

  fun reset(nowMs: Long = System.currentTimeMillis(), applyCooldown: Boolean = false) {
    consecutiveHighSamples = 0
    firstHighSampleMs = 0L
    currentStage = CrashDetectionStage.IDLE
    impactTimestampMs = 0L
    immobilityStartMs = 0L
    if (applyCooldown) {
      cooldownUntilMs = nowMs + cooldownMs
    }
  }

  fun evaluateSample(
    recording: Boolean,
    gForce: Float,
    thresholdG: Float,
    rideStartTimeMs: Long,
    nowMs: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!recording || rideStartTimeMs <= 0L) {
      reset()
      return false
    }
    if (nowMs - rideStartTimeMs < gracePeriodMs || nowMs < cooldownUntilMs) {
      consecutiveHighSamples = 0
      return false
    }
    val effectiveThreshold = thresholdG.coerceIn(6.0f, 15.0f)
    if (gForce < effectiveThreshold) {
      consecutiveHighSamples = 0
      firstHighSampleMs = 0L
      return false
    }

    if (consecutiveHighSamples == 0 || (nowMs - firstHighSampleMs) > sampleWindowMs) {
      consecutiveHighSamples = 1
      firstHighSampleMs = nowMs
    } else {
      consecutiveHighSamples += 1
    }

    val extremeThreshold = maxOf(effectiveThreshold * 1.45f, 12.5f)
    val confirmed = consecutiveHighSamples >= 3 || (gForce >= extremeThreshold && consecutiveHighSamples >= 2)
    if (confirmed) {
      consecutiveHighSamples = 0
      firstHighSampleMs = 0L
    }
    return confirmed
  }

  /**
   * Smart 3-Stage Crash Detection Pipeline:
   * 1) Pre-Impact Speed Gate (>= 10 km/h within last 6s when GPS fix active) + High-G Impact Spike
   * 2) Secondary Tumble/Tilt (|pitch| >= 55° OR |roll| >= 55° OR gyro >= 180°/s)
   * 3) Post-Crash Immobility (< 4 km/h & near 1G for >= 3.5s)
   */
  fun evaluate3StageSample(
    recording: Boolean,
    gForce: Float,
    thresholdG: Float,
    rideStartTimeMs: Long,
    speedKmh: Double,
    hasGpsSpeedFix: Boolean,
    pitchDeg: Float,
    rollDeg: Float,
    maxGyroDps: Float,
    nowMs: Long = System.currentTimeMillis(),
  ): Boolean {
    if (!recording || rideStartTimeMs <= 0L) {
      lastMovingSpeedMs = 0L
      reset()
      return false
    }
    if (nowMs - rideStartTimeMs < gracePeriodMs || nowMs < cooldownUntilMs) {
      if (hasGpsSpeedFix && speedKmh >= 10.0) {
        lastMovingSpeedMs = nowMs
      }
      consecutiveHighSamples = 0
      return false
    }

    if (hasGpsSpeedFix && speedKmh >= 10.0) {
      lastMovingSpeedMs = nowMs
    }

    val effectiveThreshold = thresholdG.coerceIn(6.0f, 15.0f)
    val speedGatePassed =
      if (hasGpsSpeedFix) (lastMovingSpeedMs > 0L && (nowMs - lastMovingSpeedMs) <= 6_000L) || speedKmh >= 10.0
      else true

    when (currentStage) {
      CrashDetectionStage.IDLE -> {
        if (gForce >= effectiveThreshold && speedGatePassed) {
          if (consecutiveHighSamples == 0 || (nowMs - firstHighSampleMs) > sampleWindowMs) {
            consecutiveHighSamples = 1
            firstHighSampleMs = nowMs
          } else {
            consecutiveHighSamples += 1
          }
          val extremeThreshold = maxOf(effectiveThreshold * 1.45f, 12.5f)
          val impactHit = consecutiveHighSamples >= 2 || gForce >= extremeThreshold
          if (impactHit) {
            currentStage = CrashDetectionStage.IMPACT_DETECTED
            impactTimestampMs = nowMs
            consecutiveHighSamples = 0
            firstHighSampleMs = 0L
          }
        } else {
          consecutiveHighSamples = 0
          firstHighSampleMs = 0L
        }
        return false
      }

      CrashDetectionStage.IMPACT_DETECTED -> {
        val elapsedSinceImpact = nowMs - impactTimestampMs
        if (elapsedSinceImpact > tumbleWindowMs) {
          // Rider never tumbled/flipped — likely heavy suspension bottom-out
          reset(nowMs = nowMs, applyCooldown = false)
          return false
        }
        val tumbled =
          kotlin.math.abs(pitchDeg) >= 55f ||
            kotlin.math.abs(rollDeg) >= 55f ||
            maxGyroDps >= 180f
        if (tumbled) {
          currentStage = CrashDetectionStage.IMMOBILITY_WATCH
          immobilityStartMs = nowMs
        }
        return false
      }

      CrashDetectionStage.TUMBLE_CONFIRMED -> {
        currentStage = CrashDetectionStage.IMMOBILITY_WATCH
        immobilityStartMs = nowMs
        return false
      }

      CrashDetectionStage.IMMOBILITY_WATCH -> {
        // Rider picked rig back up and rode away (> 6 km/h) -> cancel alert
        if (hasGpsSpeedFix && speedKmh >= 6.0) {
          reset(nowMs = nowMs, applyCooldown = false)
          return false
        }
        val settled = gForce in 0.65f..1.55f && maxGyroDps < 55f
        if (!settled) {
          // Still rolling/tumbling — restart settled immobility timer
          immobilityStartMs = nowMs
          return false
        }
        if ((nowMs - immobilityStartMs) >= immobilityDurationMs) {
          reset(nowMs = nowMs, applyCooldown = true)
          return true
        }
        return false
      }
    }
  }
}

internal data class GpsFixSample(
  val lat: Double,
  val lng: Double,
  val accuracyM: Float,
  val hasAccuracy: Boolean,
  val speedMs: Float,
  val hasSpeed: Boolean,
  val altitudeM: Double,
  val hasAltitude: Boolean,
  val elapsedRealtimeNanos: Long,
  val wallTimeMs: Long,
  val provider: String = "",
)

internal data class TripOdometerStep(
  val deltaMeters: Double,
  val elevationGainMeters: Double,
  val displaySpeedKmh: Double,
  val acceptedForTrip: Boolean,
  val acceptableAccuracy: Boolean,
)

/**
 * Pure, monotonic GPS trip odometer & elevation-gain tracker.
 *
 * Eliminates the classic 2x-3x mileage overcounting caused by:
 * - Concurrent Fused + GPS + Network provider ping-ponging and out-of-order timestamps
 * - Poor-accuracy multipath spikes overwriting the distance anchor
 * - Stationary GPS drift (2-5m/s jitter while parked)
 * - Unfiltered +/-1m GPS altitude wobble summing into phantom elevation gain
 */
internal class TripOdometerTracker {
  private var lastAcceptedFix: GpsFixSample? = null
  private var lastAcceptedMonoNanos: Long = 0L
  private var elevationAnchorM: Double? = null
  private var consecutiveTeleportRejects: Int = 0

  fun reset() {
    lastAcceptedFix = null
    lastAcceptedMonoNanos = 0L
    elevationAnchorM = null
    consecutiveTeleportRejects = 0
  }

  private fun monoNanosFor(sample: GpsFixSample): Long =
    if (sample.elapsedRealtimeNanos > 0L) sample.elapsedRealtimeNanos
    else sample.wallTimeMs.coerceAtLeast(0L) * 1_000_000L

  fun evaluate(
    sample: GpsFixSample,
    recording: Boolean,
    accuracyLimitM: Int,
    isSeedFix: Boolean = false,
  ): TripOdometerStep {
    val cleanLimit = accuracyLimitM.coerceIn(5, 100).toFloat()
    val isNetwork = sample.provider.equals(LocationManager.NETWORK_PROVIDER, ignoreCase = true)
    val acceptableAccuracy =
      !isNetwork &&
        ((sample.hasAccuracy && sample.accuracyM > 0f && sample.accuracyM <= cleanLimit) ||
          (!sample.hasAccuracy && sample.accuracyM == 0f))

    // Stationary Doppler deadzone (< 0.40 m/s ~= 0.9 mph) prevents parked "0.4 MPH" creep
    val rawSpeedMs = if (sample.hasSpeed && sample.speedMs.isFinite()) sample.speedMs.coerceAtLeast(0f).toDouble() else -1.0
    val displaySpeedKmh =
      when {
        !acceptableAccuracy && rawSpeedMs < 0.0 -> 0.0
        rawSpeedMs < 0.0 -> 0.0
        rawSpeedMs < 0.40 -> 0.0
        else -> (rawSpeedMs * 3.6).coerceIn(0.0, 220.0)
      }

    if (!recording || isSeedFix) {
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = false,
        acceptableAccuracy = acceptableAccuracy,
      )
    }

    if (!acceptableAccuracy) {
      // Never poison lastAcceptedFix with a coarse or network fix
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = false,
        acceptableAccuracy = false,
      )
    }

    val sampleMono = monoNanosFor(sample)
    val prev = lastAcceptedFix
    if (prev == null) {
      lastAcceptedFix = sample
      lastAcceptedMonoNanos = sampleMono
      if (sample.hasAltitude && sample.altitudeM.isFinite()) {
        elevationAnchorM = sample.altitudeM
      }
      consecutiveTeleportRejects = 0
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = true,
        acceptableAccuracy = true,
      )
    }

    // Strict monotonic timestamp gate: never accept older or duplicate timestamps (fixes out-of-order ping-pong!)
    if (sampleMono > 0L && lastAcceptedMonoNanos > 0L && sampleMono <= lastAcceptedMonoNanos) {
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = false,
        acceptableAccuracy = true,
      )
    }

    val dtSec =
      if (sampleMono > 0L && lastAcceptedMonoNanos > 0L) {
        (sampleMono - lastAcceptedMonoNanos) / 1_000_000_000.0
      } else {
        1.0
      }

    // Ignore sub-350ms duplicate bursts from provider overlap
    if (dtSec < 0.35) {
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = false,
        acceptableAccuracy = true,
      )
    }

    val deltaM = haversineMeters(prev.lat, prev.lng, sample.lat, sample.lng)

    // Long GPS dropout (> 2 min): re-anchor cleanly without injecting an artificial straight-line jump
    if (dtSec > 120.0) {
      lastAcceptedFix = sample
      lastAcceptedMonoNanos = sampleMono
      if (sample.hasAltitude && sample.altitudeM.isFinite()) {
        elevationAnchorM = sample.altitudeM
      }
      consecutiveTeleportRejects = 0
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = false,
        acceptableAccuracy = true,
      )
    }

    val impliedSpeedMs = deltaM / dtSec

    // Implied-speed teleport & multipath spike guard (max 55 m/s ~= 123 mph; also cross-check Doppler speed)
    val dopplerCapMs =
      if (rawSpeedMs >= 0.0) maxOf(rawSpeedMs * 2.2 + 5.0, 14.0) else 55.0
    val isTeleport = impliedSpeedMs > 55.0 || impliedSpeedMs > dopplerCapMs || deltaM > 600.0
    if (isTeleport) {
      consecutiveTeleportRejects += 1
      if (consecutiveTeleportRejects >= 5) {
        // Rider genuinely moved while signal was frozen — re-anchor without counting the jump
        lastAcceptedFix = sample
        lastAcceptedMonoNanos = sampleMono
        consecutiveTeleportRejects = 0
      }
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = false,
        acceptableAccuracy = true,
      )
    }
    consecutiveTeleportRejects = 0

    // Adaptive movement threshold: rejects stationary GPS wobble while preserving full chord distance at slow speeds
    val accM = if (sample.hasAccuracy && sample.accuracyM > 0f) sample.accuracyM.toDouble() else 5.0
    val acceptStep =
      when {
        rawSpeedMs >= 1.0 -> deltaM >= 1.5
        rawSpeedMs in 0.0..<0.40 -> deltaM >= maxOf(10.0, accM * 1.5) && impliedSpeedMs >= 1.0
        else -> deltaM >= maxOf(3.0, minOf(accM * 0.65, 10.0)) && impliedSpeedMs >= 0.5
      }

    if (!acceptStep) {
      return TripOdometerStep(
        deltaMeters = 0.0,
        elevationGainMeters = 0.0,
        displaySpeedKmh = displaySpeedKmh,
        acceptedForTrip = false,
        acceptableAccuracy = true,
      )
    }

    lastAcceptedFix = sample
    lastAcceptedMonoNanos = sampleMono

    // Elevation gain with 3.0m hysteresis deadband so +/-1-2m GPS vertical noise never accumulates
    var elevGain = 0.0
    if (sample.hasAltitude && sample.altitudeM.isFinite()) {
      val anchor = elevationAnchorM
      if (anchor == null) {
        elevationAnchorM = sample.altitudeM
      } else {
        val diff = sample.altitudeM - anchor
        if (diff >= 3.0 && diff < 35.0) {
          elevGain = diff
          elevationAnchorM = sample.altitudeM
        } else if (diff <= -3.0 && diff > -60.0) {
          elevationAnchorM = sample.altitudeM
        }
      }
    }

    val effectiveSpeedKmh =
      if (displaySpeedKmh > 0.0) displaySpeedKmh
      else if (impliedSpeedMs >= 0.5) (impliedSpeedMs * 3.6).coerceIn(0.0, 220.0)
      else 0.0

    return TripOdometerStep(
      deltaMeters = deltaM,
      elevationGainMeters = elevGain,
      displaySpeedKmh = effectiveSpeedKmh,
      acceptedForTrip = true,
      acceptableAccuracy = true,
    )
  }

  companion object {
    internal fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
      val r = 6_371_000.0
      val dLat = Math.toRadians(lat2 - lat1)
      val dLng = Math.toRadians(lng2 - lng1)
      val a =
        kotlin.math.sin(dLat / 2.0) * kotlin.math.sin(dLat / 2.0) +
          kotlin.math.cos(Math.toRadians(lat1)) *
          kotlin.math.cos(Math.toRadians(lat2)) *
          kotlin.math.sin(dLng / 2.0) * kotlin.math.sin(dLng / 2.0)
      val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt((1.0 - a).coerceAtLeast(0.0)))
      return r * c
    }
  }
}

class TelemetryEngine(context: Context) {

  private val appContext = context.applicationContext
  private val fusedClient = LocationServices.getFusedLocationProviderClient(appContext)
  private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
  private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  private val _telemetry = MutableStateFlow(LiveTelemetrySnapshot())
  val telemetry: StateFlow<LiveTelemetrySnapshot> = _telemetry.asStateFlow()

  private val locationLock = Any()
  @Volatile private var locationStarted = false
  @Volatile private var nativeListenerRegistered = false
  @Volatile private var gnssRegistered = false
  @Volatile private var activeIntervalMs = -1L
  @Volatile private var sensorsStarted = false
  private var requestedPollingHz = 10
  private var requestedUiThrottleMs = 80L
  private var lastLocation: Location? = null
  private var lastLocationUpdatedMs: Long = 0L
  private val tripTracker = TripOdometerTracker()
  @Volatile private var rideStartTimeMs: Long = 0L
  @Volatile private var crashThresholdG: Float = 8.0f
  @Volatile private var gpsAccuracyLimitM: Int = 25

  // Background Looper for location & GNSS updates
  private var locationThread: HandlerThread? = null
  private var locationHandler: Handler? = null

  // Dedicated Background Service + Fallback AhrsStreamProcessor for zero-delay startup
  private var localFallbackProcessor: AhrsStreamProcessor? = null
  private var boundAhrsService: AhrsSensorService? = null
  private var serviceBound = false
  private var ahrsFlowCollectorJob: Job? = null

  private val ahrsServiceConnection =
    object : ServiceConnection {
      override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
        val binder = service as? AhrsSensorService.AhrsBinder ?: return
        val ahrsService = binder.getService()
        boundAhrsService = ahrsService
        localFallbackProcessor?.stopSampling()
        localFallbackProcessor?.shutdown()
        localFallbackProcessor = null

        ahrsService.processor.updateCrashConfig(crashThresholdG)
        ahrsService.processor.updateGpsKinematics(_telemetry.value.speedKmh, _telemetry.value.lat != 0.0 || _telemetry.value.lng != 0.0)
        if (_telemetry.value.recording) {
          ahrsService.processor.setRideRecordingState(true, rideStartTimeMs)
        }
        if (sensorsStarted) {
          ahrsService.processor.startSampling(requestedPollingHz, requestedUiThrottleMs)
        }
        attachAhrsFlow(ahrsService.uiThrottledFlow)
      }

      override fun onServiceDisconnected(name: ComponentName?) {
        boundAhrsService = null
        serviceBound = false
        if (sensorsStarted) {
          val fallback = ensureFallbackProcessor()
          fallback.updateCrashConfig(crashThresholdG)
          fallback.startSampling(requestedPollingHz, requestedUiThrottleMs)
          attachAhrsFlow(fallback.uiThrottledFlow)
        }
      }
    }

  private fun ensureFallbackProcessor(): AhrsStreamProcessor {
    val existing = localFallbackProcessor
    if (existing != null) return existing
    return AhrsStreamProcessor(appContext).also { localFallbackProcessor = it }
  }

  private fun activeProcessor(): AhrsStreamProcessor =
    boundAhrsService?.processor ?: ensureFallbackProcessor()

  private fun attachAhrsFlow(flow: StateFlow<AhrsReading>) {
    ahrsFlowCollectorJob?.cancel()
    ahrsFlowCollectorJob =
      engineScope.launch {
        flow.collect { reading ->
          _telemetry.update { cur ->
            val nextBearing = if (cur.speedKmh < 2.0) reading.yawDeg else cur.bearingDeg
            cur.copy(
              pitchDeg = reading.pitchDeg,
              rollDeg = reading.rollDeg,
              yawDeg = reading.yawDeg,
              bearingDeg = nextBearing,
              gyroPitchRateDps = reading.gyroPitchRateDps,
              gyroRollRateDps = reading.gyroRollRateDps,
              gyroYawRateDps = reading.gyroYawRateDps,
              magMicroTesla = reading.magMicroTesla,
              ahrsFused9Dof = reading.ahrsFused9Dof,
              sensorAccuracy = reading.sensorAccuracy,
              peakLeanLeftDeg = reading.peakLeanLeftDeg,
              peakLeanRightDeg = reading.peakLeanRightDeg,
              lateralG = reading.lateralG,
              longitudinalG = reading.longitudinalG,
              peakG = maxOf(cur.peakG, reading.peakG),
              crashDetected = cur.crashDetected || reading.crashDetected,
              roadRoughnessG = reading.roadRoughnessG,
              barometerHpa = reading.barometerHpa,
              baroAltitudeM = reading.baroAltitudeM,
              ambientLightLux = reading.ambientLightLux,
              proximityNear = reading.proximityNear,
              ambientTempC = reading.ambientTempC,
              stepCountSession = reading.stepCountSession,
              activeSensorsList = reading.activeSensorsList,
            )
          }
        }
      }
  }

  private fun ensureLocationLooper(): Looper {
    val t = locationThread
    if (t != null && t.isAlive) return t.looper
    val created = HandlerThread("GpsTelemetryWorker", Process.THREAD_PRIORITY_BACKGROUND).apply { start() }
    locationThread = created
    locationHandler = Handler(created.looper)
    return created.looper
  }

  private val gnssStatusCallback =
    object : GnssStatus.Callback() {
      override fun onSatelliteStatusChanged(status: GnssStatus) {
        val visible = status.satelliteCount
        var used = 0
        var snrSum = 0f
        var snrCount = 0
        val constellations = linkedSetOf<String>()
        for (i in 0 until visible) {
          if (status.usedInFix(i)) {
            used += 1
          }
          val cn0 = status.getCn0DbHz(i)
          if (cn0 > 0f) {
            snrSum += cn0
            snrCount += 1
          }
          val tag =
            when (status.getConstellationType(i)) {
              GnssStatus.CONSTELLATION_GPS -> "GPS"
              GnssStatus.CONSTELLATION_GLONASS -> "GLONASS"
              GnssStatus.CONSTELLATION_GALILEO -> "Galileo"
              GnssStatus.CONSTELLATION_BEIDOU -> "BeiDou"
              GnssStatus.CONSTELLATION_QZSS -> "QZSS"
              GnssStatus.CONSTELLATION_SBAS -> "SBAS"
              else -> ""
            }
          if (tag.isNotBlank()) constellations += tag
        }
        val avgSnr = if (snrCount > 0) snrSum / snrCount else 0f
        _telemetry.update { cur ->
          cur.copy(
            satellitesUsed = used,
            satellitesVisible = visible,
            avgSatelliteSnrDb = avgSnr,
            satelliteConstellations = constellations.joinToString(" • "),
          )
        }
      }

      override fun onStopped() {
        _telemetry.update { it.copy(satellitesUsed = 0, satellitesVisible = 0, avgSatelliteSnrDb = 0f) }
      }
    }

  private val locationCallback =
    object : LocationCallback() {
      override fun onLocationResult(result: LocationResult) {
        val loc = result.lastLocation ?: return
        processLocation(loc)
      }
    }

  private val nativeLocationListener =
    object : LocationListener {
      override fun onLocationChanged(location: Location) {
        processLocation(location)
      }

      @Deprecated("Required for API 24 compatibility")
      override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

      override fun onProviderEnabled(provider: String) {
        refreshLocationNow()
      }

      override fun onProviderDisabled(provider: String) = Unit
    }

  fun updateConfig(accuracyLimitM: Int, crashG: Float) {
    gpsAccuracyLimitM = accuracyLimitM.coerceIn(5, 100)
    crashThresholdG = crashG.coerceIn(6.0f, 15.0f)
    boundAhrsService?.processor?.updateCrashConfig(crashThresholdG)
    localFallbackProcessor?.updateCrashConfig(crashThresholdG)
  }

  fun hasLocationPermission(): Boolean {
    val fine =
      ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse =
      ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
  }

  @SuppressLint("MissingPermission")
  fun startLocationUpdates(intervalMs: Long = 1000L) {
    if (!hasLocationPermission()) return
    if (locationStarted && activeIntervalMs == intervalMs) {
      if (_telemetry.value.lat == 0.0 && _telemetry.value.lng == 0.0) {
        seedBestLastKnownLocation()
      }
      return
    }
    if (locationStarted) {
      stopLocationUpdates()
    }
    activeIntervalMs = intervalMs
    val workerLooper = ensureLocationLooper()
    seedBestLastKnownLocation()
    var fusedActive = false
    try {
      val request =
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
          .setMinUpdateIntervalMillis(maxOf(500L, intervalMs))
          .setWaitForAccurateLocation(false)
          .build()
      fusedClient.requestLocationUpdates(request, locationCallback, workerLooper)
      locationStarted = true
      fusedActive = true
    } catch (e: Exception) {
      Log.e(TAG, "Failed starting fused location", e)
    }

    // Use native GPS_PROVIDER ONLY as a single fallback when Fused Location is unavailable.
    // Never run Fused + GPS + Network concurrently, which caused out-of-order ping-ponging & 3x mileage.
    if (!fusedActive) {
      try {
        val lm = locationManager
        if (lm != null && !nativeListenerRegistered) {
          val minTime = maxOf(500L, intervalMs)
          if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, minTime, 0f, nativeLocationListener, workerLooper)
            nativeListenerRegistered = true
            locationStarted = true
          }
        }
      } catch (e: Exception) {
        Log.w(TAG, "Native LocationManager GPS fallback skipped: ${e.message}")
      }
    }

    try {
      val lm = locationManager
      val hasFine =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) ==
          PackageManager.PERMISSION_GRANTED
      if (lm != null && hasFine && !gnssRegistered) {
        val gnssHandler = locationHandler ?: Handler(workerLooper)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          lm.registerGnssStatusCallback({ cmd -> gnssHandler.post(cmd) }, gnssStatusCallback)
        } else {
          @Suppress("DEPRECATION")
          lm.registerGnssStatusCallback(gnssStatusCallback, gnssHandler)
        }
        gnssRegistered = true
      }
    } catch (e: Exception) {
      Log.w(TAG, "GNSS satellite status callback skipped: ${e.message}")
    }
  }

  @SuppressLint("MissingPermission")
  fun refreshLocationNow() {
    if (!hasLocationPermission()) return
    seedBestLastKnownLocation()
    if (!locationStarted) {
      startLocationUpdates(if (activeIntervalMs > 0L) activeIntervalMs else 1000L)
    }
  }

  @SuppressLint("MissingPermission")
  private fun seedBestLastKnownLocation() {
    if (!hasLocationPermission()) return
    runCatching {
      fusedClient.lastLocation.addOnSuccessListener { loc ->
        if (loc != null) engineScope.launch { processLocation(loc, isSeedFix = true) }
      }
      val curReq = CurrentLocationRequest.Builder()
        .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
        .setMaxUpdateAgeMillis(15_000L)
        .build()
      fusedClient.getCurrentLocation(curReq, null).addOnSuccessListener { loc ->
        if (loc != null) engineScope.launch { processLocation(loc, isSeedFix = true) }
      }
    }
    runCatching {
      val lm = locationManager ?: return@runCatching
      val candidates =
        listOf(
          LocationManager.GPS_PROVIDER,
          LocationManager.NETWORK_PROVIDER,
          LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { prov -> runCatching { lm.getLastKnownLocation(prov) }.getOrNull() }
      val best = candidates.maxByOrNull { it.time }
      if (best != null) engineScope.launch { processLocation(best, isSeedFix = true) }
    }
  }

  fun stopLocationUpdates() {
    if (locationStarted) {
      runCatching { fusedClient.removeLocationUpdates(locationCallback) }
      locationStarted = false
    }
    if (nativeListenerRegistered) {
      runCatching { locationManager?.removeUpdates(nativeLocationListener) }
      nativeListenerRegistered = false
    }
    if (gnssRegistered) {
      runCatching { locationManager?.unregisterGnssStatusCallback(gnssStatusCallback) }
      gnssRegistered = false
    }
  }

  fun startSensors(pollingHz: Int = 10, uiThrottleMs: Long = 80L) {
    val cleanHz = pollingHz.coerceIn(5, 50)
    val cleanThrottle = uiThrottleMs.coerceIn(50L, 250L)
    if (sensorsStarted && requestedPollingHz == cleanHz && requestedUiThrottleMs == cleanThrottle) {
      return
    }
    requestedPollingHz = cleanHz
    requestedUiThrottleMs = cleanThrottle
    sensorsStarted = true

    // Bind dedicated background AhrsSensorService if not yet bound
    if (!serviceBound) {
      runCatching {
        val intent = Intent(appContext, AhrsSensorService::class.java)
        serviceBound = appContext.bindService(intent, ahrsServiceConnection, Context.BIND_AUTO_CREATE)
      }
    }

    val proc = activeProcessor()
    proc.updateCrashConfig(crashThresholdG)
    proc.startSampling(cleanHz, cleanThrottle)
    attachAhrsFlow(proc.uiThrottledFlow)
  }

  fun stopSensors() {
    if (!sensorsStarted) return
    sensorsStarted = false
    ahrsFlowCollectorJob?.cancel()
    ahrsFlowCollectorJob = null
    boundAhrsService?.processor?.stopSampling()
    localFallbackProcessor?.stopSampling()
  }

  fun shutdown() {
    stopSensors()
    stopLocationUpdates()
    if (serviceBound) {
      runCatching { appContext.unbindService(ahrsServiceConnection) }
      serviceBound = false
    }
    boundAhrsService = null
    localFallbackProcessor?.shutdown()
    localFallbackProcessor = null
    locationThread?.quitSafely()
    locationThread = null
    locationHandler = null
    engineScope.cancel()
  }

  fun calibrateLevelZero() {
    activeProcessor().calibrateLevelZero()
    _telemetry.update { it.copy(pitchDeg = 0f, rollDeg = 0f, peakLeanLeftDeg = 0f, peakLeanRightDeg = 0f) }
  }

  fun calibrateAhrsAllAxes(includeYaw: Boolean = false) {
    activeProcessor().calibrateAhrsAllAxes(includeYaw)
    val yawNow = activeProcessor().uiThrottledFlow.value.yawDeg
    _telemetry.update {
      it.copy(
        pitchDeg = 0f,
        rollDeg = 0f,
        yawDeg = if (includeYaw) 0f else yawNow,
        peakLeanLeftDeg = 0f,
        peakLeanRightDeg = 0f,
      )
    }
  }

  fun resetPeakLeanAngles() {
    activeProcessor().resetPeakLeanAngles()
    _telemetry.update { it.copy(peakLeanLeftDeg = 0f, peakLeanRightDeg = 0f) }
  }

  fun resetCalibrationOffsets() {
    activeProcessor().resetCalibrationOffsets()
    val fresh = activeProcessor().uiThrottledFlow.value
    _telemetry.update {
      it.copy(
        pitchDeg = fresh.pitchDeg,
        rollDeg = fresh.rollDeg,
        yawDeg = fresh.yawDeg,
        peakLeanLeftDeg = 0f,
        peakLeanRightDeg = 0f,
      )
    }
  }

  fun startRideRecording() {
    val nowMs = System.currentTimeMillis()
    rideStartTimeMs = nowMs
    synchronized(locationLock) {
      tripTracker.reset()
    }
    activeProcessor().setRideRecordingState(true, nowMs)
    _telemetry.update {
      val hasFix = it.lat != 0.0 || it.lng != 0.0
      it.copy(
        recording = true,
        launchLat = if (hasFix) it.lat else null,
        launchLng = if (hasFix) it.lng else null,
        tripDistanceKm = 0.0,
        maxSpeedKmh = 0.0,
        avgSpeedKmh = 0.0,
        elapsedSec = 0L,
        elevationGainM = 0.0,
        peakG = 0f,
        crashDetected = false,
        trailPoints = if (hasFix) listOf(it.lat to it.lng) else emptyList(),
      )
    }
  }

  fun stopRideRecording(): LiveTelemetrySnapshot {
    activeProcessor().setRideRecordingState(false)
    val finalSnap = _telemetry.value.copy(recording = false)
    _telemetry.value = finalSnap
    return finalSnap
  }

  fun dismissCrashAlert() {
    activeProcessor().dismissCrashAlert()
    _telemetry.update { it.copy(crashDetected = false) }
  }

  fun updateSpeedLimitMeta(
    roadName: String,
    limitMph: Int?,
    inSchoolZone: Boolean,
    limitSource: String = "",
  ) {
    val sanitizedLimit = limitMph?.takeIf { it in 5..85 }
    _telemetry.update {
      it.copy(
        roadName = roadName,
        speedLimitMph = sanitizedLimit,
        inSchoolZone = inSchoolZone,
        roadLimitSource = limitSource,
      )
    }
  }

  fun updateBatteryEstimate(pct: Int, volts: Double) {
    _telemetry.update { it.copy(batteryPct = pct.coerceIn(0, 100), estimatedVoltage = volts) }
  }

  private fun processLocation(loc: Location, isSeedFix: Boolean = false) {
    if (loc.latitude == 0.0 && loc.longitude == 0.0) return
    val isRecordingNow = _telemetry.value.recording && rideStartTimeMs > 0L
    val step: TripOdometerStep
    val accuracy: Float
    synchronized(locationLock) {
      val nowMs = System.currentTimeMillis()
      val prev = lastLocation
      if (isSeedFix && prev != null && (nowMs - lastLocationUpdatedMs) < 30_000L) {
        // Already have a recent live fix — ignore stale cached last-known seed fix
        return
      }
      if (prev != null) {
        if (loc.time > 0L && prev.time > 0L && loc.time < prev.time) return
        val recentFineFix = (nowMs - lastLocationUpdatedMs) < 5_000L && prev.hasAccuracy() && prev.accuracy <= 25f
        if (recentFineFix && loc.hasAccuracy() && loc.accuracy > 100f) return
      }
      val sample =
        GpsFixSample(
          lat = loc.latitude,
          lng = loc.longitude,
          accuracyM = loc.accuracy,
          hasAccuracy = loc.hasAccuracy(),
          speedMs = loc.speed,
          hasSpeed = loc.hasSpeed(),
          altitudeM = loc.altitude,
          hasAltitude = loc.hasAltitude(),
          elapsedRealtimeNanos = loc.elapsedRealtimeNanos,
          wallTimeMs = if (loc.time > 0L) loc.time else nowMs,
          provider = loc.provider.orEmpty(),
        )
      step =
        tripTracker.evaluate(
          sample = sample,
          recording = isRecordingNow,
          accuracyLimitM = gpsAccuracyLimitM,
          isSeedFix = isSeedFix,
        )
      accuracy = loc.accuracy
      if (step.acceptableAccuracy || prev == null) {
        lastLocation = loc
        lastLocationUpdatedMs = nowMs
      }
    }

    _telemetry.update { cur ->
      var nextDistKm = cur.tripDistanceKm
      var nextGainM = cur.elevationGainM
      var nextTrail = cur.trailPoints
      var nextElapsed = cur.elapsedSec

      if (cur.recording && rideStartTimeMs > 0L) {
        nextElapsed = ((System.currentTimeMillis() - rideStartTimeMs) / 1000L).coerceAtLeast(1L)
        if (step.deltaMeters > 0.0) {
          nextDistKm += (step.deltaMeters / 1000.0)
          nextTrail = (nextTrail + (loc.latitude to loc.longitude)).takeLast(600)
        }
        if (step.elevationGainMeters > 0.0) {
          nextGainM += step.elevationGainMeters
        }
      }

      var nextLaunchLat = cur.launchLat
      var nextLaunchLng = cur.launchLng
      if (cur.recording && nextLaunchLat == null && nextLaunchLng == null) {
        nextLaunchLat = loc.latitude
        nextLaunchLng = loc.longitude
        if (nextTrail.isEmpty()) nextTrail = listOf(loc.latitude to loc.longitude)
      }

      val nextSpeedKmh = step.displaySpeedKmh
      activeProcessor().updateGpsKinematics(nextSpeedKmh, hasFix = loc.latitude != 0.0 || loc.longitude != 0.0)
      val nextMax =
        if (step.acceptableAccuracy && nextSpeedKmh <= 200.0 && nextSpeedKmh > cur.maxSpeedKmh) {
          nextSpeedKmh
        } else {
          cur.maxSpeedKmh
        }
      val nextAvg =
        if (cur.recording && nextElapsed > 0L) {
          if (nextDistKm < 0.005) 0.0
          else (nextDistKm / (nextElapsed / 3600.0)).coerceIn(0.0, 200.0)
        } else {
          cur.avgSpeedKmh
        }

      cur.copy(
        lat = loc.latitude,
        lng = loc.longitude,
        launchLat = nextLaunchLat,
        launchLng = nextLaunchLng,
        altitudeM = if (loc.hasAltitude()) loc.altitude else cur.altitudeM,
        speedKmh = nextSpeedKmh,
        maxSpeedKmh = nextMax,
        avgSpeedKmh = nextAvg,
        tripDistanceKm = nextDistKm,
        elapsedSec = nextElapsed,
        elevationGainM = nextGainM,
        gpsAccuracyM = accuracy,
        bearingDeg = if (loc.hasBearing() && nextSpeedKmh >= 2.0) loc.bearing else cur.bearingDeg,
        trailPoints = nextTrail,
      )
    }
  }
}
