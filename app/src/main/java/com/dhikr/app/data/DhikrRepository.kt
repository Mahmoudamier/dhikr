package com.dhikr.app.data

import android.content.Context
import androidx.room.withTransaction
import com.dhikr.app.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Single source of truth for the live counter and all saved sessions.
 *
 * Every mutation runs through one [Mutex] and one Room transaction, so counting from the app and
 * counting from a home-screen widget can never overwrite each other. The live counter is written
 * to disk on every tap, which keeps it intact across force-stops and device restarts.
 */
class DhikrRepository(
    private val context: Context,
    private val db: DhikrDatabase
) {
    private val dao = db.dhikrDao()
    private val mutex = Mutex()

    private val _active = MutableStateFlow(loadOrCreateActive())
    val active: StateFlow<ActiveSessionEntity> = _active.asStateFlow()

    val sessions: Flow<List<SessionEntity>> = dao.observeSessions()

    private fun loadOrCreateActive(): ActiveSessionEntity = runBlocking(Dispatchers.IO) {
        val existing = dao.getActive()
        if (existing != null) {
            existing
        } else {
            val now = System.currentTimeMillis()
            ActiveSessionEntity(
                id = 1,
                linkedSessionId = null,
                title = "",
                description = "",
                count = 0,
                target = AppSettings.DEFAULT.defaultTarget,
                startedAt = now,
                lastActivityAt = now
            ).also { dao.upsertActive(it) }
        }
    }

    /**
     * Adds exactly one to the live counter and durably stores it before returning.
     * If the counter is linked to a saved session, that session is updated in the same transaction.
     */
    suspend fun increment(): ActiveSessionEntity = mutex.withLock {
        val previous = _active.value
        val now = System.currentTimeMillis()
        val newCount = if (previous.count == Int.MAX_VALUE) Int.MAX_VALUE else previous.count + 1
        var next = previous.copy(count = newCount, lastActivityAt = now)

        db.withTransaction {
            next = syncLinkedSession(next)
            dao.upsertActive(next)
        }

        _active.value = next
        notifyWidgets(next)
        next
    }

    /** Totals shown by the «حصيلة الذكر» widget: every dhikr ever counted, and the sessions kept. */
    data class Totals(val totalCount: Long, val sessions: Int)

    /**
     * Lifetime totals without double counting: a linked session is the same data as the live
     * counter, so its count is already in the saved sum; an unlinked non-empty counter is counted
     * as one more session on top of the saved ones.
     */
    suspend fun totals(): Totals {
        val current = _active.value
        val savedSum = dao.totalSavedCount()
        val savedCount = dao.savedSessionCount()
        return if (current.linkedSessionId != null) {
            Totals(savedSum, savedCount)
        } else {
            Totals(savedSum + current.count, savedCount + if (current.count > 0) 1 else 0)
        }
    }

    /**
     * Undoes one tap: lowers the count by one and never goes below zero. Exposed by the large
     * widget's undo button so a stray tap does not force a full reset.
     */
    suspend fun decrement(): ActiveSessionEntity = mutex.withLock {
        val previous = _active.value
        if (previous.count <= 0) return@withLock previous
        val now = System.currentTimeMillis()
        var next = previous.copy(count = previous.count - 1, lastActivityAt = now)

        db.withTransaction {
            next = syncLinkedSession(next)
            dao.upsertActive(next)
        }

        _active.value = next
        notifyWidgets(next)
        next
    }

    /** Sets a manual target. Any link to an adhkar entry is released, since the goal is now custom. */
    suspend fun updateTarget(target: Int?): ActiveSessionEntity = mutex.withLock {
        val normalized = target?.coerceIn(1, DhikrLimits.MAX_TARGET)
        val previous = _active.value
        var next = previous.copy(target = normalized, dhikrId = null)

        db.withTransaction {
            next = syncLinkedSession(next)
            dao.upsertActive(next)
        }

        _active.value = next
        notifyWidgets(next)
        next
    }

    /**
     * Makes one of the adhkar the goal of the live counter.
     *
     * - A different dhikr than the current one starts a fresh counter (zero, new title, description
     *   and target). Unsaved progress on the previous counter is first written to history so no
     *   dhikr is ever lost.
     * - The same dhikr already on the counter only updates its target/name and keeps the count, so
     *   switching e.g. at-tahleel between 10 and 100 continues seamlessly.
     * - [target] is null for adhkar without a fixed number in the Sunnah: the counter then runs
     *   without a goal while still showing the dhikr and saving the session normally.
     */
    suspend fun applyDhikrGoal(
        dhikrId: String,
        title: String,
        description: String,
        target: Int?
    ): ActiveSessionEntity = mutex.withLock {
        val current = _active.value
        val now = System.currentTimeMillis()
        val cleanTitle = title.trim().take(DhikrLimits.MAX_TITLE)
        val cleanDescription = description.trim().take(DhikrLimits.MAX_DESCRIPTION)
        val cleanTarget = target?.coerceIn(1, DhikrLimits.MAX_TARGET)
        var next: ActiveSessionEntity = current

        db.withTransaction {
            if (current.dhikrId == dhikrId) {
                next = current.copy(
                    title = cleanTitle,
                    description = cleanDescription,
                    target = cleanTarget
                )
                next = syncLinkedSession(next)
                dao.upsertActive(next)
            } else {
                if (current.count > 0 && current.linkedSessionId == null) {
                    dao.insertSession(current.toSavedSession(savedAt = now))
                }
                next = ActiveSessionEntity(
                    id = 1,
                    linkedSessionId = null,
                    dhikrId = dhikrId,
                    title = cleanTitle,
                    description = cleanDescription,
                    count = 0,
                    target = cleanTarget,
                    startedAt = now,
                    lastActivityAt = now
                )
                dao.upsertActive(next)
            }
        }

        _active.value = next
        notifyWidgets(next)
        next
    }

    suspend fun updateTitleAndDescription(title: String, description: String): ActiveSessionEntity = mutex.withLock {
        val previous = _active.value
        var next = previous.copy(
            title = title.trim().take(DhikrLimits.MAX_TITLE),
            description = description.trim().take(DhikrLimits.MAX_DESCRIPTION)
        )

        db.withTransaction {
            next = syncLinkedSession(next)
            dao.upsertActive(next)
        }

        _active.value = next
        notifyWidgets(next)
        next
    }

    /**
     * Saves the live counter in history.
     *
     * @param asNew when true, always inserts a new history record. When false and the live counter
     * is already linked to a saved session, that same record is updated instead of creating a copy.
     * @return the id of the saved session, or 0 if there was nothing to save.
     */
    suspend fun saveSession(title: String, description: String, asNew: Boolean): Long = mutex.withLock {
        val current = _active.value
        if (current.count <= 0) return@withLock 0L

        val cleanTitle = title.trim().take(DhikrLimits.MAX_TITLE)
        val cleanDescription = description.trim().take(DhikrLimits.MAX_DESCRIPTION)
        val now = System.currentTimeMillis()

        var savedId = 0L
        var next = current
        db.withTransaction {
            val linked = current.linkedSessionId
            val existing = if (!asNew && linked != null) dao.getSession(linked) else null
            savedId = if (existing != null) {
                dao.updateSession(
                    existing.copy(
                        title = cleanTitle,
                        description = cleanDescription,
                        count = current.count,
                        target = current.target,
                        isCompleted = current.goalReached(),
                        startedAt = current.startedAt,
                        lastActivityAt = now,
                        savedAt = now
                    )
                )
                existing.id
            } else {
                dao.insertSession(
                    SessionEntity(
                        title = cleanTitle,
                        description = cleanDescription,
                        count = current.count,
                        target = current.target,
                        isCompleted = current.goalReached(),
                        startedAt = current.startedAt,
                        lastActivityAt = now,
                        savedAt = now
                    )
                )
            }
            next = current.copy(
                title = cleanTitle,
                description = cleanDescription,
                linkedSessionId = savedId,
                lastActivityAt = now
            )
            dao.upsertActive(next)
        }

        _active.value = next
        notifyWidgets(next)
        savedId
    }

    /** Edits only the title/description of one saved session. The live counter follows if it is linked. */
    suspend fun updateSessionDetails(id: Long, title: String, description: String): Boolean = mutex.withLock {
        val cleanTitle = title.trim().take(DhikrLimits.MAX_TITLE)
        val cleanDescription = description.trim().take(DhikrLimits.MAX_DESCRIPTION)
        var updated = false
        var activeNext: ActiveSessionEntity? = null

        db.withTransaction {
            val existing = dao.getSession(id)
            if (existing != null) {
                updated = true
                dao.updateSession(existing.copy(title = cleanTitle, description = cleanDescription))
                val current = _active.value
                if (current.linkedSessionId == id) {
                    val changed = if (current.title == cleanTitle && current.description == cleanDescription) {
                        current
                    } else {
                        current.copy(title = cleanTitle, description = cleanDescription)
                    }
                    activeNext = changed
                    dao.upsertActive(changed)
                }
            }
        }

        activeNext?.let { changed ->
            _active.value = changed
            notifyWidgets(changed)
        }
        updated
    }

    /**
     * Deletes a saved session. If the live counter is linked to it, the link is removed but the
     * current counter value stays on the main screen so the user loses nothing.
     */
    suspend fun deleteSession(id: Long): Boolean = mutex.withLock {
        var deleted = false
        val current = _active.value
        var detach = false
        var activeNext: ActiveSessionEntity? = null

        db.withTransaction {
            if (dao.getSession(id) != null) {
                deleted = true
                dao.deleteSession(id)
                if (current.linkedSessionId == id) {
                    detach = true
                    val changed = current.copy(linkedSessionId = null)
                    activeNext = changed
                    dao.upsertActive(changed)
                }
            }
        }

        if (detach) {
            activeNext?.let {
                _active.value = it
                notifyWidgets(it)
            }
        }
        deleted
    }

    /**
     * Deletes every saved session in one transaction.
     *
     * If the live counter is linked to one of them, the link is removed but the current counter
     * value stays on the main screen so the user loses nothing.
     *
     * @return the number of deleted sessions.
     */
    suspend fun clearHistory(): Int = mutex.withLock {
        var removed = 0
        val current = _active.value
        var activeNext: ActiveSessionEntity? = null

        db.withTransaction {
            removed = dao.deleteAllSessions()
            if (current.linkedSessionId != null) {
                val changed = current.copy(linkedSessionId = null)
                activeNext = changed
                dao.upsertActive(changed)
            }
        }

        activeNext?.let {
            _active.value = it
            notifyWidgets(it)
        }
        removed
    }

    /**
     * Resets the live counter to zero and starts a fresh timing window.
     * A linked saved session is detached and kept unchanged in history; title, description and
     * target remain on the counter for convenience.
     */
    suspend fun resetCounter(): ActiveSessionEntity = mutex.withLock {
        val previous = _active.value
        val now = System.currentTimeMillis()
        val next = previous.copy(
            linkedSessionId = null,
            count = 0,
            startedAt = now,
            lastActivityAt = now
        )
        db.withTransaction { dao.upsertActive(next) }

        _active.value = next
        notifyWidgets(next)
        next
    }

    /**
     * Starts a completely new dhikr (zero count, empty title and description, default target).
     * Any unsaved progress on the previous counter is first written to history so nothing is lost.
     */
    suspend fun startNewSession(defaultTarget: Int?): ActiveSessionEntity = mutex.withLock {
        val current = _active.value
        val now = System.currentTimeMillis()
        val next = ActiveSessionEntity(
            id = 1,
            linkedSessionId = null,
            title = "",
            description = "",
            count = 0,
            target = defaultTarget?.takeIf { it > 0 }?.coerceAtMost(DhikrLimits.MAX_TARGET),
            startedAt = now,
            lastActivityAt = now
        )

        db.withTransaction {
            if (current.count > 0 && current.linkedSessionId == null) {
                dao.insertSession(current.toSavedSession(savedAt = now))
            }
            dao.upsertActive(next)
        }

        _active.value = next
        notifyWidgets(next)
        next
    }

    /**
     * Restores a saved session into the live counter, keeping its count, title, description,
     * target and original start time. The session's lastActivityAt is refreshed.
     *
     * If the current counter has unsaved progress, it is stored in history first so the user never
     * loses a single dhikr.
     */
    suspend fun continueSession(id: Long): Boolean = mutex.withLock {
        val current = _active.value
        val now = System.currentTimeMillis()
        var found = false
        var next: ActiveSessionEntity? = null

        db.withTransaction {
            val session = dao.getSession(id)
            if (session != null) {
                found = true
                if (current.linkedSessionId != id && current.count > 0 && current.linkedSessionId == null) {
                    dao.insertSession(current.toSavedSession(savedAt = now))
                }
                val refreshed = session.copy(
                    isCompleted = session.goalReached(),
                    lastActivityAt = now
                )
                dao.updateSession(refreshed)
                next = ActiveSessionEntity(
                    id = 1,
                    linkedSessionId = refreshed.id,
                    title = refreshed.title,
                    description = refreshed.description,
                    count = refreshed.count,
                    target = refreshed.target,
                    startedAt = refreshed.startedAt,
                    lastActivityAt = now
                )
                dao.upsertActive(next!!)
            }
        }

        next?.let {
            _active.value = it
            notifyWidgets(it)
        }
        found
    }

    /**
     * Keeps the saved session linked to [active] fully in sync inside the caller's transaction.
     * Returns a possibly updated active row (link removed if the saved row no longer exists).
     */
    private suspend fun syncLinkedSession(active: ActiveSessionEntity): ActiveSessionEntity {
        val id = active.linkedSessionId ?: return active
        val existing = dao.getSession(id) ?: return active.copy(linkedSessionId = null)
        dao.updateSession(
            existing.copy(
                title = active.title,
                description = active.description,
                count = active.count,
                target = active.target,
                isCompleted = active.goalReached(),
                startedAt = active.startedAt,
                lastActivityAt = active.lastActivityAt
            )
        )
        return active
    }

    private fun ActiveSessionEntity.toSavedSession(savedAt: Long): SessionEntity = SessionEntity(
        title = title,
        description = description,
        count = count,
        target = target,
        isCompleted = goalReached(),
        startedAt = startedAt,
        lastActivityAt = lastActivityAt,
        savedAt = savedAt
    )

    private fun notifyWidgets(active: ActiveSessionEntity) {
        // Fire-and-forget: widgets reload the live counter, lifetime totals and the date in a
        // background coroutine, so a launcher hiccup can never delay or break a committed tap.
        WidgetUpdater.refresh(context)
    }

    /** Reads the latest saved values synchronously from disk. Used only for diagnostics/tests. */
    suspend fun currentActiveFromDisk(): ActiveSessionEntity? = dao.getActive()
}
