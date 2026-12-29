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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.sim.GameHudState
import com.example.game.sim.UpgradeStats
import com.example.game.sim.UpgradeType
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
fun GarageScreen(
    hud: GameHudState,
    onBack: () -> Unit,
    onPrevCar: () -> Unit,
    onNextCar: () -> Unit,
    onSelectOrUnlock: () -> Unit,
    onUpgrade: (UpgradeType) -> Unit
) {
    val car = hud.previewCar
    val upg = hud.previewUpgrades
    val isUnlocked = hud.unlockedCars.contains(car)
    val isSelected = hud.selectedCar == car
    val canAffordUnlock = hud.coins >= car.unlockCost

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0x99060B14), Color.Transparent, Color(0xD9060B14))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Top Header: Back, Title, Coins
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ObsidianSurface)
                        .border(1.dp, ObsidianBorder, RoundedCornerShape(12.dp))
                        .testTag("garage_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PureWhite)
                }
                Column {
                    Text("GARAGE", style = MaterialTheme.typography.titleLarge, color = PureWhite, letterSpacing = 2.sp)
                    Text("SHOWROOM & UPGRADES", style = MaterialTheme.typography.labelSmall, color = NitroCyan)
                }
            }
            CoinBadge(hud.coins)
        }

        // Middle Prev / Next arrows flanking the live rotating 3D vehicle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(bottom = 120.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevCar,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, CircleShape)
                    .testTag("garage_prev_car")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous vehicle", tint = PureWhite, modifier = Modifier.size(30.dp))
            }
            IconButton(
                onClick = onNextCar,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(ObsidianSurface)
                    .border(1.dp, ObsidianBorder, CircleShape)
                    .testTag("garage_next_car")
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next vehicle", tint = PureWhite, modifier = Modifier.size(30.dp))
            }
        }

        // Bottom Card: Vehicle Info, Stat Bars, 4 Upgrades, Select/Unlock Button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(ObsidianCard)
                .border(1.dp, ObsidianBorder, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Vehicle Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color(car.swatchHex))
                            .border(1.dp, PureWhite.copy(alpha = 0.7f), CircleShape)
                    )
                    Column {
                        Text(car.displayName, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        Text(car.subtitle, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                }
                Text(
                    text = "${(car.topSpeedKmh * upg.speedMultiplier()).toInt()} KM/H",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = SpeedAmber
                )
            }

            // Performance Stat Bars
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                StatBar("SPEED", ((car.topSpeedKmh * upg.speedMultiplier()) / 460f).coerceIn(0f, 1f), SpeedAmber)
                StatBar("ACCEL", ((car.accelPower * upg.accelMultiplier()) / 1.75f).coerceIn(0f, 1f), ThrottleGreen)
                StatBar("GRIP", ((car.grip * upg.gripMultiplier()) / 1.65f).coerceIn(0f, 1f), NitroCyan)
                StatBar("NITRO", ((car.nitroCapacity * upg.nitroMultiplier()) / 2.0f).coerceIn(0f, 1f), Color(0xFF8C7DFF))
            }

            // Upgrade Buttons Row (Engine, Turbo, Tires, Nitro)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                UpgradeButton(Modifier.weight(1f), UpgradeType.ENGINE, upg.engine, isUnlocked, hud.coins) {
                    onUpgrade(UpgradeType.ENGINE)
                }
                UpgradeButton(Modifier.weight(1f), UpgradeType.ACCEL, upg.accel, isUnlocked, hud.coins) {
                    onUpgrade(UpgradeType.ACCEL)
                }
                UpgradeButton(Modifier.weight(1f), UpgradeType.HANDLING, upg.handling, isUnlocked, hud.coins) {
                    onUpgrade(UpgradeType.HANDLING)
                }
                UpgradeButton(Modifier.weight(1f), UpgradeType.NITRO, upg.nitro, isUnlocked, hud.coins) {
                    onUpgrade(UpgradeType.NITRO)
                }
            }

            // Primary Action: EQUIPPED / SELECT VEHICLE / UNLOCK
            Button(
                onClick = onSelectOrUnlock,
                enabled = isSelected || isUnlocked || canAffordUnlock,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("garage_select_unlock_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = when {
                        isSelected -> ThrottleGreen
                        isUnlocked -> SpeedAmber
                        canAffordUnlock -> GoldRecord
                        else -> Color(0xFF334155)
                    },
                    contentColor = ObsidianBg
                )
            ) {
                when {
                    isSelected -> {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("EQUIPPED", style = MaterialTheme.typography.titleMedium)
                    }
                    isUnlocked -> {
                        Text("SELECT VEHICLE", style = MaterialTheme.typography.titleMedium)
                    }
                    else -> {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("UNLOCK  •  ${car.unlockCost} COINS", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun CoinBadge(coins: Int) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianSurface)
            .border(1.dp, GoldRecord.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(Icons.Default.MonetizationOn, contentDescription = "Coins", tint = GoldRecord, modifier = Modifier.size(18.dp))
        Text(
            text = "$coins",
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = GoldRecord
        )
    }
}

@Composable
private fun StatBar(label: String, fraction: Float, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MutedSlate,
            modifier = Modifier.width(46.dp)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0x33FFFFFF))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(color)
            )
        }
    }
}

@Composable
private fun UpgradeButton(
    modifier: Modifier,
    type: UpgradeType,
    level: Int,
    unlocked: Boolean,
    coins: Int,
    onClick: () -> Unit
) {
    val cost = UpgradeStats.costForNext(level)
    val maxed = level >= UpgradeStats.MAX_LEVEL
    val canBuy = unlocked && !maxed && coins >= cost
    Button(
        onClick = onClick,
        enabled = canBuy,
        modifier = modifier
            .height(54.dp)
            .testTag("upgrade_${type.name.lowercase()}"),
        shape = RoundedCornerShape(10.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (canBuy) Color(0xFF1B2B44) else Color(0x55121A2A),
            disabledContainerColor = Color(0x44101622),
            contentColor = PureWhite
        )
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(type.label, style = MaterialTheme.typography.labelSmall, color = if (canBuy) NitroCyan else MutedSlate)
            Text(
                text = "LV $level/${UpgradeStats.MAX_LEVEL}",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = PureWhite
            )
            Text(
                text = if (maxed) "MAX" else "$cost",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = when {
                    maxed -> ThrottleGreen
                    canBuy -> GoldRecord
                    else -> MutedSlate
                }
            )
        }
    }
}
