package com.ola.companion.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VehicleProfilesTest {
    // The switcher lists only vehicles the user can operate: DELIVERED owned
    // scooters plus scooters shared with them (user_type == SECONDARY), each uda
    // once. Undelivered own orders and the BESS (battery) list are excluded.
    @Test
    fun profilesListOnlyOperableUniqueVehicles() {
        val orders = OrdersData(
            twoWheeler = listOf(
                null,
                OrderVehicle(scooterName = "No ID", orderStatus = "DELIVERED"),
                OrderVehicle(udaUuid = " ", scooterName = "Blank ID", orderStatus = "DELIVERED"),
                OrderVehicle(udaUuid = "in-transit", scooterName = "Not yet delivered", orderStatus = "IN_TRANSIT"),
                OrderVehicle(udaUuid = "scooter-a", scooterName = "My S1", registrationNumber = "MH01AB1234", orderStatus = "DELIVERED"),
                OrderVehicle(udaUuid = "scooter-a", scooterName = "Duplicate", orderStatus = "DELIVERED"),
                OrderVehicle(udaUuid = "scooter-b", vehicleVariant = "S1 Pro", vin = "VIN123456", userType = "SECONDARY"),
            ),
            bess = listOf(OrderVehicle(udaUuid = "battery-only", orderStatus = "DELIVERED")),
        )

        assertEquals(
            listOf(
                Triple("scooter-a", "My S1", "MH01AB1234"),
                Triple("scooter-b", "S1 Pro", "VIN ending 123456"),
            ),
            orders.vehicleProfiles().map { Triple(it.id, it.name, it.detail) },
        )
    }

    @Test
    fun initialVehiclePrefersASavedChoiceThatIsStillLinked() {
        val first = profile("first")
        val second = profile("second")

        assertEquals(second, listOf(first, second).initialVehicle("second"))
        // A saved id no longer present falls back to the auto-pick default.
        assertEquals(first, listOf(first).initialVehicle("gone"))
        assertNull(emptyList<VehicleProfile>().initialVehicle("gone"))
    }

    // With nothing saved the original silently picks the latest-created DELIVERED
    // scooter, else the first shared one.
    @Test
    fun defaultPicksLatestDeliveredThenShared() {
        val older = profile("older", createdAtMs = 1_000L)
        val newer = profile("newer", createdAtMs = 2_000L)
        val shared = profile("shared", delivered = false, isShared = true)

        assertEquals(newer, listOf(older, newer).defaultVehicle())
        assertEquals(newer, listOf(older, newer).initialVehicle(null))
        assertEquals(shared, listOf(shared).defaultVehicle())
        assertEquals(older, listOf(shared, older).defaultVehicle())
        assertNull(emptyList<VehicleProfile>().defaultVehicle())
    }

    private fun profile(
        id: String,
        delivered: Boolean = true,
        isShared: Boolean = false,
        createdAtMs: Long = 0L,
    ) = VehicleProfile(
        id = id,
        name = "S1",
        detail = "MH01AB1234",
        isShared = isShared,
        delivered = delivered,
        createdAtMs = createdAtMs,
    )
}
