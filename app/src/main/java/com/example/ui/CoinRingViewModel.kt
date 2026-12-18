package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AppConfig
import com.example.util.PermissionHelper
import com.example.util.SeasonalIconManager
import com.example.util.UpdateCheckStatus
import com.example.util.WebsiteUpdateChecker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CoinRingViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        CoinRingUiState(
            permissions = PermissionHelper.snapshot(application),
            showOnboardingSheet = shouldShowOnboarding(application),
            isChristmasSeason = SeasonalIconManager.isChristmasSeason(),
            websiteAlertsEnabled = WebsiteUpdateChecker.isEnabled(application),
            lastCheckTimeMillis = WebsiteUpdateChecker.getLastCheckTime(application),
        ),
    )
    val uiState: StateFlow<CoinRingUiState> = _uiState.asStateFlow()

    init {
        if (WebsiteUpdateChecker.isEnabled(application)) {
            checkWebsiteUpdates(notifyOnChange = true)
        }
    }

    private fun shouldShowOnboarding(context: Context): Boolean {
        val completed = prefs.getBoolean(AppConfig.KEY_ONBOARDING_COMPLETED, false)
        if (completed) return false
        return !PermissionHelper.snapshot(context).allRuntimeGranted
    }

    fun refreshPermissions() {
        val app = getApplication<Application>()
        _uiState.update {
            it.copy(
                permissions = PermissionHelper.snapshot(app),
                isChristmasSeason = SeasonalIconManager.isChristmasSeason(),
                websiteAlertsEnabled = WebsiteUpdateChecker.isEnabled(app),
                lastCheckTimeMillis = WebsiteUpdateChecker.getLastCheckTime(app),
            )
        }
    }

    fun setWebsiteAlertsEnabled(enabled: Boolean) {
        val app = getApplication<Application>()
        WebsiteUpdateChecker.setEnabled(app, enabled)
        _uiState.update { it.copy(websiteAlertsEnabled = enabled) }
        if (enabled) {
            checkWebsiteUpdates(notifyOnChange = false)
        }
    }

    fun checkWebsiteUpdates(notifyOnChange: Boolean = true) {
        if (_uiState.value.isCheckingUpdates) return
        _uiState.update { it.copy(isCheckingUpdates = true) }
        viewModelScope.launch {
            val result = WebsiteUpdateChecker.checkForUpdates(
                context = getApplication(),
                notifyOnChange = notifyOnChange,
            )
            _uiState.update {
                it.copy(
                    isCheckingUpdates = false,
                    lastCheckTimeMillis = result.checkedAtMillis,
                    lastUpdateStatus = result.status,
                )
            }
        }
    }

    fun clearLastUpdateStatus() {
        _uiState.update { it.copy(lastUpdateStatus = null) }
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean(AppConfig.KEY_ONBOARDING_COMPLETED, true).apply()
        val app = getApplication<Application>()
        _uiState.update {
            it.copy(
                showOnboardingSheet = false,
                permissions = PermissionHelper.snapshot(app),
            )
        }
    }

    fun setPermissionsSheetVisible(visible: Boolean) {
        if (visible) {
            refreshPermissions()
        }
        _uiState.update { it.copy(showPermissionsSheet = visible) }
    }

    fun onPageStarted(url: String) {
        _uiState.update {
            it.copy(
                currentUrl = url,
                errorState = WebErrorState.None,
            )
        }
    }

    fun onProgressChanged(progress: Int) {
        _uiState.update { state ->
            val finishedInitial = state.isInitialLoading && progress >= 90
            state.copy(
                loadProgress = progress,
                isInitialLoading = if (finishedInitial) false else state.isInitialLoading,
                isRefreshing = if (progress >= 100) false else state.isRefreshing,
            )
        }
    }

    fun onPageFinished(url: String, canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update {
            it.copy(
                currentUrl = url,
                loadProgress = 100,
                isInitialLoading = false,
                isRefreshing = false,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
    }

    fun onPageError(isOffline: Boolean, description: String?) {
        _uiState.update {
            it.copy(
                isInitialLoading = false,
                isRefreshing = false,
                errorState = if (isOffline) {
                    WebErrorState.Offline
                } else {
                    WebErrorState.PageError(description)
                },
            )
        }
    }

    fun startRefresh() {
        _uiState.update {
            it.copy(
                isRefreshing = true,
                errorState = WebErrorState.None,
            )
        }
    }

    fun setActiveUploadRequest(request: UploadRequest?) {
        _uiState.update { it.copy(activeUploadRequest = request) }
    }
}
