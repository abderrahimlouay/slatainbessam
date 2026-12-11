package com.blueprintdesign.prayerreminder.ui.reliability

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.labelRes
import com.blueprintdesign.prayerreminder.data.Oem
import com.blueprintdesign.prayerreminder.data.ReliabilityState
import com.blueprintdesign.prayerreminder.domain.model.ReminderKind
import com.blueprintdesign.prayerreminder.ui.components.SectionHeader
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.util.SystemSettings
import com.blueprintdesign.prayerreminder.ui.util.formatNumber
import com.blueprintdesign.prayerreminder.ui.util.formatTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliabilityScreen(onBack: () -> Unit, viewModel: ReliabilityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reliability_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.m, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Text(stringResource(R.string.reliability_intro), style = MaterialTheme.typography.bodyMedium)

            NextReminderLine(state)

            state.checks?.let { checks ->
                ReliabilityChecklist(checks, includeAdvanced = true, onChanged = viewModel::refresh)
            }

            Button(
                onClick = viewModel::scheduleTest,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
                Text(stringResource(R.string.reliability_test), Modifier.padding(start = Spacing.xs))
            }
            state.testScheduledAt?.let { at ->
                Text(
                    stringResource(R.string.reliability_test_scheduled, formatTime(at)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            state.checks?.let { OemTips(it.oem) }
        }
    }
}

@Composable
private fun NextReminderLine(state: ReliabilityUiState) {
    if (!state.nextLoaded) return
    val next = state.nextReminder
    val text = when {
        next == null -> stringResource(R.string.reliability_none)
        next.kind == ReminderKind.PRE -> stringResource(
            R.string.reliability_next_pre,
            stringResource(next.prayer.labelRes),
            formatNumber(next.minutesBefore.toInt()),
            formatTime(next.triggerAt),
        )
        else -> stringResource(R.string.reliability_next, stringResource(next.prayer.labelRes), formatTime(next.triggerAt))
    }
    Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
}

/**
 * The permission checklist. [includeAdvanced] adds DND access and OEM autostart (reliability screen);
 * onboarding shows just the three essentials.
 */
@Composable
fun ReliabilityChecklist(checks: ReliabilityState, includeAdvanced: Boolean, onChanged: () -> Unit) {
    val context = LocalContext.current
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) SystemSettings.openNotificationSettings(context)
        onChanged()
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        PermissionItem(
            title = stringResource(R.string.perm_notifications),
            description = stringResource(R.string.perm_notifications_desc),
            granted = checks.notificationsEnabled,
            actionLabel = stringResource(R.string.perm_allow),
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    SystemSettings.openNotificationSettings(context)
                }
            },
        )
        PermissionItem(
            title = stringResource(R.string.perm_exact),
            description = stringResource(R.string.perm_exact_desc),
            granted = checks.exactAlarmsAllowed,
            actionLabel = stringResource(R.string.perm_allow),
            onAction = { SystemSettings.openExactAlarmSettings(context) },
        )
        PermissionItem(
            title = stringResource(R.string.perm_battery),
            description = stringResource(R.string.perm_battery_desc),
            granted = checks.batteryUnrestricted,
            actionLabel = stringResource(R.string.perm_open),
            onAction = { SystemSettings.openBatteryOptimizationSettings(context) },
        )
        if (includeAdvanced) {
            if (checks.oem != Oem.OTHER) {
                PermissionItem(
                    title = stringResource(R.string.perm_autostart),
                    description = stringResource(R.string.perm_autostart_desc),
                    granted = null,
                    actionLabel = stringResource(R.string.perm_open),
                    onAction = { SystemSettings.openOemAutostart(context, checks.oem) },
                )
            }
            PermissionItem(
                title = stringResource(R.string.perm_dnd),
                description = stringResource(R.string.perm_dnd_desc),
                granted = checks.dndAccessGranted,
                actionLabel = stringResource(R.string.perm_open),
                onAction = { SystemSettings.openDndAccessSettings(context) },
            )
        }
    }
}

@Composable
private fun OemTips(oem: Oem) {
    val all = listOf(
        Oem.XIAOMI to R.string.oem_xiaomi,
        Oem.HUAWEI to R.string.oem_huawei,
        Oem.SAMSUNG to R.string.oem_samsung,
        Oem.OPPO to R.string.oem_oppo,
        Oem.VIVO to R.string.oem_vivo,
        Oem.OTHER to R.string.oem_generic,
    )
    // The user's own brand first, emphasised.
    val ordered = all.sortedByDescending { it.first == oem }
    SectionHeader(stringResource(R.string.reliability_oem_title), horizontalPadding = 0.dp)
    ordered.forEach { (brand, res) ->
        Text(
            stringResource(res),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (brand == oem) FontWeight.SemiBold else FontWeight.Normal,
            color = if (brand == oem) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = Spacing.xs),
        )
    }
}
