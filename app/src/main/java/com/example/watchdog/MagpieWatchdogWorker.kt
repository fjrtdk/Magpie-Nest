package com.example.watchdog

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.MagpieDatabase
import com.example.data.MagpieNetworkClient
import com.example.data.WatchdogSettings
import com.example.security.KeystoreSecretVault
import java.util.concurrent.TimeUnit

object WatchdogNotificationHelper {
    const val CHANNEL_ID = "magpie_pulse_watchdog_alerts"
    private const val CHANNEL_NAME = "Magpie Gateway & Quota Alerts"
    private const val NOTIFICATION_OUTAGE_ID = 4101
    private const val NOTIFICATION_QUOTA_ID = 4102

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts when your Magpie LLM gateway goes offline or a quota window is about to renew."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun postOutageAlert(context: Context, profileName: String, endpoint: String, detail: String) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Magpie Gateway Unreachable")
            .setContentText("$profileName ($endpoint) failed health check.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$profileName ($endpoint) did not respond to /api/hello.\n$detail")
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_OUTAGE_ID, notification)
        }
    }

    fun postQuotaRenewalAlert(context: Context, summaryLines: List<String>) {
        if (!hasNotificationPermission(context) || summaryLines.isEmpty()) return
        ensureChannel(context)
        val body = summaryLines.joinToString("\n")
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Magpie Quota Window Renewing Soon")
            .setContentText(summaryLines.first())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_QUOTA_ID, notification)
        }
    }
}

object WatchdogScheduler {
    const val UNIQUE_WORK_NAME = "magpie_pulse_background_watchdog"

    fun syncSchedule(context: Context, settings: WatchdogSettings) {
        val workManager = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull()
            ?: return
        if (!settings.anyBackgroundAlertEnabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val intervalMins = settings.intervalMinutes.coerceAtLeast(15L)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<MagpieWatchdogWorker>(
            intervalMins,
            TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

/**
 * Battery-friendly WorkManager periodic watchdog checking /api/hello and /v1/magpie/quotas
 * on the user's active Magpie profile (zero Foreground Service required).
 */
class MagpieWatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsStore = WatchdogPreferencesStore(applicationContext)
        val settings = prefsStore.getSettingsOnce()
        if (!settings.anyBackgroundAlertEnabled) return Result.success()

        val dao = MagpieDatabase.getInstance(applicationContext).magpieDao()
        val profiles = dao.getAllProfilesOnce()
        val activeProfile = profiles.firstOrNull { it.isActive } ?: profiles.firstOrNull()
            ?: return Result.success()

        val vault = KeystoreSecretVault(applicationContext)
        val client = MagpieNetworkClient(secretVault = vault)

        if (settings.outageAlertsEnabled) {
            val hello = client.verifyGatewayHello(activeProfile)
            if (!hello.connected) {
                WatchdogNotificationHelper.postOutageAlert(
                    context = applicationContext,
                    profileName = activeProfile.name,
                    endpoint = activeProfile.gatewayBaseUrl,
                    detail = hello.message.take(180)
                )
                return Result.success()
            }
        }

        if (settings.quotaRenewalAlertsEnabled) {
            val quotas = client.fetchQuotaWindows(activeProfile).getOrNull().orEmpty()
            val nowMs = System.currentTimeMillis()
            val expiringWithUnused = quotas.filter { quota ->
                val minsLeft = quota.minutesUntilReset(nowMs)
                minsLeft != null &&
                    minsLeft in 1L..120L &&
                    quota.remainingPercent >= settings.renewalUnusedThresholdPct
            }
            if (expiringWithUnused.isNotEmpty()) {
                val lines = expiringWithUnused.take(3).map { q ->
                    "${q.label}: ${q.remainingPercent.toInt()}% unused • ${q.formattedResetCountdown(nowMs)}"
                }
                WatchdogNotificationHelper.postQuotaRenewalAlert(applicationContext, lines)
            }
        }

        return Result.success()
    }
}
