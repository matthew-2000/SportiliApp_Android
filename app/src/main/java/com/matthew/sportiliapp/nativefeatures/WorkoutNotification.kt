package com.matthew.sportiliapp.nativefeatures

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.matthew.sportiliapp.MainActivity
import com.matthew.sportiliapp.R
import com.matthew.sportiliapp.model.ActiveWorkout

/**
 * Ongoing notification of the workout in progress. On Android 16+ it asks to be shown as a Live Update
 * (status bar chip and lock screen); before that it is a normal ongoing notification with a progress bar.
 */
object WorkoutNotification {
    private const val ID = 7302
    private const val CHANNEL = "workout_running"
    /** A workout forgotten open should not stay in the shade for days. It stays open in the app. */
    private const val MAX_AGE = 12L * 60 * 60 * 1000

    fun sync(c: Context) {
        val manager = c.getSystemService(NotificationManager::class.java)
        val workout = CurrentWorkoutStore.value.value
        val left = workout?.let { it.startedAt + MAX_AGE - System.currentTimeMillis() } ?: 0
        if (workout == null || left <= 0) { manager.cancel(ID); return }
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, "Allenamento in corso", NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) })
        try { manager.notify(ID, build(c, workout).setTimeoutAfter(left).build()) } catch (_: SecurityException) { /* Notifications denied. */ }
    }

    private fun build(c: Context, workout: ActiveWorkout): NotificationCompat.Builder {
        val accent = c.getColor(R.color.widget_accent)
        val builder = NotificationCompat.Builder(c, CHANNEL)
            .setSmallIcon(R.drawable.ic_widget_workout)
            .setColor(accent)
            .setSubText(if (workout.isFinished) "Allenamento completato" else "Allenamento in corso")
            .setContentTitle(workout.name)
            .setContentText(workoutNotificationText(workout))
            .setShortCriticalText("${workout.completed}/${workout.total}")
            .setContentIntent(PendingIntent.getActivity(c, ID, MainActivity.dayIntent(c, workout.dayId), FLAGS))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(if (Build.VERSION.SDK_INT >= 31) NotificationCompat.CATEGORY_WORKOUT else NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true).setOnlyAlertOnce(true).setSilent(true).setShowWhen(false)
            .setRequestPromotedOngoing(true)
        if (Build.VERSION.SDK_INT >= 36) {
            builder.setStyle(NotificationCompat.ProgressStyle()
                .setProgressSegments(List(workout.total.coerceAtLeast(1)) { NotificationCompat.ProgressStyle.Segment(1).setColor(accent) })
                .setProgress(workout.completed))
        } else {
            builder.setProgress(workout.total, workout.completed, false)
        }
        if (workout.isFinished) builder.addAction(R.drawable.ic_rest_stop, "Concludi", action(c, WorkoutReceiver.FINISH, workout.id))
        else builder.addAction(R.drawable.ic_widget_play, if (workout.nextSet()?.set == null) "Fatto" else "Serie fatta",
            action(c, WorkoutReceiver.TICK, workout.id))
        return builder
    }

    private fun action(c: Context, name: String, id: String) = PendingIntent.getBroadcast(c, name.hashCode(),
        Intent(c, WorkoutReceiver::class.java).setAction(name).putExtra(WorkoutReceiver.WORKOUT, id), FLAGS)

    private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
}

/** "Panca piana · serie 3 di 4", or the summary once everything is ticked. */
internal fun workoutNotificationText(workout: ActiveWorkout): String {
    val next = workout.nextSet() ?: return workoutSummary(workout)
    return next.exercise.name + (next.set?.let { " · serie $it di ${next.sets}" } ?: "")
}

/** "1 di 3 esercizi · 5 serie" */
internal fun workoutSummary(workout: ActiveWorkout): String {
    val exercises = "${workout.completed} di ${workout.total} " + if (workout.total == 1) "esercizio" else "esercizi"
    return "$exercises · ${workout.completedSets} serie"
}

class WorkoutReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(WORKOUT) ?: return
        when (intent.action) {
            TICK -> CurrentWorkoutStore.tickNext(context, id)
            FINISH -> CurrentWorkoutStore.finish(context, id)
        }
    }

    companion object {
        const val TICK = "workout.tick"
        const val FINISH = "workout.finish"
        const val WORKOUT = "workout"
    }
}
