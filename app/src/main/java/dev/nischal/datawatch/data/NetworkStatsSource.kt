package dev.nischal.datawatch.data

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager

/**
 * Device-wide mobile totals via NetworkStatsManager.
 *
 * NetworkTemplate is @SystemApi, so only the public (networkType, subscriberId) entry points are
 * used. The right subscriberId differs per OEM (null works on most, "" on some), so every call
 * tries a short list of strategies and remembers the first one that succeeded. Mobile only:
 * ConnectivityManager.TYPE_MOBILE, never Wi-Fi.
 */
class NetworkStatsSource(context: Context) {
    private val nsm = context.getSystemService(NetworkStatsManager::class.java)

    @Volatile var deviceStrategy: String = "none"
        private set
    @Volatile var lastError: String? = null
        private set

    fun deviceUsage(startMs: Long, endMs: Long): Long? {
        if (startMs >= endMs) return 0L
        val attempts: List<Pair<String, () -> Long>> = listOf(
            "summaryForDevice(null)" to {
                val b: NetworkStats.Bucket? =
                    nsm.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null, startMs, endMs)
                b?.let { it.rxBytes + it.txBytes } ?: -1L
            },
            "summaryForDevice(\"\")" to {
                val b: NetworkStats.Bucket? =
                    nsm.querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, "", startMs, endMs)
                b?.let { it.rxBytes + it.txBytes } ?: -1L
            },
            "querySummary(null)" to { sumAll(nsm.querySummary(ConnectivityManager.TYPE_MOBILE, null, startMs, endMs)) },
            "querySummary(\"\")" to { sumAll(nsm.querySummary(ConnectivityManager.TYPE_MOBILE, "", startMs, endMs)) }
        )
        for ((name, call) in attempts) {
            try {
                val total = call()
                if (total >= 0) {
                    deviceStrategy = name
                    return total
                }
            } catch (t: Throwable) {
                lastError = "${t.javaClass.simpleName}: ${t.message}"
            }
        }
        return null
    }

    private fun sumAll(stats: NetworkStats?): Long {
        if (stats == null) return -1L
        var total = 0L
        val bucket = NetworkStats.Bucket()
        try {
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                total += bucket.rxBytes + bucket.txBytes
            }
        } finally {
            runCatching { stats.close() }
        }
        return total
    }
}
