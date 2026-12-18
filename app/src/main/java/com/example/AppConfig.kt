package com.example

import android.net.Uri

object AppConfig {
    const val HOME_URL = "https://coinring-legends.base44.app"
    const val ALLOWED_HOST = "coinring-legends.base44.app"
    const val PREFS_NAME = "coinring_legends_prefs"
    const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
    const val EXTRA_TARGET_URL = "extra_target_url"

    fun isAllowedHost(url: String?): Boolean {
        val host = url?.let { runCatching { Uri.parse(it).host?.lowercase() }.getOrNull() }
            ?: return false
        return host == ALLOWED_HOST || host.endsWith(".$ALLOWED_HOST")
    }

    /**
     * Allow staying in WebView for base44 app routes and standard OAuth login flows
     * while sending unrelated external sites to the user's default browser.
     */
    fun shouldOpenInWebView(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        return host == ALLOWED_HOST ||
            host.endsWith(".$ALLOWED_HOST") ||
            host == "base44.app" ||
            host.endsWith(".base44.app") ||
            host == "base44.com" ||
            host.endsWith(".base44.com") ||
            host == "accounts.google.com" ||
            host.endsWith(".supabase.co") ||
            host.endsWith(".auth0.com") ||
            host.endsWith(".clerk.accounts.dev") ||
            host.endsWith(".stripe.com") ||
            host.endsWith(".paypal.com")
    }
}
