package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MetroDashDao {

    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfile(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM unlocked_items")
    fun observeUnlockedItems(): Flow<List<UnlockedItemEntity>>

    @Query("SELECT * FROM unlocked_items")
    suspend fun getUnlockedItems(): List<UnlockedItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun unlockItem(item: UnlockedItemEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun unlockItems(items: List<UnlockedItemEntity>)

    @Query("SELECT * FROM character_upgrades")
    fun observeCharacterUpgrades(): Flow<List<CharacterUpgradeEntity>>

    @Query("SELECT * FROM character_upgrades")
    suspend fun getCharacterUpgrades(): List<CharacterUpgradeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCharacterUpgrade(upgrade: CharacterUpgradeEntity)

    @Query("SELECT * FROM powerup_upgrades")
    fun observePowerUpUpgrades(): Flow<List<PowerUpUpgradeEntity>>

    @Query("SELECT * FROM powerup_upgrades")
    suspend fun getPowerUpUpgrades(): List<PowerUpUpgradeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPowerUpUpgrade(upgrade: PowerUpUpgradeEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPowerUpUpgrades(upgrades: List<PowerUpUpgradeEntity>)

    @Query("SELECT * FROM missions")
    fun observeMissions(): Flow<List<MissionEntity>>

    @Query("SELECT * FROM missions")
    suspend fun getMissions(): List<MissionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissions(missions: List<MissionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMission(mission: MissionEntity)

    @Query("SELECT * FROM achievements")
    fun observeAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAchievements(): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(achievements: List<AchievementEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementEntity)

    @Query("SELECT * FROM leaderboard_entries ORDER BY score DESC LIMIT 30")
    fun observeLeaderboard(): Flow<List<LeaderboardEntryEntity>>

    @Query("SELECT COUNT(*) FROM leaderboard_entries")
    suspend fun getLeaderboardCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardEntry(entry: LeaderboardEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLeaderboardEntries(entries: List<LeaderboardEntryEntity>)
}
