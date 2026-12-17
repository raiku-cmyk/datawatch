package dev.nischal.datawatch.data

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager

/**
 * Per-UID mobile usage via the public NetworkStatsManager.querySummary(networkType, subscriberId,
 * start, end). Each bucket is already aggregated per UID; rx + tx are summed. TYPE_MOBILE keeps
 * Wi-Fi out.
 *
 * Both subscriber-id strategies are queried and the map with the larger total is returned: a
 * wrong subscriber id does not throw, it just returns an empty result, so taking the first
 * non-null answer could silently drop all per-app data on some devices.
 */
class PerAppStatsSource(context: Context) {
    private val nsm = context.getSystemService(NetworkStatsManager::class.java)

    @Volatile var strategy: String = "none"
        private set
    @Volatile var lastError: String? = null
        private set

    fun usage(startMs: Long, endMs: Long): Map<Int, Long>? {
        if (startMs >= endMs) return emptyMap()
        val attempts: List<Pair<String, String?>> = listOf(
            "querySummary(null)" to null,
            "querySummary(\"\")" to ""
        )
        var best: Map<Int, Long>? = null
        var bestName: String? = null
        var bestTotal = -1L
        for ((name, subscriberId) in attempts) {
            try {
                val stats: NetworkStats? =
                    nsm.querySummary(ConnectivityManager.TYPE_MOBILE, subscriberId, startMs, endMs)
                if (stats == null) continue
                val map = HashMap<Int, Long>()
                val bucket = NetworkStats.Bucket()
                try {
                    while (stats.hasNextBucket()) {
                        stats.getNextBucket(bucket)
                        val bytes = bucket.rxBytes + bucket.txBytes
                        if (bytes > 0) map[bucket.uid] = (map[bucket.uid] ?: 0L) + bytes
                    }
                } finally {
                    runCatching { stats.close() }
                }
                val total = map.values.sum()
                if (total > bestTotal) {
                    bestTotal = total
                    best = map
                    bestName = name
                }
            } catch (t: Throwable) {
                lastError = "${t.javaClass.simpleName}: ${t.message}"
            }
        }
        if (best != null) {
            strategy = bestName ?: "none"
            return best
        }
        return null
    }
}
