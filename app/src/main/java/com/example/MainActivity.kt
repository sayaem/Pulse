package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.service.StepCounterService
import com.example.ui.PulseAppRoot
import com.example.ui.components.LoadingState
import com.example.ui.theme.PulseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as PulseApplication

        setContent {
            val prefs: UserPreferences? by app.repository.userPreferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)

            PulseTheme(themeMode = prefs?.themeMode ?: ThemeMode.SYSTEM) {
                val loaded = prefs
                if (loaded == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    ) {
                        LoadingState()
                    }
                } else {
                    PulseAppRoot(onboardingCompleted = loaded.onboardingCompleted)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        StepCounterService.startIfPermitted(this)
    }
}
