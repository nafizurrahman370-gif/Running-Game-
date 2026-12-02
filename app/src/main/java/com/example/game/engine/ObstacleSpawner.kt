package com.example.game.engine

import com.example.game.model.DistrictStyle
import com.example.game.model.PowerUpType
import kotlin.random.Random

/**
 * Fair, guaranteed-solvable 3-lane obstacle & scenery chunk generator.
 * Produces moving trains, stationary ramp trains, barriers, roadblocks,
 * traffic vehicles, tunnel pillars, oscillating moving drones, and overhead signs.
 */
class ObstacleSpawner {

    private var nextObstacleId = 1
    private var nextChunkZ = -34f
    private var rng: Random = Random.Default

    fun reset(seed: Long? = null) {
        nextObstacleId = 1
        nextChunkZ = -34f
        rng = if (seed != null) Random(seed) else Random(System.nanoTime())
    }

    fun updateAndSpawn(
        obstacles: MutableList<ObstacleEntity>,
        coins: MutableList<CoinEntity>,
        powerUps: MutableList<PowerUpPickup>,
        coinSpawner: CoinSpawner,
        districtStyle: DistrictStyle,
        drawDistance: Float,
        forwardSpeed: Float,
        jetpackActive: Boolean
    ) {
        val spawnHorizon = -(drawDistance + 25f)
        while (nextChunkZ > spawnHorizon) {
            spawnChunk(
                zStart = nextChunkZ,
                obstacles = obstacles,
                coins = coins,
                powerUps = powerUps,
                coinSpawner = coinSpawner,
                districtStyle = districtStyle,
                forwardSpeed = forwardSpeed,
                jetpackActive = jetpackActive
            )
            val gap = (19f + forwardSpeed * 0.25f).coerceIn(21f, 34f)
            nextChunkZ -= gap
        }
    }

    fun advanceCursor(deltaZ: Float) {
        nextChunkZ += deltaZ
    }

    private fun spawnChunk(
        zStart: Float,
        obstacles: MutableList<ObstacleEntity>,
        coins: MutableList<CoinEntity>,
        powerUps: MutableList<PowerUpPickup>,
        coinSpawner: CoinSpawner,
        districtStyle: DistrictStyle,
        forwardSpeed: Float,
        jetpackActive: Boolean
    ) {
        val lanes = listOf(-1, 0, 1).shuffled(rng)
        val openLane = lanes[0]
        val secondLane = lanes[1]
        val thirdLane = lanes[2]

        val pattern = rng.nextInt(10)
        when (pattern) {
            0, 1 -> {
                // Classic dual train corridor with ramp access on one train & coins on roof!
                val useRamp = rng.nextBoolean()
                val typeA = if (useRamp) ObstacleType.RAMP_TRAIN else ObstacleType.STATIONARY_TRAIN
                addObstacle(obstacles, typeA, secondLane, zStart, colorVariant = rng.nextInt(4))
                if (useRamp) {
                    coinSpawner.spawnLine(coins, secondLane, zStart + 4f, zStart - 6f, y = 3.65f, count = 6)
                }

                // Moving oncoming train in third lane!
                addObstacle(
                    obstacles,
                    ObstacleType.MOVING_TRAIN,
                    thirdLane,
                    zStart - 8f,
                    extraSpeed = 12f + forwardSpeed * 0.22f,
                    colorVariant = rng.nextInt(4)
                )

                // Open lane has coins or low jumpable barrier with coin arc
                if (rng.nextBoolean()) {
                    addObstacle(obstacles, ObstacleType.LOW_BARRIER, openLane, zStart, colorVariant = rng.nextInt(3))
                    coinSpawner.spawnJumpArc(coins, openLane, zStart)
                } else {
                    coinSpawner.spawnLine(coins, openLane, zStart + 5f, zStart - 7f, y = 1.05f, count = 6)
                }
            }

            2, 3 -> {
                // Overhead sign + low barrier rhythm slalom!
                addObstacle(obstacles, ObstacleType.OVERHEAD_SIGN, openLane, zStart, colorVariant = rng.nextInt(3))
                coinSpawner.spawnLine(coins, openLane, zStart + 4f, zStart - 4f, y = 0.65f, count = 5)

                addObstacle(obstacles, ObstacleType.LOW_BARRIER, secondLane, zStart, colorVariant = rng.nextInt(3))
                coinSpawner.spawnJumpArc(coins, secondLane, zStart)

                val tallType = when (districtStyle) {
                    DistrictStyle.UNDERGROUND_TUNNEL -> ObstacleType.TUNNEL_OBSTACLE
                    DistrictStyle.COLORFUL_STREETS, DistrictStyle.BRIDGES_ROOFTOPS -> ObstacleType.TRAFFIC_VEHICLE
                    else -> ObstacleType.ROADBLOCK
                }
                addObstacle(obstacles, tallType, thirdLane, zStart, colorVariant = rng.nextInt(4))
            }

            4, 5 -> {
                // City Traffic Convoy / Express Rail Wave
                val vehicleType = if (districtStyle == DistrictStyle.COLORFUL_STREETS || districtStyle == DistrictStyle.BRIDGES_ROOFTOPS) {
                    ObstacleType.TRAFFIC_VEHICLE
                } else {
                    ObstacleType.MOVING_TRAIN
                }
                addObstacle(
                    obstacles,
                    vehicleType,
                    secondLane,
                    zStart - 3f,
                    extraSpeed = if (vehicleType == ObstacleType.TRAFFIC_VEHICLE) 9f else 13f,
                    colorVariant = rng.nextInt(4)
                )
                addObstacle(obstacles, ObstacleType.ROADBLOCK, thirdLane, zStart + 2f, colorVariant = rng.nextInt(3))
                coinSpawner.spawnSlalom(coins, openLane, secondLane, zStart + 5f, zStart - 9f)
            }

            6 -> {
                // Moving side-to-side sweeping maintenance drone!
                addObstacle(
                    obstacles,
                    ObstacleType.MOVING_OBSTACLE,
                    0,
                    zStart,
                    oscPhase = rng.nextFloat() * 6.28f,
                    oscSpeed = 2.2f + rng.nextFloat() * 1.1f,
                    colorVariant = rng.nextInt(3)
                )
                coinSpawner.spawnLine(coins, openLane, zStart + 6f, zStart - 6f, y = 1.1f, count = 6)
            }

            7 -> {
                // Tunnel Pillar / Overhead Gantry Challenge
                addObstacle(obstacles, ObstacleType.TUNNEL_OBSTACLE, secondLane, zStart, colorVariant = 0)
                addObstacle(obstacles, ObstacleType.TUNNEL_OBSTACLE, thirdLane, zStart, colorVariant = 1)
                addObstacle(obstacles, ObstacleType.OVERHEAD_SIGN, openLane, zStart - 2f, colorVariant = 2)
                coinSpawner.spawnLine(coins, openLane, zStart + 5f, zStart - 7f, y = 0.65f, count = 6)
            }

            8 -> {
                // Train Ramp Double-Decker Chain!
                addObstacle(obstacles, ObstacleType.RAMP_TRAIN, openLane, zStart, colorVariant = rng.nextInt(4))
                coinSpawner.spawnLine(coins, openLane, zStart + 3f, zStart - 6f, y = 3.65f, count = 6)
                addObstacle(obstacles, ObstacleType.LOW_BARRIER, secondLane, zStart - 2f, colorVariant = 1)
                addObstacle(obstacles, ObstacleType.ROADBLOCK, thirdLane, zStart - 1f, colorVariant = 2)
            }

            else -> {
                // Speed Coin Bonus Runway with light dodging
                addObstacle(obstacles, ObstacleType.LOW_BARRIER, secondLane, zStart, colorVariant = 0)
                addObstacle(obstacles, ObstacleType.OVERHEAD_SIGN, thirdLane, zStart, colorVariant = 1)
                coinSpawner.spawnLine(coins, openLane, zStart + 6f, zStart - 8f, y = 1.05f, count = 7)
            }
        }

        // If Jetpack is currently active, also spawn high-altitude sky coin ribbons!
        if (jetpackActive) {
            val skyLane = rng.nextInt(-1, 2)
            coinSpawner.spawnLine(coins, skyLane, zStart + 6f, zStart - 12f, y = 6.95f, count = 8)
        }

        // Periodic Power-Up spawn (fair cadence every ~3–4 chunks)
        if (rng.nextFloat() < 0.24f) {
            val pickupPool = listOf(
                PowerUpType.MAGNET,
                PowerUpType.JETPACK,
                PowerUpType.SUPER_SNEAKERS,
                PowerUpType.MULTIPLIER,
                PowerUpType.SHIELD
            )
            val chosen = pickupPool[rng.nextInt(pickupPool.size)]
            val py = if (pattern == 8) 3.75f else 1.25f
            powerUps.add(
                PowerUpPickup(
                    type = chosen,
                    lane = openLane,
                    x = openLane * LaneMovement.LANE_WIDTH,
                    y = py,
                    z = zStart - 10f
                )
            )
        }
    }

    private fun addObstacle(
        obstacles: MutableList<ObstacleEntity>,
        type: ObstacleType,
        lane: Int,
        z: Float,
        extraSpeed: Float = 0f,
        oscPhase: Float = 0f,
        oscSpeed: Float = 0f,
        colorVariant: Int = 0
    ) {
        obstacles.add(
            ObstacleEntity(
                id = nextObstacleId++,
                type = type,
                lane = lane,
                x = lane * LaneMovement.LANE_WIDTH,
                y = 0f,
                z = z,
                extraSpeed = extraSpeed,
                oscPhase = oscPhase,
                oscSpeed = oscSpeed,
                colorVariant = colorVariant
            )
        )
    }
}
