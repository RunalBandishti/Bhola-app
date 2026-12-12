package com.ola.companion.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class ScooterPositionTest {
    @Test
    fun `decodes signed coordinates and known timestamp formats`() {
        val time = Instant.parse("2024-01-01T00:00:00Z")
        for (value in listOf("1704067200", "1704067200000", "2024-01-01T05:30:00+05:30")) {
            val position = requireNotNull(ScooterPosition.fromStatus(" 12.9716 ", "-77.5946", value))
            assertEquals(12.9716, position.latitude, 0.0)
            assertEquals(-77.5946, position.longitude, 0.0)
            assertEquals(time, position.statusUpdatedAt)
        }
    }

    @Test
    fun `rejects absent invalid and placeholder coordinate pairs`() {
        for ((latitude, longitude) in listOf(
            null to "77", "12" to null, "" to "77", "unknown" to "77", "NaN" to "77",
            "12" to "Infinity", "91" to "77", "12" to "-181", "0" to "-0.0",
        )) {
            assertNull(ScooterPosition.fromStatus(latitude, longitude, null))
        }
    }

    @Test
    fun `keeps valid equator and prime meridian positions with unknown report times`() {
        assertNotNull(ScooterPosition.fromStatus("0", "77", null))
        val position = requireNotNull(ScooterPosition.fromStatus("12", "0", "unknown"))
        assertNull(position.statusUpdatedAt)
        assertNull(requireNotNull(ScooterPosition.fromStatus("12", "77", "0")).statusUpdatedAt)
    }
}
