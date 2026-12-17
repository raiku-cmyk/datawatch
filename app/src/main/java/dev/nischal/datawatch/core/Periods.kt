package dev.nischal.datawatch.core

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class Validity { DAILY, MONTHLY, CUSTOM }

data class Plan(
    val limitBytes: Long,
    val startDate: LocalDate,
    val validity: Validity,
    val customDays: Int = 30
)

/** A plan period: [start, endExclusive) in local dates. */
data class Period(val start: LocalDate, val endExclusive: LocalDate) {
    val totalDays: Int get() = ChronoUnit.DAYS.between(start, endExclusive).toInt()
    fun contains(d: LocalDate): Boolean = !d.isBefore(start) && d.isBefore(endExclusive)
}

object Periods {
    fun current(plan: Plan, today: LocalDate): Period = when (plan.validity) {
        Validity.DAILY -> Period(today, today.plusDays(1))
        Validity.MONTHLY -> monthly(plan.startDate, today)
        Validity.CUSTOM -> custom(plan.startDate, plan.customDays.coerceAtLeast(1), today)
    }

    /** Monthly cycles anchored on the start day-of-month, clamped in shorter months (31 -> 28/29/30). */
    private fun monthly(anchor: LocalDate, today: LocalDate): Period {
        val day = anchor.dayOfMonth
        var start = atDay(YearMonth.from(anchor), day)
        if (start.isAfter(today)) start = atDay(YearMonth.from(anchor).minusMonths(1), day)
        var next = atDay(YearMonth.from(start).plusMonths(1), day)
        while (!next.isAfter(today)) {
            start = next
            next = atDay(YearMonth.from(start).plusMonths(1), day)
        }
        return Period(start, next)
    }

    private fun atDay(ym: YearMonth, day: Int): LocalDate = ym.atDay(day.coerceAtMost(ym.lengthOfMonth()))

    private fun custom(anchor: LocalDate, n: Int, today: LocalDate): Period {
        val elapsed = ChronoUnit.DAYS.between(anchor, today)
        val block = Math.floorDiv(elapsed, n.toLong())
        val start = anchor.plusDays(block * n)
        return Period(start, start.plusDays(n.toLong()))
    }

    fun millis(d: LocalDate): Long = d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
