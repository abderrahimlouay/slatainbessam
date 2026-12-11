package com.blueprintdesign.prayerreminder.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.semantics.semantics
import com.blueprintdesign.prayerreminder.ui.theme.Spacing

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, horizontalPadding: Dp = Spacing.m) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(start = horizontalPadding, end = horizontalPadding, top = Spacing.l, bottom = Spacing.xs)
            .semantics { heading() },
    )
}
