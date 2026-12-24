package com.nimavaziri.noto.domain.stats

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActivityStatsTest {

    private val zone = ZoneOffset.UTC
    private val hourMs = 3_600_000L

    private fun at(date: LocalDate, hour: Int): Long =
        date.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun today_sumsOnlyTodaySessionsAndFindsDominantActivity() {
        val today = LocalDate.of(2026, 12, 9)
        val yesterday = today.minusDays(1)
        val records = listOf(
            ActivityRecord("مطالعه", at(today, 9), 1 * hourMs),
            ActivityRecord("ورزش", at(today, 18), 30 * 60_000L),
            ActivityRecord("مطالعه", at(today, 20), 1 * hourMs),
            ActivityRecord("مطالعه", at(yesterday, 9), 5 * hourMs)
        )

        val s = ActivityStats.today(records, today, zone, goalMs = 2 * hourMs)

        assertEquals(2 * hourMs + 30 * 60_000L, s.totalMs)
        assertEquals(3, s.sessionCount)
        assertEquals(hourMs, s.longestMs)
        assertEquals("مطالعه", s.dominantActivity)
        assertEquals(1.25, s.goalRatio, 0.0001)
    }

    @Test
    fun weekStartFor_usesSaturdayAsFirstDay() {
        val wednesday = LocalDate.of(2026, 12, 9)
        assertEquals(LocalDate.of(2026, 12, 5), ActivityStats.weekStartFor(wednesday))
        assertEquals(
            LocalDate.of(2026, 12, 7),
            ActivityStats.weekStartFor(wednesday, DayOfWeek.MONDAY)
        )
    }

    @Test
    fun week_comparesWithPreviousWeekAndCountsProductiveDays() {
        val weekStart = LocalDate.of(2026, 12, 5)
        val prevStart = weekStart.minusDays(7)
        val records = listOf(
            ActivityRecord("مطالعه", at(weekStart, 10), 2 * hourMs),
            ActivityRecord("ورزش", at(weekStart.plusDays(3), 10), 1 * hourMs),
            ActivityRecord("مطالعه", at(prevStart, 10), 4 * hourMs)
        )

        val w = ActivityStats.week(records, weekStart, zone)

        assertEquals(7, w.days.size)
        assertEquals(3 * hourMs, w.totalMs)
        assertEquals(2, w.productiveDays)
        assertEquals(4 * hourMs, w.previousWeekTotalMs)
        assertEquals(-25, w.changePercent)
        assertEquals("مطالعه", w.byActivity.first().activityName)
    }

    @Test
    fun month_countsEveryDayAndComparesWithPreviousMonth() {
        val monthStart = LocalDate.of(2026, 2, 1)
        val records = listOf(
            ActivityRecord("مطالعه", at(monthStart, 9), 1 * hourMs),
            ActivityRecord("مطالعه", at(monthStart.minusDays(1), 9), 2 * hourMs)
        )

        val m = ActivityStats.month(records, monthStart, zone)

        assertEquals(28, m.days.size)
        assertEquals(1 * hourMs, m.totalMs)
        assertEquals(2 * hourMs, m.previousMonthTotalMs)
        assertEquals(-50, m.changePercent)
    }

    @Test
    fun changePercent_isNullWhenPreviousPeriodIsEmpty() {
        assertNull(changePercentOf(hourMs, 0L))
    }
}
