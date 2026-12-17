package dev.nischal.datawatch.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

data class DayUsage(val date: LocalDate, val bytes: Long)

data class AlertEvent(val time: Long, val level: Int, val message: String)

/** Tiny JSON-file store for our own 30-day history and alert log. Stays on the device. */
class HistoryStore(context: Context) {
    private val file = File(context.filesDir, "history.json")
    private var days: MutableMap<LocalDate, Long> = HashMap()
    private val events = ArrayList<AlertEvent>()
    private var loaded = false

    private fun ensureLoaded() {
        if (loaded) return
        loaded = true
        try {
            if (!file.exists()) return
            val root = JSONObject(file.readText())
            root.optJSONArray("days")?.let { da ->
                for (i in 0 until da.length()) {
                    val o = da.getJSONObject(i)
                    days[LocalDate.parse(o.getString("d"))] = o.getLong("b")
                }
            }
            root.optJSONArray("alerts")?.let { ea ->
                for (i in 0 until ea.length()) {
                    val o = ea.getJSONObject(i)
                    events.add(AlertEvent(o.getLong("t"), o.getInt("l"), o.getString("m")))
                }
            }
        } catch (_: Throwable) {
        }
    }

    @Synchronized
    fun day(d: LocalDate): Long? {
        ensureLoaded()
        return days[d]
    }

    @Synchronized
    fun mergeDays(newDays: List<DayUsage>) {
        ensureLoaded()
        var changed = false
        for (d in newDays) {
            val old = days[d.date]
            if (old == null || d.bytes > old) {
                days[d.date] = d.bytes
                changed = true
            }
        }
        if (changed) persist()
    }

    @Synchronized
    fun alerts(): List<AlertEvent> {
        ensureLoaded()
        return events.sortedByDescending { it.time }
    }

    @Synchronized
    fun addAlert(e: AlertEvent) {
        ensureLoaded()
        events.add(e)
        while (events.size > 50) events.removeAt(0)
        persist()
    }

    @Synchronized
    fun clearAlerts() {
        ensureLoaded()
        events.clear()
        persist()
    }

    private fun persist() {
        try {
            val root = JSONObject()
            val da = JSONArray()
            days.entries.sortedBy { it.key }.forEach {
                da.put(JSONObject().put("d", it.key.toString()).put("b", it.value))
            }
            val ea = JSONArray()
            events.forEach {
                ea.put(JSONObject().put("t", it.time).put("l", it.level).put("m", it.message))
            }
            root.put("days", da).put("alerts", ea)
            file.writeText(root.toString())
        } catch (_: Throwable) {
        }
    }
}
