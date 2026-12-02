package com.example.game.engine

import com.example.game.audio.AudioManager
import com.example.game.model.CharacterOutfit
import com.example.game.model.CharacterSpec
import com.example.game.model.CityTourStage
import com.example.game.model.DistrictSpec
import com.example.game.model.GameCatalog
import com.example.game.model.GameMode
import com.example.game.model.GraphicsQuality
import com.example.game.model.HoverboardSpec
import com.example.game.model.PowerUpType
import com.example.game.model.TourGoalType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

sealed class PlayerCommand {
    data object SwipeLeft : PlayerCommand()
    data object SwipeRight : PlayerCommand()
    data object SwipeUp : PlayerCommand()
    data object SwipeDown : PlayerCommand()
    data object DoubleTapHoverboard : PlayerCommand()
}

data class FinishedRunResult(
    val mode: GameMode,
    val districtId: String,
    val characterId: String,
    val score: Int,
    val coins: Int,
    val distanceMeters: Int,
    val obstaclesDodged: Int,
    val powerUpsCollected: Int,
    val hoverboardsUsed: Int,
    val tourStageCompleted: Int?,
    val dailyChallengeCompleted: Boolean
)

/**
 * Central real-time 60 FPS gameplay coordinator shared safely between
 * the OpenGL render thread and Jetpack Compose UI.
 */
class GameManager(
    private val audioManager: AudioManager
) {
    val worldLock = Any()

    val player = PlayerController()
    val powerUpManager = PowerUpManager()
    val obstacleSpawner = ObstacleSpawner()
    val coinSpawner = CoinSpawner()

    val obstacles = ArrayList<ObstacleEntity>(48)
    val coins = ArrayList<CoinEntity>(160)
    val powerUps = ArrayList<PowerUpPickup>(12)
    val particles = Array(96) { Particle3D() }
    val sceneryProps = ArrayList<SceneryProp>(48)

    @Volatile var phase: PlayPhase = PlayPhase.HOME_PREVIEW
    @Volatile var currentMode: GameMode = GameMode.ENDLESS
    @Volatile var currentDistrict: DistrictSpec = GameCatalog.districts.first()
    @Volatile var currentCharacter: CharacterSpec = GameCatalog.characters.first()
    @Volatile var currentOutfit: CharacterOutfit = GameCatalog.characters.first().outfits.first()
    @Volatile var currentHoverboard: HoverboardSpec = GameCatalog.hoverboards.first()
    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH
    @Volatile var currentTourStage: CityTourStage? = null

    @Volatile var baseMultiplier: Int = 1
    @Volatile var availableHoverboardCharges: Int = 5
    @Volatile var trackScrollOffset: Float = 0f
    @Volatile var cameraShakeTime: Float = 0f
    @Volatile var cameraShakeIntensity: Float = 0f
    @Volatile var worldTime: Float = 0f
    @Volatile var homeCameraBlend: Float = 0f // 0 = home showcase, 1 = gameplay chase cam

    var forwardSpeed: Float = 24f
        private set
    private var distanceFloat: Float = 0f
    private var scoreFloat: Float = 0f
    private var runCoins: Int = 0
    private var obstaclesDodged: Int = 0
    private var timeTrialSec: Float = 60f
    private var bannerMessage: String? = null
    private var bannerTimer: Float = 0f
    private var reviveCount: Int = 0
    private var hudEmitAccum: Float = 0f
    private var tourGoalAwarded: Boolean = false
    private var runFinishedCallbackSent: Boolean = false

    private val commandQueue = ConcurrentLinkedQueue<PlayerCommand>()

    private val _hudState = MutableStateFlow(RunHudSnapshot())
    val hudState: StateFlow<RunHudSnapshot> = _hudState.asStateFlow()

    var onRunEnded: ((FinishedRunResult) -> Unit)? = null
    var onHoverboardConsumed: (() -> Unit)? = null

    init {
        synchronized(worldLock) {
            populateScenery(currentDistrict)
        }
    }

    fun syncLoadout(
        character: CharacterSpec,
        outfit: CharacterOutfit,
        hoverboard: HoverboardSpec,
        district: DistrictSpec,
        characterLevel: Int,
        playerLevel: Int,
        powerUpUpgrades: Map<String, Int>,
        hoverboardCharges: Int,
        quality: GraphicsQuality
    ) {
        synchronized(worldLock) {
            val districtChanged = currentDistrict.id != district.id
            currentCharacter = character
            currentOutfit = outfit
            currentHoverboard = hoverboard
            currentDistrict = district
            graphicsQuality = quality
            availableHoverboardCharges = hoverboardCharges
            baseMultiplier = (1 + (playerLevel - 1) / 2 + (characterLevel - 1)).coerceAtLeast(1)
            powerUpManager.upgradeLevels = powerUpUpgrades
            powerUpManager.activeHoverboard = hoverboard
            powerUpManager.activeCharacterId = character.id
            if (districtChanged && phase == PlayPhase.HOME_PREVIEW) {
                populateScenery(district)
            }
        }
        emitHud(force = true)
    }

    fun startRun(
        mode: GameMode,
        district: DistrictSpec,
        tourStage: CityTourStage? = null
    ) {
        synchronized(worldLock) {
            commandQueue.clear()
            currentMode = mode
            currentDistrict = district
            currentTourStage = tourStage
            obstacles.clear()
            coins.clear()
            powerUps.clear()
            particles.forEach { it.active = false }
            populateScenery(district)

            player.resetForRun()
            powerUpManager.reset()

            val seed = if (mode == GameMode.DAILY_CHALLENGE) {
                System.currentTimeMillis() / 86_400_000L
            } else null
            obstacleSpawner.reset(seed)

            forwardSpeed = when (mode) {
                GameMode.TIME_TRIAL -> 30f
                GameMode.DAILY_CHALLENGE -> 28f
                else -> 24.5f
            }
            distanceFloat = 0f
            scoreFloat = 0f
            runCoins = 0
            obstaclesDodged = 0
            timeTrialSec = 60f
            reviveCount = 0
            tourGoalAwarded = false
            runFinishedCallbackSent = false
            cameraShakeTime = 0f
            phase = PlayPhase.PLAYING

            showBanner(
                when (mode) {
                    GameMode.CITY_TOUR -> "STAGE ${tourStage?.stageNumber ?: 1}: ${tourStage?.title ?: district.name}"
                    GameMode.DAILY_CHALLENGE -> "DAILY CHALLENGE — 2X XP!"
                    GameMode.TIME_TRIAL -> "60s TURBO BLITZ — GO!"
                    GameMode.ENDLESS -> "${district.name.uppercase()} — DASH!"
                }
            )
        }
        audioManager.playButtonTap()
        emitHud(force = true)
    }

    fun returnToHomePreview() {
        synchronized(worldLock) {
            commandQueue.clear()
            obstacles.clear()
            coins.clear()
            powerUps.clear()
            particles.forEach { it.active = false }
            player.resetForHome()
            powerUpManager.reset()
            phase = PlayPhase.HOME_PREVIEW
            bannerMessage = null
        }
        emitHud(force = true)
    }

    fun pauseGame() {
        synchronized(worldLock) {
            if (phase == PlayPhase.PLAYING) {
                phase = PlayPhase.PAUSED
            }
        }
        emitHud(force = true)
    }

    fun resumeGame() {
        synchronized(worldLock) {
            if (phase == PlayPhase.PAUSED) {
                phase = PlayPhase.PLAYING
            }
        }
        audioManager.playButtonTap()
        emitHud(force = true)
    }

    fun enqueueCommand(cmd: PlayerCommand) {
        if (phase == PlayPhase.PLAYING) {
            commandQueue.offer(cmd)
        }
    }

    fun executeRevive() {
        synchronized(worldLock) {
            if (phase != PlayPhase.REVIVE_PROMPT) return
            reviveCount++
            clearObstaclesInBlastRadius()
            player.reviveBoost()
            phase = PlayPhase.PLAYING
            showBanner("BACK IN ACTION!")
            spawnBurst(player.laneMovement.currentX, 1.3f, 0f, 0f, 0.92f, 1f, 22)
        }
        audioManager.playPowerUp()
        emitHud(force = true)
    }

    fun declineReviveAndFinish() {
        val result: FinishedRunResult?
        synchronized(worldLock) {
            phase = PlayPhase.GAME_OVER
            result = buildFinishedResultIfNeeded()
        }
        emitHud(force = true)
        result?.let { onRunEnded?.invoke(it) }
    }

    fun markRunPostSummary(earnedXp: Int, isNewBest: Boolean, doubleCoinsClaimed: Boolean = false) {
        _hudState.value = _hudState.value.copy(
            lastEarnedXp = earnedXp,
            isNewHighScore = isNewBest,
            doubleCoinsClaimed = doubleCoinsClaimed
        )
    }

    /**
     * Called once per frame on the OpenGL render thread.
     */
    fun stepFrame(rawDt: Float) {
        val dt = rawDt.coerceIn(0.001f, 0.05f)
        var finishedResult: FinishedRunResult? = null

        synchronized(worldLock) {
            worldTime += dt
            val targetBlend = if (phase == PlayPhase.HOME_PREVIEW) 0f else 1f
            homeCameraBlend += (targetBlend - homeCameraBlend) * (dt * 6f).coerceAtMost(1f)

            if (bannerTimer > 0f) {
                bannerTimer = (bannerTimer - dt).coerceAtLeast(0f)
                if (bannerTimer <= 0f) bannerMessage = null
            }

            if (cameraShakeTime > 0f) {
                cameraShakeTime = (cameraShakeTime - dt).coerceAtLeast(0f)
            }

            if (phase == PlayPhase.HOME_PREVIEW) {
                player.update(dt, 0f, false, false, false, false, {}, {}, {})
                trackScrollOffset = (trackScrollOffset + dt * 4.5f) % 40f
                updateSnowParticles(dt, 6f)
                return
            }

            if (phase == PlayPhase.PAUSED || phase == PlayPhase.REVIVE_PROMPT || phase == PlayPhase.GAME_OVER) {
                if (phase == PlayPhase.REVIVE_PROMPT || phase == PlayPhase.GAME_OVER) {
                    player.update(dt, 0f, false, false, false, false, {}, {}, {})
                    updateParticles(dt, 0f)
                }
                return
            }

            // --- ACTIVE PLAYING LOOP ---
            processQueuedCommands()

            // Progressive speed scaling up to exciting high-speed limit
            val speedCap = when (currentMode) {
                GameMode.TIME_TRIAL -> 54f
                GameMode.DAILY_CHALLENGE -> 52f
                else -> 48f
            }
            forwardSpeed = (forwardSpeed + dt * 0.42f).coerceAtMost(speedCap)
            val effectiveSpeed = forwardSpeed * powerUpManager.speedMultiplier()
            val dz = effectiveSpeed * dt

            trackScrollOffset = (trackScrollOffset + dz) % 40f
            distanceFloat += dz * 0.42f

            // Score calculation (including character & power-up multipliers)
            val charScoreFactor = when (currentCharacter.id) {
                "zara" -> 1.10f
                "nova" -> 1.20f
                else -> 1.0f
            }
            val totalMult = baseMultiplier * powerUpManager.scoreMultiplierFactor()
            scoreFloat += dz * 1.45f * totalMult * charScoreFactor

            // Power-up timers
            powerUpManager.update(dt)

            // Spawn upcoming obstacles, coins, power-ups
            obstacleSpawner.advanceCursor(dz)
            obstacleSpawner.updateAndSpawn(
                obstacles = obstacles,
                coins = coins,
                powerUps = powerUps,
                coinSpawner = coinSpawner,
                districtStyle = currentDistrict.style,
                drawDistance = graphicsQuality.drawDistance,
                forwardSpeed = effectiveSpeed,
                jetpackActive = powerUpManager.isActive(PowerUpType.JETPACK)
            )

            // Advance scenery props & recycle seamlessly
            updateScenery(dz)

            // Update obstacles & find ground support (train roofs!)
            var supportY = 0f
            val px = player.laneMovement.currentX
            val pHalfW = player.playerHalfWidth

            val obsIter = obstacles.iterator()
            while (obsIter.hasNext()) {
                val obs = obsIter.next()
                if (!obs.active) {
                    obsIter.remove()
                    continue
                }
                obs.z += dz + obs.extraSpeed * dt

                if (obs.type == ObstacleType.MOVING_OBSTACLE) {
                    obs.oscPhase += obs.oscSpeed * dt
                    obs.x = sin(obs.oscPhase) * LaneMovement.LANE_WIDTH
                }

                // Check ramp ascent or walkable roof underneath player
                val dx = abs(px - obs.x)
                val dzObs = abs(obs.z)
                if (obs.type.roofWalkable && dx < (obs.type.halfWidth + pHalfW * 0.65f) && dzObs < obs.type.halfLength) {
                    val roofTop = if (obs.type == ObstacleType.RAMP_TRAIN) {
                        val frontEdge = obs.z + obs.type.halfLength
                        val rampLength = 4.0f
                        if (frontEdge in 0f..rampLength) {
                            val t = (frontEdge / rampLength).coerceIn(0f, 1f)
                            t * obs.type.height
                        } else {
                            obs.type.height
                        }
                    } else {
                        obs.type.height
                    }

                    // If player is above roof or climbing ramp, treat roof as walkable surface
                    if (player.y >= roofTop - 0.85f || (obs.type == ObstacleType.RAMP_TRAIN && obs.z + obs.type.halfLength <= 3.6f)) {
                        supportY = maxOf(supportY, roofTop)
                    }
                }

                if (!obs.passedPlayer && obs.z > 2.2f) {
                    obs.passedPlayer = true
                    obstaclesDodged++
                }

                if (obs.z > 18f) {
                    obsIter.remove()
                }
            }
            player.groundY = supportY

            // Update player physics & animation
            val fastSnap = currentCharacter.id == "sora"
            player.update(
                dt = dt,
                forwardSpeed = effectiveSpeed,
                jetpackActive = powerUpManager.isActive(PowerUpType.JETPACK),
                hoverboardActive = powerUpManager.isActive(PowerUpType.HOVERBOARD),
                superJump = powerUpManager.hasSuperJump(),
                fastLaneSnap = fastSnap,
                onJumpExecuted = {
                    audioManager.playJump()
                    spawnBurst(player.laneMovement.currentX, player.y + 0.2f, 0f, 0.2f, 0.9f, 1f, 8)
                },
                onSlideExecuted = {
                    audioManager.playSlide()
                },
                onFootstep = {
                    audioManager.playFootstep()
                }
            )

            // Jetpack & Hoverboard trail particles
            if (powerUpManager.isActive(PowerUpType.JETPACK)) {
                spawnTrailParticle(px - 0.26f, player.y + 0.55f, 0.4f, 1f, 0.55f, 0.1f, 0.28f)
                spawnTrailParticle(px + 0.26f, player.y + 0.55f, 0.4f, 1f, 0.82f, 0.2f, 0.24f)
            } else if (powerUpManager.isActive(PowerUpType.HOVERBOARD)) {
                val c = currentHoverboard.primaryRgb
                spawnTrailParticle(px, player.y + 0.15f, 0.65f, c[0], c[1], c[2], 0.22f)
            }

            // Update & collect coins (with Magnet pull!)
            updateCoins(dt, dz)

            // Update & collect Power-Up pickups
            updatePowerUpPickups(dz)

            // Obstacle Collision Detection (skipped during Jetpack or invulnerability)
            if (!powerUpManager.isActive(PowerUpType.JETPACK) && player.invulnerableTimer <= 0f) {
                checkObstacleCollisions()
            }

            // Snow & active particles
            updateSnowParticles(dt, effectiveSpeed)
            updateParticles(dt, dz)

            // Mode-specific win/end conditions
            if (currentMode == GameMode.TIME_TRIAL) {
                timeTrialSec = (timeTrialSec - dt).coerceAtLeast(0f)
                if (timeTrialSec <= 0f) {
                    showBanner("TIME'S UP! AWESOME RUN!")
                    phase = PlayPhase.GAME_OVER
                    audioManager.playVictory()
                    finishedResult = buildFinishedResultIfNeeded()
                }
            } else if (currentMode == GameMode.CITY_TOUR && !tourGoalAwarded) {
                val stage = currentTourStage
                if (stage != null && currentTourProgressValue(stage) >= stage.targetValue) {
                    tourGoalAwarded = true
                    showBanner("STAGE ${stage.stageNumber} CLEARED! +${stage.rewardCoins} COINS!")
                    audioManager.playVictory()
                    spawnBurst(px, player.y + 1.5f, 0f, 1f, 0.85f, 0.2f, 26)
                }
            }

            hudEmitAccum += dt
            if (hudEmitAccum >= 0.05f || finishedResult != null) {
                hudEmitAccum = 0f
                emitHud(force = true)
            }
        }

        finishedResult?.let { onRunEnded?.invoke(it) }
    }

    private fun processQueuedCommands() {
        while (true) {
            val cmd = commandQueue.poll() ?: break
            when (cmd) {
                PlayerCommand.SwipeLeft -> {
                    if (player.laneMovement.moveLeft()) {
                        audioManager.playLaneSwitch()
                    }
                }
                PlayerCommand.SwipeRight -> {
                    if (player.laneMovement.moveRight()) {
                        audioManager.playLaneSwitch()
                    }
                }
                PlayerCommand.SwipeUp -> player.requestJump()
                PlayerCommand.SwipeDown -> player.requestSlide()
                PlayerCommand.DoubleTapHoverboard -> activateHoverboardIfPossible()
            }
        }
    }

    private fun activateHoverboardIfPossible() {
        if (powerUpManager.isActive(PowerUpType.HOVERBOARD) || powerUpManager.isActive(PowerUpType.JETPACK)) return
        if (availableHoverboardCharges <= 0) {
            showBanner("NO HOVERBOARDS LEFT — VISIT SHOP!")
            return
        }
        availableHoverboardCharges = (availableHoverboardCharges - 1).coerceAtLeast(0)
        powerUpManager.activate(PowerUpType.HOVERBOARD, countAsPickup = false)
        audioManager.playHoverboard()
        val c = currentHoverboard.primaryRgb
        spawnBurst(player.laneMovement.currentX, player.y + 0.5f, 0f, c[0], c[1], c[2], 18)
        showBanner("${currentHoverboard.name.uppercase()} ACTIVE!")
        onHoverboardConsumed?.invoke()
        emitHud(force = true)
    }

    private fun updateCoins(dt: Float, dz: Float) {
        val magnetOn = powerUpManager.isActive(PowerUpType.MAGNET)
        val px = player.laneMovement.currentX
        val py = player.y + 0.9f
        val coinMult = powerUpManager.coinValueMultiplier()

        val iter = coins.iterator()
        while (iter.hasNext()) {
            val coin = iter.next()
            if (coin.collected) {
                iter.remove()
                continue
            }
            coin.z += dz

            if (magnetOn && coin.z > -20f && coin.z < 5f) {
                coin.magnetized = true
            }
            if (coin.magnetized) {
                val dx = px - coin.x
                val dy = py - coin.y
                val dzC = 0f - coin.z
                val dist = sqrt(dx * dx + dy * dy + dzC * dzC).coerceAtLeast(0.01f)
                val pullSpeed = 42f * dt
                coin.x += (dx / dist) * pullSpeed
                coin.y += (dy / dist) * pullSpeed
                coin.z += (dzC / dist) * pullSpeed
            }

            val hitDx = abs(coin.x - px)
            val hitDy = abs(coin.y - py)
            val hitDz = abs(coin.z)
            if (hitDx < 1.05f && hitDy < 1.25f && hitDz < 1.15f) {
                coin.collected = true
                runCoins += coinMult
                scoreFloat += 25f * baseMultiplier * powerUpManager.scoreMultiplierFactor()
                audioManager.playCoin()
                spawnBurst(coin.x, coin.y, coin.z, 1.0f, 0.84f, 0.16f, 5)
                iter.remove()
                continue
            }

            if (coin.z > 14f) {
                iter.remove()
            }
        }
    }

    private fun updatePowerUpPickups(dz: Float) {
        val px = player.laneMovement.currentX
        val py = player.y + 0.95f
        val iter = powerUps.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            if (p.collected) {
                iter.remove()
                continue
            }
            p.z += dz
            if (abs(p.x - px) < 1.1f && abs(p.y - py) < 1.4f && abs(p.z) < 1.3f) {
                p.collected = true
                powerUpManager.activate(p.type, countAsPickup = true)
                audioManager.playPowerUp()
                spawnBurst(p.x, p.y, p.z, p.type.rgb[0], p.type.rgb[1], p.type.rgb[2], 18)
                showBanner("${p.type.title.uppercase()}!")
                if (p.type == PowerUpType.JETPACK) {
                    coinSpawner.spawnJetpackSkyRibbon(coins)
                }
                iter.remove()
                continue
            }
            if (p.z > 14f) iter.remove()
        }
    }

    private fun checkObstacleCollisions() {
        val px = player.laneMovement.currentX
        val pBottom = player.y
        val pTop = player.y + player.playerHeight
        val pHalfW = player.playerHalfWidth
        val pHalfZ = 0.42f

        for (obs in obstacles) {
            if (!obs.active) continue
            val dzObs = abs(obs.z)
            if (dzObs > obs.type.halfLength + pHalfZ) continue

            val dx = abs(px - obs.x)
            if (dx > obs.type.halfWidth + pHalfW) continue

            // Check ramp forgiveness (front of ramp train is climbable!)
            if (obs.type == ObstacleType.RAMP_TRAIN) {
                val frontEdge = obs.z + obs.type.halfLength
                if (frontEdge <= 4.1f || pBottom >= obs.type.height - 0.85f) {
                    continue
                }
            }

            // Check walkable roof clearance
            if (obs.type.roofWalkable && pBottom >= obs.type.height - 0.72f) {
                continue
            }

            // Check overhead sign slide clearance
            if (obs.type == ObstacleType.OVERHEAD_SIGN && pTop <= obs.type.minClearY + 0.12f) {
                continue
            }

            // Check jumping over low barrier / roadblock
            if (pBottom >= obs.type.height - 0.16f) {
                continue
            }

            // Collision occurred! First check Shield or Hoverboard protection
            if (powerUpManager.isActive(PowerUpType.SHIELD)) {
                powerUpManager.consume(PowerUpType.SHIELD)
                clearObstaclesInBlastRadius()
                player.invulnerableTimer = 1.25f
                triggerCameraShake(0.32f, 0.35f)
                audioManager.playShieldBreak()
                spawnBurst(px, pBottom + 1f, 0f, 0.49f, 0.30f, 1f, 24)
                showBanner("SHIELD SAVED YOU!")
                return
            }

            if (powerUpManager.isActive(PowerUpType.HOVERBOARD)) {
                powerUpManager.consume(PowerUpType.HOVERBOARD)
                clearObstaclesInBlastRadius()
                player.invulnerableTimer = 1.35f
                triggerCameraShake(0.35f, 0.42f)
                audioManager.playShieldBreak()
                val c = currentHoverboard.primaryRgb
                spawnBurst(px, pBottom + 0.9f, 0f, c[0], c[1], c[2], 26)
                showBanner("HOVERBOARD CRASH BLAST!")
                return
            }

            // Side-scrape stumble forgiveness on long trains if moving laterally into the side
            val isSideScrape = obs.type.roofWalkable &&
                obs.z < obs.type.halfLength - 1.2f &&
                dx > obs.type.halfWidth * 0.65f
            if (isSideScrape) {
                val fatal = player.triggerStumble()
                if (!fatal) {
                    triggerCameraShake(0.24f, 0.25f)
                    audioManager.playCrash()
                    spawnBurst(px, pBottom + 1f, 0f, 1f, 0.4f, 0.2f, 12)
                    showBanner("WATCH THE RAILS!")
                    return
                }
            }

            // Fatal crash -> enter Revive Prompt (if revives remaining) or Game Over
            player.triggerCrash()
            triggerCameraShake(0.45f, 0.55f)
            audioManager.playCrash()
            spawnBurst(px, pBottom + 1.1f, 0f, 1f, 0.32f, 0.18f, 28)

            if (reviveCount < 2) {
                phase = PlayPhase.REVIVE_PROMPT
            } else {
                phase = PlayPhase.GAME_OVER
                val result = buildFinishedResultIfNeeded()
                emitHud(force = true)
                result?.let { onRunEnded?.invoke(it) }
                return
            }
            emitHud(force = true)
            return
        }
    }

    private fun clearObstaclesInBlastRadius() {
        val iter = obstacles.iterator()
        while (iter.hasNext()) {
            val obs = iter.next()
            if (obs.z > -28f && obs.z < 10f) {
                spawnBurst(obs.x, 1.4f, obs.z, 1f, 0.72f, 0.2f, 8)
                iter.remove()
            }
        }
    }

    private fun triggerCameraShake(duration: Float, intensity: Float) {
        cameraShakeTime = duration
        cameraShakeIntensity = intensity
    }

    private fun showBanner(message: String) {
        bannerMessage = message
        bannerTimer = 2.4f
    }

    private fun populateScenery(district: DistrictSpec) {
        sceneryProps.clear()
        val countPerSide = 16
        val spacing = 12f
        for (i in 0 until countPerSide) {
            val z = 12f - i * spacing
            for (side in listOf(-1, 1)) {
                sceneryProps.add(
                    SceneryProp(
                        side = side,
                        z = z,
                        width = 4.2f + Random.nextFloat() * 3.6f,
                        height = if (district.isBridge) 5f + Random.nextFloat() * 9f else 9f + Random.nextFloat() * 14f,
                        depth = 6.5f + Random.nextFloat() * 3.5f,
                        xOffset = 7.4f + Random.nextFloat() * 2.4f,
                        colorIndex = Random.nextInt(4),
                        hasBillboard = Random.nextFloat() < 0.35f,
                        isTree = district.hasSnow && Random.nextFloat() < 0.45f
                    )
                )
            }
        }
    }

    private fun updateScenery(dz: Float) {
        val farResetZ = -(graphicsQuality.drawDistance + 18f)
        for (prop in sceneryProps) {
            prop.z += dz
            if (prop.z > 20f) {
                prop.z += farResetZ - 20f
                prop.height = if (currentDistrict.isBridge) 5f + Random.nextFloat() * 9f else 9f + Random.nextFloat() * 14f
                prop.colorIndex = Random.nextInt(4)
                prop.hasBillboard = Random.nextFloat() < 0.35f
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        val limit = graphicsQuality.maxParticles
        var spawned = 0
        for (i in 0 until limit) {
            if (spawned >= count) break
            val p = particles[i]
            if (!p.active) {
                p.active = true
                p.x = x
                p.y = y
                p.z = z
                p.vx = (Random.nextFloat() - 0.5f) * 8f
                p.vy = 2.0f + Random.nextFloat() * 6f
                p.vz = (Random.nextFloat() - 0.5f) * 6f
                p.size = 0.16f + Random.nextFloat() * 0.18f
                p.r = r
                p.g = g
                p.b = b
                p.maxLife = 0.32f + Random.nextFloat() * 0.28f
                p.life = p.maxLife
                spawned++
            }
        }
    }

    private fun spawnTrailParticle(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, size: Float) {
        val limit = graphicsQuality.maxParticles
        for (i in 0 until limit) {
            val p = particles[i]
            if (!p.active) {
                p.active = true
                p.x = x + (Random.nextFloat() - 0.5f) * 0.22f
                p.y = y
                p.z = z
                p.vx = (Random.nextFloat() - 0.5f) * 1.2f
                p.vy = -1.5f + Random.nextFloat() * 1.0f
                p.vz = 7.5f
                p.size = size
                p.r = r
                p.g = g
                p.b = b
                p.maxLife = 0.24f
                p.life = p.maxLife
                return
            }
        }
    }

    private fun updateSnowParticles(dt: Float, speed: Float) {
        if (!currentDistrict.hasSnow) return
        val limit = graphicsQuality.maxParticles
        var activeSnow = 0
        for (i in 0 until limit) {
            if (particles[i].active) activeSnow++
        }
        if (activeSnow < limit / 2) {
            for (i in 0 until limit) {
                val p = particles[i]
                if (!p.active) {
                    p.active = true
                    p.x = (Random.nextFloat() - 0.5f) * 18f
                    p.y = 7f + Random.nextFloat() * 7f
                    p.z = -5f - Random.nextFloat() * 48f
                    p.vx = -0.8f + Random.nextFloat() * 1.6f
                    p.vy = -3.4f - Random.nextFloat() * 1.6f
                    p.vz = speed * 0.65f
                    p.size = 0.12f + Random.nextFloat() * 0.10f
                    p.r = 0.94f
                    p.g = 0.97f
                    p.b = 1.0f
                    p.maxLife = 2.4f
                    p.life = p.maxLife
                    break
                }
            }
        }
        if (phase == PlayPhase.HOME_PREVIEW) {
            updateParticles(dt, 0f)
        }
    }

    private fun updateParticles(dt: Float, dz: Float) {
        val limit = particles.size
        for (i in 0 until limit) {
            val p = particles[i]
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f || p.y < -1f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt + dz * 0.25f
        }
    }

    private fun currentTourProgressValue(stage: CityTourStage): Int = when (stage.goalType) {
        TourGoalType.DISTANCE -> distanceFloat.toInt()
        TourGoalType.COINS -> runCoins
        TourGoalType.SCORE -> scoreFloat.toInt()
        TourGoalType.DODGES -> obstaclesDodged
    }

    private fun buildFinishedResultIfNeeded(): FinishedRunResult? {
        if (runFinishedCallbackSent) return null
        runFinishedCallbackSent = true
        val charCoinFactor = when (currentCharacter.id) {
            "maya" -> 1.05f
            "nova" -> 1.20f
            else -> 1.0f
        }
        val finalCoins = (runCoins * charCoinFactor).toInt()
        val stageCleared = if (currentMode == GameMode.CITY_TOUR && tourGoalAwarded) {
            currentTourStage?.stageNumber
        } else null
        return FinishedRunResult(
            mode = currentMode,
            districtId = currentDistrict.id,
            characterId = currentCharacter.id,
            score = scoreFloat.toInt(),
            coins = finalCoins,
            distanceMeters = distanceFloat.toInt(),
            obstaclesDodged = obstaclesDodged,
            powerUpsCollected = powerUpManager.totalCollectedThisRun,
            hoverboardsUsed = powerUpManager.hoverboardsUsedThisRun,
            tourStageCompleted = stageCleared,
            dailyChallengeCompleted = currentMode == GameMode.DAILY_CHALLENGE && distanceFloat >= 350f
        )
    }

    private fun emitHud(force: Boolean = false) {
        if (!force) return
        val stage = currentTourStage
        val tourGoalLabel = if (currentMode == GameMode.CITY_TOUR && stage != null) {
            val cur = currentTourProgressValue(stage).coerceAtMost(stage.targetValue)
            "Stage ${stage.stageNumber}: $cur / ${stage.targetValue} ${stage.goalType.unitLabel}"
        } else ""
        val tourProgress = if (currentMode == GameMode.CITY_TOUR && stage != null && stage.targetValue > 0) {
            (currentTourProgressValue(stage).toFloat() / stage.targetValue.toFloat()).coerceIn(0f, 1f)
        } else 0f

        _hudState.value = _hudState.value.copy(
            phase = phase,
            mode = currentMode,
            score = scoreFloat.toInt(),
            coins = runCoins,
            distanceMeters = distanceFloat.toInt(),
            obstaclesDodged = obstaclesDodged,
            multiplier = baseMultiplier * powerUpManager.scoreMultiplierFactor(),
            speedKmh = (forwardSpeed * powerUpManager.speedMultiplier() * 2.6f).toInt(),
            activePowerUps = powerUpManager.activeUiList(),
            hoverboardCharges = availableHoverboardCharges,
            timeTrialRemainingSec = timeTrialSec,
            tourGoalLabel = tourGoalLabel,
            tourProgress = tourProgress,
            tourCompleted = tourGoalAwarded,
            bannerMessage = bannerMessage,
            stumbleWarning = player.stumbleTimer > 0f,
            reviveUsedCount = reviveCount
        )
    }
}
