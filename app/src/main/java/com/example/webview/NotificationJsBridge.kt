package com.example.webview

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.example.AppConfig
import com.example.util.NotificationHelper

/**
 * Origin-validated JavaScript bridge exposing native Android notifications
 * strictly to coinring-legends.base44.app pages.
 */
class NotificationJsBridge(
    private val context: Context,
    private val webViewProvider: () -> WebView?,
    private val onRequestNotificationPermission: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun showNotification(title: String?, body: String?, targetUrl: String?) {
        mainHandler.post {
            val currentUrl = webViewProvider()?.url
            if (!AppConfig.isAllowedHost(currentUrl)) return@post
            NotificationHelper.showNotification(
                context = context,
                title = title.orEmpty(),
                body = body.orEmpty(),
                targetUrl = targetUrl,
            )
        }
    }

    @JavascriptInterface
    fun isNotificationPermissionGranted(): Boolean =
        NotificationHelper.hasNotificationPermission(context)

    @JavascriptInterface
    fun requestNotificationPermission() {
        mainHandler.post {
            val currentUrl = webViewProvider()?.url
            if (!AppConfig.isAllowedHost(currentUrl)) return@post
            onRequestNotificationPermission()
        }
    }

    companion object {
        const val BRIDGE_NAME = "CoinRingApp"

        /**
         * Lightweight Web Notification API shim injected strictly for the allowed host
         * so standard web `new Notification(title, options)` calls deliver native alerts.
         */
        val WEB_NOTIFICATION_SHIM_JS = """
            (function() {
              if (window.__coinRingNotifyBridgeInstalled) return;
              window.__coinRingNotifyBridgeInstalled = true;
              if (!window.$BRIDGE_NAME) return;

              function NativeNotification(title, options) {
                var body = (options && options.body) ? String(options.body) : '';
                var url = (options && options.data && options.data.url) ? String(options.data.url) : window.location.href;
                try {
                  window.$BRIDGE_NAME.showNotification(String(title || ''), body, url);
                } catch (e) {}
                this.title = String(title || '');
                this.body = body;
                this.close = function() {};
              }

              Object.defineProperty(NativeNotification, 'permission', {
                get: function() {
                  try {
                    return window.$BRIDGE_NAME.isNotificationPermissionGranted() ? 'granted' : 'default';
                  } catch (e) {
                    return 'default';
                  }
                }
              });

              NativeNotification.requestPermission = function(callback) {
                try {
                  if (!window.$BRIDGE_NAME.isNotificationPermissionGranted()) {
                    window.$BRIDGE_NAME.requestNotificationPermission();
                  }
                } catch (e) {}
                var result = NativeNotification.permission;
                if (typeof callback === 'function') callback(result);
                return Promise.resolve(result);
              };

              window.Notification = NativeNotification;
            })();
        """.trimIndent()
    }
}
