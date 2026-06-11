package com.example.myassessment.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.myassessment.data.local.AppDatabase
import com.example.myassessment.data.local.TranscriptionEntity
import com.example.myassessment.data.model.TranscriptionStatus
import com.example.myassessment.worker.TranscriptionWorker
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TranscriptionViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getDatabase(application)
    private val dao = database.transcriptionDao()
    private val workManager = WorkManager.getInstance(application)

    val transcriptions: StateFlow<List<TranscriptionEntity>> = dao.getAllTranscriptions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun getSegments(transcriptionId: Long) = dao.getSegmentsForTranscription(transcriptionId)

    fun startTranscription(uri: Uri, fileName: String) {
        viewModelScope.launch {
            val transcription = TranscriptionEntity(
                title = fileName,
                date = System.currentTimeMillis(),
                duration = 0, // Placeholder
                audioPath = uri.toString(),
                status = TranscriptionStatus.PENDING
            )
            val id = dao.insertTranscription(transcription)

            val workRequest = OneTimeWorkRequestBuilder<TranscriptionWorker>()
                .setInputData(Data.Builder().putLong("transcription_id", id).build())
                .build()

            workManager.enqueue(workRequest)
        }
    }

    fun deleteTranscription(transcription: TranscriptionEntity) {
        viewModelScope.launch {
            dao.deleteTranscription(transcription)
        }
    }
}
