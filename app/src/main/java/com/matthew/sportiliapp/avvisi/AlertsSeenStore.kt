package com.matthew.sportiliapp.avvisi

import android.content.Context
import com.matthew.sportiliapp.model.Avviso

/** Remembers on this phone which alerts the user has already seen; nothing is sent anywhere. */
object AlertsSeenStore {
    private const val KEY = "seen_ids"
    private fun prefs(c: Context) = c.getSharedPreferences("alerts_seen", Context.MODE_PRIVATE)

    fun seenIds(c: Context): Set<String> = prefs(c).getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    /** Keeps only ids still published, so the stored set cannot grow forever. */
    fun markSeen(c: Context, alerts: List<Avviso>): Set<String> {
        val ids = alerts.map { it.id }.filter { it.isNotBlank() }.toSet()
        prefs(c).edit().putStringSet(KEY, ids).apply()
        return ids
    }
}

/** Active alerts the user has not opened the Avvisi tab for yet. */
internal fun unreadAlertCount(alerts: List<Avviso>, seenIds: Set<String>, now: Long = System.currentTimeMillis()): Int =
    alerts.count { it.id.isNotBlank() && !it.isExpired(now) && it.id !in seenIds }
