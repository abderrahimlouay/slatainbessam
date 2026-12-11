package com.blueprintdesign.prayerreminder.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.ui.theme.AppShape
import com.blueprintdesign.prayerreminder.ui.theme.HeroTint
import com.blueprintdesign.prayerreminder.ui.theme.LocalReduceMotion
import com.blueprintdesign.prayerreminder.ui.theme.SandGoldLight
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.theme.TABULAR_NUMS
import java.time.Duration

fun heroTintFor(prayer: Prayer): HeroTint = when (prayer) {
    Prayer.FAJR, Prayer.SUNRISE -> HeroTint.DAWN
    Prayer.DHUHR, Prayer.ASR -> HeroTint.DAY
    Prayer.MAGHRIB -> HeroTint.DUSK
    Prayer.ISHA -> HeroTint.NIGHT
}

/**
 * The large "next prayer" card: emerald gradient tinted by time of day, khatam pattern at 7% opacity,
 * prayer name, time and a live countdown. Lifts gently when the prayer is less than 15 minutes away.
 */
@Composable
fun HeroCard(
    label: String,
    prayerName: String,
    time: String,
    remaining: Duration,
    countdownDescription: String,
    locationName: String,
    tint: HeroTint,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val colorSpec = if (reduceMotion) snap() else tween<Color>(600)
    val start by animateColorAsState(tint.start, colorSpec, label = "heroStart")
    val end by animateColorAsState(tint.end, colorSpec, label = "heroEnd")
    val imminent = remaining < Duration.ofMinutes(15)
    val elevation by animateDpAsState(
        if (imminent) 8.dp else 2.dp,
        if (reduceMotion) snap() else tween(300),
        label = "heroElevation",
    )
    val onHero = Color.White

    Surface(shape = AppShape.heroCard, shadowElevation = elevation, color = Color.Transparent, modifier = modifier.fillMaxWidth()) {
        Box(Modifier.background(Brush.linearGradient(listOf(start, end)))) {
            IslamicPattern(Modifier.matchParentSize(), alpha = 0.07f)
            Column(
                Modifier.padding(Spacing.l),
                verticalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Text(label, style = MaterialTheme.typography.labelLarge, color = SandGoldLight)
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                    Text(
                        prayerName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = onHero,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() },
                    )
                    Text(
                        time,
                        style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                        color = onHero.copy(alpha = 0.9f),
                    )
                }
                CountdownText(
                    remaining = remaining,
                    accessibilityLabel = countdownDescription,
                    color = onHero,
                    style = MaterialTheme.typography.displayMedium,
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xxs)) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = onHero.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                    Text(locationName, style = MaterialTheme.typography.bodySmall, color = onHero.copy(alpha = 0.85f))
                }
            }
        }
    }
}
