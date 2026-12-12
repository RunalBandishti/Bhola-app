package com.ola.companion.widget

import android.content.Context
import com.ola.companion.data.Graph
import com.ola.companion.data.model.ScooterInfo
import com.ola.companion.data.model.ScooterStatus

/** Last scooter readout rendered by the home-screen widget, kept in plain prefs. */
object WidgetSnapshot {

    data class Snap(val name: String, val battery: Int, val range: String, val status: String)

    private fun prefs(context: Context) =
        context.getSharedPreferences("ola_widget", Context.MODE_PRIVATE)

    fun clear(context: Context) {
        prefs(context).edit().clear().apply()
    }

    fun write(context: Context, vehicleId: String, status: ScooterStatus, info: ScooterInfo?) {
        val store = Graph.tokenStore(context)
        if (vehicleId != store.udaUuid) return
        val charging = status.isCharging
        val range = status.range?.primary ?: status.homeRange?.toDoubleOrNull()?.toInt()
        val lock = when (status.isLocked) {
            true -> "Locked"
            false -> "Unlocked"
            null -> "Lock state unknown"
        }
        val name = info?.vehicleName ?: store.lastVehicleName ?: "Your Ola"
        prefs(context).edit()
            .putString("vehicle_id", vehicleId)
            .putString("name", name)
            .putInt("battery", status.socPercent ?: -1)
            .putString("range", range?.let { "$it km range" } ?: "— km range")
            .putString("status", if (charging) "Charging · $lock" else lock)
            .apply()
    }

    fun read(context: Context): Snap {
        val p = prefs(context)
        val vehicleId = Graph.tokenStore(context).udaUuid
        if (vehicleId == null || vehicleId != p.getString("vehicle_id", null)) {
            return Snap("Your Ola", -1, "— km range", "Open app to sync")
        }
        return Snap(
            name = p.getString("name", "Your Ola") ?: "Your Ola",
            battery = p.getInt("battery", -1),
            range = p.getString("range", "— km range") ?: "— km range",
            status = p.getString("status", "Open app to sync") ?: "Open app to sync",
        )
    }
}
