package com.matthew.sportiliapp.scheda

import com.matthew.sportiliapp.model.UserExerciseData
import com.matthew.sportiliapp.model.WeightLogEntry
import com.matthew.sportiliapp.model.WorkoutWeightSession
import com.matthew.sportiliapp.model.WorkoutWeightSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseProgressTest {
    private val day = 24L * 60 * 60 * 1000
    private fun session(id: String, ts: Long, vararg sets: Pair<Int, Double>) =
        WorkoutWeightSession(id, ts, sets.map { WorkoutWeightSet(it.first, it.second) })

    private val sessions = listOf(
        session("a", 10 * day, 8 to 40.0, 8 to 42.5),
        session("b", 20 * day, 8 to 45.0, 6 to 45.0)
    )
    private val singles = listOf(WeightLogRecord("s", 47.5, 15 * day))

    @Test fun maxMergesSessionsAndSinglesByTime() {
        val points = progressPoints(sessions, singles, ProgressMetric.MAX)
        assertEquals(listOf(42.5, 47.5, 45.0), points.map { it.value })
        assertEquals(listOf(10 * day, 15 * day, 20 * day), points.map { it.timestamp })
    }

    @Test fun volumeUsesOnlySessions() {
        val points = progressPoints(sessions, singles, ProgressMetric.VOLUME)
        assertEquals(listOf(8 * 40.0 + 8 * 42.5, 8 * 45.0 + 6 * 45.0), points.map { it.value })
    }

    @Test fun metricsWithoutDataAreHidden() {
        assertEquals(listOf(ProgressMetric.MAX, ProgressMetric.SINGLE), availableMetrics(emptyList(), singles))
        assertTrue(availableMetrics(emptyList(), emptyList()).isEmpty())
    }

    @Test fun rangeKeepsRecentPoints() {
        val points = progressPoints(sessions, singles, ProgressMetric.MAX)
        assertEquals(1, ProgressRange.MONTH.filter(points, now = 50 * day).size)
        assertEquals(2, ProgressRange.MONTH.filter(points, now = 45 * day).size)
        assertEquals(3, ProgressRange.ALL.filter(points, now = 1000 * day).size)
    }

    @Test fun statsAndLastTimeDeltas() {
        val stats = progressStats(progressPoints(sessions, singles, ProgressMetric.MAX))!!
        assertEquals(47.5, stats.record, 0.0)
        assertEquals(2.5, stats.change!!, 0.0)
        val (latest, rows) = lastTimeRows(sessions)!!
        assertEquals("b", latest.id)
        assertEquals(listOf(5.0, 2.5), rows.map { it.delta })
        assertNull(lastTimeRows(listOf(sessions.first()))!!.second.first().delta)
        assertNull(lastTimeRows(emptyList()))
    }

    @Test fun ticksAreRoundAndCoverRange() {
        val ticks = niceTicks(40.0, 52.5)
        assertTrue(ticks.first() <= 40.0 && ticks.last() >= 52.5)
        assertTrue(ticks.size in 3..6)
        assertTrue(niceTicks(50.0, 50.0).size >= 2)
    }

    @Test fun steppersMoveByTwoAndAHalf() {
        assertEquals("52.5".replace('.', ','), steppedWeight("50", null, WEIGHT_STEP).replace('.', ','))
        assertEquals("42.5".replace('.', ','), steppedWeight("", 40.0, WEIGHT_STEP).replace('.', ','))
        assertEquals("", steppedWeight("2", null, -WEIGHT_STEP))
        assertEquals("23.75".replace('.', ','), steppedWeight("21.25", null, WEIGHT_STEP).replace('.', ','))
        assertEquals("1", steppedReps("1", -1))
        assertEquals("9", steppedReps("8", 1))
    }

    @Test fun loggedTodayLooksAtEveryPart() {
        val now = 100 * day + 3_600_000
        val data = mapOf("panca" to UserExerciseData(weightLogs = mapOf("x" to WeightLogEntry(weight = 40.0, timestamp = now - 60_000))))
        assertTrue(isLoggedToday("Croci+Panca", { it.lowercase() }, data, emptyMap(), now))
        assertFalse(isLoggedToday("Croci", { it.lowercase() }, data, emptyMap(), now))
    }
}
