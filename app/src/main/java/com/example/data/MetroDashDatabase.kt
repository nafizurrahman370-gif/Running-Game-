package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        UnlockedItemEntity::class,
        CharacterUpgradeEntity::class,
        PowerUpUpgradeEntity::class,
        MissionEntity::class,
        AchievementEntity::class,
        LeaderboardEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MetroDashDatabase : RoomDatabase() {
    abstract fun metroDashDao(): MetroDashDao

    companion object {
        @Volatile
        private var INSTANCE: MetroDashDatabase? = null

        fun getInstance(context: Context): MetroDashDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MetroDashDatabase::class.java,
                    "metro_dash_save.db"
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
