package com.blueprintdesign.prayerreminder.ui.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.labelRes
import com.blueprintdesign.prayerreminder.domain.model.Prayer
import com.blueprintdesign.prayerreminder.ui.theme.AppShape
import com.blueprintdesign.prayerreminder.ui.theme.LocalArabicDigits
import com.blueprintdesign.prayerreminder.ui.theme.Spacing
import com.blueprintdesign.prayerreminder.ui.theme.TABULAR_NUMS
import com.blueprintdesign.prayerreminder.ui.util.formatNumber
import com.blueprintdesign.prayerreminder.ui.util.formatTime
import com.blueprintdesign.prayerreminder.common.Formatting
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(onBack: () -> Unit, viewModel: TimetableViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.timetable_title)) },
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
        val ui = state
        if (ui == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            return@Scaffold
        }
        val locale = LocalConfiguration.current.locales[0]
        val context = LocalContext.current
        val resources = LocalResources.current
        val arabic = LocalArabicDigits.current
        // Columns widen with the font scale so 200% text never clips; the table then scrolls sideways.
        val fontScale = LocalDensity.current.fontScale
        val dayWidth = 56.dp * fontScale
        val timeWidth = 60.dp * fontScale
        val columns = Prayer.entries
        val tableWidth = dayWidth + timeWidth * columns.size + Spacing.m * 2

        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = viewModel::previousMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = stringResource(R.string.timetable_prev_month))
                }
                Text(
                    Formatting.digits(DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(ui.month), arabic),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                )
                IconButton(onClick = viewModel::nextMonth) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = stringResource(R.string.timetable_next_month))
                }
            }

            val listState = rememberLazyListState()
            LaunchedEffect(ui.month) {
                val todayIndex = ui.days.indexOfFirst { it.date == ui.today }
                listState.scrollToItem((todayIndex - 3).coerceAtLeast(0))
            }
            Box(
                Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
            ) {
                Column(Modifier.width(tableWidth)) {
                    Row(
                        Modifier
                            .padding(horizontal = Spacing.m)
                            .heightIn(min = 40.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HeaderCell(stringResource(R.string.timetable_day), dayWidth)
                        columns.forEach { HeaderCell(stringResource(it.labelRes), timeWidth) }
                    }
                    HorizontalDivider()
                    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
                        items(ui.days, key = { it.date.toEpochDay() }) { day ->
                            val isToday = day.date == ui.today
                            val dayName = DateTimeFormatter.ofPattern("EEE", locale).format(day.date)
                            val rowDescription = buildString {
                                append(DateTimeFormatter.ofPattern("EEEE d MMMM", locale).format(day.date))
                                columns.forEach { p -> append(", "); append(resources.getString(p.labelRes)); append(' '); append(Formatting.time(context, day[p], arabic)) }
                            }
                            Row(
                                Modifier
                                    .padding(horizontal = Spacing.xs)
                                    .then(
                                        if (isToday) Modifier.background(MaterialTheme.colorScheme.primaryContainer, AppShape.row) else Modifier,
                                    )
                                    .padding(horizontal = Spacing.xs)
                                    .heightIn(min = 48.dp)
                                    .semantics(mergeDescendants = true) { contentDescription = rowDescription },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val color = if (isToday) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                val weight = if (isToday) FontWeight.SemiBold else FontWeight.Normal
                                Column(Modifier.width(dayWidth)) {
                                    Text(formatNumber(day.date.dayOfMonth), style = MaterialTheme.typography.titleSmall, color = color, fontWeight = weight)
                                    Text(dayName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                columns.forEach { p ->
                                    Text(
                                        formatTime(day[p]),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_NUMS),
                                        color = if (p == Prayer.SUNRISE) MaterialTheme.colorScheme.onSurfaceVariant else color,
                                        fontWeight = weight,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(timeWidth),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCell(text: String, width: Dp) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        maxLines = 2,
        modifier = Modifier.width(width).padding(horizontal = 2.dp),
    )
}
