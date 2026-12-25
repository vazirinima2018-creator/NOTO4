package com.nimavaziri.noto.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Interests
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WbSunny
import com.nimavaziri.noto.reminder.TaskReminderScheduler
import java.time.LocalTime
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.R
import com.nimavaziri.noto.data.local.NoteEntity
import com.nimavaziri.noto.data.local.ProjectEntity
import com.nimavaziri.noto.data.local.TaskEntity
import com.nimavaziri.noto.data.preferences.ThemePreference
import com.nimavaziri.noto.data.preferences.UserPreferences
import com.nimavaziri.noto.data.repository.UnifiedSearchResult
import com.nimavaziri.noto.domain.link.LinkCandidate
import com.nimavaziri.noto.domain.link.SuggestedLinkMatcher
import com.nimavaziri.noto.domain.text.PersianNormalizer
import com.nimavaziri.noto.domain.time.JalaliCalendar
import com.nimavaziri.noto.domain.time.RecurrenceRule
import com.nimavaziri.noto.online.OnlineGateway
import java.time.LocalDate

enum class TopTab { TODAY, TASKS, NOTES, MORE }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotoApp(
    viewModel: NotoViewModel,
    onlineGateway: OnlineGateway
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val financeTransactions by viewModel.financeTransactions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val isPersian = prefs.languageTag.startsWith("fa")
    val systemDark = isSystemInDarkTheme()
    val isDarkResolved = when (prefs.theme) {
        ThemePreference.SYSTEM -> systemDark
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val todayIso = remember { viewModel.todayIso() }
    var currentTab by rememberSaveable { mutableStateOf(TopTab.TODAY) }
    var moreSubRoute by rememberSaveable { mutableStateOf<MoreDestination?>(null) }
    var showAddChooser by rememberSaveable { mutableStateOf(false) }
    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showProfileSheet by rememberSaveable { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskEntity?>(null) }
    var creatingNewTask by rememberSaveable { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var creatingNewNote by rememberSaveable { mutableStateOf(false) }
    var starterPrefillTitle by rememberSaveable { mutableStateOf("") }
    var starterPrefillBody by rememberSaveable { mutableStateOf("") }
    var showStopwatch by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showStopwatch) {
        showStopwatch = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
                    scrolledContainerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                ),
                title = {
                    Row(
                        modifier = Modifier.clickable {
                            currentTab = TopTab.TODAY
                            moreSubRoute = null
                            showAddChooser = false
                            showStopwatch = false
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_noto_lockup),
                            contentDescription = stringResource(R.string.app_name),
                            modifier = Modifier.height(28.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        if (!onlineGateway.isOnlineFlavor) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                Text(
                                    stringResource(R.string.flavor_label),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 10.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                },
                actions = {
                    val searchDesc = stringResource(R.string.action_search)
                    TextButton(
                        onClick = { showSearchSheet = true },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = searchDesc }
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            stringResource(R.string.action_search_short),
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp)
                        )
                    }
                    IconButton(
                        onClick = {
                            viewModel.setTheme(
                                if (isDarkResolved) ThemePreference.LIGHT else ThemePreference.DARK
                            )
                        },
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            if (isDarkResolved) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = stringResource(R.string.action_toggle_theme),
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = { showProfileSheet = true },
                        modifier = Modifier.size(48.dp)
                    ) {
                        FantasyVectorAvatar(
                            avatarId = prefs.userAvatarId,
                            auraId = prefs.userAuraId,
                            size = 36.dp
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (!creatingNewNote && editingNote == null && !showStopwatch) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (showAddChooser) {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 50.dp)
                                .clickable {
                                    showAddChooser = false
                                    showStopwatch = true
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    stringResource(R.string.action_start_activity),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Timer, null, Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    if (showAddChooser) {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 50.dp)
                                .clickable {
                                    showAddChooser = false
                                    starterPrefillTitle = ""
                                    starterPrefillBody = ""
                                    creatingNewNote = true
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    stringResource(R.string.action_new_note),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Description, null, Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 50.dp)
                                .clickable {
                                    showAddChooser = false
                                    creatingNewTask = true
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    stringResource(R.string.action_new_task),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.CheckBox, null, Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .clickable { showAddChooser = !showAddChooser },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shadowElevation = 8.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.fab_add),
                                modifier = Modifier
                                    .size(27.dp)
                                    .rotate(if (showAddChooser) 45f else 0f)
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                ActivityMiniBar(
                    visible = !showStopwatch,
                    isPersian = isPersian,
                    onOpenStopwatch = { showStopwatch = true }
                )
                NavigationBar(
                    tonalElevation = 0.dp,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
                ) {
                    NavigationBarItem(
                        selected = currentTab == TopTab.TODAY && !showStopwatch,
                        onClick = {
                            currentTab = TopTab.TODAY
                            moreSubRoute = null
                            showAddChooser = false
                            showStopwatch = false
                        },
                        icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_today), fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = currentTab == TopTab.TASKS && !showStopwatch,
                        onClick = {
                            currentTab = TopTab.TASKS
                            moreSubRoute = null
                            showAddChooser = false
                            showStopwatch = false
                        },
                        icon = { Icon(Icons.Rounded.CheckBox, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_tasks), fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = currentTab == TopTab.NOTES && !showStopwatch,
                        onClick = {
                            currentTab = TopTab.NOTES
                            moreSubRoute = null
                            showAddChooser = false
                            showStopwatch = false
                        },
                        icon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_notes), fontWeight = FontWeight.Bold) }
                    )
                    NavigationBarItem(
                        selected = currentTab == TopTab.MORE && !showStopwatch,
                        onClick = {
                            if (currentTab == TopTab.MORE && !showStopwatch) moreSubRoute = null
                            currentTab = TopTab.MORE
                            showAddChooser = false
                            showStopwatch = false
                        },
                        icon = { Icon(Icons.Rounded.GridView, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_more), fontWeight = FontWeight.Bold) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    showStopwatch -> {
                        ActivityStopwatchScreen(
                            isPersian = isPersian,
                            onClose = { showStopwatch = false }
                        )
                    }
                    creatingNewNote || editingNote != null -> {
                        NoteEditorScreen(
                            existing = editingNote,
                            initialTitle = starterPrefillTitle,
                            initialBody = starterPrefillBody,
                            projects = projects,
                            allTasks = tasks,
                            onSave = { id, title, body, pid, pinned, tags ->
                                viewModel.saveNote(id, title, body, pid, pinned, tags)
                                creatingNewNote = false
                                editingNote = null
                                starterPrefillTitle = ""
                                starterPrefillBody = ""
                            },
                            onDelete = { id ->
                                viewModel.deleteNote(id)
                                creatingNewNote = false
                                editingNote = null
                            },
                            onLinkTask = { taskId, noteId -> viewModel.linkTaskToNote(taskId, noteId) },
                            onCancel = {
                                creatingNewNote = false
                                editingNote = null
                                starterPrefillTitle = ""
                                starterPrefillBody = ""
                            }
                        )
                    }
                    currentTab == TopTab.TODAY -> {
                        PreviewTodayScreen(
                            todayIso = todayIso,
                            isPersian = isPersian,
                            userName = prefs.userFullName,
                            tasks = tasks,
                            notes = notes,
                            projects = projects,
                            transactions = financeTransactions,
                            showPodcastShortcut = prefs.showPodcastShortcutOnToday,
                            onQuickAdd = viewModel::quickAddTask,
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onEditTask = { editingTask = it },
                            onOpenNote = { editingNote = it },
                            onOpenNotes = { currentTab = TopTab.NOTES },
                            onOpenFinance = {
                                currentTab = TopTab.MORE
                                moreSubRoute = MoreDestination.FINANCE
                            },
                            onOpenPodcast = {
                                currentTab = TopTab.MORE
                                moreSubRoute = MoreDestination.PODCAST
                            }
                        )
                    }
                    currentTab == TopTab.TASKS -> {
                        PreviewTasksScreen(
                            todayIso = todayIso,
                            isPersian = isPersian,
                            tasks = tasks,
                            notes = notes,
                            projects = projects,
                            onToggleTask = viewModel::toggleTaskCompleted,
                            onEditTask = { editingTask = it },
                            onManageProjects = {
                                currentTab = TopTab.MORE
                                moreSubRoute = MoreDestination.PROJECTS
                            }
                        )
                    }
                    currentTab == TopTab.NOTES -> {
                        PreviewNotesScreen(
                            isPersian = isPersian,
                            notes = notes,
                            tasks = tasks,
                            projects = projects,
                            onPickStarter = { title, body ->
                                starterPrefillTitle = title
                                starterPrefillBody = body
                                creatingNewNote = true
                            },
                            onOpenNote = { editingNote = it }
                        )
                    }
                    currentTab == TopTab.MORE -> {
                        MoreContainerScreen(
                            destination = moreSubRoute,
                            onSelectDestination = { moreSubRoute = it },
                            viewModel = viewModel,
                            onlineGateway = onlineGateway,
                            todayIso = todayIso,
                            onEditProfile = { showProfileSheet = true }
                        )
                    }
                }
                if (showAddChooser) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f))
                            .clickable { showAddChooser = false }
                    )
                }
            }
        }
    }
    if (showProfileSheet) {
        ProfileEditorSheet(
            prefs = prefs,
            isPersian = isPersian,
            onDismiss = { showProfileSheet = false },
            onSave = { fullName, roleTitle, city, bioMotto, avatarId, auraId ->
                viewModel.updateUserProfile(fullName, roleTitle, city, bioMotto, avatarId, auraId)
                showProfileSheet = false
            }
        )
    }
    if (creatingNewTask || editingTask != null) {
        TaskEditorSheet(
            existing = editingTask,
            todayIso = todayIso,
            isPersian = isPersian,
            projects = projects,
            notes = notes,
            onDismiss = {
                creatingNewTask = false
                editingTask = null
            },
            onSave = { id, title, dueIso, remHour, remMin, exact, rec, pid, nid, details, priority, difficulty ->
                viewModel.saveTask(id, title, dueIso, remHour, remMin, exact, rec, pid, nid, details, priority, difficulty)
                creatingNewTask = false
                editingTask = null
            },
            onDelete = { id ->
                viewModel.deleteTask(id)
                creatingNewTask = false
                editingTask = null
            }
        )
    }
    if (showSearchSheet) {
        ModalBottomSheet(onDismissRequest = { showSearchSheet = false }) {
            UnifiedSearchSheet(
                query = searchQuery,
                results = searchResults,
                onQueryChange = viewModel::updateSearchQuery,
                onSelectTask = {
                    showSearchSheet = false
                    editingTask = it
                },
                onSelectNote = {
                    showSearchSheet = false
                    editingNote = it
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TaskEditorSheet(
    existing: TaskEntity?,
    todayIso: String,
    isPersian: Boolean,
    projects: List<ProjectEntity>,
    notes: List<NoteEntity>,
    onDismiss: () -> Unit,
    onSave: (Long, String, String?, Int?, Int?, Boolean, RecurrenceRule, Long?, Long?, String, String, String) -> Unit,
    onDelete: (Long) -> Unit
) {
    val context = LocalContext.current
    var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var details by rememberSaveable(existing?.id) { mutableStateOf(existing?.details.orEmpty()) }
    var priority by rememberSaveable(existing?.id) { mutableStateOf(existing?.priority ?: "MEDIUM") }
    var difficulty by rememberSaveable(existing?.id) { mutableStateOf(existing?.difficulty ?: "MEDIUM") }
    var dueDateIso by rememberSaveable(existing?.id) { mutableStateOf(existing?.dueDateIso) }
    var remHour by rememberSaveable(existing?.id) { mutableStateOf(existing?.reminderLocalHour) }
    var remMinute by rememberSaveable(existing?.id) { mutableStateOf(existing?.reminderLocalMinute) }
    var exactAlarm by rememberSaveable(existing?.id) { mutableStateOf(existing?.requestExactAlarm ?: true) }
    var recurrence by rememberSaveable(existing?.id) {
        mutableStateOf(RecurrenceRule.fromStorage(existing?.recurrenceRule))
    }
    var projectId by rememberSaveable(existing?.id) { mutableStateOf(existing?.projectId) }
    var relatedNoteId by rememberSaveable(existing?.id) { mutableStateOf(existing?.relatedNoteId) }
    var showMoreOptions by rememberSaveable { mutableStateOf(true) }
    var showNotifRationale by rememberSaveable { mutableStateOf(false) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Scheduled either way; system displays notification if granted */ }
    val tomorrowIso = remember(todayIso) { LocalDate.parse(todayIso).plusDays(1).toString() }
    val suggestedNotes = remember(title, projectId, relatedNoteId, notes) {
        SuggestedLinkMatcher.suggestNotesForTask(
            taskTitle = title,
            taskProjectId = projectId,
            currentlyLinkedNoteId = relatedNoteId,
            allNotes = notes.map { LinkCandidate(it.id, it.title, it.body, it.projectId) }
        )
    }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = stringResource(
                        if (existing == null) R.string.action_new_task else R.string.action_edit
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.task_title_label)) },
                    shape = RoundedCornerShape(16.dp)
                )
            }
            item {
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.task_details_label)) },
                    minLines = 3,
                    shape = RoundedCornerShape(16.dp)
                )
            }
            // Easy optional Due Date
            item {
                Text(stringResource(R.string.task_due_date), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    val firstDay = remember(todayIso) {
                        runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
                    }
                    (0L..13L).forEach { offset ->
                        val date = firstDay.plusDays(offset)
                        val iso = date.toString()
                        val selected = dueDateIso == iso
                        Surface(
                            modifier = Modifier
                                .width(58.dp)
                                .height(62.dp)
                                .clickable { dueDateIso = iso },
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
                                if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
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
                                    maxLines = 1
                                )
                                Text(
                                    notoDigits(JalaliCalendar.dayNumber(date, isPersian), isPersian),
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                if (dueDateIso != null) {
                    TextButton(onClick = { dueDateIso = null }) {
                        Text(stringResource(R.string.task_clear_date))
                    }
                }
                if (dueDateIso != null) {
                    Text(
                        text = JalaliCalendar.formatForDisplay(dueDateIso!!, isPersian),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            // Rich & Reliable Local Notification Reminder Picker (Custom HH:mm + Quick Presets + Instant Test)
            item {
                Text(stringResource(R.string.task_reminder), style = MaterialTheme.typography.labelLarge)
                val requestNotifIfNeeded = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        showNotifRationale = true
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val plus10 = LocalTime.now().plusMinutes(10)
                            remHour = plus10.hour; remMinute = plus10.minute
                            if (dueDateIso == null) dueDateIso = todayIso
                            requestNotifIfNeeded()
                        },
                        label = { Text(if (isPersian) "۱۰ دقیقه دیگر" else "In 10 min") }
                    )
                    FilterChip(
                        selected = remHour == 9 && remMinute == 0,
                        onClick = {
                            remHour = 9; remMinute = 0
                            if (dueDateIso == null) dueDateIso = todayIso
                            requestNotifIfNeeded()
                        },
                        label = { Text(stringResource(R.string.task_set_reminder_9am)) }
                    )
                    FilterChip(
                        selected = remHour == 14 && remMinute == 0,
                        onClick = {
                            remHour = 14; remMinute = 0
                            if (dueDateIso == null) dueDateIso = todayIso
                            requestNotifIfNeeded()
                        },
                        label = { Text(if (isPersian) "ساعت ۱۴:۰۰" else "14:00") }
                    )
                    FilterChip(
                        selected = remHour == 18 && remMinute == 0,
                        onClick = {
                            remHour = 18; remMinute = 0
                            if (dueDateIso == null) dueDateIso = todayIso
                            requestNotifIfNeeded()
                        },
                        label = { Text(stringResource(R.string.task_set_reminder_6pm)) }
                    )
                    FilterChip(
                        selected = remHour == 21 && remMinute == 0,
                        onClick = {
                            remHour = 21; remMinute = 0
                            if (dueDateIso == null) dueDateIso = todayIso
                            requestNotifIfNeeded()
                        },
                        label = { Text(if (isPersian) "ساعت ۲۱:۰۰" else "21:00") }
                    )
                    FilterChip(
                        selected = remHour == null,
                        onClick = { remHour = null; remMinute = null },
                        label = { Text(stringResource(R.string.task_clear_reminder)) }
                    )
                }
                if (remHour != null && remMinute != null) {
                    val formattedTime = "%02d:%02d".format(remHour, remMinute)
                    OutlinedCard(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isPersian) "زمان دقیق اعلان: ${PersianNormalizer.toPersianDigits(formattedTime)}"
                                    else "Notification time: $formattedTime",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = {
                                        val sent = TaskReminderScheduler.sendImmediateTestNotification(
                                            context,
                                            title.ifBlank { if (isPersian) "تست اعلان یادآور کار" else "Task reminder test" }
                                        )
                                        if (!sent) showNotifRationale = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.NotificationsActive, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isPersian) "تست اعلان" else "Test Alert")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { remHour = ((remHour ?: 9) + 23) % 24 }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "-1h")
                                    }
                                    Text(if (isPersian) "ساعت" else "Hour", style = MaterialTheme.typography.labelMedium)
                                    IconButton(onClick = { remHour = ((remHour ?: 9) + 1) % 24 }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "+1h")
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { remMinute = ((remMinute ?: 0) + 55) % 60 }) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "-5m")
                                    }
                                    Text(if (isPersian) "دقیقه (۵±)" else "Min (±5)", style = MaterialTheme.typography.labelMedium)
                                    IconButton(onClick = { remMinute = ((remMinute ?: 0) + 5) % 60 }) {
                                        Icon(Icons.Rounded.Add, contentDescription = "+5m")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            // Task Priority
            item {
                Text(
                    stringResource(R.string.priority_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "LOW" to R.string.priority_low,
                        "MEDIUM" to R.string.priority_medium,
                        "HIGH" to R.string.priority_high
                    ).forEach { (value, labelRes) ->
                        val selected = priority == value
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { priority = value },
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                selected && value == "HIGH" -> MaterialTheme.colorScheme.secondaryContainer
                                selected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            contentColor = when {
                                selected && value == "HIGH" -> MaterialTheme.colorScheme.onSecondaryContainer
                                selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected && value == "HIGH" -> MaterialTheme.colorScheme.secondary
                                    selected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            // Task Difficulty (Easy, Medium, Hard)
            item {
                Text(
                    stringResource(R.string.difficulty_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "EASY" to R.string.difficulty_easy,
                        "MEDIUM" to R.string.difficulty_medium,
                        "HARD" to R.string.difficulty_hard
                    ).forEach { (value, labelRes) ->
                        val selected = difficulty == value
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable { difficulty = value },
                            shape = RoundedCornerShape(16.dp),
                            color = when {
                                selected -> MaterialTheme.colorScheme.primaryContainer
                                else -> MaterialTheme.colorScheme.surfaceContainer
                            },
                            contentColor = when {
                                selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    stringResource(labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
            // Progressive disclosure: "More options"
            item {
                TextButton(
                    onClick = { showMoreOptions = !showMoreOptions },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        stringResource(
                            if (showMoreOptions) R.string.task_hide_options else R.string.task_more_options
                        )
                    )
                }
            }
            if (showMoreOptions) {
                if (remHour != null) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.task_exact_alarm),
                                modifier = Modifier.weight(1f)
                            )
                            Switch(checked = exactAlarm, onCheckedChange = { exactAlarm = it })
                        }
                    }
                }
                item {
                    Text(stringResource(R.string.task_recurrence), style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            RecurrenceRule.NONE to R.string.rec_none,
                            RecurrenceRule.DAILY to R.string.rec_daily,
                            RecurrenceRule.WEEKDAYS to R.string.rec_weekdays,
                            RecurrenceRule.WEEKLY to R.string.rec_weekly,
                            RecurrenceRule.MONTHLY to R.string.rec_monthly
                        ).forEach { (rule, labelRes) ->
                            FilterChip(
                                selected = recurrence == rule,
                                onClick = { recurrence = rule },
                                label = { Text(stringResource(labelRes)) }
                            )
                        }
                    }
                }
                if (projects.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.task_project_optional), style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = projectId == null,
                                onClick = { projectId = null },
                                label = { Text(stringResource(R.string.project_none)) }
                            )
                            projects.forEach { p ->
                                FilterChip(
                                    selected = projectId == p.id,
                                    onClick = { projectId = p.id },
                                    label = { Text(p.name) }
                                )
                            }
                        }
                    }
                }
                // Related Note section (explicit user approval required)
                if (notes.isNotEmpty()) {
                    item {
                        Text(stringResource(R.string.related_section), style = MaterialTheme.typography.labelLarge)
                        val currentLinked = notes.firstOrNull { it.id == relatedNoteId }
                        if (currentLinked != null) {
                            OutlinedCard(shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = currentLinked.title.ifBlank { stringResource(R.string.search_type_note) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { relatedNoteId = null }) {
                                        Text(stringResource(R.string.action_unlink))
                                    }
                                }
                            }
                        } else if (suggestedNotes.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.suggested_notes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            suggestedNotes.forEach { cand ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(cand.title, modifier = Modifier.weight(1f))
                                    OutlinedButton(onClick = { relatedNoteId = cand.id }) {
                                        Text(stringResource(R.string.action_link))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (existing != null) {
                        OutlinedButton(
                            onClick = { onDelete(existing.id) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = {
                            onSave(
                                existing?.id ?: 0L,
                                title,
                                dueDateIso,
                                remHour,
                                remMinute,
                                exactAlarm,
                                recurrence,
                                projectId,
                                relatedNoteId,
                                details,
                                priority,
                                difficulty
                            )
                        },
                        enabled = title.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
    if (showNotifRationale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AlertDialog(
            onDismissRequest = { showNotifRationale = false },
            title = { Text(stringResource(R.string.task_reminder)) },
            text = { Text(stringResource(R.string.notif_permission_rationale)) },
            confirmButton = {
                Button(onClick = {
                    showNotifRationale = false
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }) { Text(stringResource(R.string.action_done)) }
            },
            dismissButton = {
                TextButton(onClick = { showNotifRationale = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteEditorScreen(
    existing: NoteEntity?,
    initialTitle: String,
    initialBody: String,
    projects: List<ProjectEntity>,
    allTasks: List<TaskEntity>,
    onSave: (Long, String, String, Long?, Boolean, String) -> Unit,
    onDelete: (Long) -> Unit,
    onLinkTask: (Long, Long?) -> Unit,
    onCancel: () -> Unit
) {
    var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title ?: initialTitle) }
    var body by rememberSaveable(existing?.id) { mutableStateOf(existing?.body ?: initialBody) }
    var projectId by rememberSaveable(existing?.id) { mutableStateOf(existing?.projectId) }
    var isPinned by rememberSaveable(existing?.id) { mutableStateOf(existing?.isPinned ?: false) }
    var tags by rememberSaveable(existing?.id) { mutableStateOf(existing?.tags.orEmpty()) }
    val relatedTasks = remember(existing?.id, allTasks) {
        if (existing == null) emptyList() else allTasks.filter { it.relatedNoteId == existing.id }
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (existing != null) {
                        OutlinedButton(
                            onClick = { onDelete(existing.id) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                        ) {
                            Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Button(
                        onClick = { onSave(existing?.id ?: 0L, title, body, projectId, isPinned, tags) },
                        enabled = title.isNotBlank() || body.isNotBlank(),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(stringResource(R.string.action_done))
                    }
                }
            }
        }
        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.note_title_label)) },
                shape = RoundedCornerShape(16.dp)
            )
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        stringResource(R.string.note_pinned_label),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Switch(checked = isPinned, onCheckedChange = { isPinned = it })
                }
            }
        }
        item {
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.note_tags_label)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
        }
        // Basic formatting helpers (plain text headings, lists, checklists — never a complex block editor)
        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { body = if (body.isEmpty()) "# " else "$body\n# " }) {
                    Text(stringResource(R.string.fmt_heading))
                }
                OutlinedButton(onClick = { body = if (body.isEmpty()) "- " else "$body\n- " }) {
                    Text(stringResource(R.string.fmt_bullet))
                }
                OutlinedButton(onClick = { body = if (body.isEmpty()) "- [ ] " else "$body\n- [ ] " }) {
                    Text(stringResource(R.string.fmt_checklist))
                }
            }
        }
        item {
            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 220.dp),
                label = { Text(stringResource(R.string.note_body_label)) },
                shape = RoundedCornerShape(16.dp)
            )
        }
        if (projects.isNotEmpty()) {
            item {
                Text(stringResource(R.string.task_project_optional), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = projectId == null,
                        onClick = { projectId = null },
                        label = { Text(stringResource(R.string.project_none)) }
                    )
                    projects.forEach { p ->
                        FilterChip(
                            selected = projectId == p.id,
                            onClick = { projectId = p.id },
                            label = { Text(p.name) }
                        )
                    }
                }
            }
        }
        if (existing != null) {
            item {
                Text(stringResource(R.string.related_section), style = MaterialTheme.typography.titleMedium)
            }
            items(relatedTasks, key = { "rel_${it.id}" }) { t ->
                OutlinedCard(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(t.title, modifier = Modifier.weight(1f))
                        TextButton(onClick = { onLinkTask(t.id, null) }) {
                            Text(stringResource(R.string.action_unlink))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedSearchSheet(
    query: String,
    results: List<UnifiedSearchResult>,
    onQueryChange: (String) -> Unit,
    onSelectTask: (TaskEntity) -> Unit,
    onSelectNote: (NoteEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(stringResource(R.string.search_placeholder)) },
            shape = RoundedCornerShape(16.dp)
        )
        if (query.isNotBlank() && results.isEmpty()) {
            Text(stringResource(R.string.search_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(results, key = { "${it::class.simpleName}_${it.id}" }) { hit ->
                    OutlinedCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (hit) {
                                    is UnifiedSearchResult.TaskHit -> onSelectTask(hit.task)
                                    is UnifiedSearchResult.NoteHit -> onSelectNote(hit.note)
                                }
                            },
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        when (hit) {
                                            is UnifiedSearchResult.TaskHit -> R.string.search_type_task
                                            is UnifiedSearchResult.NoteHit -> R.string.search_type_note
                                        }
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(hit.title, style = MaterialTheme.typography.titleMedium)
                                if (hit.subtitle.isNotBlank()) {
                                    Text(
                                        hit.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
    }
}
