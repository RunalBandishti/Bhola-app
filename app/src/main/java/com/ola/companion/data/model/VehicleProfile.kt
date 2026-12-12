package com.ola.companion.data.model

import java.text.SimpleDateFormat
import java.util.Locale

/** One selectable vehicle on the account (an entry of two_wheeler[]). */
data class VehicleProfile(
    val id: String,
    val name: String,
    val detail: String,
    val isShared: Boolean = false,
    val ownerName: String? = null,
    val delivered: Boolean = true,
    val createdAtMs: Long = 0L,
    val soc: String? = null,
    val range: String? = null,
    val registration: String? = null,
    val variant: String? = null,
)

// yyyy-MM-dd'T'HH:mm:ss.SSSXXX, matching the original's created_at parser.
private val createdAtFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSXXX", Locale.US)

private fun parseCreatedAt(value: String?): Long {
    val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return 0L
    return runCatching { createdAtFormat.parse(text)?.time ?: 0L }.getOrDefault(0L)
}

/**
 * Builds the selectable vehicle list the switcher shows: DELIVERED owned scooters
 * plus scooters shared with the user (user_type == SECONDARY). Mirrors
 * SwitchScooterBottomSheet's filter in the original.
 */
internal fun OrdersData.vehicleProfiles(): List<VehicleProfile> = twoWheeler.orEmpty()
    .mapNotNull { vehicle ->
        vehicle ?: return@mapNotNull null
        if (!vehicle.isSelectable) return@mapNotNull null
        val id = vehicle.udaUuid?.takeUnless(String::isBlank) ?: return@mapNotNull null
        val name = vehicle.scooterName?.trim()?.takeUnless(String::isEmpty)
            ?: vehicle.vehicleVariant?.trim()?.takeUnless(String::isEmpty)
            ?: "Ola scooter"
        val detail = vehicle.registrationNumber?.trim()?.takeUnless(String::isEmpty)
            ?: vehicle.vin?.trim()?.takeUnless(String::isEmpty)?.let { "VIN ending ${it.takeLast(6)}" }
            ?: "Vehicle ID $id"
        VehicleProfile(
            id = id,
            name = name,
            detail = detail,
            isShared = vehicle.isShared,
            ownerName = vehicle.primaryUserName?.trim()?.takeUnless(String::isEmpty),
            delivered = vehicle.isDelivered,
            createdAtMs = parseCreatedAt(vehicle.createdAt),
            soc = vehicle.batterySoc?.trim()?.takeUnless(String::isEmpty),
            range = vehicle.range?.trim()?.takeUnless(String::isEmpty),
            registration = vehicle.registrationNumber?.trim()?.takeUnless(String::isEmpty),
            variant = vehicle.vehicleVariant?.trim()?.takeUnless(String::isEmpty),
        )
    }
    .distinctBy(VehicleProfile::id)

/**
 * Which vehicle to use when none is explicitly chosen. Prefers the saved id,
 * else the original's auto-pick: latest-created DELIVERED scooter, else the
 * first shared one, else the single entry.
 */
internal fun List<VehicleProfile>.initialVehicle(savedId: String?): VehicleProfile? {
    if (savedId != null) firstOrNull { it.id == savedId }?.let { return it }
    return defaultVehicle()
}

/** The original's silent default: latest DELIVERED by created_at, else first shared. */
internal fun List<VehicleProfile>.defaultVehicle(): VehicleProfile? {
    val latestDelivered = filter { it.delivered }.maxByOrNull { it.createdAtMs }
    return latestDelivered ?: firstOrNull { it.isShared } ?: singleOrNull() ?: firstOrNull()
}
