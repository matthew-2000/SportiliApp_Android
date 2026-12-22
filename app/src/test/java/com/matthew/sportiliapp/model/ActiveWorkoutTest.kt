package com.matthew.sportiliapp.model

import com.google.gson.Gson
import com.matthew.sportiliapp.nativefeatures.workoutNotificationText
import com.matthew.sportiliapp.nativefeatures.workoutSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveWorkoutTest {
    private val day = Giorno("Giorno A", linkedMapOf(
        "petto" to GruppoMuscolare("Petto", linkedMapOf(
            "e1" to Esercizio("Panca piana", "3x10"), "e2" to Esercizio("Croci", "a cedimento"))),
        "gambe" to GruppoMuscolare("Gambe", linkedMapOf("e1" to Esercizio("Squat", "12-10")))
    ))
    private val exercises = workoutExercises(day)
    private val workout = ActiveWorkout("AB12CD/2026-12-01/day-a", "Giorno A", exercises, startedAt = 1_000, id = "w1")
    private val bench = exercises[0]
    private val flyes = exercises[1]

    @Test fun setsAreReadFromThePrescriptionAndKeysDoNotClashAcrossGroups() {
        assertEquals(listOf(3, 1, 2), exercises.map { it.checks.size })
        assertTrue(bench.hasSets)
        assertFalse(flyes.hasSets)
        assertEquals(6, exercises.flatMap { it.checks }.toSet().size)
        assertEquals("AB12CD", workout.owner)
        assertEquals("day-a", workout.dayId)
    }

    @Test fun togglingOneSetOrTheWholeExercise() {
        val one = workout.toggle(listOf(bench.checks[1]))
        assertEquals(1, one.completedSets)
        assertEquals(0, one.completed)
        val all = one.toggle(bench.checks)
        assertEquals(3, all.completedSets)
        assertEquals(1, all.completed)
        assertEquals(emptySet<String>(), all.toggle(bench.checks).checked)
    }

    @Test fun nextSetStaysOnTheExerciseTickedLast() {
        assertEquals("Panca piana · serie 1 di 3", workoutNotificationText(workout))
        val squat = workout.toggle(listOf(exercises[2].checks[0]))
        assertEquals("Squat · serie 2 di 2", workoutNotificationText(squat))
        val back = squat.toggle(listOf(exercises[2].checks[1]))
        assertEquals("Panca piana · serie 1 di 3", workoutNotificationText(back))
        assertEquals("Croci", workoutNotificationText(back.toggle(bench.checks)))
    }

    @Test fun finishedWorkoutHasNoNextSet() {
        val done = exercises.fold(workout) { current, exercise -> current.toggle(exercise.checks) }
        assertTrue(done.isFinished)
        assertNull(done.nextSet())
        assertEquals("3 di 3 esercizi · 5 serie", workoutSummary(done))
        assertEquals(workoutSummary(done), workoutNotificationText(done))
        val entry = done.historyEntry(endedAt = 61_000)!!
        assertTrue(entry.isComplete)
        assertEquals(60_000L, entry.durationMillis)
        assertEquals("AB12CD", entry.owner)
    }

    @Test fun nothingTickedIsNotAWorkout() {
        assertNull(workout.historyEntry(2_000))
        // A free-form exercise counts even without single sets.
        assertEquals(1, workout.toggle(flyes.checks).historyEntry(2_000)!!.exercisesDone)
    }

    @Test fun trainerChangesReachTheRunningWorkout() {
        fun plan(vararg days: Pair<String, Giorno>) = Scheda("2026-12-01", 6, giorni = linkedMapOf(*days))
        val running = workout.toggle(bench.checks).toggle(flyes.checks)
        assertEquals(running, running.reconciled("AB12CD", plan("day-a" to day)))
        val shorter = day.copy(gruppiMuscolari = day.gruppiMuscolari - "gambe")
        val updated = running.reconciled("AB12CD", plan("day-a" to shorter))!!
        assertTrue(updated.isFinished)
        assertNull(updated.nextSet())
        assertTrue(updated.historyEntry(61_000)!!.isComplete)
        assertNull(running.reconciled("AB12CD", plan("day-b" to day)))
        assertNull(running.reconciled("ALTRO", plan("day-a" to day)))
        assertNull(running.reconciled("AB12CD", null))
    }

    @Test fun savedStateSurvivesAJsonRoundTrip() {
        val value = workout.toggle(bench.checks)
        val restored = Gson().fromJson(Gson().toJson(value), ActiveWorkout::class.java)
        assertEquals(value, restored)
        assertEquals("Croci", restored.nextSet()!!.exercise.name)
    }

    @Test fun historyKeepsNewestFirstWithoutDuplicates() {
        fun entry(id: String, end: Long) = WorkoutHistoryEntry(id, "AB12CD", "Giorno A", 0, end, 1, 3, 3)
        val list = listOf(entry("a", 10)).withEntry(entry("b", 30)).withEntry(entry("c", 20)).withEntry(entry("a", 40))
        assertEquals(listOf("a", "b", "c"), list.map { it.id })
        assertEquals(listOf("d", "a"), list.withEntry(entry("d", 50), limit = 2).map { it.id })
    }
}
