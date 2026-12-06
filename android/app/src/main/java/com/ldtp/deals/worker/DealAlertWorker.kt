package com.ldtp.deals.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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
import com.ldtp.deals.MainActivity
import com.ldtp.deals.R
import com.ldtp.deals.data.DealsRepository
import com.ldtp.deals.widget.DealsWidgetProvider
import java.util.concurrent.TimeUnit

class DealAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repository = DealsRepository(applicationContext)
        val result = repository.fetchDeals(isOnline = true, page = 1, perPage = 15)
        if (result.fromCache || result.deals.isEmpty()) {
            return Result.success()
        }

        // Refresh Home Screen Widgets with latest deals
        DealsWidgetProvider.updateAllWidgets(applicationContext)

        if (!repository.isDealAlertsEnabled()) {
            return Result.success()
        }

        val lastNotifiedId = repository.getLastNotifiedDealId()
        val newestDeal = result.deals.first()
        if (lastNotifiedId == 0) {
            repository.saveLastNotifiedDealId(newestDeal.id)
            return Result.success()
        }

        val keywords = repository.getAlertKeywords()
            .split(",")
            .map { it.trim().lowercase() }
            .filter { it.isNotBlank() }
        val maxPrice = repository.getAlertMaxPrice()

        val freshMatches = result.deals.filter { deal ->
            deal.id > lastNotifiedId &&
                (maxPrice <= 0.0 || (deal.numericPrice > 0.0 && deal.numericPrice <= maxPrice)) &&
                (keywords.isEmpty() || keywords.any { kw ->
                    deal.title.lowercase().contains(kw) ||
                        deal.cleanTitle.lowercase().contains(kw) ||
                        deal.categories.any { it.name.lowercase().contains(kw) }
                })
        }

        repository.saveLastNotifiedDealId(newestDeal.id)

        if (freshMatches.isNotEmpty()) {
            showDealNotification(
                context = applicationContext,
                title = if (freshMatches.size == 1) {
                    "New Deal: ${freshMatches.first().price} (-${freshMatches.first().discountPercent}%)"
                } else {
                    "${freshMatches.size} New Clearance Deals Dropped"
                },
                body = freshMatches.first().cleanTitle
            )
        }

        return Result.success()
    }

    private fun showDealNotification(context: Context, title: String, body: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ensureNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val WORK_NAME = "deals_ldtp_drop_alerts"
        private const val CHANNEL_ID = "deal_drop_alerts"
        private const val NOTIFICATION_ID = 3042

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Deal Drop Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Notifications for new clearance deals matching your filters"
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun syncSchedule(context: Context, enabled: Boolean) {
            val wm = WorkManager.getInstance(context.applicationContext)
            if (!enabled) {
                wm.cancelUniqueWork(WORK_NAME)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<DealAlertWorker>(
                30,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
