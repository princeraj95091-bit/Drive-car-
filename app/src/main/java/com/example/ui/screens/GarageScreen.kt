package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.CarSpec
import com.example.data.GameCars
import com.example.data.GamePaints
import com.example.data.GameSnapshotState
import com.example.data.SpeedUnit
import com.example.ui.components.GarageCarShowcase
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ClusterMuted
import com.example.ui.theme.ClusterWhite
import com.example.ui.theme.GaugeBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.TachAmber
import kotlin.math.roundToInt

@Composable
fun GarageScreen(
    gameState: GameSnapshotState,
    onSelectCar: (String) -> Unit,
    onBuyCar: (CarSpec, () -> Unit) -> Unit,
    onSelectPaint: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewCarId by remember { mutableStateOf(gameState.profile.selectedCarId) }
    var coinNotice by remember { mutableStateOf(false) }

    val previewCar = GameCars.firstOrNull { it.id == previewCarId } ?: GameCars.first()
    val isUnlocked = gameState.unlockedCarIds.contains(previewCar.id)
    val isEquipped = gameState.profile.selectedCarId == previewCar.id
    val paint = gameState.selectedPaint

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_garage_bay_1798184111381)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Showroom Bay Header + Live Drawn Car
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10.5f)
                ) {
                    AsyncImage(
                        model = R.drawable.img_garage_bay_1798184111381,
                        contentDescription = stringResource(R.string.cd_garage_bay),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        AsphaltObsidian.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        AsphaltObsidian.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )

                    // Title + Coins bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("GARAGE BAY", style = MaterialTheme.typography.headlineLarge, color = ClusterWhite)
                            Text(previewCar.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = ApexEmerald)
                        }
                        Surface(
                            color = AsphaltObsidian.copy(alpha = 0.82f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, TachAmber.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.MonetizationOn, contentDescription = null, tint = TachAmber, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${gameState.profile.coins}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = ClusterWhite
                                )
                            }
                        }
                    }

                    // Live Canvas Car centered in spotlight bay
                    GarageCarShowcase(
                        car = previewCar,
                        paint = paint,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp)
                    )
                }
            }

            // Car Name & Action CTA
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(previewCar.name, style = MaterialTheme.typography.headlineMedium, color = ClusterWhite)
                            val speedVal = if (gameState.speedUnit == SpeedUnit.MPH) {
                                "${(previewCar.topSpeedKmh * 0.62137f).roundToInt()} MPH MAX"
                            } else {
                                "${previewCar.topSpeedKmh.roundToInt()} KM/H MAX"
                            }
                            Text(speedVal, style = MaterialTheme.typography.labelMedium, color = TachAmber)
                        }

                        Button(
                            onClick = {
                                coinNotice = false
                                when {
                                    isEquipped -> Unit
                                    isUnlocked -> onSelectCar(previewCar.id)
                                    else -> onBuyCar(previewCar) { coinNotice = true }
                                }
                            },
                            enabled = !isEquipped,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isUnlocked) ApexEmerald else TachAmber,
                                contentColor = AsphaltObsidian,
                                disabledContainerColor = CarbonPanel,
                                disabledContentColor = ApexEmerald
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("garage_action_button")
                        ) {
                            when {
                                isEquipped -> {
                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_equipped), style = MaterialTheme.typography.labelLarge)
                                }
                                isUnlocked -> Text(stringResource(R.string.action_equip), style = MaterialTheme.typography.labelLarge)
                                else -> Text(stringResource(R.string.action_buy_car, previewCar.price), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    if (coinNotice) {
                        Text(
                            text = "Not enough coins yet — clear more levels to earn coins!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = RacingCrimson
                        )
                    }
                }
            }

            // Car Selector Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (car in GameCars) {
                        val selected = car.id == previewCar.id
                        val unlocked = gameState.unlockedCarIds.contains(car.id)
                        Surface(
                            modifier = Modifier
                                .clickable {
                                    previewCarId = car.id
                                    coinNotice = false
                                }
                                .testTag("car_chip_${car.id}"),
                            color = if (selected) Color(0xFF222B3B) else CarbonPanel,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) ApexEmerald else GaugeBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!unlocked) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = TachAmber, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                }
                                Text(
                                    text = car.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ClusterWhite else ClusterMuted
                                )
                            }
                        }
                    }
                }
            }

            // Paint Swatches Card
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    color = CarbonPanel,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, GaugeBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("PAINT FINISH", style = MaterialTheme.typography.labelLarge, color = ClusterMuted)
                            Text(paint.name, style = MaterialTheme.typography.labelMedium, color = ClusterWhite)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (p in GamePaints) {
                                val chosen = p.id == paint.id
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { onSelectPaint(p.id) }
                                        .testTag("paint_swatch_${p.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(Color(p.bodyHex))
                                            .border(
                                                width = if (chosen) 3.dp else 1.dp,
                                                color = if (chosen) Color.White else GaugeBorder,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (chosen) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected paint",
                                                tint = if (p.id == "pearl" || p.id == "amber") Color.Black else Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Animated Performance Spec Bars
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    color = CarbonPanel,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, GaugeBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PERFORMANCE SPECS", style = MaterialTheme.typography.labelLarge, color = ClusterMuted)
                        StatBar("TOP SPEED", (previewCar.topSpeedKmh / 300f).coerceIn(0f, 1f), RacingCrimson)
                        StatBar("ACCELERATION", previewCar.acceleration, TachAmber)
                        StatBar("HANDLING", previewCar.handling, ApexEmerald)
                        StatBar("BRAKING", previewCar.braking, Color(0xFF38BDF8))
                        StatBar("ARMOR & GRIP", (previewCar.armor + previewCar.grip) / 2f, Color(0xFFA78BFA))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(label: String, targetValue: Float, color: Color) {
    val animated by animateFloatAsState(
        targetValue = targetValue.coerceIn(0f, 1f),
        animationSpec = tween(320),
        label = "stat_$label"
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = ClusterMuted)
            Text("${(targetValue * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = ClusterWhite)
        }
        LinearProgressIndicator(
            progress = { animated },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = Color(0xFF0E131B)
        )
    }
}
