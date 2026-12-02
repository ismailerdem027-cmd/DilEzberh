package com.dilezber.app.notification

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.dilezber.app.DilEzberApp

class PracticeForegroundService : Service() {

    companion object {
        const val ACTION_START_OR_UPDATE = "com.dilezber.app.ACTION_START_OR_UPDATE"
        const val ACTION_STOP = "com.dilezber.app.ACTION_STOP"

        fun startOrUpdate(context: Context) {
            val intent = Intent(context, PracticeForegroundService::class.java).apply {
                action = ACTION_START_OR_UPDATE
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, PracticeForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val app = applicationContext as DilEzberApp
        val repo = app.repository
        val phrase = repo.getCurrentPhrase()
        val notification = NotificationHelper.buildPracticeNotification(this, phrase, repo)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NotificationHelper.NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NotificationHelper.NOTIFICATION_ID, notification)
        }

        return START_STICKY
    }
}
