package com.example.game.sim

import com.example.game.world.BiomeId
import com.example.game.world.BiomePresets
import com.example.game.world.BlendedBiome
import com.example.game.world.CircuitDefinition
import com.example.game.world.CircuitLibrary
import com.example.game.world.WorldPropsManager
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

class TrafficVehicle(
    var active: Boolean = false,
    var type: TrafficType = TrafficType.SEDAN,
    var lane: Int = 2,
    var targetLane: Int = 2,
    var x: Float = 1.8f,
    var z: Float = -60f,
    var speedMs: Float = 24f,
    var targetSpeedMs: Float = 24f,
    var braking: Boolean = false,
    var wheelAngle: Float = 0f,
    var colorIndex: Int = 0,
    var oncoming: Boolean = false,
    var steerVisual: Float = 0f,
    var laneChangeCooldown: Float = 3f,
    var nearMissAwarded: Boolean = false
)

class RivalCar(
    var active: Boolean = false,
    var lane: Int = 0,
    var targetLane: Int = 0,
    var x: Float = -5.4f,
    var distanceMeters: Float = 0f,
    var speedMs: Float = 0f,
    var braking: Boolean = false,
    var steerVisual: Float = 0f,
    var wheelAngle: Float = 0f,
    var colorIndex: Int = 0,
    var laneCooldown: Float = 2.0f
)

enum class ParticleKind(val shaderId: Float) {
    SPARK_STREAK(0f),
    SMOKE_PUFF(1f),
    IMPACT_FLASH(2f),
    EXHAUST_EMBER(4f)
}

data class RivalMinimapDot(
    val lapProgress01: Float,
    val colorIndex: Int
)

data class RivalScreenBadge(
    val xNorm: Float,
    val yNorm: Float,
    val rank: Int,
    val colorIndex: Int
)

class SparkParticle(
    var active: Boolean = false,
    var kind: ParticleKind = ParticleKind.SPARK_STREAK,
    var x: Float = 0f,
    var y: Float = 0f,
    var z: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var life: Float = 0f,
    var maxLife: Float = 0.45f,
    var size: Float = 0.25f,
    var endSize: Float = 0.08f,
    var r: Float = 1f,
    var g: Float = 0.72f,
    var b: Float = 0.2f
)

data class GameHudState(
    val phase: GamePhase = GamePhase.MAIN_MENU,
    val mode: GameMode = GameMode.RACE,
    val speedKmh: Int = 0,
    val gear: Int = 1,
    val rpmFraction: Float = 0.15f,
    val nitro: Float = 1f,
    val nitroActive: Boolean = false,
    val drifting: Boolean = false,
    val score: Long = 0L,
    val bestScore: Long = 0L,
    val distanceKm: Float = 0f,
    val bestDistanceKm: Float = 0f,
    val raceTargetMeters: Float = 1400f,
    val raceTimerSec: Float = 0f,
    val racePosition: Int = 1,
    val totalRacers: Int = 4,
    val countdownValue: Int = 0,
    val currentLevel: RaceLevel = RaceLevels.all.first(),
    val unlockedLevelId: Int = 1,
    val levelResults: Map<Int, LevelProgress> = emptyMap(),
    val lastStarsEarned: Int = 0,
    val coinsEarnedThisRun: Int = 0,
    val coins: Int = 600,
    val unlockedCars: Set<PlayerCarId> = setOf(PlayerCarId.APEX_GT),
    val selectedCar: PlayerCarId = PlayerCarId.APEX_GT,
    val previewCar: PlayerCarId = PlayerCarId.APEX_GT,
    val previewUpgrades: UpgradeStats = UpgradeStats(),
    val topSpeedKmh: Int = 0,
    val nearMissCount: Int = 0,
    val comboMultiplier: Int = 1,
    val nearMissBannerText: String = "",
    val nearMissBannerTimer: Float = 0f,
    val integrity: Int = 3,
    val maxIntegrity: Int = 3,
    val isNewRecord: Boolean = false,
    val lockedBiome: BiomeId? = null,
    val activeBiome: BiomeId = BiomeId.COASTAL_PACIFIC,
    val twoWayTraffic: Boolean = false,
    val controlScheme: ControlScheme = ControlScheme.BUTTONS,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val graphicsTier: GraphicsTier = GraphicsTier.AUTO,
    val effectiveQuality: GraphicsTier = GraphicsTier.HIGH,
    val fps: Int = 60,
    val audioMuted: Boolean = false,
    val audioVolume: Float = 0.85f,
    val hitFlash: Float = 0f,
    val circuitId: Int = 0,
    val lap: Int = 1,
    val totalLaps: Int = 2,
    val remainingLaps: Int = 2,
    val lapTimeSec: Float = 0f,
    val bestLapSec: Float = 0f,
    val nextCheckpoint: Int = 0,
    val playerLapProgress: Float = 0f,
    val rivalDots: List<RivalMinimapDot> = emptyList(),
    val steerVisualNorm: Float = 0f,
    val rivalBadges: List<RivalScreenBadge> = emptyList(),
    val difficulty: DifficultyLevel = DifficultyLevel.NORMAL,
    val nextTurnDir: Float = 0f,
    val nextTurnSeverity: Float = 0f
)

class GameEngine(
    val soundEngine: SoundEngine,
    val progress: ProgressStore,
    private val onHapticImpact: (Boolean) -> Unit
) {
    val laneCenters = floatArrayOf(-5.4f, -1.8f, 1.8f, 5.4f)
    private val roadHalfWidth = 8.4f
    private val rng = Random(System.currentTimeMillis())

    val worldProps = WorldPropsManager()
    val blendedBiome = BlendedBiome()
    val traffic = Array(32) { TrafficVehicle() }
    val rivals = Array(11) { RivalCar() }
    val particles = Array(110) { SparkParticle() }
    var activeCircuit: CircuitDefinition = CircuitLibrary.byId(0)

    // Navigation & active setup
    @Volatile var phase: GamePhase = GamePhase.MAIN_MENU
    @Volatile var mode: GameMode = GameMode.RACE
    @Volatile var currentLevel: RaceLevel = RaceLevels.byId(progress.unlockedLevelId)
    @Volatile var previewCar: PlayerCarId = progress.selectedCar
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE

    // Player live input
    @Volatile var inputSteer: Float = 0f
    @Volatile var inputGas: Float = 0f
    @Volatile var inputBrake: Float = 0f
    @Volatile var inputHandbrake: Boolean = false
    @Volatile var inputNitro: Boolean = false
    @Volatile var projectedRivalBadges: List<RivalScreenBadge> = emptyList()

    // Player physics state (4-wheel suspension & chassis dynamics)
    var playerX = 1.8f
    var playerVx = 0f
    var playerSpeedMs = 24f
    var playerHeading = 0f
    var steerAngle = 0f
    var wheelSpinAngle = 0f
    var chassisPitch = 0f
    var chassisRoll = 0f
    var chassisHeave = 0f
    var chassisHeaveVel = 0f
    var wheelCompressionFL = 0f
    var wheelCompressionFR = 0f
    var wheelCompressionRL = 0f
    var wheelCompressionRR = 0f

    var gear = 1
    var rpm = 0.22f
    var nitro = 1f
    var isBraking = false
    var isNitroFiring = false
    var nitroBurstTimer = 0f
    var nitroHeatGlow = 0f
    var nitroCooldownTimer = 0f
    private var wasNitroFiring = false
    private val chassisScratchMat = FloatArray(16)
    private val exhaustWorldPt = FloatArray(3)
    var isDrifting = false
    var roadScrollZ = 0f
    var distanceMeters = 0f
    var worldTime = 0f
    var curveX = 0f
    var curveY = 0f
    var cameraShake = 0f
    var fovKick = 0f
    var hitFlash = 0f
    var hitInvulnTimer = 0f

    // Race & Endless telemetry
    var countdownTimer = 0f
    private var lastCountdownBeep = 4
    var raceTimerSec = 0f
    var racePosition = 1
    var currentLap = 1
    var currentLapTimeSec = 0f
    var bestLapSec = 0f
    var nextCheckpoint = 0 // 0 -> CP1, 1 -> CP2, 2 -> CP3, 3 -> Finish line valid!
    var cornerAlert = 0f
    var lastStarsEarned = 0
    var coinsEarnedThisRun = 0
    var score = 0L
    var topSpeedKmh = 0
    var nearMissCount = 0
    var comboMultiplier = 1
    var comboTimer = 0f
    var nearMissBannerText = ""
    var nearMissBannerTimer = 0f
    var integrity = 3
    val maxIntegrity = 3
    var isNewRecord = false
    private var prevPhaseBeforeSettings = GamePhase.MAIN_MENU

    // Adaptive graphics telemetry
    var effectiveTier: GraphicsTier = GraphicsTier.HIGH
    private var frameTimeAccum = 0f
    private var frameCountAccum = 0
    var currentFps = 60

    private var accumulator = 0f
    private val fixedDt = 1f / 60f
    private var nextSpawnTimer = 0.3f

    init {
        soundEngine.volume = progress.audioVolume
        effectiveTier = if (progress.graphicsTier == GraphicsTier.AUTO) GraphicsTier.HIGH else progress.graphicsTier
        blendedBiome.blend(BiomePresets.all[0], BiomePresets.all[0], 0f)
        seedInitialTraffic(false)
    }

    // --- Navigation & Garage Actions ---

    fun openMainMenu() {
        phase = GamePhase.MAIN_MENU
        previewCar = progress.selectedCar
        playerX = 0f
        playerVx = 0f
        playerSpeedMs = 24f
        playerHeading = 0f
        chassisRoll = 0f
        chassisPitch = 0f
        isNitroFiring = false
        isDrifting = false
        cameraShake = 0f
        hitFlash = 0f
        clearInputs()
        projectedRivalBadges = emptyList()
        for (r in rivals) r.active = false
        seedInitialTraffic(false)
    }

    fun openGarage() {
        phase = GamePhase.GARAGE
        previewCar = progress.selectedCar
        playerX = 0f
        playerVx = 0f
        playerSpeedMs = 0f
        playerHeading = 0f
        chassisRoll = 0f
        chassisPitch = 0f
        isNitroFiring = false
        isDrifting = false
        clearInputs()
        projectedRivalBadges = emptyList()
        for (r in rivals) r.active = false
    }

    fun openLevels() {
        phase = GamePhase.LEVELS
        clearInputs()
    }

    fun openSettings() {
        if (phase != GamePhase.SETTINGS) {
            prevPhaseBeforeSettings = if (phase == GamePhase.PAUSED) GamePhase.PAUSED else GamePhase.MAIN_MENU
        }
        phase = GamePhase.SETTINGS
    }

    fun closeSettings() {
        phase = prevPhaseBeforeSettings
    }

    fun prevGarageCar() {
        val list = PlayerCarId.entries
        val idx = (previewCar.ordinal - 1 + list.size) % list.size
        previewCar = list[idx]
    }

    fun nextGarageCar() {
        val list = PlayerCarId.entries
        val idx = (previewCar.ordinal + 1) % list.size
        previewCar = list[idx]
    }

    fun selectOrUnlockPreviewCar(): Boolean {
        if (progress.unlockedCars.contains(previewCar)) {
            progress.selectedCar = previewCar
            progress.save()
            return true
        }
        if (progress.coins >= previewCar.unlockCost) {
            progress.coins -= previewCar.unlockCost
            progress.unlockedCars.add(previewCar)
            progress.selectedCar = previewCar
            progress.save()
            return true
        }
        return false
    }

    fun upgradePreviewCar(type: UpgradeType): Boolean {
        if (!progress.unlockedCars.contains(previewCar)) return false
        val cur = progress.getUpgrades(previewCar)
        val lvl = when (type) {
            UpgradeType.ENGINE -> cur.engine
            UpgradeType.ACCEL -> cur.accel
            UpgradeType.HANDLING -> cur.handling
            UpgradeType.NITRO -> cur.nitro
        }
        if (lvl >= UpgradeStats.MAX_LEVEL) return false
        val cost = UpgradeStats.costForNext(lvl)
        if (progress.coins < cost) return false
        progress.coins -= cost
        progress.upgrades[previewCar] = when (type) {
            UpgradeType.ENGINE -> cur.copy(engine = cur.engine + 1)
            UpgradeType.ACCEL -> cur.copy(accel = cur.accel + 1)
            UpgradeType.HANDLING -> cur.copy(handling = cur.handling + 1)
            UpgradeType.NITRO -> cur.copy(nitro = cur.nitro + 1)
        }
        progress.save()
        return true
    }

    // --- Race & Endless Launch Actions ---

    fun startRace(levelId: Int = currentLevel.id) {
        mode = GameMode.RACE
        currentLevel = RaceLevels.byId(levelId)
        activeCircuit = CircuitLibrary.byId(currentLevel.circuitId)
        phase = GamePhase.COUNTDOWN
        countdownTimer = 3.2f
        lastCountdownBeep = 4
        resetRunState(twoWay = false)
        // Clear civilian highway traffic in organized circuit RACE mode!
        for (t in traffic) t.active = false
        // Player starts P12 at the rear of the painted 2x6 12-car starting grid (+2.75, 0)
        playerX = 2.75f
        playerSpeedMs = 0f
        currentLap = 1
        currentLapTimeSec = 0f
        bestLapSec = 0f
        nextCheckpoint = 0
        // Staggered 2x6 FIA starting grid matched 1:1 with EnvironmentMeshFactory.buildStartingGrid():
        // P1 (-2.75, +66m), P2 (+2.75, +60m), ..., P11 (-2.75, +6m), P12 player (+2.75, 0m)
        for (i in rivals.indices) {
            val r = rivals[i]
            r.active = i < currentLevel.rivalCount
            r.lane = i % 4
            r.targetLane = r.lane
            r.x = if (i % 2 == 0) -2.75f else 2.75f
            r.distanceMeters = (11 - i) * 6.0f
            r.speedMs = 0f
            r.braking = false
            r.steerVisual = 0f
            r.colorIndex = i % TrafficColors.rivalPalette.size
            r.laneCooldown = 1.0f + (i % 4) * 0.45f
        }
    }

    fun startEndless() {
        mode = GameMode.ENDLESS
        phase = GamePhase.PLAYING
        resetRunState(twoWay = progress.twoWayEndless)
        playerX = 1.8f
        playerSpeedMs = 15f
        projectedRivalBadges = emptyList()
        for (r in rivals) r.active = false
    }

    fun startNextRace() {
        val nextId = (currentLevel.id + 1).coerceAtMost(RaceLevels.all.size)
        startRace(nextId)
    }

    fun restartCurrentRun() {
        if (mode == GameMode.RACE) startRace(currentLevel.id) else startEndless()
    }

    private fun resetRunState(twoWay: Boolean) {
        playerVx = 0f
        playerHeading = 0f
        steerAngle = 0f
        chassisPitch = 0f
        chassisRoll = 0f
        chassisHeave = 0f
        chassisHeaveVel = 0f
        nitro = 1f
        distanceMeters = 0f
        raceTimerSec = 0f
        racePosition = if (mode == GameMode.RACE) (currentLevel.rivalCount + 1) else 1
        score = 0L
        topSpeedKmh = 0
        nearMissCount = 0
        comboMultiplier = 1
        comboTimer = 0f
        nearMissBannerText = ""
        nearMissBannerTimer = 0f
        coinsEarnedThisRun = 0
        lastStarsEarned = 0
        integrity = maxIntegrity
        isNewRecord = false
        cameraShake = 0f
        hitFlash = 0f
        hitInvulnTimer = 0.8f
        clearInputs()
        for (p in particles) p.active = false
        seedInitialTraffic(twoWay)
    }

    private fun clearInputs() {
        inputGas = 0f
        inputBrake = 0f
        inputSteer = 0f
        inputHandbrake = false
        inputNitro = false
    }

    fun pauseRun() {
        if (phase == GamePhase.PLAYING || phase == GamePhase.COUNTDOWN) {
            phase = GamePhase.PAUSED
        }
    }

    fun resumeRun() {
        if (phase == GamePhase.PAUSED) {
            phase = if (countdownTimer > 0f && mode == GameMode.RACE) GamePhase.COUNTDOWN else GamePhase.PLAYING
        }
    }

    fun cycleCamera() {
        val all = CameraMode.entries
        cameraMode = all[(cameraMode.ordinal + 1) % all.size]
    }

    fun setGraphics(tier: GraphicsTier) {
        progress.graphicsTier = tier
        if (tier != GraphicsTier.AUTO) effectiveTier = tier
        progress.save()
    }

    fun setDifficulty(level: DifficultyLevel) {
        progress.difficulty = level
        progress.save()
    }

    fun setVolume(vol: Float) {
        progress.audioVolume = vol.coerceIn(0f, 1f)
        soundEngine.volume = progress.audioVolume
        progress.save()
    }

    fun activeTrafficIsTwoWay(): Boolean =
        if (mode == GameMode.RACE && phase != GamePhase.MAIN_MENU && phase != GamePhase.GARAGE && phase != GamePhase.LEVELS) {
            currentLevel.twoWayTraffic
        } else {
            progress.twoWayEndless
        }

    // --- Simulation Loop ---

    fun stepFrame(rawDt: Float) {
        val dt = rawDt.coerceIn(0f, 0.05f)
        frameTimeAccum += rawDt
        frameCountAccum++
        if (frameTimeAccum >= 0.75f) {
            currentFps = (frameCountAccum / frameTimeAccum).toInt().coerceIn(1, 144)
            if (progress.graphicsTier == GraphicsTier.AUTO) {
                effectiveTier = when {
                    currentFps < 28 -> GraphicsTier.LOW
                    currentFps < 42 -> GraphicsTier.MEDIUM
                    currentFps < 54 -> GraphicsTier.HIGH
                    else -> GraphicsTier.ULTRA
                }
            }
            frameTimeAccum = 0f
            frameCountAccum = 0
        }

        if (phase == GamePhase.PAUSED || phase == GamePhase.SETTINGS || phase == GamePhase.LEVELS) {
            soundEngine.update(0.05f, 0.12f, false, false, true)
            return
        }

        accumulator += dt
        var steps = 0
        while (accumulator >= fixedDt && steps < 4) {
            fixedStep(fixedDt)
            accumulator -= fixedDt
            steps++
        }
    }

    private fun fixedStep(dt: Float) {
        worldTime += dt
        updateBiomeBlend()

        // Drive 3D road curvature from the real CircuitPath during RACE mode, smooth procedural curves otherwise!
        if (phase == GamePhase.GARAGE) {
            curveX = 0f
            curveY = 0f
            cornerAlert = 0f
        } else if (mode == GameMode.RACE && phase != GamePhase.MAIN_MENU && phase != GamePhase.LEVELS) {
            val lapDist = distanceMeters % activeCircuit.lapLengthMeters
            val targetCx = activeCircuit.curvatureAt(lapDist) * 1.15f
            val targetCy = activeCircuit.slopeAt(lapDist)
            curveX += (targetCx - curveX) * (2.6f * dt).coerceAtMost(1f)
            curveY += (targetCy - curveY) * (2.2f * dt).coerceAtMost(1f)
            cornerAlert = activeCircuit.lookAheadCornerIntensity(lapDist, 75f)
        } else {
            curveX = sin(worldTime * 0.14f) * 0.55f + sin(worldTime * 0.057f) * 0.45f
            curveY = sin(worldTime * 0.105f) * 0.35f + sin(worldTime * 0.043f) * 0.25f
            cornerAlert = 0f
        }

        when (phase) {
            GamePhase.MAIN_MENU -> updateMenuCruise(dt)
            GamePhase.GARAGE -> updateGarageShowroom(dt)
            GamePhase.COUNTDOWN -> updateCountdown(dt)
            GamePhase.PLAYING -> updatePlaying(dt)
            GamePhase.WRECKED, GamePhase.RACE_RESULTS -> updatePostRun(dt)
            GamePhase.PAUSED, GamePhase.LEVELS, GamePhase.SETTINGS -> {}
        }

        val deltaZ = playerSpeedMs * dt
        roadScrollZ = (roadScrollZ - deltaZ) % 2000f
        worldProps.update(deltaZ)
        wheelSpinAngle += (playerSpeedMs / 0.36f) * dt
        updateParticles(dt)

        cameraShake = (cameraShake - dt * 2.4f).coerceAtLeast(0f)
        hitFlash = (hitFlash - dt * 2.8f).coerceAtLeast(0f)
        hitInvulnTimer = (hitInvulnTimer - dt).coerceAtLeast(0f)
        if (nearMissBannerTimer > 0f) nearMissBannerTimer = (nearMissBannerTimer - dt).coerceAtLeast(0f)
        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) comboMultiplier = 1
        }

        val speedNorm = (playerSpeedMs / 95f).coerceIn(0f, 1f)
        val screech = phase == GamePhase.PLAYING && (
            isDrifting || abs(playerVx) > 6.0f || (isBraking && playerSpeedMs > 18f)
        )
        soundEngine.update(
            speedNorm = speedNorm,
            rpmNorm = rpm,
            nitroOn = isNitroFiring,
            screeching = screech,
            muted = progress.audioMuted || (phase != GamePhase.PLAYING && phase != GamePhase.COUNTDOWN)
        )
    }

    private fun updateMenuCruise(dt: Float) {
        val targetX = sin(worldTime * 0.38f) * 2.2f
        playerVx = (targetX - playerX) * 1.4f
        playerX += playerVx * dt
        playerSpeedMs = 24f
        steerAngle = (playerVx * 0.08f).coerceIn(-0.22f, 0.22f)
        playerHeading = -playerVx * 0.025f
        chassisRoll += (playerVx * 0.014f - chassisRoll) * 6f * dt
        chassisPitch *= 0.9f
        isNitroFiring = false
        isBraking = false
        isDrifting = false
        updateSuspension(dt, 0f, playerVx)
        updateTraffic(dt, collideWithPlayer = false, twoWay = progress.twoWayEndless)
    }

    private fun updateGarageShowroom(dt: Float) {
        playerX = 0f
        playerVx = 0f
        playerSpeedMs = 0f
        playerHeading = 0f
        steerAngle = 0.22f
        chassisRoll *= 0.85f
        chassisPitch *= 0.85f
        isNitroFiring = false
        isBraking = false
        isDrifting = false
        updateSuspension(dt, 0f, 0f)
    }

    private fun updateCountdown(dt: Float) {
        countdownTimer -= dt
        rpm = 0.45f + sin(worldTime * 16f).coerceAtLeast(0f) * 0.22f
        isNitroFiring = false
        isBraking = true
        updateSuspension(dt, 0f, 0f)
        val countInt = kotlin.math.ceil(countdownTimer).toInt().coerceIn(0, 3)
        if (countInt in 1..3 && countInt < lastCountdownBeep) {
            lastCountdownBeep = countInt
            soundEngine.playCountdownBeep(high = false)
        }
        if (countdownTimer <= 0f) {
            countdownTimer = 0f
            phase = GamePhase.PLAYING
            playerSpeedMs = 12f
            soundEngine.playCountdownBeep(high = true)
        }
    }

    private fun updatePostRun(dt: Float) {
        playerSpeedMs = (playerSpeedMs - 14f * dt).coerceAtLeast(0f)
        playerVx *= 0.92f
        playerX = (playerX + playerVx * dt).coerceIn(-roadHalfWidth, roadHalfWidth)
        isNitroFiring = false
        isDrifting = false
        isBraking = true
        updateSuspension(dt, -6f, playerVx)
        updateTraffic(dt, collideWithPlayer = false, twoWay = activeTrafficIsTwoWay())
    }

    private fun updatePlaying(dt: Float) {
        val car = progress.selectedCar
        val upg = progress.getUpgrades(car)
        val maxBaseSpeedMs = (car.topSpeedKmh * upg.speedMultiplier()) / 3.6f
        val accelBoost = car.accelPower * upg.accelMultiplier()
        val gripMult = car.grip * upg.gripMultiplier()
        val nitroCap = car.nitroCapacity * upg.nitroMultiplier()

        val wantsGas = inputGas > 0.05f
        val wantsBrake = inputBrake > 0.05f
        isDrifting = inputHandbrake && playerSpeedMs > 14f
        isBraking = (wantsBrake && !wantsGas) || isDrifting

        // Real Nitro boost state machine with ignition burst & empty-tank cooldown
        if (nitroCooldownTimer > 0f) {
            nitroCooldownTimer = (nitroCooldownTimer - dt).coerceAtLeast(0f)
        }
        val canEngageNitro = nitroCooldownTimer <= 0f && !wantsBrake && (if (wasNitroFiring) nitro > 0.015f else nitro > 0.08f)
        isNitroFiring = inputNitro && canEngageNitro
        if (isNitroFiring) {
            if (!wasNitroFiring) {
                nitroBurstTimer = 1.0f
                cameraShake = (cameraShake + 0.18f).coerceAtMost(1.0f)
            }
            nitro = (nitro - (dt * 0.28f) / nitroCap).coerceAtLeast(0f)
            if (nitro <= 0.005f) {
                isNitroFiring = false
                nitroCooldownTimer = 0.65f
            }
            nitroHeatGlow = (nitroHeatGlow + dt * 10f).coerceAtMost(1f)
        } else {
            val rate = (0.055f + (playerSpeedMs / maxBaseSpeedMs).coerceIn(0f, 1f) * 0.045f) * progress.difficulty.nitroRegenMult
            nitro = (nitro + dt * rate).coerceAtMost(1f)
            nitroHeatGlow = (nitroHeatGlow - dt * 5.8f).coerceAtLeast(0f)
        }
        if (nitroBurstTimer > 0f) {
            nitroBurstTimer = (nitroBurstTimer - dt * 3.6f).coerceAtLeast(0f)
        }
        wasNitroFiring = isNitroFiring

        val effectiveMaxSpeed = maxBaseSpeedMs * if (isNitroFiring) 1.24f else 1.0f

        val longAccel = when {
            isNitroFiring -> 22.8f * accelBoost
            isDrifting -> -10.5f
            wantsGas -> {
                val speedRatio = (playerSpeedMs / maxBaseSpeedMs).coerceIn(0f, 1.1f)
                (15.2f * accelBoost) * (1f - 0.56f * speedRatio * speedRatio)
            }
            wantsBrake -> -29.0f
            else -> if (playerSpeedMs < 21f) 6.5f else -3.5f
        }

        val prevSpeed = playerSpeedMs
        playerSpeedMs = (playerSpeedMs + longAccel * dt).coerceIn(8f, effectiveMaxSpeed)
        val actualAccel = (playerSpeedMs - prevSpeed) / dt

        // 6-speed automatic gearbox
        val speedKmh = playerSpeedMs * 3.6f
        val gearThresholds = floatArrayOf(0f, 54f, 102f, 152f, 208f, 268f, 440f)
        var g = 1
        while (g < 6 && speedKmh > gearThresholds[g]) g++
        gear = g
        rpm = (0.28f + 0.70f * ((speedKmh - gearThresholds[g - 1]) / (gearThresholds[g] - gearThresholds[g - 1]).coerceAtLeast(1f))).coerceIn(0.20f, 1.0f)

        // Speed-sensitive steering + handbrake drift slip
        val steerTarget = inputSteer.coerceIn(-1f, 1f)
        val steerSpeedFactor = (1.16f - (playerSpeedMs / 120f) * 0.34f).coerceIn(0.72f, 1.16f)
        val driftBoost = if (isDrifting) 1.38f else 1.0f
        val desiredVx = steerTarget * 11.6f * gripMult * steerSpeedFactor * driftBoost
        val gripResponse = (if (isDrifting) 5.2f else if (abs(steerTarget) > 0.05f) 8.8f else 10.6f) * gripMult
        playerVx += (desiredVx - playerVx) * (gripResponse * dt).coerceAtMost(1f)
        playerX += playerVx * dt

        // Guardrail / pit-wall solid barrier collision with directional normal-aligned sparks
        if (playerX < -roadHalfWidth) {
            playerX = -roadHalfWidth
            if (playerVx < -1.0f) {
                emitSparkBurst(-roadHalfWidth - 0.85f, 0.46f, 0.2f, nx = 1f, ny = 0.25f, nz = 0.35f, count = 7, speed = 9f)
                emitSmokePuff(-roadHalfWidth - 0.7f, 0.25f, 0.5f, 1, size = 0.45f, endSize = 1.25f, tint = 0.76f)
                cameraShake = (cameraShake + 0.24f).coerceAtMost(1.0f)
                playerSpeedMs *= 0.96f
            }
            playerVx = abs(playerVx) * 0.36f
        } else if (playerX > roadHalfWidth) {
            playerX = roadHalfWidth
            if (playerVx > 1.0f) {
                emitSparkBurst(roadHalfWidth + 0.85f, 0.46f, 0.2f, nx = -1f, ny = 0.25f, nz = 0.35f, count = 7, speed = 9f)
                emitSmokePuff(roadHalfWidth + 0.7f, 0.25f, 0.5f, 1, size = 0.45f, endSize = 1.25f, tint = 0.76f)
                cameraShake = (cameraShake + 0.24f).coerceAtMost(1.0f)
                playerSpeedMs *= 0.96f
            }
            playerVx = -abs(playerVx) * 0.36f
        }

        steerAngle = -steerTarget * (if (isDrifting) 0.56f else 0.42f)
        val headingMult = if (isDrifting) 0.056f else 0.032f
        playerHeading = (-playerVx * headingMult).coerceIn(-0.38f, 0.38f)

        updateSuspension(dt, actualAccel, playerVx * if (isDrifting) 1.35f else 1f)

        val targetFovKick = ((playerSpeedMs - 25f) / 68f).coerceIn(0f, 1f) * 9f +
            (if (isNitroFiring) 8f + nitroBurstTimer * 4.5f else 0f)
        fovKick += (targetFovKick - fovKick) * 5f * dt

        // Spawn soft glowing exhaust embers directly from each real outlet of the selected vehicle!
        if (isNitroFiring && rng.nextFloat() < 0.85f) {
            com.example.game.gl.Mat4.setTransform(
                chassisScratchMat,
                playerX,
                chassisHeave,
                0f,
                rotX = chassisPitch,
                rotY = playerHeading,
                rotZ = chassisRoll
            )
            val outlets = car.exhaustOutlets
            val burstCount = if (nitroBurstTimer > 0.2f) 2 else 1
            for (o in outlets) {
                com.example.game.gl.Mat4.transformPoint(chassisScratchMat, o.x, o.y, o.z + 0.10f, exhaustWorldPt)
                val isBlue = rng.nextFloat() < 0.56f
                emitExhaustEmber(
                    exhaustWorldPt[0], exhaustWorldPt[1], exhaustWorldPt[2],
                    burstCount,
                    r = if (isBlue) 0.22f else 1.0f,
                    g = if (isBlue) 0.84f else 0.64f,
                    b = if (isBlue) 1.0f else 0.16f
                )
            }
        }
        // Soft radial tire smoke puffs during handbrake drifting or hard high-speed braking
        if ((isDrifting || (isBraking && playerSpeedMs > 28f)) && rng.nextFloat() < (if (isDrifting) 0.85f else 0.32f)) {
            emitSmokePuff(playerX - 0.92f, 0.16f, 1.38f, 1, size = 0.38f, endSize = 1.65f, tint = 0.88f)
            emitSmokePuff(playerX + 0.92f, 0.16f, 1.38f, 1, size = 0.38f, endSize = 1.65f, tint = 0.88f)
        }

        val prevDist = distanceMeters
        distanceMeters += playerSpeedMs * dt
        val curKmh = speedKmh.toInt()
        if (curKmh > topSpeedKmh) topSpeedKmh = curKmh

        if (mode == GameMode.RACE) {
            raceTimerSec += dt
            currentLapTimeSec += dt
            updateCheckpointsAndLaps(prevDist, distanceMeters)
            score += ((playerSpeedMs * 1.45f) * (if (isNitroFiring) 1.5f else 1f) * dt * 10f).toLong().coerceAtLeast(1L)
            updateRivals(dt)
        } else {
            val twoWay = activeTrafficIsTwoWay()
            val oncomingBonus = if (twoWay && playerX < 0f && playerSpeedMs > 28f) 1.8f else 1f
            score += ((playerSpeedMs * 1.45f) * (if (isNitroFiring) 1.5f else 1f) * oncomingBonus * comboMultiplier * dt * 10f).toLong().coerceAtLeast(1L)
            updateTraffic(dt, collideWithPlayer = true, twoWay = twoWay)
        }
    }

    private fun updateCheckpointsAndLaps(prevDist: Float, newDist: Float) {
        val lapLen = activeCircuit.lapLengthMeters
        val prevLapDist = prevDist - (currentLap - 1) * lapLen
        val curLapDist = newDist - (currentLap - 1) * lapLen

        // Sequential checkpoint validation (prevents invalid finish crossings!)
        if (nextCheckpoint < activeCircuit.checkpointFractions.size) {
            val cpDist = lapLen * activeCircuit.checkpointFractions[nextCheckpoint]
            if (curLapDist >= cpDist) {
                nextCheckpoint++
                nearMissBannerText = "SECTOR $nextCheckpoint"
                nearMissBannerTimer = 1.0f
                soundEngine.playNearMiss()
            }
        }

        // Cross start/finish line only after passing all 3 sequential checkpoints
        if (curLapDist >= lapLen && prevLapDist < lapLen && nextCheckpoint >= activeCircuit.checkpointFractions.size) {
            if (bestLapSec <= 0f || currentLapTimeSec < bestLapSec) {
                bestLapSec = currentLapTimeSec
            }
            if (currentLap >= currentLevel.laps) {
                completeRace()
            } else {
                currentLap++
                currentLapTimeSec = 0f
                nextCheckpoint = 0
                nearMissBannerText = if (currentLap == currentLevel.laps) "FINAL LAP!" else "LAP $currentLap / ${currentLevel.laps}"
                nearMissBannerTimer = 1.6f
                soundEngine.playCountdownBeep(high = true)
            }
        }
    }

    private fun updateRivals(dt: Float) {
        var aheadCount = 0
        val lapLen = activeCircuit.lapLengthMeters
        val diff = progress.difficulty
        for (i in rivals.indices) {
            val r = rivals[i]
            if (!r.active) continue

            val rLapDist = r.distanceMeters % lapLen
            // Look ahead for approaching corners to brake naturally like real racing drivers!
            val cornerAhead = activeCircuit.lookAheadCornerIntensity(rLapDist, 74f)
            val cornerNow = abs(activeCircuit.curvatureAt(rLapDist))
            val cornerSlowFactor = (1.0f - cornerAhead * (0.28f - diff.aiAggression * 0.08f) - cornerNow * 0.10f).coerceIn(0.62f, 1.0f)

            // Fair competitive 12-car pack spread scaled by selected EASY/NORMAL/HARD difficulty
            val gridRankFactor = (11 - i) * 0.88f
            val gap = r.distanceMeters - distanceMeters
            var desiredSpeed = (currentLevel.rivalSpeedMs * diff.aiSpeedMult + gridRankFactor - 3.6f) * cornerSlowFactor
            if (gap > 115f) desiredSpeed *= (0.86f + diff.aiAggression * 0.06f)
            else if (gap < -85f) desiredSpeed *= (1.06f + diff.aiAggression * 0.08f)

            val wantBrake = desiredSpeed < r.speedMs - 2.2f || cornerAhead > 0.72f

            // Follow dynamic apex racing line + spread smoothly across 4 track grooves
            val laneSpread = ((i % 4) - 1.5f) * 1.65f
            var targetX = activeCircuit.idealRacingLineX(rLapDist) * 0.75f + laneSpread
            r.laneCooldown -= dt

            // Mild defensive positioning when player is closing directly behind within 22m
            val relZPlayer = -(r.distanceMeters - distanceMeters)
            if (relZPlayer in -22f..-6f && abs(playerX - r.x) < 2.8f) {
                targetX += (if (playerX > r.x) 0.65f else -0.65f) * diff.aiAggression
            }

            // Overtake & maintain realistic clean lateral separation across all 11 AI racers
            for (j in rivals.indices) {
                if (i == j) continue
                val other = rivals[j]
                if (!other.active) continue
                val dz = other.distanceMeters - r.distanceMeters
                if (dz in 0f..15f && abs(other.x - r.x) < 2.45f) {
                    val passSide = if (other.x > 0f) -2.9f else 2.9f
                    targetX = (other.x + passSide).coerceIn(-roadHalfWidth + 1.1f, roadHalfWidth - 1.1f)
                    desiredSpeed = maxOf(desiredSpeed, other.speedMs + 2.2f)
                }
                if (abs(dz) < 4.7f && abs(other.x - r.x) < 2.15f) {
                    val sepDir = if (r.x < other.x) -1f else 1f
                    r.x = (r.x + sepDir * 2.8f * dt).coerceIn(-roadHalfWidth + 0.9f, roadHalfWidth - 0.9f)
                }
            }
            targetX = targetX.coerceIn(-roadHalfWidth + 0.9f, roadHalfWidth - 0.9f)

            r.braking = wantBrake
            val accelRate = if (wantBrake) 5.2f else 3.2f + diff.aiAggression * 0.8f
            r.speedMs += (desiredSpeed - r.speedMs) * (accelRate * dt).coerceAtMost(1f)
            r.distanceMeters += r.speedMs * dt
            r.wheelAngle += (r.speedMs / 0.36f) * dt

            val dx = targetX - r.x
            if (abs(dx) > 0.06f) {
                r.x += dx.coerceIn(-5.4f * dt, 5.4f * dt)
                r.steerVisual = (dx * 0.07f).coerceIn(-0.20f, 0.20f)
            } else {
                r.steerVisual *= 0.86f
            }

            // Solid separation & contact-normal VFX between Player and Rival (no fire on light bumps!)
            val relZ = -(r.distanceMeters - distanceMeters)
            val minW = 1.98f
            val minL = 4.48f
            if (abs(playerX - r.x) < minW && abs(relZ) < minL) {
                val overlapX = minW - abs(playerX - r.x)
                val pushDir = if (playerX < r.x) -1f else 1f
                val impactSpeed = abs(playerVx) + abs(playerSpeedMs - r.speedMs) * 0.45f
                playerX = (playerX + pushDir * overlapX * 0.6f).coerceIn(-roadHalfWidth, roadHalfWidth)
                r.x = (r.x - pushDir * overlapX * 0.4f).coerceIn(-roadHalfWidth, roadHalfWidth)
                playerVx = pushDir * 4.8f
                val contactX = (playerX + r.x) * 0.5f
                val contactZ = relZ * 0.5f
                if (impactSpeed > 4.2f) {
                    emitSparkBurst(contactX, 0.65f, contactZ, nx = pushDir, ny = 0.28f, nz = 0.25f, count = 9, speed = 8.5f)
                    emitImpactFlash(contactX, 0.72f, contactZ, size = 0.95f)
                    cameraShake = (cameraShake + 0.30f).coerceAtMost(1f)
                } else {
                    emitSmokePuff(contactX, 0.38f, contactZ, 2, size = 0.42f, endSize = 1.25f, tint = 0.80f)
                    cameraShake = (cameraShake + 0.14f).coerceAtMost(1f)
                }
                if (relZ < -0.6f) {
                    playerSpeedMs *= 0.92f
                    r.distanceMeters += 0.55f
                }
            }

            if (r.distanceMeters > distanceMeters) aheadCount++
        }
        racePosition = aheadCount + 1
    }

    private fun completeRace() {
        phase = GamePhase.RACE_RESULTS
        soundEngine.playFinishFanfare()
        val stars = when {
            racePosition == 1 -> 3
            racePosition <= 3 -> 2
            else -> 1
        }
        lastStarsEarned = stars
        val rankMult = when {
            racePosition == 1 -> 1.0f
            racePosition == 2 -> 0.82f
            racePosition == 3 -> 0.70f
            racePosition <= 6 -> 0.52f
            else -> 0.34f
        }
        val reward = (currentLevel.coinReward * rankMult * progress.difficulty.coinMult).toInt() + nearMissCount * 15
        coinsEarnedThisRun = reward
        progress.coins += reward

        val prev = progress.levelResults[currentLevel.id]
        val newBestStars = maxOf(stars, prev?.stars ?: 0)
        val newBestPos = minOf(racePosition, prev?.bestPosition ?: 12)
        val newBestTime = if (prev == null || prev.bestTimeSec <= 0f) raceTimerSec else minOf(raceTimerSec, prev.bestTimeSec)
        val finalBestLap = if (prev == null || prev.bestLapSec <= 0f) bestLapSec else if (bestLapSec > 0f) minOf(bestLapSec, prev.bestLapSec) else prev.bestLapSec
        progress.levelResults[currentLevel.id] = LevelProgress(newBestStars, newBestTime, newBestPos, finalBestLap)
        val unlockCutoff = if (progress.difficulty == DifficultyLevel.HARD) 4 else 3
        if (racePosition <= unlockCutoff && currentLevel.id >= progress.unlockedLevelId && currentLevel.id < RaceLevels.all.size) {
            progress.unlockedLevelId = currentLevel.id + 1
        }
        isNewRecord = prev == null || stars > prev.stars || raceTimerSec < prev.bestTimeSec
        progress.save()
    }

    private fun updateSuspension(dt: Float, longAccel: Float, latVel: Float) {
        val targetPitch = (-longAccel * 0.0024f).coerceIn(-0.075f, 0.065f)
        chassisPitch += (targetPitch - chassisPitch) * 7.5f * dt
        val targetRoll = (-latVel * 0.011f).coerceIn(-0.12f, 0.12f)
        chassisRoll += (targetRoll - chassisRoll) * 8.5f * dt

        val ripple = sin(roadScrollZ * 0.42f) * 0.012f + sin(roadScrollZ * 1.15f) * 0.005f
        val springForce = -chassisHeave * 42f - chassisHeaveVel * 9.5f + ripple * 45f
        chassisHeaveVel += springForce * dt
        chassisHeave = (chassisHeave + chassisHeaveVel * dt).coerceIn(-0.09f, 0.09f)

        wheelCompressionFL = (chassisHeave + chassisPitch * 1.2f - chassisRoll * 0.9f).coerceIn(-0.08f, 0.08f)
        wheelCompressionFR = (chassisHeave + chassisPitch * 1.2f + chassisRoll * 0.9f).coerceIn(-0.08f, 0.08f)
        wheelCompressionRL = (chassisHeave - chassisPitch * 1.2f - chassisRoll * 0.9f).coerceIn(-0.08f, 0.08f)
        wheelCompressionRR = (chassisHeave - chassisPitch * 1.2f + chassisRoll * 0.9f).coerceIn(-0.08f, 0.08f)
    }

    private fun updateBiomeBlend() {
        if (mode == GameMode.RACE && phase != GamePhase.MAIN_MENU && phase != GamePhase.GARAGE && phase != GamePhase.LEVELS) {
            val pal = BiomePresets.byId(currentLevel.biome)
            blendedBiome.blend(pal, pal, 0f)
            return
        }
        val lock = progress.lockedBiome
        if (lock != null) {
            val target = BiomePresets.byId(lock)
            blendedBiome.blend(target, target, 0f)
            return
        }
        val segLen = 1100f
        val total = BiomePresets.all.size
        val dist = if (phase == GamePhase.MAIN_MENU || phase == GamePhase.GARAGE) worldTime * 18f else distanceMeters
        val idx = ((dist / segLen).toInt()) % total
        val nextIdx = (idx + 1) % total
        val frac = (dist % segLen) / segLen
        val blendT = if (frac > 0.72f) ((frac - 0.72f) / 0.28f) else 0f
        blendedBiome.blend(BiomePresets.all[idx], BiomePresets.all[nextIdx], blendT)
    }

    private fun seedInitialTraffic(twoWay: Boolean) {
        for (t in traffic) t.active = false
        for (i in 0 until 12) spawnTrafficAt(z = -42f - i * 19f, twoWay = twoWay)
    }

    private fun updateTraffic(dt: Float, collideWithPlayer: Boolean, twoWay: Boolean) {
        val maxActive = effectiveTier.maxTraffic.coerceAtMost(traffic.size)
        var activeCount = 0

        for (i in traffic.indices) {
            val t = traffic[i]
            if (!t.active) continue
            activeCount++

            var blockedSpeed = t.targetSpeedMs
            var wantsBrake = false
            for (j in traffic.indices) {
                if (i == j) continue
                val other = traffic[j]
                if (!other.active || other.oncoming != t.oncoming) continue
                if (abs(other.x - t.x) < 2.1f) {
                    val aheadDist = if (t.oncoming) other.z - t.z else t.z - other.z
                    if (aheadDist > 0f && aheadDist < 22f && other.speedMs < blockedSpeed) {
                        blockedSpeed = other.speedMs * 0.94f
                        wantsBrake = aheadDist < 15f
                    }
                }
            }
            t.braking = wantsBrake
            t.speedMs += (blockedSpeed - t.speedMs) * ((if (blockedSpeed < t.speedMs) 11f else 4.5f) * dt).coerceAtMost(1f)

            t.laneChangeCooldown -= dt
            if (!t.oncoming && t.laneChangeCooldown <= 0f && wantsBrake) {
                val minLane = if (twoWay) 2 else 0
                val candidate = t.lane + if (rng.nextBoolean()) 1 else -1
                if (candidate in minLane..3 && isLaneClear(candidate, t.z, i)) {
                    t.targetLane = candidate
                    t.laneChangeCooldown = 4.5f + rng.nextFloat() * 4f
                }
            }

            val desiredX = laneCenters[t.targetLane]
            val dx = desiredX - t.x
            if (abs(dx) > 0.05f) {
                t.x += dx.coerceIn(-2.8f * dt, 2.8f * dt)
                t.steerVisual = (dx * 0.08f).coerceIn(-0.16f, 0.16f)
            } else {
                t.lane = t.targetLane
                t.steerVisual *= 0.85f
            }

            val relativeVel = if (t.oncoming) playerSpeedMs + t.speedMs else playerSpeedMs - t.speedMs
            t.z += relativeVel * dt
            t.wheelAngle += (t.speedMs / 0.36f) * dt

            if (t.z > 24f || t.z < -280f) {
                t.active = false
                activeCount--
                continue
            }

            if (collideWithPlayer) {
                val halfW = t.type.halfWidth + 0.98f
                val halfL = t.type.halfLength + 2.22f
                val overlapX = halfW - abs(playerX - t.x)
                val overlapZ = halfL - abs(t.z)

                if (overlapX > 0f && overlapZ > 0f) {
                    // Solid no-penetration separation along minimum penetration axis!
                    if (overlapX < overlapZ) {
                        val pushDir = if (playerX < t.x) -1f else 1f
                        playerX = (playerX + pushDir * overlapX * 0.65f).coerceIn(-roadHalfWidth, roadHalfWidth)
                        t.x = (t.x - pushDir * overlapX * 0.35f).coerceIn(-roadHalfWidth, roadHalfWidth)
                    } else {
                        val pushDirZ = if (t.z < 0f) -1f else 1f
                        t.z += pushDirZ * overlapZ
                    }
                    if (hitInvulnTimer <= 0f) {
                        handleCollision(t)
                    }
                } else if (!t.nearMissAwarded && t.z > 2.6f && t.z < 7.5f && playerSpeedMs > 26f) {
                    val gapX = abs(playerX - t.x) - halfW
                    if (gapX in 0.0f..1.55f) {
                        t.nearMissAwarded = true
                        nearMissCount++
                        comboMultiplier = (comboMultiplier + 1).coerceAtMost(8)
                        comboTimer = 4.2f
                        val bonus = (if (t.oncoming) 250 else 120) * comboMultiplier
                        score += bonus
                        nitro = (nitro + 0.18f).coerceAtMost(1f)
                        nearMissBannerText = if (t.oncoming) "ONCOMING +$bonus" else "NEAR MISS x$comboMultiplier"
                        nearMissBannerTimer = 1.3f
                        soundEngine.playNearMiss()
                    }
                }
            }
        }

        nextSpawnTimer -= dt
        if (activeCount < maxActive && nextSpawnTimer <= 0f) {
            spawnTrafficAt(z = -215f - rng.nextFloat() * 40f, twoWay = twoWay)
            nextSpawnTimer = (0.36f + rng.nextFloat() * 0.42f) * (20f / maxActive.coerceAtLeast(8))
        }
    }

    private fun handleCollision(t: TrafficVehicle) {
        val pushDir = if (playerX < t.x) -1f else 1f
        playerVx = pushDir * 8.2f
        playerX = (playerX + pushDir * 0.35f).coerceIn(-roadHalfWidth, roadHalfWidth)
        t.speedMs *= 0.68f
        playerSpeedMs = (playerSpeedMs * 0.60f).coerceAtLeast(10f)
        chassisHeaveVel = 1.4f
        cameraShake = 0.95f
        hitFlash = 0.85f
        hitInvulnTimer = 1.25f
        comboMultiplier = 1
        comboTimer = 0f

        val contactX = (playerX + t.x) * 0.5f
        val contactZ = t.z * 0.5f
        emitSparkBurst(contactX, 0.78f, contactZ, nx = pushDir, ny = 0.35f, nz = 0.45f, count = 18, speed = 13f)
        emitImpactFlash(contactX, 0.85f, contactZ, size = 1.6f)
        emitSmokePuff(contactX, 0.55f, contactZ, 5, size = 0.55f, endSize = 2.1f, tint = 0.65f)
        soundEngine.playCrash()

        integrity = (integrity - 1).coerceAtLeast(0)
        onHapticImpact(integrity == 0)

        if (integrity == 0) {
            triggerWreck()
        }
    }

    private fun triggerWreck() {
        phase = GamePhase.WRECKED
        val distKm = distanceMeters / 1000f
        coinsEarnedThisRun = ((score / 180L).toInt() + nearMissCount * 15).coerceAtLeast(15)
        progress.coins += coinsEarnedThisRun
        if (mode == GameMode.ENDLESS) {
            if (score > progress.bestEndlessScore) {
                progress.bestEndlessScore = score
                isNewRecord = true
            }
            if (distKm > progress.bestEndlessDistKm) {
                progress.bestEndlessDistKm = distKm
            }
        }
        progress.save()
    }

    private fun isLaneClear(lane: Int, z: Float, excludeIdx: Int): Boolean {
        val lx = laneCenters[lane]
        for (i in traffic.indices) {
            if (i == excludeIdx) continue
            val o = traffic[i]
            if (!o.active) continue
            if (abs(o.x - lx) < 2.2f && abs(o.z - z) < 18f) return false
        }
        return true
    }

    private fun spawnTrafficAt(z: Float, twoWay: Boolean) {
        val slot = traffic.firstOrNull { !it.active } ?: return
        val lane = rng.nextInt(4)
        val laneX = laneCenters[lane]
        for (o in traffic) {
            if (o.active && abs(o.x - laneX) < 2.0f && abs(o.z - z) < 18f) return
        }
        val roll = rng.nextFloat()
        val type = when {
            roll < 0.34f -> TrafficType.SEDAN
            roll < 0.58f -> TrafficType.SUV
            roll < 0.78f -> TrafficType.COUPE
            roll < 0.90f -> TrafficType.BOX_TRUCK
            else -> TrafficType.CRUISER
        }
        val oncoming = twoWay && lane < 2
        val speed = type.baseSpeedMs + (if (lane <= 1) 4.5f else 0f) + rng.nextFloat() * 5.5f
        slot.active = true
        slot.type = type
        slot.lane = lane
        slot.targetLane = lane
        slot.x = laneX
        slot.z = z
        slot.speedMs = speed
        slot.targetSpeedMs = speed
        slot.braking = false
        slot.oncoming = oncoming
        slot.steerVisual = 0f
        slot.laneChangeCooldown = 3.5f + rng.nextFloat() * 5f
        slot.colorIndex = rng.nextInt(TrafficColors.palette.size)
        slot.nearMissAwarded = false
    }

    private fun nextFreeParticle(): SparkParticle? {
        val limit = effectiveTier.maxParticles
        var active = 0
        for (p in particles) if (p.active) active++
        if (active >= limit) return null
        return particles.firstOrNull { !it.active }
    }

    /** Directional velocity-aligned metallic spark needles ejected from the actual contact normal. */
    private fun emitSparkBurst(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, count: Int, speed: Float) {
        repeat(count) {
            val p = nextFreeParticle() ?: return
            p.active = true
            p.kind = ParticleKind.SPARK_STREAK
            p.x = x + (rng.nextFloat() - 0.5f) * 0.28f
            p.y = y + (rng.nextFloat() - 0.5f) * 0.22f
            p.z = z + (rng.nextFloat() - 0.5f) * 0.28f
            val s = speed * (0.55f + rng.nextFloat() * 0.9f)
            p.vx = nx * s + (rng.nextFloat() - 0.5f) * 6.5f
            p.vy = (ny * s + rng.nextFloat() * 3.8f).coerceAtLeast(1.2f)
            p.vz = nz * s + 5.5f + rng.nextFloat() * 11f
            p.maxLife = 0.18f + rng.nextFloat() * 0.28f
            p.life = p.maxLife
            p.size = 0.42f + rng.nextFloat() * 0.32f
            p.endSize = 0.08f
            val hot = rng.nextFloat()
            p.r = 1.0f
            p.g = 0.72f + hot * 0.26f
            p.b = 0.18f + hot * 0.42f
        }
    }

    /** Soft radial feathered tire smoke / dust cloud puffs. */
    private fun emitSmokePuff(x: Float, y: Float, z: Float, count: Int, size: Float, endSize: Float, tint: Float) {
        repeat(count) {
            val p = nextFreeParticle() ?: return
            p.active = true
            p.kind = ParticleKind.SMOKE_PUFF
            p.x = x + (rng.nextFloat() - 0.5f) * 0.35f
            p.y = y + rng.nextFloat() * 0.16f
            p.z = z + (rng.nextFloat() - 0.5f) * 0.28f
            p.vx = (rng.nextFloat() - 0.5f) * 1.4f
            p.vy = 0.65f + rng.nextFloat() * 1.1f
            p.vz = 4.5f + rng.nextFloat() * 4.0f
            p.maxLife = 0.45f + rng.nextFloat() * 0.35f
            p.life = p.maxLife
            p.size = size
            p.endSize = endSize
            p.r = tint; p.g = tint; p.b = tint * 1.02f
        }
    }

    /** Brief radiant flash orb spawned strictly at metal impact contact point. */
    private fun emitImpactFlash(x: Float, y: Float, z: Float, size: Float) {
        val p = nextFreeParticle() ?: return
        p.active = true
        p.kind = ParticleKind.IMPACT_FLASH
        p.x = x; p.y = y; p.z = z
        p.vx = 0f; p.vy = 0f; p.vz = 2.0f
        p.maxLife = 0.14f
        p.life = p.maxLife
        p.size = size
        p.endSize = size * 1.6f
        p.r = 1.0f; p.g = 0.86f; p.b = 0.45f
    }

    /** Tiny glowing soft round exhaust embers carried backward during active NOS. */
    private fun emitExhaustEmber(x: Float, y: Float, z: Float, count: Int, r: Float, g: Float, b: Float) {
        repeat(count) {
            val p = nextFreeParticle() ?: return
            p.active = true
            p.kind = ParticleKind.EXHAUST_EMBER
            p.x = x + (rng.nextFloat() - 0.5f) * 0.10f
            p.y = y + (rng.nextFloat() - 0.5f) * 0.10f
            p.z = z
            p.vx = (rng.nextFloat() - 0.5f) * 1.2f
            p.vy = (rng.nextFloat() - 0.5f) * 0.8f
            p.vz = 14f + rng.nextFloat() * 14f
            p.maxLife = 0.12f + rng.nextFloat() * 0.14f
            p.life = p.maxLife
            p.size = 0.13f + rng.nextFloat() * 0.08f
            p.endSize = 0.02f
            p.r = r; p.g = g; p.b = b
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) { p.active = false; continue }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
            when (p.kind) {
                ParticleKind.SPARK_STREAK -> {
                    p.vy -= 14.5f * dt
                    p.vx *= 0.985f
                    if (p.y < 0.04f) { p.y = 0.04f; p.vy = abs(p.vy) * 0.42f }
                }
                ParticleKind.SMOKE_PUFF -> {
                    p.vx *= 0.94f
                    p.vz *= 0.96f
                    p.vy *= 0.96f
                }
                ParticleKind.IMPACT_FLASH -> { /* stationary brief flash */ }
                ParticleKind.EXHAUST_EMBER -> {
                    p.vy += 0.6f * dt
                }
            }
        }
    }

    fun snapshotHud(): GameHudState = GameHudState(
        phase = phase,
        mode = mode,
        speedKmh = (playerSpeedMs * 3.6f).toInt(),
        gear = gear,
        rpmFraction = rpm,
        nitro = nitro,
        nitroActive = isNitroFiring,
        drifting = isDrifting,
        score = score,
        bestScore = progress.bestEndlessScore,
        distanceKm = distanceMeters / 1000f,
        bestDistanceKm = progress.bestEndlessDistKm,
        raceTargetMeters = currentLevel.distanceMeters,
        raceTimerSec = raceTimerSec,
        racePosition = racePosition,
        totalRacers = currentLevel.rivalCount + 1,
        countdownValue = kotlin.math.ceil(countdownTimer).toInt().coerceIn(0, 3),
        currentLevel = currentLevel,
        unlockedLevelId = progress.unlockedLevelId,
        levelResults = progress.levelResults.toMap(),
        lastStarsEarned = lastStarsEarned,
        coinsEarnedThisRun = coinsEarnedThisRun,
        coins = progress.coins,
        unlockedCars = progress.unlockedCars.toSet(),
        selectedCar = progress.selectedCar,
        previewCar = previewCar,
        previewUpgrades = progress.getUpgrades(previewCar),
        topSpeedKmh = topSpeedKmh,
        nearMissCount = nearMissCount,
        comboMultiplier = comboMultiplier,
        nearMissBannerText = nearMissBannerText,
        nearMissBannerTimer = nearMissBannerTimer,
        integrity = integrity,
        maxIntegrity = maxIntegrity,
        isNewRecord = isNewRecord,
        lockedBiome = progress.lockedBiome,
        activeBiome = blendedBiome.activeBiome,
        twoWayTraffic = progress.twoWayEndless,
        controlScheme = progress.controlScheme,
        cameraMode = cameraMode,
        graphicsTier = progress.graphicsTier,
        effectiveQuality = effectiveTier,
        fps = currentFps,
        audioMuted = progress.audioMuted,
        audioVolume = progress.audioVolume,
        hitFlash = hitFlash,
        circuitId = activeCircuit.id,
        lap = currentLap,
        totalLaps = currentLevel.laps,
        remainingLaps = (currentLevel.laps - currentLap + 1).coerceAtLeast(1),
        lapTimeSec = currentLapTimeSec,
        bestLapSec = bestLapSec,
        nextCheckpoint = nextCheckpoint,
        playerLapProgress = ((distanceMeters / activeCircuit.lapLengthMeters.coerceAtLeast(1f)) % 1f + 1f) % 1f,
        rivalDots = if (mode == GameMode.RACE) {
            rivals.filter { it.active }.map { r ->
                RivalMinimapDot(
                    lapProgress01 = ((r.distanceMeters / activeCircuit.lapLengthMeters.coerceAtLeast(1f)) % 1f + 1f) % 1f,
                    colorIndex = r.colorIndex
                )
            }
        } else emptyList(),
        steerVisualNorm = inputSteer.coerceIn(-1f, 1f),
        rivalBadges = if (mode == GameMode.RACE) projectedRivalBadges else emptyList(),
        difficulty = progress.difficulty,
        nextTurnDir = if (mode == GameMode.RACE) {
            activeCircuit.curvatureAt((distanceMeters % activeCircuit.lapLengthMeters) + 65f)
        } else 0f,
        nextTurnSeverity = if (mode == GameMode.RACE) cornerAlert else 0f
    )
}
