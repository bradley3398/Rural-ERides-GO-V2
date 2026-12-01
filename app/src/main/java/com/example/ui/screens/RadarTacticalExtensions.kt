package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LiveTelemetrySnapshot
import com.example.data.MasterSettings
import com.example.data.RadarRider
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.components.distUnitLabel
import com.example.ui.components.formatDistValue
import com.example.viewmodel.RadarViewModel

@Composable
fun RadarTrailReplayCard(
  telemetry: LiveTelemetrySnapshot,
  settings: MasterSettings,
  onFlyToPoint: (lat: Double, lng: Double, label: String) -> Unit,
  onNavigateToPoint: (lat: Double, lng: Double, label: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val points = telemetry.trailPoints
  var scrubIdx by remember(points.size) { mutableIntStateOf((points.lastIndex).coerceAtLeast(0)) }
  val safeIdx = scrubIdx.coerceIn(0, (points.lastIndex).coerceAtLeast(0))
  val uDist = distUnitLabel(settings.distanceUnit)

  TacticalCard(
    title = "Live Trail Breadcrumb Replay (${points.size} pts)",
    modifier = modifier.fillMaxWidth().testTag("radar_trail_replay_card"),
  ) {
    if (points.size < 2) {
      Text(
        "Breadcrumb points record automatically as GPS movement is detected. Start moving or hit Record Ride in Cockpit to scrub trail history and backtrack directly.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      return@TacticalCard
    }

    val selPt = points[safeIdx]
    val prevPt = if (safeIdx > 0) points[safeIdx - 1] else selPt
    val startPt = points.first()
    val segHeading =
      if (safeIdx > 0) RadarViewModel.bearingDeg(prevPt.first, prevPt.second, selPt.first, selPt.second).toFloat()
      else telemetry.bearingDeg

    val cumDistKm =
      remember(points, safeIdx) {
        var total = 0.0
        for (i in 1..safeIdx) {
          total += RadarViewModel.haversineKm(points[i - 1].first, points[i - 1].second, points[i].first, points[i].second)
        }
        total
      }
    val distFromStartKm = RadarViewModel.haversineKm(startPt.first, startPt.second, selPt.first, selPt.second)

    Surface(
      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Route, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(
              "Point #${safeIdx + 1}/${points.size} • HDG ${segHeading.toInt()}° ${headingToCardinal(segHeading)}",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Text(
            "${"%.2f".format(formatDistValue(cumDistKm, settings.distanceUnit))} $uDist along",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          "Coord: ${"%.5f".format(selPt.first)}, ${"%.5f".format(selPt.second)} • Straight from Trailhead: ${"%.2f".format(formatDistValue(distFromStartKm, settings.distanceUnit))} $uDist",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Spacer(Modifier.height(4.dp))
    Slider(
      value = safeIdx.toFloat(),
      onValueChange = { scrubIdx = it.toInt().coerceIn(0, points.lastIndex) },
      valueRange = 0f..points.lastIndex.toFloat(),
      steps = (points.size - 2).coerceAtLeast(0).coerceAtMost(40),
      modifier = Modifier.fillMaxWidth().testTag("radar_trail_replay_slider"),
    )

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      TacticalOutlinedButton(
        onClick = { onFlyToPoint(selPt.first, selPt.second, "Trail Point #${safeIdx + 1}") },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier.weight(1f).testTag("radar_replay_center_btn"),
      ) {
        Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text("View on Map", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
      }
      TacticalButton(
        onClick = { onNavigateToPoint(selPt.first, selPt.second, "Backtrack Pt #${safeIdx + 1}") },
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier.weight(1f).testTag("radar_replay_backtrack_btn"),
      ) {
        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text("Backtrack Here", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
fun RadarConvoyFormationCard(
  myLat: Double,
  myLng: Double,
  hasGpsFix: Boolean,
  nearbyRiders: List<RadarRider>,
  settings: MasterSettings,
  onFlyToPoint: (lat: Double, lng: Double, label: String) -> Unit,
  onRouteToCentroid: (lat: Double, lng: Double) -> Unit,
  onDropRallyPin: (lat: Double, lng: Double) -> Unit,
  modifier: Modifier = Modifier,
) {
  val geoRiders = remember(nearbyRiders) { nearbyRiders.filter { it.lat != 0.0 || it.lng != 0.0 } }
  val uDist = distUnitLabel(settings.distanceUnit)

  TacticalCard(
    title = "Convoy Centroid & Formation Sync",
    modifier = modifier.fillMaxWidth().testTag("radar_convoy_formation_card"),
  ) {
    if (geoRiders.isEmpty()) {
      Text(
        "No live peer beacons with GPS lock in sector yet. When crew pilots join within ${settings.radarRadiusMiles} mi, Convoy Centroid calculates the exact geometric midpoint for regrouping.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      return@TacticalCard
    }

    val allPts =
      remember(geoRiders, hasGpsFix, myLat, myLng) {
        buildList {
          geoRiders.forEach { add(it.lat to it.lng) }
          if (hasGpsFix) add(myLat to myLng)
        }
      }
    val centroidLat = allPts.map { it.first }.average()
    val centroidLng = allPts.map { it.second }.average()
    val distToCentroidKm =
      if (hasGpsFix) RadarViewModel.haversineKm(myLat, myLng, centroidLat, centroidLng) else 0.0
    val bearingToCentroid =
      if (hasGpsFix) RadarViewModel.bearingDeg(myLat, myLng, centroidLat, centroidLng).toFloat() else 0f
    val maxSpreadKm =
      geoRiders.maxOfOrNull { r ->
        RadarViewModel.haversineKm(centroidLat, centroidLng, r.lat, r.lng)
      } ?: 0.0
    val avgBatt = geoRiders.map { it.batteryPct }.average().toInt()

    Surface(
      color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f),
      shape = RoundedCornerShape(10.dp),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(Icons.Default.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
            Text(
              "${geoRiders.size} Active Beacons • Avg Pack $avgBatt%",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Black,
              color = MaterialTheme.colorScheme.secondary,
            )
          }
          Text(
            "Radius ${"%.1f".format(formatDistValue(maxSpreadKm, settings.distanceUnit))} $uDist",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Icon(Icons.Default.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
          Text(
            text =
              if (hasGpsFix) "Pack Midpoint: ${"%.1f".format(formatDistValue(distToCentroidKm, settings.distanceUnit))} $uDist @ ${bearingToCentroid.toInt()}° ${headingToCardinal(bearingToCentroid)}"
              else "Midpoint: ${"%.4f".format(centroidLat)}, ${"%.4f".format(centroidLng)}",
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      TacticalOutlinedButton(
        onClick = { onFlyToPoint(centroidLat, centroidLng, "Convoy Midpoint") },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier.weight(1f).testTag("convoy_center_midpoint_btn"),
      ) {
        Icon(Icons.Default.CenterFocusStrong, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text("Center", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
      }
      TacticalOutlinedButton(
        onClick = { onDropRallyPin(centroidLat, centroidLng) },
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier.weight(1f).testTag("convoy_drop_rally_midpoint_btn"),
      ) {
        Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text("Pin Rally", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
      }
      TacticalButton(
        onClick = { onRouteToCentroid(centroidLat, centroidLng) },
        enabled = hasGpsFix,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
        modifier = Modifier.weight(1.1f).testTag("convoy_nav_midpoint_btn"),
      ) {
        Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(15.dp))
        Spacer(Modifier.width(4.dp))
        Text("Regroup", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
      }
    }
  }
}
