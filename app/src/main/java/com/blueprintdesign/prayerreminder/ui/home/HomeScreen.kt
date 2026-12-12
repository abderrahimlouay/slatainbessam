package com.blueprintdesign.prayerreminder.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.common.labelRes
import com.blueprintdesign.prayerreminder.common.labelResOn
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.ui.components.HeroCard
import com.blueprintdesign.prayerreminder.ui.components.PrayerRow
import com.blueprintdesign.prayerreminder.ui.components.SectionHeader
import com.blueprintdesign.prayerreminder.ui.components.heroTintFor
import com.blueprintdesign.prayerreminder.ui.theme.AppShape
import com.blueprintdesign.prayerreminder.ui.theme.LocalArabicDigits
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.util.formatNumber
import com.blueprintdesign.prayerreminder.ui.util.formatTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpenTimetable: () -> Unit,
    onOpenQibla: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReliability: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refreshReliability()
        onPauseOrDispose { viewModel.stopPreview() }
    }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var sheetPrayer by rememberSaveable { mutableStateOf<Prayer?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onOpenTimetable) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = stringResource(R.string.home_timetable))
                    }
                    IconButton(onClick = onOpenQibla) {
                        Icon(Icons.Rounded.Explore, contentDescription = stringResource(R.string.home_qibla))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Rounded.Settings, contentDescription = stringResource(R.string.home_settings))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        val ui = state
        if (ui == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val context = LocalContext.current
        val resources = LocalResources.current
        val arabic = LocalArabicDigits.current
        val locale = LocalConfiguration.current.locales[0]
        val nextName = stringResource(ui.nextPrayer.labelResOn(ui.nextTime.toLocalDate()))
        val remaining = ui.remaining
        val countdownCd = stringResource(
            R.string.home_countdown_cd,
            nextName,
            formatNumber(remaining.toHours().toInt()),
            formatNumber((remaining.toMinutes() % 60).toInt()),
        )

        LazyColumn(
            contentPadding = PaddingValues(start = Spacing.m, end = Spacing.m, top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + Spacing.l),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "dates") {
                Column(Modifier.padding(bottom = Spacing.s)) {
                    Text(
                        Formatting.gregorianDate(ui.now.toLocalDate(), locale, arabic),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        Formatting.hijriDate(context, ui.now.toLocalDate(), ui.settings.hijriOffsetDays, arabic),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            if (ui.hasReliabilityIssue) {
                item(key = "banner") { ReliabilityBanner(onFix = onOpenReliability) }
            }
            item(key = "hero") {
                HeroCard(
                    label = stringResource(R.string.home_next_prayer),
                    prayerName = nextName,
                    time = formatTime(ui.nextTime),
                    remaining = remaining,
                    countdownDescription = countdownCd,
                    locationName = Formatting.locationName(context, ui.settings.location),
                    tint = heroTintFor(ui.nextPrayer),
                )
            }
            item(key = "header") { SectionHeader(stringResource(R.string.home_today), horizontalPadding = 0.dp) }
            items(Prayer.entries, key = { it.name }) { prayer ->
                val config = ui.settings.config(prayer)
                val time = ui.today[prayer]
                val name = stringResource(prayer.labelResOn(ui.today.date))
                PrayerRow(
                    name = name,
                    time = formatTime(time),
                    mode = config.mode,
                    enabled = config.enabled,
                    isNext = prayer == ui.nextPrayer && ui.nextTime.toLocalDate() == ui.today.date,
                    isPast = time.isBefore(ui.now),
                    onClick = { sheetPrayer = prayer },
                    onModeClick = {
                        val newMode = if (config.enabled) config.mode.next() else config.mode
                        viewModel.cycleMode(prayer)
                        scope.launch {
                            snackbar.currentSnackbarData?.dismiss()
                            snackbar.showSnackbar(resources.getString(R.string.home_mode_changed, name, resources.getString(newMode.labelRes)))
                        }
                    },
                )
            }
        }

        sheetPrayer?.let { prayer ->
            PrayerSettingsSheet(
                prayer = prayer,
                config = ui.settings.config(prayer),
                calculatedTime = ui.today[prayer],
                onChange = { transform -> viewModel.updatePrayer(prayer, transform) },
                onPreviewTone = viewModel::previewTone,
                onPreviewVibration = viewModel::previewVibration,
                onDismiss = {
                    viewModel.stopPreview()
                    sheetPrayer = null
                },
            )
        }
    }
}

@Composable
private fun ReliabilityBanner(onFix: () -> Unit) {
    Surface(
        shape = AppShape.row,
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.padding(start = Spacing.m, end = Spacing.xs, top = Spacing.xs, bottom = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Icon(Icons.Rounded.WarningAmber, contentDescription = null)
            Text(
                stringResource(R.string.home_reliability_banner),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            TextButton(onClick = onFix) { Text(stringResource(R.string.home_reliability_fix)) }
        }
    }
}
