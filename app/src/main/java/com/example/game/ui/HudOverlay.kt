package com.example.game.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.sim.CameraMode
import com.example.game.sim.ControlScheme
import com.example.game.sim.GameHudState
import com.example.game.sim.GameMode
import com.example.game.sim.GamePhase
import com.example.game.sim.RivalScreenBadge
import com.example.game.sim.TrafficColors
import com.example.game.world.CircuitLibrary
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.HoloAmber
import com.example.ui.theme.HoloGlass
import com.example.ui.theme.HoloGlassDark
import com.example.ui.theme.HoloRed
import com.example.ui.theme.HoloTeal
import com.example.ui.theme.HoloTealGlow
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.PureWhite
import com.example.ui.theme.ThrottleGreen
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HudOverlay(
    hud: GameHudState,
    onSteerLeft: (Boolean) -> Unit,
    onSteerRight: (Boolean) -> Unit,
    onSteerAnalog: (Float) -> Unit,
    onGas: (Boolean) -> Unit,
    onBrake: (Boolean) -> Unit,
    onHandbrake: (Boolean) -> Unit,
    onNitro: (Boolean) -> Unit,
    onPause: () -> Unit,
    onCycleCamera: () -> Unit,
    onToggleMute: () -> Unit,
    onShiftUp: () -> Unit = {},
    onShiftDown: () -> Unit = {}
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val isCompactPortrait = maxWidth < 520.dp
        val isShortLandscape = !isCompactPortrait && maxHeight < 460.dp
        val steerBtnSize = when {
            isCompactPortrait -> 58.dp
            isShortLandscape -> 66.dp
            else -> 76.dp
        }
        val wheelSize = when {
            isCompactPortrait -> 108.dp
            isShortLandscape -> 114.dp
            else -> 138.dp
        }
        val gasBtnSize = when {
            isCompactPortrait -> 72.dp
            isShortLandscape -> 78.dp
            else -> 94.dp
        }
        val brakeBtnSize = when {
            isCompactPortrait -> 56.dp
            isShortLandscape -> 62.dp
            else -> 72.dp
        }
        val nosBtnSize = when {
            isCompactPortrait -> 56.dp
            isShortLandscape -> 58.dp
            else -> 72.dp
        }
        val handbrakeSize = if (isCompactPortrait || isShortLandscape) 48.dp else 56.dp
        val camBtnSize = if (isCompactPortrait || isShortLandscape) 48.dp else 52.dp
        val topBtnSize = if (isCompactPortrait || isShortLandscape) 48.dp else 54.dp

        // Playable interior Cockpit Windshield, Rearview Mirror, Dashboard & Live Steering Wheel
        if (hud.cameraMode == CameraMode.COCKPIT) {
            CockpitDashboardOverlay(
                hud = hud,
                isCompactPortrait = isCompactPortrait
            )
        }

        // Dynamic radial speed-line wind streaks at extreme speed or during active NOS
        if (hud.nitroActive || hud.speedKmh > 235) {
            val streakStrength = if (hud.nitroActive) 1.0f else ((hud.speedKmh - 235f) / 140f).coerceIn(0f, 0.72f)
            SpeedLinesOverlay(
                strength = streakStrength,
                nitroActive = hud.nitroActive,
                speedKmh = hud.speedKmh
            )
        }

        // Floating rival rank callouts ("1st", "2nd", "3rd") with diagonal leader lines pointing at rivals
        if (hud.mode == GameMode.RACE && hud.cameraMode != CameraMode.LOW && hud.rivalBadges.isNotEmpty()) {
            val wDp = maxWidth
            val hDp = maxHeight
            val minTagY = if (isCompactPortrait) 142.dp else 66.dp
            hud.rivalBadges.forEach { badge ->
                RivalLeaderTag(
                    badge = badge,
                    modifier = Modifier.offset(
                        x = (wDp * badge.xNorm - 26.dp).coerceIn(6.dp, (wDp - 66.dp).coerceAtLeast(6.dp)),
                        y = (hDp * badge.yNorm - 36.dp).coerceIn(minTagY, (hDp - 190.dp).coerceAtLeast(minTagY))
                    )
                )
            }
        }

        // Subtle red damage vignette flash on impact
        if (hud.hitFlash > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, BrakeRed.copy(alpha = hud.hitFlash * 0.42f))
                        )
                    )
            )
        }

        // Subtle glowing cyan speed halo when NOS fires
        if (hud.nitroActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, HoloTeal.copy(alpha = 0.16f))
                        )
                    )
            )
        }

        // Top Translucent Teal Glass Ribbon Banner with Centered Italic Timer / Score
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = if (isCompactPortrait) 4.dp else 10.dp)
                .height(if (isCompactPortrait) 34.dp else 44.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            HoloGlass.copy(alpha = 0.62f),
                            HoloGlassDark.copy(alpha = 0.72f),
                            HoloGlass.copy(alpha = 0.62f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (hud.mode == GameMode.RACE) {
                val mins = (hud.lapTimeSec / 60f).toInt()
                val secs = hud.lapTimeSec.toInt() % 60
                val hundredths = ((hud.lapTimeSec % 1f) * 100f).toInt().coerceIn(0, 99)
                Text(
                    text = String.format("%02d:%02d:%02d", mins, secs, hundredths),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (isCompactPortrait) 20.sp else 26.sp,
                    color = PureWhite,
                    letterSpacing = 1.sp
                )
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = hud.score.toString(),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontStyle = FontStyle.Italic,
                        fontSize = if (isCompactPortrait) 19.sp else 24.sp,
                        color = PureWhite
                    )
                    Text(
                        text = String.format("%.2f KM", hud.distanceKm),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontStyle = FontStyle.Italic,
                        fontSize = if (isCompactPortrait) 12.sp else 14.sp,
                        color = HoloTeal
                    )
                }
            }
        }

        // Top Row: Positioned cleanly BELOW timer ribbon on compact portrait so zero elements collide
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isCompactPortrait) 8.dp else 12.dp,
                    end = if (isCompactPortrait) 8.dp else 12.dp,
                    top = if (isCompactPortrait) 42.dp else 8.dp,
                    bottom = 4.dp
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Left: Minimal frosted teal race info pills
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hud.mode == GameMode.RACE) {
                        val suffix = when (hud.racePosition) { 1 -> "ST"; 2 -> "ND"; 3 -> "RD"; else -> "TH" }
                        HoloInfoPill("POS ${hud.racePosition}$suffix/${hud.totalRacers}", HoloTeal, compact = isCompactPortrait)
                        HoloInfoPill("LAP ${hud.lap}/${hud.totalLaps}", PureWhite, compact = isCompactPortrait)
                        HoloInfoPill(hud.effectiveDifficulty.label, Color(hud.effectiveDifficulty.accentHex), compact = isCompactPortrait)
                    } else {
                        HoloInfoPill(hud.activeBiome.label.uppercase(), HoloTeal)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(HoloGlassDark)
                                .border(1.dp, HoloTeal.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (i in 0 until hud.maxIntegrity) {
                                Box(
                                    modifier = Modifier
                                        .width(11.dp)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (i < hud.integrity) ThrottleGreen else Color(0x44FFFFFF))
                                )
                            }
                        }
                    }
                    if (hud.comboMultiplier > 1) {
                        HoloInfoPill("x${hud.comboMultiplier}", HoloAmber)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (hud.mode == GameMode.RACE) {
                            CircuitLibrary.byId(hud.circuitId).name.uppercase()
                        } else "${hud.fps} FPS",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PureWhite.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(HoloGlassDark.copy(alpha = 0.55f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                    if (hud.mode == GameMode.RACE) {
                        Text(
                            text = "${hud.fps} FPS",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = HoloTeal.copy(alpha = 0.8f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(HoloGlassDark.copy(alpha = 0.45f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        if (hud.offTrack) {
                            HoloInfoPill("OFF TRACK", HoloAmber, compact = isCompactPortrait)
                        } else if (hud.understeerAlert) {
                            HoloInfoPill("BRAKE!", HoloRed, compact = isCompactPortrait)
                        }
                    }
                }
                if (hud.mode == GameMode.RACE) {
                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(0x5506181F))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(hud.playerLapProgress.coerceIn(0f, 1f))
                                .height(4.dp)
                                .background(Brush.horizontalGradient(listOf(HoloTealGlow, HoloTeal, HoloAmber)))
                        )
                    }
                }
            }

            // Right: Circular Radar Minimap + Glowing Sound & Pause Rings
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top
            ) {
                if (hud.mode == GameMode.RACE) {
                    val mapSize = when {
                        isCompactPortrait -> 74.dp
                        isShortLandscape -> 84.dp
                        else -> 110.dp
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        HoloCircularMinimap(
                            hud = hud,
                            modifier = Modifier
                                .size(mapSize)
                                .testTag("circuit_minimap")
                        )
                        val sectorNum = ((hud.playerLapProgress.coerceIn(0f, 0.999f) * 3f).toInt() + 1).coerceIn(1, 3)
                        val turnAlertText = when {
                            hud.nextTurnSeverity < 0.45f -> "CLEAR"
                            hud.nextTurnDir < -0.05f -> "◄ TURN"
                            hud.nextTurnDir > 0.05f -> "TURN ►"
                            else -> "CHICANE"
                        }
                        val turnColor = when {
                            hud.nextTurnSeverity >= 0.85f -> Color(0xFFFF6B72)
                            hud.nextTurnSeverity >= 0.45f -> Color(0xFFFFC847)
                            else -> HoloTeal
                        }
                        Text(
                            text = "S$sectorNum · $turnAlertText",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.Bold,
                            fontStyle = FontStyle.Italic,
                            fontSize = 8.5.sp,
                            color = turnColor,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xE0071217))
                                .border(0.9.dp, turnColor.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlowingActionCircle(
                        size = topBtnSize,
                        contentDesc = stringResource(R.string.label_pause),
                        testTag = "pause_button",
                        onClick = onPause
                    ) {
                        drawPauseGlyph(PureWhite)
                    }
                    GlowingActionCircle(
                        size = 48.dp,
                        contentDesc = stringResource(R.string.label_audio),
                        testTag = "audio_toggle_button",
                        ringColor = if (hud.audioMuted) HoloAmber else HoloTeal,
                        onClick = onToggleMute
                    ) {
                        drawSoundGlyph(if (hud.audioMuted) HoloAmber else PureWhite, muted = hud.audioMuted)
                    }
                }
            }
        }

        // Left-Side Signature Curved Segmented Tachometer Arc + Glowing Cyan Speed/Gear/NOS Bubbles
        HoloTachometerCluster(
            hud = hud,
            isCompactPortrait = isCompactPortrait,
            isShortLandscape = isShortLandscape,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = if (isCompactPortrait) 2.dp else 10.dp,
                    bottom = when {
                        isCompactPortrait -> 84.dp
                        isShortLandscape -> 76.dp
                        else -> 102.dp
                    }
                )
        )

        // Race Start Countdown (3 - 2 - 1)
        if (hud.phase == GamePhase.COUNTDOWN && hud.countdownValue > 0) {
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${hud.countdownValue}",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 96.sp,
                        fontStyle = FontStyle.Italic
                    ),
                    color = HoloTeal
                )
            }
        }

        // Near-Miss / Sector Floating Banner
        AnimatedVisibility(
            visible = hud.nearMissBannerTimer > 0f && hud.nearMissBannerText.isNotEmpty(),
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 1.05f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isCompactPortrait) 142.dp else 60.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(HoloGlassDark.copy(alpha = 0.88f))
                    .border(1.2.dp, HoloTeal, RoundedCornerShape(10.dp))
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                Text(
                    text = hud.nearMissBannerText,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    color = HoloTeal
                )
            }
        }

        // Bottom Controls Row — Signature Glowing Aqua-Cyan Frosted Circular Neon Style!
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // Bottom-Left: Steering Controls
            when (hud.controlScheme) {
                ControlScheme.BUTTONS -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        GlowingHoldCircle(
                            contentDesc = stringResource(R.string.label_steer_left),
                            ringColor = HoloTeal,
                            modifier = Modifier
                                .size(steerBtnSize)
                                .testTag("steer_left_button"),
                            onPressedChange = onSteerLeft
                        ) {
                            drawTriangleArrow(pointingLeft = true, color = PureWhite)
                        }
                        GlowingHoldCircle(
                            contentDesc = stringResource(R.string.label_steer_right),
                            ringColor = HoloTeal,
                            modifier = Modifier
                                .size(steerBtnSize)
                                .testTag("steer_right_button"),
                            onPressedChange = onSteerRight
                        ) {
                            drawTriangleArrow(pointingLeft = false, color = PureWhite)
                        }
                    }
                }
                ControlScheme.WHEEL -> {
                    HoloSteeringWheelControl(
                        modifier = Modifier
                            .size(wheelSize)
                            .testTag("steering_wheel_control"),
                        onSteerChange = onSteerAnalog
                    )
                }
                ControlScheme.TILT -> {
                    Box(
                        modifier = Modifier
                            .size(64.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawGlowingCircleFrame(HoloTeal, active = false)
                        }
                        Image(
                            painter = painterResource(R.drawable.ctl_steering_wheel),
                            contentDescription = "Tilt steering active",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(48.dp)
                                .alpha(0.9f)
                        )
                    }
                }
            }

            // Bottom-Center: Camera Button + Optional Manual Shift Controls (48dp+ touch targets)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (hud.manualTransmission) {
                    if (isCompactPortrait) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            GlowingActionCircle(
                                size = 48.dp,
                                contentDesc = "Shift up gear",
                                testTag = "shift_up_button",
                                ringColor = if (hud.shiftHint > 0) HoloRed else HoloTeal,
                                onClick = onShiftUp
                            ) {
                                drawTriangleArrow(pointingLeft = false, color = if (hud.shiftHint > 0) HoloRed else PureWhite)
                            }
                            GlowingActionCircle(
                                size = 48.dp,
                                contentDesc = "Shift down gear",
                                testTag = "shift_down_button",
                                ringColor = if (hud.shiftHint < 0) HoloAmber else HoloTeal,
                                onClick = onShiftDown
                            ) {
                                drawTriangleArrow(pointingLeft = true, color = if (hud.shiftHint < 0) HoloAmber else PureWhite)
                            }
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GlowingActionCircle(
                                size = 48.dp,
                                contentDesc = "Shift down gear",
                                testTag = "shift_down_button",
                                ringColor = if (hud.shiftHint < 0) HoloAmber else HoloTeal,
                                onClick = onShiftDown
                            ) {
                                drawTriangleArrow(pointingLeft = true, color = if (hud.shiftHint < 0) HoloAmber else PureWhite)
                            }
                            GlowingActionCircle(
                                size = 48.dp,
                                contentDesc = "Shift up gear",
                                testTag = "shift_up_button",
                                ringColor = if (hud.shiftHint > 0) HoloRed else HoloTeal,
                                onClick = onShiftUp
                            ) {
                                drawTriangleArrow(pointingLeft = false, color = if (hud.shiftHint > 0) HoloRed else PureWhite)
                            }
                        }
                    }
                }
                GlowingActionCircle(
                    size = camBtnSize,
                    contentDesc = stringResource(R.string.label_camera),
                    testTag = "camera_button",
                    ringColor = HoloTeal,
                    onClick = onCycleCamera
                ) {
                    drawCameraGlyph(PureWhite)
                }
            }

            // Bottom-Right: Glowing NOS Boost Ring (+ Segmented Arc Meter) + Handbrake + Brake Pedal + Gas Pedal
            Row(
                horizontalArrangement = Arrangement.spacedBy(if (isCompactPortrait) 8.dp else 12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // Brake horizontal drilled pedal circle
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlowingHoldCircle(
                        contentDesc = "Handbrake drift",
                        ringColor = HoloAmber,
                        isActive = hud.drifting,
                        modifier = Modifier
                            .size(handbrakeSize)
                            .testTag("handbrake_pedal"),
                        onPressedChange = onHandbrake
                    ) {
                        drawHandbrakeGlyph(if (hud.drifting) HoloAmber else PureWhite)
                    }
                    GlowingHoldCircle(
                        contentDesc = stringResource(R.string.label_brake),
                        ringColor = HoloTeal,
                        activeGlowColor = BrakeRed,
                        modifier = Modifier
                            .size(brakeBtnSize)
                            .testTag("brake_pedal"),
                        onPressedChange = onBrake
                    ) {
                        drawBrakePedalGlyph(PureWhite)
                    }
                }

                // NOS Bottle + Curved Segmented Boost Gauge above Tall Gas Pedal
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        // Curved segmented aqua-cyan boost gauge hugging the right edge of the NOS circle
                        Canvas(modifier = Modifier.size(nosBtnSize + 20.dp)) {
                            val totalSegs = 12
                            val activeSegs = (hud.nitro.coerceIn(0f, 1f) * totalSegs).toInt()
                            val strokeW = 4.5.dp.toPx()
                            val r = size.minDimension * 0.44f
                            val topLeft = Offset(size.width * 0.5f - r, size.height * 0.5f - r)
                            val arcSize = Size(r * 2f, r * 2f)
                            for (i in 0 until totalSegs) {
                                val startAng = 48f - i * 8.5f
                                val lit = i < activeSegs
                                val segColor = when {
                                    !lit -> Color(0x33165B64)
                                    hud.nitroActive -> PureWhite
                                    i >= totalSegs - 3 -> Color(0xFF8CFFFA)
                                    else -> HoloTeal
                                }
                                drawArc(
                                    color = segColor,
                                    startAngle = startAng,
                                    sweepAngle = 5.5f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                                )
                            }
                        }

                        GlowingHoldCircle(
                            contentDesc = stringResource(R.string.label_nitro),
                            ringColor = HoloTeal,
                            activeGlowColor = NitroCyan,
                            isActive = hud.nitroActive,
                            enabled = hud.nitro > 0.04f,
                            modifier = Modifier
                                .size(nosBtnSize)
                                .testTag("nitro_pedal"),
                            onPressedChange = onNitro
                        ) {
                            drawNosPumpGlyph(if (hud.nitroActive) PureWhite else HoloTeal)
                        }
                    }

                    GlowingHoldCircle(
                        contentDesc = stringResource(R.string.label_gas),
                        ringColor = HoloTeal,
                        activeGlowColor = ThrottleGreen,
                        modifier = Modifier
                            .size(gasBtnSize)
                            .testTag("gas_pedal"),
                        onPressedChange = onGas
                    ) {
                        drawGasPedalGlyph(PureWhite)
                    }
                }
            }
        }
    }
}

/**
 * Signature curved segmented RPM arc rising up the left edge with glowing teal-to-red bars,
 * live sweeping red indicator needle, glowing circular Speed bubble, amber Gear bubble,
 * and flanking Score/NOS bubbles matching the user's reference style.
 */
@Composable
private fun HoloTachometerCluster(
    hud: GameHudState,
    isCompactPortrait: Boolean,
    isShortLandscape: Boolean = false,
    modifier: Modifier = Modifier
) {
    val speedSize = when {
        isCompactPortrait -> 54.dp
        isShortLandscape -> 66.dp
        else -> 88.dp
    }
    val miniSize = when {
        isCompactPortrait -> 30.dp
        isShortLandscape -> 36.dp
        else -> 48.dp
    }
    val arcW = when {
        isCompactPortrait -> 98.dp
        isShortLandscape -> 136.dp
        else -> 188.dp
    }
    val arcH = when {
        isCompactPortrait -> 144.dp
        isShortLandscape -> 162.dp
        else -> 235.dp
    }
    val smoothRpm by animateFloatAsState(
        targetValue = hud.rpmFraction.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 480f, dampingRatio = 0.8f),
        label = "rpm_sweep"
    )

    Box(modifier = modifier.size(width = arcW, height = arcH)) {
        // Curved segmented RPM bars + sweeping red needle along the left curve
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pivot = Offset(size.width * 0.96f, size.height * 0.80f)
            val outerR = size.minDimension * 0.94f
            val innerR = outerR - (if (isCompactPortrait) 18.dp.toPx() else 23.dp.toPx())
            val startAngleDeg = 186f
            val endAngleDeg = 278f
            val totalBars = 22
            val activeBars = (smoothRpm * totalBars).toInt().coerceIn(1, totalBars)

            // Dark crisp spine behind tachometer segments
            val trackR = (outerR + innerR) * 0.5f
            drawArc(
                color = Color(0xBB0A171C),
                startAngle = startAngleDeg - 2f,
                sweepAngle = (endAngleDeg - startAngleDeg) + 4f,
                useCenter = false,
                topLeft = Offset(pivot.x - trackR, pivot.y - trackR),
                size = Size(trackR * 2f, trackR * 2f),
                style = Stroke(width = (outerR - innerR) + 4.dp.toPx(), cap = StrokeCap.Butt)
            )

            for (i in 0 until totalBars) {
                val frac = i.toFloat() / (totalBars - 1)
                val deg = startAngleDeg + frac * (endAngleDeg - startAngleDeg)
                val rad = deg * (PI / 180.0).toFloat()
                val cosA = cos(rad)
                val sinA = sin(rad)
                val isRedline = frac > 0.68f
                val isLit = i < activeBars
                val barColor = when {
                    isRedline && isLit -> HoloRed
                    isRedline -> Color(0x66FF2233)
                    isLit && hud.nitroActive -> PureWhite
                    isLit -> HoloTeal
                    else -> Color(0x441B5D66)
                }
                drawLine(
                    color = barColor,
                    start = Offset(pivot.x + cosA * innerR, pivot.y + sinA * innerR),
                    end = Offset(pivot.x + cosA * outerR, pivot.y + sinA * outerR),
                    strokeWidth = if (isCompactPortrait) 5.5.dp.toPx() else 7.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }

            // Sweeping glowing red RPM needle
            val needleDeg = startAngleDeg + smoothRpm * (endAngleDeg - startAngleDeg)
            val nRad = needleDeg * (PI / 180.0).toFloat()
            val nStart = innerR * 0.52f
            val nEnd = outerR + 3.dp.toPx()
            drawLine(
                color = HoloRed.copy(alpha = 0.35f),
                start = Offset(pivot.x + cos(nRad) * nStart, pivot.y + sin(nRad) * nStart),
                end = Offset(pivot.x + cos(nRad) * nEnd, pivot.y + sin(nRad) * nEnd),
                strokeWidth = 7.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = HoloRed,
                start = Offset(pivot.x + cos(nRad) * nStart, pivot.y + sin(nRad) * nStart),
                end = Offset(pivot.x + cos(nRad) * nEnd, pivot.y + sin(nRad) * nEnd),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Glowing Circular Speed Bubble ("207 km/h")
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = if (isCompactPortrait) 2.dp else 8.dp, y = if (isCompactPortrait) (-30).dp else (-36).dp)
                .size(speedSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGlowingCircleFrame(if (hud.nitroActive) PureWhite else HoloTeal, active = hud.nitroActive)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = hud.speedKmh.toString(),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (isCompactPortrait) 18.sp else 27.sp,
                    color = if (hud.nitroActive) PureWhite else HoloTeal,
                    lineHeight = if (isCompactPortrait) 19.sp else 26.sp
                )
                Text(
                    text = "km/h",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontStyle = FontStyle.Italic,
                    fontSize = if (isCompactPortrait) 8.sp else 9.sp,
                    color = PureWhite.copy(alpha = 0.9f)
                )
            }
        }

        // Small Left Mini-Bubble: Score / HP telemetry
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = 12.dp, y = (-2).dp)
                .size(miniSize),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGlowingCircleFrame(HoloTeal, active = false)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val topVal = if (hud.mode == GameMode.RACE) "${hud.topSpeedKmh}" else "${hud.comboMultiplier}x"
                val botLbl = if (hud.mode == GameMode.RACE) "TOP" else "CMB"
                Text(
                    text = topVal,
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontSize = 10.sp,
                    color = HoloTeal,
                    lineHeight = 10.sp
                )
                Text(
                    text = botLbl,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 7.sp,
                    color = PureWhite.copy(alpha = 0.78f),
                    lineHeight = 8.sp
                )
            }
        }

        // Glowing Amber Gear Bubble ("3")
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = if (isCompactPortrait) (-6).dp else (-10).dp, y = 2.dp)
                .size(if (isCompactPortrait) 30.dp else 42.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGlowingCircleFrame(HoloAmber, active = hud.rpmFraction > 0.85f)
            }
            Text(
                text = "${hud.gear}",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                fontSize = if (isCompactPortrait) 15.sp else 21.sp,
                color = HoloAmber
            )
        }

        // Small Glowing Cyan NOS Status Mini-Bubble
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = if (isCompactPortrait) (-4).dp else (-8).dp, y = 2.dp)
                .size(if (isCompactPortrait) 30.dp else 42.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawGlowingCircleFrame(HoloTeal, active = hud.nitroActive)
                drawSmallBottleGlyph(if (hud.nitroActive) PureWhite else HoloTeal.copy(alpha = 0.9f))
            }
        }
    }
}

/**
 * Advanced motorsport sector radar minimap:
 * concentric range rings, crosshairs, animated radar sweep beam, 3 color-coded sectors,
 * amber/red sharp corner apex nodes, checkered start/finish bar, all 11 rival dots,
 * and bright yellow directional player chevron.
 */
@Composable
private fun HoloCircularMinimap(
    hud: GameHudState,
    modifier: Modifier = Modifier
) {
    val circuit = remember(hud.circuitId) { CircuitLibrary.byId(hud.circuitId) }
    val samples = circuit.samples
    val sharpCorners = remember(hud.circuitId) {
        samples.filterIndexed { idx, pt ->
            if (kotlin.math.abs(pt.curvature) <= 0.72f) return@filterIndexed false
            // Pick local peaks spaced at least 6 samples apart so apex markers stay crisp
            val prev = samples[(idx - 1 + samples.size) % samples.size]
            val next = samples[(idx + 1) % samples.size]
            kotlin.math.abs(pt.curvature) >= kotlin.math.abs(prev.curvature) &&
                kotlin.math.abs(pt.curvature) >= kotlin.math.abs(next.curvature)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val radius = size.minDimension * 0.45f

            // Outer glowing halo + dark frosted radar disc + crisp double ring
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(HoloTeal.copy(alpha = 0.24f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius * 1.16f
                ),
                radius = radius * 1.16f,
                center = Offset(cx, cy)
            )
            drawCircle(color = HoloGlassDark.copy(alpha = 0.76f), radius = radius, center = Offset(cx, cy))

            // Concentric radar range rings & crosshair axes
            drawCircle(
                color = HoloTeal.copy(alpha = 0.16f),
                radius = radius * 0.66f,
                center = Offset(cx, cy),
                style = Stroke(0.8.dp.toPx())
            )
            drawCircle(
                color = HoloTeal.copy(alpha = 0.14f),
                radius = radius * 0.34f,
                center = Offset(cx, cy),
                style = Stroke(0.8.dp.toPx())
            )
            drawLine(
                color = HoloTeal.copy(alpha = 0.14f),
                start = Offset(cx - radius * 0.90f, cy),
                end = Offset(cx + radius * 0.90f, cy),
                strokeWidth = 0.8.dp.toPx()
            )
            drawLine(
                color = HoloTeal.copy(alpha = 0.14f),
                start = Offset(cx, cy - radius * 0.90f),
                end = Offset(cx, cy + radius * 0.90f),
                strokeWidth = 0.8.dp.toPx()
            )

            // Animated subtle radar sweep sector beam
            val sweepAngleDeg = ((hud.lapTimeSec * 78f) % 360f)
            drawArc(
                brush = Brush.radialGradient(
                    colors = listOf(HoloTeal.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius * 0.94f
                ),
                startAngle = sweepAngleDeg - 42f,
                sweepAngle = 42f,
                useCenter = true,
                topLeft = Offset(cx - radius * 0.94f, cy - radius * 0.94f),
                size = Size(radius * 1.88f, radius * 1.88f)
            )
            val sRad = sweepAngleDeg * (PI / 180.0).toFloat()
            drawLine(
                color = HoloTeal.copy(alpha = 0.42f),
                start = Offset(cx, cy),
                end = Offset(cx + cos(sRad) * radius * 0.93f, cy + sin(sRad) * radius * 0.93f),
                strokeWidth = 1.dp.toPx()
            )

            // Outer bezel rings + cardinal radar ticks
            drawCircle(color = HoloTeal.copy(alpha = 0.90f), radius = radius, center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
            drawCircle(color = HoloTeal.copy(alpha = 0.34f), radius = radius * 0.89f, center = Offset(cx, cy), style = Stroke(0.9.dp.toPx()))
            for (t in 0 until 4) {
                val a = (t * 90.0) * (PI / 180.0)
                val c = cos(a).toFloat()
                val s = sin(a).toFloat()
                drawLine(
                    color = HoloTeal.copy(alpha = 0.85f),
                    start = Offset(cx + c * radius * 0.86f, cy + s * radius * 0.86f),
                    end = Offset(cx + c * radius * 1.0f, cy + s * radius * 1.0f),
                    strokeWidth = 1.4.dp.toPx()
                )
            }

            // Track layout padded inside the circular radar
            val pad = radius * 0.24f
            val innerSize = (radius - pad) * 2f
            val startX = cx - innerSize * 0.5f
            val startY = cy - innerSize * 0.5f

            val fullPath = Path()
            samples.forEachIndexed { idx, pt ->
                val px = startX + pt.x * innerSize
                val py = startY + pt.y * innerSize
                if (idx == 0) fullPath.moveTo(px, py) else fullPath.lineTo(px, py)
            }
            fullPath.close()

            // Dark asphalt backing rim
            drawPath(path = fullPath, color = Color(0xCC061318), style = Stroke(width = 6.2.dp.toPx(), cap = StrokeCap.Round))

            // 3 color-coded sectors: Emerald (completed) / Aqua-Cyan (active) / Slate (upcoming)
            val playerSector = (hud.playerLapProgress.coerceIn(0f, 0.999f) * 3f).toInt().coerceIn(0, 2)
            val n = samples.size
            for (sec in 0..2) {
                val iStart = (sec * n) / 3
                val iEnd = if (sec == 2) n else ((sec + 1) * n) / 3
                val secPath = Path()
                for (k in iStart..iEnd) {
                    val pt = samples[k % n]
                    val px = startX + pt.x * innerSize
                    val py = startY + pt.y * innerSize
                    if (k == iStart) secPath.moveTo(px, py) else secPath.lineTo(px, py)
                }
                val secColor = when {
                    sec < playerSector -> ThrottleGreen
                    sec == playerSector -> HoloTeal
                    else -> Color(0xFF5D7F88)
                }
                drawPath(
                    path = secPath,
                    color = secColor,
                    style = Stroke(width = if (sec == playerSector) 3.1.dp.toPx() else 2.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Sharp corner warning apex nodes (amber / red for hairpins)
            sharpCorners.forEach { pt ->
                val sev = kotlin.math.abs(pt.curvature)
                val warnColor = if (sev >= 1.0f) HoloRed else HoloAmber
                val cxPt = startX + pt.x * innerSize
                val cyPt = startY + pt.y * innerSize
                drawCircle(color = warnColor.copy(alpha = 0.30f), radius = 4.5.dp.toPx(), center = Offset(cxPt, cyPt))
                drawCircle(color = warnColor, radius = 2.1.dp.toPx(), center = Offset(cxPt, cyPt))
            }

            // Checkered Start/Finish bar perpendicular to track tangent at sample 0
            val sp = samples[0]
            val sx = startX + sp.x * innerSize
            val sy = startY + sp.y * innerSize
            val nx = -sp.ty
            val ny = sp.tx
            val barHalf = 4.5.dp.toPx()
            drawLine(
                color = Color(0xFF0A0E12),
                start = Offset(sx - nx * barHalf, sy - ny * barHalf),
                end = Offset(sx + nx * barHalf, sy + ny * barHalf),
                strokeWidth = 3.2.dp.toPx()
            )
            drawLine(
                color = PureWhite,
                start = Offset(sx - nx * barHalf, sy - ny * barHalf),
                end = Offset(sx - nx * (barHalf * 0.05f), sy - ny * (barHalf * 0.05f)),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = PureWhite,
                start = Offset(sx + nx * (barHalf * 0.25f), sy + ny * (barHalf * 0.25f)),
                end = Offset(sx + nx * barHalf, sy + ny * barHalf),
                strokeWidth = 2.dp.toPx()
            )

            // All 11 rival dots with dark contrast outline
            hud.rivalDots.forEach { dot ->
                val rp = circuit.sampleAtProgress(dot.lapProgress01)
                val rgb = TrafficColors.rivalPalette[dot.colorIndex % TrafficColors.rivalPalette.size]
                val rx = startX + rp.x * innerSize
                val ry = startY + rp.y * innerSize
                drawCircle(color = Color(0xDD04080C), radius = 3.4.dp.toPx(), center = Offset(rx, ry))
                drawCircle(color = Color(rgb[0], rgb[1], rgb[2]), radius = 2.4.dp.toPx(), center = Offset(rx, ry))
            }

            // Bright yellow directional player chevron with crisp dark outline
            val pp = circuit.sampleAtProgress(hud.playerLapProgress)
            val px = startX + pp.x * innerSize
            val py = startY + pp.y * innerSize
            val dirLen = 6.5.dp.toPx()
            val sideLen = 4.5.dp.toPx()
            val arrow = Path().apply {
                moveTo(px + pp.tx * dirLen, py + pp.ty * dirLen)
                lineTo(px - pp.tx * dirLen * 0.65f - pp.ty * sideLen, py - pp.ty * dirLen * 0.65f + pp.tx * sideLen)
                lineTo(px - pp.tx * dirLen * 0.30f, py - pp.ty * dirLen * 0.30f)
                lineTo(px - pp.tx * dirLen * 0.65f + pp.ty * sideLen, py - pp.ty * dirLen * 0.65f - pp.tx * sideLen)
                close()
            }
            drawPath(path = arrow, color = Color(0xDD05090E), style = Stroke(width = 2.2.dp.toPx()))
            drawPath(path = arrow, color = Color(0xFFFFEE33))
        }
    }
}

/** Floating angled rank callout ("1st", "2nd", "3rd") with crisp diagonal leader line pointing down to rival car. */
@Composable
private fun RivalLeaderTag(
    badge: RivalScreenBadge,
    modifier: Modifier = Modifier
) {
    val suffix = when (badge.rank) {
        1 -> "st"
        2 -> "nd"
        3 -> "rd"
        else -> "th"
    }
    val tagColor = when (badge.rank) {
        1 -> HoloTeal
        2 -> HoloRed
        else -> PureWhite
    }
    Box(modifier = modifier.size(width = 56.dp, height = 34.dp)) {
        // Slanted leader line pointing from tag bar corner straight down-left to car roof
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lineStart = Offset(size.width * 0.28f, size.height * 0.96f)
            val elbow = Offset(size.width * 0.44f, size.height * 0.48f)
            val lineEnd = Offset(size.width * 0.94f, size.height * 0.48f)
            drawLine(color = tagColor.copy(alpha = 0.85f), start = lineStart, end = elbow, strokeWidth = 1.6.dp.toPx())
            drawLine(color = tagColor.copy(alpha = 0.85f), start = elbow, end = lineEnd, strokeWidth = 1.6.dp.toPx())
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xD9071014))
                .border(0.75.dp, tagColor.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                .padding(horizontal = 5.dp, vertical = 1.dp)
        ) {
            Text(
                text = "${badge.rank}$suffix",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic,
                fontSize = 10.sp,
                color = tagColor
            )
        }
    }
}

@Composable
private fun HoloInfoPill(text: String, accent: Color, compact: Boolean = false) {
    Text(
        text = text,
        fontFamily = JetBrainsMonoFamily,
        fontWeight = FontWeight.Bold,
        fontStyle = FontStyle.Italic,
        fontSize = if (compact) 8.5.sp else 10.sp,
        color = accent,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(HoloGlassDark.copy(alpha = 0.78f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            .padding(horizontal = if (compact) 5.5.dp else 8.dp, vertical = if (compact) 2.dp else 3.dp)
    )
}

@Composable
private fun GlowingActionCircle(
    size: Dp,
    contentDesc: String,
    testTag: String,
    ringColor: Color = HoloTeal,
    onClick: () -> Unit,
    drawGlyph: DrawScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = ringColor),
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGlowingCircleFrame(ringColor, active = false)
            drawGlyph()
        }
    }
}

@Composable
private fun GlowingHoldCircle(
    contentDesc: String,
    ringColor: Color,
    modifier: Modifier,
    activeGlowColor: Color = ringColor,
    isActive: Boolean = false,
    enabled: Boolean = true,
    onPressedChange: (Boolean) -> Unit,
    drawGlyph: DrawScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val engaged = pressed || isActive
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else if (isActive) 1.05f else 1.0f,
        animationSpec = spring(stiffness = 650f),
        label = "holo_ctrl_scale"
    )
    Box(
        modifier = modifier
            .alpha(if (enabled) 1f else 0.45f)
            .scale(scale)
            .semantics {
                contentDescription = contentDesc
                role = Role.Button
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChange(true)
                    waitForUpOrCancellation()
                    pressed = false
                    onPressedChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGlowingCircleFrame(if (engaged) activeGlowColor else ringColor, active = engaged)
            drawGlyph()
        }
    }
}

@Composable
private fun HoloSteeringWheelControl(
    modifier: Modifier,
    onSteerChange: (Float) -> Unit
) {
    var angleDeg by remember { mutableFloatStateOf(0f) }
    Box(
        modifier = modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val startAng = atan2(down.position.y - center.y, down.position.x - center.x)
                while (true) {
                    val event = awaitPointerEvent()
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null || !change.pressed) {
                        angleDeg = 0f
                        onSteerChange(0f)
                        break
                    }
                    val curAng = atan2(change.position.y - center.y, change.position.x - center.x)
                    var delta = Math.toDegrees((curAng - startAng).toDouble()).toFloat()
                    if (delta > 180f) delta -= 360f
                    if (delta < -180f) delta += 360f
                    val clamped = delta.coerceIn(-82f, 82f)
                    angleDeg = clamped
                    onSteerChange((clamped / 82f).coerceIn(-1f, 1f))
                    change.consume()
                }
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGlowingCircleFrame(HoloTeal, active = kotlin.math.abs(angleDeg) > 4f)
        }
        Image(
            painter = painterResource(R.drawable.ctl_steering_wheel),
            contentDescription = stringResource(R.string.label_steering_wheel),
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize(0.84f)
                .graphicsLayer { rotationZ = angleDeg }
        )
    }
}

/** Shared glowing translucent double-ring holographic circle style from the user's reference image. */
private fun DrawScope.drawGlowingCircleFrame(color: Color, active: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = size.minDimension * 0.41f
    val center = Offset(cx, cy)

    // Soft outer neon radial bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = if (active) 0.52f else 0.28f), Color.Transparent),
            center = center,
            radius = r * 1.24f
        ),
        radius = r * 1.24f,
        center = center
    )
    // Translucent frosted glass core fill
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                if (active) color.copy(alpha = 0.34f) else HoloGlass.copy(alpha = 0.52f),
                HoloGlassDark.copy(alpha = 0.46f)
            ),
            center = center,
            radius = r
        ),
        radius = r,
        center = center
    )
    // Crisp glowing outer neon ring
    drawCircle(
        color = color.copy(alpha = if (active) 1.0f else 0.85f),
        radius = r,
        center = center,
        style = Stroke(width = if (active) 2.8.dp.toPx() else 2.0.dp.toPx())
    )
    // Delicate inner concentric glass ring
    drawCircle(
        color = color.copy(alpha = if (active) 0.72f else 0.38f),
        radius = r * 0.80f,
        center = center,
        style = Stroke(width = 1.1.dp.toPx())
    )
}

private fun DrawScope.drawTriangleArrow(pointingLeft: Boolean, color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val d = size.minDimension * 0.16f
    val dir = if (pointingLeft) -1f else 1f
    val path = Path().apply {
        moveTo(cx + dir * d, cy)
        lineTo(cx - dir * d * 0.85f, cy - d * 0.92f)
        lineTo(cx - dir * d * 0.85f, cy + d * 0.92f)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawPauseGlyph(color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val barW = size.minDimension * 0.085f
    val barH = size.minDimension * 0.28f
    val gap = size.minDimension * 0.075f
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - gap - barW, cy - barH * 0.5f),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(3f, 3f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cx + gap, cy - barH * 0.5f),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(3f, 3f)
    )
}

private fun DrawScope.drawSoundGlyph(color: Color, muted: Boolean) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val s = size.minDimension * 0.16f
    val body = Path().apply {
        moveTo(cx - s * 1.1f, cy - s * 0.42f)
        lineTo(cx - s * 0.45f, cy - s * 0.42f)
        lineTo(cx + s * 0.2f, cy - s * 0.95f)
        lineTo(cx + s * 0.2f, cy + s * 0.95f)
        lineTo(cx - s * 0.45f, cy + s * 0.42f)
        lineTo(cx - s * 1.1f, cy + s * 0.42f)
        close()
    }
    drawPath(body, color)
    if (muted) {
        drawLine(color, Offset(cx + s * 0.55f, cy - s * 0.45f), Offset(cx + s * 1.2f, cy + s * 0.45f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color, Offset(cx + s * 1.2f, cy - s * 0.45f), Offset(cx + s * 0.55f, cy + s * 0.45f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    } else {
        drawArc(color, -45f, 90f, false, Offset(cx + s * 0.05f, cy - s * 0.55f), Size(s * 1.0f, s * 1.1f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawCameraGlyph(color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val w = size.minDimension * 0.28f
    val h = size.minDimension * 0.20f
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - w * 0.65f, cy - h * 0.5f),
        size = Size(w * 0.95f, h),
        cornerRadius = CornerRadius(4f, 4f)
    )
    val lens = Path().apply {
        moveTo(cx + w * 0.30f, cy - h * 0.16f)
        lineTo(cx + w * 0.68f, cy - h * 0.46f)
        lineTo(cx + w * 0.68f, cy + h * 0.46f)
        lineTo(cx + w * 0.30f, cy + h * 0.16f)
        close()
    }
    drawPath(lens, color)
}

/** Clean drilled horizontal brake pedal matching the reference image. */
private fun DrawScope.drawBrakePedalGlyph(color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val w = size.minDimension * 0.42f
    val h = size.minDimension * 0.25f
    drawRoundRect(
        color = color.copy(alpha = 0.88f),
        topLeft = Offset(cx - w * 0.5f, cy - h * 0.5f),
        size = Size(w, h),
        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    )
    // Grip holes row
    for (r in 0..1) {
        for (c in -2..2) {
            drawCircle(
                color = HoloGlassDark,
                radius = 1.6.dp.toPx(),
                center = Offset(cx + c * (w * 0.15f), cy + (if (r == 0) -h * 0.18f else h * 0.18f))
            )
        }
    }
}

/** Clean tall drilled racing accelerator pedal matching the reference image. */
private fun DrawScope.drawGasPedalGlyph(color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val w = size.minDimension * 0.26f
    val h = size.minDimension * 0.54f
    val topW = w * 0.72f
    val pedal = Path().apply {
        moveTo(cx - topW * 0.5f, cy - h * 0.48f)
        lineTo(cx + topW * 0.5f, cy - h * 0.48f)
        lineTo(cx + w * 0.5f, cy + h * 0.48f)
        lineTo(cx - w * 0.5f, cy + h * 0.48f)
        close()
    }
    drawPath(pedal, color.copy(alpha = 0.90f))
    // Drilled racing grip holes
    for (row in -2..2) {
        for (col in listOf(-0.22f, 0.22f)) {
            drawCircle(
                color = HoloGlassDark,
                radius = 2.0.dp.toPx(),
                center = Offset(cx + col * w, cy + row * (h * 0.155f))
            )
        }
    }
}

private fun DrawScope.drawHandbrakeGlyph(color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val r = size.minDimension * 0.20f
    drawCircle(color = color, radius = r, center = Offset(cx, cy), style = Stroke(2.2.dp.toPx()))
    // Stylized 'P' brake grip bar
    drawLine(color, Offset(cx - r * 0.22f, cy - r * 0.45f), Offset(cx - r * 0.22f, cy + r * 0.45f), strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
    drawArc(color, -90f, 180f, false, Offset(cx - r * 0.40f, cy - r * 0.45f), Size(r * 0.85f, r * 0.52f), style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
}

private fun DrawScope.drawNosPumpGlyph(color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val s = size.minDimension * 0.19f
    // Stylized sleek fuel/nitro tank silhouette matching reference boost icon
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - s * 0.52f, cy - s * 0.78f),
        size = Size(s * 0.98f, s * 1.56f),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
    drawRoundRect(
        color = HoloGlassDark,
        topLeft = Offset(cx - s * 0.30f, cy - s * 0.54f),
        size = Size(s * 0.54f, s * 0.48f),
        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    )
    // Nozzle hose line
    drawLine(color, Offset(cx + s * 0.52f, cy - s * 0.35f), Offset(cx + s * 0.86f, cy + s * 0.18f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
    drawLine(color, Offset(cx + s * 0.86f, cy + s * 0.18f), Offset(cx + s * 0.86f, cy + s * 0.62f), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
}

private fun DrawScope.drawSmallBottleGlyph(color: Color) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val bw = size.minDimension * 0.22f
    val bh = size.minDimension * 0.42f
    rotate(degrees = 32f, pivot = Offset(cx, cy)) {
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.45f),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = color,
            topLeft = Offset(cx - bw * 0.24f, cy - bh * 0.62f),
            size = Size(bw * 0.48f, bh * 0.20f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
        )
    }
}

@Composable
private fun SpeedLinesOverlay(
    strength: Float,
    nitroActive: Boolean,
    speedKmh: Int
) {
    val phaseOffset = (speedKmh * 0.13f) % 1f
    Canvas(modifier = Modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.44f
        val outerR = size.maxDimension * 0.68f
        val count = 18
        for (i in 0 until count) {
            val angleDeg = (i * (360f / count)) + phaseOffset * 8f
            val rad = angleDeg * (PI / 180.0).toFloat()
            val startR = size.minDimension * (0.40f + ((i * 37) % 10) * 0.015f)
            val dx = cos(rad)
            val dy = sin(rad)
            val alpha = strength * if (i % 3 == 0) 0.40f else 0.20f
            val color = if (nitroActive && i % 2 == 0) HoloTeal.copy(alpha = alpha) else PureWhite.copy(alpha = alpha)
            drawLine(
                color = color,
                start = Offset(cx + dx * startR, cy + dy * startR),
                end = Offset(cx + dx * outerR, cy + dy * outerR),
                strokeWidth = if (nitroActive && i % 3 == 0) 4.0f else 2.2f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun CockpitDashboardOverlay(
    hud: GameHudState,
    isCompactPortrait: Boolean
) {
    val smoothSteer by animateFloatAsState(
        targetValue = hud.steerVisualNorm * 68f,
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.78f),
        label = "cockpit_wheel_angle"
    )
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val roofPath = Path().apply {
                moveTo(0f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.085f)
                quadraticTo(w * 0.5f, h * 0.05f, 0f, h * 0.085f)
                close()
            }
            drawPath(roofPath, Color(0xE80A0D14))

            val leftPillar = Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.105f, 0f)
                lineTo(w * 0.052f, h * 0.70f)
                lineTo(0f, h * 0.72f)
                close()
            }
            drawPath(leftPillar, Color(0xEC11151E))

            val rightPillar = Path().apply {
                moveTo(w, 0f)
                lineTo(w * 0.895f, 0f)
                lineTo(w * 0.948f, h * 0.70f)
                lineTo(w, h * 0.72f)
                close()
            }
            drawPath(rightPillar, Color(0xEC11151E))

            val dashTopY = if (isCompactPortrait) h * 0.72f else h * 0.67f
            val dashPath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, dashTopY + h * 0.04f)
                quadraticTo(w * 0.30f, dashTopY - h * 0.055f, w * 0.55f, dashTopY + h * 0.01f)
                quadraticTo(w * 0.78f, dashTopY + h * 0.03f, w, dashTopY + h * 0.02f)
                lineTo(w, h)
                close()
            }
            drawPath(
                dashPath,
                Brush.verticalGradient(
                    colors = listOf(Color(0xF51D2330), Color(0xFC0E121B)),
                    startY = dashTopY - 30f,
                    endY = h
                )
            )
            val trimPath = Path().apply {
                moveTo(0f, dashTopY + h * 0.08f)
                quadraticTo(w * 0.32f, dashTopY + h * 0.01f, w, dashTopY + h * 0.07f)
            }
            drawPath(trimPath, HoloTeal.copy(alpha = 0.55f), style = Stroke(width = 3.2f))

            drawLine(Color(0xFF0A0D12), Offset(w * 0.36f, dashTopY + 8f), Offset(w * 0.62f, dashTopY - 6f), strokeWidth = 6f, cap = StrokeCap.Round)
            drawLine(Color(0xFF0A0D12), Offset(w * 0.56f, dashTopY + 12f), Offset(w * 0.80f, dashTopY - 2f), strokeWidth = 5f, cap = StrokeCap.Round)

            val mW = if (isCompactPortrait) 108.dp.toPx() else 148.dp.toPx()
            val mH = if (isCompactPortrait) 28.dp.toPx() else 36.dp.toPx()
            val mX = (w - mW) * 0.5f
            val mY = h * 0.055f
            drawLine(Color(0xFF141922), Offset(w * 0.5f, 0f), Offset(w * 0.5f, mY), strokeWidth = 8f)
            drawRoundRect(
                color = Color(0xFF121822),
                topLeft = Offset(mX - 4f, mY - 4f),
                size = Size(mW + 8f, mH + 8f),
                cornerRadius = CornerRadius(12f, 12f)
            )
            drawRoundRect(
                brush = Brush.verticalGradient(colors = listOf(Color(0xAA1AA6B8), Color(0xAA9EF0D8), Color(0xAA484E5A))),
                topLeft = Offset(mX, mY),
                size = Size(mW, mH),
                cornerRadius = CornerRadius(9f, 9f)
            )
        }

        if (hud.controlScheme != ControlScheme.WHEEL) {
            val wheelSize = if (isCompactPortrait) 168.dp else 210.dp
            Image(
                painter = painterResource(R.drawable.ctl_steering_wheel),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(x = if (isCompactPortrait) 0.dp else (-90).dp, y = wheelSize * 0.14f)
                    .size(wheelSize)
                    .alpha(0.92f)
                    .graphicsLayer { rotationZ = smoothSteer }
            )
        }
    }
}
