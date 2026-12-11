package com.matthew.sportiliapp.avvisi

import com.matthew.sportiliapp.model.Avviso
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertsSeenTest {
    @Test
    fun `only active alerts not yet seen are unread`() {
        val now = 1_000L
        val alerts = listOf(
            Avviso(id = "a", titolo = "Chiusura"),
            Avviso(id = "b", titolo = "Orari", scadenza = 2_000L),
            Avviso(id = "c", titolo = "Scaduto", scadenza = 500L),
            Avviso(id = "", titolo = "Senza id")
        )
        assertEquals(2, unreadAlertCount(alerts, emptySet(), now))
        assertEquals(1, unreadAlertCount(alerts, setOf("a"), now))
        assertEquals(0, unreadAlertCount(alerts, setOf("a", "b"), now))
    }
}
