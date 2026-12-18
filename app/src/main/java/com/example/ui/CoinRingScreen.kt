package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.PermissionRequest
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.AppConfig
import com.example.R
import com.example.ui.components.CoinRingErrorView
import com.example.ui.components.CoinRingSplashOverlay
import com.example.ui.components.PermissionsCenterSheet
import com.example.ui.components.PermissionsOnboardingSheet
import com.example.ui.components.UploadSourceSheet
import com.example.util.CameraFileHelper
import com.example.util.NotificationHelper
import com.example.util.PermissionHelper
import com.example.util.SeasonalIconManager
import com.example.webview.CoinRingWebChromeClient
import com.example.webview.CoinRingWebViewClient
import com.example.webview.NotificationJsBridge
import kotlinx.coroutines.launch

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CoinRingScreen(
    initialUrl: String,
    viewModel: CoinRingViewModel = viewModel(),
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // Keep Android WebView callbacks outside the ViewModel to avoid leaking Activity/WebView refs
    val pendingFileCallback = remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val pendingCameraUri = remember { mutableStateOf<Uri?>(null) }
    val pendingGeolocation = remember {
        mutableStateOf<Pair<String, GeolocationPermissions.Callback>?>(null)
    }
    val pendingCameraPermissionRequest = remember { mutableStateOf<PermissionRequest?>(null) }
    val pendingCameraLaunchForUpload = remember { mutableStateOf(false) }

    fun deliverUploadResult(uris: Array<Uri>?) {
        pendingFileCallback.value?.onReceiveValue(uris)
        pendingFileCallback.value = null
        pendingCameraUri.value = null
        viewModel.setActiveUploadRequest(null)
    }

    fun showToastMessage(text: String) {
        coroutineScope.launch {
            snackbarHostState.showSnackbar(text)
        }
    }

    // --- Activity Result Launchers ---

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        val uri = pendingCameraUri.value
        if (success && uri != null) {
            deliverUploadResult(arrayOf(uri))
        } else {
            deliverUploadResult(null)
        }
    }

    fun launchCameraCapture() {
        runCatching {
            val photoUri = CameraFileHelper.createImageUri(context)
            pendingCameraUri.value = photoUri
            viewModel.setActiveUploadRequest(null)
            takePictureLauncher.launch(photoUri)
        }.onFailure {
            showToastMessage(context.getString(R.string.msg_camera_unavailable))
            deliverUploadResult(null)
        }
    }

    val singleMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        deliverUploadResult(uri?.let { arrayOf(it) })
    }

    val multiMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(),
    ) { uris ->
        deliverUploadResult(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    val singleDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        deliverUploadResult(uri?.let { arrayOf(it) })
    }

    val multiDocumentPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        deliverUploadResult(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    val onboardingPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.completeOnboarding()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissions()
        if (!granted) {
            showToastMessage(context.getString(R.string.msg_notification_denied))
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.refreshPermissions()
        pendingGeolocation.value?.let { (origin, callback) ->
            callback.invoke(origin, granted, false)
            pendingGeolocation.value = null
        }
        if (!granted) {
            showToastMessage(context.getString(R.string.msg_location_permission_denied))
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissions()
        pendingCameraPermissionRequest.value?.let { request ->
            if (granted) {
                request.grant(arrayOf(PermissionRequest.RESOURCE_VIDEO_CAPTURE))
            } else {
                request.deny()
            }
            pendingCameraPermissionRequest.value = null
        }
        if (pendingCameraLaunchForUpload.value) {
            pendingCameraLaunchForUpload.value = false
            if (granted) {
                launchCameraCapture()
            } else {
                showToastMessage(context.getString(R.string.msg_camera_permission_denied))
                deliverUploadResult(null)
            }
        } else if (!granted) {
            showToastMessage(context.getString(R.string.msg_camera_permission_denied))
        }
    }

    fun requestCameraForUpload() {
        if (PermissionHelper.isCameraGranted(context)) {
            launchCameraCapture()
        } else {
            pendingCameraLaunchForUpload.value = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // Refresh permission snapshot whenever returning from system settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshPermissions()
                    webViewRef?.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    runCatching { CookieManager.getInstance().flush() }
                    webViewRef?.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            pendingFileCallback.value?.onReceiveValue(null)
            pendingFileCallback.value = null
            pendingGeolocation.value?.let { (origin, cb) -> cb.invoke(origin, false, false) }
            pendingGeolocation.value = null
            pendingCameraPermissionRequest.value?.deny()
            pendingCameraPermissionRequest.value = null
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    // Navigate when receiving a new notification deep-link URL
    LaunchedEffect(initialUrl) {
        val webView = webViewRef
        if (webView != null && initialUrl.isNotBlank() && AppConfig.shouldOpenInWebView(initialUrl)) {
            if (webView.url != initialUrl) {
                webView.loadUrl(initialUrl)
            }
        }
    }

    // Back button navigates WebView history before closing the app
    BackHandler(enabled = uiState.canGoBack) {
        webViewRef?.goBack()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding(),
            )
        },
        topBar = {
            CoinRingTopBar(
                canGoBack = uiState.canGoBack,
                loadProgress = uiState.loadProgress,
                allPermissionsGranted = uiState.permissions.allRuntimeGranted,
                onBack = { webViewRef?.goBack() },
                onHome = {
                    viewModel.startRefresh()
                    webViewRef?.loadUrl(AppConfig.HOME_URL)
                },
                onReload = {
                    viewModel.startRefresh()
                    webViewRef?.reload()
                },
                onOpenPermissions = { viewModel.setPermissionsSheetVisible(true) },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .imePadding(),
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("coinring_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        val webViewInstance = this
                        setBackgroundColor(android.graphics.Color.parseColor("#13140E"))

                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            javaScriptCanOpenWindowsAutomatically = true
                            setSupportMultipleWindows(true)
                            setGeolocationEnabled(true)
                            mediaPlaybackRequiresUserGesture = false
                            allowFileAccess = false
                            allowContentAccess = true
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            cacheMode = if (PermissionHelper.isNetworkAvailable(ctx)) {
                                WebSettings.LOAD_DEFAULT
                            } else {
                                WebSettings.LOAD_CACHE_ELSE_NETWORK
                            }
                            useWideViewPort = true
                            loadWithOverviewMode = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            userAgentString = "$userAgentString CoinRingLegendsApp/1.0"
                        }

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        addJavascriptInterface(
                            NotificationJsBridge(
                                context = ctx,
                                webViewProvider = { webViewInstance },
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        !NotificationHelper.hasNotificationPermission(ctx)
                                    ) {
                                        notificationPermissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        )
                                    }
                                },
                            ),
                            NotificationJsBridge.BRIDGE_NAME,
                        )

                        webViewClient = CoinRingWebViewClient(
                            context = ctx,
                            onPageStarted = { url -> viewModel.onPageStarted(url) },
                            onPageFinished = { url, canBack, canForward ->
                                viewModel.onPageFinished(url, canBack, canForward)
                            },
                            onError = { offline, desc -> viewModel.onPageError(offline, desc) },
                        )

                        webChromeClient = CoinRingWebChromeClient(
                            context = ctx,
                            onProgressChanged = { progress -> viewModel.onProgressChanged(progress) },
                            onGeolocationRequest = { origin, callback ->
                                pendingGeolocation.value = origin to callback
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                    ),
                                )
                            },
                            onCameraPermissionRequest = { request ->
                                pendingCameraPermissionRequest.value = request
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            },
                            onFileChooserRequest = { callback, uploadRequest ->
                                pendingFileCallback.value?.onReceiveValue(null)
                                pendingFileCallback.value = callback
                                if (uploadRequest.captureEnabled && uploadRequest.acceptsImages) {
                                    requestCameraForUpload()
                                } else {
                                    viewModel.setActiveUploadRequest(uploadRequest)
                                }
                            },
                        )

                        setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
                            if (!url.startsWith("https://") && !url.startsWith("http://")) {
                                showToastMessage(ctx.getString(R.string.msg_download_failed))
                                return@setDownloadListener
                            }
                            runCatching {
                                val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                                val request = DownloadManager.Request(Uri.parse(url)).apply {
                                    setMimeType(mimetype)
                                    addRequestHeader("User-Agent", userAgent)
                                    val cookies = CookieManager.getInstance().getCookie(url)
                                    if (!cookies.isNullOrBlank()) {
                                        addRequestHeader("Cookie", cookies)
                                    }
                                    setTitle(fileName)
                                    setDescription(ctx.getString(R.string.app_name))
                                    setNotificationVisibility(
                                        DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED,
                                    )
                                    setDestinationInExternalPublicDir(
                                        Environment.DIRECTORY_DOWNLOADS,
                                        fileName,
                                    )
                                }
                                val dm = ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                                dm.enqueue(request)
                                showToastMessage(ctx.getString(R.string.msg_download_started))
                            }.onFailure {
                                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { ctx.startActivity(fallback) }
                                    .onFailure {
                                        showToastMessage(ctx.getString(R.string.msg_download_failed))
                                    }
                            }
                        }

                        webViewRef = this
                        loadUrl(initialUrl.ifBlank { AppConfig.HOME_URL })
                    }
                },
            )

            // Offline / Load Error Overlay
            AnimatedVisibility(
                visible = uiState.errorState !is WebErrorState.None,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                CoinRingErrorView(
                    errorState = uiState.errorState,
                    onRetry = {
                        viewModel.startRefresh()
                        webViewRef?.let { wv ->
                            if (wv.url.isNullOrBlank()) {
                                wv.loadUrl(AppConfig.HOME_URL)
                            } else {
                                wv.reload()
                            }
                        }
                    },
                    onOpenNetworkSettings = { PermissionHelper.openNetworkSettings(context) },
                )
            }

            // Branded Initial Splash Overlay
            CoinRingSplashOverlay(
                visible = uiState.isInitialLoading && uiState.errorState is WebErrorState.None,
                progress = uiState.loadProgress,
            )
        }
    }

    // --- Modal Bottom Sheets ---

    if (uiState.showOnboardingSheet && !uiState.isInitialLoading) {
        PermissionsOnboardingSheet(
            permissions = uiState.permissions,
            onGrantAll = {
                val missing = PermissionHelper.buildMissingRuntimePermissions(context)
                if (missing.isEmpty()) {
                    viewModel.completeOnboarding()
                } else {
                    onboardingPermissionsLauncher.launch(missing)
                }
            },
            onDismiss = { viewModel.completeOnboarding() },
        )
    }

    if (uiState.showPermissionsSheet) {
        PermissionsCenterSheet(
            permissions = uiState.permissions,
            isChristmasSeason = uiState.isChristmasSeason,
            websiteAlertsEnabled = uiState.websiteAlertsEnabled,
            isCheckingUpdates = uiState.isCheckingUpdates,
            lastCheckTimeMillis = uiState.lastCheckTimeMillis,
            lastUpdateStatus = uiState.lastUpdateStatus,
            onToggleWebsiteAlerts = { viewModel.setWebsiteAlertsEnabled(it) },
            onCheckUpdatesNow = { viewModel.checkWebsiteUpdates(notifyOnChange = true) },
            onRequestNotifications = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    PermissionHelper.openNotificationSettings(context)
                }
            },
            onRequestLocation = {
                locationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ),
                )
            },
            onRequestCamera = {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onOpenSettings = { PermissionHelper.openAppSettings(context) },
            onOpenNotificationSettings = { PermissionHelper.openNotificationSettings(context) },
            onSendTestNotification = {
                val sent = NotificationHelper.showNotification(
                    context = context,
                    title = context.getString(R.string.test_notification_title),
                    body = context.getString(R.string.test_notification_body),
                    targetUrl = AppConfig.HOME_URL,
                )
                if (sent) {
                    showToastMessage(context.getString(R.string.msg_test_notification_sent))
                } else {
                    showToastMessage(context.getString(R.string.msg_notification_denied))
                }
            },
            onClearCache = {
                webViewRef?.clearCache(true)
                showToastMessage(context.getString(R.string.msg_cache_cleared))
            },
            onReloadHome = {
                viewModel.startRefresh()
                webViewRef?.loadUrl(AppConfig.HOME_URL)
            },
            onShare = {
                val shareUrl = uiState.currentUrl.ifBlank { AppConfig.HOME_URL }
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.app_name))
                    putExtra(Intent.EXTRA_TEXT, shareUrl)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    context.getString(R.string.share_chooser_title),
                )
                runCatching { context.startActivity(chooser) }
            },
            onOpenInBrowser = {
                val browserUrl = uiState.currentUrl.ifBlank { AppConfig.HOME_URL }
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(browserUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                runCatching { context.startActivity(intent) }
            },
            onDismiss = { viewModel.setPermissionsSheetVisible(false) },
        )
    }

    uiState.activeUploadRequest?.let { uploadRequest ->
        UploadSourceSheet(
            request = uploadRequest,
            onTakePhoto = { requestCameraForUpload() },
            onPickMedia = {
                viewModel.setActiveUploadRequest(null)
                val mediaType = when {
                    uploadRequest.acceptTypes.all { it.lowercase().startsWith("image/") } ->
                        ActivityResultContracts.PickVisualMedia.ImageOnly
                    uploadRequest.acceptTypes.all { it.lowercase().startsWith("video/") } ->
                        ActivityResultContracts.PickVisualMedia.VideoOnly
                    else -> ActivityResultContracts.PickVisualMedia.ImageAndVideo
                }
                val pickerRequest = PickVisualMediaRequest(mediaType)
                if (uploadRequest.allowMultiple) {
                    multiMediaPicker.launch(pickerRequest)
                } else {
                    singleMediaPicker.launch(pickerRequest)
                }
            },
            onPickDocument = {
                viewModel.setActiveUploadRequest(null)
                val mimeTypes = uploadRequest.normalizedMimeTypes
                if (uploadRequest.allowMultiple) {
                    multiDocumentPicker.launch(mimeTypes)
                } else {
                    singleDocumentPicker.launch(mimeTypes)
                }
            },
            onCancel = { deliverUploadResult(null) },
        )
    }
}

@Composable
private fun CoinRingTopBar(
    canGoBack: Boolean,
    loadProgress: Int,
    allPermissionsGranted: Boolean,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onOpenPermissions: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.statusBarsPadding()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 4.dp),
            ) {
                if (canGoBack) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("topbar_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                    Image(
                        painter = painterResource(id = SeasonalIconManager.currentLogoRes()),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }

                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("topbar_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = stringResource(R.string.cd_home),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onReload,
                    modifier = Modifier.testTag("topbar_reload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onOpenPermissions,
                    modifier = Modifier.testTag("topbar_permissions_button"),
                ) {
                    Box {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = stringResource(R.string.cd_permissions_menu),
                            tint = if (allPermissionsGranted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        if (!allPermissionsGranted) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .align(Alignment.TopEnd)
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                    }
                }
            }

            if (loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .testTag("webview_progress_bar"),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                )
            } else {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
    }
}
