package com.example

import com.example.hardware.CrashDetectionStage
import com.example.hardware.CrashImpactDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrashDetectorTest {

  @Test
  fun `stationary phone drop below 10 kmh never triggers stage 1 impact`() {
    val detector = CrashImpactDetector()
    val startMs = 1_000L
    // Walk/stationary at 2 km/h after grace period
    var t = 6_000L
    repeat(5) {
      val triggered =
        detector.evaluate3StageSample(
          recording = true,
          gForce = 12.0f,
          thresholdG = 8.0f,
          rideStartTimeMs = startMs,
          speedKmh = 2.0,
          hasGpsSpeedFix = true,
          pitchDeg = 75f,
          rollDeg = 80f,
          maxGyroDps = 280f,
          nowMs = t,
        )
      assertFalse("Dropped phone at 2 km/h must never trigger crash SOS", triggered)
      t += 50L
    }
    assertEquals(CrashDetectionStage.IDLE, detector.currentStage)
  }

  @Test
  fun `riding hard pothole without tumble expires back to IDLE`() {
    val detector = CrashImpactDetector()
    val startMs = 1_000L

    // Moving at 35 km/h and hits a hard bump (2 high-G samples) while staying upright
    detector.evaluate3StageSample(true, 9.2f, 8.0f, startMs, 35.0, true, 5f, 3f, 20f, 6_000L)
    detector.evaluate3StageSample(true, 9.5f, 8.0f, startMs, 34.0, true, 6f, 4f, 25f, 6_050L)
    assertEquals(CrashDetectionStage.IMPACT_DETECTED, detector.currentStage)

    // Continues upright (low pitch/roll/gyro) past tumbleWindowMs (2500ms)
    val confirmed =
      detector.evaluate3StageSample(true, 1.0f, 8.0f, startMs, 28.0, true, 4f, 2f, 15f, 9_000L)
    assertFalse(confirmed)
    assertEquals(CrashDetectionStage.IDLE, detector.currentStage)
  }

  @Test
  fun `riding back up at 8 kmh during immobility watch cancels crash SOS`() {
    val detector = CrashImpactDetector()
    val startMs = 1_000L

    // Stage 1: Speed gate >= 10 km/h + 2 impact samples
    detector.evaluate3StageSample(true, 9.0f, 8.0f, startMs, 26.0, true, 10f, 8f, 40f, 6_000L)
    detector.evaluate3StageSample(true, 10.5f, 8.0f, startMs, 25.0, true, 15f, 12f, 90f, 6_050L)
    assertEquals(CrashDetectionStage.IMPACT_DETECTED, detector.currentStage)

    // Stage 2: Tumble confirmed (pitch 68 deg, gyro 240 deg/s)
    detector.evaluate3StageSample(true, 2.5f, 8.0f, startMs, 14.0, true, 68f, 22f, 240f, 6_400L)
    assertEquals(CrashDetectionStage.IMMOBILITY_WATCH, detector.currentStage)

    // Stage 3: Rider recovers and accelerates to 8 km/h -> cancels alert!
    val confirmed =
      detector.evaluate3StageSample(true, 1.0f, 8.0f, startMs, 8.0, true, 5f, 4f, 10f, 8_000L)
    assertFalse(confirmed)
    assertEquals(CrashDetectionStage.IDLE, detector.currentStage)
  }

  @Test
  fun `full 3 stage crash impact tumble and immobility confirms SOS alert`() {
    val detector = CrashImpactDetector()
    val startMs = 1_000L

    // Stage 1: Moving at 32 km/h + violent impact spike
    detector.evaluate3StageSample(true, 9.5f, 8.0f, startMs, 32.0, true, 8f, 5f, 35f, 6_000L)
    detector.evaluate3StageSample(true, 11.0f, 8.0f, startMs, 30.0, true, 18f, 15f, 110f, 6_050L)
    assertEquals(CrashDetectionStage.IMPACT_DETECTED, detector.currentStage)

    // Stage 2: Rig rolls > 55 deg with high rotation
    detector.evaluate3StageSample(true, 2.8f, 8.0f, startMs, 12.0, true, 25f, 72f, 260f, 6_350L)
    assertEquals(CrashDetectionStage.IMMOBILITY_WATCH, detector.currentStage)

    // Before 3.5s immobility window expires, should not alert yet
    val beforeWindow =
      detector.evaluate3StageSample(true, 1.0f, 8.0f, startMs, 0.5, true, 10f, 82f, 4f, 8_800L)
    assertFalse(beforeWindow)

    // After >= 3.5s immobility (< 4 km/h, ~1G, calm gyro) -> SOS fires!
    val confirmed =
      detector.evaluate3StageSample(true, 1.0f, 8.0f, startMs, 0.2, true, 10f, 82f, 3f, 10_000L)
    assertTrue("Full 3-stage crash sequence must confirm SOS", confirmed)
    assertEquals(CrashDetectionStage.IDLE, detector.currentStage)
  }
}
