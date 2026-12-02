package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementEntity
import com.example.data.LeaderboardEntryEntity
import com.example.data.MetroDashDatabase
import com.example.data.MissionEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RunSummaryPayload
import com.example.data.SaveRepository
import com.example.game.audio.AudioManager
import com.example.game.engine.FinishedRunResult
import com.example.game.engine.GameManager
import com.example.game.engine.PlayerCommand
import com.example.game.engine.RunHudSnapshot
import com.example.game.model.CityTourStage
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.PowerUpType
import com.example.game.model.StoreOffer
import com.example.game.monetization.OfflineReadyMonetizationService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class OverlayScreen {
    NONE,
    CHARACTERS,
    HOVERBOARDS,
    SHOP,
    MISSIONS,
    MODES_DISTRICTS,
    LEADERBOARD,
    SETTINGS,
    DAILY_REWARDS
}

data class MetroDashUiState(
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val unlockedKeys: Set<String> = emptySet(),
    val characterUpgrades: Map<String, Int> = emptyMap(),
    val powerUpUpgrades: Map<String, Int> = emptyMap(),
    val missions: List<MissionEntity> = emptyList(),
    val achievements: List<AchievementEntity> = emptyList(),
    val leaderboard: List<LeaderboardEntryEntity> = emptyList(),
    val hud: RunHudSnapshot = RunHudSnapshot(),
    val overlay: OverlayScreen = OverlayScreen.NONE,
    val selectedMode: GameMode = GameMode.ENDLESS,
    val toastMessage: String? = null,
    val adBusy: Boolean = false,
    val interstitialPromptVisible: Boolean = false
) {
    val canClaimDailyReward: Boolean
        get() {
            val today = System.currentTimeMillis() / 86_400_000L
            return profile.lastDailyRewardEpochDay != today
        }

    val claimableRewardsCount: Int
        get() = missions.count { !it.claimed && it.progress >= it.target } +
            achievements.count { !it.claimed && it.progress >= it.target }
}

class MetroDashViewModel(application: Application) : AndroidViewModel(application) {

    private val database = MetroDashDatabase.getInstance(application)
    private val repository = SaveRepository(database.metroDashDao())
    val audioManager = AudioManager(application)
    val gameManager = GameManager(audioManager)
    private val monetization = OfflineReadyMonetizationService()

    private val overlayFlow = MutableStateFlow(OverlayScreen.NONE)
    private val selectedModeFlow = MutableStateFlow(GameMode.ENDLESS)
    private val toastFlow = MutableStateFlow<String?>(null)
    private val adBusyFlow = MutableStateFlow(false)
    private val interstitialFlow = MutableStateFlow(false)

    private var completedRunsSession = 0
    private var lastFinishedRunCoins = 0
    private var activeTourStageForRetry: CityTourStage? = null

    private val baseDataFlow = combine(
        repository.profileFlow,
        repository.unlockedKeysFlow,
        repository.characterUpgradesFlow,
        repository.powerUpUpgradesFlow,
        repository.missionsFlow
    ) { profile, unlocked, charUpgrades, powerUpgrades, missions ->
        BaseData(profile, unlocked, charUpgrades, powerUpgrades, missions)
    }

    private val extraDataFlow = combine(
        repository.achievementsFlow,
        repository.leaderboardFlow,
        gameManager.hudState,
        overlayFlow,
        selectedModeFlow
    ) { achievements, leaderboard, hud, overlay, mode ->
        ExtraData(achievements, leaderboard, hud, overlay, mode)
    }

    val uiState: StateFlow<MetroDashUiState> = combine(
        baseDataFlow,
        extraDataFlow,
        toastFlow,
        adBusyFlow,
        interstitialFlow
    ) { base, extra, toast, adBusy, interstitial ->
        MetroDashUiState(
            profile = base.profile,
            unlockedKeys = base.unlocked,
            characterUpgrades = base.charUpgrades,
            powerUpUpgrades = base.powerUpgrades,
            missions = base.missions,
            achievements = extra.achievements,
            leaderboard = extra.leaderboard,
            hud = extra.hud,
            overlay = extra.overlay,
            selectedMode = extra.mode,
            toastMessage = toast,
            adBusy = adBusy,
            interstitialPromptVisible = interstitial
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MetroDashUiState()
    )

    init {
        gameManager.onRunEnded = { result -> handleRunFinished(result) }
        gameManager.onHoverboardConsumed = {
            viewModelScope.launch {
                repository.updateProfile { it.copy(hoverboardCharges = (it.hoverboardCharges - 1).coerceAtLeast(0)) }
            }
        }

        viewModelScope.launch {
            repository.ensureInitialized()
        }

        // Keep live 3D engine and audio engine synchronized with local Room state
        viewModelScope.launch {
            combine(
                repository.profileFlow,
                repository.characterUpgradesFlow,
                repository.powerUpUpgradesFlow
            ) { profile, charUpgrades, powerUpgrades ->
                Triple(profile, charUpgrades, powerUpgrades)
            }.collect { (profile, charUpgrades, powerUpgrades) ->
                val character = GameCatalog.characterById(profile.selectedCharacterId)
                val outfit = character.outfits.firstOrNull { it.id == profile.selectedOutfitId }
                    ?: character.outfits.first()
                val board = GameCatalog.hoverboardById(profile.selectedHoverboardId)
                val district = GameCatalog.districtById(profile.selectedDistrictId)
                val quality = GraphicsQuality.entries.getOrElse(profile.graphicsQualityIndex) { GraphicsQuality.HIGH }

                gameManager.syncLoadout(
                    character = character,
                    outfit = outfit,
                    hoverboard = board,
                    district = district,
                    characterLevel = charUpgrades[character.id] ?: 1,
                    playerLevel = profile.level,
                    powerUpUpgrades = powerUpgrades,
                    hoverboardCharges = profile.hoverboardCharges,
                    quality = quality
                )
                audioManager.updateSettings(
                    musicOn = profile.musicEnabled,
                    sfxOn = profile.sfxEnabled,
                    musicVol = profile.musicVolume,
                    sfxVol = profile.sfxVolume
                )
            }
        }
    }

    fun openOverlay(screen: OverlayScreen) {
        audioManager.playButtonTap()
        overlayFlow.value = screen
    }

    fun closeOverlay() {
        audioManager.playButtonTap()
        overlayFlow.value = OverlayScreen.NONE
    }

    fun selectMode(mode: GameMode) {
        audioManager.playButtonTap()
        selectedModeFlow.value = mode
    }

    fun startSelectedGame() {
        val state = uiState.value
        val mode = state.selectedMode
        if (mode == GameMode.CITY_TOUR) {
            val nextStageIdx = state.profile.completedTourStage.coerceAtMost(GameCatalog.cityTourStages.lastIndex)
            startTourStage(GameCatalog.cityTourStages[nextStageIdx])
        } else {
            activeTourStageForRetry = null
            overlayFlow.value = OverlayScreen.NONE
            val district = GameCatalog.districtById(state.profile.selectedDistrictId)
            gameManager.startRun(mode = mode, district = district)
        }
    }

    fun startTourStage(stage: CityTourStage) {
        activeTourStageForRetry = stage
        selectedModeFlow.value = GameMode.CITY_TOUR
        overlayFlow.value = OverlayScreen.NONE
        val district = GameCatalog.districtById(stage.districtId)
        gameManager.startRun(mode = GameMode.CITY_TOUR, district = district, tourStage = stage)
    }

    fun restartCurrentRun() {
        val state = uiState.value
        val stage = activeTourStageForRetry
        if (state.hud.mode == GameMode.CITY_TOUR && stage != null) {
            startTourStage(stage)
        } else {
            val district = GameCatalog.districtById(state.profile.selectedDistrictId)
            gameManager.startRun(mode = state.hud.mode, district = district)
        }
    }

    fun goHomeFromRun() {
        audioManager.playButtonTap()
        gameManager.returnToHomePreview()
        overlayFlow.value = OverlayScreen.NONE
    }

    fun triggerHoverboardFromHud() {
        gameManager.enqueueCommand(PlayerCommand.DoubleTapHoverboard)
    }

    fun reviveWithKey() {
        val profile = uiState.value.profile
        if (profile.keys < 1) {
            showToast("Not enough Keys! Use Free Revive or visit the Shop.")
            return
        }
        viewModelScope.launch {
            repository.updateProfile { it.copy(keys = (it.keys - 1).coerceAtLeast(0)) }
            gameManager.executeRevive()
        }
    }

    fun reviveWithRewardedAd() {
        if (adBusyFlow.value) return
        viewModelScope.launch {
            adBusyFlow.value = true
            val rewarded = monetization.showRewardedAd(OfflineReadyMonetizationService.PLACEMENT_REWARDED_REVIVE)
            adBusyFlow.value = false
            if (rewarded) {
                gameManager.executeRevive()
            }
        }
    }

    fun skipRevive() {
        audioManager.playButtonTap()
        gameManager.declineReviveAndFinish()
    }

    fun claimDoubleCoinsBonus() {
        if (adBusyFlow.value || uiState.value.hud.doubleCoinsClaimed || lastFinishedRunCoins <= 0) return
        viewModelScope.launch {
            adBusyFlow.value = true
            val ok = monetization.showRewardedAd(OfflineReadyMonetizationService.PLACEMENT_REWARDED_DOUBLE_COINS)
            adBusyFlow.value = false
            if (ok) {
                repository.updateProfile { it.copy(coins = it.coins + lastFinishedRunCoins) }
                gameManager.markRunPostSummary(
                    earnedXp = uiState.value.hud.lastEarnedXp,
                    isNewBest = uiState.value.hud.isNewHighScore,
                    doubleCoinsClaimed = true
                )
                audioManager.playVictory()
                showToast("+$lastFinishedRunCoins Bonus Coins Added!")
            }
        }
    }

    fun dismissInterstitialPrompt() {
        interstitialFlow.value = false
    }

    fun selectOrBuyCharacter(characterId: String) {
        val spec = GameCatalog.characterById(characterId)
        val state = uiState.value
        val key = "char:${spec.id}"
        viewModelScope.launch {
            if (state.unlockedKeys.contains(key)) {
                val defaultOutfit = spec.outfits.first().id
                repository.updateProfile {
                    it.copy(selectedCharacterId = spec.id, selectedOutfitId = defaultOutfit)
                }
                audioManager.playButtonTap()
                showToast("${spec.name} selected!")
            } else if (state.profile.coins >= spec.price) {
                repository.updateProfile {
                    it.copy(
                        coins = it.coins - spec.price,
                        selectedCharacterId = spec.id,
                        selectedOutfitId = spec.outfits.first().id
                    )
                }
                repository.unlockItem(key, "char")
                repository.unlockItem("outfit:${spec.outfits.first().id}", "outfit")
                repository.setCharacterLevel(spec.id, 1)
                audioManager.playVictory()
                showToast("Unlocked ${spec.name}!")
            } else {
                showToast("Need ${spec.price - state.profile.coins} more coins!")
            }
        }
    }

    fun selectOrBuyOutfit(characterId: String, outfitId: String) {
        val spec = GameCatalog.characterById(characterId)
        val outfit = spec.outfits.firstOrNull { it.id == outfitId } ?: return
        val state = uiState.value
        val charUnlocked = state.unlockedKeys.contains("char:${spec.id}")
        if (!charUnlocked) {
            showToast("Unlock ${spec.name} first!")
            return
        }
        val outfitKey = "outfit:${outfit.id}"
        viewModelScope.launch {
            if (outfit.price == 0 || state.unlockedKeys.contains(outfitKey)) {
                repository.updateProfile { it.copy(selectedCharacterId = spec.id, selectedOutfitId = outfit.id) }
                audioManager.playButtonTap()
            } else if (state.profile.coins >= outfit.price) {
                repository.updateProfile {
                    it.copy(
                        coins = it.coins - outfit.price,
                        selectedCharacterId = spec.id,
                        selectedOutfitId = outfit.id
                    )
                }
                repository.unlockItem(outfitKey, "outfit")
                audioManager.playVictory()
                showToast("Equipped ${outfit.name}!")
            } else {
                showToast("Need ${outfit.price - state.profile.coins} more coins!")
            }
        }
    }

    fun upgradeCharacter(characterId: String) {
        val state = uiState.value
        if (!state.unlockedKeys.contains("char:$characterId")) return
        val currentLvl = state.characterUpgrades[characterId] ?: 1
        if (currentLvl >= 5) return
        val cost = currentLvl * 900
        if (state.profile.coins < cost) {
            showToast("Need ${cost - state.profile.coins} more coins!")
            return
        }
        viewModelScope.launch {
            repository.updateProfile { it.copy(coins = it.coins - cost) }
            repository.setCharacterLevel(characterId, currentLvl + 1)
            audioManager.playPowerUp()
            showToast("Runner upgraded to Lv.${currentLvl + 1} (+1x Multiplier!)")
        }
    }

    fun selectOrBuyHoverboard(boardId: String) {
        val spec = GameCatalog.hoverboardById(boardId)
        val state = uiState.value
        val key = "board:${spec.id}"
        viewModelScope.launch {
            if (state.unlockedKeys.contains(key)) {
                repository.updateProfile { it.copy(selectedHoverboardId = spec.id) }
                audioManager.playButtonTap()
                showToast("${spec.name} equipped!")
            } else if (state.profile.coins >= spec.price) {
                repository.updateProfile {
                    it.copy(
                        coins = it.coins - spec.price,
                        selectedHoverboardId = spec.id,
                        hoverboardCharges = it.hoverboardCharges + 3
                    )
                }
                repository.unlockItem(key, "board")
                audioManager.playVictory()
                showToast("Unlocked ${spec.name} (+3 Charges)!")
            } else {
                showToast("Need ${spec.price - state.profile.coins} more coins!")
            }
        }
    }

    fun buyHoverboardCharges(count: Int, cost: Int) {
        val state = uiState.value
        if (state.profile.coins < cost) {
            showToast("Need ${cost - state.profile.coins} more coins!")
            return
        }
        viewModelScope.launch {
            repository.updateProfile {
                it.copy(coins = it.coins - cost, hoverboardCharges = it.hoverboardCharges + count)
            }
            audioManager.playPowerUp()
            showToast("+$count Hoverboard Charges added!")
        }
    }

    fun buyReviveKeys(count: Int, cost: Int) {
        val state = uiState.value
        if (state.profile.coins < cost) {
            showToast("Need ${cost - state.profile.coins} more coins!")
            return
        }
        viewModelScope.launch {
            repository.updateProfile {
                it.copy(coins = it.coins - cost, keys = it.keys + count)
            }
            audioManager.playPowerUp()
            showToast("+$count Revive Keys added!")
        }
    }

    fun upgradePowerUp(type: PowerUpType) {
        val state = uiState.value
        val lvl = state.powerUpUpgrades[type.id] ?: 1
        if (lvl >= 5) return
        val cost = type.upgradeCost(lvl)
        if (state.profile.coins < cost) {
            showToast("Need ${cost - state.profile.coins} more coins!")
            return
        }
        viewModelScope.launch {
            repository.updateProfile { it.copy(coins = it.coins - cost) }
            repository.setPowerUpLevel(type.id, lvl + 1)
            audioManager.playPowerUp()
            showToast("${type.title} upgraded to Lv.${lvl + 1}!")
        }
    }

    fun selectOrBuyDistrict(districtId: String) {
        val spec = GameCatalog.districtById(districtId)
        val state = uiState.value
        val key = "district:${spec.id}"
        viewModelScope.launch {
            if (spec.unlockCost == 0 || state.unlockedKeys.contains(key)) {
                repository.updateProfile { it.copy(selectedDistrictId = spec.id) }
                audioManager.playButtonTap()
                showToast("Switched to ${spec.name}!")
            } else if (state.profile.coins >= spec.unlockCost) {
                repository.updateProfile {
                    it.copy(coins = it.coins - spec.unlockCost, selectedDistrictId = spec.id)
                }
                repository.unlockItem(key, "district")
                audioManager.playVictory()
                showToast("Unlocked ${spec.name}!")
            } else {
                showToast("Need ${spec.unlockCost - state.profile.coins} more coins!")
            }
        }
    }

    fun claimMission(missionId: String) {
        viewModelScope.launch {
            if (repository.claimMission(missionId)) {
                repository.refreshCompletedMissions()
                audioManager.playVictory()
                showToast("Mission reward claimed!")
            }
        }
    }

    fun claimAchievement(achievementId: String) {
        viewModelScope.launch {
            if (repository.claimAchievement(achievementId)) {
                audioManager.playVictory()
                showToast("Achievement unlocked & claimed!")
            }
        }
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val coins = repository.claimDailyReward()
            if (coins != null) {
                audioManager.playVictory()
                showToast("Daily Reward: +$coins Coins & Key!")
            } else {
                showToast("Today's reward already claimed. Come back tomorrow!")
            }
        }
    }

    fun redeemStoreOffer(offer: StoreOffer) {
        if (adBusyFlow.value) return
        viewModelScope.launch {
            adBusyFlow.value = true
            val ok = if (offer.isRewardedAd) {
                monetization.showRewardedAd(OfflineReadyMonetizationService.PLACEMENT_REWARDED_SHOP_DROP)
            } else {
                monetization.processStoreOffer(offer)
            }
            adBusyFlow.value = false
            if (ok) {
                repository.updateProfile {
                    it.copy(
                        coins = it.coins + offer.coinsGranted,
                        keys = it.keys + offer.keysGranted,
                        hoverboardCharges = it.hoverboardCharges + offer.boardsGranted
                    )
                }
                audioManager.playVictory()
                showToast("Received ${offer.title}!")
            }
        }
    }

    fun updateAudioSettings(musicEnabled: Boolean, sfxEnabled: Boolean, musicVol: Float, sfxVol: Float) {
        viewModelScope.launch {
            repository.updateProfile {
                it.copy(
                    musicEnabled = musicEnabled,
                    sfxEnabled = sfxEnabled,
                    musicVolume = musicVol,
                    sfxVolume = sfxVol
                )
            }
        }
    }

    fun updateGraphicsQuality(index: Int) {
        audioManager.playButtonTap()
        viewModelScope.launch {
            repository.updateProfile { it.copy(graphicsQualityIndex = index.coerceIn(0, 2)) }
        }
    }

    fun updateSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            repository.updateProfile { it.copy(controlSensitivity = sensitivity.coerceIn(0.6f, 1.6f)) }
        }
    }

    fun updateInterstitialPreference(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfile { it.copy(interstitialsEnabled = enabled) }
        }
    }

    private fun handleRunFinished(result: FinishedRunResult) {
        completedRunsSession++
        lastFinishedRunCoins = result.coins
        viewModelScope.launch {
            val prevHigh = uiState.value.profile.highScore
            val isNewBest = result.score > prevHigh && result.score > 0
            val earnedXp = repository.recordCompletedRun(
                RunSummaryPayload(
                    mode = result.mode,
                    districtId = result.districtId,
                    characterId = result.characterId,
                    score = result.score,
                    coinsEarned = result.coins,
                    distanceMeters = result.distanceMeters,
                    obstaclesDodged = result.obstaclesDodged,
                    powerUpsCollected = result.powerUpsCollected,
                    hoverboardsUsed = result.hoverboardsUsed,
                    tourStageCompleted = result.tourStageCompleted,
                    dailyChallengeCompleted = result.dailyChallengeCompleted
                )
            )
            gameManager.markRunPostSummary(earnedXp = earnedXp, isNewBest = isNewBest, doubleCoinsClaimed = false)

            if (monetization.shouldOfferPostRunInterstitial(completedRunsSession, uiState.value.profile.interstitialsEnabled)) {
                interstitialFlow.value = true
            }
        }
    }

    private fun showToast(message: String) {
        toastFlow.value = message
        viewModelScope.launch {
            delay(2400L)
            if (toastFlow.value == message) {
                toastFlow.value = null
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioManager.release()
    }

    private data class BaseData(
        val profile: PlayerProfileEntity,
        val unlocked: Set<String>,
        val charUpgrades: Map<String, Int>,
        val powerUpgrades: Map<String, Int>,
        val missions: List<MissionEntity>
    )

    private data class ExtraData(
        val achievements: List<AchievementEntity>,
        val leaderboard: List<LeaderboardEntryEntity>,
        val hud: RunHudSnapshot,
        val overlay: OverlayScreen,
        val mode: GameMode
    )
}
