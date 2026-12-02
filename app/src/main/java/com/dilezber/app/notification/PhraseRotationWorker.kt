package com.dilezber.app.notification

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.dilezber.app.DilEzberApp
import java.util.Calendar

class PhraseRotationWorker(
    context: Context,
    workerParams: WorkerParameters
) : Worker(context, workerParams) {

    override fun doWork(): Result {
        val app = applicationContext as DilEzberApp
        val repo = app.repository

        if (!repo.isNotificationEnabled()) {
            return Result.success()
        }

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val startHour = repo.getStartHour()
        val endHour = repo.getEndHour()

        val withinActiveHours = if (startHour <= endHour) {
            currentHour in startHour..endHour
        } else {
            currentHour >= startHour || currentHour <= endHour
        }

        if (withinActiveHours) {
            val current = repo.getCurrentPhrase()
            repo.pickRandomPhrase(excludeId = current.id)
            app.notifyDataChanged()
            PracticeForegroundService.startOrUpdate(applicationContext)
        }

        return Result.success()
    }
}
