package com.blueprintdesign.prayerreminder.ui.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.ui.theme.AppShape
import com.blueprintdesign.prayerreminder.ui.theme.SandGold
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.util.formatNumber
import kotlin.math.abs
import kotlin.math.roundToInt

private const val ALIGNED_TOLERANCE = 5f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(onBack: () -> Unit, viewModel: QiblaViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.qibla_title)) },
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
        val ui = state ?: return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(Spacing.m),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            Text(
                stringResource(R.string.qibla_bearing, formatNumber(ui.qiblaBearing.roundToInt())),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                stringResource(R.string.qibla_distance, formatNumber(ui.distanceKm)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!ui.sensorAvailable) {
                Text(stringResource(R.string.qibla_no_sensor), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                return@Column
            }

            val relative = ui.relativeAngle
            val aligned = relative != null && abs(relative) <= ALIGNED_TOLERANCE
            val haptics = LocalHapticFeedback.current
            LaunchedEffect(aligned) { if (aligned) haptics.performHapticFeedback(HapticFeedbackType.Confirm) }

            val directionText = if (relative != null) {
                stringResource(
                    R.string.qibla_needle_cd,
                    formatNumber(abs(relative).roundToInt()),
                    stringResource(if (relative < 0) R.string.qibla_left else R.string.qibla_right),
                )
            } else {
                ""
            }
            CompassDial(
                heading = ui.heading ?: 0f,
                qiblaBearing = ui.qiblaBearing.toFloat(),
                aligned = aligned,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .semantics { contentDescription = directionText },
            )
            Text(
                if (aligned) stringResource(R.string.qibla_aligned) else directionText,
                style = MaterialTheme.typography.titleMedium,
                color = if (aligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            if (ui.needsCalibration) {
                Surface(shape = AppShape.row, color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        stringResource(R.string.qibla_calibrate),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(Spacing.m),
                    )
                }
            }
            Text(
                stringResource(R.string.qibla_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** Dial rotates with the phone (north marker stays north); the gold needle points to the Qibla. */
@Composable
private fun CompassDial(heading: Float, qiblaBearing: Float, aligned: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            val c = center
            drawCircle(colors.surfaceVariant, radius = r)
            drawCircle(if (aligned) colors.primary else colors.outlineVariant, radius = r, style = Stroke(width = 3.dp.toPx()))
            rotate(-heading, c) {
                for (i in 0 until 72) {
                    val major = i % 18 == 0
                    val len = if (major) 16.dp.toPx() else if (i % 2 == 0) 9.dp.toPx() else 5.dp.toPx()
                    rotate(i * 5f, c) {
                        drawLine(
                            color = if (major) colors.onSurface else colors.onSurfaceVariant,
                            start = Offset(c.x, c.y - r + 6.dp.toPx()),
                            end = Offset(c.x, c.y - r + 6.dp.toPx() + len),
                            strokeWidth = (if (major) 2.5f else 1.2f).dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
                // North marker.
                val north = Path().apply {
                    moveTo(c.x, c.y - r + 26.dp.toPx())
                    lineTo(c.x - 8.dp.toPx(), c.y - r + 42.dp.toPx())
                    lineTo(c.x + 8.dp.toPx(), c.y - r + 42.dp.toPx())
                    close()
                }
                drawPath(north, colors.error)
                // Qibla needle.
                rotate(qiblaBearing, c) {
                    val tip = Offset(c.x, c.y - r * 0.72f)
                    drawLine(SandGold, c, tip, strokeWidth = 6.dp.toPx(), cap = StrokeCap.Round)
                    val kaaba = 18.dp.toPx()
                    drawRect(
                        color = colors.onSurface,
                        topLeft = Offset(tip.x - kaaba / 2, tip.y - kaaba),
                        size = androidx.compose.ui.geometry.Size(kaaba, kaaba),
                    )
                    drawLine(SandGold, Offset(tip.x - kaaba / 2, tip.y - kaaba * 0.7f), Offset(tip.x + kaaba / 2, tip.y - kaaba * 0.7f), strokeWidth = 2.dp.toPx())
                }
            }
            drawCircle(colors.primary, radius = 7.dp.toPx(), center = c)
            // Fixed "phone top" marker.
            drawLine(colors.primary, Offset(c.x, c.y - r - 2.dp.toPx()), Offset(c.x, c.y - r + 14.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        }
    }
}
