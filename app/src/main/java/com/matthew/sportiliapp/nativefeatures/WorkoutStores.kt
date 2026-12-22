package com.matthew.sportiliapp.nativefeatures

import android.content.Context
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.matthew.sportiliapp.model.ActiveWorkout
import com.matthew.sportiliapp.model.ExerciseDataKey
import com.matthew.sportiliapp.model.Scheda
import com.matthew.sportiliapp.model.WorkoutExercise
import com.matthew.sportiliapp.model.WorkoutHistoryEntry
import com.matthew.sportiliapp.model.withEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val WORKOUT_PREFS = "workouts"
private fun prefs(c: Context) = c.getSharedPreferences(WORKOUT_PREFS, Context.MODE_PRIVATE)

/** The workout in progress. Every change is saved at once and mirrored to the notification and the widget. */
object CurrentWorkoutStore {
    private const val KEY = "active.v1"
    private val state = MutableStateFlow<ActiveWorkout?>(null)
    val value: StateFlow<ActiveWorkout?> = state.asStateFlow()

    /** Called once by the application, before any screen, receiver or widget can read the value. */
    fun load(c: Context) {
        state.value = prefs(c).getString(KEY, null)?.let { json ->
            try { Gson().fromJson(json, ActiveWorkout::class.java) } catch (_: JsonParseException) { null }
        }
    }

    /** Ends the running workout, if any, and starts [workout]. */
    fun start(c: Context, workout: ActiveWorkout) {
        archive(c)
        save(c, workout)
    }

    /** [exercises] is the day as it is now: the trainer may have changed it since the start. */
    fun toggle(c: Context, id: String, checks: List<String>, exercises: List<WorkoutExercise>? = null) {
        val current = state.value?.takeIf { it.id == id } ?: return
        save(c, current.copy(exercises = exercises ?: current.exercises).toggle(checks))
    }

    /** Notification action: ticks the next open set. */
    fun tickNext(c: Context, id: String) {
        val next = state.value?.takeIf { it.id == id }?.nextSet() ?: return
        toggle(c, id, listOf(next.check))
    }

    /** Closes the workout; it goes to the local history when something was ticked. */
    fun finish(c: Context, id: String? = null): WorkoutHistoryEntry? {
        if (id != null && state.value?.id != id) return null
        val entry = archive(c)
        if (state.value != null) save(c, null)
        return entry
    }

    /** Follows the trainer's changes to the day, for the notification, the widget and the history; closes the workout if the day is gone. */
    fun reconcile(c: Context, code: String, plan: Scheda?) {
        val current = state.value ?: return
        val updated = current.reconciled(code, plan)
        if (updated == null) finish(c) else if (updated != current) save(c, updated)
    }

    private fun archive(c: Context): WorkoutHistoryEntry? =
        state.value?.historyEntry(System.currentTimeMillis())?.also { WorkoutHistoryStore.append(c, it) }

    private fun save(c: Context, workout: ActiveWorkout?) {
        state.value = workout
        prefs(c).edit().apply { if (workout == null) remove(KEY) else putString(KEY, Gson().toJson(workout)) }.apply()
        WorkoutNotification.sync(c)
        WorkoutSurface.refresh(c)
    }
}

/** Finished workouts, only on this phone: no Firebase field. */
object WorkoutHistoryStore {
    private const val KEY = "history.v1"
    private val state = MutableStateFlow<List<WorkoutHistoryEntry>>(emptyList())
    val entries: StateFlow<List<WorkoutHistoryEntry>> = state.asStateFlow()

    fun load(c: Context) {
        state.value = prefs(c).getString(KEY, null)?.let { json ->
            try { Gson().fromJson(json, Array<WorkoutHistoryEntry>::class.java)?.toList() } catch (_: JsonParseException) { null }
        }.orEmpty().sortedByDescending { it.endedAt }
    }

    fun append(c: Context, entry: WorkoutHistoryEntry) {
        state.value = state.value.withEntry(entry)
        prefs(c).edit().putString(KEY, Gson().toJson(state.value)).apply()
    }
}

/** Firebase keys come from names ("panca_piana"): remembers the real names seen in the plans. */
object ExerciseNameCache {
    private fun prefs(c: Context) = c.getSharedPreferences("exercise_names", Context.MODE_PRIVATE)

    fun remember(c: Context, plan: Scheda) {
        val names = plan.giorni.values.flatMap { it.gruppiMuscolari.values }.flatMap { it.esercizi.values }
            .flatMap { it.name.split("+") }.map { it.trim() }.filter { it.isNotEmpty() }
        val editor = prefs(c).edit()
        names.forEach { editor.putString(ExerciseDataKey.canonical(it), it) }
        editor.apply()
    }

    /** Canonical key to name. */
    fun names(c: Context): Map<String, String> =
        prefs(c).all.mapNotNull { (key, name) -> (name as? String)?.let { key to it } }.toMap()
}
