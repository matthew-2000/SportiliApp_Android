package com.matthew.sportiliapp.progressi

import com.matthew.sportiliapp.model.ExerciseDataKey
import com.matthew.sportiliapp.model.UserExerciseData
import com.matthew.sportiliapp.model.WorkoutHistoryEntry
import com.matthew.sportiliapp.model.WorkoutWeightSession
import com.matthew.sportiliapp.scheda.ProgressMetric
import com.matthew.sportiliapp.scheda.ProgressPoint
import com.matthew.sportiliapp.scheda.WeightLogRecord
import com.matthew.sportiliapp.scheda.progressPoints
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToLong

// Data of the Progressi tab. Same rules as iOS (ProgressOverview.swift): derived on the phone from
// weightSessions and weightLogs, plus the local workout history. No new Firebase field.

internal data class ProgressSummary(val trainingDaysThisMonth: Int, val weekStreak: Int, val workoutsThisMonth: Int)

internal fun localDate(timestamp: Long, zone: ZoneId = ZoneId.systemDefault()): LocalDate =
    Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

/** A day counts when a weight was saved or a workout was finished. Weeks are Monday to Sunday. */
internal fun progressSummary(
    trends: List<ExerciseTrend>, history: List<WorkoutHistoryEntry>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()
): ProgressSummary {
    val days = (trends.flatMap { it.points }.map { it.timestamp } + history.map { it.endedAt }).map { localDate(it, zone) }.toSet()
    fun LocalDate.monday() = with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val weeks = days.map { it.monday() }.toSet()
    // The current week may still be empty: the streak is alive if last week counted.
    var week = today.monday().let { if (it in weeks) it else it.minusWeeks(1) }
    var streak = 0
    while (week in weeks) { streak++; week = week.minusWeeks(1) }
    val month = YearMonth.from(today)
    return ProgressSummary(
        trainingDaysThisMonth = days.count { YearMonth.from(it) == month },
        weekStreak = streak,
        workoutsThisMonth = history.count { YearMonth.from(localDate(it.endedAt, zone)) == month }
    )
}

/** An entry that beat everything before it. */
internal data class NewRecord(val point: ProgressPoint, val previousBest: Double)

/** Heaviest weight of each saved entry (sets or single weight), oldest first. Never empty. */
internal data class ExerciseTrend(
    /** Key of the weight sessions. */
    val key: String,
    /** Key of single weights and notes; an old install may have saved them under a legacy key. */
    val dataKey: String,
    val name: String,
    val points: List<ProgressPoint>
) {
    val last get() = points.last()
    val change: Double? get() = if (points.size > 1) points.last().value - points.first().value else null
    val newRecord: NewRecord? get() {
        val best = points.maxOf { it.value }
        val index = points.indexOfFirst { it.value == best }
        return if (index > 0) NewRecord(points[index], points.take(index).maxOf { it.value }) else null
    }
}

internal fun weightRecords(data: UserExerciseData?): List<WeightLogRecord> = data?.weightLogs.orEmpty().mapNotNull { (id, entry) ->
    val weight = entry.weight
    val timestamp = entry.timestamp
    if (weight != null && timestamp != null) WeightLogRecord(id, weight, timestamp) else null
}.sortedBy { it.timestamp }

/** Most recently trained first. [names] maps canonical keys to the names seen in the plans. */
internal fun exerciseTrends(
    sessions: Map<String, List<WorkoutWeightSession>>, data: Map<String, UserExerciseData>, names: Map<String, String>
): List<ExerciseTrend> {
    // resolve() is what the exercise screen uses to find single weights: follow it so both show the same history.
    val dataKeys = names.mapValues { (_, name) -> ExerciseDataKey.resolve(name, data.keys) }
    val legacy = dataKeys.filter { (key, dataKey) -> key != dataKey }.values.toSet()
    return (sessions.keys + (data.keys - legacy) + dataKeys.filterValues { it in legacy }.keys).mapNotNull { key ->
        val dataKey = dataKeys[key] ?: key
        val points = progressPoints(sessions[key].orEmpty(), weightRecords(data[dataKey]), ProgressMetric.MAX).filter { it.value > 0 }
        if (points.isEmpty()) null else ExerciseTrend(key, dataKey, exerciseDisplayName(key, names), points)
    }.sortedWith(compareByDescending<ExerciseTrend> { it.last.timestamp }.thenBy { it.name })
}

internal fun exerciseDisplayName(key: String, names: Map<String, String>): String =
    names[key] ?: if (key.startsWith("exercise_")) "Esercizio"
    else key.replace('_', ' ').replaceFirstChar { it.titlecase(Locale.ITALIAN) }

/** New bests of the last [days] days, newest first. */
internal fun recentRecords(trends: List<ExerciseTrend>, now: Long, days: Int = 30, limit: Int = 3): List<Pair<ExerciseTrend, NewRecord>> =
    trends.mapNotNull { trend -> trend.newRecord?.let { trend to it } }
        .filter { (_, record) -> record.point.timestamp >= now - days * 86_400_000L }
        .sortedByDescending { (_, record) -> record.point.timestamp }.take(limit)

internal fun relativeDayLabel(date: LocalDate, today: LocalDate): String = when (val days = ChronoUnit.DAYS.between(date, today)) {
    0L -> "oggi"
    1L -> "ieri"
    in 2L..6L -> "$days giorni fa"
    else -> date.format(DateTimeFormatter.ofPattern(if (date.year == today.year) "d MMM" else "d MMM yyyy", Locale.ITALIAN))
}

internal fun durationLabel(millis: Long): String {
    val minutes = (millis / 60_000.0).roundToLong().coerceAtLeast(1)
    val rest = minutes % 60
    return when {
        minutes < 60 -> "$minutes min"
        rest == 0L -> "${minutes / 60} h"
        else -> "${minutes / 60} h $rest min"
    }
}

/** "3 di 3 esercizi · 10 serie · 47 min" */
internal fun historyDetails(entry: WorkoutHistoryEntry): String = listOfNotNull(
    "${entry.exercisesDone} di ${entry.exercisesTotal} " + if (entry.exercisesTotal == 1) "esercizio" else "esercizi",
    "${entry.setsDone} serie".takeIf { entry.setsDone > 0 },
    entry.durationMillis?.let(::durationLabel)
).joinToString(" · ")
