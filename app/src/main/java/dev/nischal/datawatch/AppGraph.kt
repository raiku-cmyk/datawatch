package dev.nischal.datawatch

import android.content.Context
import dev.nischal.datawatch.data.AppInfoResolver
import dev.nischal.datawatch.data.HistoryStore
import dev.nischal.datawatch.data.NetworkStatsSource
import dev.nischal.datawatch.data.PerAppStatsSource
import dev.nischal.datawatch.data.PlanStore
import dev.nischal.datawatch.data.UsageRepository

/** Hand-rolled dependency graph: one process-wide instance of each collaborator. */
object AppGraph {
    lateinit var prefs: PlanStore
        private set
    lateinit var history: HistoryStore
        private set
    lateinit var apps: AppInfoResolver
        private set
    lateinit var stats: NetworkStatsSource
        private set
    lateinit var perApp: PerAppStatsSource
        private set
    lateinit var repo: UsageRepository
        private set

    @Synchronized
    fun init(context: Context) {
        if (::repo.isInitialized) return
        val app = context.applicationContext
        prefs = PlanStore(app)
        history = HistoryStore(app)
        apps = AppInfoResolver(app)
        stats = NetworkStatsSource(app)
        perApp = PerAppStatsSource(app)
        repo = UsageRepository(app, prefs, stats, perApp, apps, history)
    }
}
