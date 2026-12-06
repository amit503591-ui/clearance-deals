package com.ldtp.deals.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.ldtp.deals.MainActivity
import com.ldtp.deals.R
import com.ldtp.deals.data.DealsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DealsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            renderWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = DealsRepository(context.applicationContext)
                    repo.fetchDeals(isOnline = true, page = 1, perPage = 10)
                    updateAllWidgets(context.applicationContext)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.ldtp.deals.ACTION_WIDGET_REFRESH"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, DealsWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                renderWidget(context, manager, id)
            }
        }

        private fun renderWidget(
            context: Context,
            manager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_deals)
            val repo = DealsRepository(context.applicationContext)
            val topDeals = repo.getCachedDeals().take(3)

            // Launch app on tap
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                appWidgetId,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            // One-tap refresh
            val refreshIntent = Intent(context, DealsWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                9001,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            val rows = listOf(
                Triple(R.id.widget_row_1, R.id.widget_title_1, R.id.widget_price_1),
                Triple(R.id.widget_row_2, R.id.widget_title_2, R.id.widget_price_2),
                Triple(R.id.widget_row_3, R.id.widget_title_3, R.id.widget_price_3)
            )

            if (topDeals.isEmpty()) {
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                rows.forEach { (rowId, _, _) -> views.setViewVisibility(rowId, View.GONE) }
            } else {
                views.setViewVisibility(R.id.widget_empty, View.GONE)
                rows.forEachIndexed { index, (rowId, titleId, priceId) ->
                    val deal = topDeals.getOrNull(index)
                    if (deal != null) {
                        views.setViewVisibility(rowId, View.VISIBLE)
                        views.setTextViewText(titleId, deal.cleanTitle)
                        views.setTextViewText(priceId, "${deal.price}  -${deal.discountPercent}%")
                    } else {
                        views.setViewVisibility(rowId, View.GONE)
                    }
                }
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }
}
