package com.ola.companion.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScooterLockStatusTest {
    // The gateway sends enum names (LOCK/UNLOCK/PARTIAL_LOCK/PARTIAL_UNLOCK/
    // LOCK_STATUS_UNKNOWN), not the words "locked"/"unlocked".
    @Test
    fun recognizesExplicitLockStates() {
        assertEquals(true, ScooterStatus(lockStatus = " LOCK ").isLocked)
        assertEquals(false, ScooterStatus(lockStatus = "unlock").isLocked)
    }

    @Test
    fun treatsPartialStatesAsTheirResolvedLockState() {
        assertEquals(true, ScooterStatus(lockStatus = "PARTIAL_LOCK").isLocked)
        assertEquals(false, ScooterStatus(lockStatus = "PARTIAL_UNLOCK").isLocked)
        assertTrue(ScooterStatus(lockStatus = "PARTIAL_LOCK").isPartialLock)
        assertTrue(ScooterStatus(lockStatus = "PARTIAL_UNLOCK").isPartialLock)
        assertFalse(ScooterStatus(lockStatus = "LOCK").isPartialLock)
    }

    @Test
    fun keepsMissingAndUnexpectedLockStatesUnknown() {
        assertNull(ScooterStatus().isLocked)
        assertNull(ScooterStatus(lockStatus = "LOCK_STATUS_UNKNOWN").isLocked)
        assertNull(ScooterStatus(lockStatus = "failed").isLocked)
    }

    // trunk_status: ON = open, OFF = closed, anything else unknown.
    @Test
    fun readsTrunkState() {
        assertEquals(true, ScooterStatus(trunkStatus = "ON").isTrunkOpen)
        assertEquals(false, ScooterStatus(trunkStatus = " off ").isTrunkOpen)
        assertNull(ScooterStatus(trunkStatus = "TRUNK_STATUS_UNKNOWN").isTrunkOpen)
        assertNull(ScooterStatus().isTrunkOpen)
    }
}
