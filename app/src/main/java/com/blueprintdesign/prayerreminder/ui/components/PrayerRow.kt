package com.blueprintdesign.prayerreminder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.labelRes
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode
import com.blueprintdesign.prayerreminder.ui.theme.AppShape
import com.blueprintdesign.prayerreminder.ui.theme.LocalReduceMotion
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.theme.TABULAR_NUMS

/**
 * One prayer in today's list. The row opens the prayer's settings; the trailing icon is a
 * separate 48dp target that cycles the reminder mode.
 */
@Composable
fun PrayerRow(
    name: String,
    time: String,
    mode: ReminderMode,
    enabled: Boolean,
    isNext: Boolean,
    isPast: Boolean,
    onClick: () -> Unit,
    onModeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val spec = if (LocalReduceMotion.current) snap() else tween<androidx.compose.ui.graphics.Color>(250)
    val container by animateColorAsState(if (isNext) colors.primaryContainer else colors.surface, spec, label = "rowBg")
    val content by animateColorAsState(
        when {
            isNext -> colors.onPrimaryContainer
            isPast -> colors.onSurfaceVariant
            else -> colors.onSurface
        },
        spec,
        label = "rowFg",
    )
    val modeLabel = if (enabled) stringResource(mode.labelRes) else stringResource(R.string.reminder_off)
    val rowDescription = stringResource(R.string.home_row_cd, name, time)
    val settingsLabel = stringResource(R.string.home_open_settings_cd, name)

    Surface(
        onClick = onClick,
        shape = AppShape.row,
        color = container,
        contentColor = content,
        tonalElevation = if (isNext) 0.dp else 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$rowDescription. $settingsLabel" },
    ) {
        Row(
            Modifier
                .heightIn(min = 64.dp)
                .padding(start = Spacing.m, end = Spacing.xxs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            Text(
                time,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                fontWeight = if (isNext) FontWeight.SemiBold else FontWeight.Normal,
            )
            val modeDescription = stringResource(R.string.home_mode_cd, name, modeLabel)
            IconButton(onClick = onModeClick, modifier = Modifier.semantics { contentDescription = modeDescription }) {
                Icon(
                    imageVector = ModeIcons.forMode(if (enabled) mode else ReminderMode.SILENT),
                    contentDescription = null,
                    tint = if (isNext) colors.onPrimaryContainer else colors.primary,
                    modifier = Modifier.alpha(if (enabled) 1f else 0.38f),
                )
            }
        }
    }
}
