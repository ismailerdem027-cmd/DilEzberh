package com.dilezber.app

import android.app.Application
import com.dilezber.app.data.PhraseRepository
import com.dilezber.app.notification.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DilEzberApp : Application() {

    lateinit var repository: PhraseRepository
        private set

    private val _stateVersion = MutableStateFlow(0L)
    val stateVersion: StateFlow<Long> = _stateVersion.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        repository = PhraseRepository(this)
        NotificationHelper.createChannel(this)
    }

    fun notifyDataChanged() {
        _stateVersion.value = System.currentTimeMillis()
    }
}
