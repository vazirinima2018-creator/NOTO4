package com.nimavaziri.noto.data.repository

import com.nimavaziri.noto.data.local.ActivitySessionDao
import com.nimavaziri.noto.data.local.ActivitySessionEntity
import java.util.TimeZone

class ActivitySessionRepository(private val dao: ActivitySessionDao) {

    companion object {
        const val STATUS_RUNNING = "RUNNING"
        const val STATUS_PAUSED = "PAUSED"
        const val STATUS_ENDED = "ENDED"
    }

    /** The session that is running or paused, or null if there is none. */
    suspend fun getOpenSession(): ActivitySessionEntity? = dao.getUnfinishedSession()

    /** Creates one new RUNNING row. Times are UTC milliseconds from the phone clock. */
    suspend fun startSession(activityName: String, nowUtcMillis: Long): ActivitySessionEntity {
        val session = ActivitySessionEntity(
            activityName = activityName.trim(),
            status = STATUS_RUNNING,
            startedAtUtcMillis = nowUtcMillis,
            lastResumedAtUtcMillis = nowUtcMillis,
            accumulatedMs = 0L,
            endedAtUtcMillis = null,
            timeZoneId = TimeZone.getDefault().id
        )
        val newId = dao.insertSession(session)
        return session.copy(id = newId)
    }

    /** Stops the timer. The same row is updated, so no duplicate is created. */
    suspend fun pauseSession(session: ActivitySessionEntity, nowUtcMillis: Long): ActivitySessionEntity {
        val updated = session.copy(
            status = STATUS_PAUSED,
            accumulatedMs = elapsedMs(session, nowUtcMillis),
            lastResumedAtUtcMillis = nowUtcMillis
        )
        dao.updateSession(updated)
        return updated
    }

    /** Continues the timer from the saved total. */
    suspend fun resumeSession(session: ActivitySessionEntity, nowUtcMillis: Long): ActivitySessionEntity {
        val updated = session.copy(
            status = STATUS_RUNNING,
            lastResumedAtUtcMillis = nowUtcMillis
        )
        dao.updateSession(updated)
        return updated
    }

    /** Ends the session and saves the final total and end time. */
    suspend fun endSession(session: ActivitySessionEntity, nowUtcMillis: Long): ActivitySessionEntity {
        val updated = session.copy(
            status = STATUS_ENDED,
            accumulatedMs = elapsedMs(session, nowUtcMillis),
            lastResumedAtUtcMillis = nowUtcMillis,
            endedAtUtcMillis = nowUtcMillis
        )
        dao.updateSession(updated)
        return updated
    }

    /**
     * Total active time in milliseconds.
     * While RUNNING: saved total + (now - time of last resume).
     * If the clock moved backwards, the running part is treated as 0 instead of going negative.
     */
    fun elapsedMs(session: ActivitySessionEntity, nowUtcMillis: Long): Long {
        return if (session.status == STATUS_RUNNING) {
            session.accumulatedMs + (nowUtcMillis - session.lastResumedAtUtcMillis).coerceAtLeast(0L)
        } else {
            session.accumulatedMs
        }
    }
}
