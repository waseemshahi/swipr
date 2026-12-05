package com.shahi.swipr.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.shahi.swipr.domain.model.MediaDecision
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaDecisionDao {

    @Query("SELECT * FROM media_decisions")
    fun observeAllDecisions(): Flow<List<MediaDecisionEntity>>

    @Query("SELECT * FROM media_decisions")
    suspend fun getAllDecisions(): List<MediaDecisionEntity>

    @Query("SELECT * FROM media_decisions WHERE decision = :decision ORDER BY decisionTimestamp DESC")
    fun observeByDecision(decision: String): Flow<List<MediaDecisionEntity>>

    @Query("SELECT * FROM media_decisions WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getById(mediaId: Long): MediaDecisionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDecision(entity: MediaDecisionEntity)

    @Query("DELETE FROM media_decisions WHERE mediaId = :mediaId")
    suspend fun deleteDecisionById(mediaId: Long)

    @Query("DELETE FROM media_decisions WHERE mediaId IN (:mediaIds)")
    suspend fun deleteDecisionsByIds(mediaIds: List<Long>)

    @Query("DELETE FROM media_decisions")
    suspend fun clearAllDecisions()

    @Insert
    suspend fun insertUndo(entry: UndoEntryEntity)

    @Query("SELECT * FROM undo_history ORDER BY id DESC LIMIT 1")
    suspend fun getLatestUndo(): UndoEntryEntity?

    @Query("SELECT COUNT(*) FROM undo_history")
    fun observeUndoCount(): Flow<Int>

    @Query("DELETE FROM undo_history WHERE id = :id")
    suspend fun deleteUndoById(id: Long)

    @Query("DELETE FROM undo_history WHERE mediaId IN (:mediaIds)")
    suspend fun deleteUndoForMediaIds(mediaIds: List<Long>)

    @Query("DELETE FROM undo_history")
    suspend fun clearUndoHistory()

    @Transaction
    suspend fun recordDecisionWithUndo(
        entity: MediaDecisionEntity,
        previousDecision: MediaDecision
    ) {
        upsertDecision(entity)
        insertUndo(
            UndoEntryEntity(
                mediaId = entity.mediaId,
                previousDecision = previousDecision.name,
                newDecision = entity.decision,
                timestamp = entity.decisionTimestamp
            )
        )
    }

    @Transaction
    suspend fun restoreFromPendingDelete(mediaIds: List<Long>) {
        if (mediaIds.isEmpty()) return
        deleteDecisionsByIds(mediaIds)
        deleteUndoForMediaIds(mediaIds)
    }

    @Transaction
    suspend fun resetMediaIds(mediaIds: List<Long>) {
        if (mediaIds.isEmpty()) return
        mediaIds.chunked(500).forEach { chunk ->
            deleteDecisionsByIds(chunk)
            deleteUndoForMediaIds(chunk)
        }
    }

    @Transaction
    suspend fun resetAll() {
        clearAllDecisions()
        clearUndoHistory()
    }
}
