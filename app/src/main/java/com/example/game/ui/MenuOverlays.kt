package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.sim.GameHudState
import com.example.game.sim.RaceLevels
import com.example.ui.theme.BrakeRed
import com.example.ui.theme.GoldRecord
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NitroCyan
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SpeedAmber
import com.example.ui.theme.ThrottleGreen

@Composable
fun MainMenuOverlay(
    hud: GameHudState,
    onPlayRace: () -> Unit,
    onPlayEndless: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenLevels: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0x99060B14), Color(0x10060B14), Color(0xD9060B14))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        // Top Header + Coins
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = stringResource(R.string.title_infinite),
                    style = MaterialTheme.typography.headlineLarge,
                    color = PureWhite,
                    letterSpacing = 4.sp
                )
                Text(
                    text = stringResource(R.string.title_drive_3d),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                    color = SpeedAmber,
                    letterSpacing = 3.sp
                )
                Text(
                    text = stringResource(R.string.subtitle_tagline),
                    style = MaterialTheme.typography.labelSmall,
                    color = NitroCyan
                )
            }
            CoinBadge(hud.coins)
        }

        // Bottom Menu Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Selected car + current unlocked race summary pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(hud.selectedCar.swatchHex))
                    )
                    Text(
                        text = hud.selectedCar.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite
                    )
                }
                Text(
                    text = "LVL ${hud.currentLevel.id} · ${hud.effectiveDifficulty.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(hud.effectiveDifficulty.accentHex)
                )
            }

            // Primary Race CTA
            Button(
                onClick = onPlayRace,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("play_race_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SpeedAmber, contentColor = ObsidianBg)
            ) {
                Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Text("PLAY RACE  •  LVL ${hud.currentLevel.id}", style = MaterialTheme.typography.titleLarge, letterSpacing = 2.sp)
            }

            // Secondary Endless Drive CTA
            Button(
                onClick = onPlayEndless,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("drive_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianCard, contentColor = NitroCyan)
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(6.dp))
                Text("ENDLESS HIGHWAY", style = MaterialTheme.typography.titleMedium, letterSpacing = 1.5.sp)
            }

            // Garage, Levels, Settings Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MenuTileButton(Modifier.weight(1f), "GARAGE", Icons.Default.DirectionsCar, "open_garage_button", onOpenGarage)
                MenuTileButton(Modifier.weight(1f), "LEVELS", Icons.Default.Flag, "open_levels_button", onOpenLevels)
                MenuTileButton(Modifier.weight(1f), "SETTINGS", Icons.Default.Settings, "open_settings_button", onOpenSettings)
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    modifier: Modifier,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .height(50.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = PureWhite, maxLines = 1)
    }
}

@Composable
fun PauseOverlay(
    hud: GameHudState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onSettings: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xAA050911))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(ObsidianCard)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(20.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.label_paused), style = MaterialTheme.typography.headlineLarge, color = PureWhite)
            Text("${hud.fps} FPS · ${hud.effectiveQuality.label}", style = MaterialTheme.typography.labelMedium, color = NitroCyan)
            Button(
                onClick = onResume,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("resume_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SpeedAmber, contentColor = ObsidianBg),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.titleMedium)
            }
            OutlinedButton(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text(stringResource(R.string.action_restart), color = PureWhite) }
            OutlinedButton(
                onClick = onSettings,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_settings_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("SETTINGS", color = NitroCyan) }
            OutlinedButton(
                onClick = onMainMenu,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_menu_button"),
                shape = RoundedCornerShape(14.dp)
            ) { Text("MAIN MENU", color = MutedSlate) }
        }
    }
}

@Composable
fun RaceResultsOverlay(
    hud: GameHudState,
    onNextLevel: () -> Unit,
    onRestart: () -> Unit,
    onGarage: () -> Unit,
    onMainMenu: () -> Unit
) {
    val suffix = when (hud.racePosition) { 1 -> "ST"; 2 -> "ND"; 3 -> "RD"; else -> "TH" }
    val unlockCutoff = if (hud.effectiveDifficulty.ordinal >= com.example.game.sim.DifficultyLevel.HARD.ordinal) 4 else 3
    val hasNext = hud.currentLevel.id < RaceLevels.all.size && hud.racePosition <= unlockCutoff

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC0060A14))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ObsidianCard)
                .border(1.5.dp, SpeedAmber.copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (hud.racePosition == 1) "VICTORY!" else "RACE COMPLETE",
                style = MaterialTheme.typography.headlineLarge,
                color = if (hud.racePosition == 1) GoldRecord else SpeedAmber,
                letterSpacing = 2.sp
            )
            Text(
                text = "${hud.racePosition}$suffix / ${hud.totalRacers}  •  LVL ${hud.currentLevel.id}",
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(hud.effectiveDifficulty.accentHex).copy(alpha = 0.2f))
                    .border(1.dp, Color(hud.effectiveDifficulty.accentHex), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp)
            ) {
                Text(
                    text = hud.effectiveDifficulty.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(hud.effectiveDifficulty.accentHex)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (s in 1..3) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (s <= hud.lastStarsEarned) GoldRecord else Color(0x33FFFFFF),
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatTile("TIME", String.format("%.1fs", hud.raceTimerSec), PureWhite)
                StatTile("BEST LAP", if (hud.bestLapSec > 0f) String.format("%.1fs", hud.bestLapSec) else "--", ThrottleGreen)
                StatTile("COINS", "+${hud.coinsEarnedThisRun}", GoldRecord)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatTile(stringResource(R.string.label_top_speed), "${hud.topSpeedKmh} KM/H", NitroCyan)
                StatTile("LAPS", "${hud.totalLaps}", SpeedAmber)
            }
            if (hud.bestSectorSplits.any { it > 0f }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x660B1726))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    hud.bestSectorSplits.take(3).forEachIndexed { idx, t ->
                        Text(
                            text = if (t > 0f) "S${idx + 1} ${String.format("%.1fs", t)}" else "S${idx + 1} --",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = NitroCyan
                        )
                    }
                }
            }

            if (hud.leaderboard.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x8807101C))
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    androidx.compose.foundation.lazy.LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        items(hud.leaderboard.size) { idx ->
                            val entry = hud.leaderboard[idx]
                            val dotColor = if (entry.isPlayer) {
                                Color(hud.selectedCar.swatchHex)
                            } else {
                                val rgb = com.example.game.sim.TrafficColors.rivalPalette[
                                    entry.colorIndex.coerceIn(0, com.example.game.sim.TrafficColors.rivalPalette.lastIndex)
                                ]
                                Color(rgb[0], rgb[1], rgb[2])
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (entry.isPlayer) NitroCyan.copy(alpha = 0.16f) else Color.Transparent)
                                    .padding(horizontal = 6.dp, vertical = 3.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "P${entry.rank}",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = if (entry.isPlayer) NitroCyan else MutedSlate
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(androidx.compose.foundation.shape.CircleShape)
                                            .background(dotColor)
                                    )
                                    Text(
                                        text = entry.name,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = if (entry.isPlayer) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 10.sp,
                                        color = if (entry.isPlayer) PureWhite else PureWhite.copy(alpha = 0.85f)
                                    )
                                }
                                Text(
                                    text = if (entry.rank == 1) String.format("%.1fs", entry.finishTimeSec)
                                    else String.format("+%.1fs", entry.gapSec),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (entry.isPlayer) GoldRecord else MutedSlate
                                )
                            }
                        }
                    }
                }
            }

            if (hasNext) {
                Button(
                    onClick = onNextLevel,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("next_level_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = ThrottleGreen, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("NEXT LEVEL", style = MaterialTheme.typography.titleMedium) }
            }
            Button(
                onClick = onRestart,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("results_restart_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SpeedAmber, contentColor = ObsidianBg),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_restart), style = MaterialTheme.typography.titleMedium)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onGarage,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("results_garage_button"),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(stringResource(R.string.action_garage), color = PureWhite) }
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("results_menu_button"),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("MENU", color = MutedSlate) }
            }
        }
    }
}

@Composable
fun WreckedOverlay(
    hud: GameHudState,
    onRetry: () -> Unit,
    onGarage: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8080A12))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ObsidianCard)
                .border(1.5.dp, BrakeRed.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.label_wrecked), style = MaterialTheme.typography.headlineLarge, color = BrakeRed, letterSpacing = 3.sp)
            if (hud.isNewRecord) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(GoldRecord.copy(alpha = 0.2f))
                        .border(1.dp, GoldRecord, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(stringResource(R.string.label_new_record), style = MaterialTheme.typography.labelLarge, color = GoldRecord)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatTile(stringResource(R.string.label_score), "${hud.score}", SpeedAmber)
                StatTile("COINS", "+${hud.coinsEarnedThisRun}", GoldRecord)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                StatTile(stringResource(R.string.label_top_speed), "${hud.topSpeedKmh} KM/H", NitroCyan)
                StatTile(stringResource(R.string.label_near_misses), "${hud.nearMissCount}", PureWhite)
            }
            Button(
                onClick = onRetry,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("drive_again_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SpeedAmber, contentColor = ObsidianBg),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_drive_again), style = MaterialTheme.typography.titleMedium)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onGarage,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("wrecked_garage_button"),
                    shape = RoundedCornerShape(12.dp)
                ) { Text(stringResource(R.string.action_garage), color = PureWhite) }
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("wrecked_menu_button"),
                    shape = RoundedCornerShape(12.dp)
                ) { Text("MENU", color = MutedSlate) }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = color
        )
    }
}
