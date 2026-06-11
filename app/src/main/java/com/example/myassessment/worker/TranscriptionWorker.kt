package com.example.myassessment.worker

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import com.example.myassessment.data.local.AppDatabase
import com.example.myassessment.data.local.SegmentEntity
import com.example.myassessment.data.model.TranscriptionStatus
import com.example.myassessment.util.AudioDecoder
import com.example.myassessment.util.ModelLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.vosk.Recognizer
import java.io.File
import java.io.FileInputStream

class TranscriptionWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val transcriptionId = inputData.getLong("transcription_id", -1L)
        if (transcriptionId == -1L) return@withContext Result.failure()

        val database = AppDatabase.getDatabase(applicationContext)
        val dao = database.transcriptionDao()

        val transcription = dao.getTranscriptionById(transcriptionId) ?: return@withContext Result.failure()

        try {
            dao.updateTranscription(transcription.copy(status = TranscriptionStatus.PROCESSING))

            val model = ModelLoader.loadModel(applicationContext)
            // Vosk standard: 16kHz, mono, 16-bit signed PCM
            val sampleRate = 16000.0f
            val recognizer = Recognizer(model, sampleRate)
            recognizer.setWords(true)

            val uri = Uri.parse(transcription.audioPath)
            
            // Decode any audio format (MP3, M4A, etc.) to raw PCM
            Log.d("TranscriptionWorker", "Decoding audio: $uri")
            val pcmFile = AudioDecoder.decodeToPcm(applicationContext, uri) 
                ?: return@withContext Result.failure()

            val segments = mutableListOf<SegmentEntity>()
            val buffer = ByteArray(4096)
            var nbytes: Int

            FileInputStream(pcmFile).use { input ->
                while (input.read(buffer).also { nbytes = it } >= 0) {
                    if (recognizer.acceptWaveForm(buffer, nbytes)) {
                        val result = recognizer.getResult()
                        parseAndAddSegments(result, segments, transcriptionId)
                    }
                }
            }
            
            val finalResult = recognizer.getFinalResult()
            parseAndAddSegments(finalResult, segments, transcriptionId)

            // Cleanup temp PCM file
            pcmFile.delete()

            dao.insertSegments(segments)
            dao.updateTranscription(transcription.copy(status = TranscriptionStatus.COMPLETED))
            Result.success()
        } catch (e: Exception) {
            Log.e("TranscriptionWorker", "On-device transcription failed", e)
            dao.updateTranscription(transcription.copy(status = TranscriptionStatus.FAILED))
            Result.failure()
        }
    }

    private fun parseAndAddSegments(jsonResult: String, segments: MutableList<SegmentEntity>, transcriptionId: Long) {
        try {
            Log.d("TranscriptionWorker", "Vosk JSON: $jsonResult")
            val json = JSONObject(jsonResult)
            
            // Handle both "result" (detailed segments) and "text" (overall text)
            if (json.has("result")) {
                val results = json.getJSONArray("result")
                if (results.length() > 0) {
                    val start = results.getJSONObject(0).getDouble("start")
                    val end = results.getJSONObject(results.length() - 1).getDouble("end")
                    val text = json.optString("text", "")
                    
                    if (text.isNotBlank()) {
                        segments.add(
                            SegmentEntity(
                                transcriptionId = transcriptionId,
                                startTime = start,
                                endTime = end,
                                text = text
                            )
                        )
                    }
                }
            } else if (json.has("text")) {
                val text = json.getString("text")
                if (text.isNotBlank() && segments.none { it.text == text }) {
                    // Fallback for cases where "result" array is missing but "text" is present
                    segments.add(
                        SegmentEntity(
                            transcriptionId = transcriptionId,
                            startTime = 0.0,
                            endTime = 0.0, // Indeterminate for simple text results
                            text = text
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("TranscriptionWorker", "Error parsing Vosk result", e)
        }
    }
}
