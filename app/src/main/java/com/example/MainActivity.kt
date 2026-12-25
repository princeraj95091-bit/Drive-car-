package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.Biome
import com.example.data.GameDatabase
import com.example.data.GameRepository
import com.example.ui.screens.DriveScreen
import com.example.ui.screens.GarageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ApexDriveTheme
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ClusterMuted
import com.example.ui.theme.ClusterWhite
import com.example.ui.theme.RacingCrimson

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = GameDatabase.getInstance(applicationContext)
        val repository = GameRepository(db)

        setContent {
            ApexDriveTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(repository))
                ApexDriveRoot(viewModel = vm)
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val Destinations = listOf(
    NavDestination(AppTab.HOME, R.string.nav_home, Icons.Filled.Speed, Icons.Outlined.Speed),
    NavDestination(AppTab.LEVELS, R.string.nav_levels, Icons.Filled.GridView, Icons.Outlined.GridView),
    NavDestination(AppTab.GARAGE, R.string.nav_garage, Icons.Filled.DirectionsCar, Icons.Outlined.DirectionsCar),
    NavDestination(AppTab.SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings)
)

@Composable
private fun ApexDriveRoot(viewModel: MainViewModel) {
    val gameState by viewModel.gameState.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val activeLevel by viewModel.activeLevel.collectAsStateWithLifecycle()
    val lastCompletion by viewModel.lastCompletion.collectAsStateWithLifecycle()
    var levelBiomeFilter by remember { mutableStateOf<Biome?>(null) }

    // Full-screen immersive Driving mode takes over the entire display
    if (activeLevel != null) {
        DriveScreen(
            levelNumber = activeLevel!!,
            gameState = gameState,
            completionResult = lastCompletion,
            onLevelCompleted = { lv, elapsed, stars, score, nearMiss, topSpeed ->
                viewModel.onLevelCompleted(lv, elapsed, stars, score, nearMiss, topSpeed)
            },
            onLevelFailed = { topSpeed ->
                viewModel.onLevelFailedTopSpeed(topSpeed)
            },
            onExit = { returnToLevels ->
                viewModel.exitDriveScreen(returnToLevels)
            },
            onStartNextLevel = { nextLv ->
                viewModel.startLevel(nextLv)
            }
        )
        return
    }

    // Back handler on secondary tabs returns cleanly to Home tab
    if (activeTab != AppTab.HOME) {
        BackHandler { viewModel.selectTab(AppTab.HOME) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltObsidian)
    ) {
        val useRail = maxWidth >= 600.dp

        if (useRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = CarbonPanel,
                    contentColor = ClusterWhite,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    for (dest in Destinations) {
                        val selected = activeTab == dest.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(dest.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = stringResource(dest.labelRes)
                                )
                            },
                            label = { Text(stringResource(dest.labelRes)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = ClusterWhite,
                                indicatorColor = RacingCrimson,
                                unselectedIconColor = ClusterMuted,
                                unselectedTextColor = ClusterMuted
                            ),
                            modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    TabContent(
                        activeTab = activeTab,
                        gameState = gameState,
                        levelBiomeFilter = levelBiomeFilter,
                        onSelectBiome = { levelBiomeFilter = it },
                        onOpenLevels = { biome ->
                            levelBiomeFilter = biome
                            viewModel.selectTab(AppTab.LEVELS)
                        },
                        onOpenGarage = { viewModel.selectTab(AppTab.GARAGE) },
                        onLaunchLevel = { viewModel.startLevel(it) },
                        viewModel = viewModel
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = AsphaltObsidian,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    NavigationBar(
                        containerColor = CarbonPanel,
                        tonalElevation = 4.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        for (dest in Destinations) {
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = ClusterWhite,
                                    indicatorColor = RacingCrimson,
                                    unselectedIconColor = ClusterMuted,
                                    unselectedTextColor = ClusterMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    TabContent(
                        activeTab = activeTab,
                        gameState = gameState,
                        levelBiomeFilter = levelBiomeFilter,
                        onSelectBiome = { levelBiomeFilter = it },
                        onOpenLevels = { biome ->
                            levelBiomeFilter = biome
                            viewModel.selectTab(AppTab.LEVELS)
                        },
                        onOpenGarage = { viewModel.selectTab(AppTab.GARAGE) },
                        onLaunchLevel = { viewModel.startLevel(it) },
                        viewModel = viewModel
                    )
                }
            }
        }
    }
}

@Composable
private fun TabContent(
    activeTab: AppTab,
    gameState: com.example.data.GameSnapshotState,
    levelBiomeFilter: Biome?,
    onSelectBiome: (Biome?) -> Unit,
    onOpenLevels: (Biome?) -> Unit,
    onOpenGarage: () -> Unit,
    onLaunchLevel: (Int) -> Unit,
    viewModel: MainViewModel
) {
    Crossfade(
        targetState = activeTab,
        animationSpec = tween(180),
        label = "tab_crossfade"
    ) { tab ->
        when (tab) {
            AppTab.HOME -> HomeScreen(
                gameState = gameState,
                onPlayLevel = onLaunchLevel,
                onOpenLevels = onOpenLevels,
                onOpenGarage = onOpenGarage
            )
            AppTab.LEVELS -> LevelSelectScreen(
                gameState = gameState,
                selectedBiome = levelBiomeFilter,
                onSelectBiome = onSelectBiome,
                onLaunchLevel = onLaunchLevel
            )
            AppTab.GARAGE -> GarageScreen(
                gameState = gameState,
                onSelectCar = { viewModel.selectCar(it) },
                onBuyCar = { car, onShort -> viewModel.buyCar(car, onShort) },
                onSelectPaint = { viewModel.selectPaint(it) }
            )
            AppTab.SETTINGS -> SettingsScreen(
                gameState = gameState,
                onControlModeChange = { viewModel.setControlMode(it) },
                onTransmissionModeChange = { viewModel.setTransmissionMode(it) },
                onSpeedUnitChange = { viewModel.setSpeedUnit(it) },
                onSoundChange = { viewModel.setSoundEnabled(it) },
                onHapticsChange = { viewModel.setHapticsEnabled(it) },
                onResetProgress = { viewModel.resetProgress() }
            )
        }
    }
}
