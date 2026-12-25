package com.nimavaziri.noto.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.R
import com.nimavaziri.noto.data.local.NoteEntity
import com.nimavaziri.noto.data.local.ProjectEntity
import com.nimavaziri.noto.data.local.TaskEntity
import com.nimavaziri.noto.domain.text.PersianNormalizer
import com.nimavaziri.noto.domain.time.JalaliCalendar
import com.nimavaziri.noto.domain.time.RecurrenceRule
import com.nimavaziri.noto.domain.time.ReminderTimeCalculator
import com.nimavaziri.noto.ui.components.ActivityMiniBar
import com.nimavaziri.noto.ui.theme.NotoTheme
import java.time.LocalDate

enum class NotoTab(val labelRes: Int, val icon: ImageVector) {
    TODAY(R.string.tab_today, Icons.Rounded.Today),
    TASKS(R.string.nav_tasks, Icons.Rounded.CheckCircle),
    NOTES(R.string.nav_notes, Icons.Rounded.Description),
    MORE(R.string.tab_more, Icons.Rounded.MoreHoriz)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotoApp(
    vm: NotoViewModel,
    isOnlineFlavor: Boolean
) {
    val userPreferences by vm.userPreferences.collectAsStateWithLifecycle()
    val isPersian = userPreferences.appLanguage == "fa"
    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    val projects by vm.projects.collectAsStateWithLifecycle(emptyList())
    val tasks by vm.tasks.collectAsStateWithLifecycle(emptyList())
    val notes by vm.notes.collectAsStateWithLifecycle(emptyList())
    val financeTransactions by vm.financeTransactions.collectAsStateWithLifecycle(emptyList())
    val morningEnergy by vm.morningEnergy.collectAsStateWithLifecycle()
    val afternoonEnergy by vm.afternoonEnergy.collectAsStateWithLifecycle()
    val nightEnergy by vm.nightEnergy.collectAsStateWithLifecycle()

    val todayIso = rememberSaveable { LocalDate.now().toString() }
    var currentTab by rememberSaveable { mutableStateOf(NotoTab.TODAY) }
    val snackbarHostState = remember { SnackbarHostState() }

    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showProjectsScreen by rememberSaveable { mutableStateOf(false) }
    var showFinanceSheet by rememberSaveable { mutableStateOf(false) }
    var showPodcastSheet by rememberSaveable { mutableStateOf(false) }
    var showInterestsSheet by rememberSaveable { mutableStateOf(false) }
    var showStopwatchSheet by rememberSaveable { mutableStateOf(false) }
    var showActivityAnalyticsSheet by rememberSaveable { mutableStateOf(false) }

    var activeTaskEditor by remember { mutableStateOf<TaskEntity?>(null) }
    var isNewTaskSheetOpen by rememberSaveable { mutableStateOf(false) }
    var activeNoteEditor by remember { mutableStateOf<NoteEntity?>(null) }

    val stopwatchElapsedMillis by vm.stopwatchElapsedMillis.collectAsStateWithLifecycle()
    val isStopwatchRunning by vm.isStopwatchRunning.collectAsStateWithLifecycle()
    val isStopwatchSessionActive by vm.isStopwatchSessionActive.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val messageChannel = vm.userMessages
    LaunchedEffect(messageChannel) {
        messageChannel.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    NotoTheme(darkTheme = userPreferences.isDarkTheme) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ActivityMiniBar(
                            visible = isStopwatchSessionActive && !showStopwatchSheet,
                            elapsedMillis = stopwatchElapsedMillis,
                            isRunning = isStopwatchRunning,
                            isPersian = isPersian,
                            onTogglePlay = { vm.toggleStopwatch() },
                            onOpenStopwatch = { showStopwatchSheet = true }
                        )
                        NavigationBar {
                            NotoTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        currentTab = tab
                                        showProjectsScreen = false
                                    },
                                    icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                                    label = { Text(stringResource(tab.labelRes)) }
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (currentTab != NotoTab.MORE && !showProjectsScreen) {
                        FloatingActionButton(
                            onClick = {
                                if (currentTab == NotoTab.NOTES) {
                                    activeNoteEditor = NoteEntity(
                                        title = "",
                                        body = "",
                                        normalizedSearch = "",
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis()
                                    )
                                } else {
                                    isNewTaskSheetOpen = true
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.action_new_task))
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    when {
                        showProjectsScreen -> {
                            PreviewProjectsScreen(
                                isPersian = isPersian,
                                projects = projects,
                                tasks = tasks,
                                notes = notes,
                                onBack = { showProjectsScreen = false },
                                onSaveProject = { id, name, color, desc ->
                                    vm.saveProject(id, name, color, desc)
                                },
                                onDeleteProject = { vm.deleteProject(it) }
                            )
                        }
                        currentTab == NotoTab.TODAY -> {
                            PreviewTodayScreen(
                                todayIso = todayIso,
                                isPersian = isPersian,
                                userName = userPreferences.userName,
                                tasks = tasks,
                                notes = notes,
                                projects = projects,
                                transactions = financeTransactions,
                                showPodcastShortcut = isOnlineFlavor,
                                morningEnergy = morningEnergy,
                                afternoonEnergy = afternoonEnergy,
                                nightEnergy = nightEnergy,
                                onQuickAdd = { title, dateIso -> vm.quickAddTask(title, dateIso) },
                                onToggleTask = { vm.toggleTask(it) },
                                onEditTask = { activeTaskEditor = it },
                                onOpenNote = { activeNoteEditor = it },
                                onOpenNotes = { currentTab = NotoTab.NOTES },
                                onOpenFinance = { showFinanceSheet = true },
                                onOpenPodcast = { showPodcastSheet = true }
                            )
                        }
                        currentTab == NotoTab.TASKS -> {
                            PreviewTasksScreen(
                                todayIso = todayIso,
                                isPersian = isPersian,
                                tasks = tasks,
                                notes = notes,
                                projects = projects,
                                onToggleTask = { vm.toggleTask(it) },
                                onEditTask = { activeTaskEditor = it },
                                onManageProjects = { showProjectsScreen = true }
                            )
                        }
                        currentTab == NotoTab.NOTES -> {
                            PreviewNotesScreen(
                                isPersian = isPersian,
                                notes = notes,
                                tasks = tasks,
                                projects = projects,
                                onPickStarter = { title, body ->
                                    activeNoteEditor = NoteEntity(
                                        title = title,
                                        body = body,
                                        normalizedSearch = PersianNormalizer.normalizeForSearch("$title $body"),
                                        createdAt = System.currentTimeMillis(),
                                        updatedAt = System.currentTimeMillis()
                                    )
                                },
                                onOpenNote = { activeNoteEditor = it }
                            )
                        }
                        currentTab == NotoTab.MORE -> {
                            MoreScreens(
                                vm = vm,
                                isPersian = isPersian,
                                isOnlineFlavor = isOnlineFlavor,
                                onOpenSearch = { showSearchSheet = true },
                                onOpenProjects = { showProjectsScreen = true },
                                onOpenFinance = { showFinanceSheet = true },
                                onOpenInterests = { showInterestsSheet = true },
                                onOpenStopwatch = { showStopwatchSheet = true },
                                onOpenActivityAnalytics = { showActivityAnalyticsSheet = true },
                                onOpenPodcast = { showPodcastSheet = true }
                            )
                        }
                    }
                }
            }

            // Task Editor Sheet
            if (activeTaskEditor != null || isNewTaskSheetOpen) {
                TaskEditorSheet(
                    task = activeTaskEditor,
                    todayIso = todayIso,
                    isPersian = isPersian,
                    projects = projects,
                    notes = notes,
                    onDismiss = {
                        activeTaskEditor = null
                        isNewTaskSheetOpen = false
                    },
                    onSave = { task ->
                        vm.saveTask(
                            id = task.id,
                            title = task.title,
                            details = task.details,
                            priority = task.priority,
                            difficulty = task.difficulty,
                            dueDateIso = task.dueDateIso,
                            dueInstantUtcMillis = task.dueInstantUtcMillis,
                            reminderLocalHour = task.reminderLocalHour,
                            reminderLocalMinute = task.reminderLocalMinute,
                            recurrenceRule = task.recurrenceRule,
                            projectId = task.projectId,
                            relatedNoteId = task.relatedNoteId
                        )
                        activeTaskEditor = null
                        isNewTaskSheetOpen = false
                    },
                    onDelete = {
                        activeTaskEditor?.id?.let { vm.deleteTask(it) }
                        activeTaskEditor = null
                        isNewTaskSheetOpen = false
                    }
                )
            }

            // Note Editor Screen
            activeNoteEditor?.let { note ->
                NoteEditorScreen(
                    note = note,
                    isPersian = isPersian,
                    projects = projects,
                    tasks = tasks,
                    onDismiss = { activeNoteEditor = null },
                    onSave = { updated ->
                        vm.saveNote(
                            id = updated.id,
                            title = updated.title,
                            body = updated.body,
                            projectId = updated.projectId,
                            isPinned = updated.isPinned,
                            tags = updated.tags
                        )
                        activeNoteEditor = null
                    },
                    onDelete = {
                        if (note.id != 0L) vm.deleteNote(note.id)
                        activeNoteEditor = null
                    }
                )
            }

            // Sheets
            if (showSearchSheet) {
                UnifiedSearchSheet(
                    isPersian = isPersian,
                    notes = notes,
                    tasks = tasks,
                    projects = projects,
                    onDismiss = { showSearchSheet = false },
                    onOpenNote = {
                        showSearchSheet = false
                        activeNoteEditor = it
                    },
                    onOpenTask = {
                        showSearchSheet = false
                        activeTaskEditor = it
                    }
                )
            }
            if (showFinanceSheet) {
                FinanceTrackerSheet(vm = vm, isPersian = isPersian, onDismiss = { showFinanceSheet = false })
            }
            if (showInterestsSheet) {
                InterestsTrackerSheet(vm = vm, isPersian = isPersian, onDismiss = { showInterestsSheet = false })
            }
            if (showStopwatchSheet) {
                ActivityStopwatchSheet(
                    vm = vm,
                    isPersian = isPersian,
                    onDismiss = { showStopwatchSheet = false }
                )
            }
            if (showActivityAnalyticsSheet) {
                ActivityAnalyticsSheet(
                    vm = vm,
                    isPersian = isPersian,
                    onDismiss = { showActivityAnalyticsSheet = false }
                )
            }
            if (showPodcastSheet && isOnlineFlavor) {
                PodcastPlayerSheet(vm = vm, isPersian = isPersian, onDismiss = { showPodcastSheet = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorSheet(
    task: TaskEntity?,
    todayIso: String,
    isPersian: Boolean,
    projects: List<ProjectEntity>,
    notes: List<NoteEntity>,
    onDismiss: () -> Unit,
    onSave: (TaskEntity) -> Unit,
    onDelete: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf(task?.title ?: "") }
    var details by rememberSaveable { mutableStateOf(task?.details ?: "") }
    var priority by rememberSaveable { mutableStateOf(task?.priority ?: "MEDIUM") }
    var difficulty by rememberSaveable { mutableStateOf(task?.difficulty ?: "MEDIUM") }
    var dueDateIso by rememberSaveable { mutableStateOf(task?.dueDateIso) }
    var reminderHour by rememberSaveable { mutableStateOf(task?.reminderLocalHour) }
    var reminderMinute by rememberSaveable { mutableStateOf(task?.reminderLocalMinute) }
    var recurrence by rememberSaveable { mutableStateOf(task?.recurrenceRule ?: "NONE") }
    var projectId by rememberSaveable { mutableStateOf(task?.projectId) }
    var relatedNoteId by rememberSaveable { mutableStateOf(task?.relatedNoteId) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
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
                Text(
                    stringResource(if (task == null) R.string.action_new_task else R.string.action_edit_task),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                if (task != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.task_title_label)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.task_details_label)) },
                minLines = 2,
                shape = RoundedCornerShape(16.dp)
            )

            // Priority
            Text(stringResource(R.string.priority_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "LOW" to R.string.priority_low,
                    "MEDIUM" to R.string.priority_medium,
                    "HIGH" to R.string.priority_high
                ).forEach { (pKey, pRes) ->
                    val selected = priority == pKey
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clickable { priority = pKey },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(stringResource(pRes), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Task Difficulty (Stage 4)
            Text(stringResource(R.string.difficulty_label), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "EASY" to R.string.difficulty_easy,
                    "MEDIUM" to R.string.difficulty_medium,
                    "HARD" to R.string.difficulty_hard
                ).forEach { (dKey, dRes) ->
                    val selected = difficulty == dKey
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clickable { difficulty = dKey },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(stringResource(dRes), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Due Date
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { dueDateIso = todayIso },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.status_today))
                }
                OutlinedButton(
                    onClick = { dueDateIso = LocalDate.parse(todayIso).plusDays(1).toString() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.task_set_tomorrow))
                }
                if (dueDateIso != null) {
                    IconButton(onClick = { dueDateIso = null }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                    }
                }
            }

            // Project Selector
            if (projects.isNotEmpty()) {
                Text(stringResource(R.string.projects_title), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .height(38.dp)
                            .clickable { projectId = null },
                        shape = RoundedCornerShape(12.dp),
                        color = if (projectId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (projectId == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.project_none), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    projects.forEach { prj ->
                        val sel = projectId == prj.id
                        Surface(
                            modifier = Modifier
                                .height(38.dp)
                                .clickable { projectId = prj.id },
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(prj.name, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(
                            TaskEntity(
                                id = task?.id ?: 0L,
                                title = title.trim(),
                                details = details.trim(),
                                priority = priority,
                                difficulty = difficulty,
                                dueDateIso = dueDateIso,
                                dueInstantUtcMillis = null,
                                timeZoneId = "Asia/Tehran",
                                reminderInstantUtcMillis = null,
                                reminderLocalHour = reminderHour,
                                reminderLocalMinute = reminderMinute,
                                recurrenceRule = recurrence,
                                projectId = projectId,
                                relatedNoteId = relatedNoteId,
                                normalizedTitle = PersianNormalizer.normalizeForSearch(title),
                                createdAt = task?.createdAt ?: System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis()
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun NoteEditorScreen(
    note: NoteEntity,
    isPersian: Boolean,
    projects: List<ProjectEntity>,
    tasks: List<TaskEntity>,
    onDismiss: () -> Unit,
    onSave: (NoteEntity) -> Unit,
    onDelete: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf(note.title) }
    var body by rememberSaveable { mutableStateOf(note.body) }
    var isPinned by rememberSaveable { mutableStateOf(note.isPinned) }
    var projectId by rememberSaveable { mutableStateOf(note.projectId) }
    var tags by rememberSaveable { mutableStateOf(note.tags) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_close))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            Icons.Rounded.PushPin,
                            contentDescription = stringResource(R.string.filter_pinned),
                            tint = if (isPinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (note.id != 0L) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Rounded.Delete, contentDescription = stringResource(R.string.action_delete), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = {
                            onSave(
                                note.copy(
                                    title = title.trim(),
                                    body = body.trim(),
                                    isPinned = isPinned,
                                    projectId = projectId,
                                    tags = tags.trim(),
                                    normalizedSearch = PersianNormalizer.normalizeForSearch("$title $body $tags"),
                                    updatedAt = System.currentTimeMillis()
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.search_type_note)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                placeholder = { Text(stringResource(R.string.note_empty_preview)) },
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnifiedSearchSheet(
    isPersian: Boolean,
    notes: List<NoteEntity>,
    tasks: List<TaskEntity>,
    projects: List<ProjectEntity>,
    onDismiss: () -> Unit,
    onOpenNote: (NoteEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val normalized = remember(query) { PersianNormalizer.normalizeForSearch(query) }
    val matchingTasks = remember(normalized, tasks) {
        if (normalized.isBlank()) emptyList()
        else tasks.filter { PersianNormalizer.matchesQuery(it.title, normalized) || PersianNormalizer.matchesQuery(it.details, normalized) }
    }
    val matchingNotes = remember(normalized, notes) {
        if (normalized.isBlank()) emptyList()
        else notes.filter { PersianNormalizer.matchesQuery(it.title, normalized) || PersianNormalizer.matchesQuery(it.body, normalized) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (matchingTasks.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.nav_tasks), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    items(matchingTasks) { t ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenTask(t) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(t.title, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                if (matchingNotes.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.nav_notes), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    items(matchingNotes) { n ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenNote(n) },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer
                        ) {
                            Text(n.title.ifBlank { n.body.take(30) }, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
    }
}
