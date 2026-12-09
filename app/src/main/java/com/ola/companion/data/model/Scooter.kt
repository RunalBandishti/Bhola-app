package com.ola.companion.data.model

import com.google.gson.annotations.SerializedName

/**
 * Field names copied from ScooterStatusResponseData / ScooterInfoResponseData
 * in the shipped app. Every field is nullable: the server omits keys freely.
 */
data class ScooterStatus(
    @SerializedName("battery_soc") val batterySoc: Double? = null,
    @SerializedName("range") val range: Range? = null,
    @SerializedName("home_range") val homeRange: String? = null,
    @SerializedName("charging_status") val chargingStatus: String? = null,
    @SerializedName("charging_status_ex") val chargingStatusEx: String? = null,
    @SerializedName("time_to_full_charge") val timeToFullCharge: String? = null,
    @SerializedName("time_to_80_charge") val timeTo80Charge: String? = null,
    @SerializedName("lock_status") val lockStatus: String? = null,
    @SerializedName("vehicle_status") val vehicleStatus: String? = null,
    @SerializedName("vehicle_mode") val vehicleMode: String? = null,
    @SerializedName("side_stand_status") val sideStandStatus: String? = null,
    @SerializedName("trunk_status") val trunkStatus: String? = null,
    @SerializedName("regen_status") val regenStatus: String? = null,
    @SerializedName("is_connected") val isConnected: String? = null,
    @SerializedName("is_vehicle_tampered") val isVehicleTampered: Boolean? = null,
    @SerializedName("is_vehicle_fall_detected") val isVehicleFallDetected: Boolean? = null,
    @SerializedName("latitude") val latitude: String? = null,
    @SerializedName("longitude") val longitude: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("odo_details") val odo: OdoDetails? = null,
    @SerializedName("last_updated") val lastUpdated: String? = null,
    @SerializedName("sleep_state") val sleepState: String? = null,
    @SerializedName("ota_status") val otaStatus: String? = null,
    @SerializedName("bt_status") val btStatus: String? = null,
    @SerializedName("active_profile_name") val activeProfileName: String? = null,
    @SerializedName("tech_pack_status") val techPackStatus: String? = null,
    @SerializedName("status") val status: String? = null,
) {
    val connected: Boolean get() = isConnected?.let {
        it.equals("true", true) || it.equals("connected", true) || it == "1"
    } == true
    val socPercent: Int? get() = batterySoc?.toInt()
    val eta80: String? get() = chargeEta("80%", timeTo80Charge)
    val etaFull: String? get() = chargeEta("Full", timeToFullCharge)
}

/** Ola sends ETA as an epoch timestamp (s or ms); show it as a clock time. Non-numeric values pass through. */
internal fun chargeEta(label: String, raw: String?): String? {
    val v = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val n = v.toDoubleOrNull()?.toLong() ?: return v
    if (n < 1_000_000_000L) return v // not an epoch value
    val millis = if (n < 100_000_000_000L) n * 1000 else n
    val zone = java.time.ZoneId.systemDefault()
    val at = java.time.Instant.ofEpochMilli(millis).atZone(zone)
    val sameDay = at.toLocalDate() == java.time.LocalDate.now(zone)
    val pattern = if (sameDay) "h:mm a" else "d MMM, h:mm a"
    return "$label by " + at.format(java.time.format.DateTimeFormatter.ofPattern(pattern))
}

data class Range(
    @SerializedName("availableDrivingMode") val availableDrivingMode: Int? = null,
    @SerializedName("rangeAi") val rangeAi: String? = null,
    @SerializedName("rangeCustomAi") val rangeCustomAi: String? = null,
    @SerializedName("rangeEcoAi") val rangeEcoAi: String? = null,
    @SerializedName("rangeHyperAi") val rangeHyperAi: String? = null,
    @SerializedName("rangeSportAi") val rangeSportAi: String? = null,
) {
    val primary: Int? get() = listOf(rangeAi, rangeEcoAi, rangeSportAi, rangeHyperAi)
        .firstNotNullOfOrNull { it?.toDoubleOrNull()?.toInt() }
}

data class OdoDetails(
    @SerializedName("odo_in_km") val odoInKm: Double? = null,
    @SerializedName("co2_save") val co2Save: Double? = null,
    @SerializedName("fuel_save") val fuelSave: Double? = null,
    @SerializedName("cost_save") val costSave: Double? = null,
)

data class ScooterInfo(
    @SerializedName("vehicle_name") val vehicleName: String? = null,
    @SerializedName("vehicle_variant") val vehicleVariant: String? = null,
    @SerializedName("vehicle_variant_gen") val vehicleVariantGen: Int? = null,
    @SerializedName("vehicle_variant_number") val vehicleVariantNumber: Int? = null,
    @SerializedName("vehicle_color") val vehicleColor: String? = null,
    @SerializedName("vehicle_number") val vehicleNumber: String? = null,
    @SerializedName("registration_number") val registrationNumber: String? = null,
    @SerializedName("chasis_number") val chassisNumber: String? = null,
    @SerializedName("bluetooth_address") val bluetoothAddress: String? = null,
    @SerializedName("wifi_address") val wifiAddress: String? = null,
    @SerializedName("dash_software_version") val dashSoftwareVersion: String? = null,
    @SerializedName("distance_travelled") val distanceTravelled: String? = null,
    @SerializedName("purchased_on") val purchasedOn: String? = null,
    @SerializedName("image") val image: String? = null,
)

data class RideHistoryEntry(
    val whenLabel: String,
    val route: String,
    val distanceKm: Double,
    val durationMin: Int,
    val efficiencyWhPerKm: Int,
)

/** GET v2/users/orders/info — lists vehicles on the account; source of the UDA UUID. */
data class OrdersInfoResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("data") val data: OrdersData? = null,
)

data class OrdersData(
    @SerializedName("two_wheeler") val twoWheeler: List<OrderVehicle>? = null,
    @SerializedName("bess") val bess: List<OrderVehicle>? = null,
    @SerializedName("purchaseLink") val purchaseLink: String? = null,
)

data class OrderVehicle(
    @SerializedName("uda_uuid") val udaUuid: String? = null,
    @SerializedName("vin") val vin: String? = null,
    @SerializedName("scooter_name") val scooterName: String? = null,
    @SerializedName("vehicle_variant") val vehicleVariant: String? = null,
    @SerializedName("registration_number") val registrationNumber: String? = null,
    @SerializedName("scooter_colour_name") val colourName: String? = null,
    @SerializedName("battery_soc") val batterySoc: String? = null,
    @SerializedName("range") val range: String? = null,
    @SerializedName("order_status") val orderStatus: String? = null,
    @SerializedName("primary_user_name") val primaryUserName: String? = null,
)
