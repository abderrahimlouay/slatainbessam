package com.blueprintdesign.prayerreminder.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import com.blueprintdesign.prayerreminder.domain.model.ThemeMode

/** True when the user turned animations off ("Remove animations" / animator scale 0). */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Whether digits should be rendered as Arabic-Indic (٠١٢…). */
val LocalArabicDigits = staticCompositionLocalOf { false }

@Composable
fun PrayerReminderTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    arabicDigits: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    val language = LocalConfiguration.current.locales[0]?.language
    val typography = remember(language) {
        appTypography(if (language == "ar") PlexArabicFamily else InterFamily)
    }
    val reduceMotion = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    CompositionLocalProvider(
        LocalReduceMotion provides reduceMotion,
        LocalArabicDigits provides arabicDigits,
    ) {
        MaterialTheme(colorScheme = colors, typography = typography, shapes = AppShapes, content = content)
    }
}
