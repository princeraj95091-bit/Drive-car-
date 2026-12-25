package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.data.Biome
import com.example.data.GameSnapshotState
import com.example.data.LevelGenerator
import com.example.data.SpeedUnit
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
fun HomeScreen(
    gameState: GameSnapshotState,
    onPlayLevel: (Int) -> Unit,
    onOpenLevels: (Biome?) -> Unit,
    onOpenGarage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentLevel = gameState.profile.highestUnlockedLevel.coerceIn(1, 100)
    val levelConfig = LevelGenerator.getLevel(currentLevel)
    val topSpeedDisplay = if (gameState.speedUnit == SpeedUnit.MPH) {
        "${(gameState.profile.bestSpeedKmh * 0.62137f).roundToInt()} MPH"
    } else {
        "${gameState.profile.bestSpeedKmh} KM/H"
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_highway_1798184110678)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Cinematic Hero Banner with AsyncImage
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 10.5f)
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_highway_1798184110678,
                        contentDescription = stringResource(R.string.cd_hero_highway),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Dark gradient scrim for ultra-crisp text legibility
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        AsphaltObsidian.copy(alpha = 0.58f),
                                        AsphaltObsidian.copy(alpha = 0.22f),
                                        AsphaltObsidian.copy(alpha = 0.94f),
                                        AsphaltObsidian
                                    )
                                )
                            )
                    )

                    // Top bar branding + Coins pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "APEX DRIVE",
                                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 2.2.sp),
                                color = ClusterWhite
                            )
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = TachAmber
                            )
                        }

                        Surface(
                            color = AsphaltObsidian.copy(alpha = 0.80f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, TachAmber.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.MonetizationOn,
                                    contentDescription = stringResource(R.string.label_coins),
                                    tint = TachAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "${gameState.profile.coins}",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = ClusterWhite
                                )
                            }
                        }
                    }

                    // Bottom hero CTA area
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = Color(levelConfig.biome.accentHex).copy(alpha = 0.22f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, Color(levelConfig.biome.accentHex).copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = levelConfig.biome.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(levelConfig.biome.accentHex),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(
                                text = levelConfig.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = ClusterWhite
                            )
                        }

                        Button(
                            onClick = { onPlayLevel(currentLevel) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("drive_now_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RacingCrimson,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_continue_level, currentLevel),
                                style = MaterialTheme.typography.titleLarge.copy(letterSpacing = 1.4.sp)
                            )
                        }
                    }
                }
            }

            // Telemetry KPI Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TelemetryStatCard(
                        icon = Icons.Default.EmojiEvents,
                        label = stringResource(R.string.label_cleared),
                        value = "${gameState.completedCount}/100",
                        accent = ApexEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        icon = Icons.Default.Star,
                        label = stringResource(R.string.label_stars),
                        value = "${gameState.totalStars}/300",
                        accent = TachAmber,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryStatCard(
                        icon = Icons.Default.Speed,
                        label = stringResource(R.string.label_best_speed),
                        value = topSpeedDisplay,
                        accent = RacingCrimson,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick Actions: 100 Levels & Garage
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Default.GridView,
                        title = "100 Levels",
                        subtitle = "Pick any unlocked stage",
                        accent = TachAmber,
                        onClick = { onOpenLevels(null) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_levels_card")
                    )
                    QuickActionTile(
                        icon = Icons.Default.DirectionsCar,
                        title = "Garage",
                        subtitle = gameState.selectedCar.name,
                        accent = ApexEmerald,
                        onClick = onOpenGarage,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_garage_card")
                    )
                }
            }

            // Section header: 5 Driving Zones (Levels 1-100)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CAREER ZONES (1–100)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClusterMuted
                    )
                    Text(
                        text = "VIEW ALL",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApexEmerald,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onOpenLevels(null) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }

            items(Biome.entries) { biome ->
                val clearedInZone = biome.levelRange.count { lv ->
                    gameState.levelProgressMap[lv]?.completed == true
                }
                val starsInZone = biome.levelRange.sumOf { lv ->
                    gameState.levelProgressMap[lv]?.stars ?: 0
                }
                val accent = Color(biome.accentHex)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenLevels(biome) }
                        .testTag("biome_card_${biome.name.lowercase()}"),
                    color = CarbonPanel,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, GaugeBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${biome.levelRange.first}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                fontSize = 15.sp
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = biome.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ClusterWhite
                                )
                                Text(
                                    text = "LV ${biome.levelRange.first}–${biome.levelRange.last}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { clearedInZone / 20f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = accent,
                                trackColor = Color(0xFF0E131B)
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$clearedInZone / 20 cleared",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ClusterMuted
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = TachAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "$starsInZone / 60",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ClusterMuted
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = ClusterMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryStatCard(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = CarbonPanel,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GaugeBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = ClusterWhite,
                maxLines = 1
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = ClusterMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        color = CarbonPanel,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, color = ClusterWhite, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = ClusterMuted, maxLines = 1)
            }
        }
    }
}
