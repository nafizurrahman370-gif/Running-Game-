package com.example.game.render

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.game.engine.GameManager
import com.example.game.engine.PlayPhase
import com.example.game.engine.PlayerCommand
import kotlin.math.abs

/**
 * Custom GLSurfaceView with ultra-responsive zero-lag directional swipe detection
 * and double-tap Hoverboard activation directly wired into GameManager.
 */
class MetroGLSurfaceView(
    context: Context,
    private val gameManager: GameManager
) : GLSurfaceView(context) {

    @Volatile var swipeSensitivity: Float = 1.0f

    private var downX = 0f
    private var downY = 0f
    private var downTimeMs = 0L
    private var swipeConsumed = false
    private var lastTapTimeMs = 0L

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(MetroGLRenderer(gameManager))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gameManager.phase != PlayPhase.PLAYING) {
            return false
        }

        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val swipeThresholdPx = (34f * density) / swipeSensitivity.coerceIn(0.6f, 1.8f)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                downTimeMs = System.currentTimeMillis()
                swipeConsumed = false
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (!swipeConsumed) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (abs(dx) >= swipeThresholdPx || abs(dy) >= swipeThresholdPx) {
                        swipeConsumed = true
                        if (abs(dx) > abs(dy)) {
                            if (dx > 0f) {
                                gameManager.enqueueCommand(PlayerCommand.SwipeRight)
                            } else {
                                gameManager.enqueueCommand(PlayerCommand.SwipeLeft)
                            }
                        } else {
                            if (dy < 0f) {
                                gameManager.enqueueCommand(PlayerCommand.SwipeUp)
                            } else {
                                gameManager.enqueueCommand(PlayerCommand.SwipeDown)
                            }
                        }
                    }
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                val now = System.currentTimeMillis()
                if (!swipeConsumed && (now - downTimeMs) < 260L) {
                    if (now - lastTapTimeMs < 330L) {
                        gameManager.enqueueCommand(PlayerCommand.DoubleTapHoverboard)
                        lastTapTimeMs = 0L
                    } else {
                        lastTapTimeMs = now
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
