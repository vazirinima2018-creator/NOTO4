package com.nimavaziri.noto.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class ActivitySessionDao {
    @Query("SELECT * FROM activity_sessions WHERE status != 'ENDED' ORDER BY id DESC LIMIT 1")
    abstract suspend fun getUnfinishedSession(): ActivitySessionEntity?

    @Query("SELECT * FROM activity_sessions ORDER BY started_at_utc_millis DESC")
    abstract suspend fun getAllSessions(): List<ActivitySessionEntity>

    @Query("SELECT * FROM activity_sessions ORDER BY started_at_utc_millis DESC")
    abstract fun getAllSessionsFlow(): Flow<List<ActivitySessionEntity>>

    @Query("SELECT * FROM activity_sessions WHERE id = :id LIMIT 1")
    abstract suspend fun getSessionById(id: Long): ActivitySessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertSession(session: ActivitySessionEntity): Long

    @Update
    abstract suspend fun updateSession(session: ActivitySessionEntity)

    @Query("DELETE FROM activity_sessions WHERE id = :id")
    abstract suspend fun deleteSessionById(id: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertAllSessions(sessions: List<ActivitySessionEntity>)

    @Query("DELETE FROM activity_sessions")
    abstract suspend fun deleteAllSessions()

    @Transaction
    open suspend fun replaceAllSessions(sessions: List<ActivitySessionEntity>) {
        deleteAllSessions()
        if (sessions.isNotEmpty()) {
            insertAllSessions(sessions)
        }
    }
}
