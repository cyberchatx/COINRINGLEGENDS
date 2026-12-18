package com.example.ui

import com.example.AppConfig
import com.example.util.PermissionStatusSnapshot
import com.example.util.UpdateCheckStatus

data class UploadRequest(
    val acceptTypes: List<String> = listOf("*/*"),
    val allowMultiple: Boolean = false,
    val captureEnabled: Boolean = false,
) {
    val acceptsImages: Boolean
        get() = acceptTypes.any { type ->
            val lower = type.lowercase()
            lower == "*/*" || lower.startsWith("image/") || lower.contains("jpg") || lower.contains("png")
        }

    val acceptsMediaOnly: Boolean
        get() = acceptTypes.isNotEmpty() && acceptTypes.all { type ->
            val lower = type.lowercase()
            lower.startsWith("image/") || lower.startsWith("video/")
        }

    val normalizedMimeTypes: Array<String>
        get() {
            val cleaned = acceptTypes.map { it.trim() }.filter { it.isNotEmpty() }
            return if (cleaned.isEmpty()) arrayOf("*/*") else cleaned.toTypedArray()
        }
}

sealed interface WebErrorState {
    data object None : WebErrorState
    data object Offline : WebErrorState
    data class PageError(val description: String?) : WebErrorState
}

data class CoinRingUiState(
    val currentUrl: String = AppConfig.HOME_URL,
    val loadProgress: Int = 0,
    val isInitialLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val errorState: WebErrorState = WebErrorState.None,
    val permissions: PermissionStatusSnapshot = PermissionStatusSnapshot(),
    val showOnboardingSheet: Boolean = false,
    val showPermissionsSheet: Boolean = false,
    val activeUploadRequest: UploadRequest? = null,
    val isChristmasSeason: Boolean = false,
    val websiteAlertsEnabled: Boolean = true,
    val isCheckingUpdates: Boolean = false,
    val lastCheckTimeMillis: Long = 0L,
    val lastUpdateStatus: UpdateCheckStatus? = null,
)
