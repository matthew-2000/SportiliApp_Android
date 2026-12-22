package com.matthew.sportiliapp.nativefeatures

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.matthew.sportiliapp.MainActivity
import com.matthew.sportiliapp.R
import com.matthew.sportiliapp.model.Giorno
import com.matthew.sportiliapp.model.Scheda
import com.matthew.sportiliapp.scheda.workoutProgress

object WorkoutSurface {
    private fun prefs(c: Context) = c.getSharedPreferences("workout_surface", Context.MODE_PRIVATE)
    /** Remembers the opened day; the widget shows the next one ("Prossimo allenamento"), like Home. */
    fun save(c: Context, id: String, day: Giorno, scheda: Scheda? = null) {
        val week = scheda?.let { workoutProgress(it) }?.let { "Sett. ${it.currentWeek} di ${it.totalWeeks}" }
        val nextId = scheda?.let { com.matthew.sportiliapp.scheda.nextDayKey(it.giorni.keys.toList(), id) } ?: id
        val shown = scheda?.giorni?.get(nextId) ?: day
        val shownId = if (scheda?.giorni?.get(nextId) != null) nextId else id
        prefs(c).edit().putString("id", id).putString("widget_id", shownId).putString("name", shown.name)
            .putInt("count", shown.gruppiMuscolari.values.sumOf { it.esercizi.size })
            .putString("groups", shown.gruppiMuscolari.values.joinToString(", ") { it.nome })
            .apply { if (week != null) putString("week", week) else remove("week") }
            .commit()
        refresh(c)
    }
    fun clear(c: Context) { prefs(c).edit().clear().putString("session", java.util.UUID.randomUUID().toString()).commit(); RestTimer.clear(c); CurrentWorkoutStore.finish(c); refresh(c) }
    fun session(c: Context): String? = prefs(c).getString("session", null)
    /** The day last opened from the card, also shown by the widget. */
    fun lastDayId(c: Context): String? = prefs(c).getString("id", null)
    fun update(c: Context, scheda: Scheda?) {
        CurrentWorkoutStore.reconcile(c, c.getSharedPreferences("shared", Context.MODE_PRIVATE).getString("code", "").orEmpty(), scheda)
        val id = prefs(c).getString("id", null) ?: return
        val day = scheda?.giorni?.get(id)
        if (day == null) { prefs(c).edit().remove("id").remove("widget_id").remove("name").remove("count").remove("groups").remove("week").commit(); refresh(c) }
        else save(c, id, day, scheda)
    }
    fun refresh(c: Context) { val m = AppWidgetManager.getInstance(c); WorkoutWidget().onUpdate(c, m, m.getAppWidgetIds(ComponentName(c, WorkoutWidget::class.java))) }
}
class WorkoutWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { widget ->
            val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                RemoteViews(mapOf(
                    SizeF(140f, 60f) to createViews(c, widget, compact = true),
                    SizeF(180f, 140f) to createViews(c, widget, compact = false)
                ))
            } else {
                val options = manager.getAppWidgetOptions(widget)
                createViews(c, widget, compact = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140) < 140 ||
                    options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180) < 180)
            }
            manager.updateAppWidget(widget, views)
        }
    }

    override fun onAppWidgetOptionsChanged(c: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        onUpdate(c, manager, intArrayOf(id))
    }

    /** The same local-only RemoteViews used by launchers and the debug preview. */
    internal fun createViews(c: Context, widget: Int, compact: Boolean): RemoteViews {
        val p = c.getSharedPreferences("workout_surface", Context.MODE_PRIVATE)
        // The workout in progress takes the place of the next one.
        val active = CurrentWorkoutStore.value.value
        val id = active?.dayId ?: p.getString("widget_id", null) ?: p.getString("id", null)
        val title = active?.name ?: p.getString("name", null)?.takeIf { it.isNotBlank() && id != null }
            ?: c.getString(R.string.widget_empty_title)
        val count = p.getInt("count", 0)
        val exercises = c.resources.getQuantityString(R.plurals.widget_exercise_count, count, count)
        val groups = p.getString("groups", null)?.takeIf { it.isNotBlank() }
        val detail = if (active != null) workoutSummary(active) else if (id == null) c.getString(R.string.widget_empty_detail)
            else listOfNotNull(groups, exercises).joinToString(" · ")
        val week = p.getString("week", null)?.takeIf { id != null && active == null }
        val label = c.getString(when {
            active == null -> R.string.widget_label
            active.isFinished -> R.string.widget_label_done
            else -> R.string.widget_label_active
        })
        val action = c.getString(when {
            active != null -> if (active.isFinished) R.string.widget_finish else R.string.widget_continue
            id == null -> R.string.widget_open_app
            else -> R.string.widget_open
        })
        val view = RemoteViews(c.packageName, if (compact) R.layout.workout_widget_compact else R.layout.workout_widget)
        view.setTextViewText(R.id.widget_title, title)
        view.setTextViewText(R.id.widget_detail, detail)
        view.setTextViewText(R.id.widget_action, action)
        view.setViewVisibility(R.id.widget_progress, if (active == null) android.view.View.GONE else android.view.View.VISIBLE)
        active?.let { view.setProgressBar(R.id.widget_progress, it.total, it.completed, false) }
        if (!compact) {
            view.setTextViewText(R.id.widget_label, label)
            view.setTextViewText(R.id.widget_week, week.orEmpty())
            view.setViewVisibility(R.id.widget_week, if (week == null) android.view.View.GONE else android.view.View.VISIBLE)
        }
        view.setContentDescription(R.id.widget_root, "${if (active != null) "$label. " else ""}$title. $detail. ${week?.let { "$it. " }.orEmpty()}$action")
        view.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, widget, MainActivity.dayIntent(c, id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        return view
    }
}
