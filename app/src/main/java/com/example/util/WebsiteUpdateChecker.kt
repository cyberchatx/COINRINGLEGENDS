package com.example.util

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import com.example.AppConfig
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

enum class UpdateCheckStatus {
    BASELINE_SAVED,
    NO_CHANGE,
    UPDATED,
    OFFLINE_OR_ERROR,
}

data class UpdateCheckResult(
    val status: UpdateCheckStatus,
    val checkedAtMillis: Long,
)

/**
 * Detects real content changes on https://coinring-legends.base44.app using ETag,
 * Last-Modified, and a SHA-256 hash of the fetched HTML, then posts a native Android
 * notification whenever the website changes.
 */
object WebsiteUpdateChecker {
    private const val JOB_ID = 4401
    private const val CHECK_INTERVAL_MS = 15L * 60L * 1000L // 15 min (Android JobScheduler min)
    private const val KEY_LAST_SIGNATURE = "website_last_signature"
    private const val KEY_LAST_CHECK_TIME = "website_last_check_time"
    private const val KEY_LAST_CHANGE_TIME = "website_last_change_time"
    private const val KEY_NOTIFICATIONS_ENABLED = "website_update_alerts_enabled"
    private const val MAX_BODY_BYTES = 512 * 1024

    fun isEnabled(context: Context): Boolean =
        context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_NOTIFICATIONS_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled)
            .apply()
        if (enabled) {
            schedulePeriodicCheck(context)
        } else {
            cancelPeriodicCheck(context)
        }
    }

    fun getLastCheckTime(context: Context): Long =
        context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHECK_TIME, 0L)

    fun getLastChangeTime(context: Context): Long =
        context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_CHANGE_TIME, 0L)

    fun schedulePeriodicCheck(context: Context) {
        if (!isEnabled(context)) return
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        val existing = scheduler.allPendingJobs.any { it.id == JOB_ID }
        if (existing) return

        val component = ComponentName(context, WebsiteUpdateJobService::class.java)
        val info = JobInfo.Builder(JOB_ID, component)
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(CHECK_INTERVAL_MS)
            .setPersisted(true)
            .build()
        runCatching { scheduler.schedule(info) }
    }

    fun cancelPeriodicCheck(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler
            ?: return
        runCatching { scheduler.cancel(JOB_ID) }
    }

    suspend fun checkForUpdates(
        context: Context,
        notifyOnChange: Boolean = true,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        if (!PermissionHelper.isNetworkAvailable(context)) {
            return@withContext UpdateCheckResult(UpdateCheckStatus.OFFLINE_OR_ERROR, now)
        }

        val prefs = context.getSharedPreferences(AppConfig.PREFS_NAME, Context.MODE_PRIVATE)
        val currentSignature = fetchWebsiteSignature()
            ?: return@withContext UpdateCheckResult(UpdateCheckStatus.OFFLINE_OR_ERROR, now)

        val previousSignature = prefs.getString(KEY_LAST_SIGNATURE, null)
        val editor = prefs.edit()
            .putLong(KEY_LAST_CHECK_TIME, now)
            .putString(KEY_LAST_SIGNATURE, currentSignature)

        val status = when {
            previousSignature.isNullOrBlank() -> UpdateCheckStatus.BASELINE_SAVED
            previousSignature != currentSignature -> {
                editor.putLong(KEY_LAST_CHANGE_TIME, now)
                UpdateCheckStatus.UPDATED
            }
            else -> UpdateCheckStatus.NO_CHANGE
        }
        editor.apply()

        if (status == UpdateCheckStatus.UPDATED && notifyOnChange && isEnabled(context)) {
            NotificationHelper.showNotification(
                context = context,
                title = context.getString(R.string.website_updated_notification_title),
                body = context.getString(R.string.website_updated_notification_body),
                targetUrl = AppConfig.HOME_URL,
            )
        }

        UpdateCheckResult(status, now)
    }

    private fun fetchWebsiteSignature(): String? = runCatching {
        val url = URL(AppConfig.HOME_URL)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("User-Agent", "CoinRingLegendsApp/1.0 UpdateChecker")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) return@runCatching null
            val etag = connection.getHeaderField("ETag").orEmpty().trim()
            val lastModified = connection.getHeaderField("Last-Modified").orEmpty().trim()
            val digest = MessageDigest.getInstance("SHA-256")
            connection.inputStream.use { stream ->
                val buffer = ByteArray(8192)
                var total = 0
                while (total < MAX_BODY_BYTES) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                    total += read
                }
            }
            val bodyHash = digest.digest().joinToString("") { "%02x".format(it) }
            "$etag|$lastModified|$bodyHash"
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}
