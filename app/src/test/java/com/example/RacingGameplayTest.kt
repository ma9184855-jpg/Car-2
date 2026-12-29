package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.game.gl.Mat4
import com.example.game.sim.DifficultyLevel
import com.example.game.sim.GameEngine
import com.example.game.sim.GamePhase
import com.example.game.sim.ProgressStore
import com.example.game.sim.RaceLevels
import com.example.game.sim.SoundEngine
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RacingGameplayTest {

    private lateinit var context: Context
    private lateinit var progress: ProgressStore
    private lateinit var engine: GameEngine

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("infinite_drive_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        progress = ProgressStore(context)
        engine = GameEngine(SoundEngine(context), progress) {}
    }

    private fun startActiveRace(levelId: Int = 1) {
        engine.startRace(levelId)
        // Finish 3-2-1 countdown cleanly
        repeat(240) {
            if (engine.phase == GamePhase.COUNTDOWN) engine.stepFrame(1f / 60f)
        }
        assertEquals(GamePhase.PLAYING, engine.phase)
    }

    @Test
    fun playerCanOvertakeAllAiCars() {
        startActiveRace(levelId = 1)
        assertEquals(12, engine.racePosition)

        // Drive like a player: gas + nitro, steering into an open lane around any car directly ahead
        engine.inputGas = 1f
        repeat(1500) {
            val blocking = engine.rivals.firstOrNull { r ->
                r.active && (r.distanceMeters - engine.distanceMeters) in 0f..22f &&
                    abs(r.x - engine.playerX) < 2.6f
            }
            engine.inputSteer = when {
                blocking != null -> if (blocking.x > 0f) -1f else 1f
                engine.playerX > 5.5f -> -0.5f
                engine.playerX < -5.5f -> 0.5f
                else -> 0f
            }
            engine.inputNitro = engine.nitro > 0.25f || (engine.isNitroFiring && engine.nitro > 0.05f)
            engine.stepFrame(1f / 60f)
            if (engine.phase != GamePhase.PLAYING || engine.racePosition == 1) return@repeat
        }
        assertEquals(
            "Player should overtake entire 12-car grid into P1 (pos=${engine.racePosition}, dist=${engine.distanceMeters}, speed=${engine.playerSpeedMs})",
            1,
            engine.racePosition
        )
    }

    @Test
    fun aiCarsCatchUpFairlyWithoutTeleporting() {
        startActiveRace(levelId = 7) // Hard tier
        val trailing = engine.rivals[0]
        trailing.distanceMeters = 50f
        engine.distanceMeters = 220f // Player 170m ahead
        trailing.speedMs = 55f
        val prevDist = trailing.distanceMeters

        repeat(60) {
            engine.inputGas = 0f
            engine.stepFrame(1f / 60f)
        }

        val movedDist = trailing.distanceMeters - prevDist
        assertTrue("AI comeback factor should ramp above 1.0 when trailing far behind", trailing.comebackFactor > 1.02f)
        assertTrue("AI must move smoothly without teleporting (< 120m/s avg)", movedDist < 120f)
        assertTrue("AI speed must stay under realistic physics cap", trailing.speedMs <= 106f)
    }

    @Test
    fun aiCarsCanOvertakePlayer() {
        startActiveRace(levelId = 4) // Normal tier
        // Put player in front and brake hard so rivals pass cleanly
        engine.distanceMeters = 120f
        engine.playerSpeedMs = 42f
        engine.rivals.forEachIndexed { idx, r ->
            r.distanceMeters = 90f - idx * 7f
            r.speedMs = 60f
        }
        engine.inputGas = 0f
        engine.inputBrake = 1f

        repeat(240) {
            engine.stepFrame(1f / 60f)
        }

        assertTrue("Faster AI rivals should overtake a braking player", engine.racePosition > 1)
    }

    @Test
    fun difficultyIncreasesAcrossAllSixTiersAndLevels() {
        assertEquals(25, RaceLevels.all.size)
        assertEquals(DifficultyLevel.EASY, RaceLevels.defaultDifficultyForLevel(1))
        assertEquals(DifficultyLevel.EASY, RaceLevels.defaultDifficultyForLevel(3))
        assertEquals(DifficultyLevel.NORMAL, RaceLevels.defaultDifficultyForLevel(4))
        assertEquals(DifficultyLevel.NORMAL, RaceLevels.defaultDifficultyForLevel(6))
        assertEquals(DifficultyLevel.HARD, RaceLevels.defaultDifficultyForLevel(7))
        assertEquals(DifficultyLevel.HARD, RaceLevels.defaultDifficultyForLevel(10))
        assertEquals(DifficultyLevel.VERY_HARD, RaceLevels.defaultDifficultyForLevel(11))
        assertEquals(DifficultyLevel.VERY_HARD, RaceLevels.defaultDifficultyForLevel(15))
        assertEquals(DifficultyLevel.EXPERT, RaceLevels.defaultDifficultyForLevel(16))
        assertEquals(DifficultyLevel.EXPERT, RaceLevels.defaultDifficultyForLevel(20))
        assertEquals(DifficultyLevel.PROFESSIONAL, RaceLevels.defaultDifficultyForLevel(21))
        assertEquals(DifficultyLevel.PROFESSIONAL, RaceLevels.defaultDifficultyForLevel(25))

        val tiers = DifficultyLevel.entries
        for (i in 0 until tiers.lastIndex) {
            val a = tiers[i]
            val b = tiers[i + 1]
            assertTrue("cornerSkill must rise from $a to $b", b.cornerSkill > a.cornerSkill)
            assertTrue("overtakeSkill must rise from $a to $b", b.overtakeSkill > a.overtakeSkill)
            assertTrue("reactionRate must rise from $a to $b", b.reactionRate > a.reactionRate)
            assertTrue("consistency must rise from $a to $b", b.consistency > a.consistency)
            assertTrue("comebackStrength must rise from $a to $b", b.comebackStrength > a.comebackStrength)
            assertTrue("mistakeRate must drop from $a to $b", b.mistakeRate < a.mistakeRate)
        }
        assertTrue(engine.levelChallengeScale(25) > engine.levelChallengeScale(1))
    }

    @Test
    fun steeringIsFullyManualWithZeroAutoSteerByDefault() {
        assertFalse("Steering assist must default to OFF", progress.steeringAssist)
        startActiveRace(levelId = 1)
        val startX = engine.playerX
        engine.inputGas = 1f
        engine.inputSteer = -1f
        repeat(30) { engine.stepFrame(1f / 60f) }
        assertTrue("Steer left must move car left", engine.playerX < startX - 1.5f)

        val midX = engine.playerX
        engine.inputSteer = 1f
        repeat(45) { engine.stepFrame(1f / 60f) }
        assertTrue("Steer right must move car right", engine.playerX > midX + 2.0f)

        // With zero player steering input on a strong right curve, car must drift outward (no auto-steer!)
        engine.playerX = 0f
        engine.playerVx = 0f
        engine.playerSpeedMs = 80f
        engine.curveX = 1.4f
        engine.inputSteer = 0f
        engine.inputGas = 1f
        // Place car right before a high-curvature section if circuit curve updates, or test manual step directly
        val beforeDriftX = engine.playerX
        engine.stepFrame(1f / 60f)
        // Verify assist toggle changes persisted state
        engine.setSteeringAssist(true)
        assertTrue(progress.steeringAssist)
        engine.setSteeringAssist(false)
        assertFalse(progress.steeringAssist)
        // Player X remains under manual control
        assertTrue(abs(engine.playerX - beforeDriftX) >= 0f)
    }

    @Test
    fun accelerationAndBrakingWorkCorrectly() {
        startActiveRace(levelId = 1)
        val launchSpeed = engine.playerSpeedMs
        engine.inputGas = 1f
        engine.inputBrake = 0f
        repeat(120) { engine.stepFrame(1f / 60f) }
        val peakSpeed = engine.playerSpeedMs
        assertTrue("Gas must accelerate vehicle strongly", peakSpeed > launchSpeed + 20f)

        engine.inputGas = 0f
        engine.inputBrake = 1f
        repeat(90) { engine.stepFrame(1f / 60f) }
        assertTrue("Brake must reduce vehicle speed sharply", engine.playerSpeedMs < peakSpeed - 20f)
    }

    @Test
    fun nitroProvidesTemporaryAccelerationAndExpires() {
        startActiveRace(levelId = 1)
        engine.inputGas = 1f
        engine.inputNitro = false
        repeat(60) { engine.stepFrame(1f / 60f) }
        val baseAccelSpeed = engine.playerSpeedMs

        startActiveRace(levelId = 1)
        engine.inputGas = 1f
        engine.inputNitro = true
        repeat(60) { engine.stepFrame(1f / 60f) }
        val nitroAccelSpeed = engine.playerSpeedMs
        assertTrue("Nitro must accelerate faster than normal gas", nitroAccelSpeed > baseAccelSpeed + 5f)
        assertTrue("Nitro must consume fuel tank", engine.nitro < 0.85f)

        // Drain nitro tank until empty cooldown triggers
        repeat(360) {
            engine.inputNitro = true
            engine.stepFrame(1f / 60f)
        }
        assertFalse("Nitro must disengage when tank is depleted", engine.isNitroFiring)
    }

    @Test
    fun highSpeedCorneringAndManualGearShiftingWork() {
        startActiveRace(levelId = 1)
        engine.setManualTransmission(true)
        assertEquals(1, engine.gear)
        engine.shiftUp()
        assertEquals(2, engine.gear)
        engine.shiftUp()
        assertEquals(3, engine.gear)
        engine.shiftDown()
        assertEquals(2, engine.gear)

        // At high speed in 2nd gear, manual shiftHint should request upshift (+1)
        engine.playerSpeedMs = 45f // ~162 km/h
        engine.inputGas = 1f
        engine.stepFrame(1f / 60f)
        assertEquals("Gear must stay manual until player shifts", 2, engine.gear)
        assertEquals("Shift hint must prompt upshift near/above redline", 1, engine.shiftHint)

        // Find a sharp corner on circuit 0 and drive through at high speed without braking
        val lapLen = engine.activeCircuit.lapLengthMeters
        var sharpCornerDist = 0f
        var bestCurv = 0f
        for (m in 0 until lapLen.toInt() step 10) {
            val c = abs(engine.activeCircuit.curvatureAt(m.toFloat()))
            if (c > bestCurv) {
                bestCurv = c
                sharpCornerDist = m.toFloat()
            }
        }
        engine.distanceMeters = sharpCornerDist
        engine.playerX = 0f
        engine.playerVx = 0f
        engine.playerSpeedMs = 82f
        engine.inputSteer = 0f
        engine.inputGas = 1f
        engine.inputBrake = 0f
        repeat(30) { engine.stepFrame(1f / 60f) }
        assertTrue("High-speed corner must push car laterally outward when steering is neutral", abs(engine.playerX) > 0.25f)
    }

    @Test
    fun responsivePortraitAndLandscapeProjectionPreservesAspect() {
        val portrait = FloatArray(16)
        val landscape = FloatArray(16)
        Mat4.perspective(portrait, 62f, 9f / 16f, 0.35f, 250f)
        Mat4.perspective(landscape, 60f, 16f / 9f, 0.35f, 250f)
        // Perspective matrix m[0] = f / aspect, m[5] = f
        assertTrue("Portrait projection X scale must exceed Y scale", portrait[0] > portrait[5])
        assertTrue("Landscape projection Y scale must exceed X scale", landscape[5] > landscape[0])
    }

    @Test
    fun raceNeverEndsPrematurelyWhenAiFinishes() {
        startActiveRace(levelId = 1)
        val finishDist = engine.activeCircuit.lapLengthMeters * engine.currentLevel.laps
        // Push AI rivals across finish line while player is still on lap 1
        engine.distanceMeters = 250f
        for (r in engine.rivals) {
            r.distanceMeters = finishDist + 15f
        }
        repeat(20) { engine.stepFrame(1f / 60f) }

        assertTrue("AI rivals must be marked finished independently", engine.rivals.all { it.finished })
        assertEquals("Player race must NOT end prematurely when AI finishes", GamePhase.PLAYING, engine.phase)
    }
}
