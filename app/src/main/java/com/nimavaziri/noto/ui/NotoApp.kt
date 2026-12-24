package com.nimavaziri.noto.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.nimavaziri.noto.data.local.TaskEntity
import com.nimavaziri.noto.online.OnlineGateway
import com.nimavaziri.noto.reminder.TaskReminderScheduler
import java.time.LocalDate
import java.time.format.DateTimeFormatter

enum class TopTab {
    TODAY,
    TASKS,
    NOTES,
    MORE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotoApp(
    viewModel: NotoViewModel,
    onlineGateway: OnlineGateway
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val isPersian = prefs.languageTag.startsWith("fa")
    val layoutDirection = if (isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr

    var currentTab by rememberSaveable { mutableStateOf(TopTab.TODAY) }
    var moreSubRoute by rememberSaveable { mutableStateOf<MoreDestination?>(null) }
    var showAddChooser by rememberSaveable { mutableStateOf(false) }
    var showSearchSheet by rememberSaveable { mutableStateOf(false) }
    var showProfileSheet by rememberSaveable { mutableStateOf(false) }

    var editingTask by rememberSaveable { mutableStateOf<TaskEntity?>(null) }
    var creatingNewTask by rememberSaveable { mutableStateOf(false) }
    var editingNote by rememberSaveable { mutableStateOf<NoteEntity?>(null) }
    var creatingNewNote by rememberSaveable { mutableStateOf(false) }
    var starterPrefillTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var starterPrefillBody by rememberSaveable { mutableStateOf<String?>(null) }

    var showStopwatch by rememberSaveable { mutableStateOf(false) }

    val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }

    if (showStopwatch) {
        BackHandler { showStopwatch = false }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            topBar = {
                if (!showStopwatch && editingNote == null && !creatingNewNote) {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = CircleShape
                                        )
                                        .clickable { showProfileSheet = true },
                                    contentAlignment = Alignment.Center
                                ) {
                                    FantasyVectorAvatar(
                                        avatarId = prefs.userAvatarId,
                                        auraId = prefs.userAuraId,
                                        size = 38.dp
                                    )
                                }
                                Column {
                                    Text(
                                        text = prefs.userFullName.ifBlank { stringResource(R.string.app_name) },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(
                                            when (currentTab) {
                                                TopTab.TODAY -> R.string.nav_today
                                                TopTab.TASKS -> R.string.nav_tasks
                                                TopTab.NOTES -> R.string.nav_notes
                                                TopTab.MORE -> R.string.nav_more
                                            }
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { showSearchSheet = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = stringResource(R.string.action_search)
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                }
            },
            bottomBar = {
                if (editingNote == null && !creatingNewNote) {
                    Column {
                        ActivityMiniBar(
                            isPersian = isPersian,
                            visible = !showStopwatch,
                            onOpenStopwatch = { showStopwatch = true }
                        )

                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            tonalElevation = 6.dp
                        ) {
                            val items = listOf(
                                Triple(TopTab.TODAY, Icons.Rounded.Today, R.string.nav_today),
                                Triple(TopTab.TASKS, Icons.Rounded.CheckCircle, R.string.nav_tasks),
                                Triple(TopTab.NOTES, Icons.Rounded.StickyNote2, R.string.nav_notes),
                                Triple(TopTab.MORE, Icons.Rounded.MoreHoriz, R.string.nav_more)
                            )
                            items.forEach { (tab, icon, labelRes) ->
                                val selected = currentTab == tab && !showStopwatch
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        showStopwatch = false
                                        currentTab = tab
                                    },
                                    icon = { Icon(icon, contentDescription = stringResource(labelRes)) },
                                    label = {
                                        Text(
                                            stringResource(labelRes),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!showStopwatch && editingNote == null && !creatingNewNote) {
                    FloatingActionButton(
                        onClick = { showAddChooser = true },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.action_new_task)
                        )
                    }
                }
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                when {
                    showStopwatch -> {
                        ActivityStopwatchScreen(
                            isPersian = isPersian,
                            onClose = { showStopwatch = false }
                        )
                    }

                    creatingNewNote || editingNote != null -> {
                        val activeNote = editingNote
                        NoteEditorScreen(
                            note = activeNote,
                            prefillTitle = starterPrefillTitle,
                            prefillBody = starterPrefillBody,
                            isPersian = isPersian,
                            onClose = {
                                creatingNewNote = false
                                editingNote = null
                                starterPrefillTitle = null
                                starterPrefillBody = null
                            },
                            onSave = { id, title, body, color, isPinned ->
                                viewModel.saveNote(id, title, body, color, isPinned)
                                creatingNewNote = false
                                editingNote = null
                                starterPrefillTitle = null
                                starterPrefillBody = null
                            },
                            onDelete = { id ->
                                viewModel.deleteNote(id)
                                creatingNewNote = false
                                editingNote = null
                                starterPrefillTitle = null
                                starterPrefillBody = null
                            }
                        )
                    }

                    currentTab == TopTab.TODAY -> {
                        PreviewTodayScreen(
                            viewModel = viewModel,
                            isPersian = isPersian,
                            todayIso = todayIso,
                            onOpenTask = { editingTask = it },
                            onOpenNote = { editingNote = it },
                            onOpenPodcast = {
                                currentTab = TopTab.MORE
                                moreSubRoute = MoreDestination.PODCAST
                            },
                            onStartActivity = { showStopwatch = true }
                        )
                    }

                    currentTab == TopTab.TASKS -> {
                        PreviewTasksScreen(
                            viewModel = viewModel,
                            isPersian = isPersian,
                            onOpenTask = { editingTask = it },
                            onNewTask = { creatingNewTask = true }
                        )
                    }

                    currentTab == TopTab.NOTES -> {
                        PreviewNotesScreen(
                            viewModel = viewModel,
                            isPersian = isPersian,
                            onOpenNote = { editingNote = it },
                            onNewNote = { creatingNewNote = true }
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
            }
        }

        if (showAddChooser) {
            AddActionChooserModal(
                isPersian = isPersian,
                onDismiss = { showAddChooser = false },
                onStartActivity = {
                    showAddChooser = false
                    showStopwatch = true
                },
                onNewNote = {
                    showAddChooser = false
                    creatingNewNote = true
                },
                onNewTask = {
                    showAddChooser = false
                    creatingNewTask = true
                }
            )
        }

        if (creatingNewTask || editingTask != null) {
            val context = LocalContext.current
            val activeTask = editingTask
            TaskEditorSheet(
                task = activeTask,
                isPersian = isPersian,
                viewModel = viewModel,
                onDismiss = {
                    creatingNewTask = false
                    editingTask = null
                },
                onSave = { id, title, notes, dueDateIso, dueTime, priority, isDailyHabit, reminderAt, projectId, difficulty ->
                    viewModel.saveTask(
                        id = id,
                        title = title,
                        notes = notes,
                        dueDateIso = dueDateIso,
                        dueTime = dueTime,
                        priority = priority,
                        isDailyHabit = isDailyHabit,
                        reminderAtUtcMillis = reminderAt,
                        projectId = projectId,
                        difficulty = difficulty
                    )
                    reminderAt?.let { remTime ->
                        if (remTime > System.currentTimeMillis()) {
                            TaskReminderScheduler.schedule(context, id.takeIf { it > 0 } ?: System.currentTimeMillis(), title, remTime)
                        }
                    }
                    creatingNewTask = false
                    editingTask = null
                },
                onDelete = { id ->
                    TaskReminderScheduler.cancel(context, id)
                    viewModel.deleteTask(id)
                    creatingNewTask = false
                    editingTask = null
                }
            )
        }

        if (showSearchSheet) {
            UnifiedSearchSheet(
                viewModel = viewModel,
                isPersian = isPersian,
                onDismiss = { showSearchSheet = false },
                onOpenTask = {
                    showSearchSheet = false
                    editingTask = it
                },
                onOpenNote = {
                    showSearchSheet = false
                    editingNote = it
                }
            )
        }

        if (showProfileSheet) {
            ProfileEditorSheet(
                viewModel = viewModel,
                isPersian = isPersian,
                onDismiss = { showProfileSheet = false }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddActionChooserModal(
    isPersian: Boolean,
    onDismiss: () -> Unit,
    onStartActivity: () -> Unit,
    onNewNote: () -> Unit,
    onNewTask: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 36.dp, top = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isPersian) "ایجاد سریع" else "Quick Create",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            AddActionCard(
                icon = Icons.Rounded.Timer,
                title = stringResource(R.string.action_start_activity),
                subtitle = if (isPersian) "ثبت زمان و تمرکز روی یک کار مشخص" else "Track time for a specific activity",
                color = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = onStartActivity
            )

            AddActionCard(
                icon = Icons.Rounded.EditNote,
                title = stringResource(R.string.action_new_note),
                subtitle = if (isPersian) "ثبت ایده، یادداشت روزانه یا متن مهم" else "Capture thoughts and notes",
                color = MaterialTheme.colorScheme.secondaryContainer,
                iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                onClick = onNewNote
            )

            AddActionCard(
                icon = Icons.Rounded.Checklist,
                title = stringResource(R.string.action_new_task),
                subtitle = if (isPersian) "افزودن وظیفه، یادآور یا عادت روزانه" else "Add tasks, reminders and habits",
                color = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = onNewTask
            )
        }
    }
}

@Composable
private fun AddActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    color: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(color, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
