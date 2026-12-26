package com.nimavaziri.noto.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nimavaziri.noto.data.backup.BackupPreview
import com.nimavaziri.noto.data.local.ActivitySessionEntity
import com.nimavaziri.noto.data.local.FinanceTransactionEntity
import com.nimavaziri.noto.data.local.InterestItemEntity
import com.nimavaziri.noto.data.local.NoteEntity
import com.nimavaziri.noto.data.local.PodcastEpisodeEntity
import com.nimavaziri.noto.data.local.PodcastFeedEntity
import com.nimavaziri.noto.data.local.ProjectEntity
import com.nimavaziri.noto.data.local.TaskEntity
import com.nimavaziri.noto.data.preferences.EnergyLevel
import com.nimavaziri.noto.data.preferences.ThemePreference
import com.nimavaziri.noto.data.preferences.UserPreferences
import com.nimavaziri.noto.data.preferences.UserPreferencesRepository
import com.nimavaziri.noto.data.repository.NotoRepository
import com.nimavaziri.noto.data.repository.UnifiedSearchResult
import com.nimavaziri.noto.domain.time.RecurrenceRule
import com.nimavaziri.noto.online.OnlineGateway
import com.nimavaziri.noto.reminder.TaskReminderScheduler
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NotoViewModel(
    private val app: Application,
    private val repository: NotoRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val onlineGateway: OnlineGateway
) : AndroidViewModel(app) {

    companion object {
        private const val PRO_PREFS_NAME = "noto_pro_subscription"
        private const val KEY_PRO_EXPIRES_AT = "pro_expires_at_millis"
        private const val DAY_MS = 24L * 60L * 60L * 1000L

        // SKU -> duration in days. Must match the products in the Myket panel.
        private val PRO_DURATION_DAYS: Map<String, Long> = mapOf(
            "noto_pro_monthly" to 30L,
            "noto_pro_3month" to 90L,
            "noto_pro_yearly" to 365L
        )
    }

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())
    val projects: StateFlow<List<ProjectEntity>> = repository.projects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val notes: StateFlow<List<NoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val recentNotes: StateFlow<List<NoteEntity>> = repository.recentNotes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val tasks: StateFlow<List<TaskEntity>> = repository.tasks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val interests: StateFlow<List<InterestItemEntity>> = repository.interests
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val financeTransactions: StateFlow<List<FinanceTransactionEntity>> = repository.financeTransactions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val podcastFeeds: StateFlow<List<PodcastFeedEntity>> = repository.podcastFeeds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val podcastEpisodes: StateFlow<List<PodcastEpisodeEntity>> = repository.podcastEpisodes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val activitySessions: StateFlow<List<ActivitySessionEntity>> = repository.activitySessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchResults = MutableStateFlow<List<UnifiedSearchResult>>(emptyList())
    val searchResults: StateFlow<List<UnifiedSearchResult>> = _searchResults.asStateFlow()

    private val _backupPreview = MutableStateFlow<BackupPreview?>(null)
    val backupPreview: StateFlow<BackupPreview?> = _backupPreview.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val proPrefs = app.getSharedPreferences(PRO_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        // Disable pro access if a timed subscription has expired
        checkProExpiry()

        // Seed friendly local starter items on very first install (100% offline in Room/SQLite)
        viewModelScope.launch {
            if (repository.tasks.first().isEmpty() &&
                repository.interests.first().isEmpty() &&
                repository.financeTransactions.first().isEmpty()
            ) {
                val today = todayIso()
                val plusTen = LocalTime.now().plusMinutes(10)
                val starterTask = repository.saveTask(
                    title = "بررسی کارهای روزانه و تنظیم یادآور",
                    dueDateIso = today,
                    reminderLocalHour = plusTen.hour,
                    reminderLocalMinute = plusTen.minute,
                    requestExactAlarm = true,
                    recurrenceRule = RecurrenceRule.NONE,
                    projectId = null,
                    relatedNoteId = null,
                    difficulty = "MEDIUM"
                )
                TaskReminderScheduler.schedule(app, starterTask)
                repository.addFinanceTransaction("INCOME", 15_000_000L, "حقوق و دستمزد", "دریافتی ماهانه", today)
                repository.addFinanceTransaction("EXPENSE", 480_000L, "خوراک و خرید", "خرید روزانه منزل", today)
                repository.saveInterestItem(0, "MOVIE_SERIES", "تلقین (Inception)", "فیلم سینمایی", "DONE", 5, 0, today, "")
                repository.saveInterestItem(0, "SPORTS", "پیاده‌روی عصرگاهی", "هوازی", "DONE", 0, 30, today, "")
                repository.saveInterestItem(0, "READING", "عادت‌های اتمی", "جیمز کلیر", "ACTIVE", 5, 0, today, "")
                repository.saveInterestItem(0, "GAMING", "پازل و ماجراجویی", "موبایل", "PLANNED", 4, 0, today, "")
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun todayIso(): String = LocalDate.now(ZoneId.systemDefault()).toString()

    fun quickAddTodayTask(title: String) = quickAddTask(title, todayIso())

    fun quickAddTask(title: String, dueDateIso: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            repository.saveTask(
                title = trimmed,
                dueDateIso = dueDateIso,
                reminderLocalHour = null,
                reminderLocalMinute = null,
                requestExactAlarm = true,
                recurrenceRule = RecurrenceRule.NONE,
                projectId = null,
                relatedNoteId = null,
                difficulty = "MEDIUM"
            )
        }
    }

    fun saveTask(
        id: Long = 0,
        title: String,
        dueDateIso: String?,
        reminderLocalHour: Int?,
        reminderLocalMinute: Int?,
        requestExactAlarm: Boolean,
        recurrenceRule: RecurrenceRule,
        projectId: Long?,
        relatedNoteId: Long?,
        details: String = "",
        priority: String = "MEDIUM",
        difficulty: String = "MEDIUM"
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val saved = repository.saveTask(
                id = id,
                title = title,
                dueDateIso = dueDateIso,
                reminderLocalHour = reminderLocalHour,
                reminderLocalMinute = reminderLocalMinute,
                requestExactAlarm = requestExactAlarm,
                recurrenceRule = recurrenceRule,
                projectId = projectId,
                relatedNoteId = relatedNoteId,
                details = details,
                priority = priority,
                difficulty = difficulty
            )
            if (saved.reminderInstantUtcMillis != null) {
                TaskReminderScheduler.schedule(app, saved)
            } else {
                TaskReminderScheduler.cancel(app, saved.id)
            }
        }
    }

    fun sendTestNotification(message: String): Boolean =
        TaskReminderScheduler.sendImmediateTestNotification(app, message)

    fun toggleTaskCompleted(task: TaskEntity) {
        viewModelScope.launch {
            val nextCompleted = !task.isCompleted
            val spawned = repository.setTaskCompleted(task.id, nextCompleted)
            if (nextCompleted) {
                TaskReminderScheduler.cancel(app, task.id)
            } else if (task.reminderInstantUtcMillis != null) {
                TaskReminderScheduler.schedule(app, task)
            }
            if (spawned != null && spawned.reminderInstantUtcMillis != null) {
                TaskReminderScheduler.schedule(app, spawned)
            }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            TaskReminderScheduler.cancel(app, taskId)
            repository.deleteTask(taskId)
        }
    }

    fun linkTaskToNote(taskId: Long, noteId: Long?) {
        viewModelScope.launch {
            repository.linkTaskAndNote(taskId, noteId)
        }
    }

    fun saveNote(
        id: Long = 0,
        title: String,
        body: String,
        projectId: Long?,
        isPinned: Boolean = false,
        tags: String = "",
        onSaved: (Long) -> Unit = {}
    ) {
        if (title.isBlank() && body.isBlank()) return
        viewModelScope.launch {
            val savedId = repository.saveNote(id, title, body, projectId, isPinned, tags)
            onSaved(savedId)
        }
    }

    fun deleteNote(noteId: Long) {
        viewModelScope.launch {
            repository.deleteNote(noteId)
        }
    }

    fun saveProject(name: String, colorHex: String?) = saveProject(0, name, colorHex, "")

    fun saveProject(id: Long, name: String, colorHex: String?, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveProject(id, name, colorHex, description)
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
        }
    }

    /* -------- Interests & Simple Finance Manager -------- */

    fun addInterest(
        category: String,
        title: String,
        subtitle: String,
        status: String,
        rating: Int,
        metricMinutes: Int
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.saveInterestItem(
                category = category,
                title = title,
                subtitle = subtitle,
                status = status,
                rating = rating,
                metricMinutes = metricMinutes,
                dateIso = todayIso(),
                notes = ""
            )
        }
    }

    fun cycleInterestStatus(item: InterestItemEntity) {
        viewModelScope.launch { repository.cycleInterestStatus(item) }
    }

    fun updateInterestRating(item: InterestItemEntity, rating: Int) {
        viewModelScope.launch { repository.updateInterestRating(item, rating) }
    }

    fun deleteInterest(id: Long) {
        viewModelScope.launch { repository.deleteInterestItem(id) }
    }

    fun addFinanceTransaction(type: String, amountToman: Long, category: String, title: String) {
        if (amountToman <= 0L) return
        viewModelScope.launch {
            repository.addFinanceTransaction(type, amountToman, category, title, todayIso())
        }
    }

    fun deleteFinanceTransaction(id: Long) {
        viewModelScope.launch { repository.deleteFinanceTransaction(id) }
    }

    /* -------- Activity & Focus Session Management -------- */

    fun updateActivitySession(id: Long, activityName: String, accumulatedMs: Long) {
        viewModelScope.launch {
            repository.updateActivitySession(id, activityName, accumulatedMs)
        }
    }

    fun deleteActivitySession(id: Long) {
        viewModelScope.launch {
            repository.deleteActivitySession(id)
        }
    }

    fun recordFocusSession(activityName: String, durationMillis: Long) {
        viewModelScope.launch {
            repository.recordFocusSession(activityName, durationMillis)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        viewModelScope.launch {
            _searchResults.value = repository.searchAll(query)
        }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch { preferencesRepository.setLanguage(tag) }
    }

    fun setTheme(theme: ThemePreference) {
        viewModelScope.launch { preferencesRepository.setTheme(theme) }
    }

    fun setPinPodcast(pinned: Boolean) {
        viewModelScope.launch { preferencesRepository.setPinPodcast(pinned) }
    }

    fun setProUser(isPro: Boolean) {
        viewModelScope.launch { preferencesRepository.setProUser(isPro) }
    }

    /**
     * Activates a timed NOTO Pro plan after a verified Myket purchase or restore.
     * purchaseTimeMillis is the "purchaseTime" field from the signed purchase data.
     * The expiry is purchaseTime + plan duration. The later expiry is always kept.
     * Returns true if pro access is active after this call.
     */
    fun activateProPlan(sku: String, purchaseTimeMillis: Long): Boolean {
        val days = PRO_DURATION_DAYS[sku] ?: return false
        val expiresAt = purchaseTimeMillis + days * DAY_MS
        if (expiresAt <= System.currentTimeMillis()) return false

        val current = proPrefs.getLong(KEY_PRO_EXPIRES_AT, 0L)
        if (expiresAt > current) {
            proPrefs.edit().putLong(KEY_PRO_EXPIRES_AT, expiresAt).apply()
        }
        setProUser(true)
        return true
    }

    /** Returns the stored expiry time in millis, or 0 if no timed plan is recorded. */
    fun proExpiresAtMillis(): Long = proPrefs.getLong(KEY_PRO_EXPIRES_AT, 0L)

    /** Disables pro access if the stored timed subscription has expired. */
    fun checkProExpiry() {
        val expiresAt = proPrefs.getLong(KEY_PRO_EXPIRES_AT, 0L)
        if (expiresAt == 0L) return
        if (System.currentTimeMillis() >= expiresAt) {
            proPrefs.edit().remove(KEY_PRO_EXPIRES_AT).apply()
            setProUser(false)
        }
    }

    fun setMorningEnergy(level: EnergyLevel) {
        viewModelScope.launch { preferencesRepository.setMorningEnergy(level) }
    }

    fun setAfternoonEnergy(level: EnergyLevel) {
        viewModelScope.launch { preferencesRepository.setAfternoonEnergy(level) }
    }

    fun setNightEnergy(level: EnergyLevel) {
        viewModelScope.launch { preferencesRepository.setNightEnergy(level) }
    }

    fun updateUserProfile(
        fullName: String,
        roleTitle: String,
        city: String,
        bioMotto: String,
        avatarId: String,
        auraId: String
    ) {
        viewModelScope.launch {
            preferencesRepository.updateUserProfile(fullName, roleTitle, city, bioMotto, avatarId, auraId)
        }
    }

    suspend fun buildJsonBackup(): String = repository.exportJsonBackup()

    suspend fun buildMarkdownExport(): String = repository.exportMarkdown()

    fun inspectBackupJson(rawJson: String) {
        repository.previewBackup(rawJson)
            .onSuccess { _backupPreview.value = it }
            .onFailure { _statusMessage.value = it.message ?: "Invalid backup file" }
    }

    fun dismissBackupPreview() {
        _backupPreview.value = null
    }

    fun confirmRestoreBackup(replaceExisting: Boolean) {
        val preview = _backupPreview.value ?: return
        viewModelScope.launch {
            repository.applyBackup(preview, replaceExisting)
            _backupPreview.value = null
            val pending = repository.getPendingReminderTasks()
            pending.forEach { TaskReminderScheduler.schedule(app, it) }
            _statusMessage.value = "OK"
        }
    }

    fun fetchPodcastRss(feedUrl: String) {
        if (!onlineGateway.isOnlineFlavor || feedUrl.isBlank()) return
        viewModelScope.launch {
            onlineGateway.fetchPublicRssFeed(feedUrl)
                .onSuccess { feed ->
                    repository.saveFetchedPodcastFeed(
                        title = feed.title,
                        feedUrl = feedUrl.trim(),
                        description = feed.description,
                        episodes = feed.episodes
                    )
                }
                .onFailure { _statusMessage.value = it.message ?: "RSS error" }
        }
    }

    fun downloadEpisode(episode: PodcastEpisodeEntity) {
        if (!onlineGateway.isOnlineFlavor) return
        viewModelScope.launch {
            onlineGateway.downloadEpisodeAudio(app, episode.id, episode.audioUrl)
                .onSuccess { file ->
                    repository.markEpisodeDownloaded(episode.id, file.absolutePath, file.length())
                }
                .onFailure { _statusMessage.value = it.message ?: "Download error" }
        }
    }

    fun deleteDownloadedEpisode(episode: PodcastEpisodeEntity) {
        viewModelScope.launch {
            onlineGateway.deleteLocalEpisodeFile(episode.localFilePath)
            repository.markEpisodeDownloaded(episode.id, null, 0L)
        }
    }

    class Factory(
        private val app: Application,
        private val repository: NotoRepository,
        private val preferencesRepository: UserPreferencesRepository,
        private val onlineGateway: OnlineGateway
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return NotoViewModel(app, repository, preferencesRepository, onlineGateway) as T
        }
    }
}
