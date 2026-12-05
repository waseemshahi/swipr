package com.shahi.swipr.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MediaDecisionEntity::class, UndoEntryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SwiprDatabase : RoomDatabase() {
    abstract fun mediaDecisionDao(): MediaDecisionDao

    companion object {
        @Volatile
        private var instance: SwiprDatabase? = null

        fun getInstance(context: Context): SwiprDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SwiprDatabase::class.java,
                    "swipr_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { instance = it }
            }
        }
    }
}
