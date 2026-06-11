package com.example.myassessment.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.myassessment.data.model.TranscriptionStatus

class Converters {
    @TypeConverter
    fun fromTranscriptionStatus(value: TranscriptionStatus): String {
        return value.name
    }

    @TypeConverter
    fun toTranscriptionStatus(value: String): TranscriptionStatus {
        return TranscriptionStatus.valueOf(value)
    }
}

@Database(entities = [TranscriptionEntity::class, SegmentEntity::class], version = 1, exportSchema = false)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transcriptionDao(): TranscriptionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "transcription_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
