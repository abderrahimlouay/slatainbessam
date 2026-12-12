package com.blueprintdesign.prayerreminder.ui.settings

import android.os.Build
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.domain.model.AppSettings
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Timer
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.core.os.LocaleListCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blueprintdesign.prayerreminder.BuildConfig
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.common.descriptionRes
import com.blueprintdesign.prayerreminder.common.labelRes
import com.blueprintdesign.prayerreminder.domain.model.CalculationMethodType
import com.blueprintdesign.prayerreminder.domain.model.ThemeMode
import com.blueprintdesign.prayerreminder.ui.components.SectionHeader
import com.blueprintdesign.prayerreminder.ui.components.SettingsItem
import com.blueprintdesign.prayerreminder.ui.components.SwitchSettingsItem
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.util.SystemSettings
import com.blueprintdesign.prayerreminder.ui.util.formatNumber
import com.blueprintdesign.prayerreminder.ui.util.formatSigned

private enum class SettingsDialog { METHOD, THEME, LANGUAGE, HIJRI, IQAMA, ABOUT }

private val LANGUAGES = listOf("" to R.string.lang_system, "ar" to R.string.lang_ar, "fr" to R.string.lang_fr, "en" to R.string.lang_en)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenReliability: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val dndAccess by viewModel.dndAccess.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    var dialog by rememberSaveable { mutableStateOf<SettingsDialog?>(null) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
        val s = settings ?: return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = Spacing.l),
        ) {
            SectionHeader(stringResource(R.string.section_location))
            SettingsItem(
                title = stringResource(R.string.settings_location),
                subtitle = Formatting.locationName(context, s.location),
                icon = Icons.Rounded.LocationOn,
                onClick = onOpenLocation,
            )
            SettingsItem(
                title = stringResource(R.string.settings_method),
                subtitle = stringResource(s.method.labelRes),
                icon = Icons.Rounded.Calculate,
                onClick = { dialog = SettingsDialog.METHOD },
            )

            HorizontalDivider(Modifier.padding(top = Spacing.xs))
            SectionHeader(stringResource(R.string.section_reminders))
            SwitchSettingsItem(
                title = stringResource(R.string.settings_friday),
                subtitle = stringResource(R.string.settings_friday_desc),
                icon = Icons.Rounded.Mosque,
                checked = s.fridaySilentUntilJumuah,
                onCheckedChange = viewModel::setFridaySilent,
            )
            SwitchSettingsItem(
                title = stringResource(R.string.settings_snooze),
                subtitle = stringResource(R.string.settings_snooze_desc, formatNumber(s.snoozeMinutes)),
                icon = Icons.Rounded.Snooze,
                checked = s.snoozeEnabled,
                onCheckedChange = viewModel::setSnooze,
            )
            SwitchSettingsItem(
                title = stringResource(R.string.settings_override_dnd),
                subtitle = stringResource(R.string.settings_override_dnd_desc),
                icon = Icons.Rounded.DoNotDisturbOn,
                checked = s.overrideDnd,
                onCheckedChange = { on ->
                    viewModel.setOverrideDnd(on)
                    if (on && !dndAccess) SystemSettings.openDndAccessSettings(context)
                },
            )
            if (s.overrideDnd && !dndAccess) {
                SettingsItem(
                    title = stringResource(R.string.settings_dnd_access_needed),
                    subtitleColor = MaterialTheme.colorScheme.error,
                    onClick = { SystemSettings.openDndAccessSettings(context) },
                )
            }

            HorizontalDivider(Modifier.padding(top = Spacing.xs))
            SectionHeader(stringResource(R.string.section_status))
            SwitchSettingsItem(
                title = stringResource(R.string.settings_status),
                subtitle = stringResource(R.string.settings_status_desc),
                icon = Icons.Rounded.Timer,
                checked = s.statusNotification,
                onCheckedChange = viewModel::setStatusNotification,
            )
            if (s.statusNotification) {
                SettingsItem(
                    title = stringResource(R.string.settings_iqama),
                    subtitle = stringResource(R.string.settings_iqama_desc),
                    icon = Icons.Rounded.Groups,
                    onClick = { dialog = SettingsDialog.IQAMA },
                )
            }

            HorizontalDivider(Modifier.padding(top = Spacing.xs))
            SectionHeader(stringResource(R.string.section_display))
            SettingsItem(
                title = stringResource(R.string.settings_language),
                subtitle = stringResource(LANGUAGES.first { it.first == s.languageTag }.second),
                icon = Icons.Rounded.Language,
                onClick = { dialog = SettingsDialog.LANGUAGE },
            )
            SettingsItem(
                title = stringResource(R.string.settings_theme),
                subtitle = stringResource(s.theme.labelRes),
                icon = Icons.Rounded.Brightness6,
                onClick = { dialog = SettingsDialog.THEME },
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SwitchSettingsItem(
                    title = stringResource(R.string.settings_dynamic),
                    subtitle = stringResource(R.string.settings_dynamic_desc),
                    icon = Icons.Rounded.Palette,
                    checked = s.dynamicColor,
                    onCheckedChange = viewModel::setDynamicColor,
                )
            }
            SwitchSettingsItem(
                title = stringResource(R.string.settings_arabic_digits),
                subtitle = stringResource(R.string.settings_arabic_digits_desc),
                icon = Icons.Rounded.Numbers,
                checked = s.arabicDigits,
                onCheckedChange = viewModel::setArabicDigits,
            )
            SettingsItem(
                title = stringResource(R.string.settings_hijri_offset),
                subtitle = stringResource(R.string.settings_hijri_offset_value, formatSigned(s.hijriOffsetDays)),
                icon = Icons.Rounded.CalendarMonth,
                onClick = { dialog = SettingsDialog.HIJRI },
            )

            HorizontalDivider(Modifier.padding(top = Spacing.xs))
            SectionHeader(stringResource(R.string.section_reliability))
            SettingsItem(
                title = stringResource(R.string.settings_reliability),
                subtitle = stringResource(R.string.settings_reliability_desc),
                icon = Icons.Rounded.VerifiedUser,
                onClick = onOpenReliability,
            )

            HorizontalDivider(Modifier.padding(top = Spacing.xs))
            SectionHeader(stringResource(R.string.section_about))
            SettingsItem(
                title = stringResource(R.string.settings_about),
                subtitle = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                icon = Icons.Rounded.Info,
                showChevron = false,
                onClick = { dialog = SettingsDialog.ABOUT },
            )
        }

        when (dialog) {
            SettingsDialog.METHOD -> ChoiceDialog(
                title = R.string.settings_method,
                options = CalculationMethodType.entries,
                selected = s.method,
                label = { stringResource(it.labelRes) },
                description = { stringResource(it.descriptionRes) },
                onSelect = viewModel::setMethod,
                onDismiss = { dialog = null },
            )
            SettingsDialog.THEME -> ChoiceDialog(
                title = R.string.settings_theme,
                options = ThemeMode.entries,
                selected = s.theme,
                label = { stringResource(it.labelRes) },
                onSelect = viewModel::setTheme,
                onDismiss = { dialog = null },
            )
            SettingsDialog.LANGUAGE -> ChoiceDialog(
                title = R.string.settings_language,
                options = LANGUAGES.map { it.first },
                selected = s.languageTag,
                label = { tag -> stringResource(LANGUAGES.first { it.first == tag }.second) },
                onSelect = { tag ->
                    viewModel.setLanguage(tag)
                    // Recreates the activity in the new language (and mirrors RTL for Arabic).
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                },
                onDismiss = { dialog = null },
            )
            SettingsDialog.HIJRI -> ChoiceDialog(
                title = R.string.settings_hijri_offset,
                options = (-2..2).toList(),
                selected = s.hijriOffsetDays,
                label = { stringResource(R.string.settings_hijri_offset_value, formatSigned(it)) },
                onSelect = viewModel::setHijriOffset,
                onDismiss = { dialog = null },
            )
            SettingsDialog.IQAMA -> IqamaDialog(
                settings = s,
                onChange = viewModel::setIqama,
                onDismiss = { dialog = null },
            )
            SettingsDialog.ABOUT -> AlertDialog(
                onDismissRequest = { dialog = null },
                confirmButton = { TextButton(onClick = { dialog = null }) { Text(stringResource(R.string.ok)) } },
                title = { Text(stringResource(R.string.app_name)) },
                text = { Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium) },
            )
            null -> Unit
        }
    }
}

@Composable
private fun <T> ChoiceDialog(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    description: (@Composable (T) -> String)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
        title = { Text(stringResource(title)) },
        text = {
            Column(
                Modifier
                    .selectableGroup()
                    .verticalScroll(rememberScrollState()),
            ) {
                options.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(selected = option == selected, role = Role.RadioButton) {
                                onSelect(option)
                                onDismiss()
                            }
                            .padding(vertical = Spacing.xxs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = option == selected, onClick = null)
                        Column(Modifier.padding(start = Spacing.s)) {
                            Text(label(option), style = MaterialTheme.typography.bodyLarge)
                            if (description != null) {
                                Text(
                                    description(option),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        },
    )
}

/** One −/+ row per obligatory prayer; changes apply immediately. */
@Composable
private fun IqamaDialog(settings: AppSettings, onChange: (Prayer, Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.sheet_done)) } },
        title = { Text(stringResource(R.string.settings_iqama)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    stringResource(R.string.settings_iqama_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Prayer.obligatory.forEach { prayer ->
                    val name = stringResource(prayer.labelRes)
                    val minutes = settings.iqama(prayer)
                    val less = stringResource(R.string.iqama_less, name)
                    val more = stringResource(R.string.iqama_more, name)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = { onChange(prayer, minutes - 1) },
                            enabled = minutes > 0,
                            modifier = Modifier.semantics { contentDescription = less },
                        ) { Icon(Icons.Rounded.Remove, contentDescription = null) }
                        Text(
                            if (minutes == 0) stringResource(R.string.reminder_off)
                            else stringResource(R.string.iqama_minutes, formatNumber(minutes)),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(min = 64.dp),
                        )
                        IconButton(
                            onClick = { onChange(prayer, minutes + 1) },
                            enabled = minutes < AppSettings.MAX_IQAMA,
                            modifier = Modifier.semantics { contentDescription = more },
                        ) { Icon(Icons.Rounded.Add, contentDescription = null) }
                    }
                }
                Text(
                    stringResource(R.string.iqama_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        },
    )
}
