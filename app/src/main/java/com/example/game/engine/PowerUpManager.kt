package com.example.game.engine

import com.example.game.model.HoverboardPerk
import com.example.game.model.HoverboardSpec
import com.example.game.model.PowerUpType

class PowerUpManager {

    private val timers = FloatArray(PowerUpType.entries.size)
    private val maxDurations = FloatArray(PowerUpType.entries.size) { 10f }

    var upgradeLevels: Map<String, Int> = emptyMap()
    var activeHoverboard: HoverboardSpec? = null
    var activeCharacterId: String = "kai"
    var totalCollectedThisRun: Int = 0
        private set
    var hoverboardsUsedThisRun: Int = 0
        private set

    fun reset() {
        timers.fill(0f)
        totalCollectedThisRun = 0
        hoverboardsUsedThisRun = 0
    }

    fun activate(type: PowerUpType, countAsPickup: Boolean = true) {
        val idx = type.ordinal
        val level = upgradeLevels[type.id] ?: 1
        var duration = type.durationForLevel(level)

        if (type == PowerUpType.MAGNET && activeCharacterId == "bolt") duration += 1.5f
        if (type == PowerUpType.SHIELD && activeCharacterId == "nora") duration += 2.0f
        if (type == PowerUpType.HOVERBOARD) {
            hoverboardsUsedThisRun++
            if (activeHoverboard?.perk == HoverboardPerk.LONG_DURATION) {
                duration += 5.0f
            }
        }
        if (countAsPickup) totalCollectedThisRun++

        timers[idx] = duration
        maxDurations[idx] = duration
    }

    fun update(dt: Float) {
        for (i in timers.indices) {
            if (timers[i] > 0f) {
                timers[i] = (timers[i] - dt).coerceAtLeast(0f)
            }
        }
    }

    fun isActive(type: PowerUpType): Boolean = timers[type.ordinal] > 0f

    fun remaining(type: PowerUpType): Float = timers[type.ordinal]

    fun consume(type: PowerUpType) {
        timers[type.ordinal] = 0f
    }

    fun hasSuperJump(): Boolean {
        if (isActive(PowerUpType.SUPER_SNEAKERS)) return true
        if (isActive(PowerUpType.HOVERBOARD)) {
            val perk = activeHoverboard?.perk
            return perk == HoverboardPerk.SUPER_JUMP || perk == HoverboardPerk.HYPER_COMBO
        }
        return false
    }

    fun speedMultiplier(): Float {
        var mult = 1.0f
        if (isActive(PowerUpType.JETPACK)) mult *= 1.48f
        if (isActive(PowerUpType.HOVERBOARD)) {
            val perk = activeHoverboard?.perk
            if (perk == HoverboardPerk.SPEED_BOOST || perk == HoverboardPerk.HYPER_COMBO) {
                mult *= 1.15f
            }
        }
        return mult
    }

    fun coinValueMultiplier(): Int {
        var mult = 1
        if (isActive(PowerUpType.HOVERBOARD) && activeHoverboard?.perk == HoverboardPerk.DOUBLE_COINS) {
            mult *= 2
        }
        return mult
    }

    fun scoreMultiplierFactor(): Int = if (isActive(PowerUpType.MULTIPLIER)) 2 else 1

    fun activeUiList(): List<ActivePowerUpUi> {
        val list = ArrayList<ActivePowerUpUi>(4)
        for (type in PowerUpType.entries) {
            val rem = timers[type.ordinal]
            if (rem > 0f) {
                list.add(ActivePowerUpUi(type, rem, maxDurations[type.ordinal].coerceAtLeast(1f)))
            }
        }
        return list
    }
}
