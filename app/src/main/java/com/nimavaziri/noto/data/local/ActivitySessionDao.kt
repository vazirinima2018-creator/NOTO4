package com.nimavaziri.noto.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface ActivitySessionDao {

    @Query("SELECT * FROM activity_sessions WHERE status != 'ENDED' ORDER BY id DESC LIMIT 1")
    suspend fun getUnfinishedSession(): ActivitySessionEntity?

    @Query("SELECT * FROM activity_sessions ORDER BY started_at_utc_millis DESC")
    suspend fun getAllSessions(): List<ActivitySessionEntity>

    @Insert
    suspend fun insertSession(session: ActivitySessionEntity): Long

    @Update
    suspend fun updateSession(session: ActivitySessionEntity)
}
