package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R
import java.util.Calendar

/**
 * Manages the seasonal CoinRing Legends logo & launcher icon:
 * - Dec 1 through Dec 25 (inclusive): Christmas logo (image 1)
 * - Dec 26 through Nov 30: Standard logo (image 2)
 */
object SeasonalIconManager {
    private const val DEFAULT_ALIAS = "com.example.MainActivityDefault"
    private const val CHRISTMAS_ALIAS = "com.example.MainActivityChristmas"

    fun isChristmasSeason(calendar: Calendar = Calendar.getInstance()): Boolean {
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return month == Calendar.DECEMBER && day in 1..25
    }

    @DrawableRes
    fun currentLogoRes(calendar: Calendar = Calendar.getInstance()): Int =
        if (isChristmasSeason(calendar)) {
            R.drawable.ic_coinring_logo_christmas
        } else {
            R.drawable.ic_coinring_logo
        }

    fun applySeasonalLauncherIcon(context: Context): Boolean {
        val useChristmas = isChristmasSeason()
        val pm = context.packageManager
        val defaultComponent = ComponentName(context.packageName, DEFAULT_ALIAS)
        val christmasComponent = ComponentName(context.packageName, CHRISTMAS_ALIAS)

        val defaultState = pm.getComponentEnabledSetting(defaultComponent)
        val christmasState = pm.getComponentEnabledSetting(christmasComponent)

        val alreadyChristmas = christmasState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED &&
            defaultState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        val alreadyDefault = (defaultState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
            defaultState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT) &&
            (christmasState == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                christmasState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

        if (useChristmas && alreadyChristmas) return true
        if (!useChristmas && alreadyDefault) return false

        // Always enable target alias FIRST before disabling the old alias
        if (useChristmas) {
            pm.setComponentEnabledSetting(
                christmasComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            pm.setComponentEnabledSetting(
                defaultComponent,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        } else {
            pm.setComponentEnabledSetting(
                defaultComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
            pm.setComponentEnabledSetting(
                christmasComponent,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
        return useChristmas
    }
}
