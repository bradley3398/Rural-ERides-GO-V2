package com.example.hardware

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Play-compliant location foreground service (foregroundServiceType="location") that keeps
 * GPS telemetry, ride logging, crash/SOS detection, and convoy Radar beacons alive when the
 * app is minimized or the screen is turned off.
 */
class RideForegroundService : Service() {

  private var wakeLock: PowerManager.WakeLock? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    ensureNotificationChannel(this)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    if (intent?.action == ACTION_STOP_SERVICE) {
      userStoppedSession = true
      _stopRequestedEvents.tryEmit(Unit)
      stopSelfSafely()
      return START_NOT_STICKY
    }

    if (!hasLocationPermission(this)) {
      stopSelfSafely()
      return START_NOT_STICKY
    }

    userStoppedSession = false
    val title = intent?.getStringExtra(EXTRA_TITLE)?.ifBlank { null } ?: "Rural ERides GO • Telemetry Active"
    val body = intent?.getStringExtra(EXTRA_BODY)?.ifBlank { null } ?: "GPS, sensors & convoy telemetry running in background"
    val recording = intent?.getBooleanExtra(EXTRA_RECORDING, false) ?: false

    val notification = buildNotification(this, title, body, recording)
    val fgsType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
      } else {
        0
      }

    val started =
      runCatching {
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        true
      }.getOrDefault(false)

    if (!started) {
      stopSelfSafely()
      return START_NOT_STICKY
    }

    acquireWakeLockIfNeeded()
    _isRunning.value = true
    return START_STICKY
  }

  override fun onDestroy() {
    releaseWakeLock()
    _isRunning.value = false
    super.onDestroy()
  }

  private fun acquireWakeLockIfNeeded() {
    if (wakeLock?.isHeld == true) return
    runCatching {
      val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
      wakeLock =
        pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RuralERides:TelemetryBgLock").apply {
          setReferenceCounted(false)
          acquire(12L * 60L * 60L * 1000L) // 12-hour safety ceiling
        }
    }
  }

  private fun releaseWakeLock() {
    runCatching {
      if (wakeLock?.isHeld == true) {
        wakeLock?.release()
      }
      wakeLock = null
    }
  }

  private fun stopSelfSafely() {
    releaseWakeLock()
    _isRunning.value = false
    runCatching {
      ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }
    stopSelf()
  }

  companion object {
    const val CHANNEL_ID = "ride_telemetry_channel"
    const val NOTIFICATION_ID = 7401
    const val ACTION_START_OR_UPDATE = "com.example.action.START_RIDE_FGS"
    const val ACTION_STOP_SERVICE = "com.example.action.STOP_RIDE_FGS"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_RECORDING = "extra_recording"

    private val _isRunning = MutableStateFlow(false)
    val isRunning = _isRunning.asStateFlow()

    private val _stopRequestedEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val stopRequestedEvents = _stopRequestedEvents.asSharedFlow()

    @Volatile var userStoppedSession: Boolean = false
    @Volatile private var lastNotifyMs: Long = 0L

    fun hasLocationPermission(context: Context): Boolean {
      val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
      val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
      return fine || coarse
    }

    fun startOrUpdate(
      context: Context,
      title: String,
      body: String,
      recording: Boolean,
      forceNotify: Boolean = false,
    ) {
      if (!hasLocationPermission(context)) return
      val appCtx = context.applicationContext
      ensureNotificationChannel(appCtx)

      val now = System.currentTimeMillis()
      if (_isRunning.value) {
        if (!forceNotify && (now - lastNotifyMs) < 3000L) return
        lastNotifyMs = now
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        runCatching {
          nm?.notify(NOTIFICATION_ID, buildNotification(appCtx, title, body, recording))
        }
        return
      }

      lastNotifyMs = now
      val intent =
        Intent(appCtx, RideForegroundService::class.java).apply {
          action = ACTION_START_OR_UPDATE
          putExtra(EXTRA_TITLE, title)
          putExtra(EXTRA_BODY, body)
          putExtra(EXTRA_RECORDING, recording)
        }
      runCatching {
        ContextCompat.startForegroundService(appCtx, intent)
      }
    }

    fun stop(context: Context) {
      val appCtx = context.applicationContext
      lastNotifyMs = 0L
      if (!_isRunning.value) {
        runCatching { appCtx.stopService(Intent(appCtx, RideForegroundService::class.java)) }
        return
      }
      runCatching {
        appCtx.stopService(Intent(appCtx, RideForegroundService::class.java))
      }
    }

    private fun ensureNotificationChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
          val ch =
            NotificationChannel(
              CHANNEL_ID,
              "Live Ride Telemetry & Radar",
              NotificationManager.IMPORTANCE_LOW,
            ).apply {
              description = "Keeps GPS telemetry, speed, ride logging, and convoy beacons active in the background."
              setShowBadge(false)
            }
          nm.createNotificationChannel(ch)
        }
      }
    }

    private fun buildNotification(
      context: Context,
      title: String,
      body: String,
      recording: Boolean,
    ): Notification {
      val openIntent =
        Intent(context, MainActivity::class.java).apply {
          flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
      val openPi =
        PendingIntent.getActivity(
          context,
          101,
          openIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      val stopIntent =
        Intent(context, RideForegroundService::class.java).apply {
          action = ACTION_STOP_SERVICE
        }
      val stopPi =
        PendingIntent.getService(
          context,
          102,
          stopIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

      return NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(title)
        .setContentText(body)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
        .setPriority(NotificationCompat.PRIORITY_LOW)
        .setContentIntent(openPi)
        .addAction(
          android.R.drawable.ic_media_pause,
          if (recording) "Pause Bg Service" else "Stop Bg Service",
          stopPi,
        )
        .build()
    }
  }
}
