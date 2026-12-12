package com.blueprintdesign.prayerreminder.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.blueprintdesign.prayerreminder.MainActivity
import com.blueprintdesign.prayerreminder.R
import com.blueprintdesign.prayerreminder.common.Formatting
import com.blueprintdesign.prayerreminder.common.labelResOn
import com.blueprintdesign.prayerreminder.common.withAppLanguage
import com.blueprintdesign.prayerreminder.data.SettingsRepository
import com.blueprintdesign.prayerreminder.domain.calc.PrayerTimesCalculator
import com.blueprintdesign.prayerreminder.domain.reminder.NextReminderFinder
import com.blueprintdesign.prayerreminder.di.ApplicationScope
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun settingsRepository(): SettingsRepository
    fun calculator(): PrayerTimesCalculator
    fun widgetUpdater(): WidgetUpdater
    @ApplicationScope fun applicationScope(): CoroutineScope
}

/** Bumped by [WidgetUpdater] before each update so a running widget session reloads its data. */
internal val REFRESH_STAMP = longPreferencesKey("refresh_stamp")

private data class WidgetData(val label: String, val prayer: String, val time: String, val location: String)

/** Home-screen widget: next prayer and its time, on the brand emerald gradient. Tapping opens the app. */
class PrayerWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(COMPACT, REGULAR))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val initial = load(context)
        provideContent {
            // A session outlives single updates, so reload whenever WidgetUpdater bumps the stamp;
            // otherwise an update would recompose with data loaded when the session started.
            val stamp = currentState(REFRESH_STAMP)
            val data by produceState(initial, stamp) { value = load(context) }
            Content(data)
        }
    }

    private suspend fun load(context: Context): WidgetData {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        val settings = entry.settingsRepository().current()
        val calculator = entry.calculator()
        val zone = ZoneId.of(settings.location.zoneId)
        val now = ZonedDateTime.now(zone)
        val day = { d: java.time.LocalDate -> calculator.compute(d, settings.location, settings.method, settings.adjustments) }
        val (prayer, time) = NextReminderFinder.nextPrayer(now, day(now.toLocalDate()), day(now.toLocalDate().plusDays(1)))
        val localized = context.withAppLanguage(settings.languageTag)
        return WidgetData(
            label = localized.getString(R.string.home_next_prayer),
            prayer = localized.getString(prayer.labelResOn(time.toLocalDate())),
            time = Formatting.time(localized, time, settings.arabicDigits),
            location = Formatting.locationName(localized, settings.location),
        )
    }

    @androidx.compose.runtime.Composable
    private fun Content(data: WidgetData) {
        val white = ColorProvider(Color.White)
        val gold = ColorProvider(Color(0xFFE3C47A))
        val compact = LocalSize.current.height < REGULAR.height
        val modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.widget_background))
            .padding(horizontal = 16.dp, vertical = if (compact) 8.dp else 16.dp)
            .clickable(actionStartActivity<MainActivity>())
            .semantics { contentDescription = "${data.label}: ${data.prayer}, ${data.time}" }

        if (compact) {
            Row(modifier, verticalAlignment = Alignment.CenterVertically) {
                Column(GlanceModifier.defaultWeight()) {
                    Text(data.label, style = TextStyle(color = gold, fontSize = 12.sp))
                    Text(data.prayer, style = TextStyle(color = white, fontSize = 18.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                }
                Spacer(GlanceModifier.width(8.dp))
                Text(data.time, style = TextStyle(color = white, fontSize = 24.sp, fontWeight = FontWeight.Medium))
            }
        } else {
            Column(modifier, verticalAlignment = Alignment.CenterVertically) {
                Text(data.label, style = TextStyle(color = gold, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(4.dp))
                Text(data.prayer, style = TextStyle(color = white, fontSize = 22.sp, fontWeight = FontWeight.Bold), maxLines = 1)
                Text(data.time, style = TextStyle(color = white, fontSize = 32.sp, fontWeight = FontWeight.Medium))
                Spacer(GlanceModifier.height(4.dp))
                Text(data.location, style = TextStyle(color = ColorProvider(Color(0xD9FFFFFF)), fontSize = 12.sp), maxLines = 1)
            }
        }
    }

    private companion object {
        val COMPACT = DpSize(110.dp, 60.dp)
        val REGULAR = DpSize(180.dp, 110.dp)
    }
}

class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerWidget()

    /**
     * Also runs when the widget is first added and on the periodic refresh, so the
     * next-prayer refresh alarm is armed even if reminders are never rescheduled.
     */
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // Glance's onUpdate already holds goAsync(), so run in the app scope instead.
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
        entry.applicationScope().launch { runCatching { entry.widgetUpdater().requestUpdate() } }
    }
}
