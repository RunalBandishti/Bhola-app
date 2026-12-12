package com.ola.companion.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.ola.companion.R
import com.ola.companion.data.Graph
import com.ola.companion.data.Result
import com.ola.companion.notify.ScooterAlerts
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ScooterWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val cached = WidgetSnapshot.read(context)
        ids.forEach { render(context, manager, it, cached) }

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = Graph.repository(context)
                val store = Graph.tokenStore(context)
                val session = store.vehicleSession()
                val vehicleId = session.vehicleId
                val status = if (vehicleId != null) (repo.scooterStatus() as? Result.Ok)?.value else null
                val info = if (status != null) (repo.scooterInfo() as? Result.Ok)?.value else null
                withContext(Dispatchers.Main.immediate) {
                    if (status != null && vehicleId != null && session == store.vehicleSession()) {
                        WidgetSnapshot.write(context, vehicleId, status, info)
                        ScooterAlerts.process(context, vehicleId, status, repo.chargeLimit, info?.vehicleName)
                    }
                    val fresh = WidgetSnapshot.read(context)
                    ids.forEach { render(context, manager, it, fresh) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScooterWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val snap = WidgetSnapshot.read(context)
            ids.forEach { render(context, manager, it, snap) }
        }

        private fun render(context: Context, manager: AppWidgetManager, id: Int, snap: WidgetSnapshot.Snap) {
            val views = RemoteViews(context.packageName, R.layout.widget_scooter)
            views.setTextViewText(R.id.widget_name, snap.name)
            views.setTextViewText(R.id.widget_battery, if (snap.battery >= 0) "${snap.battery}%" else "—%")
            views.setTextViewText(R.id.widget_range, snap.range)
            views.setTextViewText(R.id.widget_status, snap.status)
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            views.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context,
                    0,
                    launch,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            manager.updateAppWidget(id, views)
        }
    }
}
