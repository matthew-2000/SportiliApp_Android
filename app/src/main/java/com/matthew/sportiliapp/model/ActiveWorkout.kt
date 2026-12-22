package com.matthew.sportiliapp.model

import java.util.UUID

/** One exercise of the workout in progress: a check per prescribed set, or a single one for free-form prescriptions. */
data class WorkoutExercise(val key: String, val name: String, val checks: List<String>) {
    val hasSets get() = checks != listOf(key)

    companion object {
        fun of(groupId: String, exerciseId: String, exercise: Esercizio): WorkoutExercise {
            val key = "$groupId/$exerciseId"
            val reps = workoutRepetitions(exercise.serie)
            return WorkoutExercise(key, exercise.name, if (reps.isEmpty()) listOf(key) else reps.indices.map { "$key/$it" })
        }
    }
}

fun workoutExercises(day: Giorno): List<WorkoutExercise> = day.gruppiMuscolari.flatMap { (groupId, group) ->
    group.esercizi.map { (exerciseId, exercise) -> WorkoutExercise.of(groupId, exerciseId, exercise) }
}

/** The next set to do, shown by the notification. [set] is null when the exercise has no single sets. */
data class NextSet(val exercise: WorkoutExercise, val check: String, val set: Int?, val sets: Int)

/** The workout in progress. Lives only on this phone; saved as JSON by CurrentWorkoutStore. */
data class ActiveWorkout(
    /** "code/plan start/day": the same day of a new plan is a different workout. */
    val scope: String,
    val name: String,
    val exercises: List<WorkoutExercise>,
    val startedAt: Long,
    val id: String = UUID.randomUUID().toString(),
    val checked: Set<String> = emptySet(),
    /** Exercise ticked last: the next set is looked for there first. */
    val lastExercise: String? = null
) {
    val owner get() = scope.substringBefore('/')
    val dayId get() = scope.substringAfterLast('/')
    val completed get() = exercises.count { isComplete(it) }
    val total get() = exercises.size
    val completedSets get() = exercises.filter { it.hasSets }.sumOf { exercise -> exercise.checks.count { it in checked } }
    val isFinished get() = total > 0 && completed == total

    fun isComplete(exercise: WorkoutExercise) = isComplete(exercise.checks)
    fun isComplete(checks: List<String>) = checks.isNotEmpty() && checked.containsAll(checks)

    fun toggle(checks: List<String>): ActiveWorkout = copy(
        checked = if (isComplete(checks)) checked - checks.toSet() else checked + checks,
        lastExercise = exercises.firstOrNull { it.checks.containsAll(checks) }?.key ?: lastExercise
    )

    /** Continues the exercise ticked last, then the first one still open in card order. */
    fun nextSet(): NextSet? {
        val exercise = exercises.firstOrNull { it.key == lastExercise && !isComplete(it) }
            ?: exercises.firstOrNull { !isComplete(it) } ?: return null
        val index = exercise.checks.indexOfFirst { it !in checked }
        return NextSet(exercise, exercise.checks[index], if (exercise.hasSets) index + 1 else null, exercise.checks.size)
    }

    /** The same workout on the day as it is now in [plan]; null when that day is gone. */
    fun reconciled(code: String, plan: Scheda?): ActiveWorkout? {
        val day = plan?.giorni?.entries?.firstOrNull { (id, _) -> scope(code, plan, id) == scope }?.value ?: return null
        return copy(name = day.name, exercises = workoutExercises(day))
    }

    /** Null when nothing was ticked: a workout opened and closed is not a workout. */
    fun historyEntry(endedAt: Long): WorkoutHistoryEntry? {
        if (completed == 0 && completedSets == 0 || owner.isEmpty()) return null
        return WorkoutHistoryEntry(id, owner, name, startedAt, endedAt, completed, total, completedSets)
    }

    companion object {
        fun scope(code: String, plan: Scheda, dayId: String) = "$code/${plan.dataInizio}/$dayId"
    }
}

/** A finished workout, stored only on this phone. Times are Unix milliseconds. */
data class WorkoutHistoryEntry(
    val id: String,
    /** User code: a phone can be shared by more accounts. */
    val owner: String,
    val dayName: String,
    val startedAt: Long,
    val endedAt: Long,
    val exercisesDone: Int,
    val exercisesTotal: Int,
    val setsDone: Int
) {
    val durationMillis: Long? get() = (endedAt - startedAt).takeIf { startedAt > 0 && it > 0 }
    val isComplete get() = exercisesTotal > 0 && exercisesDone >= exercisesTotal
}

/** Newest first, one entry per id, at most [limit]. */
fun List<WorkoutHistoryEntry>.withEntry(entry: WorkoutHistoryEntry, limit: Int = 300): List<WorkoutHistoryEntry> =
    (filter { it.id != entry.id } + entry).sortedByDescending { it.endedAt }.take(limit)
