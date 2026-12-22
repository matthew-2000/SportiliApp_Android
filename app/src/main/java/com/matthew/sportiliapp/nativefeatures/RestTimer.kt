package com.matthew.sportiliapp.nativefeatures

import android.app.*
import android.content.*
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.matthew.sportiliapp.MainActivity
import com.matthew.sportiliapp.R

/** One persisted deadline. No service or background loop is required. */
object RestTimer {
    private const val ID = 7301
    /** Seconds added by the action of the "rest finished" notification. */
    private const val AGAIN = 30
    private fun prefs(c: Context) = c.getSharedPreferences("native_surfaces", Context.MODE_PRIVATE)

    /** Calls [onChange] on the main thread whenever the timer starts, pauses or ends. Returns the function that stops it. */
    fun observe(c: Context, onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
        prefs(c).registerOnSharedPreferenceChangeListener(listener)
        return { prefs(c).unregisterOnSharedPreferenceChangeListener(listener) }
    }
    private fun owner(c: Context) = c.getSharedPreferences("shared", Context.MODE_PRIVATE).getString("code", "").orEmpty()
    fun deadline(c: Context): Long {
        val end = prefs(c).getLong("deadline", 0)
        if (end == 0L) return 0
        if (prefs(c).getString("owner", "") != owner(c) || owner(c).isEmpty()) { clear(c); return 0 }
        return end
    }
    fun remaining(c: Context): Int = ((deadline(c) - System.currentTimeMillis() + 999) / 1000).coerceAtLeast(0).toInt()
    private fun action(c: Context, name: String, generation: Long = prefs(c).getLong("deadline", 0)): PendingIntent =
        PendingIntent.getBroadcast(c, name.hashCode(), Intent(c, RestReceiver::class.java).setAction(name).putExtra("deadline", generation), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    fun total(c: Context): Int = prefs(c).getInt("total", 0)
    fun exerciseName(c: Context): String? = prefs(c).getString("exercise", null)
    /** "Serie 3 di 4 tra poco", when the exercise's set count is known. */
    fun nextSet(c: Context): String? = prefs(c).getString("next_set", null)
    /** Seconds left when the timer was paused (from the app or the notification); 0 when not paused. */
    fun paused(c: Context): Int =
        if (prefs(c).getString("owner", "") == owner(c) && owner(c).isNotEmpty()) prefs(c).getInt("paused", 0) else 0
    fun start(c: Context, seconds: Int, total: Int = seconds, exerciseName: String? = null, nextSet: String? = nextSet(c)) {
        clear(c)
        if (owner(c).isEmpty() || seconds <= 0) return
        val end = System.currentTimeMillis() + seconds.toLong() * 1000
        prefs(c).edit().putString("owner", owner(c)).putLong("deadline", end).putInt("total", total)
            .putString("exercise", exerciseName?.trim()?.takeIf { it.isNotEmpty() })
            .putString("next_set", nextSet).commit()
        schedule(c, end)
        show(c, end, false)
    }
    fun pause(c: Context) {
        val left = remaining(c)
        if (deadline(c) == 0L || left <= 0) return
        c.getSystemService(AlarmManager::class.java).cancel(action(c, "finish"))
        prefs(c).edit().remove("deadline").putInt("paused", left).commit()
        showPaused(c, left)
    }
    fun resume(c: Context) {
        val left = paused(c)
        if (left > 0) start(c, left, total(c), exerciseName(c), nextSet(c))
    }

    /** Sets done today per exercise, counted by timer starts; kept on the phone only. */
    fun completedSets(c: Context, exercise: String): Int = setPrefs(c).getInt(setKey(exercise), 0)
    fun recordSet(c: Context, exercise: String, sets: Int): Int {
        val next = (completedSets(c, exercise) + 1).let { if (sets > 0) it.coerceAtMost(sets) else it }
        setPrefs(c).edit().putInt(setKey(exercise), next).apply()
        return next
    }
    private fun setPrefs(c: Context): SharedPreferences {
        val p = c.getSharedPreferences("rest_sets", Context.MODE_PRIVATE)
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.ROOT).format(java.util.Date())
        if (p.getString("day", null) != today) p.edit().clear().putString("day", today).commit()
        return p
    }
    private fun setKey(exercise: String) = "set|${exercise.trim().lowercase()}"
    private fun schedule(c: Context, end: Long) {
        val alarms = c.getSystemService(AlarmManager::class.java)
        val pending = action(c, "finish", end)
        try {
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pending)
            else alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pending)
        } catch (_: SecurityException) { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, pending) }
    }
    fun restore(c: Context) {
        val end = deadline(c)
        if (end > System.currentTimeMillis()) { schedule(c, end); show(c, end, false) }
        else if (end > 0) finish(c, end)
    }

    fun clear(c: Context) {
        c.getSystemService(AlarmManager::class.java).cancel(action(c, "finish"))
        prefs(c).edit().remove("deadline").remove("owner").remove("total").remove("exercise")
            .remove("next_set").remove("paused").commit()
        c.getSystemService(NotificationManager::class.java).cancel(ID)
    }
    fun finish(c: Context, expected: Long) {
        if (deadline(c) != expected || expected == 0L || remaining(c) > 0) return
        val name = exerciseName(c)
        clear(c)
        show(c, 0, true, name)
    }
    /** A short extra rest, only if none has started meanwhile and the user is still the same. */
    fun again(c: Context, forOwner: String?, exercise: String?) {
        if (forOwner == owner(c) && deadline(c) == 0L && paused(c) == 0) start(c, AGAIN, exerciseName = exercise, nextSet = null)
    }
    fun refresh(c: Context) {
        val end = deadline(c)
        if (end > 0 && remaining(c) > 0) show(c, end, false)
        else if (end > 0) finish(c, end)
    }
    fun allowed(c: Context) = NotificationManagerCompat.from(c).areNotificationsEnabled() &&
        c.getSystemService(NotificationManager::class.java).getNotificationChannel("rest_finished")?.importance != NotificationManager.IMPORTANCE_NONE
    private fun show(c: Context, end: Long, finished: Boolean, exercise: String? = exerciseName(c)) {
        val manager = c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel("rest_running", "Recupero in corso", NotificationManager.IMPORTANCE_LOW))
        manager.createNotificationChannel(NotificationChannel("rest_finished", "Fine recupero", NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) })
        val open = PendingIntent.getActivity(c, ID, Intent(c, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val detail = if (finished) "Puoi iniziare la prossima serie." else "Tempo rimanente"
        val b = NotificationCompat.Builder(c, if (finished) "rest_finished" else "rest_running")
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setColor(c.getColor(R.color.widget_accent))
            // Same layout as the app's timer: exercise first, then the state; the countdown is the chronometer.
            .setSubText("Recupero")
            .setContentTitle(if (finished) "Recupero terminato" else exercise ?: "Recupero in corso")
            .setContentText(if (finished) exercise ?: detail else nextSet(c) ?: "Tempo rimanente")
            .setColorized(false)
            .setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(if (finished) NotificationCompat.CATEGORY_REMINDER else NotificationCompat.CATEGORY_PROGRESS)
            .setAutoCancel(finished)
            .setOnlyAlertOnce(!finished)
        if (finished) {
            b.setShowWhen(false)
                .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(exercise, detail).joinToString("\n")))
                .addAction(R.drawable.ic_rest_add, "Altri $AGAIN secondi", PendingIntent.getBroadcast(c, "again".hashCode(),
                    Intent(c, RestReceiver::class.java).setAction("again").putExtra("exercise", exercise).putExtra("owner", owner(c)),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        } else {
            b.setTimeoutAfter((end - System.currentTimeMillis()).coerceAtLeast(1))
                .setWhen(end).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true).setOngoing(true)
                .setRequestPromotedOngoing(true)
                .setProgress(total(c).coerceAtLeast(1), ((end - System.currentTimeMillis()) / 1000).toInt().coerceIn(0, total(c)), false)
                .addAction(R.drawable.ic_rest_add, "+15″", action(c, "extend"))
                .addAction(R.drawable.ic_rest_pause, "Pausa", action(c, "pause"))
                .addAction(R.drawable.ic_rest_stop, "Fine", action(c, "stop"))
        }
        try { manager.notify(ID, b.build()) } catch (_: SecurityException) { /* UI explains denied notifications. */ }
    }
    private fun showPaused(c: Context, left: Int) {
        val manager = c.getSystemService(NotificationManager::class.java)
        val open = PendingIntent.getActivity(c, ID, Intent(c, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val generation = 0L
        val b = NotificationCompat.Builder(c, "rest_running")
            .setSmallIcon(R.drawable.ic_rest_timer)
            .setColor(c.getColor(R.color.widget_accent))
            .setSubText("Recupero · in pausa")
            .setContentTitle(exerciseName(c) ?: "Recupero in pausa")
            .setContentText("${left / 60}:${"%02d".format(left % 60)} · ${nextSet(c) ?: "in pausa"}")
            .setContentIntent(open)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setShowWhen(false)
            .setProgress(total(c).coerceAtLeast(1), left.coerceIn(0, total(c)), false)
            .addAction(R.drawable.ic_rest_timer, "Riprendi", action(c, "resume", generation))
            .addAction(R.drawable.ic_rest_stop, "Fine", action(c, "stop", generation))
        try { manager.notify(ID, b.build()) } catch (_: SecurityException) { }
    }
}
class RestReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED) {
            RestTimer.restore(context)
            return
        }
        if (intent.action == "again") {
            RestTimer.again(context, intent.getStringExtra("owner"), intent.getStringExtra("exercise"))
            return
        }
        val expected = intent.getLongExtra("deadline", 0)
        if (expected == 0L && RestTimer.paused(context) > 0) {
            when (intent.action) {
                "resume" -> RestTimer.resume(context)
                "stop" -> RestTimer.clear(context)
            }
            return
        }
        if (RestTimer.deadline(context) != expected || expected == 0L) return
        when (intent.action) {
            "pause" -> RestTimer.pause(context)
            "stop" -> RestTimer.clear(context)
            "extend" -> if (RestTimer.remaining(context) > 0) RestTimer.start(context, RestTimer.remaining(context) + 15, RestTimer.total(context) + 15, RestTimer.exerciseName(context))
            "finish" -> RestTimer.finish(context, expected)
        }
    }
}
