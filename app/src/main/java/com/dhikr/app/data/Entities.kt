package com.dhikr.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A saved dhikr session shown in the history screen. */
@Entity(
    tableName = "sessions",
    indices = [Index(value = ["lastActivityAt"])]
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String = "",
    val description: String = "",
    val count: Int = 0,
    val target: Int? = null,
    val isCompleted: Boolean = false,
    val startedAt: Long = 0L,
    val lastActivityAt: Long = 0L,
    val savedAt: Long = 0L
)

fun SessionEntity.hasGoal(): Boolean = target != null && target > 0

fun SessionEntity.goalReached(): Boolean = target != null && target > 0 && count >= target

/**
 * The single live counter. It is persisted after every single tap so the user never loses progress,
 * even if the app is force-stopped or the phone restarts.
 *
 * [linkedSessionId] is non-null while this counter is the live continuation of a saved session.
 * In that case every tap updates the saved session too.
 *
 * [dhikrId] is non-null while the counter is counting one of the adhkar from [AdhkarCatalog]
 * (e.g. "morning:5"); the home screen then shows the dhikr text with its own goal.
 */
@Entity(tableName = "active_session")
data class ActiveSessionEntity(
    @PrimaryKey val id: Int = 1,
    val linkedSessionId: Long? = null,
    val dhikrId: String? = null,
    val title: String = "",
    val description: String = "",
    val count: Int = 0,
    val target: Int? = 33,
    val startedAt: Long = 0L,
    val lastActivityAt: Long = 0L
)

fun ActiveSessionEntity.hasTarget(): Boolean = target != null && target > 0

fun ActiveSessionEntity.goalReached(): Boolean = target != null && target > 0 && count >= target

fun ActiveSessionEntity.progressFraction(): Float {
    val goal = target ?: return 0f
    if (goal <= 0) return 0f
    return (count.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
}
