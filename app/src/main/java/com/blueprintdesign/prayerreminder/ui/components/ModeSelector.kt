package com.blueprintdesign.prayerreminder.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blueprintdesign.prayerreminder.common.labelRes
import com.blueprintdesign.prayerreminder.common.shortLabelRes
import com.blueprintdesign.prayerreminder.domain.model.ReminderMode

/** Segmented button for the four reminder modes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModeSelector(
    selected: ReminderMode,
    onSelect: (ReminderMode) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val modes = ReminderMode.entries
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        modes.forEachIndexed { index, mode ->
            val fullLabel = stringResource(mode.labelRes)
            SegmentedButton(
                selected = mode == selected,
                onClick = { onSelect(mode) },
                enabled = enabled,
                shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                icon = { Icon(ModeIcons.forMode(mode), contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.semantics { contentDescription = fullLabel },
            ) {
                Text(stringResource(mode.shortLabelRes), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
