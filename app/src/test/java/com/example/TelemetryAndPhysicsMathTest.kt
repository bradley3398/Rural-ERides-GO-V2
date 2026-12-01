package com.example

import com.example.core.PevBatteryPhysics
import com.example.data.RiderMatchEngine
import com.example.data.RuralPevPhysics
import com.example.hardware.GpsFixSample
import com.example.hardware.TripOdometerTracker
import com.example.ui.screens.CopilotProCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies exact 1:1 GPS trip mileage accuracy (proving the 3x mileage bug is eliminated),
 * exact PEV battery & range physics math, quadratic battery sag solving, RiderMatchEngine
 * range decoding, and Backroad Co-Pilot directive preservation.
 */
class TelemetryAndPhysicsMathTest {

  private val metersPerDegLat = 111_320.0

  @Test
  fun oneMileRideAt15Mph_measuresExactlyOneMile() {
    val tracker = TripOdometerTracker()
    val startLat = 39.750000
    val lng = -89.650000
    val speedMs = 15.0 * 0.44704 // 6.7056 m/s
    val totalTargetMeters = PevBatteryPhysics.milesToKm(1.0) * 1000.0 // 1609.344m
    val steps = (totalTargetMeters / speedMs).toInt() // ~240s at 1 Hz

    var totalMeters = 0.0
    var curLat = startLat
    val baseNano = 1_000_000_000_000L

    // Initial anchor fix at t=0
    tracker.evaluate(
      GpsFixSample(
        lat = curLat,
        lng = lng,
        accuracyM = 4.0f,
        hasAccuracy = true,
        speedMs = speedMs.toFloat(),
        hasSpeed = true,
        altitudeM = 180.0,
        hasAltitude = true,
        elapsedRealtimeNanos = baseNano,
        wallTimeMs = 1_700_000_000_000L,
        provider = "fused",
      ),
      recording = true,
      accuracyLimitM = 20,
    )

    val stepMeters = totalTargetMeters / steps
    for (i in 1..steps) {
      curLat += stepMeters / metersPerDegLat
      val res = tracker.evaluate(
        GpsFixSample(
          lat = curLat,
          lng = lng,
          accuracyM = 4.5f,
          hasAccuracy = true,
          speedMs = speedMs.toFloat(),
          hasSpeed = true,
          altitudeM = 180.0,
          hasAltitude = true,
          elapsedRealtimeNanos = baseNano + i * 1_000_000_000L,
          wallTimeMs = 1_700_000_000_000L + i * 1000L,
          provider = "fused",
        ),
        recording = true,
        accuracyLimitM = 20,
      )
      totalMeters += res.deltaMeters
    }

    val measuredMiles = PevBatteryPhysics.kmToMiles(totalMeters / 1000.0)
    assertEquals("Exact 1.00-mile ride must report 1.00 mi (±0.02 mi)", 1.00, measuredMiles, 0.02)
  }

  @Test
  fun oneMileRideWithOverlappingNetworkAndStaleFixes_neverTripleCounts() {
    val tracker = TripOdometerTracker()
    val startLat = 39.750000
    val lng = -89.650000
    val speedMs = 15.0 * 0.44704
    val totalTargetMeters = 1609.344
    val steps = 240
    val stepMeters = totalTargetMeters / steps
    val baseNano = 5_000_000_000_000L

    var curLat = startLat
    var totalMeters = 0.0

    for (i in 0..steps) {
      if (i > 0) curLat += stepMeters / metersPerDegLat
      val tNano = baseNano + i * 1_000_000_000L
      val tWall = 1_700_000_000_000L + i * 1000L

      // Primary Fused GNSS fix
      val r1 = tracker.evaluate(
        GpsFixSample(curLat, lng, 5.0f, true, speedMs.toFloat(), true, 180.0, true, tNano, tWall, "fused"),
        recording = true,
        accuracyLimitM = 20,
      )
      totalMeters += r1.deltaMeters

      // Simulated duplicate/stale out-of-order GPS callback 15m behind (the old 3x bug!)
      val rStale = tracker.evaluate(
        GpsFixSample(curLat - (15.0 / metersPerDegLat), lng, 6.0f, true, speedMs.toFloat(), true, 180.0, true, tNano - 500_000_000L, tWall - 500L, "gps"),
        recording = true,
        accuracyLimitM = 20,
      )
      totalMeters += rStale.deltaMeters

      // Simulated Network provider cell-tower bounce 40m off-track
      val rNet = tracker.evaluate(
        GpsFixSample(curLat + (40.0 / metersPerDegLat), lng, 12.0f, true, speedMs.toFloat(), true, 180.0, true, tNano + 100_000_000L, tWall + 100L, "network"),
        recording = true,
        accuracyLimitM = 20,
      )
      totalMeters += rNet.deltaMeters
    }

    val measuredMiles = PevBatteryPhysics.kmToMiles(totalMeters / 1000.0)
    assertEquals("Overlapping stale + network fixes must STILL report ~1.00 mi", 1.00, measuredMiles, 0.02)
  }

  @Test
  fun stationaryGpsJitterFor10Minutes_accumulatesZeroMiles() {
    val tracker = TripOdometerTracker()
    val baseLat = 39.750000
    val baseLng = -89.650000
    val baseNano = 9_000_000_000_000L
    var totalMeters = 0.0

    for (i in 0..600) {
      val jitterLat = ((i % 5) - 2) * (1.8 / metersPerDegLat)
      val jitterLng = (((i * 3) % 5) - 2) * (1.8 / metersPerDegLat)
      val step = tracker.evaluate(
        GpsFixSample(
          lat = baseLat + jitterLat,
          lng = baseLng + jitterLng,
          accuracyM = 7.0f,
          hasAccuracy = true,
          speedMs = 0.25f, // below 0.40 m/s Doppler deadzone
          hasSpeed = true,
          altitudeM = 180.0 + ((i % 3) - 1) * 1.2, // ±1.2m altitude jitter
          hasAltitude = true,
          elapsedRealtimeNanos = baseNano + i * 1_000_000_000L,
          wallTimeMs = 1_700_000_000_000L + i * 1000L,
          provider = "fused",
        ),
        recording = true,
        accuracyLimitM = 20,
      )
      totalMeters += step.deltaMeters
      assertEquals("Stationary jitter must clamp display speed to 0", 0.0, step.displaySpeedKmh, 0.01)
      assertEquals("±1.2m altitude jitter must not sum phantom elevation gain", 0.0, step.elevationGainMeters, 0.01)
    }

    assertEquals("10 minutes parked must accumulate 0.00m", 0.0, totalMeters, 0.01)
  }

  @Test
  fun elevationHysteresis_filtersNoiseAndTracksRealClimb() {
    val tracker = TripOdometerTracker()
    val baseNano = 2_000_000_000_000L
    var totalClimb = 0.0
    var curLat = 39.75

    // Climb smoothly 30 meters over 60 seconds
    for (i in 0..60) {
      curLat += 6.0 / metersPerDegLat
      val step = tracker.evaluate(
        GpsFixSample(
          lat = curLat,
          lng = -89.65,
          accuracyM = 5.0f,
          hasAccuracy = true,
          speedMs = 6.0f,
          hasSpeed = true,
          altitudeM = 200.0 + i * 0.5,
          hasAltitude = true,
          elapsedRealtimeNanos = baseNano + i * 1_000_000_000L,
          wallTimeMs = 1_700_000_000_000L + i * 1000L,
          provider = "fused",
        ),
        recording = true,
        accuracyLimitM = 20,
      )
      totalClimb += step.elevationGainMeters
    }
    assertEquals("30m smooth climb should report ~30m gain", 30.0, totalClimb, 3.5)
  }

  @Test
  fun quadraticBatterySagSolver_satisfiesExactPowerEquation() {
    val pWatts = 3200.0
    val vOcv = 74.0
    val rOhms = 0.085
    val vCut = 60.0
    val (amps, vLoad) = PevBatteryPhysics.solveLoadedBatteryCurrentAmps(
      electricalWatts = pWatts,
      openCircuitVoltageV = vOcv,
      packResistanceOhms = rOhms,
      cutoffVoltageV = vCut,
    )
    val reconstructedPower = amps * vLoad
    assertEquals("Quadratic solver must satisfy I * V_load == P", pWatts, reconstructedPower, 25.0)
    assertEquals("Loaded voltage must equal V_ocv - I * R", vOcv - amps * rOhms, vLoad, 0.05)
    assertTrue("Amps must exceed naive P/V_ocv because of sag", amps > pWatts / vOcv)
  }

  @Test
  fun unitConversionsAndPackWhAndLiveHudState_areMathematicallyConsistent() {
    assertEquals(1.0, PevBatteryPhysics.kmToMiles(1.609344), 1e-6)
    assertEquals(1.609344, PevBatteryPhysics.milesToKm(1.0), 1e-6)

    // 72V 40Ah fallback when batteryWh == 0
    val wh = PevBatteryPhysics.resolvePackWh(batteryWh = 0L, batteryAh = 40.0, ratedVoltage = 72.0, chemistry = "NMC")
    assertEquals(2960.0, wh, 40.0) // 20S * 3.7V * 40Ah = 2960 Wh

    val hud = PevBatteryPhysics.computeLiveHudPackState(
      ratedVoltage = 72.0,
      packWh = 2880.0,
      chemistry = "NMC",
      startBatteryPct = 80,
      tripDistanceKm = 16.09344, // 10 miles
      speedKmh = 32.18688,       // 20 mph
      riderWeightLbs = 180.0,
      vehicleWeightLbs = 95.0,
    )
    assertTrue("Used Wh should be positive after 10 miles", hud.usedWh > 100.0)
    assertTrue("Remaining range must be positive and realistic", hud.estimatedRemainingRangeKm in 20.0..180.0)
    assertTrue("Effective Wh/km should be realistic for 20 mph PEV", hud.effectiveWhPerKm in 10.0..60.0)
  }

  @Test
  fun riderMatchEngine_doesNotDoubleScaleBatteryRange() {
    val spec100 = RiderMatchEngine.decodeRigMatchSpec("Sur-Ron Ultra Bee", liveSpeedKmh = 35.0, batteryPct = 100L)
    val spec50 = RiderMatchEngine.decodeRigMatchSpec("Sur-Ron Ultra Bee", liveSpeedKmh = 35.0, batteryPct = 50L)
    // At 50% battery, remaining range should be half of 100% range (not one-quarter!)
    assertEquals(spec100.usableRangeMi / 2.0, spec50.usableRangeMi.toDouble(), 2.0)
  }

  @Test
  fun hillClimbPhysics_producesRealisticWattsAndNoDoubleCda() {
    val flat = RuralPevPhysics.computeHillClimbPower(totalLbs = 240.0, speedMph = 20.0, gradePct = 0.0, packVoltage = 72.0, rollingCrr = 0.015)
    val steep = RuralPevPhysics.computeHillClimbPower(totalLbs = 240.0, speedMph = 20.0, gradePct = 10.0, packVoltage = 72.0, rollingCrr = 0.015)
    assertTrue("20 mph flat ride should draw realistic 400–950W", flat.requiredWatts in 400.0..950.0)
    assertTrue("10% hill climb at 20 mph should draw substantially more power than flat", steep.requiredWatts > flat.requiredWatts + 900.0)
  }

  @Test
  fun copilotProCatalog_preservesAllPersonasSkillsAndBaseDirective() {
    assertTrue("Must keep >= 25 personas", CopilotProCatalog.personas12.size >= 25)
    assertTrue("Must keep >= 100 skills", CopilotProCatalog.skills100.size >= 100)
    assertTrue("County Road Steward persona must be preserved", CopilotProCatalog.personas12.any { it.name.contains("County Road Steward") })
    assertTrue("Trail Chaplain persona must be preserved", CopilotProCatalog.personas12.any { it.name.contains("Trail Chaplain") })
    val directive = CopilotProCatalog.BASE_COPILOT_BEHAVIOR_DIRECTIVE
    assertTrue("Directive must enforce Smart Telemetry Use", directive.contains("SMART TELEMETRY"))
    assertTrue("Directive must enforce Varied Openers", directive.contains("VARIED OPENERS"))
    assertTrue("Directive must enforce Natural Pacing", directive.contains("NATURAL PACING"))
    assertFalse("Directive must not be blank", directive.isBlank())
  }
}
