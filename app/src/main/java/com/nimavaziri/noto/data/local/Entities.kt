package com.nimavaziri.noto.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val colorHex: String? = null,
    @ColumnInfo(name = "description", defaultValue = "''")
    val description: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "notes",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("project_id"), Index("updated_at")]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "rowid")
    val id: Long = 0,
    val title: String,
    val body: String,
    @ColumnInfo(name = "normalized_search")
    val normalizedSearch: String,
    @ColumnInfo(name = "project_id")
    val projectId: Long? = null,
    @ColumnInfo(name = "is_pinned", defaultValue = "0")
    val isPinned: Boolean = false,
    @ColumnInfo(name = "tags", defaultValue = "''")
    val tags: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)

@Fts4(contentEntity = NoteEntity::class)
@Entity(tableName = "notes_fts")
data class NoteFtsEntity(
    val title: String,
    val body: String,
    @ColumnInfo(name = "normalized_search")
    val normalizedSearch: String
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["rowid"],
            childColumns = ["related_note_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("due_date_iso"),
        Index("project_id"),
        Index("related_note_id"),
        Index("is_completed")
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "rowid")
    val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "details", defaultValue = "''")
    val details: String = "",
    @ColumnInfo(name = "priority", defaultValue = "'MEDIUM'")
    val priority: String = "MEDIUM",
    @ColumnInfo(name = "difficulty", defaultValue = "'MEDIUM'")
    val difficulty: String = "MEDIUM",
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    @ColumnInfo(name = "due_date_iso")
    val dueDateIso: String? = null,
    @ColumnInfo(name = "due_instant_utc_millis")
    val dueInstantUtcMillis: Long? = null,
    @ColumnInfo(name = "time_zone_id")
    val timeZoneId: String? = null,
    @ColumnInfo(name = "reminder_instant_utc_millis")
    val reminderInstantUtcMillis: Long? = null,
    @ColumnInfo(name = "reminder_local_hour")
    val reminderLocalHour: Int? = null,
    @ColumnInfo(name = "reminder_local_minute")
    val reminderLocalMinute: Int? = null,
    @ColumnInfo(name = "request_exact_alarm")
    val requestExactAlarm: Boolean = true,
    @ColumnInfo(name = "recurrence_rule")
    val recurrenceRule: String? = null,
    @ColumnInfo(name = "project_id")
    val projectId: Long? = null,
    @ColumnInfo(name = "related_note_id")
    val relatedNoteId: Long? = null,
    @ColumnInfo(name = "normalized_title")
    val normalizedTitle: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)

@Fts4(contentEntity = TaskEntity::class)
@Entity(tableName = "tasks_fts")
data class TaskFtsEntity(
    val title: String,
    @ColumnInfo(name = "normalized_title")
    val normalizedTitle: String
)

/**
 * 100% Offline User Interests stored locally in Room/SQLite:
 * Categories: MOVIE_SERIES, SPORTS, READING, GAMING
 */
@Entity(
    tableName = "interest_items",
    indices = [Index("category"), Index("updated_at")]
)
data class InterestItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String, // MOVIE_SERIES | SPORTS | READING | GAMING
    val title: String,
    val subtitle: String = "",
    val status: String = "PLANNED", // PLANNED | ACTIVE | DONE
    val rating: Int = 0, // 0..5 stars
    @ColumnInfo(name = "metric_minutes")
    val metricMinutes: Int = 0,
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    val notes: String = "",
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)

/**
 * Simple 100% Offline Financial Manager (دخل و خرج) stored locally in Room/SQLite.
 */
@Entity(
    tableName = "finance_transactions",
    indices = [Index("type"), Index("date_iso")]
)
data class FinanceTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String, // INCOME | EXPENSE
    @ColumnInfo(name = "amount_toman")
    val amountToman: Long,
    val category: String,
    val title: String,
    @ColumnInfo(name = "date_iso")
    val dateIso: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)

/** Optional offline-cached podcast feed metadata (never required for core tasks/notes). */
@Entity(tableName = "podcast_feeds")
data class PodcastFeedEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val feedUrl: String,
    val description: String = "",
    val lastFetchedAt: Long
)

@Entity(
    tableName = "podcast_episodes",
    foreignKeys = [
        ForeignKey(
            entity = PodcastFeedEntity::class,
            parentColumns = ["id"],
            childColumns = ["feed_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("feed_id")]
)
data class PodcastEpisodeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "feed_id")
    val feedId: Long,
    val title: String,
    val audioUrl: String,
    val publishedText: String = "",
    val localFilePath: String? = null,
    val localBytes: Long = 0L
)
