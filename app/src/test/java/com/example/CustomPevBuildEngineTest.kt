package com.example

import com.example.core.CustomPevBuildEngine
import com.example.data.CustomPevBuild
import com.example.data.PevSpecRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomPevBuildEngineTest {

  @Test
  fun `simulates 20S6P Molicel P45B pack physics accurately`() {
    val build =
      CustomPevBuild(
        name = "20S6P Trail Build",
        category = "SCOOTER",
        seriesCount = 20,
        parallelCount = 6,
        cellModel = "21700 Molicel P45B",
        bmsContinuousAmps = 200.0,
        controllerModel = "VESC 100/250",
        controllerMaxVoltage = 100.0,
        controllerPhaseAmps = 300.0,
        controllerBatteryAmps = 160.0,
        motorKv = 28.0,
        motorWatts = 5000,
        gearRatio = 1.0,
        wheelDiameterIn = 11.0,
      )

    val sim = CustomPevBuildEngine.simulate(build)
    assertEquals(72.0, sim.nominalVoltageV, 0.1)
    assertEquals(84.0, sim.fullChargeVoltageV, 0.1)
    assertEquals(27.0, sim.packAh, 0.1)
    assertEquals(1944, sim.packWh)
    assertEquals(120, sim.totalCells)
    assertFalse("20S max 84V on 100V VESC with 200A BMS should have no critical issue", sim.hasCriticalIssue)
    assertTrue("Top speed should be realistic for 28Kv 11in", sim.topSpeedKmh in 45.0..120.0)
    assertTrue("Range km should be positive", sim.estimatedRangeKm > 20.0)
    assertTrue("Cost estimate should reflect cells + drivetrain", sim.estimatedCostUsd > 1200.0)
  }

  @Test
  fun `detects critical overvoltage and BMS overcurrent hazards`() {
    val unsafeBuild =
      CustomPevBuild(
        name = "Overvolted Fire Risk",
        category = "EMOTO",
        seriesCount = 24, // 24 * 4.2 = 100.8V full!
        parallelCount = 4,
        cellModel = "21700 LG M50LT", // 14.4A * 4 = 57.6A ceiling
        bmsContinuousAmps = 80.0,
        controllerModel = "OEM 60V Sinewave",
        controllerMaxVoltage = 84.0, // Below 100.8V!
        controllerPhaseAmps = 350.0,
        controllerBatteryAmps = 150.0, // Exceeds 80A BMS and 57.6A cells!
        motorKv = 90.0,
        motorWatts = 3000,
        gearRatio = 4.5,
        wheelDiameterIn = 19.0,
      )

    val sim = CustomPevBuildEngine.simulate(unsafeBuild)
    assertTrue(sim.hasCriticalIssue)
    assertTrue(sim.issues.any { it.severity == "CRITICAL" && it.title.contains("Overvoltage", ignoreCase = true) })
    assertTrue(sim.issues.any { it.severity == "CRITICAL" && it.title.contains("BMS", ignoreCase = true) })
    assertTrue(sim.issues.any { it.severity == "CRITICAL" && it.title.contains("Cell Thermal", ignoreCase = true) })
  }

  @Test
  fun `seeds custom build from catalog spec and converts to PevVehicle`() {
    val spec =
      PevSpecRecord(
        name = "Light Bee X",
        brand = "Sur-Ron",
        category = "SURRON",
        nominalVoltage = 60,
        battery = "60V 38.5Ah 2310Wh",
        motorPower = "6000W Peak Mid-Drive",
        tireProfile = "19-inch Knobby",
        brakingSystem = "4-Piston Hydraulic 203mm",
      )

    val seeded = CustomPevBuildEngine.seedFromSpec(spec, userId = "uid_1")
    assertEquals("SURRON", seeded.category)
    assertTrue(seeded.seriesCount >= 14)
    assertTrue(seeded.computedWh > 1200)
    assertTrue(seeded.computedTopSpeedKmh > 30.0)

    val vehicle = CustomPevBuildEngine.toPevVehicle(seeded, existingVehicleId = "veh_custom_1")
    assertEquals("veh_custom_1", vehicle.id)
    assertEquals(seeded.name, vehicle.name)
    assertEquals(seeded.computedWh.toLong(), vehicle.batteryWh)
    assertEquals(seeded.motorWatts, vehicle.motorWatts)
  }
}
