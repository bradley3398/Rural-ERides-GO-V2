package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.SettingsInputComponent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.PevBatteryPhysics
import com.example.data.PevVehicle
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalFilterChip
import com.example.ui.components.tacticalOutlinedTextFieldColors

enum class MechanicDiagramType(val title: String) {
  BATTERY_BMS("Battery & BMS"),
  HUB_PHASE("Motor U/V/W & Hall"),
  BRAKE_TORQUE("Brakes & Torque"),
  CHARGER_DCDC("Charger & 12V Buck"),
}

private data class DiagramNodeSpec(
  val id: String,
  val label: String,
  val specSummary: String,
  val testChecklist: String,
  val askAiPrompt: String,
  val boxXNorm: Float,
  val boxYNorm: Float,
)

@Composable
fun MechanicInteractiveDiagramsPanel(
  vehicle: PevVehicle?,
  onAskMechanicAi: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val nomV = vehicle?.voltage?.takeIf { it >= 12.0 } ?: 72.0
  val chem = vehicle?.batteryChemistry?.ifBlank { "NMC" } ?: "NMC"
  val pack = remember(nomV, chem) { PevBatteryPhysics.packProfile(nomV, chem) }
  val packWh =
    remember(vehicle, nomV, chem) {
      PevBatteryPhysics.resolvePackWh(
        batteryWh = vehicle?.batteryWh ?: 0L,
        batteryAh = vehicle?.batteryAh ?: 0.0,
        ratedVoltage = nomV,
        chemistry = chem,
        fallbackWh = 2400.0,
      )
    }
  val rigName = vehicle?.name ?: "${nomV.toInt()}V ${chem} PEV"
  val estMotorW = vehicle?.motorWatts?.takeIf { it > 0 }?.toDouble() ?: 3000.0
  val estContAmps = ((estMotorW * 1.15) / nomV).coerceIn(15.0, 250.0)
  val recommendedAwg =
    when {
      estContAmps >= 120.0 -> "6 AWG Silicone (200°C)"
      estContAmps >= 80.0 -> "8 AWG Silicone"
      estContAmps >= 45.0 -> "10 AWG Silicone"
      else -> "12 AWG Silicone"
    }

  var diagramType by remember { mutableStateOf(MechanicDiagramType.BATTERY_BMS) }
  var selectedNodeIdx by remember(diagramType) { mutableIntStateOf(0) }

  val nodes =
    remember(diagramType, rigName, pack, packWh, estContAmps, recommendedAwg) {
      when (diagramType) {
        MechanicDiagramType.BATTERY_BMS ->
          listOf(
            DiagramNodeSpec(
              id = "cells",
              label = "${pack.seriesCells}S ${pack.chemistry} Pack",
              specSummary = "Full ${"%.1f".format(pack.fullChargeV)}V • Storage ${"%.1f".format(pack.storageV)}V • Empty ${"%.1f".format(pack.cutoffEmptyV)}V (${packWh.toInt()} Wh)",
              testChecklist = "Measure resting pack voltage vs 20% turnaround reserve (${"%.1f".format(pack.lowWarningV)}V). Confirm cell groups within 0.03V.",
              askAiPrompt = "Diagnose cell balance & voltage sag for my $rigName (${pack.seriesCells}S ${pack.chemistry}, ${packWh.toInt()}Wh).",
              boxXNorm = 0.07f,
              boxYNorm = 0.22f,
            ),
            DiagramNodeSpec(
              id = "bms",
              label = "Smart BMS",
              specSummary = "Over-voltage cutoff ~${"%.2f".format(pack.seriesCells * 4.25)}V • Balance threshold ~4.16V/cell",
              testChecklist = "Inspect balance connector pins for corrosion; verify C- vs P- FET continuity when BMS is active.",
              askAiPrompt = "Walk me through testing Smart BMS discharge MOSFETs and balance leads on $rigName.",
              boxXNorm = 0.40f,
              boxYNorm = 0.22f,
            ),
            DiagramNodeSpec(
              id = "fuse",
              label = "XT90 / Breaker",
              specSummary = "Cont draw ~${estContAmps.toInt()}A • Main lead: $recommendedAwg • Use XT90-S or QS8 anti-spark",
              testChecklist = "Check plug housing for pitting or heat discoloration; torque ring terminals firmly with threadlocker where applicable.",
              askAiPrompt = "What fuse rating, connector, and $recommendedAwg checks should I perform on $rigName?",
              boxXNorm = 0.72f,
              boxYNorm = 0.22f,
            ),
            DiagramNodeSpec(
              id = "charge",
              label = "Charge Port",
              specSummary = "CC/CV Charger Output: ${"%.2f".format(pack.fullChargeV)}V • Verify polarity before probing",
              testChecklist = "Check inline charge fuse (5A–15A depending on fast charger) and GX16/LP20 pin tightness.",
              askAiPrompt = "How do I safely troubleshoot a charger not charging on $rigName (${"%.1f".format(pack.fullChargeV)}V)?",
              boxXNorm = 0.40f,
              boxYNorm = 0.65f,
            ),
          )
        MechanicDiagramType.HUB_PHASE ->
          listOf(
            DiagramNodeSpec(
              id = "ctrl",
              label = "FOC Controller",
              specSummary = "DC Bus ${nomV.toInt()}V • Cont ~${estContAmps.toInt()}A • Phase peak ~${(estContAmps * 2.4).toInt()}A",
              testChecklist = "With battery unplugged, verify diode drop (~0.45–0.65V) across B+/B- to each U/V/W phase to spot shorted MOSFETs.",
              askAiPrompt = "Guide me through MOSFET diode testing on my $rigName FOC controller.",
              boxXNorm = 0.08f,
              boxYNorm = 0.35f,
            ),
            DiagramNodeSpec(
              id = "phase",
              label = "U / V / W Phases",
              specSummary = "Yellow/Green/Blue $recommendedAwg • Symmetric <0.3 Ohm winding resistance",
              testChecklist = "Disconnect motor phases; spin wheel by hand. Smooth spin = good. Notchy cogging across all 3 = controller short!",
              askAiPrompt = "How do I test U/V/W motor phases for shorts or melted insulation on $rigName?",
              boxXNorm = 0.42f,
              boxYNorm = 0.20f,
            ),
            DiagramNodeSpec(
              id = "hall",
              label = "5V Hall & NTC",
              specSummary = "Red +5.0V • Black GND • Y/G/B signals toggle 0V <-> 5V smoothly on slow wheel turn",
              testChecklist = "Check white 5/6-pin JST connector; probe Y/G/B pins to GND while slowly rotating tire.",
              askAiPrompt = "Step-by-step Hall sensor 5V rail multimeter diagnostic for $rigName (Error 07).",
              boxXNorm = 0.42f,
              boxYNorm = 0.65f,
            ),
            DiagramNodeSpec(
              id = "motor",
              label = "Stator Core",
              specSummary = "${estMotorW}W Rated • Watch NTC thermal alarm >120°C stator / >85°C MOSFET",
              testChecklist = "Inspect phase entry at hollow axle shaft for chaffing against torque washer or swingarm.",
              askAiPrompt = "Inspect motor stator thermal limits and axle cable exit protection on $rigName.",
              boxXNorm = 0.74f,
              boxYNorm = 0.35f,
            ),
          )
        MechanicDiagramType.BRAKE_TORQUE ->
          listOf(
            DiagramNodeSpec(
              id = "lever",
              label = "Master & Cut-Off",
              specSummary = "Mineral Oil (Shimano/Zoom/Nutt) vs DOT 4/5.1 — NEVER mix fluids!",
              testChecklist = "Check brake light / regen cut-off reed switch triggers within first 5mm of lever pull.",
              askAiPrompt = "Give hydraulic brake bleed and e-brake cutoff switch setup steps for $rigName.",
              boxXNorm = 0.08f,
              boxYNorm = 0.24f,
            ),
            DiagramNodeSpec(
              id = "caliper",
              label = "Caliper Mount",
              specSummary = "M6 Adapter Bolts: 7–9 Nm + Blue Loctite 243 • Center pistons evenly",
              testChecklist = "Loosen post-mount bolts 1 turn, squeeze lever hard to clamp rotor centered, hold lever and torque alternating.",
              askAiPrompt = "How do I eliminate hydraulic rotor rub and clean sticky caliper pistons on $rigName?",
              boxXNorm = 0.42f,
              boxYNorm = 0.24f,
            ),
            DiagramNodeSpec(
              id = "rotor",
              label = "6-Bolt Rotor",
              specSummary = "M5 T25 Bolts: 6.2 Nm star pattern + Blue Loctite • Replace rotor below 1.5mm thickness",
              testChecklist = "Check disc runout (<0.2mm wobble) and clean with 99% isopropyl alcohol (no brake cleaner on seals).",
              askAiPrompt = "What are exact rotor trueing, pad bedding, and rotor min-thickness specs for $rigName?",
              boxXNorm = 0.73f,
              boxYNorm = 0.24f,
            ),
            DiagramNodeSpec(
              id = "axle",
              label = "Axle & Torque Arm",
              specSummary = "M12/M14 Hub Nut: 45–65 Nm (EUC/Moto check manual) • Split-rim bolts 10–12 Nm",
              testChecklist = "Verify anti-rotation torque washers sit flush inside dropout slot with zero rotational play under regen.",
              askAiPrompt = "Audit axle nut torque, hub play, and torque arm tightness on $rigName.",
              boxXNorm = 0.42f,
              boxYNorm = 0.65f,
            ),
          )
        MechanicDiagramType.CHARGER_DCDC ->
          listOf(
            DiagramNodeSpec(
              id = "charger",
              label = "Dual Charge Input",
              specSummary = "Max Charge V: ${"%.2f".format(pack.fullChargeV)}V • Keep rate <= 0.5C (${"%.1f".format((packWh / nomV) * 0.5)}A) for cycle longevity",
              testChecklist = "Always plug charger into wall FIRST (if sparking), or use anti-spark adapter before pack connect.",
              askAiPrompt = "Compare safe fast-charging amps vs stock charger rate for my $rigName (${packWh.toInt()}Wh).",
              boxXNorm = 0.08f,
              boxYNorm = 0.30f,
            ),
            DiagramNodeSpec(
              id = "buck",
              label = "DC-DC 12V Buck",
              specSummary = "Steps ${nomV.toInt()}V -> 12.0V (3A–10A) for headlight, horn & tail signals",
              testChecklist = "Never tap battery pack wires directly to 12V accessories; check shared ground return.",
              askAiPrompt = "How do I wire an auxiliary 12V light bar safely through a buck converter on $rigName?",
              boxXNorm = 0.44f,
              boxYNorm = 0.65f,
            ),
            DiagramNodeSpec(
              id = "regen",
              label = "Regen Path",
              specSummary = "Disable heavy regen when SoC >= 95% (${"%.1f".format(pack.fullChargeV * 0.98)}V) to avoid BMS trip",
              testChecklist = "Set controller Battery Regen Max Amps <= BMS max charge current rating.",
              askAiPrompt = "Configure safe VESC/controller regen amp limits for $rigName.",
              boxXNorm = 0.72f,
              boxYNorm = 0.30f,
            ),
          )
      }
    }

  val activeNode = nodes.getOrElse(selectedNodeIdx.coerceIn(0, (nodes.size - 1).coerceAtLeast(0))) { nodes.first() }
  val primaryColor = MaterialTheme.colorScheme.primary
  val secondaryColor = MaterialTheme.colorScheme.secondary
  val surfaceColor = MaterialTheme.colorScheme.surface
  val outlineColor = MaterialTheme.colorScheme.outline

  // Quick Ohm's Law / Voltage Drop interactive mini-calc state
  var ohmsAmpsStr by remember { mutableStateOf("40") }
  var ohmsMilliohmStr by remember { mutableStateOf("35") }
  val testAmps = ohmsAmpsStr.toDoubleOrNull() ?: 40.0
  val testOhms = (ohmsMilliohmStr.toDoubleOrNull() ?: 35.0) / 1000.0
  val voltageSagV = testAmps * testOhms
  val heatLossW = testAmps * testAmps * testOhms

  TacticalCard(
    highlight = true,
    title = "INTERACTIVE PEV SCHEMATICS & LAB",
    modifier = modifier.fillMaxWidth().testTag("mechanic_interactive_diagrams_card"),
  ) {
    Text(
      "Tap diagram modules to inspect live specs for $rigName (${pack.seriesCells}S ${pack.chemistry})",
      style = MaterialTheme.typography.labelSmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(Modifier.height(6.dp))

    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      items(MechanicDiagramType.entries) { dt ->
        TacticalFilterChip(
          selected = diagramType == dt,
          onClick = { diagramType = dt },
          label = dt.title,
          modifier = Modifier.testTag("diagram_type_${dt.name.lowercase()}"),
        )
      }
    }

    Spacer(Modifier.height(8.dp))

    Surface(
      shape = RoundedCornerShape(14.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
      border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
          val w = size.width
          val h = size.height
          // Grid backdrop
          for (i in 1..6) {
            drawLine(outlineColor.copy(alpha = 0.14f), Offset(w * i / 7f, 0f), Offset(w * i / 7f, h), strokeWidth = 1f)
          }
          for (j in 1..3) {
            drawLine(outlineColor.copy(alpha = 0.14f), Offset(0f, h * j / 4f), Offset(w, h * j / 4f), strokeWidth = 1f)
          }

          val boxW = w * 0.22f
          val boxH = h * 0.28f

          // Draw harness wires between sequential nodes
          for (i in 0 until nodes.lastIndex) {
            val a = nodes[i]
            val b = nodes[i + 1]
            val ax = a.boxXNorm * w + boxW / 2f
            val ay = a.boxYNorm * h + boxH / 2f
            val bx = b.boxXNorm * w + boxW / 2f
            val by = b.boxYNorm * h + boxH / 2f
            drawLine(
              color = secondaryColor.copy(alpha = 0.72f),
              start = Offset(ax, ay),
              end = Offset(bx, by),
              strokeWidth = 4f,
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 6f)),
            )
          }

          // Draw component blocks
          nodes.forEachIndexed { idx, node ->
            val selected = idx == selectedNodeIdx
            val left = node.boxXNorm * w
            val top = node.boxYNorm * h
            drawRoundRect(
              color = if (selected) primaryColor.copy(alpha = 0.28f) else surfaceColor.copy(alpha = 0.9f),
              topLeft = Offset(left, top),
              size = Size(boxW, boxH),
              cornerRadius = CornerRadius(12f, 12f),
            )
            drawRoundRect(
              color = if (selected) primaryColor else outlineColor.copy(alpha = 0.65f),
              topLeft = Offset(left, top),
              size = Size(boxW, boxH),
              cornerRadius = CornerRadius(12f, 12f),
              style = Stroke(width = if (selected) 5f else 2f),
            )
          }
        }

        // Accessible 48dp touch hotspot chips mapped 1:1 to schematic blocks
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(nodes.size) { idx ->
            val node = nodes[idx]
            TacticalFilterChip(
              selected = idx == selectedNodeIdx,
              onClick = { selectedNodeIdx = idx },
              leadingIcon =
                when (diagramType) {
                  MechanicDiagramType.BATTERY_BMS -> Icons.Default.Bolt
                  MechanicDiagramType.HUB_PHASE -> Icons.Default.Memory
                  MechanicDiagramType.BRAKE_TORQUE -> Icons.Default.Build
                  MechanicDiagramType.CHARGER_DCDC -> Icons.Default.SettingsInputComponent
                },
              label = node.label,
              modifier = Modifier.testTag("diagram_node_${node.id}"),
            )
          }
        }

        // Selected Component Detail Card
        Surface(
          color = primaryColor.copy(alpha = 0.10f),
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.4f)),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(activeNode.label.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black, color = primaryColor)
            Text(activeNode.specSummary, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            Text("Check: ${activeNode.testChecklist}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            TacticalButton(
              onClick = { onAskMechanicAi(activeNode.askAiPrompt) },
              modifier = Modifier.fillMaxWidth().testTag("diagram_ask_ai_button"),
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text("Ask Mechanic AI About ${activeNode.label}")
            }
          }
        }
      }
    }

    Spacer(Modifier.height(10.dp))

    // Instant Ohm's Law Voltage Sag & I²R Thermal Loss Calculator
    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.25f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("PACK SAG & I²R HEAT SIMULATOR", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = secondaryColor)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = ohmsAmpsStr,
            onValueChange = { ohmsAmpsStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Load Amps") },
            singleLine = true,
            colors = tacticalOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = ohmsMilliohmStr,
            onValueChange = { ohmsMilliohmStr = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Pack IR (mΩ)") },
            singleLine = true,
            colors = tacticalOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f),
          )
        }
        Text(
          "Sag Under Load: -${"%.2f".format(voltageSagV)}V (${"%.1f".format((pack.fullChargeV - voltageSagV).coerceAtLeast(0.0))}V Loaded) • Cell Waste Heat: ${"%.0f".format(heatLossW)}W",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = if (voltageSagV > 7.5 || heatLossW > 220) MaterialTheme.colorScheme.error else secondaryColor,
        )
      }
    }
  }
}
