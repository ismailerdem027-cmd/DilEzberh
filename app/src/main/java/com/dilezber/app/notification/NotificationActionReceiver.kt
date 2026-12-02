package com.dilezber.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dilezber.app.DilEzberApp

class NotificationActionReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_NEXT = "com.dilezber.app.ACTION_NEXT"
        const val ACTION_LEARNED = "com.dilezber.app.ACTION_LEARNED"
        const val ACTION_FAVORITE = "com.dilezber.app.ACTION_FAVORITE"
        const val EXTRA_PHRASE_ID = "extra_phrase_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as DilEzberApp
        val repo = app.repository
        val currentId = intent.getStringExtra(EXTRA_PHRASE_ID) ?: repo.getCurrentPhrase().id

        when (intent.action) {
            ACTION_NEXT -> {
                repo.pickRandomPhrase(excludeId = currentId)
            }
            ACTION_LEARNED -> {
                repo.markLearned(currentId)
                repo.pickRandomPhrase(excludeId = currentId)
            }
            ACTION_FAVORITE -> {
                repo.toggleFavorite(currentId)
            }
        }

        app.notifyDataChanged()
        if (repo.isNotificationEnabled()) {
            PracticeForegroundService.startOrUpdate(context)
        }
    }
}
