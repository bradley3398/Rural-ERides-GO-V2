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
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
 * 1. GD01 / KT-LCD3 Cool Ice-Blue Backlit Handlebar LCD
 * Features a matte-black outer housing with left `+ / M / -` membrane buttons,
 * cool glowing ice-blue STN liquid crystal panel (`#C6DDF7 -> #8DB9EA`), deep cobalt-navy
 * crystal ink (`#0B2866`), top-left `POWER` bar + 5-bar battery, bottom-left ascending
 * 5-step `ASSIST` bar chart, massive top-right 7-segment speed, and `ODO` bottom register.
 */
@Composable
fun Gd01IceLcdHud(
  dispSpeed: Double,
  unitLbl: String,
  progress: Float,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val chassisBrush = rememberHudMaterialBrush(HudSurfaceMaterial.MATTE_CHASSIS)
  val iceTop = Color(0xFFCDE2FA)
  val iceBot = Color(0xFF8CB6E8)
  val navyInk = Color(0xFF0A2766)
  val navyGhost = Color(0xFF0A2766).copy(alpha = 0.10f)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val watts = estPowerWatts(telemetry)
  val tripDisp = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).replaceFirstChar { it.uppercase() }
  val powerSegs = maxOf((progress * 6f).roundToInt(), (watts / 350.0).roundToInt()).coerceIn(0, 6)

  Row(
    modifier = Modifier.fillMaxWidth().height(210.dp).padding(horizontal = 4.dp).testTag("hud_gd01_ice_lcd"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    // Left Matte Black 3-Button Membrane Pod (+ / M / -)
    Box(
      modifier =
        Modifier
          .width(38.dp)
          .height(158.dp)
          .clip(RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 4.dp, bottomEnd = 4.dp))
          .hardwareHousingSurface(chassisBrush, cornerRadius = 10.dp, textureAlpha = 0.65f)
          .border(1.4.dp, Color(0xFF333B4A), RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp, topEnd = 4.dp, bottomEnd = 4.dp)),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        OemBezelButton("+", Color(0xFF64748B), Modifier.fillMaxWidth())
        OemBezelButton("M", Color(0xFF94A3B8), Modifier.fillMaxWidth())
        OemBezelButton("-", Color(0xFF64748B), Modifier.fillMaxWidth())
      }
    }

    // Main GD01 Black ABS Housing + Ice-Blue STN Liquid Crystal Glass
    Box(
      modifier =
        Modifier
          .weight(1f)
          .fillMaxHeight()
          .clip(RoundedCornerShape(14.dp))
          .hardwareHousingSurface(chassisBrush, cornerRadius = 14.dp, textureAlpha = 0.72f)
          .border(2.2.dp, Color(0xFF2D3542), RoundedCornerShape(14.dp)),
    ) {
      Box(Modifier.fillMaxSize().padding(9.dp)) {
        Row(
          modifier =
            Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(6.dp))
              .background(Brush.verticalGradient(listOf(iceTop, iceBot)))
              .border(1.5.dp, Color(0xFF335B96), RoundedCornerShape(6.dp))
              .lcdGlassOptics(cornerRadius = 6.dp, glareAlpha = 0.14f, showPolarizerGrid = true, backlightEdgeTint = Color(0xFF60A5FA))
              .padding(horizontal = 9.dp, vertical = 7.dp),
        ) {
          // Left LCD Pane: Top Power Bar + Battery | Bottom Ascending 5-Step Assist Bar Chart
          Column(
            modifier = Modifier.weight(0.45f).fillMaxHeight().padding(end = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .height(10.dp)
                    .border(1.dp, navyInk, RoundedCornerShape(2.dp))
                    .padding(1.5.dp),
                ) {
                  Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp), modifier = Modifier.fillMaxSize()) {
                    for (i in 1..6) {
                      Box(
                        Modifier
                          .weight(1f)
                          .fillMaxHeight()
                          .background(if (i <= (powerSegs + 1).coerceAtMost(6) && dispSpeed > 0.5) navyInk else navyGhost),
                      )
                    }
                  }
                }
                Icon(Icons.Default.WbIncandescent, contentDescription = null, tint = navyInk, modifier = Modifier.size(11.dp))
              }
              Text("POWER", fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Black, color = navyInk)
              OemBatterySegments(telemetry.batteryPct, navyInk, navyGhost, segments = 5)
            }

            HorizontalDivider(color = navyInk.copy(alpha = 0.40f), thickness = 1.dp)

            // Signature Ascending 5-Step PAS Staircase
            Row(
              Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom,
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (dispSpeed < 6.0) {
                  Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = navyInk, modifier = Modifier.size(13.dp))
                }
                Text("ASSIST $pas", fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = navyInk)
              }
              Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(42.dp),
              ) {
                for (bar in 1..5) {
                  val fracH = 0.34f + (bar - 1) * 0.165f
                  val active = bar <= pas
                  Box(
                    Modifier
                      .width(9.dp)
                      .fillMaxHeight(fracH)
                      .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                      .background(if (active) navyInk else navyGhost),
                  )
                }
              }
            }
          }

          VerticalDivider(color = navyInk.copy(alpha = 0.45f), thickness = 1.dp)

          // Right LCD Pane: Giant Navy 7-Segment Speed + Unit | ODO 00004 Km
          Column(
            modifier = Modifier.weight(0.55f).fillMaxHeight().padding(start = 7.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("CUR", fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Black, color = navyInk.copy(alpha = 0.8f))
                Text("${watts}W", fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = navyInk)
              }
              Spacer(Modifier.height(2.dp))
              Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.End,
              ) {
                HardwareSevenSegmentRow(
                  text = "%4.1f".format(dispSpeed),
                  digitHeight = 46.dp,
                  activeColor = navyInk,
                  ghostColor = navyGhost,
                )
                Spacer(Modifier.width(3.dp))
                Text(
                  unitLbl.replaceFirstChar { it.uppercase() },
                  fontFamily = FontFamily.Monospace,
                  fontSize = 9.sp,
                  fontWeight = FontWeight.Black,
                  color = navyInk,
                  modifier = Modifier.padding(bottom = 3.dp),
                )
              }
            }

            HorizontalDivider(color = navyInk.copy(alpha = 0.40f), thickness = 1.dp)

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text("ODO", fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = navyInk)
              Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.End,
              ) {
                HardwareSevenSegmentRow(
                  text = "%05d".format(tripDisp.roundToInt().coerceIn(0, 99999)),
                  digitHeight = 20.dp,
                  activeColor = navyInk,
                  ghostColor = navyGhost,
                )
                Spacer(Modifier.width(3.dp))
                Text(distLbl, fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = navyInk)
              }
            }
          }
        }
      }
    }
  }
}

/**
 * 2. Hexagonal Stealth Moped / E-Bike Cluster HUD
 * Exact match to the sloped hexagonal dark smoked-acrylic e-bike dash:
 * Green left/right turn arrows, `READY` indicator, vertical `1 2 3 4` gear column,
 * huge bright-white 7-segment `00 km/h`, blue high-beam & green DRL icons,
 * bottom-left vertical 5-bar red-reserve battery inside white frame, `(M) ECU (i) P` icons,
 * and 5-digit `88888 km` odometer.
 */
@Composable
fun HexMopedClusterHud(
  dispSpeed: Double,
  unitLbl: String,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val carbonBrush = rememberHudMaterialBrush(HudSurfaceMaterial.CARBON_WEAVE)
  val gear = deriveGearLevel(settings.rideMode, telemetry.speedKmh).coerceIn(1, 4)
  val greenLed = Color(0xFF22E55A)
  val redLed = Color(0xFFEF4444)
  val blueBeam = Color(0xFF3B82F6)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).lowercase()
  val leftTurnOn = telemetry.rollDeg < -4.5f
  val rightTurnOn = telemetry.rollDeg > 4.5f

  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier.fillMaxWidth().height(216.dp).padding(horizontal = 4.dp).testTag("hud_hex_moped_cluster"),
  ) {
    // Hexagonal Sloped Smoked-Acrylic Housing with live carbon-weave outer collar
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      val h = size.height
      val outerHex = Path().apply {
        moveTo(w * 0.135f, 1.dp.toPx())
        lineTo(w * 0.865f, 1.dp.toPx())
        lineTo(w - 1.dp.toPx(), h * 0.36f)
        lineTo(w * 0.845f, h - 1.dp.toPx())
        lineTo(w * 0.155f, h - 1.dp.toPx())
        lineTo(1.dp.toPx(), h * 0.36f)
        close()
      }
      drawPath(outerHex, Color(0xFF141821))
      if (carbonBrush != null) drawPath(outerHex, carbonBrush, alpha = 0.72f)
      drawPath(outerHex, Color(0xFF475569), style = Stroke(2.6.dp.toPx()))

      val hexPath = Path().apply {
        moveTo(w * 0.15f, 6.dp.toPx())
        lineTo(w * 0.85f, 6.dp.toPx())
        lineTo(w - 7.dp.toPx(), h * 0.36f)
        lineTo(w * 0.835f, h - 6.dp.toPx())
        lineTo(w * 0.165f, h - 6.dp.toPx())
        lineTo(7.dp.toPx(), h * 0.36f)
        close()
      }
      drawPath(hexPath, Brush.verticalGradient(listOf(Color(0xFF0E1219), Color(0xFF030508))))
      drawPath(hexPath, Color(0xFF64748B).copy(alpha = 0.55f), style = Stroke(1.4.dp.toPx()))
      // Glossy diagonal glass sheen
      val sheen = Path().apply {
        moveTo(w * 0.15f, 8.dp.toPx())
        lineTo(w * 0.56f, 8.dp.toPx())
        lineTo(w * 0.12f, h * 0.62f)
        lineTo(8.dp.toPx(), h * 0.36f)
        close()
      }
      drawPath(sheen, Color.White.copy(alpha = 0.085f))
    }

    Column(
      modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Top Strip: Left Turn | READY | Blue High Beam | Right Turn
      Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          Icons.Default.ArrowBack,
          contentDescription = "Left Signal",
          tint = if (leftTurnOn) greenLed else greenLed.copy(alpha = 0.30f),
          modifier = Modifier.size(18.dp),
        )
        Text(
          "READY",
          fontFamily = FontFamily.Monospace,
          fontSize = 11.sp,
          fontWeight = FontWeight.Black,
          color = greenLed,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Default.WbIncandescent, contentDescription = "High Beam", tint = blueBeam, modifier = Modifier.size(15.dp))
          Icon(
            Icons.Default.ArrowForward,
            contentDescription = "Right Signal",
            tint = if (rightTurnOn) greenLed else greenLed.copy(alpha = 0.30f),
            modifier = Modifier.size(18.dp),
          )
        }
      }

      // Middle Section: Vertical 1-4 Gear Ladder | Massive White 7-Segment 00 km/h | Green DRL
      Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(
          verticalArrangement = Arrangement.spacedBy(2.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          for (g in 1..4) {
            val active = g == gear
            Surface(
              color = if (active) Color.White.copy(alpha = 0.18f) else Color.Transparent,
              shape = RoundedCornerShape(3.dp),
              border = if (active) BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)) else null,
            ) {
              Text(
                "$g",
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = if (active) Color.White else Color.White.copy(alpha = 0.25f),
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 0.5.dp),
              )
            }
          }
        }

        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
          HardwareSevenSegmentRow(
            text = "%.0f".format(dispSpeed).padStart(2, '0'),
            digitHeight = 68.dp,
            activeColor = Color.White,
            ghostColor = Color(0xFF181E28),
            ledGlow = true,
          )
          Text(
            unitLbl.lowercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFFCBD5E1),
            modifier = Modifier.padding(bottom = 8.dp),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Icon(Icons.Default.WbIncandescent, contentDescription = "DRL Active", tint = greenLed, modifier = Modifier.size(16.dp))
          Text(
            settings.rideMode.take(3).uppercase(),
            fontFamily = FontFamily.Monospace,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            color = greenLed,
          )
        }
      }

      // Bottom Strip: Vertical Red+Green 5-Bar Battery | (M) ECU (i) P | 5-Digit White Odometer
      Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Vertical White-Framed Battery (Bottom Reserve RED + Upper 4 GREEN)
        val filled = ((telemetry.batteryPct.coerceIn(0, 100) * 5 + 50) / 100).coerceIn(1, 5)
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
          Box(Modifier.width(10.dp).height(2.5.dp).background(Color.White))
          Column(
            modifier = Modifier
              .border(1.5.dp, Color.White, RoundedCornerShape(3.dp))
              .padding(3.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            for (seg in 5 downTo 1) {
              val lit = seg <= filled
              val barCol =
                when {
                  !lit -> Color(0xFF1E293B)
                  seg == 1 -> redLed
                  else -> greenLed
                }
              Box(Modifier.width(20.dp).height(5.5.dp).background(barCol, RoundedCornerShape(1.dp)))
            }
          }
        }

        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("(M)", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color(0xFF64748B))
            Text("ECU", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color(0xFF64748B))
            Text("(!)", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color(0xFF64748B))
            Text("P", fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = if (dispSpeed < 1.0) Color.White else Color(0xFF64748B))
          }
          Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            HardwareSevenSegmentRow(
              text = "%05d".format((distVal * 10.0).roundToInt().coerceIn(0, 99999)),
              digitHeight = 20.dp,
              activeColor = Color.White,
              ghostColor = Color(0xFF181E28),
              ledGlow = true,
            )
            Text(distLbl, fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFCBD5E1))
          }
        }
      }
    }
  }
}

/**
 * 3. M5 / S900 Wide Angled VA Handlebar Display with Detached 5-Button Remote Pod & Dual Clamps
 * Matches the real M5 / S900 hardware: left 5-key remote (`+`, `-`, Light, `i`, `⏻`),
 * twin lower handlebar clamps, top battery + `POWER` bar + `88:88` timer + `USB` + dual PAS boxes,
 * left `MAX.SPD` / `AVG.SPD` / `WALK`, huge crisp 7-segment speed, and `TRIP ODO RIDETM ERROR 88888.8`.
 */
@Composable
fun M5WideLcdHud(
  dispSpeed: Double,
  unitLbl: String,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val chassisBrush = rememberHudMaterialBrush(HudSurfaceMaterial.MATTE_CHASSIS)
  val alloyBrush = rememberHudMaterialBrush(HudSurfaceMaterial.BRUSHED_ALLOY)
  val fg = Color(0xFFEAF2FA)
  val ghost = Color(0xFF202A38)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val watts = estPowerWatts(telemetry)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).uppercase()

  Row(
    modifier = Modifier.fillMaxWidth().height(216.dp).padding(horizontal = 4.dp).testTag("hud_m5_wide_lcd"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    // Detached Left Handlebar Remote Keypad (+ / - / Headlight / i / Power)
    Box(
      modifier =
        Modifier
          .width(46.dp)
          .height(136.dp)
          .clip(RoundedCornerShape(14.dp))
          .hardwareHousingSurface(chassisBrush, cornerRadius = 14.dp, textureAlpha = 0.65f)
          .border(1.4.dp, Color(0xFF3E4859), RoundedCornerShape(14.dp)),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        OemBezelButton("+", Color(0xFF94A3B8), Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
          OemBezelButton("💡", Color(0xFF60A5FA), Modifier.weight(1f))
          OemBezelButton("⏻", Color(0xFFCBD5E1), Modifier.weight(1f))
        }
        OemBezelButton("i", Color(0xFF94A3B8), Modifier.fillMaxWidth())
        OemBezelButton("-", Color(0xFF94A3B8), Modifier.fillMaxWidth())
      }
    }

    // Main M5 Wide Bezel + Lower CNC Clamp Silhouette
    Column(
      modifier = Modifier.weight(1f).fillMaxHeight(),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Box(
        modifier =
          Modifier
            .weight(1f)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .hardwareHousingSurface(chassisBrush, cornerRadius = 12.dp, textureAlpha = 0.72f)
            .border(2.2.dp, Color(0xFF364254), RoundedCornerShape(12.dp)),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(7.dp)
              .clip(RoundedCornerShape(6.dp))
              .background(Brush.verticalGradient(listOf(Color(0xFF19202B), Color(0xFF0E131B))))
              .border(1.dp, Color(0xFF3B4A5F), RoundedCornerShape(6.dp))
              .lcdGlassOptics(cornerRadius = 6.dp, glareAlpha = 0.11f, showPolarizerGrid = true, backlightEdgeTint = Color(0xFF38BDF8))
              .padding(horizontal = 9.dp, vertical = 6.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          // Top Status Row: Battery + POWER Bar | Ride Timer + USB | Dual Framed PAS Box
          Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              OemBatterySegments(telemetry.batteryPct, fg, ghost, segments = 5)
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("POWER", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = fg.copy(alpha = 0.85f))
                val powerBars = (watts / 400.0).roundToInt().coerceIn(0, 6)
                Row(horizontalArrangement = Arrangement.spacedBy(1.5.dp)) {
                  for (i in 1..6) {
                    Box(Modifier.width(5.dp).height(5.dp).background(if (i <= powerBars) fg else ghost))
                  }
                }
              }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                "%02d:%02d".format(telemetry.elapsedSec / 60, telemetry.elapsedSec % 60),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                color = fg,
              )
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Icon(Icons.Default.Usb, contentDescription = null, tint = fg.copy(alpha = 0.85f), modifier = Modifier.size(10.dp))
                Text("USB", fontFamily = FontFamily.Monospace, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = fg.copy(alpha = 0.85f))
              }
            }

            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier.border(1.dp, fg.copy(alpha = 0.7f), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
              Text("PAS", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = fg)
              HardwareSevenSegmentRow(
                text = "$pas",
                digitHeight = 19.dp,
                activeColor = fg,
                ghostColor = ghost,
                ledGlow = true,
              )
            }
          }

          // Center Speedometer Band: Left MAX.SPD / AVG.SPD / WALK | Huge 7-Segment Speed
          Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Icon(Icons.Default.WbIncandescent, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
              Text(
                "MAX.SPD ${"%.0f".format(formatSpeedValue(telemetry.maxSpeedKmh, settings.distanceUnit))}",
                fontFamily = FontFamily.Monospace,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
              )
              Text(
                "AVG.SPD ${"%.0f".format(formatSpeedValue(telemetry.avgSpeedKmh, settings.distanceUnit))}",
                fontFamily = FontFamily.Monospace,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Bold,
                color = fg.copy(alpha = 0.82f),
              )
              Text(
                if (dispSpeed < 5.0) "WALK" else settings.rideMode.uppercase().take(5),
                fontFamily = FontFamily.Monospace,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF38BDF8),
              )
            }

            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
              HardwareSevenSegmentRow(
                text = "%4.1f".format(dispSpeed),
                digitHeight = 52.dp,
                activeColor = fg,
                ghostColor = ghost,
                ledGlow = true,
              )
              Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(unitLbl.uppercase(), fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = fg)
                Text("${watts}W", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = fg.copy(alpha = 0.78f))
              }
            }
          }

          // Divider Strip + Bottom 6-Digit ODO/TRIP Register
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              Modifier
                .fillMaxWidth()
                .background(fg.copy(alpha = 0.14f), RoundedCornerShape(2.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text("TRIP", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = fg)
              Text("ODO", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = fg.copy(alpha = 0.65f))
              Text("RIDETM", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = fg.copy(alpha = 0.65f))
              Text("ERROR", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = fg.copy(alpha = 0.45f))
            }
            Row(
              Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Bottom,
            ) {
              HardwareSevenSegmentRow(
                text = "%06.1f".format(distVal.coerceIn(0.0, 9999.9)),
                digitHeight = 20.dp,
                activeColor = fg,
                ghostColor = ghost,
              )
              Text(distLbl, fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Black, color = fg)
            }
          }
        }
      }

      // Twin Lower CNC Handlebar Clamps with USB Port Emboss
      Row(
        Modifier.width(170.dp).height(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          Modifier
            .width(24.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            .hardwareHousingSurface(alloyBrush, cornerRadius = 5.dp, textureAlpha = 0.55f)
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)),
        )
        Text("USB", fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = Color(0xFF64748B))
        Box(
          Modifier
            .width(24.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            .hardwareHousingSurface(alloyBrush, cornerRadius = 5.dp, textureAlpha = 0.55f)
            .border(1.dp, Color(0xFF475569), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)),
        )
      }
    }
  }
}

/**
 * 4. S830 Upright Stem-Mounted Silver-Sage Monochrome STN Display
 * Tall portrait reflective LCD centered over stem clamp with `CUR SPEED`,
 * crisp charcoal 7-segment `57.0 km/h`, horizontal 5-bar battery + `100%`,
 * framed `PAS 5` indicator, and bottom `ODO 00001 km`.
 */
@Composable
fun S830VerticalLcdHud(
  dispSpeed: Double,
  unitLbl: String,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val chassisBrush = rememberHudMaterialBrush(HudSurfaceMaterial.MATTE_CHASSIS)
  val alloyBrush = rememberHudMaterialBrush(HudSurfaceMaterial.BRUSHED_ALLOY)
  val lcdTop = Color(0xFFC0D0BF)
  val lcdBot = Color(0xFF9EB29E)
  val ink = Color(0xFF131D16)
  val ghost = Color(0xFF131D16).copy(alpha = 0.11f)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).lowercase()

  Column(
    modifier = Modifier.fillMaxWidth().height(232.dp).testTag("hud_s830_vertical"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier =
        Modifier
          .width(164.dp)
          .weight(1f)
          .clip(RoundedCornerShape(14.dp))
          .hardwareHousingSurface(chassisBrush, cornerRadius = 14.dp, textureAlpha = 0.72f)
          .border(2.dp, Color(0xFF394454), RoundedCornerShape(14.dp)),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(8.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(listOf(lcdTop, lcdBot)))
            .border(1.5.dp, Color(0xFF495B4A), RoundedCornerShape(6.dp))
            .lcdGlassOptics(cornerRadius = 6.dp, glareAlpha = 0.14f, showPolarizerGrid = true)
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
          Text("CUR", fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Black, color = ink)
          Text("SPEED", fontFamily = FontFamily.Monospace, fontSize = 8.sp, fontWeight = FontWeight.Black, color = ink)
        }

        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.Bottom,
        ) {
          HardwareSevenSegmentRow(
            text = "%4.1f".format(dispSpeed),
            digitHeight = 44.dp,
            activeColor = ink,
            ghostColor = ghost,
          )
          Spacer(Modifier.width(3.dp))
          Text(unitLbl.lowercase(), fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = ink, modifier = Modifier.padding(bottom = 3.dp))
        }

        HorizontalDivider(color = ink.copy(alpha = 0.35f), thickness = 1.dp)

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          OemBatterySegments(telemetry.batteryPct, ink, ghost, segments = 5)
          Text("${telemetry.batteryPct}%", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Black, color = ink)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Text("PAS", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Black, color = ink)
          Box(
            modifier = Modifier
              .border(1.4.dp, ink, RoundedCornerShape(4.dp))
              .padding(horizontal = 10.dp, vertical = 2.dp),
          ) {
            HardwareSevenSegmentRow(
              text = "$pas",
              digitHeight = 24.dp,
              activeColor = ink,
              ghostColor = ghost,
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text("ODO", fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = ink)
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            HardwareSevenSegmentRow(
              text = "%05d".format(distVal.roundToInt().coerceIn(0, 99999)),
              digitHeight = 18.dp,
              activeColor = ink,
              ghostColor = ghost,
            )
            Text(distLbl, fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = ink)
          }
        }
      }
    }

    // Center Stem Mount Clamp Base
    Box(
      modifier = Modifier
        .width(42.dp)
        .height(14.dp)
        .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
        .hardwareHousingSurface(alloyBrush, cornerRadius = 5.dp, textureAlpha = 0.55f)
        .border(1.dp, Color(0xFF475569), RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)),
    )
  }
}
