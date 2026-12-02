package com.example.data

import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.PowerUpType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class RunSummaryPayload(
    val mode: GameMode,
    val districtId: String,
    val characterId: String,
    val score: Int,
    val coinsEarned: Int,
    val distanceMeters: Int,
    val obstaclesDodged: Int,
    val powerUpsCollected: Int,
    val hoverboardsUsed: Int,
    val tourStageCompleted: Int? = null,
    val dailyChallengeCompleted: Boolean = false
)

class SaveRepository(private val dao: MetroDashDao) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val unlockedKeysFlow: Flow<Set<String>> = dao.observeUnlockedItems().map { list -> list.map { it.itemKey }.toSet() }
    val characterUpgradesFlow: Flow<Map<String, Int>> = dao.observeCharacterUpgrades().map { list ->
        list.associate { it.characterId to it.level }
    }
    val powerUpUpgradesFlow: Flow<Map<String, Int>> = dao.observePowerUpUpgrades().map { list ->
        list.associate { it.powerUpId to it.level }
    }
    val missionsFlow: Flow<List<MissionEntity>> = dao.observeMissions()
    val achievementsFlow: Flow<List<AchievementEntity>> = dao.observeAchievements()
    val leaderboardFlow: Flow<List<LeaderboardEntryEntity>> = dao.observeLeaderboard()

    suspend fun ensureInitialized() {
        if (dao.getProfile() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val starterUnlocks = listOf(
            UnlockedItemEntity("char:kai", "char"),
            UnlockedItemEntity("outfit:kai_classic", "outfit"),
            UnlockedItemEntity("board:aero_board", "board"),
            UnlockedItemEntity("district:metro_central", "district")
        )
        dao.unlockItems(starterUnlocks)

        if (dao.getPowerUpUpgrades().isEmpty()) {
            dao.insertPowerUpUpgrades(PowerUpType.entries.map { PowerUpUpgradeEntity(it.id, 1) })
        }
        if (dao.getCharacterUpgrades().isEmpty()) {
            dao.upsertCharacterUpgrade(CharacterUpgradeEntity("kai", 1))
        }
        if (dao.getMissions().isEmpty()) {
            dao.upsertMissions(defaultMissions())
        }
        if (dao.getAchievements().isEmpty()) {
            dao.upsertAchievements(defaultAchievements())
        }
        if (dao.getLeaderboardCount() == 0) {
            dao.insertLeaderboardEntries(defaultRivalLeaderboard())
        }
    }

    suspend fun updateProfile(transform: (PlayerProfileEntity) -> PlayerProfileEntity): PlayerProfileEntity {
        val current = dao.getProfile() ?: PlayerProfileEntity()
        val updated = transform(current)
        dao.upsertProfile(updated)
        return updated
    }

    suspend fun unlockItem(key: String, category: String) {
        dao.unlockItem(UnlockedItemEntity(key, category))
    }

    suspend fun setPowerUpLevel(powerUpId: String, level: Int) {
        dao.upsertPowerUpUpgrade(PowerUpUpgradeEntity(powerUpId, level.coerceIn(1, 5)))
    }

    suspend fun setCharacterLevel(characterId: String, level: Int) {
        dao.upsertCharacterUpgrade(CharacterUpgradeEntity(characterId, level.coerceIn(1, 5)))
    }

    suspend fun recordCompletedRun(payload: RunSummaryPayload): Int {
        val current = dao.getProfile() ?: PlayerProfileEntity()
        val baseXp = (payload.distanceMeters / 6) + (payload.coinsEarned * 2) + (payload.obstaclesDodged * 5) +
            if (payload.mode == GameMode.DAILY_CHALLENGE) 250 else 0
        val xpBonusMultiplier = if (payload.characterId == "rex") 1.15f else 1.0f
        val earnedXp = (baseXp * xpBonusMultiplier).toInt().coerceAtLeast(25)
        val totalXp = current.xp + earnedXp
        val computedLevel = computeLevelFromXp(totalXp)

        val todayEpoch = System.currentTimeMillis() / 86_400_000L
        val bonusTourCoins = payload.tourStageCompleted?.let { stageNum ->
            if (stageNum > current.completedTourStage) {
                GameCatalog.cityTourStages.firstOrNull { it.stageNumber == stageNum }?.rewardCoins ?: 0
            } else 0
        } ?: 0

        val updatedProfile = current.copy(
            coins = current.coins + payload.coinsEarned + bonusTourCoins,
            xp = totalXp,
            level = computedLevel,
            highScore = maxOf(current.highScore, payload.score),
            totalRuns = current.totalRuns + 1,
            totalCoinsCollected = current.totalCoinsCollected + payload.coinsEarned,
            totalDistanceMeters = current.totalDistanceMeters + payload.distanceMeters,
            totalObstaclesDodged = current.totalObstaclesDodged + payload.obstaclesDodged,
            totalPowerUpsUsed = current.totalPowerUpsUsed + payload.powerUpsCollected,
            completedTourStage = maxOf(current.completedTourStage, payload.tourStageCompleted ?: 0),
            lastDailyChallengeEpochDay = if (payload.dailyChallengeCompleted) todayEpoch else current.lastDailyChallengeEpochDay
        )
        dao.upsertProfile(updatedProfile)

        // Advance active missions
        val updatedMissions = dao.getMissions().map { mission ->
            if (mission.claimed) mission
            else {
                val delta = when (mission.metric) {
                    "COINS" -> payload.coinsEarned
                    "DISTANCE" -> payload.distanceMeters
                    "SCORE" -> if (payload.score > mission.progress) payload.score - mission.progress else 0
                    "POWERUPS" -> payload.powerUpsCollected
                    "HOVERBOARD" -> payload.hoverboardsUsed
                    "DODGES" -> payload.obstaclesDodged
                    "RUNS" -> 1
                    else -> 0
                }
                val newProgress = if (mission.metric == "SCORE") {
                    maxOf(mission.progress, payload.score).coerceAtMost(mission.target)
                } else {
                    (mission.progress + delta).coerceAtMost(mission.target)
                }
                mission.copy(progress = newProgress)
            }
        }
        dao.upsertMissions(updatedMissions)

        // Advance achievements
        val updatedAchievements = dao.getAchievements().map { ach ->
            val newProgress = when (ach.metric) {
                "TOTAL_DISTANCE" -> updatedProfile.totalDistanceMeters
                "TOTAL_COINS" -> updatedProfile.totalCoinsCollected
                "HIGH_SCORE" -> updatedProfile.highScore
                "TOTAL_RUNS" -> updatedProfile.totalRuns
                "TOTAL_POWERUPS" -> updatedProfile.totalPowerUpsUsed
                "TOUR_STAGES" -> updatedProfile.completedTourStage
                "PLAYER_LEVEL" -> updatedProfile.level
                "TOTAL_DODGES" -> updatedProfile.totalObstaclesDodged
                else -> ach.progress
            }.coerceAtMost(ach.target)
            ach.copy(progress = newProgress)
        }
        dao.upsertAchievements(updatedAchievements)

        // Record local leaderboard entry if meaningful score
        if (payload.score > 0) {
            dao.insertLeaderboardEntry(
                LeaderboardEntryEntity(
                    playerName = "You (${GameCatalog.characterById(payload.characterId).name})",
                    mode = payload.mode.name,
                    score = payload.score,
                    distance = payload.distanceMeters,
                    characterId = payload.characterId,
                    isPlayer = true
                )
            )
        }
        return earnedXp
    }

    suspend fun claimMission(missionId: String): Boolean {
        val mission = dao.getMissions().firstOrNull { it.id == missionId } ?: return false
        if (mission.claimed || mission.progress < mission.target) return false
        dao.upsertMission(mission.copy(claimed = true))
        updateProfile { profile ->
            val newXp = profile.xp + mission.rewardXp
            profile.copy(
                coins = profile.coins + mission.rewardCoins,
                xp = newXp,
                level = computeLevelFromXp(newXp)
            )
        }
        return true
    }

    suspend fun refreshCompletedMissions() {
        val missions = dao.getMissions()
        if (missions.all { it.claimed }) {
            val nextTier = missions.map { m ->
                m.copy(
                    target = (m.target * 1.45f).toInt(),
                    progress = 0,
                    rewardCoins = (m.rewardCoins * 1.35f).toInt(),
                    rewardXp = (m.rewardXp * 1.25f).toInt(),
                    claimed = false
                )
            }
            dao.upsertMissions(nextTier)
        }
    }

    suspend fun claimAchievement(achievementId: String): Boolean {
        val ach = dao.getAchievements().firstOrNull { it.id == achievementId } ?: return false
        if (ach.claimed || ach.progress < ach.target) return false
        dao.upsertAchievement(ach.copy(claimed = true))
        updateProfile { profile ->
            profile.copy(
                coins = profile.coins + ach.rewardCoins,
                keys = profile.keys + ach.rewardKeys
            )
        }
        return true
    }

    suspend fun claimDailyReward(): Int? {
        val today = System.currentTimeMillis() / 86_400_000L
        val current = dao.getProfile() ?: PlayerProfileEntity()
        if (current.lastDailyRewardEpochDay == today) return null
        val nextDayIndex = if (current.lastDailyRewardEpochDay == today - 1L) {
            (current.dailyRewardStreak % GameCatalog.dailyRewardSchedule.size)
        } else {
            0
        }
        val rewardCoins = GameCatalog.dailyRewardSchedule[nextDayIndex].second
        dao.upsertProfile(
            current.copy(
                coins = current.coins + rewardCoins,
                keys = current.keys + if (nextDayIndex == 6) 3 else 1,
                dailyRewardStreak = nextDayIndex + 1,
                lastDailyRewardEpochDay = today
            )
        )
        return rewardCoins
    }

    companion object {
        fun computeLevelFromXp(xp: Int): Int {
            var level = 1
            var remaining = xp
            while (remaining >= xpForNextLevel(level)) {
                remaining -= xpForNextLevel(level)
                level++
            }
            return level.coerceAtMost(50)
        }

        fun xpForNextLevel(level: Int): Int = 350 + (level - 1) * 220

        fun xpProgressInCurrentLevel(xp: Int): Pair<Int, Int> {
            var level = 1
            var remaining = xp
            while (remaining >= xpForNextLevel(level) && level < 50) {
                remaining -= xpForNextLevel(level)
                level++
            }
            return remaining to xpForNextLevel(level)
        }

        private fun defaultMissions(): List<MissionEntity> = listOf(
            MissionEntity("m_coins", "Collect 120 Gold Coins", "COINS", 120, 0, 500, 140),
            MissionEntity("m_distance", "Sprint 1,000 Meters", "DISTANCE", 1000, 0, 600, 160),
            MissionEntity("m_dodges", "Dodge 30 Obstacles", "DODGES", 30, 0, 550, 150),
            MissionEntity("m_powerups", "Grab 5 Power-Ups", "POWERUPS", 5, 0, 650, 180),
            MissionEntity("m_boards", "Activate 3 Hoverboards", "HOVERBOARD", 3, 0, 700, 180),
            MissionEntity("m_score", "Score 8,000 in One Run", "SCORE", 8000, 0, 900, 220)
        )

        private fun defaultAchievements(): List<AchievementEntity> = listOf(
            AchievementEntity("a_first_run", "First Departure", "Complete 3 runs on the metro lines.", "TOTAL_RUNS", 3, 0, 500, 2),
            AchievementEntity("a_marathon", "Metro Marathon", "Cover 5,000 total meters across all runs.", "TOTAL_DISTANCE", 5000, 0, 1500, 3),
            AchievementEntity("a_gold_hoard", "Vault Hunter", "Collect 1,500 lifetime coins.", "TOTAL_COINS", 1500, 0, 1200, 2),
            AchievementEntity("a_high_scorer", "Express Legend", "Reach a single-run score of 25,000.", "HIGH_SCORE", 25000, 0, 2200, 4),
            AchievementEntity("a_power_fan", "Overcharged", "Pick up 25 total power-ups.", "TOTAL_POWERUPS", 25, 0, 1400, 3),
            AchievementEntity("a_tour_star", "City Explorer", "Clear 5 stages in City Tour mode.", "TOUR_STAGES", 5, 0, 2000, 3),
            AchievementEntity("a_dodger", "Untouchable", "Dodge 150 obstacles total.", "TOTAL_DODGES", 150, 0, 1600, 2),
            AchievementEntity("a_rank_up", "Metro Veteran", "Reach Player Level 8.", "PLAYER_LEVEL", 8, 0, 3000, 5)
        )

        private fun defaultRivalLeaderboard(): List<LeaderboardEntryEntity> = listOf(
            LeaderboardEntryEntity(playerName = "Nova Prime", mode = GameMode.ENDLESS.name, score = 48500, distance = 2840, characterId = "nova", isPlayer = false),
            LeaderboardEntryEntity(playerName = "Sora Blade", mode = GameMode.ENDLESS.name, score = 34200, distance = 2120, characterId = "sora", isPlayer = false),
            LeaderboardEntryEntity(playerName = "Nora Frost", mode = GameMode.ENDLESS.name, score = 24800, distance = 1610, characterId = "nora", isPlayer = false),
            LeaderboardEntryEntity(playerName = "Captain Rex", mode = GameMode.ENDLESS.name, score = 16400, distance = 1140, characterId = "rex", isPlayer = false),
            LeaderboardEntryEntity(playerName = "Zara Neon", mode = GameMode.ENDLESS.name, score = 11200, distance = 820, characterId = "zara", isPlayer = false),
            LeaderboardEntryEntity(playerName = "Bolt MK-IV", mode = GameMode.TIME_TRIAL.name, score = 14800, distance = 960, characterId = "bolt", isPlayer = false),
            LeaderboardEntryEntity(playerName = "Maya Beats", mode = GameMode.DAILY_CHALLENGE.name, score = 19500, distance = 1280, characterId = "maya", isPlayer = false)
        )
    }
}
