package com.example.game.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.engine.GameManager
import com.example.game.engine.LaneMovement
import com.example.game.engine.ObstacleEntity
import com.example.game.engine.ObstacleType
import com.example.game.engine.PlayPhase
import com.example.game.engine.PlayerAnimState
import com.example.game.model.DistrictSpec
import com.example.game.model.DistrictStyle
import com.example.game.model.HeadgearStyle
import com.example.game.model.PowerUpType
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hardware-accelerated OpenGL ES 2.0 3D Renderer for Metro Dash.
 * Renders dynamic lit 3D trains, tunnels, bridges, snow, skyline, articulated
 * unlockable characters with headgear & outfits, hoverboards, jetpacks, shields,
 * coins, power-ups, contact shadows, and distance fog at smooth 60 FPS.
 */
class MetroGLRenderer(
    private val gameManager: GameManager
) : GLSurfaceView.Renderer {

    private lateinit var meshes: MeshLibrary

    // Main 3D lit + fog shader handles
    private var litProgram = 0
    private var aPosition = 0
    private var aNormal = 0
    private var uMvpMatrix = 0
    private var uModelMatrix = 0
    private var uColor = 0
    private var uFogColor = 0
    private var uFogNear = 0
    private var uFogFar = 0
    private var uEmissive = 0
    private var uCameraPos = 0

    // Sky gradient shader handles
    private var skyProgram = 0
    private var aSkyPos = 0
    private var uSkyTop = 0
    private var uSkyHorizon = 0

    // Pre-allocated matrix scratchpad (zero GC allocation per frame)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var lastFrameNanos = 0L
    private var camX = 0f
    private var camY = 5.4f
    private var camZ = 9.5f

    private val trainPalettes = arrayOf(
        floatArrayOf(0.08f, 0.76f, 0.94f), // Electric Cyan Express
        floatArrayOf(0.98f, 0.36f, 0.24f), // Coral Metro Line
        floatArrayOf(1.00f, 0.78f, 0.14f), // Gold Rapid Transit
        floatArrayOf(0.20f, 0.84f, 0.56f)  // Emerald City Rail
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        meshes = MeshLibrary()
        litProgram = compileProgram(LIT_VERTEX_SHADER, LIT_FRAGMENT_SHADER)
        aPosition = GLES20.glGetAttribLocation(litProgram, "aPosition")
        aNormal = GLES20.glGetAttribLocation(litProgram, "aNormal")
        uMvpMatrix = GLES20.glGetUniformLocation(litProgram, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(litProgram, "uModelMatrix")
        uColor = GLES20.glGetUniformLocation(litProgram, "uColor")
        uFogColor = GLES20.glGetUniformLocation(litProgram, "uFogColor")
        uFogNear = GLES20.glGetUniformLocation(litProgram, "uFogNear")
        uFogFar = GLES20.glGetUniformLocation(litProgram, "uFogFar")
        uEmissive = GLES20.glGetUniformLocation(litProgram, "uEmissive")
        uCameraPos = GLES20.glGetUniformLocation(litProgram, "uCameraPos")

        skyProgram = compileProgram(SKY_VERTEX_SHADER, SKY_FRAGMENT_SHADER)
        aSkyPos = GLES20.glGetAttribLocation(skyProgram, "aPos")
        uSkyTop = GLES20.glGetUniformLocation(skyProgram, "uTopColor")
        uSkyHorizon = GLES20.glGetUniformLocation(skyProgram, "uHorizonColor")

        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 56f, aspect, 0.35f, 210f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNanos = now

        gameManager.stepFrame(dt)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        synchronized(gameManager.worldLock) {
            val district = gameManager.currentDistrict
            val quality = gameManager.graphicsQuality
            val time = gameManager.worldTime

            // 1. Draw vibrant atmospheric sky gradient
            drawSkyBackdrop(district)

            // 2. Compute smooth camera (Home Showcase orbit <-> Chase Runner Camera)
            updateCamera(dt, time)

            // 3. Setup main 3D lit shader + fog
            GLES20.glUseProgram(litProgram)
            GLES20.glUniform3f(uFogColor, district.fogRgb[0], district.fogRgb[1], district.fogRgb[2])
            GLES20.glUniform1f(uFogNear, quality.drawDistance * 0.42f)
            GLES20.glUniform1f(uFogFar, quality.drawDistance)
            GLES20.glUniform3f(uCameraPos, camX, camY, camZ)

            // 4. World Track, Rails, Sleepers, Tunnel Arches, Bridges & City Scenery
            drawTrackAndRails(district, quality.drawDistance, quality.detailLevel)
            drawSceneryAndEnvironment(district, quality.detailLevel, time)

            // 5. Obstacles (all 8 types)
            for (i in 0 until gameManager.obstacles.size) {
                val obs = gameManager.obstacles[i]
                if (obs.active && obs.z > -(quality.drawDistance + 12f)) {
                    drawObstacle(obs, district, time, quality.enableShadows)
                }
            }

            // 6. Spinning 3D Gold Coins
            drawCoins(time, quality.drawDistance)

            // 7. Floating 3D Power-Up Pickups
            drawPowerUpPickups(time)

            // 8. Articulated 3D Runner Character + Outfit + Headgear + Power-Up Visuals
            drawPlayerCharacter(time, quality.enableShadows)

            // 9. 3D Sparkle / Thruster / Crash / Snow Particles
            drawParticles()
        }
    }

    private fun drawSkyBackdrop(district: DistrictSpec) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyProgram)
        GLES20.glUniform3f(uSkyTop, district.skyTopRgb[0], district.skyTopRgb[1], district.skyTopRgb[2])
        GLES20.glUniform3f(uSkyHorizon, district.skyHorizonRgb[0], district.skyHorizonRgb[1], district.skyHorizonRgb[2])

        meshes.skyQuad.position(0)
        GLES20.glVertexAttribPointer(aSkyPos, 3, GLES20.GL_FLOAT, false, 3 * 4, meshes.skyQuad)
        GLES20.glEnableVertexAttribArray(aSkyPos)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 6)

        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun updateCamera(dt: Float, time: Float) {
        val player = gameManager.player
        val blend = gameManager.homeCameraBlend
        val jetpack = gameManager.powerUpManager.isActive(PowerUpType.JETPACK)

        // Home showcase camera (heroic 3/4 view showing runner's face, outfit & live rail backdrop)
        val homeX = sin(time * 0.45f) * 1.45f + 0.55f
        val homeY = 2.45f
        val homeZ = 5.4f
        val homeLookX = 0f
        val homeLookY = 1.45f
        val homeLookZ = -4.0f

        // Gameplay chase camera
        val playX = player.laneMovement.currentX * 0.70f
        val playY = (if (jetpack) 10.6f else 5.2f) + player.y * (if (jetpack) 0.15f else 0.52f)
        val playZ = if (jetpack) 10.8f else 8.4f
        val playLookX = player.laneMovement.currentX * 0.45f
        val playLookY = player.y + (if (jetpack) 0.8f else 1.55f)
        val playLookZ = -18f

        val targetX = homeX + (playX - homeX) * blend
        val targetY = homeY + (playY - homeY) * blend
        val targetZ = homeZ + (playZ - homeZ) * blend

        val smooth = (dt * 11f).coerceAtMost(1f)
        camX += (targetX - camX) * smooth
        camY += (targetY - camY) * smooth
        camZ += (targetZ - camZ) * smooth

        var shakeX = 0f
        var shakeY = 0f
        if (gameManager.cameraShakeTime > 0f) {
            val mag = gameManager.cameraShakeIntensity * (gameManager.cameraShakeTime / 0.45f).coerceAtMost(1f)
            shakeX = sin(time * 65f) * mag
            shakeY = cos(time * 54f) * mag
        }

        val lookX = homeLookX + (playLookX - homeLookX) * blend
        val lookY = homeLookY + (playLookY - homeLookY) * blend
        val lookZ = homeLookZ + (playLookZ - homeLookZ) * blend

        Matrix.setLookAtM(
            viewMatrix, 0,
            camX + shakeX, camY + shakeY, camZ,
            lookX, lookY, lookZ,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    private fun drawTrackAndRails(district: DistrictSpec, drawDist: Float, detail: Int) {
        val len = drawDist + 30f
        val centerZ = -len * 0.5f + 16f

        // Wide ground / bridge deck
        drawBox(0f, -0.42f, centerZ, 36f, 0.6f, len, district.groundRgb[0], district.groundRgb[1], district.groundRgb[2])

        // 3 Railway Track Beds & Steel Rails
        for (lane in -1..1) {
            val lx = lane * LaneMovement.LANE_WIDTH
            drawBox(lx, -0.07f, centerZ, 1.92f, 0.14f, len, district.trackBedRgb[0], district.trackBedRgb[1], district.trackBedRgb[2])
            // Left & Right polished metallic rails
            val railBright = if (district.isNight) 0.62f else 0.76f
            drawBox(lx - 0.64f, 0.04f, centerZ, 0.11f, 0.10f, len, railBright, railBright + 0.04f, railBright + 0.1f, emissive = if (district.isNight) 0.15f else 0f)
            drawBox(lx + 0.64f, 0.04f, centerZ, 0.11f, 0.10f, len, railBright, railBright + 0.04f, railBright + 0.1f, emissive = if (district.isNight) 0.15f else 0f)
        }

        // Scrolling Track Sleepers (ties) & Lane Curb Stripes
        val step = if (detail >= 2) 3.4f else 5.2f
        val offset = gameManager.trackScrollOffset % step
        var z = 14f + offset
        while (z > -drawDist) {
            for (lane in -1..1) {
                val lx = lane * LaneMovement.LANE_WIDTH
                drawBox(lx, 0.01f, z, 1.65f, 0.06f, 0.30f, 0.28f, 0.22f, 0.18f)
            }
            z -= step
        }

        // Side platforms / safety curbs with district accent glow
        val curbGlow = if (district.isNight) 0.55f else 0.12f
        drawBox(-4.3f, 0.22f, centerZ, 0.7f, 0.44f, len, district.accentRgb[0], district.accentRgb[1], district.accentRgb[2], emissive = curbGlow)
        drawBox(4.3f, 0.22f, centerZ, 0.7f, 0.44f, len, district.accentRgb[0], district.accentRgb[1], district.accentRgb[2], emissive = curbGlow)
    }

    private fun drawSceneryAndEnvironment(district: DistrictSpec, detail: Int, time: Float) {
        // Tunnel Vault Arches (Neon Underpass) or Suspension Bridge Arches (Skyline Crossing) or Station Canopies
        if (district.isTunnelZone || district.isBridge || district.style == DistrictStyle.RAILWAY_STATION) {
            val archStep = 18f
            val offset = gameManager.trackScrollOffset % archStep
            var z = 10f + offset
            while (z > -gameManager.graphicsQuality.drawDistance) {
                if (district.isTunnelZone) {
                    // Vaulted subway tunnel frame + glowing neon ceiling strip
                    drawBox(-5.6f, 4.2f, z, 1.3f, 8.6f, 2.2f, 0.20f, 0.24f, 0.36f)
                    drawBox(5.6f, 4.2f, z, 1.3f, 8.6f, 2.2f, 0.20f, 0.24f, 0.36f)
                    drawBox(0f, 8.4f, z, 12.6f, 1.2f, 2.4f, 0.16f, 0.18f, 0.30f)
                    drawBox(0f, 7.7f, z, 7.2f, 0.22f, 0.45f, 0.0f, 0.96f, 1.0f, emissive = 0.85f)
                } else if (district.isBridge) {
                    // Red/steel suspension bridge tower + deck railing
                    drawBox(-5.3f, 5.5f, z, 0.75f, 11f, 0.9f, 0.94f, 0.30f, 0.24f)
                    drawBox(5.3f, 5.5f, z, 0.75f, 11f, 0.9f, 0.94f, 0.30f, 0.24f)
                    drawBox(0f, 10.6f, z, 11.4f, 0.65f, 0.75f, 0.94f, 0.30f, 0.24f)
                } else {
                    // Grand Junction railway canopy columns
                    drawBox(-5.2f, 3.8f, z, 0.55f, 7.6f, 0.55f, 0.85f, 0.68f, 0.36f)
                    drawBox(5.2f, 3.8f, z, 0.55f, 7.6f, 0.55f, 0.85f, 0.68f, 0.36f)
                    drawBox(-7.4f, 7.4f, z, 5.2f, 0.35f, 4.2f, 0.26f, 0.44f, 0.66f)
                    drawBox(7.4f, 7.4f, z, 5.2f, 0.35f, 4.2f, 0.26f, 0.44f, 0.66f)
                }
                z -= archStep
            }
        }

        // Skyline buildings, snow pines & neon billboards
        for (i in 0 until gameManager.sceneryProps.size) {
            val prop = gameManager.sceneryProps[i]
            val bx = prop.side * prop.xOffset
            if (prop.isTree) {
                // Snowy evergreen pine
                drawBox(bx, 1.2f, prop.z, 0.7f, 2.4f, 0.7f, 0.44f, 0.28f, 0.16f)
                drawBox(bx, 3.4f, prop.z, 3.0f, 2.2f, 3.0f, 0.14f, 0.52f, 0.38f)
                drawBox(bx, 5.2f, prop.z, 2.2f, 1.9f, 2.2f, 0.18f, 0.60f, 0.44f)
                drawBox(bx, 6.6f, prop.z, 1.2f, 1.2f, 1.2f, 0.94f, 0.97f, 1.0f)
            } else {
                val baseRgb = when (prop.colorIndex % 3) {
                    0 -> district.buildingPrimaryRgb
                    1 -> district.buildingSecondaryRgb
                    else -> floatArrayOf(
                        (district.buildingPrimaryRgb[0] + district.buildingSecondaryRgb[0]) * 0.5f,
                        (district.buildingPrimaryRgb[1] + district.buildingSecondaryRgb[1]) * 0.5f,
                        (district.buildingPrimaryRgb[2] + district.buildingSecondaryRgb[2]) * 0.5f
                    )
                }
                drawBox(bx, prop.height * 0.5f, prop.z, prop.width, prop.height, prop.depth, baseRgb[0], baseRgb[1], baseRgb[2])

                // Rooftop cap (snow cap in winter, bright parapet in city)
                if (district.hasSnow) {
                    drawBox(bx, prop.height + 0.35f, prop.z, prop.width + 0.25f, 0.7f, prop.depth + 0.25f, 0.95f, 0.98f, 1.0f)
                } else {
                    drawBox(bx, prop.height + 0.25f, prop.z, prop.width + 0.2f, 0.5f, prop.depth + 0.2f, district.accentRgb[0], district.accentRgb[1], district.accentRgb[2], emissive = if (district.isNight) 0.45f else 0.1f)
                }

                // Glowing building window strips on medium/high quality
                if (detail >= 2) {
                    val innerFaceX = bx - prop.side * (prop.width * 0.5f + 0.04f)
                    val winEmissive = if (district.isNight) 0.85f else 0.22f
                    val winR = if (district.isNight) 1.0f else 0.85f
                    val winG = if (district.isNight) 0.88f else 0.95f
                    val winB = if (district.isNight) 0.45f else 1.0f
                    val rows = (prop.height / 3.4f).toInt().coerceIn(2, 4)
                    for (r in 1..rows) {
                        drawBox(innerFaceX, r * 2.6f, prop.z, 0.12f, 0.9f, prop.depth * 0.72f, winR, winG, winB, emissive = winEmissive)
                    }
                }

                if (prop.hasBillboard && detail >= 2) {
                    val pulse = 0.65f + 0.25f * sin(time * 3.5f + prop.z)
                    val boardX = bx - prop.side * (prop.width * 0.5f + 0.22f)
                    drawBox(boardX, 4.8f, prop.z, 0.2f, 2.2f, 4.0f, district.accentRgb[0], district.accentRgb[1], district.accentRgb[2], emissive = pulse)
                }
            }
        }
    }

    private fun drawObstacle(obs: ObstacleEntity, district: DistrictSpec, time: Float, drawShadow: Boolean) {
        val t = obs.type
        when (t) {
            ObstacleType.STATIONARY_TRAIN, ObstacleType.RAMP_TRAIN, ObstacleType.MOVING_TRAIN -> {
                val pal = trainPalettes[obs.colorVariant % trainPalettes.size]
                val bodyLen = if (t == ObstacleType.RAMP_TRAIN) t.halfLength * 2f - 3.6f else t.halfLength * 2f
                val bodyCenterZ = if (t == ObstacleType.RAMP_TRAIN) obs.z - 1.8f else obs.z

                // Contact shadow under train
                if (drawShadow) {
                    drawBox(obs.x, 0.03f, bodyCenterZ, 2.15f, 0.04f, bodyLen + 0.5f, 0.05f, 0.06f, 0.12f, alpha = 0.42f)
                }
                // Train lower bogie / wheels base
                drawBox(obs.x, 0.32f, bodyCenterZ, 1.88f, 0.64f, bodyLen - 0.3f, 0.16f, 0.18f, 0.24f)
                // Main vibrant train carriage body
                drawBox(obs.x, 1.48f, bodyCenterZ, 2.02f, 1.85f, bodyLen, pal[0], pal[1], pal[2])
                // Crisp white racing stripe
                drawBox(obs.x, 1.25f, bodyCenterZ, 2.06f, 0.26f, bodyLen + 0.04f, 0.96f, 0.98f, 1.0f)
                // Walkable roof cap (snowy in winter, silver/dark otherwise)
                val roofR = if (district.hasSnow) 0.95f else 0.82f
                val roofG = if (district.hasSnow) 0.98f else 0.86f
                val roofB = if (district.hasSnow) 1.0f else 0.92f
                drawBox(obs.x, 2.52f, bodyCenterZ, 1.92f, 0.26f, bodyLen - 0.15f, roofR, roofG, roofB)

                // Front windshield + glowing twin headlights
                val frontZ = bodyCenterZ + bodyLen * 0.5f + 0.04f
                drawBox(obs.x, 1.82f, frontZ, 1.65f, 0.72f, 0.10f, 0.12f, 0.20f, 0.34f, emissive = 0.18f)
                val headEmissive = if (t == ObstacleType.MOVING_TRAIN) 0.95f else 0.45f
                drawBox(obs.x - 0.58f, 0.96f, frontZ + 0.03f, 0.36f, 0.28f, 0.12f, 1.0f, 0.95f, 0.45f, emissive = headEmissive)
                drawBox(obs.x + 0.58f, 0.96f, frontZ + 0.03f, 0.36f, 0.28f, 0.12f, 1.0f, 0.95f, 0.45f, emissive = headEmissive)

                // Front boarding ramp for RAMP_TRAIN
                if (t == ObstacleType.RAMP_TRAIN) {
                    val rampZ = obs.z + t.halfLength - 1.8f
                    drawRamp(obs.x, 1.32f, rampZ, 1.96f, 2.64f, 3.65f, 1.0f, 0.78f, 0.16f, emissive = 0.18f)
                }
            }

            ObstacleType.LOW_BARRIER -> {
                // Jumpable railway safety hurdle
                drawBox(obs.x - 0.84f, 0.56f, obs.z, 0.18f, 1.12f, 0.24f, 0.22f, 0.26f, 0.36f)
                drawBox(obs.x + 0.84f, 0.56f, obs.z, 0.18f, 1.12f, 0.24f, 0.22f, 0.26f, 0.36f)
                drawBox(obs.x, 0.86f, obs.z, 1.92f, 0.44f, 0.28f, 1.0f, 0.34f, 0.22f, emissive = 0.15f)
                drawBox(obs.x, 0.86f, obs.z + 0.06f, 1.10f, 0.22f, 0.22f, 1.0f, 0.96f, 0.94f, emissive = 0.2f)
            }

            ObstacleType.ROADBLOCK -> {
                // Heavy striped hazard barricade with flashing amber beacons
                drawBox(obs.x, 0.96f, obs.z, 2.04f, 1.92f, 0.85f, 0.98f, 0.72f, 0.12f)
                drawBox(obs.x, 1.25f, obs.z + 0.44f, 1.94f, 0.36f, 0.08f, 0.12f, 0.14f, 0.20f)
                drawBox(obs.x, 0.62f, obs.z + 0.44f, 1.94f, 0.36f, 0.08f, 0.12f, 0.14f, 0.20f)
                val blink = if (sin(time * 10f) > 0f) 0.95f else 0.25f
                drawBox(obs.x - 0.75f, 2.04f, obs.z, 0.24f, 0.24f, 0.24f, 1.0f, 0.25f, 0.18f, emissive = blink)
                drawBox(obs.x + 0.75f, 2.04f, obs.z, 0.24f, 0.24f, 0.24f, 1.0f, 0.25f, 0.18f, emissive = blink)
            }

            ObstacleType.TRAFFIC_VEHICLE -> {
                val pal = trainPalettes[(obs.colorVariant + 2) % trainPalettes.size]
                if (drawShadow) {
                    drawBox(obs.x, 0.03f, obs.z, 2.0f, 0.04f, 5.1f, 0.05f, 0.06f, 0.12f, alpha = 0.42f)
                }
                // Lower vehicle chassis
                drawBox(obs.x, 0.74f, obs.z, 1.90f, 0.96f, 4.95f, pal[0], pal[1], pal[2])
                // Upper cabin & windshield
                drawBox(obs.x, 1.50f, obs.z - 0.25f, 1.74f, 0.78f, 3.15f, 0.96f, 0.98f, 1.0f)
                drawBox(obs.x, 1.48f, obs.z + 1.34f, 1.56f, 0.56f, 0.12f, 0.14f, 0.26f, 0.42f)
                // Headlights
                drawBox(obs.x - 0.62f, 0.72f, obs.z + 2.50f, 0.34f, 0.22f, 0.10f, 1.0f, 0.95f, 0.55f, emissive = 0.85f)
                drawBox(obs.x + 0.62f, 0.72f, obs.z + 2.50f, 0.34f, 0.22f, 0.10f, 1.0f, 0.95f, 0.55f, emissive = 0.85f)
            }

            ObstacleType.TUNNEL_OBSTACLE -> {
                // Reinforced concrete metro pillar with bright cyan warning bands
                drawBox(obs.x, 1.80f, obs.z, 1.52f, 3.60f, 1.65f, 0.34f, 0.38f, 0.48f)
                drawBox(obs.x, 1.05f, obs.z, 1.60f, 0.32f, 1.72f, 1.0f, 0.78f, 0.14f, emissive = 0.45f)
                drawBox(obs.x, 2.35f, obs.z, 1.60f, 0.26f, 1.72f, 0.0f, 0.92f, 1.0f, emissive = 0.55f)
            }

            ObstacleType.MOVING_OBSTACLE -> {
                // Oscillating hovering maintenance drone with glowing core!
                val bob = 0.75f + sin(time * 6f + obs.oscPhase) * 0.12f
                drawBox(obs.x, bob, obs.z, 1.48f, 0.96f, 1.25f, 0.18f, 0.22f, 0.34f)
                drawBox(obs.x, bob + 0.05f, obs.z + 0.65f, 0.96f, 0.42f, 0.14f, 1.0f, 0.20f, 0.42f, emissive = 0.90f)
                drawBox(obs.x, bob + 0.64f, obs.z, 0.42f, 0.26f, 0.42f, 0.0f, 0.92f, 1.0f, emissive = 0.80f)
            }

            ObstacleType.OVERHEAD_SIGN -> {
                // High railway gantry sign (SLIDE UNDER!)
                drawBox(obs.x - 0.98f, 1.60f, obs.z, 0.20f, 3.20f, 0.24f, 0.28f, 0.34f, 0.46f)
                drawBox(obs.x + 0.98f, 1.60f, obs.z, 0.20f, 3.20f, 0.24f, 0.28f, 0.34f, 0.46f)
                // Suspended signboard starting cleanly above y = 1.24f
                drawBox(obs.x, 2.18f, obs.z, 2.12f, 1.84f, 0.34f, 0.06f, 0.72f, 0.92f, emissive = 0.22f)
                drawBox(obs.x, 1.38f, obs.z + 0.19f, 1.88f, 0.24f, 0.08f, 1.0f, 0.84f, 0.16f, emissive = 0.65f)
            }
        }
    }

    private fun drawCoins(time: Float, drawDist: Float) {
        val spinDeg = (time * 195f) % 360f
        for (i in 0 until gameManager.coins.size) {
            val coin = gameManager.coins[i]
            if (coin.collected || coin.z < -drawDist) continue
            val bob = sin(time * 5.2f + coin.z * 0.4f) * 0.10f
            drawCylinder(
                x = coin.x,
                y = coin.y + bob,
                z = coin.z,
                sx = 0.64f,
                sy = 0.64f,
                sz = 0.16f,
                rotYDeg = spinDeg + coin.z * 8f,
                r = 1.0f, g = 0.82f, b = 0.14f,
                emissive = 0.42f
            )
        }
    }

    private fun drawPowerUpPickups(time: Float) {
        val rot = (time * 130f) % 360f
        for (i in 0 until gameManager.powerUps.size) {
            val p = gameManager.powerUps[i]
            if (p.collected) continue
            val bob = sin(time * 4.6f + p.z) * 0.22f
            val rgb = p.type.rgb
            drawOctahedron(
                x = p.x, y = p.y + bob, z = p.z,
                scale = 0.96f,
                rotYDeg = rot,
                r = rgb[0], g = rgb[1], b = rgb[2],
                emissive = 0.72f
            )
            // Outer glow ring
            drawCylinder(
                x = p.x, y = p.y + bob, z = p.z,
                sx = 1.25f, sy = 1.25f, sz = 0.08f,
                rotYDeg = -rot * 1.4f,
                r = 1f, g = 1f, b = 1f,
                alpha = 0.55f,
                emissive = 0.85f
            )
        }
    }

    private fun drawPlayerCharacter(time: Float, drawShadow: Boolean) {
        val player = gameManager.player
        val charSpec = gameManager.currentCharacter
        val outfit = gameManager.currentOutfit
        val hoverboard = gameManager.currentHoverboard

        // Blink during post-hit invulnerability
        if (player.invulnerableTimer > 0f && ((time * 16f).toInt() % 2 == 0)) {
            return
        }

        val px = player.laneMovement.currentX
        val py = player.y
        val state = player.animState
        val phase = player.animPhase

        val isSliding = state == PlayerAnimState.SLIDING
        val isJetpack = state == PlayerAnimState.JETPACK
        val isHover = state == PlayerAnimState.HOVERBOARD
        val isJump = state == PlayerAnimState.JUMPING
        val isIdle = state == PlayerAnimState.IDLE
        val isCrashed = state == PlayerAnimState.CRASHED

        // Contact ground shadow directly under player
        if (drawShadow) {
            val shadowScale = (1.1f - (py - player.groundY) * 0.08f).coerceIn(0.45f, 1.15f)
            drawBox(px, player.groundY + 0.03f, 0f, 1.05f * shadowScale, 0.04f, 1.05f * shadowScale, 0.05f, 0.07f, 0.14f, alpha = 0.45f)
        }

        val yBounce = when {
            isIdle -> sin(phase) * 0.06f
            isHover -> 0.34f + sin(time * 7f) * 0.08f
            isSliding -> -0.45f
            isJump -> 0.08f
            else -> kotlin.math.abs(sin(phase)) * 0.14f
        }

        val baseY = py + yBounce
        val roll = player.laneMovement.rollTiltDegrees
        val forwardPitch = when {
            isSliding -> -62f
            isJetpack -> 28f
            isCrashed -> -48f * (player.crashTimer * 3f).coerceAtMost(1f)
            isIdle -> 0f
            else -> 10f
        }
        val legSwing = when {
            isIdle -> 0f
            isHover -> 8f
            isJump -> 38f
            isSliding -> -20f
            isJetpack -> 18f
            else -> sin(phase) * 44f
        }
        val armSwing = -legSwing * 0.9f
        val superShoes = gameManager.powerUpManager.hasSuperJump()
        val shoeScale = if (superShoes) 1.48f else 1.0f
        val shoeEmissive = if (superShoes) 0.72f else 0.08f
        val facingY = if (gameManager.phase == PlayPhase.HOME_PREVIEW) sin(time * 0.8f) * 14f else 180f

        // Helper for articulated runner limb transforms
        fun drawPart(
            ox: Float, oy: Float, oz: Float,
            sx: Float, sy: Float, sz: Float,
            rotX: Float = 0f,
            rgb: FloatArray,
            emissive: Float = 0f
        ) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, baseY + 0.95f, 0f)
            Matrix.rotateM(modelMatrix, 0, facingY, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, roll, 0f, 0f, 1f)
            Matrix.rotateM(modelMatrix, 0, forwardPitch, 1f, 0f, 0f)
            Matrix.translateM(modelMatrix, 0, ox, oy, oz)
            if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            submitMesh(meshes.box, rgb[0], rgb[1], rgb[2], 1f, emissive)
        }

        // Torso / Jacket + Front Accent Stripe
        drawPart(0f, 0.12f, 0f, 0.56f, 0.66f, 0.34f, 0f, outfit.jacketRgb)
        drawPart(0f, 0.14f, 0.18f, 0.22f, 0.52f, 0.05f, 0f, outfit.accentRgb, emissive = 0.25f)

        // Head
        drawPart(0f, 0.68f, 0f, 0.42f, 0.42f, 0.42f, 0f, charSpec.skinRgb)

        // Distinct Headgear per Character!
        when (charSpec.headgear) {
            HeadgearStyle.VISOR_CAP -> {
                drawPart(0f, 0.90f, 0f, 0.46f, 0.16f, 0.46f, 0f, outfit.accentRgb, emissive = 0.18f)
                drawPart(0f, 0.85f, 0.26f, 0.42f, 0.07f, 0.22f, 0f, outfit.accentRgb, emissive = 0.25f)
            }
            HeadgearStyle.HEADPHONES -> {
                drawPart(0f, 0.92f, 0f, 0.48f, 0.09f, 0.16f, 0f, outfit.accentRgb, emissive = 0.3f)
                drawPart(-0.26f, 0.70f, 0f, 0.12f, 0.24f, 0.24f, 0f, outfit.accentRgb, emissive = 0.45f)
                drawPart(0.26f, 0.70f, 0f, 0.12f, 0.24f, 0.24f, 0f, outfit.accentRgb, emissive = 0.45f)
            }
            HeadgearStyle.MECH_VISOR -> {
                drawPart(0f, 0.72f, 0.22f, 0.44f, 0.16f, 0.08f, 0f, charSpec.hairRgb, emissive = 0.90f)
                drawPart(0f, 0.94f, 0f, 0.14f, 0.18f, 0.14f, 0f, outfit.accentRgb, emissive = 0.65f)
            }
            HeadgearStyle.BEANIE -> {
                drawPart(0f, 0.92f, -0.04f, 0.46f, 0.24f, 0.48f, 0f, outfit.accentRgb, emissive = 0.15f)
            }
            HeadgearStyle.CONDUCTOR_CAP -> {
                drawPart(0f, 0.92f, 0f, 0.48f, 0.18f, 0.48f, 0f, outfit.jacketRgb)
                drawPart(0f, 0.86f, 0.24f, 0.44f, 0.08f, 0.20f, 0f, outfit.accentRgb, emissive = 0.35f)
            }
            HeadgearStyle.SNOW_GOGGLES -> {
                drawPart(0f, 0.90f, 0f, 0.46f, 0.20f, 0.46f, 0f, charSpec.hairRgb)
                drawPart(0f, 0.74f, 0.22f, 0.44f, 0.16f, 0.10f, 0f, outfit.accentRgb, emissive = 0.70f)
            }
            HeadgearStyle.SHINOBI_MASK -> {
                drawPart(0f, 0.72f, 0f, 0.45f, 0.45f, 0.45f, 0f, outfit.pantsRgb)
                drawPart(0f, 0.45f, -0.18f, 0.34f, 0.16f, 0.38f, 0f, outfit.jacketRgb, emissive = 0.2f)
            }
            HeadgearStyle.AERO_HELMET -> {
                drawPart(0f, 0.72f, 0f, 0.48f, 0.48f, 0.50f, 0f, outfit.jacketRgb, emissive = 0.25f)
                drawPart(0f, 0.73f, 0.25f, 0.42f, 0.20f, 0.08f, 0f, outfit.accentRgb, emissive = 0.85f)
            }
        }

        // Arms (Left & Right)
        drawPart(-0.38f, 0.10f, 0f, 0.18f, 0.58f, 0.20f, armSwing, outfit.jacketRgb)
        drawPart(0.38f, 0.10f, 0f, 0.18f, 0.58f, 0.20f, -armSwing, outfit.jacketRgb)

        // Legs (Left & Right)
        drawPart(-0.16f, -0.48f, 0f, 0.21f, 0.56f, 0.22f, legSwing, outfit.pantsRgb)
        drawPart(0.16f, -0.48f, 0f, 0.21f, 0.56f, 0.22f, -legSwing, outfit.pantsRgb)

        // Sneakers (scale & glow when Super Sneakers active!)
        val shoeRgb = if (superShoes) PowerUpType.SUPER_SNEAKERS.rgb else outfit.shoeRgb
        drawPart(-0.16f, -0.80f, 0.08f, 0.23f * shoeScale, 0.17f * shoeScale, 0.36f * shoeScale, legSwing * 0.5f, shoeRgb, emissive = shoeEmissive)
        drawPart(0.16f, -0.80f, 0.08f, 0.23f * shoeScale, 0.17f * shoeScale, 0.36f * shoeScale, -legSwing * 0.5f, shoeRgb, emissive = shoeEmissive)

        // Backpack / Dual Jetpack Thrusters
        if (isJetpack) {
            drawPart(-0.17f, 0.16f, -0.28f, 0.20f, 0.62f, 0.22f, 0f, PowerUpType.JETPACK.rgb, emissive = 0.65f)
            drawPart(0.17f, 0.16f, -0.28f, 0.20f, 0.62f, 0.22f, 0f, PowerUpType.JETPACK.rgb, emissive = 0.65f)
        } else {
            drawPart(0f, 0.16f, -0.24f, 0.36f, 0.44f, 0.16f, 0f, outfit.accentRgb, emissive = 0.15f)
        }

        // Hoverboard Deck under feet when surfing (or hovering heroically beside runner on Home!)
        if (isHover) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, baseY + 0.06f, 0f)
            Matrix.rotateM(modelMatrix, 0, roll * 1.4f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 0.78f, 0.14f, 1.95f)
            submitMesh(meshes.box, hoverboard.primaryRgb[0], hoverboard.primaryRgb[1], hoverboard.primaryRgb[2], 1f, 0.60f)

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, px, baseY + 0.13f, 0f)
            Matrix.rotateM(modelMatrix, 0, roll * 1.4f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 0.38f, 0.06f, 1.65f)
            submitMesh(meshes.box, hoverboard.trimRgb[0], hoverboard.trimRgb[1], hoverboard.trimRgb[2], 1f, 0.75f)
        } else if (gameManager.phase == PlayPhase.HOME_PREVIEW) {
            // Showcase equipped hoverboard floating right behind runner!
            val hoverFloat = 0.95f + sin(time * 2.8f) * 0.12f
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, 1.25f, hoverFloat, -0.8f)
            Matrix.rotateM(modelMatrix, 0, -24f + sin(time * 1.2f) * 10f, 0f, 1f, 0f)
            Matrix.rotateM(modelMatrix, 0, 18f, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, 0.66f, 0.12f, 1.65f)
            submitMesh(meshes.box, hoverboard.primaryRgb[0], hoverboard.primaryRgb[1], hoverboard.primaryRgb[2], 1f, 0.55f)
        }

        // Coin Magnet Halo
        if (gameManager.powerUpManager.isActive(PowerUpType.MAGNET)) {
            val rgb = PowerUpType.MAGNET.rgb
            drawCylinder(px, baseY + 1.95f, 0f, 1.15f, 1.15f, 0.08f, (time * 240f) % 360f, rgb[0], rgb[1], rgb[2], alpha = 0.72f, emissive = 0.85f)
        }

        // Translucent Protective Shield Energy Crystal
        if (gameManager.powerUpManager.isActive(PowerUpType.SHIELD)) {
            val rgb = PowerUpType.SHIELD.rgb
            drawOctahedron(px, baseY + 1.0f, 0f, 2.35f + sin(time * 8f) * 0.08f, (time * 95f) % 360f, rgb[0], rgb[1], rgb[2], alpha = 0.34f, emissive = 0.90f)
        }
    }

    private fun drawParticles() {
        val parts = gameManager.particles
        for (i in parts.indices) {
            val p = parts[i]
            if (!p.active) continue
            val ratio = (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = p.size * (0.4f + ratio * 0.8f)
            drawBox(p.x, p.y, p.z, s, s, s, p.r, p.g, p.b, alpha = ratio, emissive = 0.85f)
        }
    }

    private fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        alpha: Float = 1f,
        emissive: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(meshes.box, r, g, b, alpha, emissive)
    }

    private fun drawRamp(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(meshes.ramp, r, g, b, 1f, emissive)
    }

    private fun drawCylinder(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotYDeg: Float,
        r: Float, g: Float, b: Float,
        alpha: Float = 1f,
        emissive: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        submitMesh(meshes.cylinder, r, g, b, alpha, emissive)
    }

    private fun drawOctahedron(
        x: Float, y: Float, z: Float,
        scale: Float,
        rotYDeg: Float,
        r: Float, g: Float, b: Float,
        alpha: Float = 1f,
        emissive: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, rotYDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, scale, scale, scale)
        submitMesh(meshes.octahedron, r, g, b, alpha, emissive)
    }

    private fun submitMesh(mesh: MeshData, r: Float, g: Float, b: Float, alpha: Float, emissive: Float) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniform4f(uColor, r, g, b, alpha)
        GLES20.glUniform1f(uEmissive, emissive)
        meshes.bindAndDraw(mesh, aPosition, aNormal)
    }

    private fun compileProgram(vsSource: String, fsSource: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSource)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSource)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val LIT_VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val LIT_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 uColor;
            uniform vec3 uFogColor;
            uniform float uFogNear;
            uniform float uFogFar;
            uniform float uEmissive;
            uniform vec3 uCameraPos;
            varying vec3 vNormal;
            varying vec3 vWorldPos;
            void main() {
                vec3 n = normalize(vNormal);
                vec3 sunDir = normalize(vec3(0.45, 0.85, 0.52));
                float diff = max(dot(n, sunDir), 0.0);
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.28, 0.30, 0.38), vec3(0.56, 0.60, 0.68), hemi);
                vec3 litColor = uColor.rgb * (ambient + vec3(0.68) * diff);
                vec3 finalRgb = mix(litColor, uColor.rgb * 1.18, clamp(uEmissive, 0.0, 1.0));
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp((dist - uFogNear) / max(uFogFar - uFogNear, 1.0), 0.0, 1.0);
                vec3 fogged = mix(finalRgb, uFogColor, fogFactor * fogFactor);
                gl_FragColor = vec4(fogged, uColor.a);
            }
        """

        private const val SKY_VERTEX_SHADER = """
            attribute vec3 aPos;
            varying float vTop;
            void main() {
                vTop = aPos.z;
                gl_Position = vec4(aPos.x, aPos.y, 0.999, 1.0);
            }
        """

        private const val SKY_FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            varying float vTop;
            void main() {
                vec3 col = mix(uHorizonColor, uTopColor, smoothstep(0.18, 0.95, vTop));
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}
