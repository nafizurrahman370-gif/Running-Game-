package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 1200,
    val keys: Int = 5,
    val xp: Int = 0,
    val level: Int = 1,
    val selectedCharacterId: String = "kai",
    val selectedOutfitId: String = "kai_classic",
    val selectedHoverboardId: String = "aero_board",
    val selectedDistrictId: String = "metro_central",
    val hoverboardCharges: Int = 5,
    val highScore: Int = 0,
    val totalRuns: Int = 0,
    val totalCoinsCollected: Int = 0,
    val totalDistanceMeters: Int = 0,
    val totalObstaclesDodged: Int = 0,
    val totalPowerUpsUsed: Int = 0,
    val completedTourStage: Int = 0,
    val dailyRewardStreak: Int = 0,
    val lastDailyRewardEpochDay: Long = -1L,
    val lastDailyChallengeEpochDay: Long = -1L,
    val musicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val musicVolume: Float = 0.55f,
    val sfxVolume: Float = 0.85f,
    val graphicsQualityIndex: Int = 2, // 0=LOW, 1=MEDIUM, 2=HIGH
    val controlSensitivity: Float = 1.0f,
    val interstitialsEnabled: Boolean = false
)

@Entity(tableName = "unlocked_items")
data class UnlockedItemEntity(
    @PrimaryKey val itemKey: String,
    val category: String // "char", "outfit", "board", "district"
)

@Entity(tableName = "character_upgrades")
data class CharacterUpgradeEntity(
    @PrimaryKey val characterId: String,
    val level: Int = 1
)

@Entity(tableName = "powerup_upgrades")
data class PowerUpUpgradeEntity(
    @PrimaryKey val powerUpId: String,
    val level: Int = 1
)

@Entity(tableName = "missions")
data class MissionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val metric: String, // "COINS", "DISTANCE", "SCORE", "POWERUPS", "HOVERBOARD", "DODGES", "RUNS"
    val target: Int,
    val progress: Int = 0,
    val rewardCoins: Int,
    val rewardXp: Int,
    val claimed: Boolean = false
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val metric: String,
    val target: Int,
    val progress: Int = 0,
    val rewardCoins: Int,
    val rewardKeys: Int,
    val claimed: Boolean = false
)

@Entity(tableName = "leaderboard_entries")
data class LeaderboardEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val playerName: String,
    val mode: String,
    val score: Int,
    val distance: Int,
    val characterId: String,
    val isPlayer: Boolean,
    val timestamp: Long = System.currentTimeMillis()
)
