package com.nimavaziri.noto.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nimavaziri.noto.R
import com.nimavaziri.noto.data.CalendarEventEntity
import com.nimavaziri.noto.data.NoteEntity
import com.nimavaziri.noto.data.ProjectEntity
import com.nimavaziri.noto.data.TaskEntity
import com.nimavaziri.noto.data.VoiceRecording
import com.nimavaziri.noto.data.preferences.EnergyLevel
import com.nimavaziri.noto.online.OnlineGateway
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TopTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY(R.string.tab_today, Icons.Filled.Today, Icons.Outlined.Today),
    NOTES(R.string.tab_notes, Icons.Filled.Description, Icons.Outlined.Description),
    TASKS(R.string.tab_tasks, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
    CALENDAR(R.string.tab_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    PROJECTS(R.string.tab_projects, Icons.Filled.Folder, Icons.Outlined.Folder),
    MORE(R.string.tab_more, Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz)
}

@Composable
fun NotoApp(
    viewModel: NotoViewModel,
    onlineGateway: OnlineGateway
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val calendarEvents by viewModel.events.collectAsStateWithLifecycle()
    val voiceRecordings by viewModel.voiceRecordings.collectAsStateWithLifecycle()

    val isPersian = prefs.languageTag.startsWith("fa")
    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    // Activity Stopwatch state
    val isStopwatchRunning by viewModel.isStopwatchRunning.collectAsState(initial = false)
    val stopwatchElapsedTime by viewModel.stopwatchElapsedTime.collectAsState(initial = 0L)
    val activeActivityTitle by viewModel.activeActivityTitle.collectAsState(initial = "")
    val activeActivityCategory by viewModel.activeActivityCategory.collectAsState(initial = "")
    val activeActivityColor by viewModel.activeActivityColor.collectAsState(initial = 0)

    var selectedTab by rememberSaveable { mutableStateOf(TopTab.TODAY) }
    var moreDestination by rememberSaveable { mutableStateOf<MoreDestination?>(null) }
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showFullStopwatch by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showFullStopwatch || (selectedTab == TopTab.MORE && moreDestination != null) || selectedTab != TopTab.TODAY) {
        when {
            showFullStopwatch -> showFullStopwatch = false
            selectedTab == TopTab.MORE && moreDestination != null -> moreDestination = null
            else -> selectedTab = TopTab.TODAY
        }
    }

    Scaffold(
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                // Mini-Bar (persists across bottom tabs when stopwatch is active)
                AnimatedVisibility(
                    visible = (isStopwatchRunning || stopwatchElapsedTime > 0L) && !showFullStopwatch,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    ActivityMiniBar(
                        isRunning = isStopwatchRunning,
                        elapsedSeconds = stopwatchElapsedTime,
                        activityTitle = activeActivityTitle,
                        category = activeActivityCategory,
                        colorIndex = activeActivityColor,
                        onTogglePlayPause = { viewModel.toggleStopwatch() },
                        onClick = { showFullStopwatch = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                // Bottom Navigation Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TopTab.values().forEach { tab ->
                            val selected = selectedTab == tab
                            val openTasksCount = tasks.count { !it.isCompleted }

                            NotoBottomNavItem(
                                tab = tab,
                                selected = selected,
                                badgeCount = if (tab == TopTab.TASKS) openTasksCount else 0,
                                onClick = {
                                    if (showFullStopwatch) {
                                        showFullStopwatch = false
                                    }
                                    if (selectedTab == tab && tab == TopTab.MORE) {
                                        moreDestination = null
                                    }
                                    selectedTab = tab
                                }
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                TopTab.TODAY -> {
                    PreviewTodayScreen(
                        notes = notes,
                        tasks = tasks,
                        projects = projects,
                        calendarEvents = calendarEvents,
                        voiceRecordings = voiceRecordings,
                        morningEnergy = prefs.morningEnergy,
                        afternoonEnergy = prefs.afternoonEnergy,
                        nightEnergy = prefs.nightEnergy,
                        onTaskToggle = { task -> viewModel.toggleTask(task) },
                        onTaskClick = { _ -> selectedTab = TopTab.TASKS },
                        onNavigateToTasks = { selectedTab = TopTab.TASKS },
                        onNavigateToNotes = { selectedTab = TopTab.NOTES },
                        onNavigateToCalendar = { selectedTab = TopTab.CALENDAR },
                        onNavigateToProjects = { selectedTab = TopTab.PROJECTS }
                    )
                }
                TopTab.NOTES -> NotesContainerScreen(viewModel = viewModel)
                TopTab.TASKS -> TasksContainerScreen(viewModel = viewModel)
                TopTab.CALENDAR -> CalendarContainerScreen(viewModel = viewModel)
                TopTab.PROJECTS -> ProjectsContainerScreen(viewModel = viewModel)
                TopTab.MORE -> MoreContainerScreen(
                    destination = moreDestination,
                    onSelectDestination = { moreDestination = it },
                    viewModel = viewModel,
                    onlineGateway = onlineGateway,
                    todayIso = todayIso,
                    onEditProfile = { showProfileDialog = true }
                )
            }
        }
    }

    // Profile Edit Dialog
    if (showProfileDialog) {
        ProfileEditDialog(
            viewModel = viewModel,
            onDismiss = { showProfileDialog = false }
        )
    }

    // Fullscreen Stopwatch Dialog
    if (showFullStopwatch) {
        Dialog(
            onDismissRequest = { showFullStopwatch = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            ActivityStopwatchScreen(
                isPersian = isPersian,
                onClose = { showFullStopwatch = false }
            )
        }
    }
}

@Composable
private fun NotoBottomNavItem(
    tab: TopTab,
    selected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    val contentColor = if (selected) activeColor else inactiveColor

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ) {
                        Text(
                            text = if (badgeCount > 99) "+99" else badgeCount.toString(),
                            fontSize = 10.sp
                        )
                    }
                }
            }
        ) {
            Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = stringResource(tab.titleRes),
                tint = contentColor,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(tab.titleRes),
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
