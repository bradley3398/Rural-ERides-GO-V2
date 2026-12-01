package com.example.core

import com.example.data.CustomPevBuild
import com.example.data.PevSpecRecord
import com.example.data.PevVehicle
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class BatteryCellPreset(
  val model: String,
  val chemistry: String,
  val nominalV: Double,
  val maxV: Double,
  val cutoffV: Double,
  val capAh: Double,
  val maxContAmps: Double,
  val irMohm: Double,
  val weightG: Double,
  val unitCostUsd: Double,
)

data class BuildSafetyIssue(
  val severity: String, // "CRITICAL" or "WARNING"
  val title: String,
  val detail: String,
)

data class BuildSimulationOutput(
  val nominalVoltageV: Double,
  val fullChargeVoltageV: Double,
  val cutoffVoltageV: Double,
  val packAh: Double,
  val packWh: Int,
  val totalCells: Int,
  val packWeightLbs: Double,
  val totalWeightLbs: Double,
  val packContinuousAmps: Double,
  val packIrMohm: Double,
  val peakElectricalWatts: Int,
  val peakDischargeCRate: Double,
  val topSpeedKmh: Double,
  val topSpeedMph: Double,
  val torqueNm: Double,
  val maxGradePct: Double,
  val estimatedRangeKm: Double,
  val estimatedRangeMi: Double,
  val estimatedCostUsd: Double,
  val issues: List<BuildSafetyIssue>,
) {
  val hasCriticalIssue: Boolean
    get() = issues.any { it.severity == "CRITICAL" }
}

object CustomPevBuildEngine {

  val CELL_PRESETS: List<BatteryCellPreset> =
    listOf(
      BatteryCellPreset(
        model = "21700 Molicel P45B",
        chemistry = "NMC",
        nominalV = 3.6,
        maxV = 4.20,
        cutoffV = 2.50,
        capAh = 4.5,
        maxContAmps = 45.0,
        irMohm = 14.0,
        weightG = 70.0,
        unitCostUsd = 6.25,
      ),
      BatteryCellPreset(
        model = "21700 Molicel P42A",
        chemistry = "NMC",
        nominalV = 3.6,
        maxV = 4.20,
        cutoffV = 2.50,
        capAh = 4.2,
        maxContAmps = 45.0,
        irMohm = 15.0,
        weightG = 67.0,
        unitCostUsd = 5.10,
      ),
      BatteryCellPreset(
        model = "21700 Samsung 50S",
        chemistry = "NMC_21700",
        nominalV = 3.6,
        maxV = 4.20,
        cutoffV = 2.50,
        capAh = 5.0,
        maxContAmps = 35.0,
        irMohm = 18.0,
        weightG = 72.0,
        unitCostUsd = 5.40,
      ),
      BatteryCellPreset(
        model = "21700 Samsung 40T",
        chemistry = "NMC",
        nominalV = 3.6,
        maxV = 4.20,
        cutoffV = 2.50,
        capAh = 4.0,
        maxContAmps = 35.0,
        irMohm = 16.0,
        weightG = 69.0,
        unitCostUsd = 4.75,
      ),
      BatteryCellPreset(
        model = "21700 LG M50LT",
        chemistry = "NMC_21700",
        nominalV = 3.6,
        maxV = 4.20,
        cutoffV = 2.50,
        capAh = 4.9,
        maxContAmps = 14.4,
        irMohm = 24.0,
        weightG = 68.0,
        unitCostUsd = 3.95,
      ),
      BatteryCellPreset(
        model = "21700 EVE 50E",
        chemistry = "NMC_21700",
        nominalV = 3.6,
        maxV = 4.20,
        cutoffV = 2.50,
        capAh = 5.0,
        maxContAmps = 15.0,
        irMohm = 22.0,
        weightG = 69.0,
        unitCostUsd = 3.65,
      ),
      BatteryCellPreset(
        model = "32700 LFP Prismatic",
        chemistry = "LFP",
        nominalV = 3.2,
        maxV = 3.65,
        cutoffV = 2.50,
        capAh = 6.5,
        maxContAmps = 20.0,
        irMohm = 12.0,
        weightG = 145.0,
        unitCostUsd = 4.50,
      ),
    )

  val CONTROLLER_PRESETS: List<Triple<String, Double, Pair<Double, Double>>> =
    listOf(
      Triple("VESC 100/250", 100.0, 250.0 to 160.0),
      Triple("Tronic X12 105V", 105.0, 380.0 to 200.0),
      Triple("VESC 75/300 R3", 75.0, 300.0 to 150.0),
      Triple("Torp TC500 84V", 84.0, 500.0 to 220.0),
      Triple("Nucular P24F 96V", 96.0, 450.0 to 240.0),
      Triple("FarDriver ND72680", 90.0, 680.0 to 300.0),
      Triple("Begode 134.4V High-Power", 140.0, 420.0 to 180.0),
      Triple("OEM 60V Sinewave", 67.2, 95.0 to 55.0),
    )

  fun cellPresetFor(cellModel: String): BatteryCellPreset =
    CELL_PRESETS.firstOrNull {
      it.model.equals(cellModel.trim(), ignoreCase = true) ||
        it.model.contains(cellModel.trim(), ignoreCase = true)
    } ?: CELL_PRESETS.first()

  fun simulate(
    build: CustomPevBuild,
    riderWeightLbs: Double = 175.0,
  ): BuildSimulationOutput {
    val s = build.seriesCount.coerceIn(4, 60)
    val p = build.parallelCount.coerceIn(1, 24)
    val cell = cellPresetFor(build.cellModel)

    val nominalV = s * cell.nominalV
    val fullV = s * cell.maxV
    val cutoffV = s * cell.cutoffV
    val packAh = p * cell.capAh
    val packWh = (nominalV * packAh).roundToInt().coerceAtLeast(50)
    val totalCells = s * p
    val packContinuousAmps = p * cell.maxContAmps
    val packIrMohm = (s * cell.irMohm) / p.toDouble()

    // Battery mass with ~18% nickel strips, BMS, fishpaper & shrinkwrap overhead
    val packWeightLbs = (totalCells * cell.weightG * 1.18) / 453.59237
    val baseChassisLbs =
      when (build.category.uppercase()) {
        "ESKATE" -> 15.0
        "ONEWHEEL" -> 23.0
        "EUC" -> 42.0
        "SCOOTER" -> 48.0
        "EBIKE", "EFATBIKE", "EFOLDING" -> 44.0
        "SURRON", "EMOTO", "EDIRTBIKE" -> 82.0
        "EMOPED", "ECARGO", "ETRIKE" -> 76.0
        "EGOKART", "EATV" -> 125.0
        else -> 50.0
      }
    val drivetrainLbs =
      (build.motorWatts.coerceIn(100, 50000) / 1000.0) * 3.8 + 4.5
    val totalWeightLbs = (baseChassisLbs + packWeightLbs + drivetrainLbs).coerceIn(10.0, 1000.0)

    // Loaded speed: account for ~6% voltage sag & ~87% aero/rolling mechanical ceiling
    val wheelDiaIn = build.wheelDiameterIn.coerceIn(4.0, 36.0)
    val gearRatio = build.gearRatio.coerceIn(0.5, 25.0)
    val motorKv = build.motorKv.coerceIn(5.0, 500.0)
    val loadedVolts = nominalV * 0.94
    val motorRpm = loadedVolts * motorKv
    val wheelRpm = motorRpm / gearRatio
    val wheelCircumferenceM = PI * (wheelDiaIn * 0.0254)
    val freeSpinKmh = (wheelRpm * wheelCircumferenceM * 60.0) / 1000.0
    val topSpeedKmh = (freeSpinKmh * 0.87).coerceIn(10.0, 220.0)
    val topSpeedMph = topSpeedKmh * PevBatteryPhysics.MI_PER_KM

    // Torque at wheel: Kt (Nm / PhaseAmp) = 8.27 / Kv
    val phaseAmps = build.controllerPhaseAmps.coerceIn(10.0, 1200.0)
    val kt = 8.27 / motorKv
    val motorTorqueNm = phaseAmps * kt
    val wheelTorqueNm = (motorTorqueNm * gearRatio * 0.90).coerceIn(6.0, 800.0)

    // Climbable grade from wheel tractive force vs total rider+rig mass
    val totalMassKg = (totalWeightLbs + riderWeightLbs.coerceIn(70.0, 400.0)) * 0.45359237
    val wheelRadiusM = (wheelDiaIn * 0.0254) / 2.0
    val tractiveN = wheelTorqueNm / wheelRadiusM.coerceAtLeast(0.05)
    val sinSlope = (tractiveN / (totalMassKg * 9.81)).coerceIn(0.0, 0.78)
    val maxGradePct =
      ((sinSlope / sqrt((1.0 - sinSlope * sinSlope).coerceAtLeast(0.01))) * 100.0)
        .coerceIn(4.0, 100.0)

    // Real-world range based on vehicle aero drag class & combined weight
    val baseWhPerKm =
      when (build.category.uppercase()) {
        "ESKATE" -> 12.5
        "ONEWHEEL" -> 14.5
        "EUC" -> 16.5
        "SCOOTER" -> 21.0
        "EBIKE", "EFOLDING" -> 15.5
        "EFATBIKE", "EMOPED" -> 22.0
        "SURRON", "EMOTO", "EDIRTBIKE" -> 31.0
        "ECARGO", "ETRIKE" -> 26.0
        "EGOKART", "EATV" -> 36.0
        else -> 21.0
      }
    val massFactor = (totalMassKg / 105.0).coerceIn(0.65, 2.0)
    val speedFactor = (topSpeedKmh / 55.0).coerceIn(0.75, 1.55)
    val effWhPerKm = (baseWhPerKm * (0.65 + 0.35 * massFactor) * (0.75 + 0.25 * speedFactor))
    val rangeKm = ((packWh * 0.88) / effWhPerKm).coerceIn(4.0, 650.0)
    val rangeMi = rangeKm * PevBatteryPhysics.MI_PER_KM

    val batteryAmps = build.controllerBatteryAmps.coerceIn(10.0, 600.0)
    val peakWatts = (batteryAmps * loadedVolts).roundToInt().coerceAtLeast(100)
    val cRate = if (packAh > 0.1) batteryAmps / packAh else 0.0

    // BOM Cost estimate
    val cellsCost = totalCells * cell.unitCostUsd
    val bmsCost = 85.0 + (build.bmsContinuousAmps * 0.65)
    val controllerCost = 140.0 + (build.controllerMaxVoltage * 1.4) + (phaseAmps * 0.45)
    val motorCost = 160.0 + (build.motorWatts.coerceIn(100, 50000) * 0.07)
    val chassisHardwareCost =
      when (build.category.uppercase()) {
        "ESKATE" -> 420.0
        "ONEWHEEL" -> 580.0
        "EUC" -> 760.0
        "SCOOTER" -> 690.0
        "SURRON", "EMOTO", "EDIRTBIKE" -> 1650.0
        "EGOKART", "EATV" -> 1450.0
        else -> 640.0
      }
    val estCost = (cellsCost + bmsCost + controllerCost + motorCost + chassisHardwareCost)

    // Safety & compatibility checks
    val issues = mutableListOf<BuildSafetyIssue>()
    if (fullV > build.controllerMaxVoltage) {
      issues +=
        BuildSafetyIssue(
          severity = "CRITICAL",
          title = "Overvoltage MOSFET Hazard",
          detail = "Full charge ${"%.1f".format(fullV)}V exceeds controller limit ${"%.1f".format(build.controllerMaxVoltage)}V.",
        )
    } else if (fullV > build.controllerMaxVoltage * 0.94) {
      issues +=
        BuildSafetyIssue(
          severity = "WARNING",
          title = "Tight Regen Voltage Headroom",
          detail = "Full ${"%.1f".format(fullV)}V sits within 6% of ${"%.1f".format(build.controllerMaxVoltage)}V cap during regen braking.",
        )
    }
    if (batteryAmps > build.bmsContinuousAmps) {
      issues +=
        BuildSafetyIssue(
          severity = "CRITICAL",
          title = "BMS Over-Current Cutoff",
          detail = "Controller battery amps (${batteryAmps.toInt()}A) exceed BMS rating (${build.bmsContinuousAmps.toInt()}A).",
        )
    }
    if (batteryAmps > packContinuousAmps * 1.15) {
      issues +=
        BuildSafetyIssue(
          severity = "CRITICAL",
          title = "Cell Thermal Over-Current",
          detail = "Drawing ${batteryAmps.toInt()}A > ${p}P ${cell.model} continuous ceiling (${packContinuousAmps.toInt()}A).",
        )
    } else if (batteryAmps > packContinuousAmps) {
      issues +=
        BuildSafetyIssue(
          severity = "WARNING",
          title = "Elevated Cell Stress",
          detail = "${batteryAmps.toInt()}A approaches ${p}P ${cell.model} limit (${packContinuousAmps.toInt()}A). Expect warm pack & sag.",
        )
    }
    if (peakWatts > build.motorWatts * 2.1) {
      issues +=
        BuildSafetyIssue(
          severity = "WARNING",
          title = "Motor Thermal Saturation Risk",
          detail = "Peak ${peakWatts}W is >2x motor continuous ${build.motorWatts}W; add statorade + thermistor.",
        )
    }

    return BuildSimulationOutput(
      nominalVoltageV = round2(nominalV),
      fullChargeVoltageV = round2(fullV),
      cutoffVoltageV = round2(cutoffV),
      packAh = round2(packAh),
      packWh = packWh,
      totalCells = totalCells,
      packWeightLbs = round1(packWeightLbs),
      totalWeightLbs = round1(totalWeightLbs),
      packContinuousAmps = round1(packContinuousAmps),
      packIrMohm = round1(packIrMohm),
      peakElectricalWatts = peakWatts,
      peakDischargeCRate = round2(cRate),
      topSpeedKmh = round1(topSpeedKmh),
      topSpeedMph = round1(topSpeedMph),
      torqueNm = round1(wheelTorqueNm),
      maxGradePct = round1(maxGradePct),
      estimatedRangeKm = round1(rangeKm),
      estimatedRangeMi = round1(rangeMi),
      estimatedCostUsd = estCost.roundToInt().toDouble(),
      issues = issues,
    )
  }

  fun applySimulation(build: CustomPevBuild, riderWeightLbs: Double = 175.0): CustomPevBuild {
    val sim = simulate(build, riderWeightLbs)
    return build.copy(
      computedTopSpeedKmh = sim.topSpeedKmh,
      computedTorqueNm = sim.torqueNm,
      computedMaxGradePct = sim.maxGradePct,
      computedWh = sim.packWh,
      computedRangeKm = sim.estimatedRangeKm,
      computedWeightLbs = sim.totalWeightLbs,
      estimatedCostUsd = sim.estimatedCostUsd,
    )
  }

  fun seedFromSpec(spec: PevSpecRecord, userId: String = ""): CustomPevBuild {
    val nomV = spec.nominalVoltage.coerceIn(24, 168)
    val series =
      when {
        nomV >= 148 -> 36
        nomV >= 130 -> 32
        nomV >= 120 -> 30
        nomV >= 100 -> 24
        nomV >= 90 -> 26
        nomV >= 82 -> 20
        nomV >= 70 -> 20
        nomV >= 58 -> 16
        nomV >= 50 -> 14
        nomV >= 44 -> 13
        nomV >= 34 -> 10
        else -> 14
      }
    val whParsed = Regex("(\\d+(?:\\.\\d+)?)\\s*Wh", RegexOption.IGNORE_CASE).find(spec.battery)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 1200.0
    val estAh = (whParsed / nomV.coerceAtLeast(24)).coerceIn(8.0, 90.0)
    val parallel = (estAh / 4.5).roundToInt().coerceIn(2, 16)
    val wattsParsed = Regex("(\\d{3,5})\\s*W", RegexOption.IGNORE_CASE).find(spec.motorPower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 2500
    val wheelDiaParsed =
      Regex("(\\d+(?:\\.\\d+)?)").find(spec.tireProfile)?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.coerceIn(5.0, 29.0)
        ?: when (spec.category.uppercase()) {
          "SCOOTER" -> 11.0
          "EUC" -> 18.0
          "ONEWHEEL" -> 11.5
          "ESKATE" -> 4.5
          "EMOTO", "SURRON", "EDIRTBIKE" -> 19.0
          else -> 20.0
        }
    val gear = if (spec.category.uppercase() in listOf("EMOTO", "SURRON", "EDIRTBIKE", "ESKATE")) 4.5 else 1.0
    val kv =
      when (spec.category.uppercase()) {
        "EMOTO", "SURRON", "EDIRTBIKE" -> 85.0
        "ESKATE" -> 170.0
        "EUC" -> 14.0
        "EBIKE", "EFATBIKE" -> 12.0
        else -> 26.0
      }
    val ctrlMaxV = maxOf(nomV * 1.4, series * 4.2 + 12.0).roundToInt().toDouble()
    val ctrlBatAmps = ((wattsParsed * 1.35) / nomV.coerceAtLeast(24)).coerceIn(30.0, 320.0).roundToInt().toDouble()
    val bmsAmps = maxOf(ctrlBatAmps + 20.0, parallel * 25.0)
    val rawBuild =
      CustomPevBuild(
        userId = userId,
        name = "${spec.brand} ${spec.name} Custom".trim().take(64),
        chassisPresetName = "${spec.brand} ${spec.name}".trim().take(64),
        category = spec.category.uppercase().ifBlank { "SCOOTER" },
        seriesCount = series,
        parallelCount = parallel,
        cellModel = if (parallel >= 6) "21700 Samsung 50S" else "21700 Molicel P45B",
        bmsContinuousAmps = bmsAmps,
        controllerModel = if (ctrlMaxV >= 100.0) "Tronic X12 105V" else "VESC 100/250",
        controllerMaxVoltage = ctrlMaxV,
        controllerPhaseAmps = (ctrlBatAmps * 2.1).coerceIn(60.0, 750.0),
        controllerBatteryAmps = ctrlBatAmps,
        motorModel = "${spec.brand} Custom Drive".take(48),
        motorKv = kv,
        motorWatts = wattsParsed.coerceIn(250, 30000),
        gearRatio = gear,
        wheelDiameterIn = wheelDiaParsed,
        tireSpec = spec.tireProfile.ifBlank { "${wheelDiaParsed}in All-Terrain" }.take(40),
        brakeSpec = spec.brakingSystem.ifBlank { "4-Piston Hydraulic 203mm" }.take(40),
        notes = "Seeded from ${spec.brand} ${spec.name}",
      )
    return applySimulation(rawBuild)
  }

  fun toPevVehicle(
    build: CustomPevBuild,
    existingVehicleId: String = build.deployedVehicleId,
  ): PevVehicle {
    val sim = simulate(build)
    val targetPsi =
      when (build.category.uppercase()) {
        "ONEWHEEL" -> 18.0
        "EFATBIKE" -> 22.0
        "EUC" -> 32.0
        "SCOOTER" -> 42.0
        else -> 36.0
      }
    return PevVehicle(
      id = existingVehicleId,
      userId = build.userId,
      name = build.name.ifBlank { "Custom Build" }.take(60),
      category = build.category.ifBlank { "SCOOTER" },
      batteryWh = sim.packWh.toLong(),
      batteryAh = sim.packAh,
      voltage = sim.nominalVoltageV,
      batteryChemistry = cellPresetFor(build.cellModel).chemistry,
      motorWatts = build.motorWatts.coerceIn(100, 50000),
      topSpeedKmh = sim.topSpeedKmh,
      vehicleWeightLbs = sim.totalWeightLbs,
      targetPsi = targetPsi,
      tireSize = build.tireSpec.ifBlank { "${build.wheelDiameterIn}in" }.take(40),
    )
  }

  private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0
  private fun round2(v: Double): Double = (v * 100.0).roundToInt() / 100.0
}
