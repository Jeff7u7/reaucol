package com.reau.app.service

import android.Manifest
import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.content.IntentCompat
import com.reau.app.R
import com.reau.app.data.RideDiagnostics

/**
 * Keeps the sharing of the phone's screen alive ([VideoShare]) from the rider's yes in Android's question until the switch, the notification's button or Android ends it.
 * It carries the location type too: the phone's video is in front then, not REau, and without it Android gives no speed, and so no video.
 */
class VideoShareService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val answer = intent?.let { IntentCompat.getParcelableExtra(it, EXTRA_ANSWER, Intent::class.java) }
        if (answer == null || projection != null) {
            if (projection == null) stopSelf()
            return START_NOT_STICKY
        }
        runCatching {
            startForeground(NOTIFICATION_ID, notification(), types())
            share(answer)
        }.onFailure {
            RideDiagnostics.warn("video", "the phone's screen could not be shared: $it")
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun types(): Int {
        val precise = checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val place = if (precise) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        return ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or place
    }

    private fun share(answer: Intent) {
        val given = getSystemService(MediaProjectionManager::class.java).getMediaProjection(Activity.RESULT_OK, answer) ?: error("no projection")
        projection = given
        given.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = stopSelf()
        }, Handler(Looper.getMainLooper()))
        val metrics = resources.displayMetrics
        val width = VideoShare.widthFor(metrics.widthPixels, metrics.heightPixels)
        display = given.createVirtualDisplay(
            "reau-video", width, VideoShare.HEIGHT, metrics.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, VideoShare.open(width), null, null,
        )
        RideDiagnostics.log("video", "the phone's screen is shared, $width x ${VideoShare.HEIGHT}; it shows only with the bike standing still")
    }

    override fun onDestroy() {
        display?.release()
        display = null
        VideoShare.close()
        projection?.stop()
        projection = null
        RideDiagnostics.log("video", "the phone's screen is no longer shared")
        super.onDestroy()
    }

    private fun notification(): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.dash_video_title), NotificationManager.IMPORTANCE_LOW),
        )
        val stop = PendingIntent.getBroadcast(this, 0, Intent(this, VideoShareStop::class.java), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reau)
            .setContentTitle(getString(R.string.dash_video_title))
            .setContentText(getString(R.string.dash_video_sub))
            .setOngoing(true)
            .addAction(Notification.Action.Builder(Icon.createWithResource(this, R.drawable.ic_stat_reau), getString(R.string.dash_video_stop), stop).build())
            .build()
    }

    companion object {
        private const val EXTRA_ANSWER = "answer"
        private const val CHANNEL_ID = "video"
        private const val NOTIFICATION_ID = 47

        /** Starts sharing with [answer], what Android gave back when the rider said yes. */
        fun start(context: Context, answer: Intent) {
            context.startForegroundService(Intent(context, VideoShareService::class.java).putExtra(EXTRA_ANSWER, answer))
        }

        /** Stops sharing; nothing to do when it was not. */
        fun stop(context: Context) {
            context.stopService(Intent(context, VideoShareService::class.java))
        }
    }
}

/** The notification's button: stops the sharing. Not exported, only REau's own notification calls it. */
class VideoShareStop : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = VideoShareService.stop(context)
}
