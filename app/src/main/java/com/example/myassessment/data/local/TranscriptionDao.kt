package com.example.myassessment.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptionDao {
    @Query("SELECT * FROM transcriptions ORDER BY date DESC")
    fun getAllTranscriptions(): Flow<List<TranscriptionEntity>>

    @Query("SELECT * FROM transcriptions WHERE id = :id")
    suspend fun getTranscriptionById(id: Long): TranscriptionEntity?

    @Query("SELECT * FROM segments WHERE transcriptionId = :transcriptionId ORDER BY startTime ASC")
    fun getSegmentsForTranscription(transcriptionId: Long): Flow<List<SegmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranscription(transcription: TranscriptionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSegments(segments: List<SegmentEntity>)

    @Update
    suspend fun updateTranscription(transcription: TranscriptionEntity)

    @Delete
    suspend fun deleteTranscription(transcription: TranscriptionEntity)

    @Transaction
    suspend fun insertTranscriptionWithSegments(transcription: TranscriptionEntity, segments: List<SegmentEntity>) {
        val id = insertTranscription(transcription)
        val segmentsWithId = segments.map { it.copy(transcriptionId = id) }
        insertSegments(segmentsWithId)
    }
}
