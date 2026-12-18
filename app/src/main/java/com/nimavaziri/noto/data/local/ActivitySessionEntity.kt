package com.nimavaziri.noto.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "activity_sessions")
data class ActivitySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(name = "activity_name")
    val activityName: String,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "started_at_utc_millis")
    val startedAtUtcMillis: Long,
    @ColumnInfo(name = "last_resumed_at_utc_millis")
    val lastResumedAtUtcMillis: Long,
    @ColumnInfo(name = "accumulated_ms")
    val accumulatedMs: Long,
    @ColumnInfo(name = "ended_at_utc_millis")
    val endedAtUtcMillis: Long?,
    @ColumnInfo(name = "time_zone_id")
    val timeZoneId: String
)
