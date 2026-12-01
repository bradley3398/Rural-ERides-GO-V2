package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.CustomPevBuildEngine
import com.example.core.PevBatteryPhysics
import com.example.data.CustomPevBuild
import com.example.data.PevCatalogData
import com.example.data.PevSpecRecord
import com.example.ui.compartments.LocalCompartmentPopups
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalFilterChip
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.components.formatSpeedValue
import com.example.ui.components.speedUnitLabel
import com.example.ui.components.tacticalOutlinedTextFieldColors
import com.example.ui.theme.LocalTacticalChrome
import com.example.viewmodel.CockpitViewModel
import com.example.viewmodel.MechanicViewModel
import com.example.viewmodel.SessionViewModel

@Composable
fun MechanicCustomBuildTab(
  mechanicVm: MechanicViewModel,
  cockpitVm: CockpitViewModel,
  sessionVm: SessionViewModel,
  distanceUnit: String,
) {
  val ctx = LocalContext.current
  val chrome = LocalTacticalChrome.current
  val popups = LocalCompartmentPopups.current
  val activeUser by sessionVm.activeUser.collectAsStateWithLifecycle()
  val draft by mechanicVm.draftBuild.collectAsStateWithLifecycle()
  val sim by mechanicVm.buildSimulation.collectAsStateWithLifecycle()
  val savedBuilds by mechanicVm.savedBuilds.collectAsStateWithLifecycle()
  val buildStatus by mechanicVm.buildStatusMsg.collectAsStateWithLifecycle()

  var presetQuery by remember { mutableStateOf("") }
  val filteredPresets =
    remember(presetQuery) {
      PevCatalogData.BUILT_IN_SPECS.filter { spec ->
        presetQuery.isBlank() ||
          spec.name.contains(presetQuery, true) ||
          spec.brand.contains(presetQuery, true) ||
          spec.category.contains(presetQuery, true)
      }.take(16)
    }

  LaunchedEffect(buildStatus) {
    if (buildStatus.isNotBlank()) {
      Toast.makeText(ctx, buildStatus, Toast.LENGTH_SHORT).show()
      mechanicVm.clearBuildStatus()
    }
  }

  fun deployBuildToGarage(buildToDeploy: CustomPevBuild) {
    val uid = activeUser?.uid?.ifBlank { "local_pilot" } ?: "local_pilot"
    val vehicle = CustomPevBuildEngine.toPevVehicle(buildToDeploy)
    cockpitVm.saveVehicle(
      uid = uid,
      vehicle = vehicle,
      setActive = true,
      onActiveSelected = { newVid ->
        sessionVm.setActiveVehicleId(newVid)
        mechanicVm.markBuildDeployed(buildToDeploy.id, newVid)
      },
    )
    Toast.makeText(ctx, "Deployed ${vehicle.name} to active Garage!", Toast.LENGTH_SHORT).show()
  }

  Column(Modifier.fillMaxSize()) {
    // Sticky Live Simulation Header
    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerHigh,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
      shape = chrome.cardShape,
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
      Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            Text(
              draft.name.ifBlank { "Custom PEV Build Studio" },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Black,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              "${draft.seriesCount}S${draft.parallelCount}P • ${sim.nominalVoltageV.toInt()}V (${sim.fullChargeVoltageV}V peak) • ${sim.packWh}Wh • ${sim.totalCells} cells",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Surface(
            color =
              if (sim.hasCriticalIssue) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.primaryContainer,
            shape = chrome.smallShape,
          ) {
            Text(
              text = if (sim.hasCriticalIssue) "CHECK SPEC" else "$${sim.estimatedCostUsd.toInt()}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Black,
              color =
                if (sim.hasCriticalIssue) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          SimMetricMini("Top Speed", "${"%.0f".format(formatSpeedValue(sim.topSpeedKmh, distanceUnit))} ${speedUnitLabel(distanceUnit)}")
          SimMetricMini("Torque", "${sim.torqueNm.toInt()} Nm")
          SimMetricMini("Grade", "${sim.maxGradePct.toInt()}%")
          SimMetricMini("Range", "${"%.0f".format(if (distanceUnit == "km") sim.estimatedRangeKm else sim.estimatedRangeMi)} ${if (distanceUnit == "km") "km" else "mi"}")
          SimMetricMini("Weight", "${sim.totalWeightLbs.toInt()} lb")
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Safety Warnings Banner
      if (sim.issues.isNotEmpty()) {
        item {
          Surface(
            color =
              if (sim.hasCriticalIssue) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f)
              else MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
            shape = chrome.cardShape,
            border =
              BorderStroke(
                1.dp,
                if (sim.hasCriticalIssue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
              ),
            modifier = Modifier.fillMaxWidth().testTag("build_safety_banner"),
          ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              sim.issues.forEach { issue ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  Icon(
                    if (issue.severity == "CRITICAL") Icons.Default.ErrorOutline else Icons.Default.WarningAmber,
                    contentDescription = issue.title,
                    tint = if (issue.severity == "CRITICAL") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(16.dp),
                  )
                  Column {
                    Text(issue.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
                    Text(issue.detail, style = MaterialTheme.typography.bodySmall)
                  }
                }
              }
            }
          }
        }
      }

      // 1. Chassis Preset Seeder
      item {
        TacticalCard(title = "1. Base Chassis & Catalog Seeder") {
          OutlinedTextField(
            value = draft.name,
            onValueChange = { v -> mechanicVm.updateDraftBuild { it.copy(name = v.take(64)) } },
            label = { Text("Custom Build Name") },
            singleLine = true,
            colors = tacticalOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("build_name_input"),
          )
          Spacer(Modifier.height(6.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(listOf("SCOOTER", "EBIKE", "EUC", "ONEWHEEL", "EMOTO", "ESKATE", "SURRON")) { cat ->
              TacticalFilterChip(
                selected = draft.category.equals(cat, ignoreCase = true),
                onClick = { mechanicVm.updateDraftBuild { it.copy(category = cat) } },
                label = cat,
                modifier = Modifier.testTag("build_cat_$cat"),
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          OutlinedTextField(
            value = presetQuery,
            onValueChange = { presetQuery = it },
            label = { Text("Seed from Built-in Catalog (Sur-Ron, VSETT, Wolf, Aventure...)") },
            singleLine = true,
            colors = tacticalOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("build_preset_search_input"),
          )
          Spacer(Modifier.height(6.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filteredPresets) { spec: PevSpecRecord ->
              TacticalOutlinedButton(
                onClick = { mechanicVm.seedDraftFromPreset(spec) },
                modifier = Modifier.testTag("seed_preset_${spec.name.lowercase().replace(' ', '_')}"),
              ) {
                Text("${spec.brand} ${spec.name}", maxLines = 1, softWrap = false)
              }
            }
          }
        }
      }

      // 2. Battery Pack Architect (SxP + Cell Chemistry + BMS)
      item {
        TacticalCard(title = "2. Battery Pack & BMS Architect") {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StepperChip(
              label = "Series (S)",
              valueText = "${draft.seriesCount}S",
              onMinus = { mechanicVm.updateDraftBuild { it.copy(seriesCount = (it.seriesCount - 1).coerceAtLeast(4)) } },
              onPlus = { mechanicVm.updateDraftBuild { it.copy(seriesCount = (it.seriesCount + 1).coerceAtMost(60)) } },
              tagPrefix = "build_series",
              modifier = Modifier.weight(1f),
            )
            StepperChip(
              label = "Parallel (P)",
              valueText = "${draft.parallelCount}P",
              onMinus = { mechanicVm.updateDraftBuild { it.copy(parallelCount = (it.parallelCount - 1).coerceAtLeast(1)) } },
              onPlus = { mechanicVm.updateDraftBuild { it.copy(parallelCount = (it.parallelCount + 1).coerceAtMost(24)) } },
              tagPrefix = "build_parallel",
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(Modifier.height(6.dp))
          Text("Cell Chemistry & Model", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CustomPevBuildEngine.CELL_PRESETS) { cell ->
              TacticalFilterChip(
                selected = draft.cellModel.equals(cell.model, ignoreCase = true),
                onClick = { mechanicVm.updateDraftBuild { it.copy(cellModel = cell.model) } },
                label = "${cell.model.removePrefix("21700 ")} (${cell.capAh}Ah/${cell.maxContAmps.toInt()}A)",
                modifier = Modifier.testTag("cell_preset_${cell.model.lowercase().replace(' ', '_')}"),
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = draft.bmsContinuousAmps.toInt().toString(),
              onValueChange = { v ->
                v.toDoubleOrNull()?.let { a -> mechanicVm.updateDraftBuild { it.copy(bmsContinuousAmps = a.coerceIn(10.0, 800.0)) } }
              },
              label = { Text("BMS Max Cont (A)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f).testTag("build_bms_amps_input"),
            )
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = chrome.smallShape,
              modifier = Modifier.weight(1f),
            ) {
              Column(Modifier.padding(8.dp)) {
                Text("Pack Limits", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                Text("${sim.packAh}Ah • ${sim.packContinuousAmps.toInt()}A cont", style = MaterialTheme.typography.labelSmall)
                Text("Cutoff ${sim.cutoffVoltageV}V • ${sim.peakDischargeCRate}C", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
              }
            }
          }
        }
      }

      // 3. Controller & Motor Drivetrain
      item {
        TacticalCard(title = "3. Controller & Motor Drivetrain") {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(CustomPevBuildEngine.CONTROLLER_PRESETS) { (name, maxV, amps) ->
              TacticalFilterChip(
                selected = draft.controllerModel.equals(name, ignoreCase = true),
                onClick = {
                  mechanicVm.updateDraftBuild {
                    it.copy(
                      controllerModel = name,
                      controllerMaxVoltage = maxV,
                      controllerPhaseAmps = amps.first,
                      controllerBatteryAmps = amps.second,
                    )
                  }
                },
                label = "$name (${maxV.toInt()}V)",
                modifier = Modifier.testTag("ctrl_preset_${name.lowercase().replace(' ', '_')}"),
              )
            }
          }
          Spacer(Modifier.height(6.dp))
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = draft.controllerMaxVoltage.toInt().toString(),
              onValueChange = { v ->
                v.toDoubleOrNull()?.let { mv -> mechanicVm.updateDraftBuild { it.copy(controllerMaxVoltage = mv.coerceIn(24.0, 250.0)) } }
              },
              label = { Text("Ctrl Max V") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.controllerBatteryAmps.toInt().toString(),
              onValueChange = { v ->
                v.toDoubleOrNull()?.let { ba -> mechanicVm.updateDraftBuild { it.copy(controllerBatteryAmps = ba.coerceIn(10.0, 600.0)) } }
              },
              label = { Text("Batt Amps") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.controllerPhaseAmps.toInt().toString(),
              onValueChange = { v ->
                v.toDoubleOrNull()?.let { pa -> mechanicVm.updateDraftBuild { it.copy(controllerPhaseAmps = pa.coerceIn(10.0, 1200.0)) } }
              },
              label = { Text("Phase Amps") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(Modifier.height(6.dp))
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = draft.motorKv.toInt().toString(),
              onValueChange = { v ->
                v.toDoubleOrNull()?.let { kv -> mechanicVm.updateDraftBuild { it.copy(motorKv = kv.coerceIn(5.0, 500.0)) } }
              },
              label = { Text("Motor KV") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.gearRatio.toString(),
              onValueChange = { v ->
                v.toDoubleOrNull()?.let { gr -> mechanicVm.updateDraftBuild { it.copy(gearRatio = gr.coerceIn(0.5, 25.0)) } }
              },
              label = { Text("Gear Ratio") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.wheelDiameterIn.toString(),
              onValueChange = { v ->
                v.toDoubleOrNull()?.let { wd -> mechanicVm.updateDraftBuild { it.copy(wheelDiameterIn = wd.coerceIn(4.0, 36.0)) } }
              },
              label = { Text("Wheel (in)") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
          }
          Spacer(Modifier.height(6.dp))
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = draft.tireSpec,
              onValueChange = { v -> mechanicVm.updateDraftBuild { it.copy(tireSpec = v.take(40)) } },
              label = { Text("Tires") },
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = draft.brakeSpec,
              onValueChange = { v -> mechanicVm.updateDraftBuild { it.copy(brakeSpec = v.take(40)) } },
              label = { Text("Brakes") },
              singleLine = true,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.weight(1f),
            )
          }
        }
      }

      // 4. Actions: Save Build, Deploy to Garage, Open in 3D Lab
      item {
        TacticalCard(title = "4. Workshop Deployment") {
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TacticalButton(
              onClick = { mechanicVm.saveDraftBuild() },
              modifier = Modifier.weight(1f).testTag("save_custom_build_button"),
            ) {
              Icon(Icons.Default.Save, contentDescription = "Save Build", modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Save Build", maxLines = 1, softWrap = false)
            }
            TacticalButton(
              onClick = { deployBuildToGarage(draft) },
              colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
              modifier = Modifier.weight(1f).testTag("deploy_custom_build_button"),
            ) {
              Icon(Icons.Default.Garage, contentDescription = "Deploy to Garage", modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Deploy to Garage", maxLines = 1, softWrap = false)
            }
          }
          Spacer(Modifier.height(6.dp))
          TacticalOutlinedButton(
            onClick = { popups?.open3dLab() },
            modifier = Modifier.fillMaxWidth().testTag("open_build_in_3d_lab_button"),
          ) {
            Icon(Icons.Default.ViewInAr, contentDescription = "Inspect in 3D Lab", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Inspect Drivetrain & Pack in 3D Lab", maxLines = 1, softWrap = false)
          }
        }
      }

      // 5. Saved Custom Builds Vault
      item {
        TacticalCard(title = "Saved Custom Builds (${savedBuilds.size})") {
          if (savedBuilds.isEmpty()) {
            Text(
              "No saved custom builds yet. Tune SxP cells, controller amps & gearing above and tap Save Build.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              savedBuilds.forEach { b ->
                Surface(
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  shape = chrome.smallShape,
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                  modifier = Modifier.fillMaxWidth().testTag("saved_build_card_${b.id}"),
                ) {
                  Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                      Column(Modifier.weight(1f)) {
                        Text(b.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                          "${b.category} • ${b.seriesCount}S${b.parallelCount}P ${b.cellModel} • ${b.computedWh}Wh",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                          "Est. ${"%.0f".format(formatSpeedValue(b.computedTopSpeedKmh, distanceUnit))} ${speedUnitLabel(distanceUnit)} • ${b.computedTorqueNm.toInt()}Nm • ~$${b.estimatedCostUsd.toInt()}",
                          style = MaterialTheme.typography.labelSmall,
                        )
                      }
                      if (b.deployedVehicleId.isNotBlank()) {
                        Icon(
                          Icons.Default.CheckCircle,
                          contentDescription = "Deployed to Garage",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      IconButton(onClick = { mechanicVm.deleteCustomBuild(b.id) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Build")
                      }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                      TacticalOutlinedButton(
                        onClick = { mechanicVm.loadSavedBuild(b) },
                        modifier = Modifier.weight(1f),
                      ) { Text("Load Spec", maxLines = 1, softWrap = false) }
                      TacticalButton(
                        onClick = { deployBuildToGarage(b) },
                        modifier = Modifier.weight(1f),
                      ) { Text("Deploy", maxLines = 1, softWrap = false) }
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

@Composable
private fun SimMetricMini(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
  }
}

@Composable
private fun StepperChip(
  label: String,
  valueText: String,
  onMinus: () -> Unit,
  onPlus: () -> Unit,
  tagPrefix: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceVariant,
    shape = LocalTacticalChrome.current.smallShape,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      FilledTonalIconButton(
        onClick = onMinus,
        modifier = Modifier.size(48.dp).testTag("${tagPrefix}_minus"),
      ) {
        Icon(Icons.Default.Remove, contentDescription = "Decrease $label")
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valueText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
      }
      FilledTonalIconButton(
        onClick = onPlus,
        modifier = Modifier.size(48.dp).testTag("${tagPrefix}_plus"),
      ) {
        Icon(Icons.Default.Add, contentDescription = "Increase $label")
      }
    }
  }
}
