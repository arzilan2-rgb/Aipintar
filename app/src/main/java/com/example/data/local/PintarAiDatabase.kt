package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TutorMessageEntity::class,
        QuizAttemptEntity::class,
        TopicMasteryEntity::class,
        StudyActivityEntity::class,
        CustomSubjectEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PintarAiDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: PintarAiDatabase? = null

        fun getInstance(context: Context): PintarAiDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PintarAiDatabase::class.java,
                    "pintar_ai_database"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
