package com.nimavaziri.noto.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nimavaziri.noto.R
import com.nimavaziri.noto.data.local.FinanceTransactionEntity
import com.nimavaziri.noto.data.local.NoteEntity
import com.nimavaziri.noto.data.local.ProjectEntity
import com.nimavaziri.noto.data.local.TaskEntity
import com.nimavaziri.noto.data.preferences.EnergyLevel
import com.nimavaziri.noto.domain.planner.SmartTaskSuggester
import com.nimavaziri.noto.domain.text.PersianNormalizer
import com.nimavaziri.noto.domain.time.JalaliCalendar
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

internal fun notoDigits(value: Any, isPersian: Boolean): String {
    val text = value.toString()
    return if (isPersian) PersianNormalizer.toPersianDigits(text) else text
}

internal fun parseNoteTags(raw: String): List<String> =
    raw.replace("#", "")
        .split(',', '،', ';', '؛')
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()

private fun priorityRank(priority: String): Int = when (priority) {
    "HIGH" -> 0
    "LOW" -> 2
    else -> 1
}

private fun cleanMarkdownPreview(body: String): String =
    body.lineSequence()
        .map { line ->
            line.trim()
                .removePrefix("### ")
                .removePrefix("## ")
                .removePrefix("# ")
                .removePrefix("- [ ] ")
                .removePrefix("- [x] ")
                .removePrefix("- [X] ")
                .removePrefix("- ")
                .removePrefix("> ")
                .replace("**", "")
                .replace("`", "")
                .trim()
        }
        .filter { it.isNotBlank() }
        .joinToString(" ")

private fun projectMarkerColor(project: ProjectEntity?, fallback: Color): Color {
    val raw = project?.colorHex?.takeIf { it.isNotBlank() } ?: return fallback
    return runCatching { Color(android.graphics.Color.parseColor(raw)) }.getOrDefault(fallback)
}

private fun formatPreviewToman(amount: Long, isPersian: Boolean): String {
    val grouped = NumberFormat.getNumberInstance(Locale.US).format(amount)
    return if (isPersian) {
        "${PersianNormalizer.toPersianDigits(grouped)} تومان"
    } else {
        "$grouped Toman"
    }
}

@Composable
private fun relativeDateLabel(dueDateIso: String, todayIso: String, isPersian: Boolean): String {
    val today = runCatching { LocalDate.parse(todayIso) }.getOrNull()
    return when {
        dueDateIso == todayIso -> stringResource(R.string.status_today)
        today != null && dueDateIso == today.plusDays(1).toString() ->
            stringResource(R.string.task_set_tomorrow)
        today != null && dueDateIso == today.minusDays(1).toString() ->
            stringResource(R.string.date_yesterday)
        else -> JalaliCalendar.formatShort(dueDateIso, isPersian)
    }
}

@Composable
internal fun NotoPreviewCard(
    modifier: Modifier = Modifier,
    cornerRadius: Int = 16,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    var cardModifier = modifier.fillMaxWidth()
    if (onClick != null) cardModifier = cardModifier.clickable(onClick = onClick)
    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(cornerRadius.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

@Composable
private fun PreviewFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Boolean = false,
    compact: Boolean = false,
    dotColor: Color? = null
) {
    val container = when {
        selected && accent -> MaterialTheme.colorScheme.secondaryContainer
        selected && compact -> MaterialTheme.colorScheme.primaryContainer
        selected -> MaterialTheme.colorScheme.primary
        compact -> MaterialTheme.colorScheme.surfaceContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val content = when {
        selected && accent -> MaterialTheme.colorScheme.onSecondaryContainer
        selected && compact -> MaterialTheme.colorScheme.onPrimaryContainer
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val border = when {
        selected && accent -> MaterialTheme.colorScheme.secondary
        selected -> MaterialTheme.colorScheme.primary
        compact -> Color.Transparent
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    Surface(
        modifier = Modifier
            .height(if (compact) 38.dp else 44.dp)
            .clickable(onClick = onClick),
        shape = if (compact) CircleShape else RoundedCornerShape(16.dp),
        color = container,
        contentColor = content,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = if (compact) 14.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(dotColor, CircleShape)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EmptyPreviewCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PreviewTaskRow(
    task: TaskEntity,
    todayIso: String,
    isPersian: Boolean,
    project: ProjectEntity?,
    relatedNote: NoteEntity?,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    hideDateWhenToday: Boolean = false
) {
    val isOverdue = !task.isCompleted && task.dueDateIso != null && task.dueDateIso < todayIso
    val showDate = task.dueDateIso != null && !(hideDateWhenToday && task.dueDateIso == todayIso)
    val toggleDesc = stringResource(
        if (task.isCompleted) R.string.mark_incomplete else R.string.mark_complete
    )
    NotoPreviewCard(modifier = Modifier.alpha(if (task.isCompleted) 0.68f else 1f)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 64.dp)
                    .clickable(onClick = onToggle)
                    .semantics { contentDescription = toggleDesc },
                contentAlignment = Alignment.Center
            ) {
                val circleBorder = when {
                    task.isCompleted -> MaterialTheme.colorScheme.primary
                    task.priority == "HIGH" -> MaterialTheme.colorScheme.secondary
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                }
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .background(
                            color = if (task.isCompleted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                Color.Transparent
                            },
                            shape = CircleShape
                        )
                        .border(2.dp, circleBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (task.isCompleted) {
                        Icon(
                            Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEdit)
                    .padding(end = 16.dp, top = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = task.title,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 15.sp,
                            lineHeight = 23.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        textDecoration = if (task.isCompleted) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        }
                    )
                    if (task.priority == "HIGH" && !task.isCompleted) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                text = stringResource(R.string.priority_high),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (showDate || task.reminderLocalHour != null || project != null || relatedNote != null || task.difficulty.uppercase() != "MEDIUM") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (task.difficulty.uppercase() != "MEDIUM") {
                            val diffLabel = when (task.difficulty.uppercase()) {
                                "EASY" -> stringResource(R.string.difficulty_easy)
                                "HARD" -> stringResource(R.string.difficulty_hard)
                                else -> stringResource(R.string.difficulty_medium)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (task.difficulty.uppercase() == "HARD") {
                                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (task.difficulty.uppercase() == "HARD") {
                                    MaterialTheme.colorScheme.onErrorContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            ) {
                                Text(
                                    text = diffLabel,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        if (showDate && task.dueDateIso != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Event,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = if (isOverdue) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                                Text(
                                    text = relativeDateLabel(task.dueDateIso, todayIso, isPersian),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isOverdue) {
                                        MaterialTheme.colorScheme.secondary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (task.reminderLocalHour != null && task.reminderLocalMinute != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = notoDigits(
                                        "%02d:%02d".format(task.reminderLocalHour, task.reminderLocalMinute),
                                        isPersian
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        if (project != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(
                                            projectMarkerColor(project, MaterialTheme.colorScheme.primary),
                                            CircleShape
                                        )
                                )
                                Text(
                                    project.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (relatedNote != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Link,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        relatedNote.title.ifBlank {
                                            stringResource(R.string.search_type_note)
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PreviewTodayScreen(
    todayIso: String,
    isPersian: Boolean,
    userName: String,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    projects: List<ProjectEntity>,
    transactions: List<FinanceTransactionEntity>,
    showPodcastShortcut: Boolean,
    morningEnergy: EnergyLevel = EnergyLevel.MEDIUM,
    afternoonEnergy: EnergyLevel = EnergyLevel.MEDIUM,
    nightEnergy: EnergyLevel = EnergyLevel.MEDIUM,
    onQuickAdd: (String, String) -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onOpenNotes: () -> Unit,
    onOpenFinance: () -> Unit,
    onOpenPodcast: () -> Unit
) {
    var selectedDateIso by rememberSaveable(todayIso) { mutableStateOf(todayIso) }
    var quickTitle by rememberSaveable { mutableStateOf("") }
    val projectsById = remember(projects) { projects.associateBy { it.id } }
    val notesById = remember(notes) { notes.associateBy { it.id } }
    val today = remember(todayIso) { runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() } }

    val timeWindow = remember { SmartTaskSuggester.resolveCurrentTimeWindow() }
    val currentEnergy = remember(morningEnergy, afternoonEnergy, nightEnergy) {
        SmartTaskSuggester.resolveCurrentEnergy(morningEnergy, afternoonEnergy, nightEnergy)
    }
    val suggestedTasks = remember(tasks, currentEnergy, todayIso, selectedDateIso) {
        if (selectedDateIso != todayIso) emptyList()
        else SmartTaskSuggester.suggestTasks(tasks, currentEnergy, todayIso, limit = 3)
    }

    val overdue = remember(tasks, todayIso, selectedDateIso) {
        if (selectedDateIso != todayIso) {
            emptyList()
        } else {
            tasks.filter { !it.isCompleted && it.dueDateIso != null && it.dueDateIso < todayIso }
                .sortedBy { it.dueDateIso }
        }
    }
    val dayTasks = remember(tasks, selectedDateIso) {
        tasks.filter { it.dueDateIso == selectedDateIso }
            .sortedWith(
                compareBy<TaskEntity> { it.isCompleted }
                    .thenBy { priorityRank(it.priority) }
                    .thenByDescending { it.updatedAt }
            )
    }
    val doneCount = dayTasks.count { it.isCompleted }
    val progress = if (dayTasks.isEmpty()) 0f else doneCount.toFloat() / dayTasks.size.toFloat()
    val pinnedNotes = remember(notes) { notes.filter { it.isPinned }.take(2) }
    val shownNotes = if (pinnedNotes.isNotEmpty()) pinnedNotes else notes.take(2)
    val monthTransactions = remember(transactions, todayIso, isPersian) {
        transactions.filter { JalaliCalendar.isSameDisplayMonth(it.dateIso, todayIso, isPersian) }
    }
    val monthIncome = monthTransactions.filter { it.type == "INCOME" }.sumOf { it.amountToman }
    val monthExpense = monthTransactions.filter { it.type == "EXPENSE" }.sumOf { it.amountToman }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (selectedDateIso == todayIso) {
                                stringResource(R.string.today_greeting_format, userName)
                            } else {
                                stringResource(R.string.today_browsing_day)
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = JalaliCalendar.formatForDisplay(selectedDateIso, isPersian),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (dayTasks.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                R.string.today_progress_format,
                                notoDigits(doneCount, isPersian),
                                notoDigits(dayTasks.size, isPersian)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                ) {
                    if (progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (-2L..4L).forEach { offset ->
                        val date = today.plusDays(offset)
                        val iso = date.toString()
                        val selected = iso == selectedDateIso
                        val pending = tasks.count { !it.isCompleted && it.dueDateIso == iso }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(62.dp)
                                .clickable { selectedDateIso = iso },
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                selected -> MaterialTheme.colorScheme.primary
                                iso == todayIso -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surface
                            },
                            contentColor = when {
                                selected -> MaterialTheme.colorScheme.onPrimary
                                iso == todayIso -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    JalaliCalendar.weekdayShort(date, isPersian),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    modifier = Modifier.alpha(0.82f),
                                    maxLines = 1
                                )
                                Text(
                                    notoDigits(JalaliCalendar.dayNumber(date, isPersian), isPersian),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .alpha(if (pending > 0) 1f else 0f)
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.secondary
                                            },
                                            CircleShape
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = quickTitle,
                    onValueChange = { quickTitle = it },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp),
                    placeholder = {
                        Text(
                            stringResource(
                                if (selectedDateIso == todayIso) {
                                    R.string.today_quick_hint_v140
                                } else {
                                    R.string.today_quick_hint_selected
                                }
                            )
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                Button(
                    onClick = {
                        if (quickTitle.isNotBlank()) {
                            onQuickAdd(quickTitle, selectedDateIso)
                            quickTitle = ""
                        }
                    },
                    enabled = quickTitle.isNotBlank(),
                    modifier = Modifier.size(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.today_add_btn))
                }
            }
        }

        // بخش هوشمند «پیشنهاد برای الان»
        if (selectedDateIso == todayIso && suggestedTasks.isNotEmpty()) {
            item {
                val energyLabel = when (currentEnergy) {
                    EnergyLevel.LOW -> stringResource(R.string.energy_low)
                    EnergyLevel.MEDIUM -> stringResource(R.string.energy_medium)
                    EnergyLevel.HIGH -> stringResource(R.string.energy_high)
                }
                val subtitle = when (timeWindow) {
                    SmartTaskSuggester.TimeWindow.MORNING -> stringResource(R.string.smart_planner_card_subtitle_morning, energyLabel)
                    SmartTaskSuggester.TimeWindow.AFTERNOON -> stringResource(R.string.smart_planner_card_subtitle_afternoon, energyLabel)
                    SmartTaskSuggester.TimeWindow.NIGHT -> stringResource(R.string.smart_planner_card_subtitle_night, energyLabel)
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.smart_planner_card_title),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        suggestedTasks.forEach { task ->
                            PreviewTaskRow(
                                task = task,
                                todayIso = todayIso,
                                isPersian = isPersian,
                                project = task.projectId?.let { projectsById[it] },
                                relatedNote = task.relatedNoteId?.let { notesById[it] },
                                onToggle = { onToggleTask(task) },
                                onEdit = { onEditTask(task) }
                            )
                        }
                    }
                }
            }
        }

        if (overdue.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        "${stringResource(R.string.section_overdue)} (${notoDigits(overdue.size, isPersian)})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            items(overdue, key = { "preview-ov-${it.id}" }) { task ->
                PreviewTaskRow(
                    task = task,
                    todayIso = todayIso,
                    isPersian = isPersian,
                    project = task.projectId?.let { projectsById[it] },
                    relatedNote = task.relatedNoteId?.let { notesById[it] },
                    onToggle = { onToggleTask(task) },
                    onEdit = { onEditTask(task) }
                )
            }
        }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = buildString {
                        append(
                            stringResource(
                                if (selectedDateIso == todayIso) {
                                    R.string.section_due_today
                                } else {
                                    R.string.section_day_tasks
                                }
                            )
                        )
                        if (dayTasks.isNotEmpty()) {
                            append(" (${notoDigits(dayTasks.size, isPersian)})")
                        }
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
                if (selectedDateIso != todayIso) {
                    TextButton(onClick = { selectedDateIso = todayIso }) {
                        Text(stringResource(R.string.action_back_to_today))
                    }
                }
            }
        }
        if (dayTasks.isEmpty()) {
            item {
                EmptyPreviewCard(
                    title = stringResource(R.string.empty_day_title),
                    body = stringResource(R.string.empty_day_body)
                )
            }
        } else {
            items(dayTasks, key = { "preview-day-${it.id}" }) { task ->
                PreviewTaskRow(
                    task = task,
                    todayIso = todayIso,
                    isPersian = isPersian,
                    project = task.projectId?.let { projectsById[it] },
                    relatedNote = task.relatedNoteId?.let { notesById[it] },
                    onToggle = { onToggleTask(task) },
                    onEdit = { onEditTask(task) },
                    hideDateWhenToday = selectedDateIso == todayIso
                )
            }
        }
        if (shownNotes.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (pinnedNotes.isNotEmpty()) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Text(
                            stringResource(
                                if (pinnedNotes.isNotEmpty()) {
                                    R.string.section_pinned_notes
                                } else {
                                    R.string.section_recent_notes
                                }
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = onOpenNotes) {
                        Text(stringResource(R.string.action_all_notes))
                        Icon(
                            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
            items(shownNotes, key = { "preview-note-${it.id}" }) { note ->
                val linkedCount = tasks.count { it.relatedNoteId == note.id }
                NotoPreviewCard(onClick = { onOpenNote(note) }) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Description,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                note.title.ifBlank {
                                    cleanMarkdownPreview(note.body).take(48)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            cleanMarkdownPreview(note.body),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 21.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (linkedCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Link, null, Modifier.size(13.dp))
                                    Text(
                                        stringResource(
                                            R.string.linked_tasks_count_format,
                                            notoDigits(linkedCount, isPersian)
                                        ),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFinance),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(40.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.AccountBalanceWallet, null, Modifier.size(21.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(
                                R.string.finance_month_format,
                                JalaliCalendar.formatMonthTitle(todayIso, isPersian)
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            stringResource(
                                R.string.finance_month_expense_format,
                                formatPreviewToman(monthExpense, isPersian)
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        formatPreviewToman(monthIncome - monthExpense, isPersian),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = if (monthIncome >= monthExpense) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (showPodcastShortcut) {
            item {
                OutlinedButton(
                    onClick = onOpenPodcast,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        Icons.Rounded.Headphones,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.nav_podcast))
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
}

private enum class PreviewTaskFilter { OPEN, TODAY, REMINDERS, DONE, ALL }

@Composable
fun PreviewTasksScreen(
    todayIso: String,
    isPersian: Boolean,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    projects: List<ProjectEntity>,
    onToggleTask: (TaskEntity) -> Unit,
    onEditTask: (TaskEntity) -> Unit,
    onManageProjects: () -> Unit
) {
    var filter by rememberSaveable { mutableStateOf(PreviewTaskFilter.OPEN) }
    var projectFilter by rememberSaveable { mutableStateOf("all") }
    var showCompleted by rememberSaveable { mutableStateOf(true) }
    val projectsById = remember(projects) { projects.associateBy { it.id } }
    val notesById = remember(notes) { notes.associateBy { it.id } }
    val filtered = remember(tasks, filter, projectFilter, todayIso) {
        tasks.filter { task ->
            val projectMatch = when (projectFilter) {
                "all" -> true
                "none" -> task.projectId == null
                else -> task.projectId?.toString() == projectFilter
            }
            val filterMatch = when (filter) {
                PreviewTaskFilter.OPEN -> !task.isCompleted
                PreviewTaskFilter.DONE -> task.isCompleted
                PreviewTaskFilter.TODAY -> task.dueDateIso == todayIso
                PreviewTaskFilter.REMINDERS -> task.reminderLocalHour != null
                PreviewTaskFilter.ALL -> true
            }
            projectMatch && filterMatch
        }.sortedWith(
            compareBy<TaskEntity> { it.isCompleted }
                .thenBy { it.dueDateIso ?: "9999-99-99" }
                .thenBy { priorityRank(it.priority) }
                .thenByDescending { it.updatedAt }
        )
    }
    val openTasks = filtered.filter { !it.isCompleted }
    val doneTasks = filtered.filter { it.isCompleted }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.nav_tasks),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        stringResource(
                            R.string.tasks_counts_format,
                            notoDigits(tasks.count { !it.isCompleted }, isPersian),
                            notoDigits(tasks.count { it.isCompleted }, isPersian)
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    modifier = Modifier
                        .height(44.dp)
                        .clickable(onClick = onManageProjects),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CreateNewFolder,
                            null,
                            Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            stringResource(R.string.projects_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    PreviewTaskFilter.OPEN to R.string.filter_open,
                    PreviewTaskFilter.TODAY to R.string.tab_today,
                    PreviewTaskFilter.REMINDERS to R.string.filter_reminders,
                    PreviewTaskFilter.DONE to R.string.filter_done,
                    PreviewTaskFilter.ALL to R.string.filter_all
                ).forEach { (value, labelRes) ->
                    PreviewFilterChip(
                        label = stringResource(labelRes),
                        selected = filter == value,
                        onClick = { filter = value }
                    )
                }
            }
        }
        if (projects.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewFilterChip(
                        label = stringResource(R.string.filter_projects_all),
                        selected = projectFilter == "all",
                        onClick = { projectFilter = "all" },
                        compact = true
                    )
                    projects.forEach { project ->
                        PreviewFilterChip(
                            label = project.name,
                            selected = projectFilter == project.id.toString(),
                            onClick = { projectFilter = project.id.toString() },
                            compact = true,
                            dotColor = projectMarkerColor(project, MaterialTheme.colorScheme.primary)
                        )
                    }
                    PreviewFilterChip(
                        label = stringResource(R.string.project_none),
                        selected = projectFilter == "none",
                        onClick = { projectFilter = "none" },
                        compact = true
                    )
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyPreviewCard(
                    title = stringResource(R.string.empty_tasks_title),
                    body = stringResource(R.string.empty_tasks_filter_body)
                )
            }
        } else if (filter == PreviewTaskFilter.DONE) {
            items(doneTasks, key = { "preview-task-${it.id}" }) { task ->
                PreviewTaskRow(
                    task, todayIso, isPersian,
                    task.projectId?.let { projectsById[it] },
                    task.relatedNoteId?.let { notesById[it] },
                    onToggle = { onToggleTask(task) },
                    onEdit = { onEditTask(task) }
                )
            }
        } else {
            items(openTasks, key = { "preview-task-${it.id}" }) { task ->
                PreviewTaskRow(
                    task, todayIso, isPersian,
                    task.projectId?.let { projectsById[it] },
                    task.relatedNoteId?.let { notesById[it] },
                    onToggle = { onToggleTask(task) },
                    onEdit = { onEditTask(task) }
                )
            }
            if (doneTasks.isNotEmpty()) {
                item {
                    TextButton(onClick = { showCompleted = !showCompleted }) {
                        Icon(
                            if (showCompleted) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = null
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            stringResource(
                                R.string.completed_count_format,
                                notoDigits(doneTasks.size, isPersian)
                            ),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (showCompleted) {
                    items(doneTasks, key = { "preview-done-${it.id}" }) { task ->
                        PreviewTaskRow(
                            task, todayIso, isPersian,
                            task.projectId?.let { projectsById[it] },
                            task.relatedNoteId?.let { notesById[it] },
                            onToggle = { onToggleTask(task) },
                            onEdit = { onEditTask(task) }
                        )
                    }
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
}

@Composable
fun PreviewNotesScreen(
    isPersian: Boolean,
    notes: List<NoteEntity>,
    tasks: List<TaskEntity>,
    projects: List<ProjectEntity>,
    onPickStarter: (String, String) -> Unit,
    onOpenNote: (NoteEntity) -> Unit
) {
    var onlyPinned by rememberSaveable { mutableStateOf(false) }
    var selectedProject by rememberSaveable { mutableStateOf("all") }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    val projectsById = remember(projects) { projects.associateBy { it.id } }
    val allTags = remember(notes) { notes.flatMap { parseNoteTags(it.tags) }.distinct() }
    val visibleNotes = remember(notes, onlyPinned, selectedProject, selectedTag) {
        notes.filter { note ->
            (!onlyPinned || note.isPinned) &&
                (selectedProject == "all" || note.projectId?.toString() == selectedProject) &&
                (selectedTag == null || selectedTag in parseNoteTags(note.tags))
        }.sortedWith(
            compareByDescending<NoteEntity> { it.isPinned }
                .thenByDescending { it.updatedAt }
        )
    }
    val dailyTitle = stringResource(R.string.starter_daily_title)
    val dailyBody = stringResource(R.string.starter_daily_body)
    val shoppingTitle = stringResource(R.string.starter_shopping_title)
    val shoppingBody = stringResource(R.string.starter_shopping_body)
    val meetingTitle = stringResource(R.string.starter_meeting_title)
    val meetingBody = stringResource(R.string.starter_meeting_body)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    stringResource(R.string.nav_notes),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    stringResource(R.string.notes_count_format, notoDigits(notes.size, isPersian)),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PreviewFilterChip(
                    label = stringResource(R.string.filter_all),
                    selected = !onlyPinned && selectedProject == "all" && selectedTag == null,
                    onClick = {
                        onlyPinned = false
                        selectedProject = "all"
                        selectedTag = null
                    }
                )
                PreviewFilterChip(
                    label = stringResource(R.string.filter_pinned),
                    selected = onlyPinned,
                    onClick = { onlyPinned = !onlyPinned },
                    accent = true
                )
                projects.forEach { project ->
                    PreviewFilterChip(
                        label = project.name,
                        selected = selectedProject == project.id.toString(),
                        onClick = {
                            selectedProject =
                                if (selectedProject == project.id.toString()) "all" else project.id.toString()
                        },
                        dotColor = projectMarkerColor(project, MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
        if (allTags.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allTags.forEach { tag ->
                        PreviewFilterChip(
                            label = "#$tag",
                            selected = selectedTag == tag,
                            onClick = { selectedTag = if (selectedTag == tag) null else tag },
                            compact = true
                        )
                    }
                }
            }
        }
        if (visibleNotes.isEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    EmptyPreviewCard(
                        title = stringResource(R.string.empty_notes_filter_title),
                        body = stringResource(R.string.empty_notes_filter_body)
                    )
                    if (notes.isEmpty()) {
                        Text(
                            stringResource(R.string.starter_heading),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(onClick = { onPickStarter(dailyTitle, dailyBody) }) {
                                Text(dailyTitle)
                            }
                            OutlinedButton(onClick = { onPickStarter(shoppingTitle, shoppingBody) }) {
                                Text(shoppingTitle)
                            }
                            OutlinedButton(onClick = { onPickStarter(meetingTitle, meetingBody) }) {
                                Text(meetingTitle)
                            }
                        }
                    }
                }
            }
        } else {
            items(visibleNotes, key = { "preview-note-card-${it.id}" }) { note ->
                val project = note.projectId?.let { projectsById[it] }
                val linkedCount = tasks.count { it.relatedNoteId == note.id }
                val noteTags = parseNoteTags(note.tags)
                val updatedDate = Instant.ofEpochMilli(note.updatedAt)
                    .atZone(ZoneId.systemDefault())
                    .toLocalDate()
                    .toString()
                NotoPreviewCard(
                    cornerRadius = 24,
                    onClick = { onOpenNote(note) }
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                note.title.ifBlank { cleanMarkdownPreview(note.body).take(54) },
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp, lineHeight = 23.sp),
                                fontWeight = FontWeight.Bold
                            )
                            if (note.isPinned) {
                                Icon(
                                    Icons.Rounded.PushPin,
                                    contentDescription = stringResource(R.string.filter_pinned),
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        Text(
                            cleanMarkdownPreview(note.body).ifBlank {
                                stringResource(R.string.note_empty_preview)
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 21.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (noteTags.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                noteTags.take(3).forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainer,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ) {
                                        Text(
                                            "#$tag",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp)
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (project != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(
                                                    projectMarkerColor(project, MaterialTheme.colorScheme.primary),
                                                    CircleShape
                                                )
                                        )
                                        Text(
                                            project.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (linkedCount > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Link,
                                            null,
                                            Modifier.size(13.dp),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            stringResource(
                                                R.string.linked_tasks_short_format,
                                                notoDigits(linkedCount, isPersian)
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Text(
                                JalaliCalendar.formatNumeric(updatedDate, isPersian),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PreviewProjectsScreen(
    isPersian: Boolean,
    projects: List<ProjectEntity>,
    tasks: List<TaskEntity>,
    notes: List<NoteEntity>,
    onBack: () -> Unit,
    onSaveProject: (Long, String, String?, String) -> Unit,
    onDeleteProject: (Long) -> Unit
) {
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var colorHex by rememberSaveable { mutableStateOf("#286B5D") }
    val colors = listOf("#286B5D", "#8F4E32", "#3B5668", "#836025", "#6B4758", "#5B6B3A")
    fun openNew() {
        editingId = null
        name = ""
        description = ""
        colorHex = colors.first()
        editorOpen = true
    }
    fun openEdit(project: ProjectEntity) {
        editingId = project.id
        name = project.name
        description = project.description
        colorHex = project.colorHex ?: colors.first()
        editorOpen = true
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_close))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.projects_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        stringResource(R.string.projects_subtitle),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = ::openNew,
                    modifier = Modifier.defaultMinSize(minHeight = 46.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.action_new_project))
                }
            }
        }
        if (projects.isEmpty()) {
            item {
                EmptyPreviewCard(
                    title = stringResource(R.string.projects_title),
                    body = stringResource(R.string.projects_empty)
                )
            }
        } else {
            items(projects, key = { "preview-project-${it.id}" }) { project ->
                val projectTasks = tasks.filter { it.projectId == project.id }
                val openTasks = projectTasks.count { !it.isCompleted }
                val notesCount = notes.count { it.projectId == project.id }
                NotoPreviewCard(onClick = { openEdit(project) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 5.dp)
                                .size(16.dp)
                                .background(
                                    projectMarkerColor(project, MaterialTheme.colorScheme.primary),
                                    CircleShape
                                )
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                project.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                fontWeight = FontWeight.Bold
                            )
                            if (project.description.isNotBlank()) {
                                Text(
                                    project.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                stringResource(
                                    R.string.project_counts_format,
                                    notoDigits(openTasks, isPersian),
                                    notoDigits(projectTasks.size, isPersian),
                                    notoDigits(notesCount, isPersian)
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(88.dp)) }
    }
    if (editorOpen) {
        ModalBottomSheet(onDismissRequest = { editorOpen = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            stringResource(
                                if (editingId == null) R.string.action_new_project else R.string.project_edit
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (editingId != null) {
                            Text(
                                stringResource(R.string.project_delete_note),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (editingId != null) {
                        IconButton(
                            onClick = {
                                editingId?.let(onDeleteProject)
                                editorOpen = false
                            },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = stringResource(R.string.action_delete),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.project_name_label)) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp)
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.project_description_label)) },
                    minLines = 2,
                    shape = RoundedCornerShape(16.dp)
                )
                Text(
                    stringResource(R.string.project_marker_color),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    colors.forEach { hex ->
                        val color = runCatching {
                            Color(android.graphics.Color.parseColor(hex))
                        }.getOrDefault(MaterialTheme.colorScheme.primary)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(color, RoundedCornerShape(16.dp))
                                .border(
                                    width = if (colorHex == hex) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onSaveProject(editingId ?: 0L, name, colorHex, description)
                            editorOpen = false
                        }
                    },
                    enabled = name.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        stringResource(
                            if (editingId == null) R.string.project_create else R.string.action_save
                        )
                    )
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}
