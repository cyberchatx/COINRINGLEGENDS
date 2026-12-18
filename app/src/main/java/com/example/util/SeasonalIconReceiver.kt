package com.example.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Updates the launcher icon automatically when the date, time, or timezone changes
 * or after an app update, and re-schedules periodic website update checks.
 */
class SeasonalIconReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_BOOT_COMPLETED
        ) {
            runCatching { SeasonalIconManager.applySeasonalLauncherIcon(context) }
            runCatching { WebsiteUpdateChecker.schedulePeriodicCheck(context) }
        }
    }
}
