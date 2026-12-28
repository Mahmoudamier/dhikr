package com.dhikr.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DhikrDao {

    @Query("SELECT * FROM active_session WHERE id = 1")
    suspend fun getActive(): ActiveSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActive(active: ActiveSessionEntity)

    @Query("SELECT * FROM sessions ORDER BY lastActivityAt DESC, id DESC")
    fun observeSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM sessions WHERE id = :id")
    suspend fun getSession(id: Long): SessionEntity?

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Update
    suspend fun updateSession(session: SessionEntity)

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    /** Removes every saved session and returns how many rows were deleted. */
    @Query("DELETE FROM sessions")
    suspend fun deleteAllSessions(): Int

    /** Sum of the counts of every saved session (used by the home-screen stats widget). */
    @Query("SELECT COALESCE(SUM(count), 0) FROM sessions")
    suspend fun totalSavedCount(): Long

    /** Number of saved sessions in history. */
    @Query("SELECT COUNT(*) FROM sessions")
    suspend fun savedSessionCount(): Int
}
