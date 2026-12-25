package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Biome
import com.example.data.GameSnapshotState
import com.example.data.LevelConfig
import com.example.data.LevelGenerator
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ClusterMuted
import com.example.ui.theme.ClusterWhite
import com.example.ui.theme.GaugeBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TachAmber

@Composable
fun LevelSelectScreen(
    gameState: GameSnapshotState,
    selectedBiome: Biome?,
    onSelectBiome: (Biome?) -> Unit,
    onLaunchLevel: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleLevels = remember(selectedBiome) {
        if (selectedBiome == null) {
            LevelGenerator.allLevels
        } else {
            LevelGenerator.allLevels.filter { it.biome == selectedBiome }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltObsidian),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "CAREER STAGES",
                        style = MaterialTheme.typography.headlineLarge,
                        color = ClusterWhite
                    )
                    Text(
                        text = "Levels 1–100 • ${gameState.completedCount} Cleared • ${gameState.totalStars} Stars",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClusterMuted
                    )
                }
                Surface(
                    color = CarbonPanel,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ApexEmerald.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "NEXT LV ${gameState.profile.highestUnlockedLevel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = ApexEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Biome Zone Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedBiome == null,
                    onClick = { onSelectBiome(null) },
                    label = { Text("ALL 100") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ApexEmerald,
                        selectedLabelColor = AsphaltObsidian,
                        containerColor = CarbonPanel,
                        labelColor = ClusterMuted
                    ),
                    modifier = Modifier.testTag("filter_all_levels")
                )
                for (biome in Biome.entries) {
                    val isSelected = selectedBiome == biome
                    val accent = Color(biome.accentHex)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectBiome(biome) },
                        label = { Text("${biome.levelRange.first}–${biome.levelRange.last}") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent,
                            selectedLabelColor = AsphaltObsidian,
                            containerColor = CarbonPanel,
                            labelColor = ClusterMuted
                        ),
                        modifier = Modifier.testTag("filter_biome_${biome.name.lowercase()}")
                    )
                }
            }
        }

        // Scrollable 100-Level Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 82.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp, top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(visibleLevels, key = { it.level }) { level ->
                val progress = gameState.levelProgressMap[level.level]
                val isUnlocked = level.level <= gameState.profile.highestUnlockedLevel
                val isCurrent = level.level == gameState.profile.highestUnlockedLevel && progress?.completed != true

                LevelGridTile(
                    config = level,
                    isUnlocked = isUnlocked,
                    isCurrent = isCurrent,
                    stars = progress?.stars ?: 0,
                    onClick = {
                        if (isUnlocked) onLaunchLevel(level.level)
                    }
                )
            }
        }
    }
}

@Composable
private fun LevelGridTile(
    config: LevelConfig,
    isUnlocked: Boolean,
    isCurrent: Boolean,
    stars: Int,
    onClick: () -> Unit
) {
    val biomeAccent = Color(config.biome.accentHex)
    val borderColor = when {
        isCurrent -> ApexEmerald
        config.isBoss && isUnlocked -> TachAmber
        isUnlocked -> GaugeBorder
        else -> Color(0xFF1A212F)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.92f)
            .clickable(enabled = isUnlocked, onClick = onClick)
            .testTag("level_tile_${config.level}"),
        color = if (isUnlocked) CarbonPanel else Color(0xFF0E121A),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isCurrent || config.isBoss) 1.5.dp else 1.dp, borderColor)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle biome top indicator bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(if (isUnlocked) biomeAccent else Color(0xFF1E2636))
                    .align(Alignment.TopCenter)
            )

            if (config.isBoss && isUnlocked) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = "Boss level",
                    tint = TachAmber,
                    modifier = Modifier
                        .size(14.dp)
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 6.dp)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp, bottom = 8.dp, start = 4.dp, end = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (!isUnlocked) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked level ${config.level}",
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = config.level.toString(),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = Color(0xFF475569)
                    )
                } else {
                    Text(
                        text = config.level.toString().padStart(2, '0'),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        color = if (isCurrent) ApexEmerald else ClusterWhite
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (s <= stars) TachAmber else Color(0xFF283347),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    if (config.isBoss) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "BOSS",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                            color = TachAmber
                        )
                    }
                }
            }
        }
    }
}
