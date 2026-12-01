package com.example.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.YouTubeVideoItem
import com.example.ui.components.TacticalButton
import com.example.ui.components.TacticalCard
import com.example.ui.components.TacticalOutlinedButton
import com.example.ui.components.tacticalOutlinedTextFieldColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelQueueManagerSheet(
  queue: List<YouTubeVideoItem>,
  activeVideoId: String?,
  onDismiss: () -> Unit,
  onPlayTrack: (YouTubeVideoItem) -> Unit,
  onMoveItem: (fromIdx: Int, toIdx: Int) -> Unit,
  onRemoveItem: (videoId: String) -> Unit,
  onShuffleQueue: () -> Unit,
  onClearQueue: () -> Unit,
) {
  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(Modifier.weight(1f)) {
          Text(
            "ACTIVE PLAYBACK QUEUE (${queue.size})",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            "Reorder upcoming Trail TV episodes & mixes or launch instant shuffle.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp).testTag("close_queue_manager_btn"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close Queue Manager")
        }
      }

      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TacticalOutlinedButton(
          onClick = onShuffleQueue,
          enabled = queue.size > 1,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.weight(1f).testTag("queue_manager_shuffle_btn"),
        ) {
          Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Shuffle All", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
        TacticalOutlinedButton(
          onClick = onClearQueue,
          enabled = queue.size > 1,
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
          modifier = Modifier.weight(1f).testTag("queue_manager_clear_btn"),
        ) {
          Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Trim Queue", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
      }

      LazyColumn(
        modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp, max = 380.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (queue.isEmpty()) {
          item {
            TacticalCard {
              Text(
                "Queue is empty. Play or tap + Queue Next on any video in the Channel feed.",
                style = MaterialTheme.typography.bodySmall,
              )
            }
          }
        }
        itemsIndexed(queue, key = { idx, item -> "${idx}_${item.videoId}" }) { idx, track ->
          val isCurrent = track.videoId == activeVideoId
          Surface(
            color =
              if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
              else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              IconButton(
                onClick = { onPlayTrack(track) },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(
                  Icons.Default.PlayArrow,
                  contentDescription = "Play ${track.title}",
                  tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
              }
              Column(Modifier.weight(1f).padding(end = 4.dp)) {
                Text(
                  text = if (isCurrent) "NOW PLAYING • ${track.title}" else "${idx + 1}. ${track.title}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = if (isCurrent) FontWeight.Black else FontWeight.SemiBold,
                  color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  "${track.channelTitle} • ${track.durationLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = { onMoveItem(idx, idx - 1) },
                enabled = idx > 0,
                modifier = Modifier.size(48.dp).testTag("queue_move_up_${track.videoId}"),
              ) {
                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Move Up")
              }
              IconButton(
                onClick = { onMoveItem(idx, idx + 1) },
                enabled = idx < queue.lastIndex,
                modifier = Modifier.size(48.dp).testTag("queue_move_down_${track.videoId}"),
              ) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Move Down")
              }
              if (!isCurrent) {
                IconButton(
                  onClick = { onRemoveItem(track.videoId) },
                  modifier = Modifier.size(48.dp).testTag("queue_remove_${track.videoId}"),
                ) {
                  Icon(Icons.Default.Close, contentDescription = "Remove from Queue")
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(6.dp))
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelAiTakeawaysSheet(
  video: YouTubeVideoItem,
  takeawaysText: String,
  isGenerating: Boolean,
  qaAnswer: String,
  qaBusy: Boolean,
  onDismiss: () -> Unit,
  onGenerateTakeaways: () -> Unit,
  onAskQuestion: (String) -> Unit,
  onSaveToVault: (notes: String) -> Unit,
  onShareToPorchTalk: (notes: String) -> Unit,
) {
  val ctx = LocalContext.current
  val clipboard = LocalClipboardManager.current
  var customQuestion by remember(video.videoId) { mutableStateOf("") }

  LaunchedEffect(video.videoId, takeawaysText, isGenerating) {
    if (takeawaysText.isBlank() && !isGenerating) {
      onGenerateTakeaways()
    }
  }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 16.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text(
            "AI VIDEO TAKEAWAYS & CHAPTERS",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.size(48.dp).testTag("close_video_takeaways_btn"),
        ) {
          Icon(Icons.Default.Close, contentDescription = "Close Takeaways")
        }
      }

      Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AsyncImage(
          model = video.thumbnailUrl,
          contentDescription = video.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(92.dp, 54.dp).clip(RoundedCornerShape(8.dp)),
        )
        Column(Modifier.weight(1f)) {
          Text(video.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
          Text(
            "${video.channelTitle} • ${video.durationLabel}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      TacticalCard(highlight = true) {
        Row(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            "GEMINI CHAPTERS & TECH SUMMARY",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
          )
          TextButton(
            onClick = onGenerateTakeaways,
            enabled = !isGenerating,
          ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Refresh", style = MaterialTheme.typography.labelSmall)
          }
        }
        if (isGenerating) {
          Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.5.dp)
            Text("Analyzing video highlights & PEV specs...", style = MaterialTheme.typography.bodySmall)
          }
        } else if (takeawaysText.isNotBlank()) {
          Text(takeawaysText, style = MaterialTheme.typography.bodyMedium)
        } else {
          Text("Tap Refresh to summarize this video.", style = MaterialTheme.typography.bodySmall)
        }
      }

      Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        TacticalOutlinedButton(
          onClick = {
            val content = takeawaysText.ifBlank { qaAnswer }.ifBlank { video.title }
            clipboard.setText(AnnotatedString(content))
            Toast.makeText(ctx, "Copied video takeaways", Toast.LENGTH_SHORT).show()
          },
          enabled = takeawaysText.isNotBlank() || qaAnswer.isNotBlank(),
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("Copy", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
        TacticalOutlinedButton(
          onClick = {
            onSaveToVault(takeawaysText.ifBlank { "Saved from Channel AI" })
            Toast.makeText(ctx, "Saved takeaways to Vault", Toast.LENGTH_SHORT).show()
          },
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
          modifier = Modifier.weight(1.1f).testTag("takeaways_save_vault_btn"),
        ) {
          Icon(Icons.Default.Bookmark, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("Save Vault", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
        TacticalButton(
          onClick = { onShareToPorchTalk(takeawaysText.take(600)) },
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
          modifier = Modifier.weight(1.2f).testTag("takeaways_share_porch_btn"),
        ) {
          Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
          Spacer(Modifier.width(4.dp))
          Text("Post Porch", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
        }
      }

      OutlinedTextField(
        value = customQuestion,
        onValueChange = { customQuestion = it },
        label = { Text("Ask a follow-up about parts, voltage, or mods...") },
        colors = tacticalOutlinedTextFieldColors(),
        modifier = Modifier.fillMaxWidth().testTag("takeaways_followup_input"),
      )
      TacticalButton(
        onClick = {
          val q = customQuestion.trim()
          if (q.isNotBlank()) {
            onAskQuestion(q)
          }
        },
        enabled = customQuestion.isNotBlank() && !qaBusy,
        modifier = Modifier.fillMaxWidth().testTag("takeaways_ask_followup_btn"),
      ) {
        if (qaBusy) {
          CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
        } else {
          Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Ask Gemini About This Video")
        }
      }
      if (qaAnswer.isNotBlank()) {
        TacticalCard {
          Text("AI FOLLOW-UP ANSWER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, fontWeight = FontWeight.Bold)
          Spacer(Modifier.height(4.dp))
          Text(qaAnswer, style = MaterialTheme.typography.bodyMedium)
        }
      }
      Spacer(Modifier.height(10.dp))
    }
  }
}
