package com.nimavaziri.noto.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.R
import com.nimavaziri.noto.data.local.ActivitySessionDao
import com.nimavaziri.noto.data.local.ActivitySessionEntity
import com.nimavaziri.noto.data.local.NotoDatabase
import com.nimavaziri.noto.domain.stats.ActivityRecord
import com.nimavaziri.noto.domain.stats.ActivityStats
import com.nimavaziri.noto.domain.stats.ActivityTotal
import com.nimavaziri.noto.domain.stats.DailyTotal
import com.nimavaziri.noto.domain.stats.MonthSummary
import com.nimavaziri.noto.domain.stats.TodaySummary
import com.nimavaziri.noto.domain.stats.WeekSummary
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private enum class StatsTimeRange { TODAY, WEEK, MONTH }

private val CHART_PALETTE = listOf(
    Color(0xFF00796B), // Forest Teal
    Color(0xFF0288D1), // Cerulean
    Color(0xFF7B1FA2), // Purple
    Color(0xFFE65100), // Deep Orange
    Color(0xFF388E3C), // Green
    Color(0xFFC2185B), // Pink
    Color(0xFFF57F17), // Amber
    Color(0xFF455A64)  // Blue Grey
)

private fun formatDurationDisplay(ms: Long, isPersian: Boolean): String {
    if (ms <= 0L) return if (isPersian) "۰ دقیقه" else "0m"
    val totalSeconds = ms / 1000
    val totalMinutes = totalSeconds / 60
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (isPersian) {
        when {
            hours > 0 && minutes > 0 -> "${toPersianDigits(hours)} ساعت و ${toPersianDigits(minutes)} دقیقه"
            hours > 0 -> "${toPersianDigits(hours)} ساعت"
            minutes > 0 -> "${toPersianDigits(minutes)} دقیقه"
            else -> "کمتر از یک دقیقه"
        }
    } else {
        when {
            hours > 0 && minutes > 0 -> "${hours}h ${minutes}m"
            hours > 0 -> "${hours}h"
            minutes > 0 -> "${minutes}m"
            else -> "< 1m"
        }
    }
}

private fun toPersianDigits(num: Any): String {
    val persianChars = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val s = num.toString()
    val sb = StringBuilder(s.length)
    for (ch in s) {
        if (ch in '0'..'9') sb.append(persianChars[ch - '0'])
        else sb.append(ch)
    }
    return sb.toString()
}

@Composable
fun ActivityStatsScreen(
    isPersian: Boolean,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val dao: ActivitySessionDao = remember(context) { NotoDatabase.getInstance(context).activitySessionDao() }
    val sessions: List<ActivitySessionEntity> by dao.getAllSessionsFlow().collectAsStateWithLifecycle(initialValue = emptyList())

    val records = remember(sessions) {
        sessions.map { s: ActivitySessionEntity ->
            ActivityRecord(
                activityName = s.activityName,
                startedAtUtcMillis = s.startedAtUtcMillis,
                durationMs = s.accumulatedMs
            )
        }
    }

    var selectedRange by rememberSaveable { mutableStateOf(StatsTimeRange.TODAY) }
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now(zone) }
    val weekStart = remember(today) { ActivityStats.weekStartFor(today) }
    val monthStart = remember(today) { today.withDayOfMonth(1) }

    val todaySummary = remember(records, today, zone) {
        ActivityStats.today(records, today, zone)
    }
    val weekSummary = remember(records, weekStart, zone) {
        ActivityStats.week(records, weekStart, zone)
    }
    val monthSummary = remember(records, monthStart, zone) {
        ActivityStats.month(records, monthStart, zone)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.action_close)
                    )
                }
                Text(
                    text = if (isPersian) "آمار و تحلیل فعالیت‌ها" else "Activity Analytics",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        item {
            RangeSelectorTabs(
                selected = selectedRange,
                onSelect = { selectedRange = it },
                isPersian = isPersian
            )
        }

        item {
            AnimatedContent(
                targetState = selectedRange,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "stats_tab_content"
            ) { range ->
                when (range) {
                    StatsTimeRange.TODAY -> TodayStatsSection(todaySummary, isPersian)
                    StatsTimeRange.WEEK -> WeekStatsSection(weekSummary, isPersian)
                    StatsTimeRange.MONTH -> MonthStatsSection(monthSummary, isPersian)
                }
            }
        }
    }
}

@Composable
private fun RangeSelectorTabs(
    selected: StatsTimeRange,
    onSelect: (StatsTimeRange) -> Unit,
    isPersian: Boolean
) {
    val items = listOf(
        StatsTimeRange.TODAY to if (isPersian) "امروز" else "Today",
        StatsTimeRange.WEEK to if (isPersian) "این هفته" else "This Week",
        StatsTimeRange.MONTH to if (isPersian) "این ماه" else "This Month"
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (range, title) ->
            val isSelected = selected == range
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clickable { onSelect(range) },
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                border = BorderStroke(
                    1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayStatsSection(summary: TodaySummary, isPersian: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DailyGoalProgressCard(summary, isPersian)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Timer,
                title = if (isPersian) "مجموع زمان" else "Total Time",
                value = formatDurationDisplay(summary.totalMs, isPersian),
                accent = true
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.QueryStats,
                title = if (isPersian) "تعداد جلسات" else "Sessions",
                value = if (isPersian) "${toPersianDigits(summary.sessionCount)} جلسه" else "${summary.sessionCount} sessions"
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.HourglassBottom,
                title = if (isPersian) "طولانی‌ترین" else "Longest",
                value = formatDurationDisplay(summary.longestMs, isPersian)
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Stars,
                title = if (isPersian) "تمرکز اصلی" else "Top Focus",
                value = summary.dominantActivity ?: (if (isPersian) "—" else "None")
            )
        }

        if (summary.sessionCount == 0) {
            EmptyStatsNotice(
                message = if (isPersian) "امروز هنوز هیچ فعالیتی ثبت نکرده‌اید. با دکمه + در پایین صفحه اولین فعالیت امروز را آغاز کنید."
                else "No activity recorded today yet. Start your first session via the + button."
            )
        }
    }
}

@Composable
private fun WeekStatsSection(summary: WeekSummary, isPersian: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.DateRange,
                title = if (isPersian) "مجموع هفته" else "Weekly Total",
                value = formatDurationDisplay(summary.totalMs, isPersian),
                accent = true
            )
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.CheckCircle,
                title = if (isPersian) "روزهای فعال" else "Active Days",
                value = if (isPersian) "${toPersianDigits(summary.productiveDays)} از ۷ روز" else "${summary.productiveDays} of 7 days"
            )
        }

        ChangeComparisonCard(
            changePercent = summary.changePercent,
            label = if (isPersian) "نسبت به هفته گذشته" else "vs. previous week",
            isPersian = isPersian
        )

        ChartCard(title = if (isPersian) "نمودار ساعات روزانه هفته" else "Daily Hours Breakdown") {
            WeeklyBarChart(days = summary.days, isPersian = isPersian)
        }

        ChartCard(title = if (isPersian) "روند خطی فعالیت" else "Activity Trend") {
            TrendLineChart(days = summary.days, isPersian = isPersian)
        }

        if (summary.byActivity.isNotEmpty()) {
            ChartCard(title = if (isPersian) "تفکیک بر اساس نوع فعالیت" else "Activity Breakdown") {
                ActivityDonutChart(byActivity = summary.byActivity, totalMs = summary.totalMs, isPersian = isPersian)
            }
        } else {
            EmptyStatsNotice(
                message = if (isPersian) "در این هفته هیچ جلسه‌ای ثبت نشده است." else "No sessions recorded this week."
            )
        }
    }
}

@Composable
private fun MonthStatsSection(summary: MonthSummary, isPersian: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.DateRange,
                title = if (isPersian) "مجموع ماه" else "Monthly Total",
                value = formatDurationDisplay(summary.totalMs, isPersian),
                accent = true
            )
            val activeDays = summary.days.count { it.totalMs > 0 }
            SummaryStatCard(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.CheckCircle,
                title = if (isPersian) "روزهای پرکار" else "Active Days",
                value = if (isPersian) "${toPersianDigits(activeDays)} روز" else "$activeDays days"
            )
        }

        ChangeComparisonCard(
            changePercent = summary.changePercent,
            label = if (isPersian) "نسبت به ماه گذشته" else "vs. previous month",
            isPersian = isPersian
        )

        ChartCard(title = if (isPersian) "روند فعالیت در طول روزهای ماه" else "Daily Trend Across the Month") {
            TrendLineChart(days = summary.days, isPersian = isPersian)
        }

        if (summary.byActivity.isNotEmpty()) {
            ChartCard(title = if (isPersian) "توزیع سهم هر فعالیت در این ماه" else "Monthly Distribution") {
                ActivityDonutChart(byActivity = summary.byActivity, totalMs = summary.totalMs, isPersian = isPersian)
            }
        } else {
            EmptyStatsNotice(
                message = if (isPersian) "در این ماه هیچ جلسه‌ای ثبت نشده است." else "No sessions recorded this month."
            )
        }
    }
}

@Composable
private fun DailyGoalProgressCard(summary: TodaySummary, isPersian: Boolean) {
    val progress = (summary.goalRatio.toFloat()).coerceIn(0f, 1f)
    val percentage = (summary.goalRatio * 100).toInt()
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isPersian) "هدف روزانه فعالیت (۲ ساعت)" else "Daily Goal (2 hours)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isPersian) "${toPersianDigits(percentage)}٪" else "$percentage%",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )
            Text(
                text = if (isPersian) {
                    if (summary.totalMs >= summary.goalMs) "تبریک! هدف روزانه شما تکمیل شد."
                    else "${formatDurationDisplay(summary.goalMs - summary.totalMs, true)} تا رسیدن به هدف امروز باقی مانده است."
                } else {
                    if (summary.totalMs >= summary.goalMs) "Great job! Daily goal achieved."
                    else "${formatDurationDisplay(summary.goalMs - summary.totalMs, false)} remaining to reach goal."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SummaryStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    title: String,
    value: String,
    accent: Boolean = false
) {
    OutlinedCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(
            containerColor = if (accent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ChangeComparisonCard(changePercent: Int?, label: String, isPersian: Boolean) {
    if (changePercent == null) return
    val isPositive = changePercent >= 0
    val icon = if (isPositive) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown
    val color = if (isPositive) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error

    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        colors = CardDefaults.outlinedCardColors(containerColor = color.copy(alpha = 0.08f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
            val percentText = if (isPersian) "${toPersianDigits(kotlin.math.abs(changePercent))}٪" else "${kotlin.math.abs(changePercent)}%"
            val directionText = if (isPersian) {
                if (isPositive) "افزایش $percentText نسبت به دوره قبل" else "کاهش $percentText نسبت به دوره قبل"
            } else {
                if (isPositive) "$percentText increase $label" else "$percentText decrease $label"
            }
            Text(
                text = directionText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

@Composable
private fun ChartCard(title: String, content: @Composable () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun WeeklyBarChart(days: List<DailyTotal>, isPersian: Boolean) {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val maxMs = remember(days) {
        val maxRecorded = days.maxOfOrNull { it.totalMs } ?: 0L
        maxOf(maxRecorded, 3600_000L * 2)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .padding(vertical = 8.dp)
        ) {
            val count = days.size.coerceAtLeast(1)
            val barWidth = (size.width / (count * 2.2f)).coerceIn(12f, 36f)
            val slotWidth = size.width / count

            days.forEachIndexed { i, d ->
                val centerX = slotWidth * i + (slotWidth / 2f)
                val barHeight = (d.totalMs.toFloat() / maxMs.toFloat()) * size.height
                val safeHeight = barHeight.coerceIn(0f, size.height)

                drawLine(
                    color = trackColor,
                    start = Offset(centerX, 0f),
                    end = Offset(centerX, size.height),
                    strokeWidth = barWidth,
                    cap = StrokeCap.Round
                )
                if (safeHeight > 0f) {
                    drawLine(
                        color = barColor,
                        start = Offset(centerX, size.height),
                        end = Offset(centerX, size.height - safeHeight),
                        strokeWidth = barWidth,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            days.forEach { d ->
                val dayLabel = if (isPersian) {
                    when (d.date.dayOfWeek.name) {
                        "SATURDAY" -> "ش"
                        "SUNDAY" -> "ی"
                        "MONDAY" -> "د"
                        "TUESDAY" -> "س"
                        "WEDNESDAY" -> "چ"
                        "THURSDAY" -> "پ"
                        "FRIDAY" -> "ج"
                        else -> d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale("fa"))
                    }
                } else {
                    d.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.US)
                }
                Text(
                    text = dayLabel,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@Composable
private fun TrendLineChart(days: List<DailyTotal>, isPersian: Boolean) {
    val primary = MaterialTheme.colorScheme.primary
    val maxMs = remember(days) {
        val maxRecorded = days.maxOfOrNull { it.totalMs } ?: 0L
        maxOf(maxRecorded, 3600_000L)
    }

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .padding(vertical = 8.dp)
    ) {
        if (days.size < 2) return@Canvas
        val stepX = size.width / (days.size - 1)
        val points = days.mapIndexed { i, d ->
            val x = i * stepX
            val ratio = (d.totalMs.toFloat() / maxMs.toFloat()).coerceIn(0f, 1f)
            val y = size.height - (ratio * (size.height - 16f)) - 8f
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(points.first().x, points.first().y)
            for (p in points.drop(1)) {
                lineTo(p.x, p.y)
            }
        }

        val fillPath = Path().apply {
            moveTo(points.first().x, size.height)
            for (p in points) lineTo(p.x, p.y)
            lineTo(points.last().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(primary.copy(alpha = 0.25f), Color.Transparent)
            )
        )

        drawPath(
            path = strokePath,
            color = primary,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        points.forEach { p ->
            drawCircle(color = primary, radius = 3.5.dp.toPx(), center = p)
        }
    }
}

@Composable
private fun ActivityDonutChart(
    byActivity: List<ActivityTotal>,
    totalMs: Long,
    isPersian: Boolean
) {
    if (byActivity.isEmpty() || totalMs <= 0L) return

    val colors = remember(byActivity) {
        byActivity.mapIndexed { i, _ -> CHART_PALETTE[i % CHART_PALETTE.size] }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier.size(110.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                var startAngle = -90f
                val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Butt)
                byActivity.forEachIndexed { i, item ->
                    val sweep = (item.totalMs.toFloat() / totalMs.toFloat()) * 360f
                    drawArc(
                        color = colors[i],
                        startAngle = startAngle,
                        sweepAngle = sweep,
                        useCenter = false,
                        style = stroke
                    )
                    startAngle += sweep
                }
            }
            Icon(
                Icons.Rounded.PieChart,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            byActivity.take(5).forEachIndexed { i, item ->
                val ratio = ((item.totalMs.toDouble() / totalMs.toDouble()) * 100).toInt()
                val pctText = if (isPersian) "${toPersianDigits(ratio)}٪" else "$ratio%"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(colors[i], CircleShape)
                    )
                    Text(
                        text = item.activityName,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pctText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStatsNotice(message: String) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
