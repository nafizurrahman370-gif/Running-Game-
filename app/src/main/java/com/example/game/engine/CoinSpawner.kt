package com.example.game.engine

import kotlin.math.PI
import kotlin.math.sin

class CoinSpawner {

    fun spawnLine(
        coins: MutableList<CoinEntity>,
        lane: Int,
        zStart: Float,
        zEnd: Float,
        y: Float,
        count: Int
    ) {
        if (count <= 0) return
        val x = lane * LaneMovement.LANE_WIDTH
        for (i in 0 until count) {
            val t = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
            val z = zStart + (zEnd - zStart) * t
            coins.add(CoinEntity(x = x, y = y, z = z))
        }
    }

    fun spawnJumpArc(
        coins: MutableList<CoinEntity>,
        lane: Int,
        zCenter: Float
    ) {
        val x = lane * LaneMovement.LANE_WIDTH
        val count = 7
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1).toFloat()
            val z = (zCenter + 4.8f) - t * 9.6f
            val arcY = 1.05f + sin(t * PI.toFloat()) * 2.15f
            coins.add(CoinEntity(x = x, y = arcY, z = z))
        }
    }

    fun spawnSlalom(
        coins: MutableList<CoinEntity>,
        fromLane: Int,
        toLane: Int,
        zStart: Float,
        zEnd: Float
    ) {
        val count = 6
        val x0 = fromLane * LaneMovement.LANE_WIDTH
        val x1 = toLane * LaneMovement.LANE_WIDTH
        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1).toFloat()
            val z = zStart + (zEnd - zStart) * t
            val x = x0 + (x1 - x0) * t
            coins.add(CoinEntity(x = x, y = 1.05f, z = z))
        }
    }

    fun spawnJetpackSkyRibbon(coins: MutableList<CoinEntity>) {
        // Spawn an exciting multi-lane sky trail right ahead when Jetpack triggers
        var lane = 0
        for (seg in 0 until 5) {
            val zStart = -22f - seg * 22f
            val zEnd = zStart - 16f
            spawnLine(coins, lane, zStart, zEnd, y = 6.95f, count = 7)
            lane = when (lane) {
                0 -> if (seg % 2 == 0) 1 else -1
                else -> 0
            }
        }
    }
}
