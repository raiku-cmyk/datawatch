package dev.nischal.datawatch.data

import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.net.ConnectivityManager

/**
 * Device-wide mobile totals via NetworkStatsManager.
 *
 * NetworkTemplate is @SystemApi, so only the public (networkType, subscriberId) entry points are
 * used. The right subscriberId differs per OEM (null works on most, "" on some), and the
 * device-level providers (Xt / BPF / per-UID) do not always agree on the last few KB.
 *
 * Every strategy is tried and the LARGEST answer wins. Stopping at the first strategy that
 * merely returned without throwing is not safe: on a device where `null` matches no
 * subscription the call succeeds with 0 bytes and the real usage is under the other id.
 * Mobile only: ConnectivityManager.TYPE_MOBILE, never Wi-Fi.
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
            "summaryForUser(null)" to {
                val b: NetworkStats.Bucket? =
                    nsm.querySummaryForUser(ConnectivityManager.TYPE_MOBILE, null, startMs, endMs)
                b?.let { it.rxBytes + it.txBytes } ?: -1L
            },
            "summaryForUser(\"\")" to {
                val b: NetworkStats.Bucket? =
                    nsm.querySummaryForUser(ConnectivityManager.TYPE_MOBILE, "", startMs, endMs)
                b?.let { it.rxBytes + it.txBytes } ?: -1L
            },
            "querySummary(null)" to { sumAll(nsm.querySummary(ConnectivityManager.TYPE_MOBILE, null, startMs, endMs)) },
            "querySummary(\"\")" to { sumAll(nsm.querySummary(ConnectivityManager.TYPE_MOBILE, "", startMs, endMs)) }
        )
        var best = -1L
        var bestName: String? = null
        for ((name, call) in attempts) {
            try {
                val total = call()
                if (total > best) {
                    best = total
                    bestName = name
                }
            } catch (t: Throwable) {
                lastError = "${t.javaClass.simpleName}: ${t.message}"
            }
        }
        if (best >= 0) {
            deviceStrategy = bestName ?: "none"
            return best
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
