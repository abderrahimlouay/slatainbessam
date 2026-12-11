package com.blueprintdesign.prayerreminder.widget

import javax.inject.Inject
import javax.inject.Singleton

/** Refreshes home-screen widgets. (Glance implementation added with the widget in step 4.) */
@Singleton
class WidgetUpdater @Inject constructor() {
    suspend fun requestUpdate() = Unit
}
