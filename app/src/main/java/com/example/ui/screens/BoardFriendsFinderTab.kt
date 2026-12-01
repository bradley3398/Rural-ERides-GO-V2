package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.MasterSettings
import com.example.data.PilotAuthenticityGuard
import com.example.data.PublicPilotProfile
import com.example.data.RiderMatchEngine
import com.example.ui.components.PilotAvatarThumb
import com.example.ui.components.TacticalCard
import com.example.ui.components.distUnitLabel
import com.example.ui.components.formatDistValue

/**
 * Live Boards Friends List & Rider Finder backed 100% by real Firestore user_profiles
 * and users/{uid}/following. Allows searching inside your friends list, discovering new
 * real riders by callsign/rig/terrain, and 1-tap DM, Audio/Video Call, Follow, or Block.
 */
@Composable
fun BoardFriendsFinderTab(
  pilots: List<PublicPilotProfile>,
  followedPilotIds: Set<String>,
  mutedPeerIds: Set<String>,
  myUid: String,
  myCallsign: String,
  cloudSyncReady: Boolean,
  settings: MasterSettings,
  bottomPad: Dp = 96.dp,
  onToggleFollow: (PublicPilotProfile) -> Unit,
  onToggleMute: (PublicPilotProfile) -> Unit,
  onOpenDm: (PublicPilotProfile) -> Unit,
  onStartAudioCall: (PublicPilotProfile) -> Unit,
  onStartVideoCall: (PublicPilotProfile) -> Unit,
  onInspectPilot: (PublicPilotProfile) -> Unit,
  onInviteFriends: () -> Unit,
) {
  var query by remember { mutableStateOf("") }
  var filterMode by remember { mutableStateOf("MY_FRIENDS") } // MY_FRIENDS | ONLINE | DISCOVER | BEST_MATCH | VERIFIED

  val realPilots =
    remember(pilots, myUid, mutedPeerIds) {
      pilots
        .filter { p ->
          p.userId.isNotBlank() &&
            p.userId != myUid &&
            !mutedPeerIds.contains(p.userId) &&
            PilotAuthenticityGuard.isDisplayablePilotProfile(
              p = p,
              currentUid = myUid.takeIf { it.isNotBlank() },
            )
        }
        .distinctBy { it.userId }
    }

  val myFriends = remember(realPilots, followedPilotIds) {
    realPilots
      .filter { followedPilotIds.contains(it.userId) }
      .sortedWith(compareByDescending<PublicPilotProfile> { it.isLiveOnline() }.thenByDescending { it.xpPoints })
  }

  var autoSwitchedDiscover by remember { mutableStateOf(false) }
  LaunchedEffect(myFriends.size, realPilots.size) {
    if (!autoSwitchedDiscover && myFriends.isEmpty() && realPilots.isNotEmpty()) {
      filterMode = "DISCOVER"
      autoSwitchedDiscover = true
    } else if (myFriends.isNotEmpty()) {
      autoSwitchedDiscover = true
    }
  }

  val onlineCount = remember(realPilots) { realPilots.count { it.isLiveOnline() } }

  val visibleList =
    remember(realPilots, followedPilotIds, filterMode, query, settings) {
      val base = when (filterMode) {
        "MY_FRIENDS" -> realPilots.filter { followedPilotIds.contains(it.userId) }
        "ONLINE" -> realPilots.filter { it.isLiveOnline() }
        "BEST_MATCH" -> realPilots.filter { RiderMatchEngine.scorePilotMatch(settings, it).scorePct >= 70 }
        "VERIFIED" -> realPilots.filter { it.verified || it.trustScore >= 75 }
        else -> realPilots
      }
      val q = query.trim()
      val matched = if (q.isBlank()) base else base.filter { p ->
        p.callsign.contains(q, ignoreCase = true) ||
          p.vehicleSummary.contains(q, ignoreCase = true) ||
          p.rankBadge.contains(q, ignoreCase = true)
      }
      matched.sortedWith(
        compareByDescending<PublicPilotProfile> { followedPilotIds.contains(it.userId) }
          .thenByDescending { it.isLiveOnline() }
          .thenByDescending { RiderMatchEngine.scorePilotMatch(settings, it).scorePct }
      )
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("board_friends_finder_list"),
    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = bottomPad),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    // HEADER & LIVE FRIENDS SUMMARY
    item(key = "friends_header") {
      TacticalCard(highlight = true) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(Modifier.weight(1f)) {
            Text(
              "FRIENDS LIST & RIDER FINDER",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Black,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              "${myFriends.size} Friends • $onlineCount Online Now • ${realPilots.size} Verified Riders",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Button(
            onClick = onInviteFriends,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("friends_invite_btn"),
          ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("Invite", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          trailingIcon = {
            if (query.isNotBlank()) {
              IconButton(onClick = { query = "" }) {
                Icon(Icons.Default.Close, contentDescription = "Clear friend search")
              }
            }
          },
          placeholder = { Text("Find friends by callsign, bike/rig, rank, or town...") },
          singleLine = true,
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("board_friends_search_input"),
        )

        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          val tabs = listOf(
            Triple("MY_FRIENDS", "My Friends (${myFriends.size})", "friends_filter_mine"),
            Triple("DISCOVER", "All Riders (${realPilots.size})", "friends_filter_all"),
            Triple("ONLINE", "Online ($onlineCount)", "friends_filter_online"),
            Triple("BEST_MATCH", "Best Match", "friends_filter_match"),
            Triple("VERIFIED", "Verified", "friends_filter_verified"),
          )
          items(tabs) { (key, label, tag) ->
            FilterChip(
              selected = filterMode == key,
              onClick = { filterMode = key },
              label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false) },
              modifier = Modifier.heightIn(min = 44.dp).testTag(tag),
            )
          }
        }
      }
    }

    // EMPTY STATE WITH DIRECT ACTION TO DISCOVER ALL RIDERS OR INVITE
    if (visibleList.isEmpty()) {
      item(key = "friends_empty") {
        TacticalCard {
          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              when {
                query.isNotBlank() -> "No riders matched \"$query\" in this filter."
                filterMode == "MY_FRIENDS" -> "Your Friends List is empty right now."
                filterMode == "ONLINE" -> "No other riders are broadcasting online right this second."
                else -> "No other signed-in riders found yet."
              },
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              if (filterMode == "MY_FRIENDS" && realPilots.isNotEmpty())
                "Switch to All Riders to search ${realPilots.size} real pilots and add them to your Friends List, or share your callsign @$myCallsign to invite riding buddies."
              else
                "Share your live callsign @$myCallsign so local PEV riders can connect on Porch Talk, DMs, and Volt County Online.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              if (filterMode != "DISCOVER" && realPilots.isNotEmpty()) {
                Button(
                  onClick = { filterMode = "DISCOVER"; query = "" },
                  modifier = Modifier.heightIn(min = 48.dp),
                ) { Text("Browse All Riders (${realPilots.size})") }
              }
              OutlinedButton(
                onClick = onInviteFriends,
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Icon(Icons.Default.Share, null, Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Share Invite")
              }
            }
          }
        }
      }
    }

    // REAL LIVE FRIEND / RIDER CARDS
    items(visibleList, key = { it.userId }) { pilot ->
      val isFriend = followedPilotIds.contains(pilot.userId)
      val isOnline = pilot.isLiveOnline()
      val matchScore = remember(pilot, settings) { RiderMatchEngine.scorePilotMatch(settings, pilot) }
      val rigSpec = remember(pilot.vehicleSummary) { RiderMatchEngine.decodeRigMatchSpec(pilot.vehicleSummary) }
      val distStr = "${"%.1f".format(formatDistValue(pilot.totalKm, settings.distanceUnit))} ${distUnitLabel(settings.distanceUnit)}"

      TacticalCard(
        highlight = isFriend,
        onClick = { onInspectPilot(pilot) },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box {
            PilotAvatarThumb(avatarSource = pilot.avatarBase64, callsign = pilot.callsign, size = 48.dp)
            if (isOnline) {
              Box(
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .size(13.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF22C55E)),
              )
            }
          }
          Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
              Text(
                "@${pilot.callsign}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (pilot.verified) {
                Icon(Icons.Default.Verified, contentDescription = "Verified Rider", tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
              }
              if (isFriend) {
                Surface(color = Color(0xFF22C55E).copy(alpha = 0.18f), shape = RoundedCornerShape(6.dp)) {
                  Text("FRIEND", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Black, color = Color(0xFF22C55E), modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp))
                }
              }
            }
            Text(
              "${if (isOnline) "Online now • " else ""}${rigSpec.displayRigName} • Match ${matchScore.scorePct}%",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              "${pilot.rankBadge} • ${pilot.xpPoints} XP • $distStr • ${rigSpec.paceTier.label}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = { onToggleFollow(pilot) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("friend_toggle_${pilot.userId}"),
          ) {
            Icon(if (isFriend) Icons.Default.PersonRemove else Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(if (isFriend) "Friends" else "Add Friend", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1)
          }
          OutlinedButton(
            onClick = { onOpenDm(pilot) },
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier.heightIn(min = 48.dp).testTag("friend_dm_${pilot.userId}"),
          ) {
            Icon(Icons.Default.Mail, contentDescription = "DM ${pilot.callsign}", modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("DM", style = MaterialTheme.typography.labelSmall)
          }
          if (cloudSyncReady) {
            IconButton(
              onClick = { onStartAudioCall(pilot) },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Default.Call, contentDescription = "Audio call ${pilot.callsign}", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
              onClick = { onStartVideoCall(pilot) },
              modifier = Modifier.size(48.dp),
            ) {
              Icon(Icons.Default.Videocam, contentDescription = "Video call ${pilot.callsign}", tint = MaterialTheme.colorScheme.secondary)
            }
          }
          IconButton(
            onClick = { onToggleMute(pilot) },
            modifier = Modifier.size(48.dp),
          ) {
            Icon(Icons.Default.Block, contentDescription = "Block ${pilot.callsign}", tint = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
    }

    item(key = "boards_friends_pro_deck_26") {
      com.example.ui.components.TabDistributedProDeck(
        domain = com.example.data.DistributedProDomain.BOARDS_FRIENDS,
        settings = settings,
      )
    }
  }
}
