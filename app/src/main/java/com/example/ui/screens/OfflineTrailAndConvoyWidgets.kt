package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Sos
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.OfflineTrailEngine
import com.example.data.ConvoyMemberState
import com.example.data.ConvoySosAlert
import com.example.data.GpxTrailRecord
import com.example.data.MasterSettings
import com.example.data.OfflineMapRegion
import com.example.data.RideConvoy
import com.example.data.RideSession
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalDialog
import com.example.ui.components.TacticalFilterChip
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.components.distUnitLabel
import com.example.ui.components.formatDistValue
import com.example.ui.components.formatSpeedValue
import com.example.ui.components.speedUnitLabel
import com.example.ui.components.tacticalOutlinedTextFieldColors
import com.example.ui.theme.LocalTacticalChrome
import com.example.viewmodel.RadarViewModel

@Composable
fun OfflineTrailsAndMapsCard(
  gpxTrails: List<GpxTrailRecord>,
  offlineRegions: List<OfflineMapRegion>,
  tileCacheBytes: Long,
  regionDownloadProgress: Pair<Int, Int>?,
  trailImportBusy: Boolean,
  statusMessage: String,
  lastRide: RideSession?,
  hasGpsFix: Boolean,
  currentLat: Double,
  currentLng: Double,
  mapLayerId: String,
  settings: MasterSettings,
  onImportTrailUri: (Uri) -> Unit,
  onSaveLastRideAsTrail: (RideSession) -> Unit,
  onStartOfflineTrailNav: (GpxTrailRecord) -> Unit,
  onDownloadCorridorTiles: (GpxTrailRecord, String) -> Unit,
  onDownloadSectorRegion: (String, Double, Double, Double, String) -> Unit,
  onDeleteTrail: (String) -> Unit,
  onClearAllTiles: () -> Unit,
) {
  val ctx = LocalContext.current
  val chrome = LocalTacticalChrome.current
  var pendingExportGpx by remember { mutableStateOf<String?>(null) }

  val importTrailLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onImportTrailUri(uri)
      }
    }

  val exportTrailLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/gpx+xml")) { uri ->
      val payload = pendingExportGpx
      pendingExportGpx = null
      if (uri != null && !payload.isNullOrBlank()) {
        runCatching {
          ctx.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(payload.toByteArray(Charsets.UTF_8))
          }
          Toast.makeText(ctx, "Offline trail GPX exported.", Toast.LENGTH_SHORT).show()
        }.onFailure { err ->
          Toast.makeText(ctx, "Export failed: ${err.message}", Toast.LENGTH_SHORT).show()
        }
      }
    }

  val cacheMb = tileCacheBytes / (1024.0 * 1024.0)

  TacticalCard(title = "Offline Trail Maps & GPX Vault") {
    Row(
      Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text(
          "${gpxTrails.size} Saved Trails • ${offlineRegions.size} Packs",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Black,
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          "Tile Disk Cache: ${"%.1f".format(cacheMb)} MB (persistent Z11–16)",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (tileCacheBytes > 0L || offlineRegions.isNotEmpty()) {
        TextButton(
          onClick = onClearAllTiles,
          modifier = Modifier.testTag("clear_offline_tiles_button"),
        ) {
          Icon(Icons.Default.Delete, contentDescription = "Clear Offline Tiles", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Clear", maxLines = 1, softWrap = false)
        }
      }
    }

    regionDownloadProgress?.let { (done, total) ->
      val pct = if (total > 0) (done.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
      Spacer(Modifier.height(6.dp))
      LinearProgressIndicator(
        progress = { pct },
        modifier = Modifier.fillMaxWidth().testTag("offline_region_progress"),
      )
      Text(
        "Caching offline map tiles: $done / $total",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }

    if (statusMessage.isNotBlank()) {
      Spacer(Modifier.height(4.dp))
      Text(statusMessage, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }

    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      TacticalButton(
        onClick = { importTrailLauncher.launch(arrayOf("*/*")) },
        enabled = !trailImportBusy,
        modifier = Modifier.weight(1f).testTag("import_gpx_kml_button"),
      ) {
        Icon(Icons.Default.FileUpload, contentDescription = "Import GPX or KML", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(if (trailImportBusy) "Parsing..." else "Import .GPX / .KML", maxLines = 1, softWrap = false)
      }
      if (lastRide != null && lastRide.polylinePoints.size >= 2) {
        TacticalOutlinedButton(
          onClick = { onSaveLastRideAsTrail(lastRide) },
          modifier = Modifier.weight(1f).testTag("save_last_ride_trail_button"),
        ) {
          Icon(Icons.Default.Route, contentDescription = "Save Last Ride as Trail", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Ride → Trail", maxLines = 1, softWrap = false)
        }
      }
    }

    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      TacticalOutlinedButton(
        onClick = {
          onDownloadSectorRegion("5km Local Sector", currentLat, currentLng, 5.0, mapLayerId)
        },
        enabled = hasGpsFix && regionDownloadProgress == null,
        modifier = Modifier.weight(1f).testTag("download_5km_tiles_button"),
      ) {
        Icon(Icons.Default.CloudDownload, contentDescription = "Cache 5km Sector", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Cache 5km Map", maxLines = 1, softWrap = false)
      }
      TacticalOutlinedButton(
        onClick = {
          onDownloadSectorRegion("10km Trail Sector", currentLat, currentLng, 10.0, mapLayerId)
        },
        enabled = hasGpsFix && regionDownloadProgress == null,
        modifier = Modifier.weight(1f).testTag("download_10km_tiles_button"),
      ) {
        Icon(Icons.Default.Download, contentDescription = "Cache 10km Sector", modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(4.dp))
        Text("Cache 10km Map", maxLines = 1, softWrap = false)
      }
    }

    if (gpxTrails.isEmpty()) {
      Spacer(Modifier.height(8.dp))
      Text(
        "Import any .gpx or .kml trail file or convert your last recorded ride for offline zero-cell turn-by-turn navigation & off-trail compass recovery.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    } else {
      Spacer(Modifier.height(8.dp))
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        gpxTrails.take(10).forEach { trail ->
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = chrome.smallShape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().testTag("offline_trail_card_${trail.id}"),
          ) {
            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(Modifier.weight(1f)) {
                  Text(trail.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Text(
                    "${trail.sourceFormat} • ${"%.1f".format(formatDistValue(trail.distanceKm, settings.distanceUnit))} ${distUnitLabel(settings.distanceUnit)} • +${trail.elevationGainM.toInt()}m (${"%.1f".format(trail.maxGradePct)}% max) • ${trail.turnCount} turns",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                  )
                }
                if (trail.offlineCached) {
                  Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = "Offline Map Tiles Cached",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                  )
                }
                IconButton(onClick = { onDeleteTrail(trail.id) }) {
                  Icon(Icons.Default.Delete, contentDescription = "Delete Trail")
                }
              }
              LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                  TacticalButton(
                    onClick = { onStartOfflineTrailNav(trail) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("nav_offline_trail_${trail.id}"),
                  ) {
                    Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Navigate Offline", maxLines = 1, softWrap = false)
                  }
                }
                item {
                  TacticalOutlinedButton(
                    onClick = { onDownloadCorridorTiles(trail, mapLayerId) },
                    enabled = regionDownloadProgress == null,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("cache_trail_map_${trail.id}"),
                  ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Cache Corridor", maxLines = 1, softWrap = false)
                  }
                }
                item {
                  TacticalOutlinedButton(
                    onClick = {
                      pendingExportGpx = OfflineTrailEngine.exportGpxXml(trail)
                      val safeFile = trail.name.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "trail" }
                      exportTrailLauncher.launch("$safeFile.gpx")
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  ) {
                    Text("Export .GPX", maxLines = 1, softWrap = false)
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
fun GroupConvoySyncCard(
  activeConvoy: RideConvoy?,
  myActiveConvoys: List<RideConvoy>,
  members: List<ConvoyMemberState>,
  sosAlerts: List<ConvoySosAlert>,
  tailGapMeters: Double,
  myFlare: String,
  convoyStatusMsg: String,
  myUid: String,
  myCallsign: String,
  cloudSyncReady: Boolean,
  hasGpsFix: Boolean,
  myLat: Double,
  myLng: Double,
  speedKmh: Double,
  headingDeg: Double,
  batteryPct: Int,
  emergencyNumber: String,
  settings: MasterSettings,
  onCreateConvoy: (String) -> Unit,
  onJoinConvoy: (String) -> Unit,
  onSelectConvoy: (RideConvoy) -> Unit,
  onLeaveConvoy: () -> Unit,
  onSetStatus: (String) -> Unit,
  onAssignSweep: (String) -> Unit,
  onDropRegroupPin: (Double, Double, String) -> Unit,
  onRouteToPoint: (String, Double, Double) -> Unit,
  onSendFlare: (String) -> Unit,
  onTriggerManualSos: () -> Unit,
  onResolveSosAlert: (String) -> Unit,
  onClearStatusMsg: () -> Unit,
) {
  val ctx = LocalContext.current
  val chrome = LocalTacticalChrome.current
  var showCreateDialog by remember { mutableStateOf(false) }
  var convoyTitleDraft by remember { mutableStateOf("") }
  var joinCodeDraft by remember { mutableStateOf("") }

  LaunchedEffect(convoyStatusMsg) {
    if (convoyStatusMsg.isNotBlank()) {
      Toast.makeText(ctx, convoyStatusMsg, Toast.LENGTH_SHORT).show()
      onClearStatusMsg()
    }
  }

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Active Convoy SOS Alert Banner (High Priority)
    sosAlerts.forEach { alert ->
      Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.error),
        shape = chrome.cardShape,
        modifier = Modifier.fillMaxWidth().testTag("convoy_sos_alert_banner_${alert.id}"),
      ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.Warning, contentDescription = "SOS Alert", tint = MaterialTheme.colorScheme.error)
            Column(Modifier.weight(1f)) {
              Text(
                "CONVOY SOS: ${alert.senderCallsign} (${alert.triggerType})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.error,
              )
              Text(
                "${alert.reason} • Batt ${alert.batteryPct}% • Peak ${"%.1f".format(alert.peakG)}G",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (alert.lat != 0.0 || alert.lng != 0.0) {
              TacticalButton(
                onClick = { onRouteToPoint("SOS: ${alert.senderCallsign}", alert.lat, alert.lng) },
                isDestructive = true,
                modifier = Modifier.weight(1f).testTag("route_to_sos_button_${alert.id}"),
              ) {
                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Route to Rider", maxLines = 1, softWrap = false)
              }
            }
            if (alert.senderUid == myUid || activeConvoy?.leaderUid == myUid) {
              TacticalOutlinedButton(
                onClick = { onResolveSosAlert(alert.id) },
                modifier = Modifier.weight(1f).testTag("resolve_sos_button_${alert.id}"),
              ) {
                Text("Mark Safe", maxLines = 1, softWrap = false)
              }
            }
          }
          // Play-compliant Dial / SMS handoff
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val dialNum = emergencyNumber.ifBlank { "911" }
            TacticalOutlinedButton(
              onClick = {
                runCatching {
                  ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialNum")))
                }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.Call, contentDescription = "Open Dialer", modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(4.dp))
              Text("Dial $dialNum", maxLines = 1, softWrap = false)
            }
            TacticalOutlinedButton(
              onClick = {
                val mapLink = "https://maps.google.com/?q=${"%.5f".format(alert.lat)},${"%.5f".format(alert.lng)}"
                val smsBody = "SOS from ${alert.senderCallsign} (${alert.reason}) at $mapLink"
                runCatching {
                  ctx.startActivity(
                    Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")).apply {
                      putExtra("sms_body", smsBody)
                    }
                  )
                }
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.Sms, contentDescription = "Send SOS SMS", modifier = Modifier.size(15.dp))
              Spacer(Modifier.width(4.dp))
              Text("SMS Pin", maxLines = 1, softWrap = false)
            }
          }
        }
      }
    }

    TacticalCard(highlight = activeConvoy != null, title = "Group Ride Convoy Sync") {
      if (!cloudSyncReady) {
        Text(
          "Sign in with Google and verify your email in Settings to host or join live Group Convoys with instant crash SOS alerts.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else if (activeConvoy == null) {
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          OutlinedTextField(
            value = joinCodeDraft,
            onValueChange = { joinCodeDraft = it.uppercase().take(12) },
            placeholder = { Text("Join Code (e.g. R8A4B2)") },
            singleLine = true,
            colors = tacticalOutlinedTextFieldColors(),
            modifier = Modifier.weight(1f).testTag("convoy_join_code_input"),
          )
          TacticalButton(
            onClick = { onJoinConvoy(joinCodeDraft) },
            enabled = joinCodeDraft.trim().length >= 4,
            modifier = Modifier.testTag("convoy_join_button"),
          ) { Text("Join", maxLines = 1, softWrap = false) }
        }
        Spacer(Modifier.height(8.dp))
        TacticalOutlinedButton(
          onClick = {
            convoyTitleDraft = "$myCallsign Trail Convoy"
            showCreateDialog = true
          },
          modifier = Modifier.fillMaxWidth().testTag("convoy_create_open_button"),
        ) {
          Icon(Icons.Default.Group, contentDescription = "Host New Convoy", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Create Live Convoy & Join Code", maxLines = 1, softWrap = false)
        }
      } else {
        val isLeader = activeConvoy.leaderUid == myUid
        if (myActiveConvoys.size > 1) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(myActiveConvoys) { c ->
              TacticalFilterChip(
                selected = c.id == activeConvoy.id,
                onClick = { onSelectConvoy(c) },
                label = c.title,
              )
            }
          }
          Spacer(Modifier.height(6.dp))
        }

        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            Text(activeConvoy.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Text(
              "Status: ${activeConvoy.status} • ${members.size} active • Tail Gap: ${tailGapMeters.toInt()}m",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Surface(
            onClick = {
              val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
              cm.setPrimaryClip(ClipData.newPlainText("Convoy Join Code", activeConvoy.joinCode))
              Toast.makeText(ctx, "Copied join code: ${activeConvoy.joinCode}", Toast.LENGTH_SHORT).show()
            },
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = chrome.smallShape,
            modifier = Modifier.testTag("convoy_code_badge"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(activeConvoy.joinCode, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Black)
              Icon(Icons.Default.ContentCopy, contentDescription = "Copy Convoy Code", modifier = Modifier.size(14.dp))
            }
          }
        }

        Spacer(Modifier.height(8.dp))
        Text("Broadcast 1-Tap Convoy Flare", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(listOf("ROLLING", "REGROUP", "TECH", "LOW_BAT", "SOS")) { flare ->
            TacticalFilterChip(
              selected = myFlare == flare,
              onClick = {
                if (flare == "SOS") onTriggerManualSos() else onSendFlare(flare)
              },
              label = flare,
              modifier = Modifier.testTag("convoy_flare_$flare"),
            )
          }
        }

        if (isLeader) {
          Spacer(Modifier.height(8.dp))
          Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TacticalOutlinedButton(
              onClick = {
                val next = if (activeConvoy.status == "ROLLING") "PAUSED" else "ROLLING"
                onSetStatus(next)
              },
              modifier = Modifier.weight(1f),
            ) {
              Text(if (activeConvoy.status == "ROLLING") "Pause Convoy" else "Roll Out", maxLines = 1, softWrap = false)
            }
            if (hasGpsFix) {
              TacticalOutlinedButton(
                onClick = { onDropRegroupPin(myLat, myLng, "Leader Regroup Pin") },
                modifier = Modifier.weight(1f).testTag("drop_regroup_pin_button"),
              ) {
                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text("Regroup Here", maxLines = 1, softWrap = false)
              }
            }
          }
        } else if (activeConvoy.regroupLat != 0.0 || activeConvoy.regroupLng != 0.0) {
          Spacer(Modifier.height(8.dp))
          TacticalOutlinedButton(
            onClick = {
              onRouteToPoint(
                activeConvoy.regroupLabel.ifBlank { "Convoy Regroup" },
                activeConvoy.regroupLat,
                activeConvoy.regroupLng,
              )
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text("Route to Regroup Pin", maxLines = 1, softWrap = false)
          }
        }

        Spacer(Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          members.forEach { m ->
            val gapFromMe =
              if (hasGpsFix && (m.lat != 0.0 || m.lng != 0.0) && m.userId != myUid) {
                val km = RadarViewModel.haversineKm(myLat, myLng, m.lat, m.lng)
                "${"%.2f".format(formatDistValue(km, settings.distanceUnit))} ${distUnitLabel(settings.distanceUnit)}"
              } else {
                ""
              }
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = chrome.smallShape,
              modifier = Modifier.fillMaxWidth().testTag("convoy_member_row_${m.userId}"),
            ) {
              Row(
                Modifier.fillMaxWidth().padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(Modifier.weight(1f)) {
                  Text(
                    "${m.callsign} • ${m.role} [${m.statusFlare}]",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    "${"%.0f".format(formatSpeedValue(m.speedKmh, settings.distanceUnit))} ${speedUnitLabel(settings.distanceUnit)} • Batt ${m.batteryPct}%" +
                      if (gapFromMe.isNotBlank()) " • $gapFromMe away" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (isLeader && m.userId != myUid && m.role != "SWEEP") {
                  TextButton(onClick = { onAssignSweep(m.userId) }) {
                    Text("Set Sweep", maxLines = 1, softWrap = false)
                  }
                }
              }
            }
          }
        }

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TacticalButton(
            onClick = onTriggerManualSos,
            isDestructive = true,
            modifier = Modifier.weight(1f).testTag("convoy_manual_sos_button"),
          ) {
            Icon(Icons.Default.Sos, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Convoy SOS", maxLines = 1, softWrap = false)
          }
          TacticalOutlinedButton(
            onClick = onLeaveConvoy,
            modifier = Modifier.weight(1f).testTag("convoy_leave_button"),
          ) {
            Text(if (isLeader) "End Convoy" else "Leave Convoy", maxLines = 1, softWrap = false)
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    TacticalDialog(
      onDismissRequest = { showCreateDialog = false },
      title = "Create Group Convoy",
      subtitle = "Generates a live 6-character join code & sync channel",
      icon = Icons.Default.Group,
      confirmButton = {
        TacticalButton(
          onClick = {
            onCreateConvoy(convoyTitleDraft.ifBlank { "$myCallsign Convoy" })
            showCreateDialog = false
          },
          modifier = Modifier.testTag("confirm_create_convoy_button"),
        ) { Text("Launch Convoy") }
      },
      dismissButton = {
        TacticalOutlinedButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
      },
    ) {
      OutlinedTextField(
        value = convoyTitleDraft,
        onValueChange = { convoyTitleDraft = it.take(60) },
        label = { Text("Convoy Ride Title") },
        singleLine = true,
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("convoy_title_input"),
      )
    }
  }
}
