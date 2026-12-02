package com.dilezber.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.dilezber.app.notification.PracticeForegroundService
import com.dilezber.app.notification.ScheduleManager
import com.dilezber.app.ui.MainScreen
import com.dilezber.app.ui.theme.DilEzberTheme
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var hasNotificationPermission by mutableStateOf(true)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            val app = application as DilEzberApp
            app.repository.setNotificationEnabled(true)
            PracticeForegroundService.startOrUpdate(this)
            ScheduleManager.schedule(this, app.repository.getIntervalMinutes())
            app.notifyDataChanged()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hasNotificationPermission = checkNotificationPermission()
        tts = TextToSpeech(this, this)

        val app = application as DilEzberApp
        if (app.repository.isNotificationEnabled() && hasNotificationPermission) {
            PracticeForegroundService.startOrUpdate(this)
        }

        setContent {
            DilEzberTheme {
                MainScreen(
                    app = app,
                    hasNotificationPermission = hasNotificationPermission,
                    onRequestNotificationPermission = { requestNotificationPermission() },
                    onSpeak = { text -> speakEnglish(text) }
                )
            }
        }
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
        }
    }

    private fun speakEnglish(text: String) {
        if (ttsReady) {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dilezber_tts")
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
