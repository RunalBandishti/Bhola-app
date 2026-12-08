package com.ola.companion.widget

import android.content.Context
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.ScooterStatus

/** Last scooter readout rendered by the home-screen widget, kept in plain prefs. */
object WidgetSnapshot {

    data class Snap(val name: String, val battery: Int, val range: String, val status: String)

    private fun prefs(context: Context) =
        context.getSharedPreferences("ola_widget", Context.MODE_PRIVATE)

    fun write(context: Context, status: ScooterStatus, info: ScooterInfo?) {
        val charging = status.chargingStatus?.let {
            it.contains("CHARGING", true) && !it.contains("NOT", true)
        } ?: false
        val range = status.range?.primary ?: status.homeRange?.toDoubleOrNull()?.toInt()
        val lock = if (status.lockStatus.equals("UNLOCKED", true)) "Unlocked" else "Locked"
        val name = info?.vehicleName ?: prefs(context).getString("name", null) ?: "Your Ola"
        prefs(context).edit()
            .putString("name", name)
            .putInt("battery", status.socPercent ?: -1)
            .putString("range", range?.let { "$it km range" } ?: "— km range")
            .putString("status", if (charging) "Charging · $lock" else lock)
            .apply()
    }

    fun read(context: Context): Snap {
        val p = prefs(context)
        return Snap(
            name = p.getString("name", "Your Ola") ?: "Your Ola",
            battery = p.getInt("battery", -1),
            range = p.getString("range", "— km range") ?: "— km range",
            status = p.getString("status", "Open app to sync") ?: "Open app to sync",
        )
    }
}
