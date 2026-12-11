package com.blueprintdesign.prayerreminder.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.labelRes
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.PrayerReminderConfig
import com.blueprintdesign.prayerreminder.domain.model.RingTone
import com.blueprintdesign.prayerreminder.domain.model.VibrationPattern
import com.blueprintdesign.prayerreminder.ui.components.ModeSelector
import com.blueprintdesign.prayerreminder.ui.components.SwitchSettingsItem
import com.blueprintdesign.prayerreminder.ui.theme.AppShape
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.util.formatNumber
import com.blueprintdesign.prayerreminder.ui.util.formatSigned
import com.blueprintdesign.prayerreminder.ui.util.formatTime
import java.time.ZonedDateTime

/** Per-prayer settings. Every change is saved immediately and re-arms the next alarm. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerSettingsSheet(
    prayer: Prayer,
    config: PrayerReminderConfig,
    calculatedTime: ZonedDateTime,
    onChange: ((PrayerReminderConfig) -> PrayerReminderConfig) -> Unit,
    onPreviewTone: (RingTone) -> Unit,
    onPreviewVibration: (VibrationPattern) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, shape = AppShape.sheet) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = Spacing.l),
        ) {
            Text(
                stringResource(prayer.labelRes),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier
                    .padding(horizontal = Spacing.m)
                    .semantics { heading() },
            )
            Text(
                stringResource(R.string.sheet_calculated, formatTime(calculatedTime)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.m, vertical = Spacing.xxs),
            )

            SwitchSettingsItem(
                title = stringResource(R.string.sheet_enabled),
                checked = config.enabled,
                onCheckedChange = { on -> onChange { it.copy(enabled = on) } },
            )

            if (config.enabled) {
                SheetLabel(stringResource(R.string.sheet_mode))
                ModeSelector(
                    selected = config.mode,
                    onSelect = { mode -> onChange { it.copy(mode = mode) } },
                    modifier = Modifier.padding(horizontal = Spacing.m),
                )

                if (config.mode.rings) {
                    SheetLabel(stringResource(R.string.sheet_tone))
                    Column(Modifier.selectableGroup()) {
                        RingTone.entries.forEach { tone ->
                            ChoiceRow(
                                label = stringResource(tone.labelRes),
                                selected = config.tone == tone,
                                onSelect = { onChange { it.copy(tone = tone) } },
                                onPreview = { onPreviewTone(tone) },
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.sheet_volume_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.m),
                    )
                }

                if (config.mode.vibrates) {
                    SheetLabel(stringResource(R.string.sheet_vibration))
                    Column(Modifier.selectableGroup()) {
                        VibrationPattern.entries.forEach { pattern ->
                            ChoiceRow(
                                label = stringResource(pattern.labelRes),
                                selected = config.vibration == pattern,
                                onSelect = { onChange { it.copy(vibration = pattern) } },
                                onPreview = { onPreviewVibration(pattern) },
                            )
                        }
                    }
                }

                HorizontalDivider(Modifier.padding(top = Spacing.m))
                SheetLabel(stringResource(R.string.sheet_pre))
                FlowRow(
                    Modifier.padding(horizontal = Spacing.m),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    FilterChip(
                        selected = config.preReminderMinutes == 0,
                        onClick = { onChange { it.copy(preReminderMinutes = 0) } },
                        label = { Text(stringResource(R.string.reminder_off)) },
                        shape = AppShape.pill,
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    PrayerReminderConfig.PRE_REMINDER_CHOICES.forEach { minutes ->
                        FilterChip(
                            selected = config.preReminderMinutes == minutes,
                            onClick = { onChange { it.copy(preReminderMinutes = minutes) } },
                            label = { Text(stringResource(R.string.sheet_pre_minutes, formatNumber(minutes))) },
                            shape = AppShape.pill,
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                if (config.preReminderMinutes > 0) {
                    SheetLabel(stringResource(R.string.sheet_pre_mode))
                    ModeSelector(
                        selected = config.preReminderMode,
                        onSelect = { mode -> onChange { it.copy(preReminderMode = mode) } },
                        modifier = Modifier.padding(horizontal = Spacing.m),
                    )
                }
            }

            HorizontalDivider(Modifier.padding(top = Spacing.m))
            SheetLabel(stringResource(R.string.sheet_adjust))
            AdjustmentStepper(
                value = config.adjustmentMinutes,
                onChange = { v -> onChange { it.copy(adjustmentMinutes = v) } },
            )
            Text(
                stringResource(R.string.sheet_adjust_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.m),
            )

            Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.m, vertical = Spacing.s)) {
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.sheet_done)) }
            }
        }
    }
}

@Composable
private fun SheetLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = Spacing.m, end = Spacing.m, top = Spacing.m, bottom = Spacing.xs)
            .semantics { heading() },
    )
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onSelect: () -> Unit, onPreview: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(selected = selected, onClick = onSelect, role = Role.RadioButton)
            .padding(start = Spacing.xs, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(horizontal = Spacing.xs))
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        val previewLabel = stringResource(R.string.sheet_preview_cd, label)
        IconButton(onClick = onPreview, modifier = Modifier.semantics { contentDescription = previewLabel }) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun AdjustmentStepper(value: Int, onChange: (Int) -> Unit) {
    val max = PrayerReminderConfig.MAX_ADJUSTMENT
    Row(
        Modifier.padding(horizontal = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        val decrease = stringResource(R.string.sheet_adjust_decrease)
        val increase = stringResource(R.string.sheet_adjust_increase)
        FilledTonalIconButton(
            onClick = { onChange((value - 1).coerceAtLeast(-max)) },
            enabled = value > -max,
            modifier = Modifier.semantics { contentDescription = decrease },
        ) { Icon(Icons.Rounded.Remove, contentDescription = null) }
        Text(
            stringResource(R.string.sheet_adjust_value, formatSigned(value)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.widthIn(min = 72.dp),
        )
        FilledTonalIconButton(
            onClick = { onChange((value + 1).coerceAtMost(max)) },
            enabled = value < max,
            modifier = Modifier.semantics { contentDescription = increase },
        ) { Icon(Icons.Rounded.Add, contentDescription = null) }
    }
}
