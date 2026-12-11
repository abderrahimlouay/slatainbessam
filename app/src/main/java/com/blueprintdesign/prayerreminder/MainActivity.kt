package com.blueprintdesign.prayerreminder

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blueprintdesign.prayerreminder.ui.MainViewModel
import com.blueprintdesign.prayerreminder.ui.navigation.AppNavHost
import com.blueprintdesign.prayerreminder.ui.theme.PrayerReminderTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val s = settings
            PrayerReminderTheme(
                themeMode = s?.theme ?: com.blueprintdesign.prayerreminder.domain.model.ThemeMode.SYSTEM,
                dynamicColor = s?.dynamicColor ?: false,
                arabicDigits = s?.arabicDigits ?: false,
            ) {
                if (s == null) {
                    // Settings load in a few ms; show the plain background meanwhile.
                    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
                } else {
                    AppNavHost(onboardingDone = s.onboardingDone)
                }
            }
        }
    }
}
