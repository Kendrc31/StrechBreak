package com.example.strechbreak.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.strechbreak.data.local.dao.CardioDao
import com.example.strechbreak.data.local.dao.StrengthDao
import com.example.strechbreak.data.local.dao.StretchDao
import com.example.strechbreak.data.local.entity.CardioActivityEntity
import com.example.strechbreak.data.local.entity.StrengthExerciseEntity
import com.example.strechbreak.data.local.entity.StrengthWorkoutEntity
import com.example.strechbreak.data.local.entity.StretchLogEntity

@Database(
    entities = [
        StrengthWorkoutEntity::class,
        StrengthExerciseEntity::class,
        CardioActivityEntity::class,
        StretchLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun strengthDao(): StrengthDao
    abstract fun cardioDao(): CardioDao
    abstract fun stretchDao(): StretchDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "stretch_break_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
