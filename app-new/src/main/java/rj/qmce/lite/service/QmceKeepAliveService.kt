package rj.qmce.lite.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import rj.qmce.lite.notify.QmceNotificationChannels
import rj.qmce.lite.ui.MainActivity
import rj.qmce.lite.viewmodel.SettingsViewModel

/**
 * Long-running foreground service that keeps the QQ NT message connection alive.
 *
 * Foreground-service type notes (issues #10 #11 #20 #23 #24 #26 #28):
 * - `dataSync` is capped by the platform (Android 14: ~6 h per 24 h). When the quota
 *   runs out the system forces the service to stop and throws
 *   ForegroundServiceDidNotStopInTimeException if it lingers, and refuses new starts
 *   with ForegroundServiceStartNotAllowedException.
 * - This service is not periodic data sync — it holds a persistent push connection for
 *   message delivery, which the platform has no dedicated type for, so `specialUse`
 *   (Android 14+, no time limit) is the semantically correct type. On API 29-33 there
 *   is no quota, so `dataSync` is kept for compatibility.
 */
class QmceKeepAliveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Promote to foreground synchronously, before anything that may throw or block:
        // if startForeground() is not reached within ~5 s of startForegroundService() the
        // system crashes us with "did not then call Service.startForeground()" (#20 #26).
        if (!goForegroundSafely(startId)) return START_NOT_STICKY
        return START_STICKY
    }

    /** Returns true when we successfully became a foreground service. */
    private fun goForegroundSafely(startId: Int): Boolean {
        return try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(),
                foregroundType(),
            )
            true
        } catch (e: Exception) {
            // ForegroundServiceStartNotAllowedException (#10) / SecurityException /
            // RemoteServiceException from server-side type validation (#24), quota
            // exhausted, background start. Degrade gracefully: drop the foreground claim
            // and stop instead of crashing.
            Log.w(TAG, "startForeground failed, stopping service", e)
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
            false
        }
    }

    private fun foregroundType(): Int = when {
        Build.VERSION.SDK_INT >= 34 -> ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        Build.VERSION.SDK_INT >= 29 -> ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        else -> 0 // pre-Q platforms ignore the type argument
    }

    private fun buildNotification(): Notification {
        QmceNotificationChannels.ensure(this)
        val launch = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, QmceNotificationChannels.KEEPALIVE)
            .setContentTitle("QMCE 运行中")
            .setContentText("保持消息连接")
            .setSmallIcon(android.R.drawable.stat_notify_sync_noanim)
            .setContentIntent(launch)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onDestroy() {
        // Release the foreground claim promptly so the system never has to kill us for a
        // service that "did not stop in time" (#11 #23 #28).
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    /**
     * API 34+: callback when a time-limited foreground type (e.g. dataSync) exceeds its
     * quota. The default implementation ignores it and the system throws
     * ForegroundServiceDidNotStopInTimeException a few seconds later (#11 #23 #28).
     * Release the claim and stop inside the window. With `specialUse` on 34+ this should
     * not fire, but it is the required defensive handling for any limited type.
     * Never dispatched on pre-34 runtimes (the method does not exist there).
     */
    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.w(TAG, "FGS timeout for type $fgsType, releasing foreground claim")
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf(startId)
    }

    companion object {
        private const val TAG = "QmceKeepAliveService"
        private const val NOTIFICATION_ID = 71001

        fun startIfEnabled(context: Context) {
            val prefs = context.applicationContext
                .getSharedPreferences(SettingsViewModel.PREFERENCES_NAME, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(SettingsViewModel.KEY_KEEP_ALIVE, false)) return
            val intent = Intent(context, QmceKeepAliveService::class.java)
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (e: Exception) {
                // Android 12+ background-start limits and the Android 14 dataSync quota
                // ("Time limit already exhausted", #10) throw here. Skipping the start is
                // safe: the service is re-synced on the next login/foreground transition.
                Log.w(TAG, "startForegroundService rejected, skipping", e)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, QmceKeepAliveService::class.java))
        }

        fun sync(context: Context, loggedIn: Boolean) {
            if (loggedIn) startIfEnabled(context) else stop(context)
        }
    }
}
