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
    /** The original treats the scooter as online only when is_connected is exactly "CONNECTED". */
    val connected: Boolean get() = isConnected?.let {
        it.equals("connected", true) || it.equals("true", true) || it == "1"
    } == true
    val socPercent: Int? get() = batterySoc?.toInt()

    /**
     * Server sends enum names, not LOCKED/UNLOCKED. The original maps
     * LOCK / PARTIAL_LOCK -> locked, UNLOCK / PARTIAL_UNLOCK -> unlocked,
     * LOCK_STATUS_UNKNOWN / anything else -> unknown.
     */
    val isLocked: Boolean? get() = when (lockStatus?.trim()?.uppercase()) {
        "LOCK", "PARTIAL_LOCK" -> true
        "UNLOCK", "PARTIAL_UNLOCK" -> false
        else -> null
    }

    /** True while the lock state is a partial/transitional one. */
    val isPartialLock: Boolean get() = lockStatus?.trim()?.uppercase()?.let {
        it == "PARTIAL_LOCK" || it == "PARTIAL_UNLOCK"
    } == true

    /** trunk_status: ON = open, OFF = closed, TRUNK_STATUS_UNKNOWN/other = unknown. */
    val isTrunkOpen: Boolean? get() = when (trunkStatus?.trim()?.uppercase()) {
        "ON" -> true
        "OFF" -> false
        else -> null
    }

    /** charging_status_ex is the field the app trusts: NOT_CHARGING / SLOW_CHARGING / FAST_CHARGING. */
    val isCharging: Boolean get() = chargingStatusEx?.trim()?.uppercase()?.let {
        it == "SLOW_CHARGING" || it == "FAST_CHARGING"
    } == true

    val isRiding: Boolean get() = vehicleMode?.trim().equals("DRIVE", ignoreCase = true)
    val isVacationMode: Boolean get() = vehicleMode?.trim().equals("VACATION_MODE", ignoreCase = true)
    val isDeepSleep: Boolean get() = sleepState?.trim().equals("DEEP_SLEEP", ignoreCase = true)
    val isTampered: Boolean get() = isVehicleTampered == true
    val isFallDetected: Boolean get() = isVehicleFallDetected == true

    /**
     * vehicle_mode is the vehicle STATE (Parked / Riding / Vacation), not the drive
     * mode (ECO / Sport / …). Labelled honestly so the UI never conflates the two.
     */
    val vehicleStateLabel: String? get() = when (vehicleMode?.trim()?.uppercase()) {
        "PARKED" -> "Parked"
        "DRIVE" -> "Riding"
        "VACATION_MODE" -> "Vacation"
        null, "", "VEHICLE_MODE_UNKNOWN" -> null
        else -> vehicleMode?.trim()
    }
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
    @SerializedName("two_wheeler") val twoWheeler: List<OrderVehicle?>? = null,
    @SerializedName("bess") val bess: List<OrderVehicle>? = null,
    @SerializedName("purchaseLink") val purchaseLink: String? = null,
)

data class OrderVehicle(
    @SerializedName("uda_uuid") val udaUuid: String? = null,
    @SerializedName("vin") val vin: String? = null,
    @SerializedName("scooter_name") val scooterName: String? = null,
    @SerializedName("vehicle_variant") val vehicleVariant: String? = null,
    @SerializedName("vehicle_variant_number") val vehicleVariantNumber: String? = null,
    @SerializedName("registration_number") val registrationNumber: String? = null,
    @SerializedName("scooter_colour") val colour: String? = null,
    @SerializedName("scooter_colour_name") val colourName: String? = null,
    @SerializedName("scooter_tracking_asset_url") val assetUrl: String? = null,
    @SerializedName("scooter_tracking_asset_url_dark") val assetUrlDark: String? = null,
    @SerializedName("battery_soc") val batterySoc: String? = null,
    @SerializedName("range") val range: String? = null,
    @SerializedName("order_id") val orderId: String? = null,
    @SerializedName("order_status") val orderStatus: String? = null,
    @SerializedName("user_type") val userType: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("oms_name") val omsName: String? = null,
    @SerializedName("member_id") val memberId: Int? = null,
    @SerializedName("primary_user_name") val primaryUserName: String? = null,
) {
    /** A scooter shared with this user as an invited rider. */
    val isShared: Boolean get() = userType?.equals("SECONDARY", ignoreCase = true) == true
    val isDelivered: Boolean get() = orderStatus?.equals("DELIVERED", ignoreCase = true) == true

    /**
     * The original lists only vehicles the user can actually operate:
     * owned ones that are DELIVERED, plus scooters shared with the user.
     */
    val isSelectable: Boolean get() = !udaUuid.isNullOrBlank() && (isDelivered || isShared)
}
