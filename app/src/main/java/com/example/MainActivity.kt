package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.example.ui.CoinRingScreen
import com.example.ui.theme.CoinRingLegendsTheme
import com.example.util.NotificationHelper
import com.example.util.SeasonalIconManager
import com.example.util.WebsiteUpdateChecker

class MainActivity : ComponentActivity() {

    private val targetUrlState = mutableStateOf(AppConfig.HOME_URL)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        runCatching { SeasonalIconManager.applySeasonalLauncherIcon(this) }
        runCatching { WebsiteUpdateChecker.schedulePeriodicCheck(this) }
        targetUrlState.value = extractTargetUrl(intent)

        setContent {
            CoinRingLegendsTheme {
                CoinRingScreen(initialUrl = targetUrlState.value)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        targetUrlState.value = extractTargetUrl(intent)
    }

    override fun onResume() {
        super.onResume()
        runCatching { SeasonalIconManager.applySeasonalLauncherIcon(this) }
    }

    private fun extractTargetUrl(intent: Intent?): String {
        val fromExtra = intent?.getStringExtra(AppConfig.EXTRA_TARGET_URL)
        if (!fromExtra.isNullOrBlank() && AppConfig.shouldOpenInWebView(fromExtra)) {
            return fromExtra
        }
        val fromData = intent?.dataString
        if (!fromData.isNullOrBlank() && AppConfig.shouldOpenInWebView(fromData)) {
            return fromData
        }
        return AppConfig.HOME_URL
    }
}
