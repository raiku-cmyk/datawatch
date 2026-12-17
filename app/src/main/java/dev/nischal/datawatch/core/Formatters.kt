package dev.nischal.datawatch.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** Human-readable formatting. Bytes are decimal (1 GB = 1,000,000,000 B) to match Android Settings. */
object Fmt {
    private const val KB = 1_000.0
    private const val MB = 1_000_000.0
    private const val GB = 1_000_000_000.0

    fun bytes(b: Long): String {
        val v = abs(b).toDouble()
        return when {
            v >= GB -> String.format(Locale.US, "%.2f GB", v / GB)
            v >= MB -> String.format(Locale.US, "%.1f MB", v / MB)
            v >= KB -> String.format(Locale.US, "%.0f KB", v / KB)
            else -> "$b B"
        }
    }

    /** Compact form for chart axes / tight spots. */
    fun bytesShort(b: Long): String {
        val v = abs(b).toDouble()
        return when {
            v >= GB -> String.format(Locale.US, "%.1fG", v / GB)
            v >= MB -> String.format(Locale.US, "%.0fM", v / MB)
            v >= KB -> String.format(Locale.US, "%.0fK", v / KB)
            else -> "${b}B"
        }
    }

    fun pct(f: Float): String = "${(f.coerceIn(0f, 9.99f) * 100f).roundToInt()}%"

    private val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val dayFmtLong = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val dayFmtYear = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val weekdayFmt = DateTimeFormatter.ofPattern("EEEEE", Locale.ENGLISH)

    fun date(d: LocalDate): String = d.format(dayFmt)
    fun dateLong(d: LocalDate): String = d.format(dayFmtLong)
    fun dateYear(d: LocalDate): String = d.format(dayFmtYear)
    fun weekday(d: LocalDate): String = d.format(weekdayFmt)

    fun time(ms: Long): String {
        val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime()
        return String.format(Locale.US, "%02d:%02d", t.hour, t.minute)
    }

    fun dateTime(ms: Long): String {
        val dt = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
        return "${dayFmt.format(dt)}, ${time(ms)}"
    }
}
