package com.example.game.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.sim.ControlScheme
import com.example.game.sim.DifficultyLevel
import com.example.game.sim.GameHudState
import com.example.game.sim.GraphicsTier
import com.example.game.sim.RaceLevels
import com.example.game.world.BiomeId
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

@Composable
fun LevelsScreen(
    hud: GameHudState,
    onBack: () -> Unit,
    onToggleAutoDifficulty: (Boolean) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectLevel: (Int) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD6060B14))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(ObsidianSurface)
                            .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                            .testTag("levels_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                    }
                    Column {
                        Text("RACE LEVELS", style = MaterialTheme.typography.titleLarge, color = PureWhite, letterSpacing = 2.sp)
                        Text("UNLOCKED ${hud.unlockedLevelId}/${RaceLevels.all.size}", style = MaterialTheme.typography.labelSmall, color = SpeedAmber)
                    }
                }
                CoinBadge(hud.coins)
            }

            // Adaptive Difficulty Selector (AUTO by level + 6 manual tiers)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("DIFFICULTY MODE", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    Text(
                        text = if (hud.autoDifficulty) "AUTO BY LEVEL" else "${(hud.difficulty.coinMult * 100).toInt()}% REWARD",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hud.autoDifficulty) NitroCyan else Color(hud.difficulty.accentHex)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillOption("AUTO", hud.autoDifficulty, NitroCyan) {
                        onToggleAutoDifficulty(true)
                    }
                    DifficultyLevel.entries.forEach { d ->
                        PillOption(d.label, !hud.autoDifficulty && hud.difficulty == d, Color(d.accentHex)) {
                            onSelectDifficulty(d)
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RaceLevels.all) { lvl ->
                    val unlocked = lvl.id <= hud.unlockedLevelId
                    val res = hud.levelResults[lvl.id]
                    val stars = res?.stars ?: 0
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (unlocked) ObsidianCard else Color(0x66101622))
                            .border(
                                width = 1.dp,
                                color = if (unlocked) Color(lvl.biome.accentHex).copy(alpha = 0.55f) else Color(0x22FFFFFF),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(enabled = unlocked) { onSelectLevel(lvl.id) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("level_card_${lvl.id}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "${lvl.id.toString().padStart(2, '0')}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (unlocked) Color(lvl.biome.accentHex) else MutedSlate
                                )
                                Text(
                                    text = lvl.title.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (unlocked) PureWhite else MutedSlate
                                )
                            }
                            val levelTier = RaceLevels.defaultDifficultyForLevel(lvl.id)
                            val activeDiff = if (hud.autoDifficulty) levelTier else hud.difficulty
                            val scaledReward = (lvl.coinReward * activeDiff.coinMult).toInt()
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = DifficultyLevel.levelTierLabel(lvl.id),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (unlocked) Color(levelTier.accentHex) else MutedSlate,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (unlocked) Color(levelTier.accentHex).copy(alpha = 0.16f) else Color(0x22FFFFFF))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                                Text(
                                    text = "${lvl.biome.label.uppercase()} · ${lvl.laps} LAPS · +$scaledReward",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSlate
                                )
                            }
                        }

                        if (unlocked) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (s in 1..3) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = if (s <= stars) GoldRecord else Color(0x33FFFFFF),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.PlayArrow, contentDescription = "Start level", tint = SpeedAmber, modifier = Modifier.size(22.dp))
                            }
                        } else {
                            Icon(Icons.Default.Lock, contentDescription = "Locked", tint = MutedSlate, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    hud: GameHudState,
    onBack: () -> Unit,
    onToggleAutoDifficulty: (Boolean) -> Unit,
    onSelectDifficulty: (DifficultyLevel) -> Unit,
    onSelectGraphics: (GraphicsTier) -> Unit,
    onSelectControls: (ControlScheme) -> Unit,
    onToggleManualTransmission: (Boolean) -> Unit,
    onToggleSteeringAssist: (Boolean) -> Unit,
    onSelectBiome: (BiomeId?) -> Unit,
    onToggleTwoWay: (Boolean) -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMusicMute: (Boolean) -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onResetProgress: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDE060B14))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        .testTag("settings_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Text("SETTINGS", style = MaterialTheme.typography.titleLarge, color = PureWhite, letterSpacing = 2.sp)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianCard)
                    .border(1.dp, ObsidianBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (hud.autoDifficulty) "RACE DIFFICULTY  (AUTO BY LEVEL)" else "RACE DIFFICULTY  (${hud.difficulty.label})",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (hud.autoDifficulty) NitroCyan else Color(hud.difficulty.accentHex)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillOption("AUTO", hud.autoDifficulty, NitroCyan) { onToggleAutoDifficulty(true) }
                    DifficultyLevel.entries.forEach { d ->
                        PillOption(d.label, !hud.autoDifficulty && hud.difficulty == d, Color(d.accentHex)) { onSelectDifficulty(d) }
                    }
                }

                Text("GRAPHICS QUALITY  (${hud.fps} FPS)", style = MaterialTheme.typography.labelLarge, color = NitroCyan)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GraphicsTier.entries.forEach { gt ->
                        PillOption(gt.label, hud.graphicsTier == gt, NitroCyan) { onSelectGraphics(gt) }
                    }
                }

                Text("STEERING CONTROLS", style = MaterialTheme.typography.labelLarge, color = SpeedAmber)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ControlScheme.entries.forEach { cs ->
                        PillOption(cs.label, hud.controlScheme == cs, SpeedAmber) { onSelectControls(cs) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MANUAL GEAR SHIFTING", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                        Text("Use SHIFT - / + buttons in race HUD", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                    Switch(checked = hud.manualTransmission, onCheckedChange = onToggleManualTransmission)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("STEERING ASSIST", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                        Text("Off = 100% manual steering & full corner force", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                    Switch(checked = hud.steeringAssist, onCheckedChange = onToggleSteeringAssist)
                }

                Text("ENDLESS BIOME", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillOption("AUTO", hud.lockedBiome == null, SpeedAmber) { onSelectBiome(null) }
                    BiomeId.entries.forEach { b ->
                        PillOption(b.label.uppercase(), hud.lockedBiome == b, Color(b.accentHex)) { onSelectBiome(b) }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ENDLESS 2-WAY TRAFFIC", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Switch(checked = hud.twoWayTraffic, onCheckedChange = onToggleTwoWay)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("SFX & ENGINE AUDIO", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Switch(checked = !hud.audioMuted, onCheckedChange = { onToggleMute(!it) })
                }

                Column {
                    Text(
                        text = "ENGINE & SFX VOLUME  ${(hud.audioVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Slider(
                        value = hud.audioVolume,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(thumbColor = SpeedAmber, activeTrackColor = SpeedAmber)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("RACING MUSIC", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                    Switch(checked = !hud.musicMuted, onCheckedChange = { onToggleMusicMute(!it) })
                }

                Column {
                    Text(
                        text = "MUSIC VOLUME  ${(hud.musicVolume * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                    Slider(
                        value = hud.musicVolume,
                        onValueChange = onMusicVolumeChange,
                        colors = SliderDefaults.colors(thumbColor = NitroCyan, activeTrackColor = NitroCyan)
                    )
                }
            }

            if (!confirmReset) {
                OutlinedButton(
                    onClick = { confirmReset = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reset_progress_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("RESET SAVED PROGRESS", color = BrakeRed)
                }
            } else {
                Button(
                    onClick = {
                        confirmReset = false
                        onResetProgress()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_reset_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = BrakeRed, contentColor = PureWhite),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("CONFIRM RESET ALL COINS & CARS")
                }
            }
        }
    }
}

@Composable
private fun PillOption(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.24f) else Color(0x22FFFFFF))
            .border(1.dp, if (selected) accent else Color(0x33FFFFFF), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else PureWhite
        )
    }
}
