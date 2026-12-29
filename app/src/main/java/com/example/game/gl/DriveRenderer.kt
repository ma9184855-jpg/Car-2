package com.example.game.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import com.example.game.sim.CameraMode
import com.example.game.sim.GameEngine
import com.example.game.sim.GameHudState
import com.example.game.sim.GameMode
import com.example.game.sim.GamePhase
import com.example.game.sim.ParticleKind
import com.example.game.sim.PlayerCarId
import com.example.game.sim.RivalScreenBadge
import com.example.game.sim.TrafficColors
import com.example.game.sim.TrafficType
import com.example.game.world.BiomeId
import com.example.game.world.PropKind
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class DriveRenderer(
    private val engine: GameEngine,
    private val onHudUpdate: (GameHudState) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var mainShader: ShaderProgram
    private lateinit var skyShader: ShaderProgram
    private lateinit var flameShader: ShaderProgram
    private lateinit var particleShader: ShaderProgram
    private var skyQuadVao = 0
    private var particleQuadVao = 0

    // Main shader uniform locations
    private var uModel = -1
    private var uViewProj = -1
    private var uCurveX = -1
    private var uCurveY = -1
    private var uNoCurve = -1
    private var uCamPos = -1
    private var uSunDir = -1
    private var uSunColor = -1
    private var uSkyZenith = -1
    private var uSkyHorizon = -1
    private var uGroundAmbient = -1
    private var uFogColor = -1
    private var uFogDensity = -1
    private var uRoadScrollZ = -1
    private var uHeadlightStrength = -1
    private var uPlayerPos = -1
    private var uQuality = -1
    private var uTintColor = -1
    private var uTintAmount = -1
    private var uTintPaintOnly = -1
    private var uBrakeGlow = -1
    private var uEmissiveBoost = -1
    private var uTime = -1
    private var uIsRaceMode = -1
    private var uCornerAlert = -1

    // Sky shader uniform locations
    private var skyZenithLoc = -1
    private var skyMidLoc = -1
    private var skyHorizonLoc = -1
    private var skySunDirLoc = -1
    private var skySunColorLoc = -1
    private var skyStarLoc = -1
    private var skyTimeLoc = -1
    private var skyAspectLoc = -1
    private var skyPitchLoc = -1

    // Flame shader uniform locations
    private var flModelLoc = -1
    private var flViewProjLoc = -1
    private var flTimeLoc = -1
    private var flSeedLoc = -1
    private var flBurstLoc = -1
    private var flCurveXLoc = -1
    private var flCurveYLoc = -1
    private var flCamPosLoc = -1
    private var flIntensityLoc = -1
    private var flHeatGlowLoc = -1
    private var flIsCoreLoc = -1

    // Particle / soft shadow shader uniform locations
    private var ptViewProjLoc = -1
    private var ptCenterLoc = -1
    private var ptRightLoc = -1
    private var ptUpLoc = -1
    private var ptSizeLoc = -1
    private var ptCurveXLoc = -1
    private var ptCurveYLoc = -1
    private var ptColorLoc = -1
    private var ptAlphaLoc = -1
    private var ptKindLoc = -1

    // Core startup meshes (created immediately so frame 0 swaps fast under 1000ms SurfaceSyncGroup deadline)
    private lateinit var roadMesh: Mesh
    private lateinit var terrainLeftMesh: Mesh
    private lateinit var terrainRightMesh: Mesh
    private lateinit var wheelMesh: Mesh
    private lateinit var flamePlumeMesh: FlamePlumeMesh
    private val neutralPaint = MatSpec(0.92f, 0.93f, 0.95f, metallic = 0.30f, roughness = 0.20f, surfaceId = 5.0f)
    private val playerCarMeshes = java.util.EnumMap<PlayerCarId, Mesh>(PlayerCarId::class.java)

    // Lazily warmed secondary meshes (built smoothly after frame 0, zero startup freeze!)
    private var oceanLeftMesh: Mesh? = null
    private var sportsWingMesh: Mesh? = null
    private var sportsNoWingMesh: Mesh? = null
    private var sedanMesh: Mesh? = null
    private var cruiserMesh: Mesh? = null
    private var suvMesh: Mesh? = null
    private var truckMesh: Mesh? = null
    private var skyscraperMesh: Mesh? = null
    private var pineMesh: Mesh? = null
    private var palmMesh: Mesh? = null
    private var cactusMesh: Mesh? = null
    private var rockMesh: Mesh? = null
    private var lampMesh: Mesh? = null
    private var gantryMesh: Mesh? = null
    private var finishArchMesh: Mesh? = null
    private var startingGridMesh: Mesh? = null
    private var startLightBridgeMesh: Mesh? = null
    private var signalLampMesh: Mesh? = null
    private var checkpointArchMesh: Mesh? = null
    private var grandstandMesh: Mesh? = null
    private var warmupStep = 0
    private var frameIndex = 0

    // Preallocated scratch matrices & camera basis vectors
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val viewProjMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val playerChassisMat = FloatArray(16)
    private val exhaustLocalMat = FloatArray(16)
    private val wheelMat = FloatArray(16)
    private val finalWheelMat = FloatArray(16)

    private var camRightX = 1f; private var camRightY = 0f; private var camRightZ = 0f
    private var camUpX = 0f; private var camUpY = 1f; private var camUpZ = 0f
    private var camFwdX = 0f; private var camFwdY = 0f; private var camFwdZ = -1f

    private var aspect = 1.6f
    private var lastTimeNs = 0L
    private var hudTimer = 0f
    private var smoothCamX = 0f
    private var smoothCamY = 2.65f
    private var smoothCamZ = 7.2f
    private var smoothLookX = 0f
    private var smoothCamRoll = 0f
    private var prevSpeedForCam = 0f

    // Reusable shadow draw record to batch soft elliptical contact shadows in one pass
    private class ShadowItem(var x: Float = 0f, var z: Float = 0f, var w: Float = 2.4f, var l: Float = 4.9f, var alpha: Float = 0.55f)
    private val shadowPool = Array(52) { ShadowItem() }
    private var shadowCount = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glDepthFunc(GLES30.GL_LEQUAL)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glClearColor(0.06f, 0.09f, 0.16f, 1f)

        mainShader = ShaderProgram(ShaderProgram.MAIN_VERTEX, ShaderProgram.MAIN_FRAGMENT)
        skyShader = ShaderProgram(ShaderProgram.SKY_VERTEX, ShaderProgram.SKY_FRAGMENT)
        flameShader = ShaderProgram(ShaderProgram.FLAME_VERTEX, ShaderProgram.FLAME_FRAGMENT)
        particleShader = ShaderProgram(ShaderProgram.PARTICLE_VERTEX, ShaderProgram.PARTICLE_FRAGMENT)
        cacheUniforms()

        skyQuadVao = EnvironmentMeshFactory.buildSkyQuad()[0]
        particleQuadVao = FlamePlumeMesh.buildUnitQuadVao()

        // Clear previous lazy caches on EGL context recreation
        playerCarMeshes.clear()
        oceanLeftMesh = null; sportsWingMesh = null; sportsNoWingMesh = null
        sedanMesh = null; cruiserMesh = null; suvMesh = null; truckMesh = null
        skyscraperMesh = null; pineMesh = null; palmMesh = null; cactusMesh = null
        rockMesh = null; lampMesh = null; gantryMesh = null; finishArchMesh = null
        startingGridMesh = null; startLightBridgeMesh = null; signalLampMesh = null
        checkpointArchMesh = null; grandstandMesh = null
        warmupStep = 0
        frameIndex = 0

        // Build only essential geometry for an instant first frame (< 1000ms SurfaceSyncGroup limit)
        roadMesh = EnvironmentMeshFactory.buildRoadDeck(260f)
        terrainLeftMesh = EnvironmentMeshFactory.buildTerrainSide(-1f, 260f, isWater = false)
        terrainRightMesh = EnvironmentMeshFactory.buildTerrainSide(1f, 260f, isWater = false)
        wheelMesh = VehicleMeshFactory.buildWheel()
        flamePlumeMesh = FlamePlumeMesh()
        val initialCar = engine.progress.selectedCar
        playerCarMeshes[initialCar] = VehicleMeshFactory.buildSportsCar(
            withWing = initialCar.hasWing,
            paint = neutralPaint,
            exhaustOutlets = initialCar.exhaustOutlets
        )

        lastTimeNs = System.nanoTime()
    }

    private fun getOrBuildPlayerCar(car: PlayerCarId): Mesh {
        return playerCarMeshes.getOrPut(car) {
            VehicleMeshFactory.buildSportsCar(
                withWing = car.hasWing,
                paint = neutralPaint,
                exhaustOutlets = car.exhaustOutlets
            )
        }
    }

    /** Incrementally warms remaining secondary meshes across early frames after frame 0 presents. */
    private fun warmUpNextMesh() {
        when (warmupStep++) {
            0 -> if (oceanLeftMesh == null) oceanLeftMesh = EnvironmentMeshFactory.buildTerrainSide(-1f, 260f, isWater = true)
            1 -> if (sedanMesh == null) sedanMesh = VehicleMeshFactory.buildSedan(paint = neutralPaint, police = false)
            2 -> if (suvMesh == null) suvMesh = VehicleMeshFactory.buildSuv(paint = neutralPaint)
            3 -> if (truckMesh == null) truckMesh = VehicleMeshFactory.buildBoxTruck(cabPaint = neutralPaint)
            4 -> if (cruiserMesh == null) cruiserMesh = VehicleMeshFactory.buildSedan(
                paint = MatSpec(0.16f, 0.19f, 0.26f, metallic = 0.32f, roughness = 0.22f, surfaceId = 5.0f),
                police = true
            )
            5 -> if (sportsWingMesh == null) sportsWingMesh = VehicleMeshFactory.buildSportsCar(withWing = true, paint = neutralPaint)
            6 -> if (sportsNoWingMesh == null) sportsNoWingMesh = VehicleMeshFactory.buildSportsCar(withWing = false, paint = neutralPaint)
            7 -> if (palmMesh == null) palmMesh = EnvironmentMeshFactory.buildPalmTree()
            8 -> if (pineMesh == null) pineMesh = EnvironmentMeshFactory.buildPineTree()
            9 -> if (cactusMesh == null) cactusMesh = EnvironmentMeshFactory.buildCactus()
            10 -> if (rockMesh == null) rockMesh = EnvironmentMeshFactory.buildRockFormation()
            11 -> if (lampMesh == null) lampMesh = EnvironmentMeshFactory.buildStreetLampPair()
            12 -> if (gantryMesh == null) gantryMesh = EnvironmentMeshFactory.buildOverheadGantry()
            13 -> if (skyscraperMesh == null) skyscraperMesh = EnvironmentMeshFactory.buildSkyscraper()
            14 -> if (startingGridMesh == null) startingGridMesh = EnvironmentMeshFactory.buildStartingGrid()
            15 -> if (startLightBridgeMesh == null) startLightBridgeMesh = EnvironmentMeshFactory.buildStartLightBridge()
            16 -> if (signalLampMesh == null) signalLampMesh = EnvironmentMeshFactory.buildSignalLamp()
            17 -> if (finishArchMesh == null) finishArchMesh = EnvironmentMeshFactory.buildFinishArch()
            18 -> if (checkpointArchMesh == null) checkpointArchMesh = EnvironmentMeshFactory.buildCheckpointArch()
            19 -> if (grandstandMesh == null) grandstandMesh = EnvironmentMeshFactory.buildTracksideGrandstand()
            else -> { /* All secondary meshes warm */ }
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastTimeNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastTimeNs = now

        // Present frame 0 immediately; warm remaining secondary meshes one per frame afterward
        if (frameIndex > 0 && warmupStep <= 19) {
            warmUpNextMesh()
        }
        frameIndex++

        engine.stepFrame(dt)

        hudTimer += dt
        if (hudTimer >= 0.05f) {
            hudTimer = 0f
            onHudUpdate(engine.snapshotHud())
        }

        val b = engine.blendedBiome
        val tier = engine.effectiveTier
        val inRaceView = engine.mode == GameMode.RACE &&
            engine.phase != GamePhase.GARAGE &&
            engine.phase != GamePhase.MAIN_MENU &&
            engine.phase != GamePhase.LEVELS

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // Smooth responsive camera rig with accel/brake pullback & zero jarring jumps
        val shakeX = if (engine.cameraShake > 0.01f) sin(engine.worldTime * 68f) * engine.cameraShake * 0.20f else 0f
        val shakeY = if (engine.cameraShake > 0.01f) cos(engine.worldTime * 54f) * engine.cameraShake * 0.14f else 0f

        val speedAccel = ((engine.playerSpeedMs - prevSpeedForCam) / dt).coerceIn(-35f, 35f)
        prevSpeedForCam = engine.playerSpeedMs
        val accelPullback = (speedAccel * 0.018f + if (engine.isNitroFiring) 0.55f else 0f).coerceIn(-0.45f, 0.95f)

        var lookX = engine.playerX
        var lookY = 0.96f
        var lookZ = -24f
        var baseFov = if (aspect < 1.0f) 62f else 60f

        when {
            engine.phase == GamePhase.GARAGE -> {
                val orbit = engine.worldTime * 0.42f
                smoothCamX = sin(orbit) * 6.0f
                smoothCamY = 2.05f
                smoothCamZ = cos(orbit) * 6.0f
                lookX = 0f
                lookY = 0.72f
                lookZ = 0f
                smoothLookX = 0f
                baseFov = if (aspect < 1.0f) 56f else 46f
            }
            engine.phase == GamePhase.MAIN_MENU || engine.phase == GamePhase.LEVELS || engine.phase == GamePhase.SETTINGS -> {
                val orbit = sin(engine.worldTime * 0.36f) * 0.55f
                smoothCamX = engine.playerX + sin(orbit) * 6.8f
                smoothCamY = 2.45f + sin(engine.worldTime * 0.25f) * 0.22f
                smoothCamZ = 6.2f
                lookX = engine.playerX
                lookY = 0.85f
                lookZ = -1.6f
                smoothLookX = lookX
                baseFov = if (aspect < 1.0f) 58f else 48f
            }
            engine.cameraMode == CameraMode.CHASE -> {
                val isPortrait = aspect < 1.0f
                val tx = engine.playerX * (if (isPortrait) 0.90f else 0.92f)
                val targetZ = (if (isPortrait) 8.40f else 5.85f) + accelPullback * 0.55f
                val targetY = (if (isPortrait) 3.12f else 2.38f) + (if (engine.isNitroFiring) -0.06f else 0f)
                smoothCamX += (tx - smoothCamX) * (9.0f * dt).coerceAtMost(1f)
                smoothCamY += (targetY - smoothCamY) * (7.8f * dt).coerceAtMost(1f)
                smoothCamZ += (targetZ - smoothCamZ) * (6.8f * dt).coerceAtMost(1f)
                val targetLookX = engine.playerX * 0.96f + engine.curveX * 1.05f
                smoothLookX += (targetLookX - smoothLookX) * (9.6f * dt).coerceAtMost(1f)
                lookX = smoothLookX
                lookY = if (isPortrait) 0.65f else 0.92f
                lookZ = if (isPortrait) -30f else -26f
            }
            engine.cameraMode == CameraMode.COCKPIT -> {
                smoothCamX = engine.playerX
                smoothCamY = 1.18f
                smoothCamZ = 0.08f
                lookX = engine.playerX + engine.curveX * 2.0f
                lookY = 1.06f
                lookZ = -34f
                baseFov += 8f
            }
            engine.cameraMode == CameraMode.FAR -> {
                val tx = engine.playerX * 0.84f
                smoothCamX += (tx - smoothCamX) * (7.5f * dt).coerceAtMost(1f)
                smoothCamY += (4.85f - smoothCamY) * (7.0f * dt).coerceAtMost(1f)
                smoothCamZ += (11.2f + accelPullback * 0.6f - smoothCamZ) * (6.0f * dt).coerceAtMost(1f)
                val targetLookX = engine.playerX + engine.curveX * 1.6f
                smoothLookX += (targetLookX - smoothLookX) * (8.5f * dt).coerceAtMost(1f)
                lookX = smoothLookX
                lookY = 1.15f
                lookZ = -28f
            }
            engine.cameraMode == CameraMode.LOW -> {
                smoothCamX = engine.playerX
                smoothCamY = 1.05f
                smoothCamZ = -1.95f
                lookX = engine.playerX + engine.curveX * 1.8f
                lookY = 0.95f
                lookZ = -34f
                baseFov += 8f
            }
            engine.cameraMode == CameraMode.HOOD -> {
                smoothCamX = engine.playerX
                smoothCamY = 1.38f
                smoothCamZ = 0.15f
                lookX = engine.playerX + engine.curveX * 1.8f
                lookY = 1.18f
                lookZ = -32f
                baseFov += 6f
            }
        }

        // Dynamic camera turn banking/roll & subtle RPM engine micro-vibration
        val speedFactor01 = (engine.playerSpeedMs / 85f).coerceIn(0f, 1f)
        val targetCamRoll = when (engine.phase) {
            GamePhase.PLAYING -> when (engine.cameraMode) {
                CameraMode.CHASE, CameraMode.FAR -> (-engine.curveX * 0.042f * speedFactor01 + engine.chassisRoll * 0.42f).coerceIn(-0.085f, 0.085f)
                CameraMode.COCKPIT, CameraMode.HOOD -> (-engine.curveX * 0.028f * speedFactor01 + engine.chassisRoll * 0.30f).coerceIn(-0.055f, 0.055f)
                CameraMode.LOW -> (-engine.curveX * 0.022f * speedFactor01).coerceIn(-0.04f, 0.04f)
            }
            else -> 0f
        }
        smoothCamRoll += (targetCamRoll - smoothCamRoll) * (6.5f * dt).coerceAtMost(1f)
        val engineVibY = if (engine.phase == GamePhase.PLAYING && (engine.cameraMode == CameraMode.COCKPIT || engine.cameraMode == CameraMode.HOOD || engine.cameraMode == CameraMode.LOW)) {
            sin(engine.worldTime * (42f + engine.rpm * 48f)) * (0.004f + engine.rpm * 0.006f)
        } else 0f
        val offTrackVib = if (engine.isOffTrack && engine.phase == GamePhase.PLAYING) {
            sin(engine.worldTime * 72f) * 0.035f
        } else 0f

        val camX = smoothCamX + shakeX
        val camY = smoothCamY + shakeY + engineVibY + offTrackVib
        val camZ = smoothCamZ
        val fov = (baseFov + engine.fovKick).coerceIn(45f, 88f)
        val upRollX = sin(smoothCamRoll)
        val upRollY = cos(smoothCamRoll)

        // Compute billboard basis vectors directly from camera look vector
        var fx = lookX - camX; var fy = lookY - camY; var fz = lookZ - camZ
        val fLen = hypot(hypot(fx, fy), fz).coerceAtLeast(1e-5f)
        fx /= fLen; fy /= fLen; fz /= fLen
        camFwdX = fx; camFwdY = fy; camFwdZ = fz
        // right = normalize(fwd x worldUp(0,1,0)) = (-fz, 0, fx)
        val rLen = hypot(-fz, fx).coerceAtLeast(1e-5f)
        camRightX = -fz / rLen; camRightY = 0f; camRightZ = fx / rLen
        // up = right x fwd
        camUpX = camRightY * fz - camRightZ * fy
        camUpY = camRightZ * fx - camRightX * fz
        camUpZ = camRightX * fy - camRightY * fx

        Mat4.perspective(projMat, fov, aspect, 0.35f, tier.drawDistance)
        Mat4.lookAt(viewMat, camX, camY, camZ, lookX, lookY, lookZ, upRollX, upRollY, 0f)
        Mat4.multiply(viewProjMat, projMat, viewMat)

        shadowCount = 0

        // 1. Render Sky Dome Background
        GLES30.glDepthMask(false)
        skyShader.use()
        GLES30.glUniform3f(skyZenithLoc, b.skyZenith[0], b.skyZenith[1], b.skyZenith[2])
        GLES30.glUniform3f(skyMidLoc, b.skyMid[0], b.skyMid[1], b.skyMid[2])
        GLES30.glUniform3f(skyHorizonLoc, b.skyHorizon[0], b.skyHorizon[1], b.skyHorizon[2])
        GLES30.glUniform3f(skySunDirLoc, b.sunDir[0], b.sunDir[1], b.sunDir[2])
        GLES30.glUniform3f(skySunColorLoc, b.sunColor[0], b.sunColor[1], b.sunColor[2])
        GLES30.glUniform1f(skyStarLoc, b.starIntensity)
        GLES30.glUniform1f(skyTimeLoc, engine.worldTime)
        GLES30.glUniform1f(skyAspectLoc, aspect)
        GLES30.glUniform1f(skyPitchLoc, (camY - 2.5f) * 0.025f - engine.curveY * 0.04f)
        GLES30.glBindVertexArray(skyQuadVao)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        GLES30.glDepthMask(true)

        // 2. Render 3D World
        mainShader.use()
        GLES30.glUniformMatrix4fv(uViewProj, 1, false, viewProjMat, 0)
        GLES30.glUniform1f(uCurveX, engine.curveX)
        GLES30.glUniform1f(uCurveY, engine.curveY)
        GLES30.glUniform1f(uNoCurve, 0f)
        GLES30.glUniform3f(uCamPos, camX, camY, camZ)
        GLES30.glUniform3f(uSunDir, b.sunDir[0], b.sunDir[1], b.sunDir[2])
        GLES30.glUniform3f(uSunColor, b.sunColor[0], b.sunColor[1], b.sunColor[2])
        GLES30.glUniform3f(uSkyZenith, b.skyZenith[0], b.skyZenith[1], b.skyZenith[2])
        GLES30.glUniform3f(uSkyHorizon, b.skyHorizon[0], b.skyHorizon[1], b.skyHorizon[2])
        GLES30.glUniform3f(uGroundAmbient, b.groundAmbient[0], b.groundAmbient[1], b.groundAmbient[2])
        GLES30.glUniform3f(uFogColor, b.fogColor[0], b.fogColor[1], b.fogColor[2])
        GLES30.glUniform1f(uFogDensity, b.fogDensity)
        GLES30.glUniform1f(uRoadScrollZ, engine.roadScrollZ)
        GLES30.glUniform1f(uHeadlightStrength, b.headlightStrength)
        GLES30.glUniform3f(uPlayerPos, engine.playerX, 0f, 0f)
        GLES30.glUniform1f(uQuality, tier.qualityLevel)
        GLES30.glUniform1f(uTime, engine.worldTime)
        GLES30.glUniform1f(uEmissiveBoost, 0f)
        GLES30.glUniform1f(uBrakeGlow, 0f)
        GLES30.glUniform1f(uIsRaceMode, if (inRaceView) 1f else 0f)
        GLES30.glUniform1f(uCornerAlert, engine.cornerAlert)

        // Road Deck
        Mat4.identity(modelMat)
        GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
        GLES30.glUniform1f(uTintAmount, 0f)
        GLES30.glUniform1f(uTintPaintOnly, 0f)
        roadMesh.draw()

        // Flanking Terrain / Shimmering Coastal Ocean
        GLES30.glUniform3f(uTintColor, b.terrainLeft[0], b.terrainLeft[1], b.terrainLeft[2])
        GLES30.glUniform1f(uTintAmount, 1.0f)
        if (b.activeBiome == BiomeId.COASTAL_PACIFIC) {
            (oceanLeftMesh ?: terrainLeftMesh).draw()
        } else {
            terrainLeftMesh.draw()
        }
        GLES30.glUniform3f(uTintColor, b.terrainRight[0], b.terrainRight[1], b.terrainRight[2])
        terrainRightMesh.draw()

        // 3. Roadside Props & Race Infrastructure
        drawWorldProps(b.activeBiome, tier.propStep, tier.drawDistance)

        if (inRaceView) {
            drawCircuitStructures(tier.drawDistance)
            drawRivals(tier.drawDistance)
            updateProjectedRivalBadges()
        } else {
            engine.projectedRivalBadges = emptyList()
            if (engine.phase != GamePhase.GARAGE) {
                drawTraffic(tier.drawDistance)
            }
        }

        // 4. Player Supercar (hidden in Bumper LOW & interior COCKPIT cameras)
        if (engine.phase == GamePhase.GARAGE ||
            engine.phase == GamePhase.MAIN_MENU ||
            engine.phase == GamePhase.LEVELS ||
            engine.phase == GamePhase.SETTINGS ||
            (engine.cameraMode != CameraMode.LOW && engine.cameraMode != CameraMode.COCKPIT)
        ) {
            drawPlayerVehicle()
        }

        // 5. Persistent rubber tire skid marks + soft elliptical car contact shadows
        drawSkidMarks()
        drawSoftShadows()

        // 6. GPU Animated Exhaust Flames, Nitro Ground Streaks & Billboarded Particle VFX (ZERO cubes!)
        drawExhaustFlames(camX, camY, camZ)
        drawNitroTireStreaks()
        drawBillboardParticles()

        Mesh.unbind()
    }

    private fun pushShadow(x: Float, z: Float, w: Float, l: Float, alpha: Float) {
        if (shadowCount >= shadowPool.size) return
        val s = shadowPool[shadowCount++]
        s.x = x; s.z = z; s.w = w; s.l = l; s.alpha = alpha
    }

    private fun drawWorldProps(biome: BiomeId, propStep: Int, drawDist: Float) {
        val props = engine.worldProps.props
        val b = engine.blendedBiome
        for (i in props.indices) {
            val p = props[i]
            if (p.z < -drawDist || p.z > 20f) continue
            if (p.kind == PropKind.TREE_OR_TOWER && i % propStep != 0) continue

            when (p.kind) {
                PropKind.LAMP_PAIR -> {
                    val m = lampMesh ?: continue
                    GLES30.glUniform1f(uTintAmount, 0f)
                    Mat4.setTransform(modelMat, 0f, 0f, p.z)
                    GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                    m.draw()
                }
                PropKind.GANTRY -> {
                    val m = gantryMesh ?: continue
                    GLES30.glUniform1f(uTintAmount, 0f)
                    Mat4.setTransform(modelMat, 0f, 0f, p.z)
                    GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                    m.draw()
                }
                PropKind.TREE_OR_TOWER -> {
                    if (biome == BiomeId.COASTAL_PACIFIC && p.x < 0f) continue
                    when (biome) {
                        BiomeId.NEON_METROPOLIS -> {
                            val m = skyscraperMesh ?: continue
                            GLES30.glUniform3f(uTintColor, b.buildingTint[0], b.buildingTint[1], b.buildingTint[2])
                            GLES30.glUniform1f(uTintAmount, 0.85f)
                            val w = 7.2f + (p.variant * 2.1f)
                            Mat4.setTransform(modelMat, p.x * 1.25f, 0f, p.z, sx = w, sy = p.scaleY, sz = w)
                            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                            m.draw()
                        }
                        BiomeId.COASTAL_PACIFIC -> {
                            val m = palmMesh ?: continue
                            GLES30.glUniform1f(uTintAmount, 0f)
                            Mat4.setTransform(modelMat, p.x * 1.1f, 0f, p.z, rotY = p.rotY, sx = p.scaleX, sy = p.scaleX, sz = p.scaleX)
                            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                            m.draw()
                        }
                        BiomeId.RED_ROCK_CANYON -> {
                            val m = cactusMesh ?: continue
                            GLES30.glUniform1f(uTintAmount, 0f)
                            Mat4.setTransform(modelMat, p.x * 1.1f, 0f, p.z, rotY = p.rotY, sx = p.scaleX * 0.9f, sy = p.scaleX * 0.9f, sz = p.scaleX * 0.9f)
                            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                            m.draw()
                        }
                        else -> {
                            val m = pineMesh ?: continue
                            GLES30.glUniform1f(uTintAmount, 0f)
                            Mat4.setTransform(modelMat, p.x * 1.1f, 0f, p.z, rotY = p.rotY, sx = p.scaleX, sy = p.scaleX, sz = p.scaleX)
                            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                            m.draw()
                        }
                    }
                }
                PropKind.ROCK_OR_MESA -> {
                    if (biome == BiomeId.COASTAL_PACIFIC && p.x < 0f) continue
                    val m = rockMesh ?: continue
                    GLES30.glUniform3f(uTintColor, b.rockColor[0], b.rockColor[1], b.rockColor[2])
                    GLES30.glUniform1f(uTintAmount, 0.92f)
                    Mat4.setTransform(modelMat, p.x * 1.15f, 0f, p.z, rotY = p.rotY, sx = p.scaleX, sy = p.scaleY, sz = p.scaleZ)
                    GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                    m.draw()
                }
            }
        }
    }

    private fun drawCircuitStructures(drawDist: Float) {
        val lapLen = engine.activeCircuit.lapLengthMeters
        val lapDist = engine.distanceMeters - (engine.currentLap - 1) * lapLen
        GLES30.glUniform1f(uTintAmount, 0f)
        GLES30.glUniform1f(uBrakeGlow, 0f)

        // Starting grid painted directly on asphalt at race launch (12-car 2x6 staggered grid from 0m to -70m)
        if (engine.currentLap == 1 && lapDist < 120f) {
            val grid = startingGridMesh ?: EnvironmentMeshFactory.buildStartingGrid().also { startingGridMesh = it }
            Mat4.setTransform(modelMat, 0f, 0f, lapDist)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            grid.draw()
        }

        // 5-light F1 countdown start gantry suspended right over P1 & the checkered start line!
        if (engine.currentLap == 1 && lapDist < 140f) {
            val bridge = startLightBridgeMesh ?: EnvironmentMeshFactory.buildStartLightBridge().also { startLightBridgeMesh = it }
            val bulb = signalLampMesh ?: EnvironmentMeshFactory.buildSignalLamp().also { signalLampMesh = it }
            val gantryZ = lapDist - 92.0f
            Mat4.setTransform(modelMat, 0f, 0f, gantryZ)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            GLES30.glUniform1f(uTintAmount, 0f)
            GLES30.glUniform1f(uEmissiveBoost, 0f)
            bridge.draw()

            val isCountdown = engine.phase == GamePhase.COUNTDOWN
            val countVal = kotlin.math.ceil(engine.countdownTimer).toInt().coerceIn(0, 3)
            val litRedCount = if (isCountdown) when (countVal) {
                3 -> 2
                2 -> 4
                1 -> 5
                else -> 5
            } else 0
            val showGreenGo = !isCountdown && engine.raceTimerSec < 1.8f

            GLES30.glUniform1f(uTintAmount, 1.0f)
            for (i in 0 until 5) {
                val px = -2.6f + i * 1.3f
                val isLit = if (showGreenGo) true else i < litRedCount
                if (showGreenGo) {
                    GLES30.glUniform3f(uTintColor, 0.10f, 1.0f, 0.34f)
                    GLES30.glUniform1f(uEmissiveBoost, 2.2f)
                } else if (isLit) {
                    GLES30.glUniform3f(uTintColor, 1.0f, 0.14f, 0.12f)
                    GLES30.glUniform1f(uEmissiveBoost, 2.4f)
                } else {
                    GLES30.glUniform3f(uTintColor, 0.14f, 0.08f, 0.08f)
                    GLES30.glUniform1f(uEmissiveBoost, 0.0f)
                }
                Mat4.setTransform(modelMat, px, 5.98f, gantryZ + 0.25f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                bulb.draw()
                Mat4.setTransform(modelMat, px, 5.46f, gantryZ + 0.25f)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                bulb.draw()
            }
            GLES30.glUniform1f(uEmissiveBoost, 0f)
            GLES30.glUniform1f(uTintAmount, 0f)
        }

        // Trackside spectator grandstands framing start/finish straight!
        val startLineZ = -(-lapDist) // start of current lap
        val finishLineZ = -(lapLen - lapDist) // end of current lap
        val grandstandZ = if (lapDist < 170f) startLineZ else if (lapLen - lapDist < drawDist) finishLineZ else -9999f
        if (grandstandZ > -drawDist && grandstandZ < 40f) {
            val stand = grandstandMesh ?: EnvironmentMeshFactory.buildTracksideGrandstand().also { grandstandMesh = it }
            Mat4.setTransform(modelMat, 14.5f, 0f, grandstandZ)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            stand.draw()
            Mat4.setTransform(modelMat, -14.5f, 0f, grandstandZ, rotY = Math.PI.toFloat())
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            stand.draw()
        }

        // Checkered Start / Finish Arch at end of current lap (and just ahead on final straight)
        if (finishLineZ > -drawDist && finishLineZ < 28f) {
            val arch = finishArchMesh ?: EnvironmentMeshFactory.buildFinishArch().also { finishArchMesh = it }
            GLES30.glUniform1f(uEmissiveBoost, 0.14f)
            Mat4.setTransform(modelMat, 0f, 0f, finishLineZ)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            arch.draw()
            GLES30.glUniform1f(uEmissiveBoost, 0f)
        }

        // Sequential sector checkpoint arches (CP1 / CP2 / CP3)
        for (frac in engine.activeCircuit.checkpointFractions) {
            val cpZ = -(lapLen * frac - lapDist)
            if (cpZ > -drawDist && cpZ < 20f) {
                val cpArch = checkpointArchMesh ?: EnvironmentMeshFactory.buildCheckpointArch().also { checkpointArchMesh = it }
                Mat4.setTransform(modelMat, 0f, 0f, cpZ)
                GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
                cpArch.draw()
            }
        }
    }

    private fun drawPlayerVehicle() {
        val car = if (engine.phase == GamePhase.GARAGE) engine.previewCar else engine.progress.selectedCar
        val bodyMesh = getOrBuildPlayerCar(car)
        val flash = engine.hitFlash * 0.65f

        pushShadow(engine.playerX, 0f, 2.55f, 5.25f, 0.60f)

        // Chassis body with clearcoat-only paint tinting (preserves glass, carbon, vents, chrome exhausts, plates & halo taillights!)
        GLES30.glUniform3f(
            uTintColor,
            (car.colorR + flash).coerceAtMost(1f),
            (car.colorG * (1f - flash * 0.5f)).coerceAtLeast(0f),
            (car.colorB * (1f - flash * 0.5f)).coerceAtLeast(0f)
        )
        GLES30.glUniform1f(uTintAmount, 0.96f)
        GLES30.glUniform1f(uTintPaintOnly, 1f)
        GLES30.glUniform1f(uBrakeGlow, if (engine.isBraking) 2.2f else if (engine.blendedBiome.headlightStrength > 0.4f) 0.85f else 0.30f)

        Mat4.setTransform(
            playerChassisMat,
            engine.playerX,
            engine.chassisHeave,
            0f,
            rotX = engine.chassisPitch,
            rotY = engine.playerHeading,
            rotZ = engine.chassisRoll
        )
        GLES30.glUniformMatrix4fv(uModel, 1, false, playerChassisMat, 0)
        bodyMesh.draw()

        // 4 spinning & steering wheels
        GLES30.glUniform1f(uTintAmount, 0f)
        GLES30.glUniform1f(uTintPaintOnly, 0f)
        GLES30.glUniform1f(uBrakeGlow, 0f)
        drawWheel(engine.playerX, 0.36f + engine.wheelCompressionFL, -1.32f, -0.94f, engine.steerAngle, -engine.wheelSpinAngle)
        drawWheel(engine.playerX, 0.36f + engine.wheelCompressionFR, -1.32f, 0.94f, engine.steerAngle, -engine.wheelSpinAngle)
        drawWheel(engine.playerX, 0.36f + engine.wheelCompressionRL, 1.32f, -0.94f, 0f, -engine.wheelSpinAngle)
        drawWheel(engine.playerX, 0.36f + engine.wheelCompressionRR, 1.32f, 0.94f, 0f, -engine.wheelSpinAngle)
    }

    private fun drawWheel(carX: Float, y: Float, zOff: Float, xOff: Float, steerY: Float, spinX: Float) {
        Mat4.setTransform(
            wheelMat,
            carX + xOff,
            y.coerceAtLeast(0.32f),
            zOff,
            rotX = spinX,
            rotY = engine.playerHeading + steerY
        )
        GLES30.glUniformMatrix4fv(uModel, 1, false, wheelMat, 0)
        wheelMesh.draw()
    }

    private fun drawTraffic(drawDist: Float) {
        val list = engine.traffic
        for (i in list.indices) {
            val t = list[i]
            if (!t.active || t.z < -drawDist || t.z > 20f) continue

            val rotY = (if (t.oncoming) Math.PI.toFloat() else 0f) + t.steerVisual
            val col = TrafficColors.palette[t.colorIndex]
            val bodyMesh = when (t.type) {
                TrafficType.SEDAN -> sedanMesh
                TrafficType.COUPE -> sportsNoWingMesh
                TrafficType.SUV -> suvMesh
                TrafficType.BOX_TRUCK -> truckMesh
                TrafficType.CRUISER -> cruiserMesh
            } ?: continue

            pushShadow(t.x, t.z, t.type.halfWidth * 2.5f, t.type.halfLength * 2.35f, 0.56f)

            GLES30.glUniform3f(uTintColor, col[0], col[1], col[2])
            GLES30.glUniform1f(uTintAmount, if (t.type == TrafficType.CRUISER) 0f else 0.92f)
            GLES30.glUniform1f(uTintPaintOnly, if (t.type == TrafficType.CRUISER) 0f else 1f)
            GLES30.glUniform1f(uBrakeGlow, if (t.braking) 2.3f else if (engine.blendedBiome.headlightStrength > 0.4f) 0.8f else 0.25f)
            Mat4.setTransform(modelMat, t.x, 0f, t.z, rotY = rotY)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            bodyMesh.draw()

            if (t.z > -62f) {
                GLES30.glUniform1f(uTintAmount, 0f)
                GLES30.glUniform1f(uTintPaintOnly, 0f)
                GLES30.glUniform1f(uBrakeGlow, 0f)
                val wx = t.type.wheelX
                val wf = t.type.wheelZFront
                val wr = t.type.wheelZRear
                val spin = -t.wheelAngle
                Mat4.setTransform(finalWheelMat, t.x, 0.36f, t.z, rotY = rotY)
                drawLocalWheel(-wx, wf, spin)
                drawLocalWheel(wx, wf, spin)
                drawLocalWheel(-wx, wr, spin)
                drawLocalWheel(wx, wr, spin)
            }
        }
        GLES30.glUniform1f(uTintPaintOnly, 0f)
    }

    private fun drawRivals(drawDist: Float) {
        for (i in engine.rivals.indices) {
            val r = engine.rivals[i]
            if (!r.active) continue
            val relZ = -(r.distanceMeters - engine.distanceMeters)
            if (relZ < -drawDist || relZ > 22f) continue

            val col = TrafficColors.rivalPalette[r.colorIndex % TrafficColors.rivalPalette.size]
            pushShadow(r.x, relZ, 2.55f, 5.15f, 0.58f)

            GLES30.glUniform3f(uTintColor, col[0], col[1], col[2])
            GLES30.glUniform1f(uTintAmount, 0.95f)
            GLES30.glUniform1f(uTintPaintOnly, 1f)
            GLES30.glUniform1f(uBrakeGlow, if (r.braking) 2.4f else 0.55f)
            Mat4.setTransform(modelMat, r.x, 0f, relZ, rotY = r.steerVisual)
            GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
            val wingMesh = sportsWingMesh ?: VehicleMeshFactory.buildSportsCar(withWing = true, paint = neutralPaint).also { sportsWingMesh = it }
            wingMesh.draw()

            if (relZ > -62f) {
                GLES30.glUniform1f(uTintAmount, 0f)
                GLES30.glUniform1f(uTintPaintOnly, 0f)
                GLES30.glUniform1f(uBrakeGlow, 0f)
                Mat4.setTransform(finalWheelMat, r.x, 0.36f, relZ, rotY = r.steerVisual)
                val spin = -r.wheelAngle
                drawLocalWheel(-0.94f, -1.32f, spin)
                drawLocalWheel(0.94f, -1.32f, spin)
                drawLocalWheel(-0.94f, 1.32f, spin)
                drawLocalWheel(0.94f, 1.32f, spin)
            }
        }
        GLES30.glUniform1f(uTintPaintOnly, 0f)
    }

    private fun drawLocalWheel(ox: Float, oz: Float, spinX: Float) {
        Mat4.copy(finalWheelMat, wheelMat)
        Mat4.translate(wheelMat, ox, 0f, oz)
        Mat4.setTransform(modelMat, wheelMat[12], wheelMat[13], wheelMat[14], rotX = spinX)
        GLES30.glUniformMatrix4fv(uModel, 1, false, modelMat, 0)
        wheelMesh.draw()
    }

    /** Persistent rubber tire skid marks curved smoothly onto the asphalt deck. */
    private fun drawSkidMarks() {
        var anyActive = false
        for (sm in engine.skidMarks) {
            if (sm.active) { anyActive = true; break }
        }
        if (!anyActive) return

        particleShader.use()
        GLES30.glBindVertexArray(particleQuadVao)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)

        GLES30.glUniformMatrix4fv(ptViewProjLoc, 1, false, viewProjMat, 0)
        GLES30.glUniform1f(ptCurveXLoc, engine.curveX)
        GLES30.glUniform1f(ptCurveYLoc, engine.curveY)
        GLES30.glUniform3f(ptRightLoc, 1f, 0f, 0f)
        GLES30.glUniform3f(ptUpLoc, 0f, 0f, 1f)
        GLES30.glUniform3f(ptColorLoc, 0.03f, 0.03f, 0.035f)
        GLES30.glUniform1f(ptKindLoc, 3.0f)

        for (sm in engine.skidMarks) {
            if (!sm.active || sm.z < -150f || sm.z > 20f) continue
            GLES30.glUniform3f(ptCenterLoc, sm.x, 0.022f, sm.z)
            GLES30.glUniform2f(ptSizeLoc, 0.34f, sm.length)
            GLES30.glUniform1f(ptAlphaLoc, sm.alpha)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    /** Soft elliptical contact shadows rendered using the feathered particle shader (no hard rectangles). */
    private fun drawSoftShadows() {
        if (shadowCount == 0) return
        particleShader.use()
        GLES30.glBindVertexArray(particleQuadVao)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDepthMask(false)

        GLES30.glUniformMatrix4fv(ptViewProjLoc, 1, false, viewProjMat, 0)
        GLES30.glUniform1f(ptCurveXLoc, engine.curveX)
        GLES30.glUniform1f(ptCurveYLoc, engine.curveY)
        GLES30.glUniform3f(ptRightLoc, 1f, 0f, 0f)
        GLES30.glUniform3f(ptUpLoc, 0f, 0f, 1f)
        GLES30.glUniform3f(ptColorLoc, 0.01f, 0.015f, 0.025f)
        GLES30.glUniform1f(ptKindLoc, 3.0f)

        for (i in 0 until shadowCount) {
            val s = shadowPool[i]
            GLES30.glUniform3f(ptCenterLoc, s.x, 0.028f, s.z)
            GLES30.glUniform2f(ptSizeLoc, s.w, s.l)
            GLES30.glUniform1f(ptAlphaLoc, s.alpha)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun updateProjectedRivalBadges() {
        val activeIndices = mutableListOf<Int>()
        for (i in engine.rivals.indices) {
            if (engine.rivals[i].active) activeIndices.add(i)
        }
        if (activeIndices.isEmpty()) {
            engine.projectedRivalBadges = emptyList()
            return
        }
        val candidates = mutableListOf<Pair<Float, RivalScreenBadge>>()
        for (i in activeIndices) {
            val r = engine.rivals[i]
            val relZ = -(r.distanceMeters - engine.distanceMeters)
            if (relZ > 1.5f || relZ < -125f) continue

            // Real rank among all 12 racers (player + active rivals)
            var ahead = if (engine.distanceMeters > r.distanceMeters) 1 else 0
            for (j in activeIndices) {
                if (i != j && engine.rivals[j].distanceMeters > r.distanceMeters) ahead++
            }
            val rank = ahead + 1

            val wx = r.x + Mat4.worldCurveOffsetX(relZ, engine.curveX)
            val wy = 1.92f + Mat4.worldCurveOffsetY(relZ, engine.curveY)
            val wz = relZ
            val m = viewProjMat
            val cw = m[3] * wx + m[7] * wy + m[11] * wz + m[15]
            if (cw <= 0.4f) continue
            val ndcX = (m[0] * wx + m[4] * wy + m[8] * wz + m[12]) / cw
            val ndcY = (m[1] * wx + m[5] * wy + m[9] * wz + m[13]) / cw
            if (ndcX in -0.94f..0.94f && ndcY in -0.65f..0.88f) {
                candidates.add(
                    relZ to RivalScreenBadge(
                        xNorm = (ndcX + 1f) * 0.5f,
                        yNorm = (1f - ndcY) * 0.5f,
                        rank = rank,
                        colorIndex = r.colorIndex
                    )
                )
            }
        }
        // Keep only the 3 closest rivals ahead & separate overlapping screen tags cleanly
        val placed = mutableListOf<RivalScreenBadge>()
        val topCandidates = candidates.sortedByDescending { it.first }.take(3)
        for ((_, raw) in topCandidates) {
            var yAdj = raw.yNorm
            var xAdj = raw.xNorm
            for (prev in placed) {
                if (kotlin.math.abs(xAdj - prev.xNorm) < 0.17f && kotlin.math.abs(yAdj - prev.yNorm) < 0.06f) {
                    yAdj = (prev.yNorm - 0.065f).coerceAtLeast(0.18f)
                    xAdj = (xAdj + if (xAdj < 0.5f) -0.04f else 0.04f).coerceIn(0.08f, 0.88f)
                }
            }
            placed.add(raw.copy(xNorm = xAdj, yNorm = yAdj))
        }
        engine.projectedRivalBadges = placed
    }

    /** Translucent plasma speed ribbons streaking behind player rear tires during active NOS. */
    private fun drawNitroTireStreaks() {
        if (!engine.isNitroFiring || engine.phase != GamePhase.PLAYING ||
            engine.cameraMode == CameraMode.LOW || engine.cameraMode == CameraMode.COCKPIT
        ) return

        particleShader.use()
        GLES30.glBindVertexArray(particleQuadVao)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glDepthMask(false)

        GLES30.glUniformMatrix4fv(ptViewProjLoc, 1, false, viewProjMat, 0)
        GLES30.glUniform1f(ptCurveXLoc, engine.curveX)
        GLES30.glUniform1f(ptCurveYLoc, engine.curveY)
        GLES30.glUniform3f(ptRightLoc, 0f, 0f, 1f)
        GLES30.glUniform3f(ptUpLoc, 1f, 0f, 0f)
        GLES30.glUniform1f(ptKindLoc, ParticleKind.SPARK_STREAK.shaderId)

        val pulse = 0.72f + 0.28f * sin(engine.worldTime * 34f)
        val sides = floatArrayOf(-0.96f, 0.96f)
        for (sx in sides) {
            // Cyan plasma core ribbon
            GLES30.glUniform3f(ptCenterLoc, engine.playerX + sx, 0.055f, 3.0f)
            GLES30.glUniform2f(ptSizeLoc, 4.2f, 0.28f)
            GLES30.glUniform3f(ptColorLoc, 0.14f, 0.88f, 1.0f)
            GLES30.glUniform1f(ptAlphaLoc, 0.58f * pulse)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)

            // Subtle outer rose-amber heat streak flanking rear wheel arch
            GLES30.glUniform3f(ptCenterLoc, engine.playerX + sx * 1.18f, 0.05f, 3.35f)
            GLES30.glUniform2f(ptSizeLoc, 3.6f, 0.18f)
            GLES30.glUniform3f(ptColorLoc, 1.0f, 0.28f, 0.36f)
            GLES30.glUniform1f(ptAlphaLoc, 0.36f * pulse)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    /** Dedicated animated GLSL combustion exhaust flames attached rigidly to each car's ExhaustOutlet transforms. */
    private fun drawExhaustFlames(camX: Float, camY: Float, camZ: Float) {
        val showFlames = engine.isNitroFiring && engine.phase == GamePhase.PLAYING
        val heatGlow = engine.nitroHeatGlow
        if ((!showFlames && heatGlow <= 0.04f) ||
            engine.phase != GamePhase.PLAYING ||
            engine.cameraMode == CameraMode.LOW ||
            engine.cameraMode == CameraMode.COCKPIT
        ) return

        val car = engine.progress.selectedCar
        val outlets = car.exhaustOutlets
        val burst = engine.nitroBurstTimer

        flameShader.use()
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        GLES30.glDepthMask(false)

        GLES30.glUniformMatrix4fv(flViewProjLoc, 1, false, viewProjMat, 0)
        GLES30.glUniform1f(flTimeLoc, engine.worldTime)
        GLES30.glUniform1f(flBurstLoc, burst)
        GLES30.glUniform1f(flCurveXLoc, engine.curveX)
        GLES30.glUniform1f(flCurveYLoc, engine.curveY)
        GLES30.glUniform3f(flCamPosLoc, camX, camY, camZ)
        GLES30.glUniform1f(flIntensityLoc, if (showFlames) 1.0f else 0.0f)
        GLES30.glUniform1f(flHeatGlowLoc, heatGlow)

        for (i in outlets.indices) {
            val o = outlets[i]
            val seed = (i + 1) * 1.73f
            GLES30.glUniform1f(flSeedLoc, seed)

            val outerLen = (1.42f + o.radius * 4.8f) * (1f + burst * 0.55f) * if (showFlames) 1f else 0.25f
            val outerRad = o.radius * 1.18f * (1f + burst * 0.22f)

            // 1. Outer turbulent fiery orange-yellow combustion plume
            Mat4.setTransform(exhaustLocalMat, o.x, o.y, o.z - 0.02f, sx = outerRad, sy = outerRad, sz = outerLen)
            Mat4.multiply(modelMat, playerChassisMat, exhaustLocalMat)
            GLES30.glUniformMatrix4fv(flModelLoc, 1, false, modelMat, 0)
            GLES30.glUniform1f(flIsCoreLoc, 0.0f)
            flamePlumeMesh.draw()

            // 2. Inner incandescent white-yellow -> electric cobalt-blue plasma core
            val coreLen = outerLen * 0.56f
            val coreRad = o.radius * 0.72f
            Mat4.setTransform(exhaustLocalMat, o.x, o.y, o.z - 0.02f, sx = coreRad, sy = coreRad, sz = coreLen)
            Mat4.multiply(modelMat, playerChassisMat, exhaustLocalMat)
            GLES30.glUniformMatrix4fv(flModelLoc, 1, false, modelMat, 0)
            GLES30.glUniform1f(flIsCoreLoc, 1.0f)
            flamePlumeMesh.draw()
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    /** Billboarded soft smoke puffs, directional spark streaks, impact flashes & exhaust embers (ZERO cubes!). */
    private fun drawBillboardParticles() {
        particleShader.use()
        GLES30.glBindVertexArray(particleQuadVao)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)

        GLES30.glUniformMatrix4fv(ptViewProjLoc, 1, false, viewProjMat, 0)
        GLES30.glUniform1f(ptCurveXLoc, engine.curveX)
        GLES30.glUniform1f(ptCurveYLoc, engine.curveY)

        // Pass 1: Normal alpha-blended soft radial tire smoke & dust puffs
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform3f(ptRightLoc, camRightX, camRightY, camRightZ)
        GLES30.glUniform3f(ptUpLoc, camUpX, camUpY, camUpZ)
        GLES30.glUniform1f(ptKindLoc, ParticleKind.SMOKE_PUFF.shaderId)
        for (p in engine.particles) {
            if (!p.active || p.kind != ParticleKind.SMOKE_PUFF) continue
            val t = 1f - (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = p.size + (p.endSize - p.size) * t
            val alpha = ((1f - t) * (1f - t) * 0.42f).coerceIn(0f, 0.5f)
            GLES30.glUniform3f(ptCenterLoc, p.x, p.y, p.z)
            GLES30.glUniform2f(ptSizeLoc, s, s)
            GLES30.glUniform3f(ptColorLoc, p.r, p.g, p.b)
            GLES30.glUniform1f(ptAlphaLoc, alpha)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        }

        // Pass 2: Additive velocity-aligned spark streaks, impact flashes & glowing exhaust embers
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        for (p in engine.particles) {
            if (!p.active || p.kind == ParticleKind.SMOKE_PUFF) continue
            val life01 = (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = p.endSize + (p.size - p.endSize) * life01
            GLES30.glUniform3f(ptCenterLoc, p.x, p.y, p.z)
            GLES30.glUniform3f(ptColorLoc, p.r, p.g, p.b)
            GLES30.glUniform1f(ptKindLoc, p.kind.shaderId)

            if (p.kind == ParticleKind.SPARK_STREAK) {
                // Stretch quad cleanly along 3D velocity direction facing camera!
                val vLen = hypot(hypot(p.vx, p.vy), p.vz).coerceAtLeast(0.1f)
                val dx = p.vx / vLen; val dy = p.vy / vLen; val dz = p.vz / vLen
                // Side = normalize(dir x camFwd)
                var sx = dy * camFwdZ - dz * camFwdY
                var sy = dz * camFwdX - dx * camFwdZ
                var sz = dx * camFwdY - dy * camFwdX
                val sLen = hypot(hypot(sx, sy), sz)
                if (sLen < 0.01f) {
                    sx = camRightX; sy = camRightY; sz = camRightZ
                } else {
                    sx /= sLen; sy /= sLen; sz /= sLen
                }
                val streakLen = (s * (1.2f + (vLen * 0.08f))).coerceIn(0.28f, 1.35f)
                val streakThick = (s * 0.14f).coerceIn(0.035f, 0.09f)
                GLES30.glUniform3f(ptRightLoc, dx, dy, dz)
                GLES30.glUniform3f(ptUpLoc, sx, sy, sz)
                GLES30.glUniform2f(ptSizeLoc, streakLen, streakThick)
                GLES30.glUniform1f(ptAlphaLoc, life01 * 0.98f)
            } else {
                GLES30.glUniform3f(ptRightLoc, camRightX, camRightY, camRightZ)
                GLES30.glUniform3f(ptUpLoc, camUpX, camUpY, camUpZ)
                GLES30.glUniform2f(ptSizeLoc, s, s)
                GLES30.glUniform1f(ptAlphaLoc, life01 * if (p.kind == ParticleKind.IMPACT_FLASH) 0.92f else 0.88f)
            }
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4)
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
    }

    private fun cacheUniforms() {
        uModel = mainShader.uniformLocation("uModel")
        uViewProj = mainShader.uniformLocation("uViewProj")
        uCurveX = mainShader.uniformLocation("uCurveX")
        uCurveY = mainShader.uniformLocation("uCurveY")
        uNoCurve = mainShader.uniformLocation("uNoCurve")
        uCamPos = mainShader.uniformLocation("uCamPos")
        uSunDir = mainShader.uniformLocation("uSunDir")
        uSunColor = mainShader.uniformLocation("uSunColor")
        uSkyZenith = mainShader.uniformLocation("uSkyZenith")
        uSkyHorizon = mainShader.uniformLocation("uSkyHorizon")
        uGroundAmbient = mainShader.uniformLocation("uGroundAmbient")
        uFogColor = mainShader.uniformLocation("uFogColor")
        uFogDensity = mainShader.uniformLocation("uFogDensity")
        uRoadScrollZ = mainShader.uniformLocation("uRoadScrollZ")
        uHeadlightStrength = mainShader.uniformLocation("uHeadlightStrength")
        uPlayerPos = mainShader.uniformLocation("uPlayerPos")
        uQuality = mainShader.uniformLocation("uQuality")
        uTintColor = mainShader.uniformLocation("uTintColor")
        uTintAmount = mainShader.uniformLocation("uTintAmount")
        uTintPaintOnly = mainShader.uniformLocation("uTintPaintOnly")
        uBrakeGlow = mainShader.uniformLocation("uBrakeGlow")
        uEmissiveBoost = mainShader.uniformLocation("uEmissiveBoost")
        uTime = mainShader.uniformLocation("uTime")
        uIsRaceMode = mainShader.uniformLocation("uIsRaceMode")
        uCornerAlert = mainShader.uniformLocation("uCornerAlert")

        skyZenithLoc = skyShader.uniformLocation("uSkyZenith")
        skyMidLoc = skyShader.uniformLocation("uSkyMid")
        skyHorizonLoc = skyShader.uniformLocation("uSkyHorizon")
        skySunDirLoc = skyShader.uniformLocation("uSunDir")
        skySunColorLoc = skyShader.uniformLocation("uSunColor")
        skyStarLoc = skyShader.uniformLocation("uStarIntensity")
        skyTimeLoc = skyShader.uniformLocation("uTime")
        skyAspectLoc = skyShader.uniformLocation("uAspect")
        skyPitchLoc = skyShader.uniformLocation("uPitchOffset")

        flModelLoc = flameShader.uniformLocation("uModel")
        flViewProjLoc = flameShader.uniformLocation("uViewProj")
        flTimeLoc = flameShader.uniformLocation("uTime")
        flSeedLoc = flameShader.uniformLocation("uSeed")
        flBurstLoc = flameShader.uniformLocation("uBurst")
        flCurveXLoc = flameShader.uniformLocation("uCurveX")
        flCurveYLoc = flameShader.uniformLocation("uCurveY")
        flCamPosLoc = flameShader.uniformLocation("uCamPos")
        flIntensityLoc = flameShader.uniformLocation("uIntensity")
        flHeatGlowLoc = flameShader.uniformLocation("uHeatGlow")
        flIsCoreLoc = flameShader.uniformLocation("uIsCore")

        ptViewProjLoc = particleShader.uniformLocation("uViewProj")
        ptCenterLoc = particleShader.uniformLocation("uCenter")
        ptRightLoc = particleShader.uniformLocation("uRight")
        ptUpLoc = particleShader.uniformLocation("uUp")
        ptSizeLoc = particleShader.uniformLocation("uSize")
        ptCurveXLoc = particleShader.uniformLocation("uCurveX")
        ptCurveYLoc = particleShader.uniformLocation("uCurveY")
        ptColorLoc = particleShader.uniformLocation("uColor")
        ptAlphaLoc = particleShader.uniformLocation("uAlpha")
        ptKindLoc = particleShader.uniformLocation("uKind")
    }
}
