package ir.sohbat.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat

class CallForegroundService : Service() {
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_HANGUP) {
            CallManager.leave()
            stopSelf()
            return START_NOT_STICKY
        }
        // A sticky restart after process death arrives with a null intent
        // and no live room behind it. Showing an ongoing-call notification
        // and holding a wake lock for a call that no longer exists is worse
        // than stopping; the call cannot resume without a fresh token.
        if (intent == null || !CallManager.inCall) {
            SohBatLog.log("fgs_orphan_stop")
            stopSelf()
            return START_NOT_STICKY
        }
        val channel = intent.getStringExtra(EXTRA_CHANNEL) ?: "کانال صدا"
        createChannel()
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            ),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hangupIntent = PendingIntent.getService(
            this, 1,
            Intent(this, CallForegroundService::class.java).setAction(ACTION_HANGUP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_pulse)
            .setContentTitle("تماس صوتی SohBat")
            .setContentText("در حال صحبت در «$channel»")
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "قطع تماس", hangupIntent)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(NOTIF_ID, notification)
            }
        } catch (e: Exception) {
            SohBatLog.log("fgs_start_error", e.javaClass.simpleName)
            // Without promotion the mic dies in the background; fail the
            // call honestly instead of letting it silently freeze.
            CallManager.onForegroundServiceFailed()
            stopSelf()
            return START_NOT_STICKY
        }
        acquireWakeLock()
        SohBatLog.log("fgs_started")
        // Not sticky: if the process is killed the room and token are gone,
        // so a restarted service could only fake an ongoing call.
        return START_NOT_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Swiping from Recents is not hanging up: stopWithTask=false keeps
        // this service and the call alive on stock Android. Some OEM
        // battery managers still kill the process; nothing here can undo
        // that, so just record it for the smart log.
        SohBatLog.log("fgs_task_removed", "inCall=${CallManager.inCall}")
        super.onTaskRemoved(rootIntent)
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        runCatching {
            val pm = getSystemService(POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SohBat:call").apply {
                setReferenceCounted(false)
                // Bounded so a forgotten call cannot hold the CPU forever;
                // released on hangup in onDestroy.
                acquire(12 * 60 * 60 * 1000L)
            }
        }.onFailure { SohBatLog.log("wakelock_error", it.javaClass.simpleName) }
    }

    override fun onDestroy() {
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        runCatching { if (wakeLock?.isHeld == true) wakeLock?.release() }
        wakeLock = null
        SohBatLog.log("fgs_stopped")
        super.onDestroy()
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "تماس صوتی", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "اعلان ثابت هنگام تماس صوتی SohBat" }
            )
        }
    }

    companion object {
        const val EXTRA_CHANNEL = "channel"
        const val ACTION_HANGUP = "ir.sohbat.app.HANGUP"
        private const val CHANNEL_ID = "sohbat_call"
        private const val NOTIF_ID = 1001
    }
}
