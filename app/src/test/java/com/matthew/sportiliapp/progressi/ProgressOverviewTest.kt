package com.matthew.sportiliapp.progressi

import com.matthew.sportiliapp.model.UserExerciseData
import com.matthew.sportiliapp.model.WeightLogEntry
import com.matthew.sportiliapp.model.WorkoutHistoryEntry
import com.matthew.sportiliapp.model.WorkoutWeightSession
import com.matthew.sportiliapp.model.WorkoutWeightSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ProgressOverviewTest {
    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 12, 22) // Tuesday
    private fun at(date: LocalDate) = date.atTime(18, 0).atZone(zone).toInstant().toEpochMilli()
    private fun singles(vararg values: Pair<LocalDate, Double>) = UserExerciseData(null,
        values.withIndex().associate { (i, v) -> "log-$i" to WeightLogEntry(v.second, at(v.first)) })
    private fun workout(date: LocalDate) = WorkoutHistoryEntry("w-$date", "A", "Giorno A", at(date) - 2_820_000, at(date), 3, 3, 10)

    @Test fun trendsMergeSetsAndSingleWeightsNewestExerciseFirst() {
        val trends = exerciseTrends(
            sessions = mapOf("panca_piana" to listOf(WorkoutWeightSession("s", at(today.minusDays(1)),
                listOf(WorkoutWeightSet(10, 40.0), WorkoutWeightSet(8, 50.0))))),
            data = mapOf("panca_piana" to singles(today.minusDays(20) to 45.0), "squat" to singles(today.minusDays(3) to 80.0)),
            names = mapOf("panca_piana" to "Panca Piana")
        )
        assertEquals(listOf("Panca Piana", "Squat"), trends.map { it.name })
        assertEquals(listOf(45.0, 50.0), trends[0].points.map { it.value })
        assertEquals(5.0, trends[0].change!!, 0.0)
        assertEquals(45.0, trends[0].newRecord!!.previousBest, 0.0)
        assertNull(trends[1].change)
        assertNull(trends[1].newRecord)
    }

    @Test fun exercisesWithOnlyNotesAreLeftOut() {
        assertTrue(exerciseTrends(emptyMap(), mapOf("plank" to UserExerciseData("nota", null)), emptyMap()).isEmpty())
    }

    @Test fun onlyRecentRecordsAreShown() {
        fun trend(key: String, daysAgo: Long) = ExerciseTrend(key, key, key,
            weightRecords(singles(today.minusDays(daysAgo + 10) to 20.0, today.minusDays(daysAgo) to 25.0))
                .map { com.matthew.sportiliapp.scheda.ProgressPoint(it.timestamp, it.weight) })
        val records = recentRecords(listOf(trend("old", 40), trend("a", 9), trend("b", 2)), at(today))
        assertEquals(listOf("b", "a"), records.map { it.first.key })
    }

    @Test fun monthSummaryCountsDaysOnceAndKeepsTheStreakUntilTheWeekEnds() {
        val history = listOf(workout(today.minusDays(4)), workout(today.minusDays(11)), workout(today.minusDays(25)))
        val trends = exerciseTrends(emptyMap(), mapOf("squat" to singles(today.minusDays(4) to 80.0)), emptyMap())
        val summary = progressSummary(trends, history, today)
        assertEquals(2, summary.trainingDaysThisMonth)
        assertEquals(2, summary.workoutsThisMonth)
        assertEquals(2, summary.weekStreak)
        assertEquals(0, progressSummary(emptyList(), listOf(workout(today.minusDays(15))), today).weekStreak)
    }

    @Test fun labelsReadLikeTheRestOfTheApp() {
        assertEquals("oggi", relativeDayLabel(today, today))
        assertEquals("ieri", relativeDayLabel(today.minusDays(1), today))
        assertEquals("6 giorni fa", relativeDayLabel(today.minusDays(6), today))
        assertEquals("1 min", durationLabel(10_000))
        assertEquals("1 h", durationLabel(3_600_000))
        assertEquals("1 h 5 min", durationLabel(3_900_000))
        assertEquals("3 di 3 esercizi · 10 serie · 47 min", historyDetails(workout(today)))
        assertEquals("Panca piana", exerciseDisplayName("panca_piana", emptyMap()))
    }
}
