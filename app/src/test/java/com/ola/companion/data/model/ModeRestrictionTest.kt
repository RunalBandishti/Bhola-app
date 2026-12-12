package com.ola.companion.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModeRestrictionTest {
    @Test
    fun absentModeItemMeansNotConfiguredAndNothingBlocked() {
        val response = RideRestrictionsResponse(
            status = "SUCCESS",
            data = listOf(RideRestrictionItem(itemId = "GEO_FENCING", status = "PUSHED")),
        )
        val parsed = ModeRestriction.from(response)
        assertFalse(parsed.configured)
        // Not configured must never read as "blocked".
        assertTrue(parsed.allowSport)
        assertTrue(parsed.allowHyper)
        assertNull(parsed.requestId)
    }

    @Test
    fun nullResponseIsUnset() {
        assertEquals(ModeRestriction.UNSET, ModeRestriction.from(null))
    }

    @Test
    fun readsFlagsRequestIdAndPushedState() {
        val response = RideRestrictionsResponse(
            data = listOf(
                RideRestrictionItem(
                    itemId = "MODE",
                    status = "PUSHED",
                    details = listOf(
                        RideRestrictionDetail(requestId = "req-1", isSportsModeEnabled = true, isHyperModeEnabled = false),
                    ),
                ),
            ),
        )
        val parsed = ModeRestriction.from(response)
        assertTrue(parsed.configured)
        assertTrue(parsed.allowSport)
        assertFalse(parsed.allowHyper)
        assertEquals("req-1", parsed.requestId)
        assertTrue(parsed.pushed)
    }

    @Test
    fun missingFlagsInsideAPresentItemDefaultToBlocked() {
        val response = RideRestrictionsResponse(
            data = listOf(
                RideRestrictionItem(
                    itemId = "MODE",
                    status = "ISSUED",
                    details = listOf(RideRestrictionDetail(requestId = " ")),
                ),
            ),
        )
        val parsed = ModeRestriction.from(response)
        assertTrue(parsed.configured)
        assertFalse(parsed.allowSport)
        assertFalse(parsed.allowHyper)
        // Blank requestId is treated as "no id yet" (create, not update).
        assertNull(parsed.requestId)
        assertFalse(parsed.pushed)
    }
}
