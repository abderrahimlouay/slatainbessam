package com.blueprintdesign.prayerreminder.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.ui.components.IslamicPattern
import com.blueprintdesign.prayerreminder.ui.components.ModeIcons
import com.blueprintdesign.prayerreminder.ui.reliability.ReliabilityChecklist
import com.blueprintdesign.prayerreminder.ui.reliability.ReliabilityViewModel
import com.blueprintdesign.prayerreminder.ui.theme.AppShape
import com.blueprintdesign.prayerreminder.ui.theme.LocalReduceMotion
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.util.formatNumber

private const val STEPS = 3

/** Three steps: welcome → location → permissions. */
@Composable
fun OnboardingScreen(
    onChangeLocation: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
    reliabilityViewModel: ReliabilityViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = step > 0) { step-- }
    val reduceMotion = LocalReduceMotion.current

    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(Spacing.l),
        ) {
            val stepLabel = stringResource(R.string.onb_step, formatNumber(step + 1), formatNumber(STEPS))
            Text(stepLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LinearProgressIndicator(
                progress = { (step + 1) / STEPS.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.xs),
            )
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reduceMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                    else fadeIn(tween(250)) togetherWith fadeOut(tween(200))
                },
                label = "onboardingStep",
                modifier = Modifier.weight(1f),
            ) { current ->
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = Spacing.l),
                    verticalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    when (current) {
                        0 -> WelcomeStep()
                        1 -> LocationStep(viewModel, onChangeLocation)
                        else -> PermissionsStep(reliabilityViewModel)
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (step > 0) {
                    TextButton(onClick = { step-- }) { Text(stringResource(R.string.back)) }
                }
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = { if (step < STEPS - 1) step++ else viewModel.finish() },
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(stringResource(if (step < STEPS - 1) R.string.onb_next else R.string.onb_start))
                }
            }
        }
    }
}

@Composable
private fun WelcomeStep() {
    Surface(shape = AppShape.heroCard, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().heightIn(min = 160.dp), contentAlignment = Alignment.Center) {
            IslamicPattern(Modifier.matchParentSize(), alpha = 0.08f)
            Icon(
                ModeIcons.BellVibrate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(72.dp),
            )
        }
    }
    Text(
        stringResource(R.string.onb_welcome_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.onb_welcome_body), style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun LocationStep(viewModel: OnboardingViewModel, onChangeLocation: () -> Unit) {
    val location by viewModel.location.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Text(
        stringResource(R.string.onb_location_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.onb_location_body), style = MaterialTheme.typography.bodyLarge)
    location?.let { loc ->
        Surface(shape = AppShape.row, tonalElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier.padding(Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.s),
            ) {
                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    Formatting.locationName(context, loc),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = onChangeLocation) { Text(stringResource(R.string.onb_change)) }
            }
        }
    }
}

@Composable
private fun PermissionsStep(viewModel: ReliabilityViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    Text(
        stringResource(R.string.onb_permissions_title),
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.semantics { heading() },
    )
    Text(stringResource(R.string.onb_permissions_body), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Start)
    state.checks?.let { ReliabilityChecklist(it, includeAdvanced = false, onChanged = viewModel::refresh) }
}
