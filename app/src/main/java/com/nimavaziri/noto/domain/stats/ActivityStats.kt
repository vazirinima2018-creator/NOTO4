package com.nimavaziri.noto.domain.stats

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** One saved session, already converted from the database entity. */
data class ActivityRecord(
    val activityName: String,
    val startedAtUtcMillis: Long,
    val durationMs: Long
)

data class TodaySummary(
    val totalMs: Long,
    val sessionCount: Int,
    val longestMs: Long,
    val dominantActivity: String?,
    val goalMs: Long,
    val goalRatio: Double
)

data class DailyTotal(val date: LocalDate, val totalMs: Long)

data class ActivityTotal(val activityName: String, val totalMs: Long)

data class WeekSummary(
    val days: List<DailyTotal>,
    val totalMs: Long,
    val previousWeekTotalMs: Long,
    val productiveDays: Int,
    val byActivity: List<ActivityTotal>
) {
    val changePercent: Int? get() = changePercentOf(totalMs, previousWeekTotalMs)
}

data class MonthSummary(
    val month: LocalDate,
    val days: List<DailyTotal>,
    val totalMs: Long,
    val previousMonthTotalMs: Long,
    val byActivity: List<ActivityTotal>
) {
    val changePercent: Int? get() = changePercentOf(totalMs, previousMonthTotalMs)
}

/** Percent change from previous to current. Null when there is no previous data. */
fun changePercentOf(current: Long, previous: Long): Int? {
    if (previous <= 0L) return null
    return (((current - previous) * 100) / previous).toInt()
}

/**
 * Statistics from real session records.
 * A session belongs to the day on which it started (in the given time zone).
 */
object ActivityStats {

    const val DEFAULT_DAILY_GOAL_MS: Long = 2L * 60 * 60 * 1000

    fun localDateOf(utcMillis: Long, zone: ZoneId): LocalDate =
        Instant.ofEpochMilli(utcMillis).atZone(zone).toLocalDate()

    /** First day of the week that contains [date]. Default first day is Saturday (Iranian week). */
    fun weekStartFor(date: LocalDate, firstDay: DayOfWeek = DayOfWeek.SATURDAY): LocalDate {
        val diff = (date.dayOfWeek.value - firstDay.value + 7) % 7
        return date.minusDays(diff.toLong())
    }

    fun today(
        records: List<ActivityRecord>,
        day: LocalDate,
        zone: ZoneId,
        goalMs: Long = DEFAULT_DAILY_GOAL_MS
    ): TodaySummary {
        val todays = inRange(records, zone, day, day.plusDays(1))
        val total = todays.sumOf { it.durationMs.coerceAtLeast(0L) }
        val safeGoal = goalMs.coerceAtLeast(1L)
        return TodaySummary(
            totalMs = total,
            sessionCount = todays.size,
            longestMs = todays.maxOfOrNull { it.durationMs.coerceAtLeast(0L) } ?: 0L,
            dominantActivity = activityTotals(todays).firstOrNull()?.activityName,
            goalMs = safeGoal,
            goalRatio = total.toDouble() / safeGoal
        )
    }

    fun week(
        records: List<ActivityRecord>,
        weekStart: LocalDate,
        zone: ZoneId
    ): WeekSummary {
        val totals = dailyTotals(records, zone)
        val days = (0L..6L).map { offset ->
            val date = weekStart.plusDays(offset)
            DailyTotal(date, totals[date] ?: 0L)
        }
        return WeekSummary(
            days = days,
            totalMs = days.sumOf { it.totalMs },
            previousWeekTotalMs = totalBetween(totals, weekStart.minusDays(7), weekStart),
            productiveDays = days.count { it.totalMs > 0L },
            byActivity = activityTotals(inRange(records, zone, weekStart, weekStart.plusDays(7)))
        )
    }

    fun month(
        records: List<ActivityRecord>,
        monthStart: LocalDate,
        zone: ZoneId
    ): MonthSummary {
        val first = monthStart.withDayOfMonth(1)
        val totals = dailyTotals(records, zone)
        val days = (0 until first.lengthOfMonth()).map { i ->
            val date = first.plusDays(i.toLong())
            DailyTotal(date, totals[date] ?: 0L)
        }
        return MonthSummary(
            month = first,
            days = days,
            totalMs = days.sumOf { it.totalMs },
            previousMonthTotalMs = totalBetween(totals, first.minusMonths(1), first),
            byActivity = activityTotals(inRange(records, zone, first, first.plusMonths(1)))
        )
    }

    private fun dailyTotals(records: List<ActivityRecord>, zone: ZoneId): Map<LocalDate, Long> =
        records
            .groupBy { localDateOf(it.startedAtUtcMillis, zone) }
            .mapValues { (_, list) -> list.sumOf { it.durationMs.coerceAtLeast(0L) } }

    private fun totalBetween(
        totals: Map<LocalDate, Long>,
        fromInclusive: LocalDate,
        toExclusive: LocalDate
    ): Long =
        totals
            .filterKeys { !it.isBefore(fromInclusive) && it.isBefore(toExclusive) }
            .values
            .sum()

    private fun inRange(
        records: List<ActivityRecord>,
        zone: ZoneId,
        fromInclusive: LocalDate,
        toExclusive: LocalDate
    ): List<ActivityRecord> =
        records.filter {
            val d = localDateOf(it.startedAtUtcMillis, zone)
            !d.isBefore(fromInclusive) && d.isBefore(toExclusive)
        }

    private fun activityTotals(records: List<ActivityRecord>): List<ActivityTotal> =
        records
            .groupBy { it.activityName.trim() }
            .map { (name, list) -> ActivityTotal(name, list.sumOf { it.durationMs.coerceAtLeast(0L) }) }
            .sortedByDescending { it.totalMs }
}
