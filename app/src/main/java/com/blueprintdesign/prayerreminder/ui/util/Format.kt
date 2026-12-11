package com.blueprintdesign.prayerreminder.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalContext
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.ui.theme.LocalArabicDigits
import java.time.ZonedDateTime

/** Compose-side shortcuts that honour the Arabic-Indic digits setting. */
@Composable
@ReadOnlyComposable
fun formatTime(time: ZonedDateTime): String = Formatting.time(LocalContext.current, time, LocalArabicDigits.current)

@Composable
@ReadOnlyComposable
fun formatNumber(value: Int): String = Formatting.number(value, LocalArabicDigits.current)

@Composable
@ReadOnlyComposable
fun formatSigned(value: Int): String = Formatting.signedNumber(value, LocalArabicDigits.current)

@Composable
@ReadOnlyComposable
fun localizeDigits(text: String): String = Formatting.digits(text, LocalArabicDigits.current)
