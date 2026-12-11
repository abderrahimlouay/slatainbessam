package com.blueprintdesign.prayerreminder.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.ui.theme.LocalArabicDigits
import com.blueprintdesign.prayerreminder.ui.theme.LocalReduceMotion
import java.time.Duration

/**
 * HH:MM:SS countdown with tabular digits. Each changing digit slides softly (250 ms) unless the user
 * disabled animations. TalkBack reads [accessibilityLabel] (hours and minutes) instead of every tick.
 */
@Composable
fun CountdownText(
    remaining: Duration,
    accessibilityLabel: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayMedium,
    color: Color = Color.Unspecified,
) {
    val arabic = LocalArabicDigits.current
    val total = remaining.seconds.coerceAtLeast(0)
    val text = listOf(total / 3600, (total % 3600) / 60, total % 60)
        .joinToString(":") { Formatting.twoDigits(it, arabic) }
    val reduceMotion = LocalReduceMotion.current
    // Clock digits always read left-to-right, even in Arabic.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier.clearAndSetSemantics { contentDescription = accessibilityLabel }) {
            text.forEach { ch ->
                if (reduceMotion || !ch.isDigit()) {
                    Text(ch.toString(), style = style, color = color)
                } else {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            (slideInVertically(tween(250)) { -it / 3 } + fadeIn(tween(250)))
                                .togetherWith(slideOutVertically(tween(250)) { it / 3 } + fadeOut(tween(200)))
                        },
                        label = "digit",
                    ) { digit -> Text(digit.toString(), style = style, color = color) }
                }
            }
        }
    }
}
