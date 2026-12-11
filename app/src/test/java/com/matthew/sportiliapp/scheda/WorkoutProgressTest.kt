package com.matthew.sportiliapp.scheda

import com.matthew.sportiliapp.model.Esercizio
import com.matthew.sportiliapp.model.Giorno
import com.matthew.sportiliapp.model.GruppoMuscolare
import com.matthew.sportiliapp.model.Scheda
import java.time.OffsetDateTime
import java.util.Date
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WorkoutProgressTest {
    private fun date(value: String): Date = Date.from(OffsetDateTime.parse(value).toInstant())
    private val workout = Scheda(dataInizio = "2026-11-02T08:00:00+0100", durata = 6)

    @Test
    fun `week counts from the start date and stays within the card`() {
        assertEquals(1, workoutProgress(workout, date("2026-11-02T09:00:00+01:00"))?.currentWeek)
        assertEquals(4, workoutProgress(workout, date("2026-11-24T09:00:00+01:00"))?.currentWeek)
        assertEquals(6, workoutProgress(workout, date("2027-02-01T09:00:00+01:00"))?.currentWeek)
        assertEquals(1, workoutProgress(workout, date("2026-10-01T09:00:00+02:00"))?.currentWeek)
        assertEquals(1f, workoutProgress(workout, date("2027-02-01T09:00:00+01:00"))!!.fraction, 0f)
    }

    @Test
    fun `progress is absent when the card has no usable dates`() {
        assertNull(workoutProgress(workout.copy(dataInizio = "")))
        assertNull(workoutProgress(workout.copy(durata = 0)))
    }

    @Test
    fun `next day follows the last opened one and wraps around`() {
        val keys = listOf("a", "b", "c")
        assertEquals("a", nextDayKey(keys, null))
        assertEquals("b", nextDayKey(keys, "a"))
        assertEquals("a", nextDayKey(keys, "c"))
        assertEquals("a", nextDayKey(keys, "removed"))
        assertNull(nextDayKey(emptyList(), "a"))
    }

    @Test
    fun `day summary counts groups and exercises`() {
        val day = Giorno("A", linkedMapOf(
            "0" to GruppoMuscolare("Petto", linkedMapOf("x" to Esercizio("Panca", "4 × 8"), "y" to Esercizio("Croci", "3 × 12"))),
            "1" to GruppoMuscolare("Spalle", linkedMapOf("z" to Esercizio("Military", "4 × 10")))
        ))
        assertEquals("2 gruppi · 3 esercizi", daySummary(day))
        assertEquals("1 gruppo · 1 esercizio", daySummary(Giorno("B", linkedMapOf("0" to GruppoMuscolare("Gambe", linkedMapOf("x" to Esercizio("Squat", "5 × 5")))))))
    }

    @Test
    fun `weight change compares with the previous entry`() {
        assertNull(weightChangeLabel(60.0, null))
        assertEquals("Come la volta prima", weightChangeLabel(60.0, 60.0))
        assertEquals("+${formatWeight(2.5)} kg dalla volta prima", weightChangeLabel(62.5, 60.0))
        assertEquals("−5 kg dalla volta prima", weightChangeLabel(55.0, 60.0))
    }
}
