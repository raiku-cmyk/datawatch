package dev.nischal.datawatch.data

import android.content.Context
import android.content.Intent
import dev.nischal.datawatch.core.Period
import dev.nischal.datawatch.core.Plan
import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Deterministic demo dataset used while the app runs on a device without mobile data (emulator,
 * Wi-Fi-only tablet) or when the user turns on "Demo data" in Settings. App names/icons are real
 * (taken from installed launcher apps); only the byte counts are synthetic.
 */
object DemoData {
    data class Result(
        val total: Long,
        val today: Long,
        val sevenDays: Long,
        val perAppPeriod: Map<Int, Long>,
        val perAppToday: Map<Int, Long>,
        val perApp7d: Map<Int, Long>,
        val history: List<DayUsage>,
        val periodStart: LocalDate,
        val periodEnd: LocalDate
    )

    private data class DemoApp(val uid: Int, val weight: Double)

    @Volatile
    private var cachedApps: List<DemoApp>? = null

    fun build(context: Context, plan: Plan, period: Period, today: LocalDate): Result {
        val limit = plan.limitBytes.coerceAtLeast(1L)
        val rnd = Random(today.toEpochDay() * 7919L + 13)
        val weights = HashMap<LocalDate, Double>()
        for (i in 29 downTo 0) {
            val d = today.minusDays(i.toLong())
            val weekend = d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY
            val base = if (weekend) 1.5 else 0.8
            weights[d] = base * (0.55 + rnd.nextDouble() * 0.9)
        }
        val peak = today.minusDays(5)
        weights[peak] = (weights[peak] ?: 1.0) * 2.0

        // Simulate a plan that is 40% of the way through its cycle, so the dashboard has a
        // meaningful progress bar, a 7-day chart that is smaller than the period total, etc.
        val totalDays = period.totalDays.coerceAtLeast(1)
        val elapsed = if (totalDays <= 1) 1 else (totalDays * 0.4).roundToInt().coerceIn(1, totalDays)
        val demoStart = today.minusDays((elapsed - 1).toLong())
        val demoEnd = demoStart.plusDays(totalDays.toLong())

        val periodDates = weights.keys.filter { !it.isBefore(demoStart) && !it.isAfter(today) }
        val sumW = periodDates.sumOf { weights[it] ?: 0.0 }.coerceAtLeast(0.0001)
        // Land at 86% of the plan used so far: far enough to show the warning colours and the
        // 80% alert state without pretending the plan is already exhausted.
        val scale = (limit * 0.86) / sumW

        val hist = weights.entries.sortedBy { it.key }.map { DayUsage(it.key, (it.value * scale).toLong()) }
        val total = hist.filter { !it.date.isBefore(demoStart) && !it.date.isAfter(today) }.sumOf { it.bytes }
        val todayBytes = hist.firstOrNull { it.date == today }?.bytes ?: 0L
        val sevenStart = today.minusDays(6)
        val seven = hist.filter { !it.date.isBefore(sevenStart) }.sumOf { it.bytes }

        val apps = apps(context)
        val sumAppW = apps.sumOf { it.weight }.coerceAtLeast(0.0001)

        fun split(totalBytes: Long): Map<Int, Long> {
            val m = HashMap<Int, Long>()
            if (apps.isEmpty()) return m
            apps.forEach { a -> m[a.uid] = (totalBytes * 0.94 * a.weight / sumAppW).toLong() }
            m[AppInfoResolver.UID_TETHERING] = (totalBytes * 0.04).toLong()
            m[AppInfoResolver.UID_REMOVED] = (totalBytes * 0.02).toLong()
            return m
        }

        return Result(
            total = total,
            today = todayBytes,
            sevenDays = seven,
            perAppPeriod = split(total),
            perAppToday = split(todayBytes),
            perApp7d = split(seven),
            history = hist,
            periodStart = demoStart,
            periodEnd = demoEnd
        )
    }

    private fun apps(context: Context): List<DemoApp> {
        cachedApps?.let { return it }
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val list = ArrayList<DemoApp>()
        val seen = HashSet<Int>()
        try {
            val resolved = pm.queryIntentActivities(intent, 0).sortedBy { it.activityInfo.packageName }
            for (ri in resolved) {
                val ai = ri.activityInfo.applicationInfo ?: continue
                if (ai.packageName == context.packageName) continue
                if (!seen.add(ai.uid)) continue
                val idx = list.size
                list.add(DemoApp(ai.uid, 100.0 - idx * 7.0))
                if (list.size >= 12) break
            }
        } catch (_: Throwable) {
        }
        cachedApps = list
        return list
    }
}
