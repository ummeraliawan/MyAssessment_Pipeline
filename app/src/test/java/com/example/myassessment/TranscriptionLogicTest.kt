package com.example.myassessment

import com.example.myassessment.data.model.TranscriptionStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class TranscriptionLogicTest {

    @Test
    fun testTranscriptionStatusEnum() {
        assertEquals("PENDING", TranscriptionStatus.PENDING.name)
        assertEquals("PROCESSING", TranscriptionStatus.PROCESSING.name)
        assertEquals("COMPLETED", TranscriptionStatus.COMPLETED.name)
        assertEquals("FAILED", TranscriptionStatus.FAILED.name)
    }

    @Test
    fun testTimeFormattingLogic() {
        val seconds = 125.0
        val mins = (seconds / 60).toInt()
        val secs = (seconds % 60).toInt()
        val formatted = "%02d:%02d".format(mins, secs)
        assertEquals("02:05", formatted)
    }
}
