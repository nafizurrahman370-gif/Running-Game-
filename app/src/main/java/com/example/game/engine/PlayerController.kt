package com.example.game.engine

import kotlin.math.abs
import kotlin.math.exp

/**
 * Modular 3-lane movement and vertical kinematics controller.
 * Supports input buffering, train-roof landings, fast-fall slam, crouch-slide,
 * Jetpack altitude flight, and side-scrape bounce recovery.
 */
class LaneMovement {
    companion object {
        const val LANE_WIDTH = 2.4f
        const val MIN_LANE = -1
        const val MAX_LANE = 1
    }

    var targetLane: Int = 0
        private set
    var previousLane: Int = 0
        private set
    var currentX: Float = 0f
        private set
    var rollTiltDegrees: Float = 0f
        private set

    fun reset() {
        targetLane = 0
        previousLane = 0
        currentX = 0f
        rollTiltDegrees = 0f
    }

    fun moveLeft(): Boolean {
        if (targetLane <= MIN_LANE) return false
        previousLane = targetLane
        targetLane -= 1
        return true
    }

    fun moveRight(): Boolean {
        if (targetLane >= MAX_LANE) return false
        previousLane = targetLane
        targetLane += 1
        return true
    }

    fun bounceBackToPreviousLane() {
        val prev = previousLane
        previousLane = targetLane
        targetLane = prev
    }

    fun targetWorldX(): Float = targetLane * LANE_WIDTH

    fun update(dt: Float, fastSnap: Boolean) {
        val desiredX = targetLane * LANE_WIDTH
        val snapRate = if (fastSnap) 20f else 15.5f
        val alpha = 1f - exp(-snapRate * dt)
        val delta = desiredX - currentX
        currentX += delta * alpha
        if (abs(desiredX - currentX) < 0.008f) {
            currentX = desiredX
        }
        val desiredTilt = (-delta * 14f).coerceIn(-22f, 22f)
        rollTiltDegrees += (desiredTilt - rollTiltDegrees) * (1f - exp(-16f * dt))
    }
}

class PlayerController(val laneMovement: LaneMovement = LaneMovement()) {

    var y: Float = 0f
    var vy: Float = 0f
    var groundY: Float = 0f
    var slideTimer: Float = 0f
    var animPhase: Float = 0f
    var animState: PlayerAnimState = PlayerAnimState.IDLE
    var invulnerableTimer: Float = 0f
    var stumbleTimer: Float = 0f
    var crashTimer: Float = 0f

    private var queuedJumpTimer: Float = 0f
    private var queuedSlideTimer: Float = 0f
    private var footstepAccum: Float = 0f

    val isGrounded: Boolean get() = y <= groundY + 0.04f && vy <= 0f
    val isSliding: Boolean get() = slideTimer > 0f
    val playerHeight: Float get() = if (isSliding) 0.92f else 1.85f
    val playerHalfWidth: Float get() = 0.44f

    fun resetForHome() {
        laneMovement.reset()
        y = 0f
        vy = 0f
        groundY = 0f
        slideTimer = 0f
        animPhase = 0f
        animState = PlayerAnimState.IDLE
        invulnerableTimer = 0f
        stumbleTimer = 0f
        crashTimer = 0f
        queuedJumpTimer = 0f
        queuedSlideTimer = 0f
        footstepAccum = 0f
    }

    fun resetForRun() {
        resetForHome()
        animState = PlayerAnimState.RUNNING
    }

    fun requestJump() {
        queuedJumpTimer = 0.16f
    }

    fun requestSlide() {
        queuedSlideTimer = 0.16f
    }

    fun reviveBoost() {
        crashTimer = 0f
        stumbleTimer = 0f
        invulnerableTimer = 2.0f
        y = maxOf(y, 0.2f)
        vy = 0f
        animState = PlayerAnimState.RUNNING
    }

    fun triggerStumble(): Boolean {
        if (stumbleTimer > 0f) {
            return true // Second stumble too quickly -> fatal crash
        }
        stumbleTimer = 2.8f
        laneMovement.bounceBackToPreviousLane()
        return false
    }

    fun triggerCrash() {
        crashTimer = 0.01f
        animState = PlayerAnimState.CRASHED
        slideTimer = 0f
        vy = 4.5f
    }

    fun update(
        dt: Float,
        forwardSpeed: Float,
        jetpackActive: Boolean,
        hoverboardActive: Boolean,
        superJump: Boolean,
        fastLaneSnap: Boolean,
        onJumpExecuted: () -> Unit,
        onSlideExecuted: () -> Unit,
        onFootstep: () -> Unit
    ) {
        if (invulnerableTimer > 0f) invulnerableTimer = (invulnerableTimer - dt).coerceAtLeast(0f)
        if (stumbleTimer > 0f) stumbleTimer = (stumbleTimer - dt).coerceAtLeast(0f)

        if (animState == PlayerAnimState.IDLE) {
            animPhase += dt * 3.2f
            return
        }

        if (animState == PlayerAnimState.CRASHED) {
            crashTimer += dt
            vy -= 24f * dt
            y = (y + vy * dt).coerceAtLeast(0f)
            return
        }

        laneMovement.update(dt, fastLaneSnap)

        if (jetpackActive) {
            val targetJetY = 6.7f
            y += (targetJetY - y) * (1f - exp(-7.5f * dt))
            vy = 0f
            slideTimer = 0f
            queuedJumpTimer = 0f
            queuedSlideTimer = 0f
            animPhase += dt * 8f
            animState = PlayerAnimState.JETPACK
            return
        }

        // Process buffered inputs
        if (queuedJumpTimer > 0f) {
            queuedJumpTimer = (queuedJumpTimer - dt).coerceAtLeast(0f)
            if (isGrounded) {
                vy = if (superJump) 18.8f else 14.3f
                slideTimer = 0f
                queuedJumpTimer = 0f
                onJumpExecuted()
            }
        }

        if (queuedSlideTimer > 0f) {
            queuedSlideTimer = (queuedSlideTimer - dt).coerceAtLeast(0f)
            if (!isGrounded) {
                // Instant fast-fall slam!
                vy = -27f
                slideTimer = 0.58f
                queuedSlideTimer = 0f
                onSlideExecuted()
            } else {
                slideTimer = 0.68f
                queuedSlideTimer = 0f
                onSlideExecuted()
            }
        }

        if (slideTimer > 0f) {
            slideTimer = (slideTimer - dt).coerceAtLeast(0f)
        }

        // Gravity & vertical integration
        val gravity = if (superJump) 33f else 39f
        vy -= gravity * dt
        y += vy * dt
        if (y <= groundY) {
            y = groundY
            vy = 0f
        }

        // Animation state & stride cadence
        val strideSpeed = (forwardSpeed * 0.42f).coerceIn(8f, 19f)
        animPhase += dt * strideSpeed

        animState = when {
            isSliding -> PlayerAnimState.SLIDING
            !isGrounded -> PlayerAnimState.JUMPING
            hoverboardActive -> PlayerAnimState.HOVERBOARD
            else -> PlayerAnimState.RUNNING
        }

        if (animState == PlayerAnimState.RUNNING && isGrounded) {
            footstepAccum += dt * (forwardSpeed / 22f)
            if (footstepAccum >= 0.29f) {
                footstepAccum = 0f
                onFootstep()
            }
        } else {
            footstepAccum = 0f
        }
    }
}
