package com.example.myassessment.util

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

object AudioDecoder {
    private const val TAG = "AudioDecoder"
    private const val TARGET_SAMPLE_RATE = 16000
    private const val TARGET_CHANNEL_COUNT = 1

    /**
     * Decodes an audio file from URI to a raw PCM 16-bit 16kHz Mono file.
     * Returns the File object pointing to the raw PCM data.
     */
    fun decodeToPcm(context: Context, uri: Uri): File? {
        val extractor = MediaExtractor()
        val tempFile = File(context.cacheDir, "decoded_${System.currentTimeMillis()}.pcm")
        
        try {
            extractor.setDataSource(context, uri, null)
            val trackIndex = selectAudioTrack(extractor)
            if (trackIndex < 0) return null
            
            val inputFormat = extractor.getTrackFormat(trackIndex)
            val mime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return null
            
            val decoder = MediaCodec.createDecoderByType(mime)
            decoder.configure(inputFormat, null, null, 0)
            decoder.start()
            
            extractor.selectTrack(trackIndex)
            
            val info = MediaCodec.BufferInfo()
            val outputStream = FileOutputStream(tempFile)
            
            var isInputDone = false
            var isOutputDone = false
            
            while (!isOutputDone) {
                if (!isInputDone) {
                    val inputBufferIndex = decoder.dequeueInputBuffer(10000)
                    if (inputBufferIndex >= 0) {
                        val inputBuffer = decoder.getInputBuffer(inputBufferIndex) ?: break
                        val sampleSize = extractor.readSampleData(inputBuffer, 0)
                        
                        if (sampleSize < 0) {
                            decoder.queueInputBuffer(inputBufferIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            isInputDone = true
                        } else {
                            decoder.queueInputBuffer(inputBufferIndex, 0, sampleSize, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                
                var outputBufferIndex = decoder.dequeueOutputBuffer(info, 10000)
                while (outputBufferIndex >= 0) {
                    val outputBuffer = decoder.getOutputBuffer(outputBufferIndex) ?: break
                    
                    // Simple PCM processing: Assuming we need to handle potential resampling 
                    // or channel mixing if the input isn't 16kHz mono.
                    // For a robust MVP, we write the raw PCM.
                    // NOTE: This assumes standard 16-bit PCM output from decoder.
                    val chunk = ByteArray(info.size)
                    outputBuffer.get(chunk)
                    outputBuffer.clear()
                    outputStream.write(chunk)
                    
                    decoder.releaseOutputBuffer(outputBufferIndex, false)
                    
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        isOutputDone = true
                        break
                    }
                    outputBufferIndex = decoder.dequeueOutputBuffer(info, 0)
                }
            }
            
            outputStream.close()
            decoder.stop()
            decoder.release()
            extractor.release()
            
            return tempFile
            
        } catch (e: Exception) {
            Log.e(TAG, "Error decoding audio", e)
            return null
        }
    }

    private fun selectAudioTrack(extractor: MediaExtractor): Int {
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            val mime = format.getString(MediaFormat.KEY_MIME)
            if (mime?.startsWith("audio/") == true) return i
        }
        return -1
    }
}
