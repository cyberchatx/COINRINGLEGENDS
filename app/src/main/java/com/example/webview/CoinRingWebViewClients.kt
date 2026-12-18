package com.example.webview

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.AppConfig
import com.example.ui.UploadRequest
import com.example.util.PermissionHelper

class CoinRingWebViewClient(
    private val context: Context,
    private val onPageStarted: (String) -> Unit,
    private val onPageFinished: (url: String, canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    private val onError: (isOffline: Boolean, description: String?) -> Unit,
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val uri = request?.url ?: return false
        return handleUri(uri)
    }

    private fun handleUri(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return false
        val urlString = uri.toString()

        return when (scheme) {
            "https" -> {
                if (AppConfig.shouldOpenInWebView(urlString)) {
                    false
                } else {
                    openExternally(uri)
                    true
                }
            }
            "http" -> {
                openExternally(uri)
                true
            }
            "intent" -> {
                runCatching {
                    val intent = Intent.parseUri(urlString, Intent.URI_INTENT_SCHEME).apply {
                        addCategory(Intent.CATEGORY_BROWSABLE)
                        component = null
                        selector = null
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (intent.resolveActivity(context.packageManager) != null) {
                        context.startActivity(intent)
                    } else {
                        val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                        if (!fallbackUrl.isNullOrBlank()) {
                            openExternally(Uri.parse(fallbackUrl))
                        }
                    }
                }
                true
            }
            "tel", "mailto", "sms", "geo", "whatsapp", "market" -> {
                openExternally(uri)
                true
            }
            else -> true
        }
    }

    private fun openExternally(uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (!url.isNullOrBlank()) {
            onPageStarted(url)
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        if (view != null && !url.isNullOrBlank()) {
            if (AppConfig.isAllowedHost(url)) {
                view.evaluateJavascript(NotificationJsBridge.WEB_NOTIFICATION_SHIM_JS, null)
            }
            runCatching { CookieManager.getInstance().flush() }
            onPageFinished(url, view.canGoBack(), view.canGoForward())
        }
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?,
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
            val offline = !PermissionHelper.isNetworkAvailable(context) ||
                error?.errorCode == ERROR_HOST_LOOKUP ||
                error?.errorCode == ERROR_CONNECT ||
                error?.errorCode == ERROR_TIMEOUT
            onError(offline, error?.description?.toString())
        }
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?,
    ) {
        // Strictly reject invalid SSL certificates
        handler?.cancel()
    }
}

class CoinRingWebChromeClient(
    private val context: Context,
    private val onProgressChanged: (Int) -> Unit,
    private val onGeolocationRequest: (origin: String, callback: GeolocationPermissions.Callback) -> Unit,
    private val onCameraPermissionRequest: (request: PermissionRequest) -> Unit,
    private val onFileChooserRequest: (
        filePathCallback: ValueCallback<Array<Uri>>,
        uploadRequest: UploadRequest,
    ) -> Unit,
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        onProgressChanged(newProgress.coerceIn(0, 100))
    }

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?,
    ) {
        if (origin == null || callback == null) {
            callback?.invoke(origin, false, false)
            return
        }
        if (PermissionHelper.isLocationGranted(context)) {
            callback.invoke(origin, true, false)
        } else {
            onGeolocationRequest(origin, callback)
        }
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        if (request == null) return
        val requestedVideo = request.resources.contains(PermissionRequest.RESOURCE_VIDEO_CAPTURE)
        if (!requestedVideo) {
            request.deny()
            return
        }
        if (!AppConfig.shouldOpenInWebView(request.origin?.toString())) {
            request.deny()
            return
        }
        if (PermissionHelper.isCameraGranted(context)) {
            request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
        } else {
            onCameraPermissionRequest(request)
        }
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?,
    ): Boolean {
        if (filePathCallback == null) return false
        val acceptTypes = fileChooserParams?.acceptTypes
            ?.filter { it.isNotBlank() }
            ?.ifEmpty { listOf("*/*") }
            ?: listOf("*/*")
        val allowMultiple = fileChooserParams?.mode == FileChooserParams.MODE_OPEN_MULTIPLE
        val captureEnabled = fileChooserParams?.isCaptureEnabled == true

        onFileChooserRequest(
            filePathCallback,
            UploadRequest(
                acceptTypes = acceptTypes,
                allowMultiple = allowMultiple,
                captureEnabled = captureEnabled,
            ),
        )
        return true
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?,
    ): Boolean {
        val parentWebView = view ?: return false
        val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false

        // Open target="_blank" links cleanly in the main WebView (allowed hosts) or external browser
        val tempWebView = WebView(context).apply {
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    v: WebView?,
                    req: WebResourceRequest?,
                ): Boolean {
                    val uri = req?.url ?: return true
                    val urlString = uri.toString()
                    if (AppConfig.shouldOpenInWebView(urlString)) {
                        parentWebView.loadUrl(urlString)
                    } else {
                        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                    v?.destroy()
                    return true
                }
            }
        }
        transport.webView = tempWebView
        resultMsg.sendToTarget()
        return true
    }
}
