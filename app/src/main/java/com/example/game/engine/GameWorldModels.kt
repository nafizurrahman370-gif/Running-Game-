package com.example.game.engine

import com.example.game.model.GameMode
import com.example.game.model.PowerUpType

enum class PlayPhase {
    HOME_PREVIEW,
    PLAYING,
    PAUSED,
    REVIVE_PROMPT,
    GAME_OVER
}

enum class PlayerAnimState {
    IDLE,
    RUNNING,
    JUMPING,
    SLIDING,
    JETPACK,
    HOVERBOARD,
    CRASHED
}

enum class ObstacleType(
    val halfWidth: Float,
    val height: Float,
    val halfLength: Float,
    val minClearY: Float = 0f,
    val roofWalkable: Boolean = false
) {
    STATIONARY_TRAIN(halfWidth = 1.02f, height = 2.65f, halfLength = 6.2f, roofWalkable = true),
    RAMP_TRAIN(halfWidth = 1.02f, height = 2.65f, halfLength = 7.4f, roofWalkable = true),
    MOVING_TRAIN(halfWidth = 1.02f, height = 2.65f, halfLength = 6.5f, roofWalkable = true),
    LOW_BARRIER(halfWidth = 0.96f, height = 1.15f, halfLength = 0.45f),
    ROADBLOCK(halfWidth = 1.04f, height = 1.95f, halfLength = 0.65f),
    TRAFFIC_VEHICLE(halfWidth = 0.96f, height = 1.90f, halfLength = 2.6f, roofWalkable = true),
    TUNNEL_OBSTACLE(halfWidth = 0.80f, height = 3.60f, halfLength = 0.95f),
    MOVING_OBSTACLE(halfWidth = 0.78f, height = 1.45f, halfLength = 0.75f),
    OVERHEAD_SIGN(halfWidth = 1.05f, height = 3.20f, halfLength = 0.55f, minClearY = 1.18f)
}

class ObstacleEntity(
    var id: Int = 0,
    var type: ObstacleType = ObstacleType.LOW_BARRIER,
    var lane: Int = 0, // -1, 0, 1
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = -100f,
    var extraSpeed: Float = 0f,
    var oscPhase: Float = 0f,
    var oscSpeed: Float = 0f,
    var colorVariant: Int = 0,
    var passedPlayer: Boolean = false,
    var active: Boolean = true
)

class CoinEntity(
    var x: Float = 0f,
    var y: Float = 1.0f,
    var z: Float = -50f,
    var collected: Boolean = false,
    var magnetized: Boolean = false
)

class PowerUpPickup(
    var type: PowerUpType = PowerUpType.MAGNET,
    var lane: Int = 0,
    var x: Float = 0f,
    var y: Float = 1.25f,
    var z: Float = -80f,
    var collected: Boolean = false
)

class Particle3D(
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var size: Float = 0.2f,
    var r: Float = 1f,
    var g: Float = 1f,
    var b: Float = 1f,
    var life: Float = 0f,
    var maxLife: Float = 0.5f,
    var active: Boolean = false
)

class SceneryProp(
    var side: Int = -1, // -1 left, +1 right
    var z: Float = -100f,
    var width: Float = 5f,
    var height: Float = 14f,
    var depth: Float = 7f,
    var xOffset: Float = 8.5f,
    var colorIndex: Int = 0,
    var hasBillboard: Boolean = false,
    var isTree: Boolean = false
)

data class ActivePowerUpUi(
    val type: PowerUpType,
    val remainingSec: Float,
    val maxSec: Float
)

data class RunHudSnapshot(
    val phase: PlayPhase = PlayPhase.HOME_PREVIEW,
    val mode: GameMode = GameMode.ENDLESS,
    val score: Int = 0,
    val coins: Int = 0,
    val distanceMeters: Int = 0,
    val obstaclesDodged: Int = 0,
    val multiplier: Int = 1,
    val speedKmh: Int = 45,
    val activePowerUps: List<ActivePowerUpUi> = emptyList(),
    val hoverboardCharges: Int = 5,
    val timeTrialRemainingSec: Float = 60f,
    val tourGoalLabel: String = "",
    val tourProgress: Float = 0f,
    val tourCompleted: Boolean = false,
    val bannerMessage: String? = null,
    val stumbleWarning: Boolean = false,
    val reviveUsedCount: Int = 0,
    val lastEarnedXp: Int = 0,
    val isNewHighScore: Boolean = false,
    val doubleCoinsClaimed: Boolean = false
)
