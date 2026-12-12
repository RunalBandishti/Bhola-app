package com.ola.companion.notify

import android.app.NotificationManager
import android.content.Context
import androidx.core.content.edit
import com.ola.companion.data.Graph
import com.ola.companion.data.model.ScooterStatus

/**
 * Fires charging/battery/security notifications from a status reading the app
 * already fetched. State lives in prefs so no background poller is needed; an
 * alert is raised only when the value changes since the last reading.
 */
object ScooterAlerts {

    private const val LOW_SOC = 15
    private const val ID_CHARGE = 2001
    private const val ID_LIMIT = 2002
    private const val ID_LOW = 2003
    private const val ID_TAMPER = 2004
    private const val ID_FALL = 2005

    @Synchronized
    fun onVehicleSelectionChanged(context: Context) {
        ScooterNotifier.cancelChargingLive(context)
        context.getSystemService(NotificationManager::class.java)?.let { manager ->
            listOf(ID_CHARGE, ID_LIMIT, ID_LOW, ID_TAMPER, ID_FALL).forEach { manager.cancel(it) }
        }
    }

    @Synchronized
    fun process(context: Context, vehicleId: String, status: ScooterStatus, chargeLimit: Int, vehicleName: String? = null) {
        val store = Graph.tokenStore(context)
        if (store.udaUuid != vehicleId) return
        if (!store.alertsEnabled) {
            ScooterNotifier.cancelChargingLive(context)
            return
        }
        ScooterNotifier.ensureChannels(context)
        val prefs = context.getSharedPreferences("ola_alert_state", Context.MODE_PRIVATE)
        if (prefs.getString("vehicle_id", null) != vehicleId) {
            prefs.edit {
                clear()
                putString("vehicle_id", vehicleId)
            }
        }

        val charging = status.isCharging
        val soc = status.socPercent

        if (charging && soc != null) {
            val name = vehicleName?.takeIf { it.isNotBlank() } ?: store.lastVehicleName ?: "Ola S1"
            val eta = status.timeTo80Charge?.takeIf { it.isNotBlank() && soc < 80 }
                ?: status.timeToFullCharge?.takeIf { it.isNotBlank() }
            val rangeKm = status.range?.primary ?: status.homeRange?.toDoubleOrNull()?.toInt()
            ScooterNotifier.updateChargingLive(
                context = context,
                vehicleName = name,
                soc = soc,
                chargeLimit = chargeLimit,
                eta = eta,
                rangeKm = rangeKm,
            )
        } else {
            ScooterNotifier.cancelChargingLive(context)
        }

        val wasCharging = if (prefs.contains("charging")) prefs.getBoolean("charging", false) else null
        if (wasCharging == false && charging) {
            ScooterNotifier.alert(context, ID_CHARGE, "Charging started", soc?.let { "Battery at $it%. Target $chargeLimit%." } ?: "Target $chargeLimit%.")
            prefs.edit { putBoolean("limitNotified", false) }
        } else if (wasCharging == true && !charging) {
            ScooterNotifier.alert(context, ID_CHARGE, "Charging stopped", soc?.let { "Battery at $it%." } ?: "Unplugged or paused.")
        }
        prefs.edit { putBoolean("charging", charging) }

        if (soc != null) {
            if (charging && soc >= chargeLimit && !prefs.getBoolean("limitNotified", false)) {
                ScooterNotifier.alert(context, ID_LIMIT, "Charge limit reached", "Battery hit $soc% (limit $chargeLimit%). Safe to unplug.")
                prefs.edit { putBoolean("limitNotified", true) }
            }
            if (!charging && soc <= LOW_SOC) {
                if (!prefs.getBoolean("lowNotified", false)) {
                    ScooterNotifier.alert(context, ID_LOW, "Battery low", "Only $soc% left — time to charge.")
                    prefs.edit { putBoolean("lowNotified", true) }
                }
            } else if (soc >= LOW_SOC + 5) {
                prefs.edit { putBoolean("lowNotified", false) }
            }
        }

        val tamper = status.isVehicleTampered == true
        if (tamper && !prefs.getBoolean("tamper", false)) {
            ScooterNotifier.alert(context, ID_TAMPER, "Tamper alert", "Your scooter reported tampering.")
        }
        prefs.edit { putBoolean("tamper", tamper) }

        val fall = status.isVehicleFallDetected == true
        if (fall && !prefs.getBoolean("fall", false)) {
            ScooterNotifier.alert(context, ID_FALL, "Fall detected", "Your scooter may have fallen over.")
        }
        prefs.edit { putBoolean("fall", fall) }
    }
}
