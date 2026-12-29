package com.example

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Display
import android.view.Surface
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.game.gl.DriveGLSurfaceView
import com.example.game.sim.ControlScheme
import com.example.game.sim.GameEngine
import com.example.game.sim.GameHudState
import com.example.game.sim.GamePhase
import com.example.game.sim.ProgressStore
import com.example.game.sim.SoundEngine
import com.example.game.ui.GarageScreen
import com.example.game.ui.HudOverlay
import com.example.game.ui.LevelsScreen
import com.example.game.ui.MainMenuOverlay
import com.example.game.ui.PauseOverlay
import com.example.game.ui.RaceResultsOverlay
import com.example.game.ui.SettingsScreen
import com.example.game.ui.WreckedOverlay
import com.example.ui.theme.InfiniteDriveTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity(), SensorEventListener {

    private lateinit var progressStore: ProgressStore
    private lateinit var soundEngine: SoundEngine
    private lateinit var engine: GameEngine
    private var glView: DriveGLSurfaceView? = null
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    private val hudState = MutableStateFlow(GameHudState())
    private var steerLeftHeld = false
    private var steerRightHeld = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        progressStore = ProgressStore(applicationContext)
        soundEngine = SoundEngine(applicationContext)
        engine = GameEngine(soundEngine, progressStore) { heavy ->
            triggerImpactHaptic(heavy)
        }
        hudState.value = engine.snapshotHud()

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        setContent {
            InfiniteDriveTheme {
                val hud by hudState.collectAsState()

                BackHandler(enabled = hud.phase != GamePhase.MAIN_MENU) {
                    when (hud.phase) {
                        GamePhase.PLAYING, GamePhase.COUNTDOWN -> engine.pauseRun()
                        GamePhase.PAUSED -> engine.resumeRun()
                        GamePhase.SETTINGS -> engine.closeSettings()
                        GamePhase.GARAGE, GamePhase.LEVELS, GamePhase.RACE_RESULTS, GamePhase.WRECKED -> engine.openMainMenu()
                        GamePhase.MAIN_MENU -> {}
                    }
                    syncHud()
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            DriveGLSurfaceView(ctx, engine) { snapshot ->
                                hudState.value = snapshot
                            }.also { glView = it }
                        }
                    )

                    when (hud.phase) {
                        GamePhase.MAIN_MENU -> MainMenuOverlay(
                            hud = hud,
                            onPlayRace = { engine.startRace(engine.currentLevel.id); syncHud() },
                            onPlayEndless = { engine.startEndless(); syncHud() },
                            onOpenGarage = { engine.openGarage(); syncHud() },
                            onOpenLevels = { engine.openLevels(); syncHud() },
                            onOpenSettings = { engine.openSettings(); syncHud() }
                        )
                        GamePhase.GARAGE -> GarageScreen(
                            hud = hud,
                            onBack = { engine.openMainMenu(); syncHud() },
                            onPrevCar = { engine.prevGarageCar(); syncHud() },
                            onNextCar = { engine.nextGarageCar(); syncHud() },
                            onSelectOrUnlock = { engine.selectOrUnlockPreviewCar(); syncHud() },
                            onUpgrade = { type -> engine.upgradePreviewCar(type); syncHud() }
                        )
                        GamePhase.LEVELS -> LevelsScreen(
                            hud = hud,
                            onBack = { engine.openMainMenu(); syncHud() },
                            onToggleAutoDifficulty = { auto -> engine.setAutoDifficulty(auto); syncHud() },
                            onSelectDifficulty = { d -> engine.setDifficulty(d); syncHud() },
                            onSelectLevel = { id -> engine.startRace(id); syncHud() }
                        )
                        GamePhase.SETTINGS -> SettingsScreen(
                            hud = hud,
                            onBack = { engine.closeSettings(); syncHud() },
                            onToggleAutoDifficulty = { auto -> engine.setAutoDifficulty(auto); syncHud() },
                            onSelectDifficulty = { d -> engine.setDifficulty(d); syncHud() },
                            onSelectGraphics = { tier -> engine.setGraphics(tier); syncHud() },
                            onSelectControls = { cs -> progressStore.controlScheme = cs; progressStore.save(); syncHud() },
                            onToggleManualTransmission = { enabled -> engine.setManualTransmission(enabled); syncHud() },
                            onToggleSteeringAssist = { enabled -> engine.setSteeringAssist(enabled); syncHud() },
                            onSelectBiome = { b -> progressStore.lockedBiome = b; progressStore.save(); syncHud() },
                            onToggleTwoWay = { tw -> progressStore.twoWayEndless = tw; progressStore.save(); syncHud() },
                            onToggleMute = { m -> progressStore.audioMuted = m; progressStore.save(); syncHud() },
                            onVolumeChange = { v -> engine.setVolume(v); syncHud() },
                            onToggleMusicMute = { m -> engine.setMusicMuted(m); syncHud() },
                            onMusicVolumeChange = { v -> engine.setMusicVolume(v); syncHud() },
                            onResetProgress = { progressStore.resetProgress(); engine.openMainMenu(); syncHud() }
                        )
                        GamePhase.COUNTDOWN, GamePhase.PLAYING -> HudOverlay(
                            hud = hud,
                            onSteerLeft = { down -> steerLeftHeld = down; syncButtonSteer() },
                            onSteerRight = { down -> steerRightHeld = down; syncButtonSteer() },
                            onSteerAnalog = { value -> engine.inputSteer = value },
                            onGas = { down -> engine.inputGas = if (down) 1f else 0f },
                            onBrake = { down -> engine.inputBrake = if (down) 1f else 0f },
                            onHandbrake = { down -> engine.inputHandbrake = down },
                            onNitro = { down -> engine.inputNitro = down },
                            onPause = { engine.pauseRun(); syncHud() },
                            onCycleCamera = { engine.cycleCamera(); syncHud() },
                            onToggleMute = {
                                progressStore.audioMuted = !progressStore.audioMuted
                                progressStore.save()
                                syncHud()
                            },
                            onShiftUp = { engine.shiftUp(); syncHud() },
                            onShiftDown = { engine.shiftDown(); syncHud() }
                        )
                        GamePhase.PAUSED -> PauseOverlay(
                            hud = hud,
                            onResume = { engine.resumeRun(); syncHud() },
                            onRestart = { engine.restartCurrentRun(); syncHud() },
                            onSettings = { engine.openSettings(); syncHud() },
                            onMainMenu = { engine.openMainMenu(); syncHud() }
                        )
                        GamePhase.RACE_RESULTS -> RaceResultsOverlay(
                            hud = hud,
                            onNextLevel = { engine.startNextRace(); syncHud() },
                            onRestart = { engine.restartCurrentRun(); syncHud() },
                            onGarage = { engine.openGarage(); syncHud() },
                            onMainMenu = { engine.openMainMenu(); syncHud() }
                        )
                        GamePhase.WRECKED -> WreckedOverlay(
                            hud = hud,
                            onRetry = { engine.restartCurrentRun(); syncHud() },
                            onGarage = { engine.openGarage(); syncHud() },
                            onMainMenu = { engine.openMainMenu(); syncHud() }
                        )
                    }
                }
            }
        }
    }

    private fun syncHud() {
        hudState.value = engine.snapshotHud()
    }

    private fun syncButtonSteer() {
        engine.inputSteer = when {
            steerLeftHeld && !steerRightHeld -> -1f
            steerRightHeld && !steerLeftHeld -> 1f
            else -> 0f
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        glView?.onResume()
        soundEngine.start()
        accelerometer?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
    }

    override fun onPause() {
        super.onPause()
        progressStore.save()
        if (engine.phase == GamePhase.PLAYING || engine.phase == GamePhase.COUNTDOWN) {
            engine.pauseRun()
            syncHud()
        }
        sensorManager.unregisterListener(this)
        soundEngine.stop()
        glView?.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        soundEngine.stop()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        if (engine.phase != GamePhase.PLAYING || progressStore.controlScheme != ControlScheme.TILT) return
        val dm = getSystemService(DisplayManager::class.java)
        val rotation = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
        val rawTilt = when (rotation) {
            Surface.ROTATION_90 -> event.values[1]
            Surface.ROTATION_270 -> -event.values[1]
            Surface.ROTATION_180 -> event.values[0]
            else -> -event.values[0]
        }
        val normalized = (rawTilt / 4.2f).coerceIn(-1f, 1f)
        engine.inputSteer = if (kotlin.math.abs(normalized) < 0.08f) 0f else normalized
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    private fun triggerImpactHaptic(heavy: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val ms = if (heavy) 160L else 60L
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(ms)
                }
            }
        } catch (_: Exception) {}
    }
}
