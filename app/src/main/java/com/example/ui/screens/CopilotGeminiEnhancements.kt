package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TravelExplore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CopilotMessageEntity
import com.example.data.CopilotSessionEntity
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalFilterChip
import com.example.ui.components.tacticalOutlinedTextFieldColors
import com.example.ui.theme.LocalTacticalChrome

private data class CopilotGeminiModeOption(
  val key: String,
  val label: String,
  val hint: String,
)

private val GEMINI_MODES =
  listOf(
    CopilotGeminiModeOption("CHAT", "Chat", "Fast live Co-Pilot conversation"),
    CopilotGeminiModeOption("DEEP_RESEARCH", "Deep Research", "Web-grounded multi-section report"),
    CopilotGeminiModeOption("CANVAS", "Canvas", "Editable Markdown plan & checklist"),
    CopilotGeminiModeOption("IMAGE_GEN", "Image Gen", "Create custom trail & PEV art"),
    CopilotGeminiModeOption("GUIDED_LEARN", "Guided Learn", "Step-by-step interactive tutor"),
  )

@Composable
fun CopilotGeminiModeBar(
  activeMode: String,
  recentSessions: List<CopilotSessionEntity>,
  activeSessionId: String,
  onSelectMode: (String) -> Unit,
  onSelectSession: (String) -> Unit,
  onOpenFullHistory: () -> Unit,
) {
  LazyRow(
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    items(GEMINI_MODES, key = { it.key }) { mode ->
      val icon =
        when (mode.key) {
          "DEEP_RESEARCH" -> Icons.Default.TravelExplore
          "CANVAS" -> Icons.Default.Article
          "IMAGE_GEN" -> Icons.Default.Brush
          "GUIDED_LEARN" -> Icons.Default.School
          else -> Icons.Default.AutoAwesome
        }
      TacticalFilterChip(
        selected = activeMode == mode.key,
        onClick = { onSelectMode(mode.key) },
        leadingIcon = icon,
        label = mode.label,
        modifier = Modifier.testTag("copilot_mode_${mode.key.lowercase()}"),
      )
    }
    if (recentSessions.isNotEmpty()) {
      items(recentSessions.take(4), key = { "quick_sess_${it.id}" }) { s ->
        AssistChip(
          onClick = { onSelectSession(s.id) },
          leadingIcon = {
            Icon(
              if (s.pinned) Icons.Default.PushPin else Icons.Default.History,
              contentDescription = s.title,
              tint = if (s.id == activeSessionId) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
          },
          label = {
            Text(
              text = s.title.take(18),
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
              style = MaterialTheme.typography.labelSmall,
            )
          },
          modifier = Modifier.testTag("copilot_quick_thread_${s.id}"),
        )
      }
      item(key = "quick_all_history") {
        AssistChip(
          onClick = onOpenFullHistory,
          label = { Text("All (${recentSessions.size})", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
        )
      }
    }
  }
}

@Composable
fun CopilotGeneratedArtBanner(
  bitmap: Bitmap,
  onPublishToBoard: (Bitmap) -> Unit,
  onClear: () -> Unit,
) {
  TacticalCard(highlight = true, modifier = Modifier.fillMaxWidth().testTag("copilot_generated_art_card")) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Text("GEMINI IMAGE STUDIO RESULT", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
      IconButton(onClick = onClear, modifier = Modifier.size(48.dp)) {
        Icon(Icons.Default.Close, contentDescription = "Dismiss Generated Image", modifier = Modifier.size(18.dp))
      }
    }
    Spacer(Modifier.height(6.dp))
    Image(
      bitmap = bitmap.asImageBitmap(),
      contentDescription = "Generated Gemini Studio Artwork",
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)),
    )
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      TacticalButton(
        onClick = { onPublishToBoard(bitmap) },
        modifier = Modifier.weight(1f).testTag("copilot_art_publish_board"),
      ) {
        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Share to Porch Talk", maxLines = 1, softWrap = false)
      }
      OutlinedButton(onClick = onClear, modifier = Modifier.weight(1f)) {
        Text("Clear Preview", maxLines = 1, softWrap = false)
      }
    }
  }
}

@Composable
fun CopilotFollowUpChipsRow(
  followUps: List<String>,
  latestAssistantText: String?,
  onAskFollowUp: (String) -> Unit,
  onOpenCanvas: (String) -> Unit,
) {
  if (followUps.isEmpty() && latestAssistantText.isNullOrBlank()) return
  LazyRow(
    contentPadding = PaddingValues(horizontal = 2.dp),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    if (!latestAssistantText.isNullOrBlank() && latestAssistantText.length > 140) {
      item(key = "open_canvas_chip") {
        AssistChip(
          onClick = { onOpenCanvas(latestAssistantText) },
          leadingIcon = { Icon(Icons.Default.Article, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp)) },
          label = { Text("Open Canvas Doc", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
          modifier = Modifier.testTag("copilot_open_canvas_chip"),
        )
      }
    }
    items(followUps, key = { it }) { q ->
      AssistChip(
        onClick = { onAskFollowUp(q) },
        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp)) },
        label = { Text(q.take(44), style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis) },
        modifier = Modifier.testTag("copilot_followup_${q.hashCode()}"),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopilotFullHistorySheet(
  sessions: List<CopilotSessionEntity>,
  activeSessionId: String,
  searchHits: List<CopilotMessageEntity>,
  canExport: Boolean,
  onSearchQueryChanged: (String) -> Unit,
  onSelectSession: (String) -> Unit,
  onRenameSession: (String, String) -> Unit,
  onTogglePin: (String, Boolean) -> Unit,
  onDeleteSession: (String) -> Unit,
  onNewChat: () -> Unit,
  onExportMarkdown: () -> String,
  onDismiss: () -> Unit,
) {
  val ctx = LocalContext.current
  val chrome = LocalTacticalChrome.current
  var query by remember { mutableStateOf("") }
  var renamingTarget by remember { mutableStateOf<CopilotSessionEntity?>(null) }
  var renameDraft by remember { mutableStateOf("") }

  val filteredSessions =
    remember(sessions, query) {
      sessions.filter { s ->
        query.isBlank() || s.title.contains(query, true) || s.persona.contains(query, true)
      }
    }
  val pinnedSessions = remember(filteredSessions) { filteredSessions.filter { it.pinned } }
  val recentSessions = remember(filteredSessions) { filteredSessions.filterNot { it.pinned } }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("CO-PILOT HISTORY (${sessions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
          if (canExport) {
            IconButton(
              onClick = {
                val md = onExportMarkdown()
                val intent =
                  Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Rural ERides GO Co-Pilot Transcript")
                    putExtra(Intent.EXTRA_TEXT, md)
                  }
                runCatching { ctx.startActivity(Intent.createChooser(intent, "Export Markdown Transcript")) }
              },
              modifier = Modifier.testTag("export_copilot_chat_button"),
            ) {
              Icon(Icons.Default.Share, contentDescription = "Export Active Chat", tint = MaterialTheme.colorScheme.secondary)
            }
          }
          TacticalButton(
            onClick = {
              onNewChat()
              onDismiss()
            },
            modifier = Modifier.testTag("new_copilot_session_button"),
          ) {
            Icon(Icons.Default.AddComment, null, Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("New Chat")
          }
        }
      }

      OutlinedTextField(
        value = query,
        onValueChange = {
          query = it
          onSearchQueryChanged(it)
        },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = {
              query = ""
              onSearchQueryChanged("")
            }) { Icon(Icons.Default.Close, contentDescription = "Clear Search") }
          }
        },
        placeholder = { Text("Search threads & past messages...") },
        singleLine = true,
        colors = tacticalOutlinedTextFieldColors(),
        shape = chrome.buttonShape,
        modifier = Modifier.fillMaxWidth().testTag("copilot_sessions_search_input"),
      )

      LazyColumn(modifier = Modifier.heightIn(min = 160.dp, max = 380.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (query.isNotBlank() && searchHits.isNotEmpty()) {
          item(key = "msg_hits_header") {
            Text("MATCHING MESSAGES (${searchHits.size})", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
          }
          items(searchHits.take(8), key = { "hit_${it.id}" }) { hit ->
            Surface(
              onClick = {
                onSelectSession(hit.sessionId)
                onDismiss()
              },
              color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("${if (hit.isUser) "Pilot" else hit.persona} • Match", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(hit.text, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }

        if (pinnedSessions.isNotEmpty()) {
          item(key = "pinned_header") {
            Text("PINNED THREADS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
          }
          items(pinnedSessions, key = { "pin_${it.id}" }) { s ->
            SessionHistoryRowCard(
              session = s,
              isActive = s.id == activeSessionId,
              onSelect = {
                onSelectSession(s.id)
                onDismiss()
              },
              onTogglePin = { onTogglePin(s.id, s.pinned) },
              onRequestRename = {
                renamingTarget = s
                renameDraft = s.title
              },
              onDelete = { onDeleteSession(s.id) },
            )
          }
        }

        if (recentSessions.isNotEmpty()) {
          item(key = "recent_header") {
            Text("RECENT CONVERSATIONS", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
          items(recentSessions, key = { it.id }) { s ->
            SessionHistoryRowCard(
              session = s,
              isActive = s.id == activeSessionId,
              onSelect = {
                onSelectSession(s.id)
                onDismiss()
              },
              onTogglePin = { onTogglePin(s.id, s.pinned) },
              onRequestRename = {
                renamingTarget = s
                renameDraft = s.title
              },
              onDelete = { onDeleteSession(s.id) },
            )
          }
        }
      }
    }
  }

  renamingTarget?.let { target ->
    AlertDialog(
      onDismissRequest = { renamingTarget = null },
      title = { Text("Rename Conversation") },
      text = {
        OutlinedTextField(
          value = renameDraft,
          onValueChange = { renameDraft = it },
          label = { Text("Thread Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("copilot_rename_thread_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (renameDraft.isNotBlank()) {
              onRenameSession(target.id, renameDraft)
            }
            renamingTarget = null
          },
          modifier = Modifier.testTag("copilot_rename_thread_confirm"),
        ) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { renamingTarget = null }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun SessionHistoryRowCard(
  session: CopilotSessionEntity,
  isActive: Boolean,
  onSelect: () -> Unit,
  onTogglePin: () -> Unit,
  onRequestRename: () -> Unit,
  onDelete: () -> Unit,
) {
  TacticalCard(highlight = isActive, onClick = onSelect) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
      Column(Modifier.weight(1f)) {
        Text(session.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text("${session.persona} • ${session.modeTag}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onTogglePin, modifier = Modifier.size(48.dp)) {
          Icon(
            Icons.Default.PushPin,
            contentDescription = if (session.pinned) "Unpin Thread" else "Pin Thread",
            tint = if (session.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onRequestRename, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.Edit, contentDescription = "Rename Thread", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Default.Delete, contentDescription = "Delete Thread", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopilotCanvasSheet(
  initialContent: String,
  personaName: String,
  onPublishToBoard: (title: String, body: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val ctx = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val chrome = LocalTacticalChrome.current
  var draftText by remember(initialContent) { mutableStateOf(initialContent) }
  var docTitle by remember(initialContent) {
    mutableStateOf(
      initialContent.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty().removePrefix("#").trim().take(80).ifBlank { "Co-Pilot Field Document" },
    )
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      Modifier.fillMaxWidth().navigationBarsPadding().imePadding().padding(16.dp).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
          Text("CO-PILOT CANVAS WORKBENCH", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
          Text("Edit, copy, or publish notes straight from $personaName", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close Canvas") }
      }
      OutlinedTextField(
        value = docTitle,
        onValueChange = { docTitle = it },
        label = { Text("Document Title") },
        singleLine = true,
        colors = tacticalOutlinedTextFieldColors(),
        shape = chrome.smallShape,
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = draftText,
        onValueChange = { draftText = it },
        label = { Text("Editable Markdown Document") },
        minLines = 8,
        maxLines = 16,
        colors = tacticalOutlinedTextFieldColors(),
        shape = chrome.smallShape,
        modifier = Modifier.fillMaxWidth().testTag("copilot_canvas_editor_input"),
      )
      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
          onClick = {
            clipboard.setText(AnnotatedString("# $docTitle\n\n$draftText"))
            Toast.makeText(ctx, "Canvas Markdown copied", Toast.LENGTH_SHORT).show()
          },
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Copy", maxLines = 1, softWrap = false)
        }
        TacticalButton(
          onClick = {
            onPublishToBoard(docTitle, draftText)
            onDismiss()
          },
          modifier = Modifier.weight(1.4f).testTag("copilot_canvas_publish_board"),
        ) {
          Icon(Icons.Default.Send, null, Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Publish to Porch Talk", maxLines = 1, softWrap = false)
        }
      }
    }
  }
}
