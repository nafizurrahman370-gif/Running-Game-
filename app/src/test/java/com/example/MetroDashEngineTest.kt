package com.example

import com.example.data.SaveRepository
import com.example.game.engine.CoinEntity
import com.example.game.engine.CoinSpawner
import com.example.game.engine.LaneMovement
import com.example.game.engine.ObstacleEntity
import com.example.game.engine.ObstacleSpawner
import com.example.game.engine.PlayerAnimState
import com.example.game.engine.PlayerController
import com.example.game.engine.PowerUpManager
import com.example.game.engine.PowerUpPickup
import com.example.game.model.DistrictStyle
import com.example.game.model.GameCatalog
import com.example.game.model.PowerUpType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetroDashEngineTest {

    @Test
    fun laneMovement_clampsWithinThreeLanesAndInterpolates() {
        val lane = LaneMovement()
        assertEquals(0, lane.targetLane)
        assertTrue(lane.moveLeft())
        assertEquals(-1, lane.targetLane)
        assertFalse(lane.moveLeft()) // Clamped at left lane
        assertTrue(lane.moveRight())
        assertTrue(lane.moveRight())
        assertEquals(1, lane.targetLane)
        assertFalse(lane.moveRight()) // Clamped at right lane

        repeat(40) { lane.update(0.016f, fastSnap = false) }
        assertEquals(LaneMovement.LANE_WIDTH, lane.currentX, 0.05f)
    }

    @Test
    fun playerController_jumpSlideAndFastFallWork() {
        val player = PlayerController()
        player.resetForRun()
        var jumped = false
        var slid = false

        player.requestJump()
        player.update(0.016f, 25f, false, false, false, false, { jumped = true }, { slid = true }, {})
        assertTrue(jumped)
        assertEquals(PlayerAnimState.JUMPING, player.animState)
        assertTrue(player.y > 0f)

        // Mid-air swipe down triggers fast-fall + slide
        player.requestSlide()
        repeat(25) {
            player.update(0.016f, 25f, false, false, false, false, {}, { slid = true }, {})
        }
        assertTrue(slid)
        assertEquals(0f, player.y, 0.01f)
    }

    @Test
    fun powerUpManager_respectsUpgradesAndHoverboardPerks() {
        val pm = PowerUpManager()
        pm.upgradeLevels = mapOf(PowerUpType.MAGNET.id to 5)
        pm.activeHoverboard = GameCatalog.hoverboardById("gold_magnet")
        pm.activate(PowerUpType.MAGNET)
        assertTrue(pm.isActive(PowerUpType.MAGNET))
        assertTrue(pm.remaining(PowerUpType.MAGNET) > PowerUpType.MAGNET.baseDurationSec)

        pm.activate(PowerUpType.HOVERBOARD, countAsPickup = false)
        assertEquals(2, pm.coinValueMultiplier())
    }

    @Test
    fun obstacleSpawner_generatesWorldChunksAndCoins() {
        val spawner = ObstacleSpawner()
        val coinSpawner = CoinSpawner()
        val obstacles = mutableListOf<ObstacleEntity>()
        val coins = mutableListOf<CoinEntity>()
        val powerUps = mutableListOf<PowerUpPickup>()

        spawner.reset(seed = 42L)
        spawner.updateAndSpawn(obstacles, coins, powerUps, coinSpawner, DistrictStyle.METRO_CITY, 140f, 26f, false)

        assertTrue("Expected obstacles spawned", obstacles.isNotEmpty())
        assertTrue("Expected coins spawned", coins.isNotEmpty())
    }

    @Test
    fun catalogAndLeveling_meetGameSpec() {
        assertEquals(7, GameCatalog.districts.size)
        assertEquals(8, GameCatalog.characters.size)
        assertEquals(6, GameCatalog.hoverboards.size)
        assertEquals(6, PowerUpType.entries.size)
        assertEquals(1, SaveRepository.computeLevelFromXp(0))
        assertTrue(SaveRepository.computeLevelFromXp(2500) >= 4)
    }
}
