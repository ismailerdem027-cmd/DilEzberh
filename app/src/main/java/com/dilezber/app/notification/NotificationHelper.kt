package com.dilezber.app.notification

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.dilezber.app.MainActivity
import com.dilezber.app.R
import com.dilezber.app.data.Phrase
import com.dilezber.app.data.PhraseRepository

object NotificationHelper {

    const val CHANNEL_ID = "dilezber_practice_channel"
    const val NOTIFICATION_ID = 1001

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Kilit Ekranı İngilizce Pratiği",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Bildirim çubuğunda ve kilit ekranında sürekli İngilizce kelime ve kalıp kartları gösterir."
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    fun buildPracticeNotification(
        context: Context,
        phrase: Phrase,
        repository: PhraseRepository
    ): Notification {
        createChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val nextIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_NEXT
        }
        val nextPendingIntent = PendingIntent.getBroadcast(
            context,
            1,
            nextIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val learnedIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_LEARNED
            putExtra(NotificationActionReceiver.EXTRA_PHRASE_ID, phrase.id)
        }
        val learnedPendingIntent = PendingIntent.getBroadcast(
            context,
            2,
            learnedIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val favIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_FAVORITE
            putExtra(NotificationActionReceiver.EXTRA_PHRASE_ID, phrase.id)
        }
        val favPendingIntent = PendingIntent.getBroadcast(
            context,
            3,
            favIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isFav = repository.isFavorite(phrase.id)
        val favLabel = if (isFav) "★ Favoride" else "☆ Favori"

        // Expanded view reveals Turkish translation, pronunciation and example sentence
        val expandedText = buildString {
            append("🇹🇷 ")
            append(phrase.turkish)
            if (phrase.pronunciation.isNotBlank()) {
                append("\n🔊 ")
                append(phrase.pronunciation)
            }
            if (phrase.exampleEn.isNotBlank()) {
                append("\n\n💬 \"")
                append(phrase.exampleEn)
                append("\"")
            }
            if (phrase.exampleTr.isNotBlank()) {
                append("\n↳ \"")
                append(phrase.exampleTr)
                append("\"")
            }
        }

        val bigTextStyle = NotificationCompat.BigTextStyle()
            .setBigContentTitle("🇬🇧 ${phrase.english}")
            .bigText(expandedText)
            .setSummaryText("${phrase.category.emoji} ${phrase.category.trLabel} • ${phrase.level}")

        // Collapsed view intentionally hides the Turkish meaning
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("🇬🇧 ${phrase.english}")
            .setContentText("${phrase.category.emoji} ${phrase.category.trLabel} • Türkçesi için aşağı kaydır 👇")
            .setStyle(bigTextStyle)
            .setContentIntent(contentPendingIntent)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "🔄 Sonraki", nextPendingIntent)
            .addAction(0, "✅ Öğrendim", learnedPendingIntent)
            .addAction(0, favLabel, favPendingIntent)
            .build()
    }
}
