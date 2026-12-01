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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.WbIncandescent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
 * 5. UKC1 Full-Color Landscape IPS E-Bike Cockpit Display
 * Features glossy obsidian bezel, cyan 5-bar battery + pack voltage (`36.8V`),
 * `ASSIST` gear readout, dual-tone cyan/magenta segmented circular speed ring wrapping
 * `RT SPEED` + `TRIP`, and bottom-right circular `POW` watt gauge + `CLK` timer.
 */
@Composable
fun Ukc1ColorTftHud(
  dispSpeed: Double,
  unitLbl: String,
  progress: Float,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val cyanTft = Color(0xFF22D3EE)
  val magentaTft = Color(0xFFE11D74)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val watts = estPowerWatts(telemetry)
  val wattFrac = (watts / 3500f).coerceIn(0.05f, 1f)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).uppercase()

  Surface(
    color = Color(0xFF10131B),
    shape = RoundedCornerShape(18.dp),
    border = BorderStroke(2.5.dp, Color(0xFF334155)),
    modifier = Modifier.fillMaxWidth().height(212.dp).padding(horizontal = 6.dp).testTag("hud_ukc1_color_tft"),
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(7.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Brush.verticalGradient(listOf(Color(0xFF0A0D14), Color(0xFF05070B))))
          .border(1.2.dp, Color(0xFF1F2D42), RoundedCornerShape(12.dp))
          .drawWithContent {
            drawContent()
            val arSheen = Path().apply {
              moveTo(0f, 0f)
              lineTo(size.width * 0.44f, 0f)
              lineTo(size.width * 0.14f, size.height)
              lineTo(0f, size.height * 0.72f)
              close()
            }
            drawPath(
              arSheen,
              Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.085f), Color.Transparent),
                start = Offset(0f, 0f),
                end = Offset(size.width * 0.4f, size.height * 0.7f),
              ),
            )
            drawLine(
              color = Color.Black.copy(alpha = 0.55f),
              start = Offset(0f, 1.dp.toPx()),
              end = Offset(size.width, 1.dp.toPx()),
              strokeWidth = 2.dp.toPx(),
            )
          }
          .padding(horizontal = 12.dp, vertical = 9.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.WbIncandescent, contentDescription = null, tint = cyanTft, modifier = Modifier.size(14.dp))
          OemBatterySegments(telemetry.batteryPct, cyanTft, Color(0xFF172536), segments = 5)
          Text(
            "${"%.1f".format(telemetry.estimatedVoltage)}V",
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("ASSIST", fontFamily = FontFamily.Monospace, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
          Surface(color = cyanTft.copy(alpha = 0.16f), shape = RoundedCornerShape(5.dp), border = BorderStroke(1.dp, cyanTft)) {
            Text(
              "$pas",
              fontFamily = FontFamily.Monospace,
              fontSize = 14.sp,
              fontWeight = FontWeight.Black,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
            )
          }
        }
      }

      Row(
        Modifier.fillMaxWidth().weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Primary Dual-Color Cyan & Magenta Radial Speedometer Ring
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.size(144.dp),
        ) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 9.dp.toPx()
            val inset = strokeW * 0.7f
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            drawArc(
              color = Color(0xFF1A2232),
              startAngle = 135f,
              sweepAngle = 270f,
              useCenter = false,
              topLeft = Offset(inset, inset),
              size = arcSize,
              style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            // Cyan lower sweep
            val activeSweep = 270f * progress.coerceIn(0.06f, 1f)
            val cyanSweep = activeSweep.coerceAtMost(175f)
            drawArc(
              color = cyanTft,
              startAngle = 135f,
              sweepAngle = cyanSweep,
              useCenter = false,
              topLeft = Offset(inset, inset),
              size = arcSize,
              style = Stroke(width = strokeW, cap = StrokeCap.Butt),
            )
            // Magenta high-power sweep
            if (activeSweep > 175f) {
              drawArc(
                color = magentaTft,
                startAngle = 135f + 175f,
                sweepAngle = activeSweep - 175f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Butt),
              )
            }
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("RT SPEED", fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = cyanTft)
            Text(
              "%.1f".format(dispSpeed),
              fontFamily = FontFamily.Monospace,
              fontSize = 27.sp,
              fontWeight = FontWeight.Black,
              color = Color.White,
            )
            Text(unitLbl.lowercase(), fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
            Text(
              "${"%.1f".format(distVal)} $distLbl",
              fontFamily = FontFamily.Monospace,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              color = magentaTft,
            )
          }
        }

        // Right Column: Mini Circular POW Ring + CLK Readout
        Column(
          modifier = Modifier.weight(1f).fillMaxHeight().padding(start = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceEvenly,
        ) {
          Box(contentAlignment = Alignment.Center, modifier = Modifier.size(86.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val sw = 6.dp.toPx()
              val ins = sw
              val sz = Size(size.width - ins * 2f, size.height - ins * 2f)
              drawArc(
                color = Color(0xFF1A2232),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(ins, ins),
                size = sz,
                style = Stroke(sw, cap = StrokeCap.Round),
              )
              drawArc(
                brush = Brush.sweepGradient(listOf(cyanTft, magentaTft)),
                startAngle = 135f,
                sweepAngle = 270f * wattFrac,
                useCenter = false,
                topLeft = Offset(ins, ins),
                size = sz,
                style = Stroke(sw, cap = StrokeCap.Round),
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("$watts", fontFamily = FontFamily.Monospace, fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color.White)
              Text("W POW", fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = magentaTft)
            }
          }

          Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              "CLK %02d:%02d".format(telemetry.elapsedSec / 60, telemetry.elapsedSec % 60),
              fontFamily = FontFamily.Monospace,
              fontSize = 9.sp,
              fontWeight = FontWeight.Bold,
              color = Color(0xFF94A3B8),
            )
            Text(
              "MAX ${"%.0f".format(formatSpeedValue(telemetry.maxSpeedKmh, settings.distanceUnit))}",
              fontFamily = FontFamily.Monospace,
              fontSize = 9.sp,
              fontWeight = FontWeight.Black,
              color = cyanTft,
            )
          }
        }
      }
    }
  }
}

/**
 * 6. T8 Ultra-Wide Landscape IPS E-Bike Display
 * Signature wide glossy black bezel on center stem cap: top temp (`29.0C`) & green pack voltage (`48.5v`),
 * left sweeping green-to-gold radial speed ring around bold white `56.7` + live watts (`678 W`),
 * right stacked `Ride Time`, neon green framed PAS `0` box, and `TRIP km` register.
 */
@Composable
fun T8WideTftHud(
  dispSpeed: Double,
  unitLbl: String,
  progress: Float,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val neonGreen = Color(0xFF22E55A)
  val goldArc = Color(0xFFFACC15)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val watts = estPowerWatts(telemetry)
  val tempLbl = formatTempLabel(estControllerTempC(telemetry), settings.tempUnit)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).lowercase()

  Column(
    modifier = Modifier.fillMaxWidth().height(214.dp).padding(horizontal = 4.dp).testTag("hud_t8_wide_tft"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      color = Color(0xFF11141B),
      shape = RoundedCornerShape(16.dp),
      border = BorderStroke(2.5.dp, Color(0xFF334155)),
      modifier = Modifier.fillMaxWidth().weight(1f),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .padding(6.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF04060A))
            .border(1.2.dp, Color(0xFF1D293B), RoundedCornerShape(10.dp))
            .drawWithContent {
              drawContent()
              val arSheen = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.48f, 0f)
                lineTo(size.width * 0.16f, size.height)
                lineTo(0f, size.height * 0.65f)
                close()
              }
              drawPath(
                arSheen,
                Brush.linearGradient(
                  listOf(Color.White.copy(alpha = 0.075f), Color.Transparent),
                  start = Offset(0f, 0f),
                  end = Offset(size.width * 0.45f, size.height * 0.68f),
                ),
              )
              drawLine(
                color = Color.Black.copy(alpha = 0.52f),
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(size.width, 1.dp.toPx()),
                strokeWidth = 2.dp.toPx(),
              )
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Top Status Row: Ride Time / Temp / Voltage + Green Battery
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            "T8 IPS • ${settings.rideMode.uppercase()}",
            fontFamily = FontFamily.Monospace,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFF94A3B8),
          )
          Text(
            tempLbl,
            fontFamily = FontFamily.Monospace,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = neonGreen,
          )
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
              "${"%.1f".format(telemetry.estimatedVoltage)}v",
              fontFamily = FontFamily.Monospace,
              fontSize = 10.sp,
              fontWeight = FontWeight.Black,
              color = Color.White,
            )
            OemBatterySegments(telemetry.batteryPct, neonGreen, Color(0xFF1A2230), segments = 5)
          }
        }

        // Main Split: Left Sweeping Green->Gold Speed Ring | Right Telemetry & Neon PAS Box
        Row(
          Modifier.fillMaxWidth().weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(144.dp),
          ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val sw = 9.dp.toPx()
              val ins = sw * 0.7f
              val sz = Size(size.width - ins * 2f, size.height - ins * 2f)
              drawArc(
                color = Color(0xFF1B2331),
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(ins, ins),
                size = sz,
                style = Stroke(sw, cap = StrokeCap.Round),
              )
              drawArc(
                brush = Brush.sweepGradient(listOf(neonGreen, goldArc, Color(0xFFF97316))),
                startAngle = 140f,
                sweepAngle = 260f * progress.coerceIn(0.05f, 1f),
                useCenter = false,
                topLeft = Offset(ins, ins),
                size = sz,
                style = Stroke(sw, cap = StrokeCap.Round),
              )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                "%.1f".format(dispSpeed),
                fontFamily = FontFamily.Monospace,
                fontSize = 29.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
              )
              Text(unitLbl.lowercase(), fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = goldArc)
              Text("${watts} W", fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = neonGreen)
            }
          }

          Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(start = 12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.SpaceEvenly,
          ) {
            Column(horizontalAlignment = Alignment.End) {
              Text("Ride Time", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color(0xFF94A3B8))
              Text(
                "%03d:%02d".format(telemetry.elapsedSec / 60, telemetry.elapsedSec % 60),
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
              )
            }

            Surface(
              color = Color.Transparent,
              shape = RoundedCornerShape(6.dp),
              border = BorderStroke(2.dp, neonGreen),
            ) {
              Text(
                "$pas",
                fontFamily = FontFamily.Monospace,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = neonGreen,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
              )
            }

            Column(horizontalAlignment = Alignment.End) {
              Text("TRIP $distLbl", fontFamily = FontFamily.Monospace, fontSize = 8.sp, color = Color(0xFF94A3B8))
              Text(
                "%06.1f".format(distVal.coerceIn(0.0, 9999.9)),
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
              )
            }
          }
        }
      }
    }

    // Center Stem Mount Collar
    Box(
      modifier = Modifier
        .width(56.dp)
        .height(14.dp)
        .background(Color(0xFF1F2633), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp))
        .border(1.dp, Color(0xFF3E4A5E), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)),
    )
  }
}

/**
 * 7. M6C / YL80C Upright Portrait Ring Color VA Display with 3-Button Remote Pod & CNC Clamps
 * Matches the user's M6C photo: left 3-button pod (`+`, `⏻`, `-`), upright glossy dark VA bezel
 * mounted on dual handlebar clamps, top indicator strip (headlight, cruise green, turn arrow, red brake `(!)`,
 * green 5-bar battery), 24-block lime-green circular speedometer ring enclosing crisp white 7-segment `88.8`
 * + `AVG`/`MAX`, glowing purple `PAS 8` block, and `TRIP TIME ODO VOL WATT 88888.8`.
 */
@Composable
fun M6cPortraitVaHud(
  dispSpeed: Double,
  unitLbl: String,
  progress: Float,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val limeRing = Color(0xFFA3E635)
  val purplePas = Color(0xFFA78BFA)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).replaceFirstChar { it.uppercase() }

  Row(
    modifier = Modifier.fillMaxWidth().height(248.dp).padding(horizontal = 8.dp).testTag("hud_m6c_portrait_va"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.Center,
  ) {
    // Left 3-Button Handlebar Pod (+ / ⏻ / -)
    Surface(
      color = Color(0xFF171B24),
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.5.dp, Color(0xFF3B4657)),
      modifier = Modifier.width(42.dp).height(116.dp),
    ) {
      Column(
        modifier = Modifier.fillMaxSize().padding(4.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        OemBezelButton("+", Color(0xFF94A3B8), Modifier.fillMaxWidth())
        OemBezelButton("⏻", Color(0xFFCBD5E1), Modifier.fillMaxWidth())
        OemBezelButton("-", Color(0xFF94A3B8), Modifier.fillMaxWidth())
      }
    }

    Spacer(Modifier.width(12.dp))

    // Upright Glossy Black Bezel + Dual CNC Handlebar Clamps
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.width(190.dp).fillMaxHeight(),
    ) {
      Surface(
        color = Color(0xFF0E1118),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(2.5.dp, Color(0xFF384252)),
        modifier = Modifier.fillMaxWidth().weight(1f),
      ) {
        Column(
          modifier =
            Modifier
              .fillMaxSize()
              .padding(7.dp)
              .clip(RoundedCornerShape(8.dp))
              .background(Brush.verticalGradient(listOf(Color(0xFF161D29), Color(0xFF0A0E16))))
              .drawBehind {
                val glare = Path().apply {
                  moveTo(0f, 0f)
                  lineTo(size.width * 0.45f, 0f)
                  lineTo(0f, size.height * 0.35f)
                  close()
                }
                drawPath(glare, Color.White.copy(alpha = 0.06f))
              }
              .padding(horizontal = 9.dp, vertical = 7.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          // Top Indicator Row + Green 5-Bar Battery
          Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
            Row(
              Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Default.WbIncandescent, contentDescription = null, tint = Color(0xFFE2E8F0), modifier = Modifier.size(11.dp))
              Icon(Icons.Default.Speed, contentDescription = null, tint = limeRing, modifier = Modifier.size(11.dp))
              Icon(Icons.Default.ArrowBack, contentDescription = null, tint = Color(0xFFE2E8F0), modifier = Modifier.size(11.dp))
              Text("(!)", fontFamily = FontFamily.Monospace, fontSize = 8.5.sp, fontWeight = FontWeight.Black, color = Color(0xFFEF4444))
              OemBatterySegments(telemetry.batteryPct, limeRing, Color(0xFF1F2B3D), segments = 5)
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.65f), thickness = 1.dp)
          }

          // Center 24-Block Lime Segmented Circular Ring Around 7-Segment Speed
          Box(contentAlignment = Alignment.Center, modifier = Modifier.size(112.dp)) {
            Canvas(modifier = Modifier.fillMaxSize()) {
              val segs = 24
              val r = size.minDimension * 0.44f
              val c = Offset(size.width * 0.5f, size.height * 0.5f)
              val activeBlocks = (progress.coerceIn(0.04f, 1f) * segs).roundToInt()
              for (i in 0 until segs) {
                val angle = 138f + (i.toFloat() / segs) * 264f
                val lit = i <= activeBlocks
                drawArc(
                  color = if (lit) limeRing else Color(0xFF233022),
                  startAngle = angle,
                  sweepAngle = 7.5f,
                  useCenter = false,
                  topLeft = Offset(c.x - r, c.y - r),
                  size = Size(r * 2f, r * 2f),
                  style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Butt),
                )
              }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text("SPEED", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Black, color = Color.White)
              HardwareSevenSegmentRow(
                text = "%4.1f".format(dispSpeed),
                digitHeight = 28.dp,
                activeColor = Color.White,
                ghostColor = Color(0xFF1C2434),
                ledGlow = true,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("AVG", fontSize = 6.5.sp, color = Color(0xFF94A3B8))
                Text(unitLbl.lowercase(), fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Black, color = Color.White)
                Text("MAX", fontSize = 6.5.sp, color = Color(0xFF94A3B8))
              }
            }
          }

          // Purple PAS Label + Large 7-Segment Gear Digit
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("PAS", fontFamily = FontFamily.Monospace, fontSize = 13.sp, fontWeight = FontWeight.Black, color = purplePas)
            Box(
              modifier = Modifier
                .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                .padding(horizontal = 8.dp, vertical = 1.dp),
            ) {
              HardwareSevenSegmentRow(
                text = "$pas",
                digitHeight = 20.dp,
                activeColor = Color.White,
                ghostColor = Color(0xFF1C2434),
                ledGlow = true,
              )
            }
          }

          // Bottom Strip: TRIP TIME ODO VOL WATT + 6-Digit Counter
          Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = Color.White.copy(alpha = 0.65f), thickness = 1.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text("TRIP", fontSize = 6.sp, fontWeight = FontWeight.Bold, color = Color.White)
              Text("TIME", fontSize = 6.sp, color = Color(0xFF94A3B8))
              Text("ODO", fontSize = 6.sp, color = Color(0xFF94A3B8))
              Text("VOL", fontSize = 6.sp, color = Color(0xFF94A3B8))
              Text("WATT", fontSize = 6.sp, color = Color(0xFF94A3B8))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
              HardwareSevenSegmentRow(
                text = "%06.1f".format(distVal.coerceIn(0.0, 9999.9)),
                digitHeight = 16.dp,
                activeColor = Color.White,
                ghostColor = Color(0xFF1C2434),
              )
              Text(distLbl, fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }
          }
        }
      }

      // Dual CNC Handlebar Clamps Under Portrait Housing
      Row(
        Modifier.width(126.dp).height(18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Box(Modifier.width(22.dp).fillMaxHeight().background(Color(0xFF1D222D), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)).border(1.dp, Color(0xFF3F4A5C), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)))
        Box(Modifier.width(22.dp).fillMaxHeight().background(Color(0xFF1D222D), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)).border(1.dp, Color(0xFF3F4A5C), RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)))
      }
    }
  }
}

/**
 * 8. T1 Minimalist Black Glass Upright VA Handlebar Display
 * Matches the user's sleek upright obsidian VA glass display: pure pitch-black high-contrast
 * glass over handlebar crossbar clamps, red brake `(!)` + crisp white 5-bar battery,
 * ice-blue open ring halo around razor-sharp white 7-segment `00.0 Km/h`,
 * and architectural bottom L-frame cradling `0 PAS`, `POWER 000 W`, and `ODO 0007.2 Km`.
 */
@Composable
fun T1PortraitVaHud(
  dispSpeed: Double,
  unitLbl: String,
  progress: Float,
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
) {
  val iceRing = Color(0xFF7DD3FC)
  val pas = deriveGearLevel(settings.rideMode, telemetry.speedKmh)
  val watts = estPowerWatts(telemetry)
  val distVal = formatDistValue(telemetry.tripDistanceKm, settings.distanceUnit)
  val distLbl = distUnitLabel(settings.distanceUnit).replaceFirstChar { it.uppercase() }

  Box(
    contentAlignment = Alignment.Center,
    modifier = Modifier.fillMaxWidth().height(248.dp).testTag("hud_t1_portrait_va"),
  ) {
    // Handlebar Horizontal Crossbar Silhouette Behind Upright Glass Bezel
    Box(
      modifier = Modifier
        .fillMaxWidth(0.78f)
        .height(22.dp)
        .align(Alignment.BottomCenter)
        .padding(bottom = 2.dp)
        .background(Color(0xFF1E242E), RoundedCornerShape(10.dp))
        .border(1.dp, Color(0xFF353E4D), RoundedCornerShape(10.dp)),
    )

    Surface(
      color = Color(0xFF050608),
      shape = RoundedCornerShape(12.dp),
      border = BorderStroke(2.dp, Color(0xFF2B323F)),
      modifier = Modifier.width(178.dp).height(234.dp).padding(bottom = 8.dp),
    ) {
      Column(
        modifier =
          Modifier
            .fillMaxSize()
            .background(Color(0xFF030406))
            .drawWithContent {
              drawContent()
              val arSheen = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.55f, 0f)
                lineTo(0f, size.height * 0.52f)
                close()
              }
              drawPath(
                arSheen,
                Brush.linearGradient(
                  listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                  start = Offset(0f, 0f),
                  end = Offset(size.width * 0.5f, size.height * 0.5f),
                ),
              )
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        // Top Status Strip: Red Brake Warning (!) + Crisp White 5-Bar Battery
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("(!)", fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Black, color = Color(0xFFEF4444))
          Spacer(Modifier.width(10.dp))
          OemBatterySegments(telemetry.batteryPct, Color.White, Color(0xFF1B2029), segments = 5)
        }

        // Center Crisp Ice-Blue Partial Ring Halo + Pure White 7-Segment 00.0 Km/h
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(116.dp)) {
          Canvas(modifier = Modifier.fillMaxSize()) {
            val sw = 3.dp.toPx()
            val ins = 5.dp.toPx()
            val sz = Size(size.width - ins * 2f, size.height - ins * 2f)
            drawArc(
              color = iceRing.copy(alpha = 0.25f),
              startAngle = 125f,
              sweepAngle = 290f,
              useCenter = false,
              topLeft = Offset(ins, ins),
              size = sz,
              style = Stroke(sw, cap = StrokeCap.Round),
            )
            drawArc(
              color = iceRing,
              startAngle = 125f,
              sweepAngle = (290f * progress.coerceIn(0.30f, 1f)),
              useCenter = false,
              topLeft = Offset(ins, ins),
              size = sz,
              style = Stroke(sw, cap = StrokeCap.Round),
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("SPEED", fontFamily = FontFamily.Monospace, fontSize = 7.5.sp, fontWeight = FontWeight.Bold, color = iceRing)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
              HardwareSevenSegmentRow(
                text = "%4.1f".format(dispSpeed),
                digitHeight = 31.dp,
                activeColor = Color.White,
                ghostColor = Color(0xFF131822),
                ledGlow = true,
              )
              Text(
                unitLbl.replaceFirstChar { it.uppercase() },
                fontFamily = FontFamily.Monospace,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(bottom = 14.dp),
              )
            }
          }
        }

        // Bottom Architectural Frame: Left Boxed PAS Digit | Right POWER W + ODO Km
        Row(
          Modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp),
          verticalAlignment = Alignment.Bottom,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            HardwareSevenSegmentRow(
              text = "$pas",
              digitHeight = 28.dp,
              activeColor = Color.White,
              ghostColor = Color(0xFF151B26),
              ledGlow = true,
            )
            Text("PAS", fontFamily = FontFamily.Monospace, fontSize = 7.sp, fontWeight = FontWeight.Bold, color = Color.White)
          }

          Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("POWER", fontFamily = FontFamily.Monospace, fontSize = 6.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8))
            Text("%03d W".format(watts.coerceIn(0, 9999)), fontFamily = FontFamily.Monospace, fontSize = 9.5.sp, fontWeight = FontWeight.Black, color = Color.White)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
              Text("ODO", fontFamily = FontFamily.Monospace, fontSize = 6.sp, color = Color(0xFF94A3B8))
              Text(
                "%06.1f $distLbl".format(distVal.coerceIn(0.0, 9999.9)),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}
