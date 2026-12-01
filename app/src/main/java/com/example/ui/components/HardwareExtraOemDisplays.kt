package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LiveTelemetrySnapshot
import com.example.data.MasterSettings
import kotlin.math.roundToInt

/**
 * 1. G51 / M5 Compact Ice-Blue Backlit 3-Button Handlebar LCD
 * Exact hardware replica: chamfered matte-black ABS housing with slanted left `+ / ⏻ / -`
 * rubberized keys, bright glowing ice-blue STN backlit glass (`#D8EBFA -> #B0D2F2`),
 * deep cobalt-indigo crystal ink (`#17327A`), top 5-bar battery + headlight icon + `ODO`
 * + framed PAS box, big center 7-segment speed, crisp divider rule, and bottom trip/odo register.
 */
@Composable
fun G51IceLcdHud(
  dispSpeed: Double,
  unitLbl: String,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val chassisBrush = rememberHudMaterialBrush(HudSurfaceMaterial.MATTE_CHASSIS)
  val iceTop = Color(0xFFD8EBFA)
  val iceBot = Color(0xFFABCFF2)
  val indigoInk = Color(0xFF15307A)
  val indigoGhost = Color(0xFF15307A).copy(alpha = 0.08f)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).replaceFirstChar { it.uppercase() }

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(206.dp)
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(14.dp))
        .hardwareHousingSurface(chassisBrush, cornerRadius = 14.dp, textureAlpha = 0.72f)
        .border(2.dp, Color(0xFF333B4A), RoundedCornerShape(14.dp))
        .testTag("hud_g51_ice_lcd"),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Slanted Left 3-Button Physical Keypad (+/Light, Power, -/Walk)
      Column(
        modifier = Modifier.width(42.dp).fillMaxHeight().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        OemBezelButton("+/☀", Color(0xFF64748B), Modifier.fillMaxWidth().height(38.dp))
        OemBezelButton("⏻", Color(0xFF94A3B8), Modifier.fillMaxWidth().height(38.dp))
        OemBezelButton("-/⎋", Color(0xFF64748B), Modifier.fillMaxWidth().height(38.dp))
      }

      // Recessed Glossy Black Frame + Glowing Ice-Blue STN Liquid Crystal Panel
      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0A0D12))
            .padding(4.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Brush.verticalGradient(listOf(iceTop, iceBot)))
            .border(1.dp, Color(0xFF5D85B8), RoundedCornerShape(5.dp))
            .lcdGlassOptics(cornerRadius = 5.dp, glareAlpha = 0.14f, showPolarizerGrid = true, backlightEdgeTint = Color(0xFF60A5FA))
            .padding(horizontal = 10.dp, vertical = 7.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          // Top Row: 5-bar Battery | Headlight Icon | ODO | Framed PAS Assist Box
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OemBatterySegments(
                batteryPct = telemetry.batteryPct,
                activeColor = indigoInk,
                inactiveColor = indigoGhost,
                segments = 5,
              )
              Icon(
                Icons.Default.WbIncandescent,
                contentDescription = "Headlight",
                tint = indigoInk.copy(alpha = 0.72f),
                modifier = Modifier.size(13.dp),
              )
              Text(
                "ODO",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp,
                color = indigoInk,
              )
            }
            Box(
              modifier =
                Modifier
                  .border(1.6.dp, indigoInk, RoundedCornerShape(3.dp))
                  .padding(horizontal = 7.dp, vertical = 2.dp),
              contentAlignment = Alignment.Center,
            ) {
              HardwareSevenSegmentRow(
                text = "$pas",
                digitHeight = 24.dp,
                activeColor = indigoInk,
                ghostColor = indigoGhost,
              )
            }
          }

          // Center Giant Cobalt-Blue 7-Segment Speedometer + Unit
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.Bottom,
          ) {
            HardwareSevenSegmentRow(
              text = "%04.1f".format(dispSpeed.coerceIn(0.0, 99.9)),
              digitHeight = 56.dp,
              activeColor = indigoInk,
              ghostColor = indigoGhost,
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (unitLbl.equals("mph", ignoreCase = true)) "MPH" else "Km/h",
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Black,
              fontSize = 12.sp,
              color = indigoInk,
              modifier = Modifier.padding(bottom = 4.dp),
            )
          }

          HorizontalDivider(thickness = 1.4.dp, color = indigoInk.copy(alpha = 0.78f))

          // Bottom Register: ODO / Trip Distance
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.Bottom,
          ) {
            HardwareSevenSegmentRow(
              text = "%05.1f".format(distVal.coerceIn(0.0, 9999.9)),
              digitHeight = 20.dp,
              activeColor = indigoInk,
              ghostColor = indigoGhost,
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = distLbl,
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Black,
              fontSize = 11.sp,
              color = indigoInk,
            )
          }
        }
      }
    }
  }
}

/**
 * 2. S900 Daylight-White Wide Positive Handlebar LCD
 * Exact hardware replica of the JN S900: slim glossy black bezel, crisp snow-white positive
 * backlit STN panel (`#F1F5F9 -> #D8E2EE`), razor-sharp black crystal ink (`#0F172A`),
 * horizontal grid lines separating Battery/ODO/SPEED, giant `00.0 Km/h`, and bottom
 * `MODE PAS 5 | POWER WATT 000 | S900` telemetry row.
 */
@Composable
fun S900WhiteLcdHud(
  dispSpeed: Double,
  unitLbl: String,
  progress: Float,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val chassisBrush = rememberHudMaterialBrush(HudSurfaceMaterial.MATTE_CHASSIS)
  val whiteTop = Color(0xFFF3F6FA)
  val whiteBot = Color(0xFFD9E3EE)
  val ink = Color(0xFF0F172A)
  val ghost = Color(0xFF0F172A).copy(alpha = 0.08f)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val watts = estPowerWatts(telemetry)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).replaceFirstChar { it.uppercase() }
  val powerBars = (progress * 8f).roundToInt().coerceIn(0, 8)

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(206.dp)
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(14.dp))
        .hardwareHousingSurface(chassisBrush, cornerRadius = 14.dp, textureAlpha = 0.72f)
        .border(2.2.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
        .testTag("hud_s900_white_lcd"),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(8.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(Brush.verticalGradient(listOf(whiteTop, whiteBot)))
          .border(1.2.dp, Color(0xFF94A3B8), RoundedCornerShape(6.dp))
          .lcdGlassOptics(cornerRadius = 6.dp, glareAlpha = 0.14f, showPolarizerGrid = true)
          .padding(horizontal = 12.dp, vertical = 7.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Row: Segmented Battery + ODO Distance
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          OemBatterySegments(
            batteryPct = telemetry.batteryPct,
            activeColor = ink,
            inactiveColor = ghost,
            segments = 6,
          )
          Text(
            "SPEED",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 9.sp,
            color = ink,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            "ODO",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 10.sp,
            color = ink,
          )
          HardwareSevenSegmentRow(
            text = "%04d".format(distVal.roundToInt().coerceIn(0, 9999)),
            digitHeight = 20.dp,
            activeColor = ink,
            ghostColor = ghost,
          )
          Text(distLbl, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 9.sp, color = ink)
        }
      }

      HorizontalDivider(thickness = 1.dp, color = ink.copy(alpha = 0.55f))

      // Middle Row: Massive Crisp Black 7-Segment Speedometer
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Bottom,
      ) {
        HardwareSevenSegmentRow(
          text = "%04.1f".format(dispSpeed.coerceIn(0.0, 99.9)),
          digitHeight = 56.dp,
          activeColor = ink,
          ghostColor = ghost,
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = if (unitLbl.equals("mph", ignoreCase = true)) "MPH" else "Km/h",
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Black,
          fontSize = 13.sp,
          color = ink,
          modifier = Modifier.padding(bottom = 6.dp),
        )
      }

      HorizontalDivider(thickness = 1.dp, color = ink.copy(alpha = 0.55f))

      // Bottom Row: MODE / PAS | POWER Bar + WATT Readout + S900 Stamp
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          Column {
            Text("MODE", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 8.sp, color = ink)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
              Icon(Icons.Default.WbIncandescent, null, tint = ink, modifier = Modifier.size(11.dp))
              Text("PAS", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 9.sp, color = ink)
            }
          }
          HardwareSevenSegmentRow(
            text = "$pas",
            digitHeight = 26.dp,
            activeColor = ink,
            ghostColor = ghost,
          )
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("POWER", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 8.sp, color = ink)
            Spacer(Modifier.width(4.dp))
            for (i in 1..8) {
              Box(
                Modifier
                  .width(6.dp)
                  .height(7.dp)
                  .background(if (i <= powerBars) ink else ghost, RoundedCornerShape(1.dp)),
              )
            }
          }
          Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("WATT", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 9.sp, color = ink)
            HardwareSevenSegmentRow(
              text = "%04d".format(watts.coerceIn(0, 9999)),
              digitHeight = 22.dp,
              activeColor = ink,
              ghostColor = ghost,
            )
            Text("S900", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 8.sp, color = ink.copy(alpha = 0.72f))
          }
        }
      }
    }
  }
}

/**
 * 3. UKC3 Compact Split-Tile Color TFT Display
 * Exact hardware replica of the JN UKC3: sculpted thick matte-black housing with slanted left
 * 3-key pod (`+ / ⏻ / -`), crisp 4-quadrant high-contrast split color TFT:
 * top-left dark speed tile (`23.6 km/h`), top-right snow-white battery card (`86%` + cyan bars),
 * bottom-left vivid electric-blue PAS tile (`2`), bottom-right obsidian odometer (`1806.3 km`).
 */
@Composable
fun Ukc3SplitTftHud(
  dispSpeed: Double,
  unitLbl: String,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val chassisBrush = rememberHudMaterialBrush(HudSurfaceMaterial.MATTE_CHASSIS)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).lowercase()
  val cyanBat = Color(0xFF06B6D4)
  val pasBlue = Color(0xFF0284C7)

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(206.dp)
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(18.dp))
        .hardwareHousingSurface(chassisBrush, cornerRadius = 18.dp, textureAlpha = 0.72f)
        .border(2.2.dp, Color(0xFF334155), RoundedCornerShape(18.dp))
        .testTag("hud_ukc3_split_tft"),
  ) {
    Row(
      modifier = Modifier.fillMaxSize().padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Sculpted Left 3-Button Matte Pod
      Column(
        modifier = Modifier.width(42.dp).fillMaxHeight().padding(vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        OemBezelButton("+", Color(0xFF64748B), Modifier.fillMaxWidth().height(38.dp))
        OemBezelButton("⏻", Color(0xFF94A3B8), Modifier.fillMaxWidth().height(38.dp))
        OemBezelButton("-", Color(0xFF64748B), Modifier.fillMaxWidth().height(38.dp))
      }

      // 4-Quadrant High-Contrast Split Color TFT Glass
      Column(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF080C12))
            .border(1.5.dp, Color(0xFF334155), RoundedCornerShape(10.dp))
            .lcdGlassOptics(cornerRadius = 10.dp, glareAlpha = 0.09f, showPolarizerGrid = false)
            .padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        // Top Split Row: Dark Speed Tile | White Battery & % Card
        Row(
          modifier = Modifier.weight(1.15f).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(1.35f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF111827))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
          ) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.Center) {
              Text(
                text = "%.1f".format(dispSpeed.coerceIn(0.0, 99.9)),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 38.sp,
                color = Color(0xFFF8FAFC),
                letterSpacing = (-1).sp,
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = unitLbl.lowercase(),
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = Color(0xFF94A3B8),
                modifier = Modifier.padding(bottom = 7.dp),
              )
            }
          }

          Column(
            modifier =
              Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFFF8FAFC))
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly,
          ) {
            Text(
              text = "${telemetry.batteryPct}%",
              fontFamily = FontFamily.SansSerif,
              fontWeight = FontWeight.Black,
              fontSize = 18.sp,
              color = Color(0xFF0F172A),
            )
            OemBatterySegments(
              batteryPct = telemetry.batteryPct,
              activeColor = cyanBat,
              inactiveColor = Color(0xFFE2E8F0),
              segments = 5,
            )
          }
        }

        // Bottom Split Row: Vivid Sky-Blue PAS Tile | Obsidian Odometer Tile
        Row(
          modifier = Modifier.weight(0.95f).fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Box(
            modifier =
              Modifier
                .weight(0.68f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFFF8FAFC))
                .padding(3.dp),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxSize()
                  .clip(RoundedCornerShape(4.dp))
                  .background(pasBlue),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "$pas",
                fontFamily = FontFamily.SansSerif,
                fontWeight = FontWeight.Black,
                fontSize = 34.sp,
                color = Color.White,
              )
            }
          }

          Column(
            modifier =
              Modifier
                .weight(1.62f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0F172A))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.Center,
          ) {
            Text(
              text = distLbl,
              fontFamily = FontFamily.SansSerif,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              color = Color(0xFF94A3B8),
            )
            Text(
              text = "%.1f".format(distVal.coerceIn(0.0, 99999.9)),
              fontFamily = FontFamily.SansSerif,
              fontWeight = FontWeight.Bold,
              fontSize = 26.sp,
              color = Color(0xFFF8FAFC),
            )
          }
        }
      }
    }
  }
}

/**
 * 4. S966 Deep-Blue Automotive Ring Color TFT Display
 * Exact hardware replica of the JN S966: deep sapphire-navy TFT panel, left glowing cyan
 * battery bar + telemetry icons, center glowing double-arc cobalt/cyan speed ring around
 * crisp white 7-segment `88.8 km/h mph`, right colored `SPORT / STD / ECO` badges +
 * glowing amber-yellow framed `GEAR` box, and bottom `ODO 88888.8` register.
 */
@Composable
fun S966RingTftHud(
  dispSpeed: Double,
  unitLbl: String,
  progress: Float,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val carbonBrush = rememberHudMaterialBrush(HudSurfaceMaterial.CARBON_WEAVE)
  val cyanGlow = Color(0xFF38BDF8)
  val electricBlue = Color(0xFF2563EB)
  val amberGear = Color(0xFFFACC15)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val modeUpper = settings.rideMode.uppercase()

  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(210.dp)
        .padding(horizontal = 6.dp)
        .clip(RoundedCornerShape(14.dp))
        .hardwareHousingSurface(carbonBrush, cornerRadius = 14.dp, textureAlpha = 0.78f, accentRim = cyanGlow)
        .border(2.2.dp, Color(0xFF334155), RoundedCornerShape(14.dp))
        .testTag("hud_s966_ring_tft"),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(7.dp)
          .clip(RoundedCornerShape(8.dp))
          .background(Brush.verticalGradient(listOf(Color(0xFF050B1D), Color(0xFF091533), Color(0xFF050B1D))))
          .border(1.dp, Color(0xFF1D4ED8), RoundedCornerShape(8.dp))
          .lcdGlassOptics(cornerRadius = 8.dp, glareAlpha = 0.10f, showPolarizerGrid = false, backlightEdgeTint = cyanGlow)
          .padding(horizontal = 10.dp, vertical = 7.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Main 3-Column Automotive Cluster
      Row(
        modifier = Modifier.weight(1f).fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Left Column: Cyan Battery + Status Icons
        Column(
          modifier = Modifier.width(68.dp).fillMaxHeight(),
          verticalArrangement = Arrangement.SpaceEvenly,
          horizontalAlignment = Alignment.Start,
        ) {
          OemBatterySegments(
            batteryPct = telemetry.batteryPct,
            activeColor = cyanGlow,
            inactiveColor = Color(0xFF1E3A5F),
            segments = 5,
          )
          Text("SPEED", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Black, fontSize = 8.sp, color = cyanGlow)
          Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.WbIncandescent, null, tint = Color(0xFF60A5FA), modifier = Modifier.size(13.dp))
            Icon(Icons.Default.Bluetooth, null, tint = cyanGlow, modifier = Modifier.size(13.dp))
          }
          Text(
            "${"%.1f".format(telemetry.estimatedVoltage)}V",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = Color(0xFF93C5FD),
          )
        }

        // Center Glowing Concentric Cobalt-Cyan Speed Ring
        Box(
          modifier = Modifier.size(138.dp),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 8.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
            // Outer dark track
            drawArc(
              color = Color(0xFF172554),
              startAngle = 135f,
              sweepAngle = 270f,
              useCenter = false,
              topLeft = Offset(pad, pad),
              size = arcSize,
              style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
            )
            // Live cyan/blue glowing speed sweep
            drawArc(
              brush = Brush.sweepGradient(listOf(electricBlue, cyanGlow, Color(0xFF67E8F9))),
              startAngle = 135f,
              sweepAngle = (270f * progress.coerceIn(0.06f, 1f)),
              useCenter = false,
              topLeft = Offset(pad, pad),
              size = arcSize,
              style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round),
            )
            // Inner crisp accent halo ring
            val inPad = 17.dp.toPx()
            drawArc(
              color = cyanGlow.copy(alpha = 0.5f),
              startAngle = 135f,
              sweepAngle = 270f,
              useCenter = false,
              topLeft = Offset(inPad, inPad),
              size = Size(size.width - inPad * 2, size.height - inPad * 2),
              style = Stroke(width = 1.5.dp.toPx()),
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HardwareSevenSegmentRow(
              text = "%04.1f".format(dispSpeed.coerceIn(0.0, 99.9)),
              digitHeight = 36.dp,
              activeColor = Color(0xFFF8FAFC),
              ghostColor = Color(0xFF1E3A5F),
              ledGlow = true,
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = unitLbl.lowercase(),
              fontFamily = FontFamily.Monospace,
              fontWeight = FontWeight.Bold,
              fontSize = 10.sp,
              color = cyanGlow,
            )
          }
        }

        // Right Column: SPORT / STD / ECO Colored Badges + Glowing Yellow GEAR Box
        Column(
          modifier = Modifier.width(66.dp).fillMaxHeight(),
          verticalArrangement = Arrangement.SpaceEvenly,
          horizontalAlignment = Alignment.End,
        ) {
          val isSport = modeUpper.contains("SPORT") || modeUpper.contains("TURBO")
          val isEco = modeUpper.contains("ECO")
          val isStd = !isSport && !isEco
          Text(
            "SPORT",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 9.sp,
            color = if (isSport) Color(0xFFF43F5E) else Color(0xFF334155),
          )
          Text(
            "STD",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 9.sp,
            color = if (isStd) cyanGlow else Color(0xFF334155),
          )
          Text(
            "ECO",
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Black,
            fontSize = 9.sp,
            color = if (isEco) Color(0xFF22C55E) else Color(0xFF334155),
          )
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("GEAR", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 7.sp, color = amberGear)
            Box(
              modifier =
                Modifier
                  .border(1.5.dp, amberGear, RoundedCornerShape(4.dp))
                  .background(amberGear.copy(alpha = 0.14f), RoundedCornerShape(4.dp))
                  .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
              HardwareSevenSegmentRow(
                text = "$pas",
                digitHeight = 20.dp,
                activeColor = amberGear,
                ghostColor = Color(0xFF3F3A16),
                ledGlow = true,
              )
            }
          }
        }
      }

      // Bottom Full-Width Cyan Odometer Strip + S966 Badge
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          "ODO",
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Black,
          fontSize = 9.sp,
          color = cyanGlow,
        )
        HardwareSevenSegmentRow(
          text = "%07.1f".format(distVal.coerceIn(0.0, 99999.9)),
          digitHeight = 16.dp,
          activeColor = Color(0xFFE0F2FE),
          ghostColor = Color(0xFF172554),
          ledGlow = true,
        )
        Text(
          "S966",
          fontFamily = FontFamily.Monospace,
          fontWeight = FontWeight.Black,
          fontSize = 9.sp,
          color = Color(0xFF94A3B8),
        )
      }
    }
  }
}
