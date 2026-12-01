package com.example.ui.screens

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CellTower
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.MediaUploadCompressor
import com.example.data.BoardPost
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalDialog
import com.example.ui.components.TacticalFilterChip
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.components.decodeSampledBitmap
import com.example.ui.components.tacticalOutlinedTextFieldColors
import com.example.ui.theme.LocalTacticalChrome
import com.example.viewmodel.CopilotSocialViewModel

val LIVE_BOARD_CATEGORIES =
  listOf(
    "UNIVERSAL",
    "RIDE_REPORTS",
    "BUILDS",
    "GARAGE",
    "GROUP_RIDES",
    "EVENTS",
    "MARKETPLACE",
    "CHARGERS",
    "REVIEWS",
    "CREW",
    "ALERTS",
    "SOS",
    "STOLEN",
    "CONFESSIONS",
    "VIDEO_REQUEST",
  )

@Composable
fun PostComposerDialog(
  socialVm: CopilotSocialViewModel,
  aiModelId: String,
  telemetrySummary: String,
  initialCategory: String = "UNIVERSAL",
  initialTitle: String = "",
  initialBody: String = "",
  initialAttachTelemetry: Boolean = false,
  initialHelpNeeded: Boolean = false,
  initialStolenAlert: Boolean = false,
  onDismiss: () -> Unit,
  onPublish: (
    category: String,
    title: String,
    body: String,
    bitmap: Bitmap?,
    mediaUri: Uri?,
    pollQ: String,
    pollOpts: List<String>,
    priceUsd: Double,
    location: String,
    telemetry: String,
    help: Boolean,
    trap: Boolean,
    stolen: Boolean,
  ) -> Unit,
) {
  val ctx = LocalContext.current
  val chrome = LocalTacticalChrome.current
  val uploadProgress by socialVm.mediaUploadProgress.collectAsStateWithLifecycle()
  val composerNotice by socialVm.socialNotice.collectAsStateWithLifecycle()
  val artGenBusy by socialVm.artGenBusy.collectAsStateWithLifecycle()
  val artGenError by socialVm.artGenError.collectAsStateWithLifecycle()
  var category by remember(initialCategory) { mutableStateOf(initialCategory.ifBlank { "UNIVERSAL" }) }
  var title by remember(initialTitle) { mutableStateOf(initialTitle) }
  var body by remember(initialBody) { mutableStateOf(initialBody) }
  var bitmap by remember { mutableStateOf<Bitmap?>(null) }
  var mediaUri by remember { mutableStateOf<Uri?>(null) }
  var isVideoSelected by remember { mutableStateOf(false) }
  var showAiArtStudio by remember { mutableStateOf(false) }
  var aiArtStyle by remember { mutableStateOf("Neon Cyber") }
  var aiArtPrompt by remember { mutableStateOf("") }
  var aiArtAttached by remember { mutableStateOf(false) }
  var pollQ by remember { mutableStateOf("") }
  var pollOpt1 by remember { mutableStateOf("") }
  var pollOpt2 by remember { mutableStateOf("") }
  var pollOpt3 by remember { mutableStateOf("") }
  var pollOpt4 by remember { mutableStateOf("") }
  var priceStr by remember { mutableStateOf("") }
  var location by remember { mutableStateOf("") }
  var attachTelemetry by remember(initialAttachTelemetry) { mutableStateOf(initialAttachTelemetry) }
  var helpNeeded by remember(initialHelpNeeded) { mutableStateOf(initialHelpNeeded) }
  var speedTrap by remember { mutableStateOf(false) }
  var stolenAlert by remember(initialStolenAlert) { mutableStateOf(initialStolenAlert) }
  var aiTone by remember { mutableStateOf("Tactical") }

  val picker =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) {
        mediaUri = uri
        if (MediaUploadCompressor.isVideoUri(ctx, uri)) {
          isVideoSelected = true
          val thumb =
            runCatching {
              val retriever = MediaMetadataRetriever()
              try {
                retriever.setDataSource(ctx, uri)
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
              } finally {
                runCatching { retriever.release() }
              }
            }.getOrNull()
          bitmap = thumb
        } else {
          isVideoSelected = false
          bitmap = decodeSampledBitmap(ctx, uri)
        }
      }
    }

  val hashtagSuggestions =
    listOf("#PEV", "#EUC", "#EScooter", "#EMoto", "#VESC", "#72V", "#GroupRide", "#ChargeSpot", "#TrailReport", "#BuildLog", "#RuralERidesGO")

  val draftSafetyCheck =
    remember(title, body, pollQ, pollOpt1, pollOpt2, pollOpt3, pollOpt4, location) {
      com.example.core.FamilySafetyGuard.checkText(title, body, pollQ, pollOpt1, pollOpt2, pollOpt3, pollOpt4, location)
    }

  TacticalDialog(
    onDismissRequest = onDismiss,
    title = "Live Board Transmission",
    subtitle = "Family-Friendly Cloud Sync • ${category.replace('_', ' ')}",
    icon = Icons.Default.CellTower,
    badgeText = "SAFE",
    confirmButton = {
      TacticalButton(
        onClick = {
          onPublish(
            category,
            title,
            body,
            if (isVideoSelected) null else bitmap,
            mediaUri,
            pollQ,
            listOf(pollOpt1, pollOpt2, pollOpt3, pollOpt4).filter { it.isNotBlank() },
            priceStr.toDoubleOrNull() ?: 0.0,
            location,
            if (attachTelemetry) telemetrySummary else "",
            helpNeeded,
            speedTrap,
            stolenAlert,
          )
        },
        enabled = uploadProgress == null && (title.isNotBlank() || body.isNotBlank()) && draftSafetyCheck.allowed,
        modifier = Modifier.testTag("composer_transmit_button"),
      ) {
        Icon(Icons.Default.Send, null, Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          text = if (uploadProgress != null) "Uploading..." else "Transmit Live",
          maxLines = 1,
          softWrap = false,
        )
      }
    },
    dismissButton = {
      TacticalOutlinedButton(onClick = onDismiss) {
        Text("Cancel", maxLines = 1, softWrap = false)
      }
    },
  ) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Surface(
        color =
          if (draftSafetyCheck.allowed) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
          else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
        shape = chrome.smallShape,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text =
            if (draftSafetyCheck.allowed) com.example.core.FamilySafetyGuard.COMMUNITY_PROMISE_SHORT
            else draftSafetyCheck.reason,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.SemiBold,
          color =
            if (draftSafetyCheck.allowed) MaterialTheme.colorScheme.onPrimaryContainer
            else MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        )
      }
      if (composerNotice.isNotBlank()) {
        val isPositiveNotice =
          composerNotice.contains("synced", ignoreCase = true) ||
            composerNotice.contains("published", ignoreCase = true) ||
            composerNotice.contains("sent", ignoreCase = true) ||
            composerNotice.contains("updated", ignoreCase = true) ||
            composerNotice.contains("saved", ignoreCase = true) ||
            composerNotice.contains("thank you", ignoreCase = true)
        Surface(
          color =
            if (isPositiveNotice) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
          shape = chrome.smallShape,
          modifier = Modifier.fillMaxWidth().testTag("composer_error_banner"),
        ) {
          Text(
            text = composerNotice,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color =
              if (isPositiveNotice) MaterialTheme.colorScheme.onPrimaryContainer
              else MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          )
        }
      }
      Text("Category Channel", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(LIVE_BOARD_CATEGORIES) { cat ->
          TacticalFilterChip(
            selected = category == cat,
            onClick = {
              category = cat
              if (cat == "SOS") helpNeeded = true
              if (cat == "STOLEN") stolenAlert = true
            },
            label = cat.replace('_', ' '),
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Headline") },
        singleLine = true,
        shape = chrome.smallShape,
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("composer_title_input"),
      )
      OutlinedTextField(
        value = body,
        onValueChange = { body = it },
        label = { Text("Live Post Body (supports #hashtags)") },
        minLines = 3,
        shape = chrome.smallShape,
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("composer_body_input"),
      )

      Text("Quick #Hashtags", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(hashtagSuggestions) { tag ->
          TacticalFilterChip(
            selected = body.contains(tag, ignoreCase = true),
            onClick = {
              if (!body.contains(tag, ignoreCase = true)) {
                body = if (body.isBlank()) tag else "${body.trimEnd()} $tag"
              }
            },
            label = tag,
          )
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(listOf("Tactical", "Hype", "Concise", "Technical")) { tone ->
          TacticalFilterChip(selected = aiTone == tone, onClick = { aiTone = tone }, label = "Tone: $tone")
        }
      }

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TacticalOutlinedButton(
          onClick = {
            if (body.isNotBlank()) {
              socialVm.polishPostDraft(body, "$aiTone PEV Rider", aiModelId) { body = it }
            }
          },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("AI Polish", maxLines = 1, softWrap = false)
        }
        TacticalOutlinedButton(
          onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            if (isVideoSelected) Icons.Default.Videocam else Icons.Default.PhotoLibrary,
            null,
            Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            if (mediaUri != null || bitmap != null) "Swap Media" else "Photo / Video",
            maxLines = 1,
            softWrap = false,
          )
        }
      }

      TacticalOutlinedButton(
        onClick = {
          socialVm.clearArtGenError()
          showAiArtStudio = !showAiArtStudio
        },
        modifier = Modifier.fillMaxWidth().testTag("composer_ai_art_studio_toggle"),
      ) {
        Icon(Icons.Default.Brush, null, Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(
          if (showAiArtStudio) "Hide AI Art Cover Studio" else "AI Art Cover Studio (Generate Post Card)",
          maxLines = 1,
          softWrap = false,
        )
      }

      AnimatedVisibility(visible = showAiArtStudio) {
        TacticalCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              "GEMINI AI POST CARD ARTWORK",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Black,
              color = MaterialTheme.colorScheme.primary,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(listOf("Neon Cyber", "Photoreal Trail", "Vintage Poster", "Tech Blueprint", "Comic Art")) { style ->
                TacticalFilterChip(
                  selected = aiArtStyle == style,
                  onClick = { aiArtStyle = style },
                  label = style,
                )
              }
            }
            OutlinedTextField(
              value = aiArtPrompt,
              onValueChange = { aiArtPrompt = it },
              label = { Text("Art Scene Prompt (optional — auto-uses post title)") },
              placeholder = { Text("72V custom electric trail rig at sunset on gravel ridge...") },
              singleLine = false,
              maxLines = 3,
              shape = chrome.smallShape,
              colors = tacticalOutlinedTextFieldColors(),
              modifier = Modifier.fillMaxWidth().testTag("composer_ai_art_prompt"),
            )
            if (artGenBusy) {
              LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
              Text(
                "Painting custom $aiArtStyle post artwork...",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            if (artGenError.isNotBlank()) {
              Text(
                text = artGenError,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
              )
            }
            TacticalButton(
              onClick = {
                socialVm.generatePostArtwork(
                  title = title,
                  body = body,
                  category = category,
                  stylePreset = aiArtStyle,
                  customPrompt = aiArtPrompt,
                ) { generatedBmp ->
                  bitmap = generatedBmp
                  mediaUri = null
                  isVideoSelected = false
                  aiArtAttached = true
                }
              },
              enabled = !artGenBusy,
              modifier = Modifier.fillMaxWidth().testTag("composer_generate_ai_art_button"),
            ) {
              Icon(Icons.Default.AutoAwesome, null, Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (aiArtAttached && bitmap != null) "Regenerate AI Cover Art" else "Generate AI Cover Art")
            }
          }
        }
      }

      uploadProgress?.let { progress ->
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            if (isVideoSelected) "Transcoding 720p H.264 & Uploading (${(progress * 100).toInt()}%)..."
            else "Optimizing WebP & Uploading to Cloud Storage...",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          LinearProgressIndicator(
            progress = { progress.coerceIn(0.05f, 1f) },
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      if (bitmap != null || mediaUri != null) {
        Box(
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(chrome.smallShape)
              .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), chrome.smallShape),
        ) {
          if (bitmap != null) {
            Image(
              bitmap = bitmap!!.asImageBitmap(),
              contentDescription = if (isVideoSelected) "Attached video frame preview" else "Attached photo preview",
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(130.dp),
            )
          } else {
            Box(
              modifier = Modifier.fillMaxWidth().height(90.dp).background(MaterialTheme.colorScheme.surfaceVariant),
              contentAlignment = Alignment.Center,
            ) {
              Text("Video Clip Ready (720p H.264 Compress)", style = MaterialTheme.typography.labelMedium)
            }
          }
          if (isVideoSelected) {
            Surface(
              color = Color.Black.copy(alpha = 0.72f),
              shape = chrome.smallShape,
              modifier = Modifier.align(Alignment.BottomStart).padding(6.dp),
            ) {
              Text(
                "720p H.264 • Max 60s",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
          IconButton(
            onClick = {
              bitmap = null
              mediaUri = null
              isVideoSelected = false
            },
            modifier =
              Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(34.dp)
                .clip(chrome.smallShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)),
          ) {
            Icon(Icons.Default.Close, contentDescription = "Remove Media", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
          }
        }
      }

      if (category == "MARKETPLACE" || category == "CHARGERS" || category == "EVENTS" || category == "GROUP_RIDES" || category == "STOLEN") {
        if (category == "MARKETPLACE") {
          OutlinedTextField(
            value = priceStr,
            onValueChange = { priceStr = it },
            label = { Text("Asking Price (USD)") },
            singleLine = true,
            shape = chrome.smallShape,
            colors = tacticalOutlinedTextFieldColors(),
            modifier = Modifier.fillMaxWidth(),
          )
        }
        OutlinedTextField(
          value = location,
          onValueChange = { location = it },
          label = { Text("Sector / City / Meetup Spot") },
          singleLine = true,
          shape = chrome.smallShape,
          colors = tacticalOutlinedTextFieldColors(),
          modifier = Modifier.fillMaxWidth(),
        )
      }

      OutlinedTextField(
        value = pollQ,
        onValueChange = { pollQ = it },
        label = { Text("Optional Live Poll Question") },
        singleLine = true,
        shape = chrome.smallShape,
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      if (pollQ.isNotBlank()) {
        OutlinedTextField(value = pollOpt1, onValueChange = { pollOpt1 = it }, label = { Text("Poll Option 1") }, singleLine = true, shape = chrome.smallShape, colors = tacticalOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = pollOpt2, onValueChange = { pollOpt2 = it }, label = { Text("Poll Option 2") }, singleLine = true, shape = chrome.smallShape, colors = tacticalOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = pollOpt3, onValueChange = { pollOpt3 = it }, label = { Text("Poll Option 3 (Optional)") }, singleLine = true, shape = chrome.smallShape, colors = tacticalOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = pollOpt4, onValueChange = { pollOpt4 = it }, label = { Text("Poll Option 4 (Optional)") }, singleLine = true, shape = chrome.smallShape, colors = tacticalOutlinedTextFieldColors(), modifier = Modifier.fillMaxWidth())
      }

      TacticalCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = attachTelemetry, onCheckedChange = { attachTelemetry = it })
          Column(Modifier.weight(1f)) {
            Text("Attach Live Telemetry Snapshot", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            if (attachTelemetry && telemetrySummary.isNotBlank()) {
              Text(telemetrySummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
          }
        }
      }

      LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        item { TacticalFilterChip(selected = helpNeeded, onClick = { helpNeeded = !helpNeeded }, label = "SOS Help") }
        item { TacticalFilterChip(selected = speedTrap, onClick = { speedTrap = !speedTrap }, label = "Road Alert") }
        item { TacticalFilterChip(selected = stolenAlert, onClick = { stolenAlert = !stolenAlert }, label = "Stolen BOLO") }
      }
    }
  }
}

@Composable
fun EditPostDialog(
  post: BoardPost,
  onDismiss: () -> Unit,
  onSave: (title: String, body: String) -> Unit,
) {
  val chrome = LocalTacticalChrome.current
  var title by remember(post.id) { mutableStateOf(post.title) }
  var body by remember(post.id) { mutableStateOf(post.body) }
  TacticalDialog(
    onDismissRequest = onDismiss,
    title = "Edit Live Transmission",
    subtitle = post.category.replace('_', ' '),
    icon = Icons.Default.Edit,
    confirmButton = {
      TacticalButton(onClick = { onSave(title, body) }, enabled = title.isNotBlank() || body.isNotBlank()) {
        Text("Save Live", maxLines = 1, softWrap = false)
      }
    },
    dismissButton = {
      TacticalOutlinedButton(onClick = onDismiss) {
        Text("Cancel", maxLines = 1, softWrap = false)
      }
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Headline") },
        singleLine = true,
        shape = chrome.smallShape,
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = body,
        onValueChange = { body = it },
        label = { Text("Message Body") },
        minLines = 3,
        shape = chrome.smallShape,
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
    }
  }
}

@Composable
fun PevSlangDecoderDialog(onDismiss: () -> Unit) {
  val chrome = LocalTacticalChrome.current
  var filter by remember { mutableStateOf("") }
  val glossary = remember {
    listOf(
      "Voltage Sag" to "Temporary drop in battery pack voltage under heavy throttle load.",
      "LVC (Low Voltage Cutoff)" to "BMS or controller safety shutdown voltage to protect lithium cells.",
      "VESC" to "Open-source programmable brushless ESC with custom phase/battery amp limits.",
      "Phase Amps vs Battery Amps" to "Phase amps drive low-end motor torque; battery amps determine BMS draw & top speed.",
      "Field Weakening" to "Injecting negative D-axis current to push RPM beyond nominal voltage ceiling (adds heat).",
      "PMT Tires" to "High-grip Italian racing slick/semi-slick rubber tires for performance scooters.",
      "Cutout" to "Loss of self-balancing torque on an EUC/Onewheel when exceeding ~85-90% PWM duty cycle.",
      "Bead Seating" to "High-pressure blast to seat tubeless tire beads evenly against the rim lip.",
      "PWM / Headroom" to "Percentage of available motor voltage being used on an EUC; riding >85% risks cutout.",
      "Smart BMS" to "Battery Management System with per-cell voltage balancing, temp sensors, and Bluetooth/UART telemetry.",
      "Statorade" to "Ferrofluid injected inside a direct-drive hub motor to conduct heat from stator windings to the outer shell.",
      "QS8 / XT90-S" to "Anti-spark high-current DC battery plugs preventing arc damage on 60V–134V packs.",
      "20S / 24S / 32S" to "Number of lithium cells wired in series (20S = 72V nominal / 84V full; 24S = 88.8V / 100.8V full).",
      "C-Rate" to "Charge or discharge current divided by pack Ah capacity (e.g., 50A draw on a 25Ah pack = 2C).",
      "Tiltback / Pushback" to "Self-balancing safety warning where an EUC or Onewheel raises the nose to slow you down.",
      "Split Rim" to "Two-piece bolted wheel hub allowing fast tire/tube swaps without prying stiff sidewalls.",
    )
  }
  val shown =
    glossary.filter { (t, d) ->
      filter.isBlank() || t.contains(filter, true) || d.contains(filter, true)
    }
  TacticalDialog(
    onDismissRequest = onDismiss,
    title = "PEV Slang & Tech Decoder",
    subtitle = "${shown.size} field terms loaded",
    icon = Icons.Default.MenuBook,
    badgeText = "${shown.size}",
    confirmButton = {
      TacticalButton(onClick = onDismiss) {
        Text("Close", maxLines = 1, softWrap = false)
      }
    },
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      OutlinedTextField(
        value = filter,
        onValueChange = { filter = it },
        label = { Text("Search PEV terms (e.g. VESC, PWM, LVC)") },
        singleLine = true,
        shape = chrome.smallShape,
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth(),
      )
      LazyColumn(modifier = Modifier.height(310.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(shown) { (term, def) ->
          TacticalCard {
            Text(term, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(def, style = MaterialTheme.typography.bodySmall)
          }
        }
      }
    }
  }
}

