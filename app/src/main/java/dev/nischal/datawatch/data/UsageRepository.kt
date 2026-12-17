package dev.nischal.datawatch.data

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import dev.nischal.datawatch.core.Fmt
import dev.nischal.datawatch.core.Period
import dev.nischal.datawatch.core.Periods
import dev.nischal.datawatch.core.Plan
import dev.nischal.datawatch.core.UsageAccess
import dev.nischal.datawatch.notify.Notifications
import dev.nischal.datawatch.tile.DataTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.min

data class AppUsage(
    val uid: Int,
    val label: String,
    val pkg: String?,
    val bytes: Long,
    val kind: AppKind
)

data class Snapshot(
    val usedPeriod: Long,
    val usedToday: Long,
    val used7d: Long,
    val limit: Long,
    val remaining: Long,
    val daysLeft: Int,
    val dayIndex: Int,
    val totalDays: Int,
    val budgetPerDay: Long,
    val periodStart: LocalDate,
    val periodEnd: LocalDate,
    val appsToday: List<AppUsage>,
    val apps7d: List<AppUsage>,
    val appsPeriod: List<AppUsage>,
    val otherPeriod: Long,
    val history: List<DayUsage>,
    val alerts: List<AlertEvent>,
    val updatedAt: Long,
    val demo: Boolean,
    val access: Boolean,
    val source: String,
    val note: String?
) {
    val fraction: Float get() = if (limit > 0) (usedPeriod.toFloat() / limit).coerceIn(0f, 1f) else 0f
    val usedPct: Float get() = if (limit > 0) usedPeriod.toFloat() / limit else 0f
}

data class UiState(
    val loading: Boolean = false,
    val snapshot: Snapshot? = null,
    val error: String? = null
)

class UsageRepository(
    private val context: Context,
    private val store: PlanStore,
    private val stats: NetworkStatsSource,
    private val perApp: PerAppStatsSource,
    private val apps: AppInfoResolver,
    private val history: HistoryStore
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** Fire-and-forget refresh. [onDone] runs on the main thread. */
    fun refresh(onDone: ((Snapshot?) -> Unit)? = null) {
        scope.launch {
            val snap = doRefresh()
            if (onDone != null) withContext(Dispatchers.Main) { onDone(snap) }
        }
    }

    /** Blocking-style refresh for WorkManager / tests. */
    suspend fun refreshNow(): Snapshot? = doRefresh()

    private suspend fun doRefresh(): Snapshot? = mutex.withLock {
        withContext(Dispatchers.IO) {
            _state.value = _state.value.copy(loading = true)
            try {
                val snap = compute()
                _state.value = UiState(loading = false, snapshot = snap, error = null)
                snap
            } catch (t: Throwable) {
                _state.value = _state.value.copy(loading = false, error = t.message ?: t.javaClass.simpleName)
                null
            }
        }
    }

    private fun compute(): Snapshot {
        val prefs = store.state.value
        val plan = prefs.plan
        val today = LocalDate.now()
        val period = Periods.current(plan, today)
        val periodKey = "${period.start}|${period.endExclusive}|${plan.limitBytes}"
        val now = System.currentTimeMillis()
        val startMs = Periods.millis(period.start)
        val endMs = min(Periods.millis(period.endExclusive), now + 1_000L)
        val todayMs = Periods.millis(today)
        val sevenStartMs = Periods.millis(today.minusDays(6))

        val access = UsageAccess.granted(context)
        val demo = prefs.demoMode
        var effectivePeriod = period

        var usedPeriod: Long
        val usedToday: Long
        val used7d: Long
        val mapPeriod: Map<Int, Long>
        val mapToday: Map<Int, Long>
        val map7d: Map<Int, Long>
        val historyDays: List<DayUsage>
        val source: String

        if (demo) {
            val d = DemoData.build(context, plan, period, today)
            effectivePeriod = Period(d.periodStart, d.periodEnd)
            usedPeriod = d.total
            usedToday = d.today
            used7d = d.sevenDays
            mapPeriod = d.perAppPeriod
            mapToday = d.perAppToday
            map7d = d.perApp7d
            historyDays = d.history
            source = "demo"
        } else {
            usedPeriod = if (access) stats.deviceUsage(startMs, endMs) ?: 0L else 0L
            usedToday = if (access) stats.deviceUsage(todayMs, endMs) ?: 0L else 0L
            used7d = if (access) stats.deviceUsage(sevenStartMs, endMs) ?: 0L else 0L
            mapPeriod = if (access) perApp.usage(startMs, endMs) ?: emptyMap() else emptyMap()
            mapToday = if (access) perApp.usage(todayMs, endMs) ?: emptyMap() else emptyMap()
            map7d = if (access) perApp.usage(sevenStartMs, endMs) ?: emptyMap() else emptyMap()
            historyDays = syncHistory(today)
            source = "${stats.deviceStrategy} / ${perApp.strategy}"
        }

        val limit = plan.limitBytes.coerceAtLeast(0L)
        val remaining = (limit - usedPeriod).coerceAtLeast(0L)
        val daysLeft = ChronoUnit.DAYS.between(today, effectivePeriod.endExclusive).toInt().coerceAtLeast(1)
        val dayIndex = (ChronoUnit.DAYS.between(effectivePeriod.start, today).toInt() + 1).coerceAtLeast(1)
        val budget = remaining / daysLeft

        val appSum = mapPeriod.values.sum()
        // The device summary and the sum of per-UID buckets are collected by different kernel
        // providers and can differ by a few KB (pending flush, offload). Never let the headline
        // read lower than the per-app total.
        if (!demo && access && appSum > usedPeriod) usedPeriod = appSum
        val other = (usedPeriod - appSum).coerceAtLeast(0L)

        // ---- Alerts: 50 / 80 / 100 % of the period limit, once per threshold per period ----
        val level = levelFor(usedPeriod, limit)
        if (prefs.periodKey != periodKey) {
            // New period (or first ever launch): remember where we stand without firing a burst.
            store.update { it.copy(highestFired = level, periodKey = periodKey) }
        } else if (prefs.alertsEnabled && level > prefs.highestFired) {
            for (l in intArrayOf(50, 80, 100)) {
                if (l > prefs.highestFired && l <= level) {
                    val msg = alertMessage(l, usedPeriod, limit)
                    history.addAlert(AlertEvent(now, l, msg))
                    Notifications.alert(context, l, msg)
                }
            }
            store.update { it.copy(highestFired = level) }
        }
        if (demo && prefs.highestFired == 0 && history.alerts().isEmpty()) {
            history.addAlert(AlertEvent(now - 2 * 3_600_000L, 50, alertMessage(50, usedPeriod, limit)))
        }

        val note = when {
            !demo && !access -> "Usage Access is not granted, so real numbers are unavailable."
            !demo && stats.lastError != null && usedPeriod == 0L -> "NetworkStats returned an error: ${stats.lastError}"
            demo -> "Demo data is on. Turn it off in Settings to read real NetworkStats."
            else -> null
        }

        val snapshot = Snapshot(
            usedPeriod = usedPeriod,
            usedToday = usedToday,
            used7d = used7d,
            limit = limit,
            remaining = remaining,
            daysLeft = daysLeft,
            dayIndex = dayIndex,
            totalDays = effectivePeriod.totalDays.coerceAtLeast(1),
            budgetPerDay = budget,
            periodStart = effectivePeriod.start,
            periodEnd = effectivePeriod.endExclusive,
            appsToday = toAppList(mapToday),
            apps7d = toAppList(map7d),
            appsPeriod = toAppList(mapPeriod),
            otherPeriod = other,
            history = historyDays.takeLast(30),
            alerts = history.alerts(),
            updatedAt = now,
            demo = demo,
            access = access,
            source = source,
            note = note
        )

        runCatching {
            TileService.requestListeningState(
                context, ComponentName(context, DataTileService::class.java)
            )
        }
        if (prefs.persistentNotification) Notifications.updatePersistent(context, snapshot)
        else Notifications.cancelPersistent(context)

        return snapshot
    }

    private fun levelFor(used: Long, limit: Long): Int {
        if (limit <= 0) return 0
        val pct = used.toDouble() / limit.toDouble()
        return when {
            pct >= 1.0 -> 100
            pct >= 0.8 -> 80
            pct >= 0.5 -> 50
            else -> 0
        }
    }

    private fun alertMessage(level: Int, used: Long, limit: Long): String = when (level) {
        100 -> "You've used ${Fmt.bytes(used)} of ${Fmt.bytes(limit)} — your plan limit is used up."
        80 -> "You've used 80% of your plan (${Fmt.bytes(used)} of ${Fmt.bytes(limit)}). ${Fmt.bytes((limit - used).coerceAtLeast(0))} left."
        else -> "You've used 50% of your plan (${Fmt.bytes(used)} of ${Fmt.bytes(limit)})."
    }

    private fun toAppList(map: Map<Int, Long>): List<AppUsage> {
        // Several raw UIDs can resolve to the same identity (all system UIDs, all removed app
        // UIDs, work-profile UIDs), so merge their bytes into a single truthful row instead of
        // showing duplicate "Uninstalled apps" rows.
        val merged = HashMap<Int, AppUsage>()
        for ((uid, bytes) in map) {
            if (bytes <= 0) continue
            val id = apps.resolve(uid)
            val rowUid = when (id.kind) {
                AppKind.TETHER -> AppInfoResolver.UID_TETHERING
                AppKind.REMOVED -> AppInfoResolver.UID_REMOVED
                AppKind.SYSTEM -> if (id.label == AppInfoResolver.LABEL_OTHER_USER) {
                    AppInfoResolver.UID_OTHER_USER_GROUP
                } else {
                    AppInfoResolver.UID_SYSTEM_GROUP
                }
                AppKind.APP -> uid
            }
            val existing = merged[rowUid]
            merged[rowUid] = if (existing == null) {
                AppUsage(rowUid, id.label, id.pkg, bytes, id.kind)
            } else {
                existing.copy(bytes = existing.bytes + bytes)
            }
        }
        return merged.values.sortedByDescending { it.bytes }
    }

    /**
     * Our own 30-day history. Days already cached are reused; today is always re-queried and
     * merged with max() so the row only grows during the day.
     */
    private fun syncHistory(today: LocalDate): List<DayUsage> {
        val from = today.minusDays(29)
        val out = ArrayList<DayUsage>(30)
        for (i in 0 until 30) {
            val d = from.plusDays(i.toLong())
            val cached = history.day(d)
            val bytes = if (cached != null && d != today) {
                cached
            } else {
                val end = min(Periods.millis(d.plusDays(1)), System.currentTimeMillis())
                val q = stats.deviceUsage(Periods.millis(d), end)
                q ?: cached ?: 0L
            }
            out.add(DayUsage(d, bytes))
        }
        history.mergeDays(out)
        return out
    }
}
