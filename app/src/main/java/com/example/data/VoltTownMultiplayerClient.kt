package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class VoltOnlinePlayer(
  val uid: String,
  val callsign: String,
  val roomId: String,
  val x: Float,
  val z: Float,
  val headingDeg: Float,
  val speedMph: Float,
  val blueprintType: String,
  val rigName: String,
  val lastSeenMs: Long,
)

/**
 * Live Firebase Firestore real-time multiplayer presence client for Volt Town Sandbox.
 * Uses the provisioned Firestore database (`R.string.firestore_database_id`), gates writes
 * behind verified Google Sign-In, and silently no-ops writes on Firebase Test Lab crawlers.
 */
class VoltTownMultiplayerClient(context: Context) {
  private val appCtx = context.applicationContext
  private val auth: FirebaseAuth? = runCatching { FirebaseAuth.getInstance() }.getOrNull()
  private val db: FirebaseFirestore? = runCatching {
    val dbId = appCtx.getString(R.string.firestore_database_id)
    if (dbId.isNotBlank()) FirebaseFirestore.getInstance(dbId) else FirebaseFirestore.getInstance()
  }.getOrNull()

  private var listener: ListenerRegistration? = null
  private var currentRoomId: String = "VOLT_PUBLIC"
  private var lastPublishMs: Long = 0L

  private val _remotePlayers = MutableStateFlow<List<VoltOnlinePlayer>>(emptyList())
  val remotePlayers: StateFlow<List<VoltOnlinePlayer>> = _remotePlayers.asStateFlow()

  private val _isOnlineReady = MutableStateFlow(false)
  val isOnlineReady: StateFlow<Boolean> = _isOnlineReady.asStateFlow()

  private val _statusLabel = MutableStateFlow("Connecting...")
  val statusLabel: StateFlow<String> = _statusLabel.asStateFlow()

  fun canWriteLive(): Boolean {
    if (PilotAuthenticityGuard.isAutomatedTestLabEnvironment(appCtx)) return false
    val user = auth?.currentUser ?: return false
    if (user.isAnonymous) return false
    return user.isEmailVerified && PilotAuthenticityGuard.isValidLinkedEmail(user.email)
  }

  fun startListening(roomId: String) {
    val cleanRoom = sanitizeRoomCode(roomId)
    currentRoomId = cleanRoom
    stopListening()

    val firestore = db
    val myUid = auth?.currentUser?.uid
    if (firestore == null || myUid.isNullOrBlank()) {
      _isOnlineReady.value = false
      _statusLabel.value = "Sign in to join Online Lobby"
      _remotePlayers.value = emptyList()
      return
    }

    _isOnlineReady.value = true
    _statusLabel.value = "LIVE • Room $cleanRoom"
    listener = firestore.collection("volt_town_players")
      .whereEqualTo("roomId", cleanRoom)
      .addSnapshotListener { snap, err ->
        if (err != null || snap == null) return@addSnapshotListener
        val now = System.currentTimeMillis()
        val parsed = snap.documents.mapNotNull { doc ->
          val uid = doc.getString("userId") ?: doc.id
          if (uid == myUid) return@mapNotNull null
          val active = doc.getBoolean("active") ?: false
          val lastSeen = doc.getLong("lastSeenMs") ?: 0L
          if (!active || (now - lastSeen) > 35_000L) return@mapNotNull null
          val cs = doc.getString("callsign").orEmpty()
          if (!PilotAuthenticityGuard.isAuthenticCallsignAndUid(uid, cs, myUid)) return@mapNotNull null
          VoltOnlinePlayer(
            uid = uid,
            callsign = cs.ifBlank { "PILOT" },
            roomId = doc.getString("roomId").orEmpty().ifBlank { cleanRoom },
            x = (doc.getDouble("x") ?: 0.0).toFloat(),
            z = (doc.getDouble("z") ?: 0.0).toFloat(),
            headingDeg = (doc.getDouble("headingDeg") ?: 0.0).toFloat(),
            speedMph = (doc.getDouble("speedMph") ?: 0.0).toFloat(),
            blueprintType = doc.getString("blueprintType").orEmpty().ifBlank { "EMOTO_MX_DIRT" },
            rigName = doc.getString("rigName").orEmpty().ifBlank { "PEV Rig" },
            lastSeenMs = lastSeen,
          )
        }
        _remotePlayers.value = parsed
      }
  }

  fun publishStateThrottled(
    callsign: String,
    x: Float,
    z: Float,
    headingDeg: Float,
    speedMph: Float,
    blueprintType: String,
    rigName: String,
    force: Boolean = false,
  ) {
    if (!canWriteLive()) return
    val now = System.currentTimeMillis()
    if (!force && (now - lastPublishMs) < 380L) return
    lastPublishMs = now

    val firestore = db ?: return
    val uid = auth?.currentUser?.uid ?: return
    val safeCs = PilotAuthenticityGuard.deriveHumanCallsign(
      preferredCallsign = callsign,
      displayName = auth.currentUser?.displayName.orEmpty(),
      email = auth.currentUser?.email.orEmpty(),
    ).take(32)

    val payload = hashMapOf(
      "userId" to uid,
      "callsign" to safeCs,
      "roomId" to currentRoomId,
      "x" to x.toDouble().coerceIn(-1020.0, 1020.0),
      "z" to z.toDouble().coerceIn(-1020.0, 1020.0),
      "headingDeg" to (((headingDeg % 360f) + 360f) % 360f).toDouble(),
      "speedMph" to speedMph.toDouble().coerceIn(0.0, 155.0),
      "blueprintType" to blueprintType.take(48),
      "rigName" to rigName.take(60),
      "active" to true,
      "lastSeenMs" to now,
      "updatedAt" to FieldValue.serverTimestamp(),
    )
    runCatching {
      firestore.collection("volt_town_players").document(uid).set(payload, SetOptions.merge())
    }
  }

  fun leaveRoomAndStop() {
    stopListening()
    if (!canWriteLive()) return
    val firestore = db ?: return
    val uid = auth?.currentUser?.uid ?: return
    val now = System.currentTimeMillis()
    runCatching {
      firestore.collection("volt_town_players").document(uid).set(
        mapOf(
          "userId" to uid,
          "active" to false,
          "lastSeenMs" to now,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
        SetOptions.merge(),
      )
    }
  }

  fun stopListening() {
    runCatching { listener?.remove() }
    listener = null
  }

  companion object {
    fun sanitizeRoomCode(raw: String): String {
      val cleaned = raw.uppercase().replace(Regex("[^A-Z0-9_-]"), "").take(20)
      return cleaned.ifBlank { "VOLT_PUBLIC" }
    }
  }
}
