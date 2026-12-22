package com.matthew.sportiliapp.scheda

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutUiStateTest {
    @Test fun supersetPartsGetTheirOwnPrescriptionOnlyWhenTheyMatch() {
        assertEquals("4x12", partSerie("4x10 + 4x12", 2, 1))
        assertNull(partSerie("4x10", 2, 1))
        assertNull(partSerie("4x10 + 4x12 + 4x8", 2, 0))
    }

    @Test fun restBarTellsAnEndedRestFromAStoppedOne() {
        val running = RestBarState(deadline = 100_000, total = 60)
        assertTrue(running.endedBy(RestBarState(), now = 100_000))
        assertFalse("stopped early", running.endedBy(RestBarState(), now = 80_000))
        assertFalse("restarted", running.endedBy(RestBarState(deadline = 160_000), now = 100_000))
        assertFalse(RestBarState(paused = 20).endedBy(RestBarState(), now = 100_000))
    }
}
