package com.matthew.sportiliapp.scheda

import com.matthew.sportiliapp.model.Esercizio
import com.matthew.sportiliapp.model.Giorno
import com.matthew.sportiliapp.model.GruppoMuscolare
import com.matthew.sportiliapp.model.Scheda
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProposalFormatsTest {
    @Test fun restAndClockFormats() {
        assertEquals("1′30″", formatRest(90))
        assertEquals("1′", formatRest(60))
        assertEquals("45″", formatRest(45))
        assertEquals("2′05″", formatRest(125))
        assertEquals("1:02", formatClock(62))
        assertEquals("0:05", formatClock(5))
        assertEquals("1′30″", restLabel("1' 30\""))
        assertEquals("a piacere", restLabel("a piacere"))
        assertNull(restLabel(" "))
    }

    @Test fun setCountAndTimerSubtitle() {
        assertEquals(4, parseSetCount("4 × 8"))
        assertEquals(3, parseSetCount("3x12"))
        assertEquals(3, parseSetCount("3 × max"))
        assertEquals(4, parseSetCount("4 × 8 + 3 × 12"))
        assertEquals(0, parseSetCount("30 secondi"))
        assertEquals("Panca piana · dopo la serie 2 di 4", timerSubtitle("Panca piana", 2, 4))
        assertEquals("Panca piana", timerSubtitle("Panca piana", 0, 4))
        assertEquals("Panca piana · dopo la serie 4 di 4", timerSubtitle("Panca piana", 6, 4))
        assertNull(timerSubtitle(null, 1, 4))
    }

    @Test fun dayLettersAndPrescription() {
        assertEquals("A", dayLetter(1))
        assertEquals("C", dayLetter(3))
        assertEquals("27", dayLetter(27))
        assertEquals("4 × 8", prescriptionLabel(listOf(8, 8, 8, 8)))
        assertEquals("10-8-6", prescriptionLabel(listOf(10, 8, 6)))
        assertNull(prescriptionLabel(emptyList()))
    }

    @Test fun reportPlaceGoesAtTheStartOfTheMessage() {
        val scheda = Scheda("2026-11-02T09:00:00+0100", 6, linkedMapOf(
            "a" to Giorno("Giorno A", linkedMapOf("0" to GruppoMuscolare("Petto", linkedMapOf("e" to Esercizio("Panca piana", "4 × 8")))))
        ))
        assertEquals(listOf(REPORT_GENERAL, "Giorno A", "Giorno A · Panca piana"), reportPlaces(scheda))
        assertEquals("Dove: Giorno A · Panca piana\nNon torna", reportText("Giorno A · Panca piana", "Non torna"))
        assertEquals("Non torna", reportText(REPORT_GENERAL, "Non torna"))
    }
}
