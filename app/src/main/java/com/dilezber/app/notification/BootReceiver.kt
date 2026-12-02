package com.dilezber.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dilezber.app.DilEzberApp

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val app = context.applicationContext as DilEzberApp
            val repo = app.repository
            if (repo.isNotificationEnabled()) {
                PracticeForegroundService.startOrUpdate(context)
                ScheduleManager.schedule(context, repo.getIntervalMinutes())
            }
        }
    }
}
