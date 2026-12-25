package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TurnLeft
import androidx.compose.material.icons.filled.TurnRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompletionResult
import com.example.data.ControlMode
import com.example.data.GameSnapshotState
import com.example.data.LevelGenerator
import com.example.engine.DrivingEngine
import com.example.engine.DrivingEvent
import com.example.engine.DrivingInput
import com.example.engine.DrivingPhase
import com.example.engine.DrivingSnapshot
import com.example.engine.EngineSoundManager
import com.example.ui.components.InstrumentCluster
import com.example.ui.components.PedalBox
import com.example.ui.components.RoadCanvas
import com.example.ui.components.SteeringButtonPad
import com.example.ui.components.SteeringWheelControl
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
fun DriveScreen(
    levelNumber: Int,
    gameState: GameSnapshotState,
    completionResult: CompletionResult?,
    onLevelCompleted: (level: Int, elapsedSeconds: Float, stars: Int, score: Int, nearMiss: Int, topSpeed: Int) -> Unit,
    onLevelFailed: (topSpeed: Int) -> Unit,
    onExit: (returnToLevels: Boolean) -> Unit,
    onStartNextLevel: (Int) -> Unit
) {
    val levelConfig = remember(levelNumber) { LevelGenerator.getLevel(levelNumber) }
    val car = gameState.selectedCar
    val paint = gameState.selectedPaint
    val haptics = LocalHapticFeedback.current

    var runKey by remember(levelNumber) { mutableIntStateOf(0) }
    val engine = remember(levelNumber, car.id, runKey) {
        DrivingEngine(levelConfig, car, gameState.transmissionMode)
    }

    LaunchedEffect(gameState.transmissionMode, engine) {
        engine.setTransmissionMode(gameState.transmissionMode)
    }

    // Input states held by user fingers
    var steeringInput by remember(runKey, levelNumber) { mutableFloatStateOf(0f) }
    var gasPressed by remember(runKey, levelNumber) { mutableStateOf(false) }
    var brakePressed by remember(runKey, levelNumber) { mutableStateOf(false) }
    var hornPressed by remember(runKey, levelNumber) { mutableStateOf(false) }
    var lightsOn by remember(runKey, levelNumber) {
        mutableStateOf(
            levelConfig.biome.isNight ||
                levelConfig.weather == com.example.data.WeatherType.RAIN ||
                levelConfig.weather == com.example.data.WeatherType.FOG
        )
    }

    var snapshot by remember(runKey, levelNumber) { mutableStateOf(DrivingSnapshot(totalDistanceMeters = levelConfig.distanceMeters, remainingTimeSeconds = levelConfig.timeLimitSeconds, maxSpeedKmh = car.topSpeedKmh)) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var reportedEnd by remember(runKey, levelNumber) { mutableStateOf(false) }

    // Procedural engine sound lifecycle
    val soundManager = remember { EngineSoundManager() }
    LaunchedEffect(gameState.profile.soundEnabled) {
        soundManager.setEnabled(gameState.profile.soundEnabled)
    }
    DisposableEffect(Unit) {
        soundManager.start()
        onDispose { soundManager.release() }
    }

    // Hardware back pauses or exits cleanly
    BackHandler {
        when (snapshot.phase) {
            DrivingPhase.RUNNING, DrivingPhase.COUNTDOWN -> engine.pause()
            DrivingPhase.PAUSED -> engine.resume()
            else -> onExit(false)
        }
    }

    // 60 FPS real-time simulation loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nowNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nowNanos
                frameTick++

                val input = DrivingInput(
                    steering = steeringInput,
                    gas = gasPressed,
                    brake = brakePressed,
                    horn = hornPressed,
                    headlightsOn = lightsOn,
                    turnSignal = when {
                        steeringInput < -0.35f -> -1
                        steeringInput > 0.35f -> 1
                        else -> 0
                    }
                )
                val next = engine.step(dt, input)
                snapshot = next

                val activeSound = next.phase == DrivingPhase.RUNNING || next.phase == DrivingPhase.COUNTDOWN
                soundManager.update(next.rpmNormalized, activeSound)

                val events = engine.drainEvents()
                for (ev in events) {
                    soundManager.playEvent(ev.type)
                    if (gameState.profile.hapticsEnabled) {
                        when (ev.type) {
                            DrivingEvent.EventType.CRASH, DrivingEvent.EventType.SCRAPE ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            DrivingEvent.EventType.SHIFT, DrivingEvent.EventType.NEAR_MISS ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            else -> Unit
                        }
                    }
                }

                if (!reportedEnd) {
                    when (next.phase) {
                        DrivingPhase.COMPLETED -> {
                            reportedEnd = true
                            onLevelCompleted(
                                levelNumber,
                                next.elapsedSeconds,
                                next.starsPreview.coerceAtLeast(1),
                                next.score,
                                next.nearMissCount,
                                next.topSpeedReachedKmh
                            )
                        }
                        DrivingPhase.FAILED_WRECKED, DrivingPhase.FAILED_TIME_UP -> {
                            reportedEnd = true
                            onLevelFailed(next.topSpeedReachedKmh)
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    val isPlayable = snapshot.phase == DrivingPhase.RUNNING || snapshot.phase == DrivingPhase.COUNTDOWN

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltObsidian)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // TOP: Live Pseudo-3D Road Canvas (approx 56% of viewport height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                RoadCanvas(
                    engine = engine,
                    snapshot = snapshot,
                    car = car,
                    paint = paint,
                    frameTick = frameTick,
                    modifier = Modifier.fillMaxSize()
                )

                // Top HUD Safe Overlay
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Level Pill
                        Surface(
                            color = AsphaltObsidian.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (levelConfig.isBoss) TachAmber else GaugeBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "LV ${levelConfig.level}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (levelConfig.isBoss) TachAmber else ClusterWhite
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = levelConfig.biome.displayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(levelConfig.biome.accentHex)
                                )
                            }
                        }

                        // Timer Pill
                        val timerUrgent = snapshot.remainingTimeSeconds < 8f
                        Surface(
                            color = AsphaltObsidian.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (timerUrgent) RacingCrimson else GaugeBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = "Time remaining",
                                    tint = if (timerUrgent) RacingCrimson else TachAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = formatRaceTime(snapshot.remainingTimeSeconds),
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (timerUrgent) RacingCrimson else ClusterWhite
                                )
                            }
                        }

                        // Pause button
                        Surface(
                            color = AsphaltObsidian.copy(alpha = 0.78f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, GaugeBorder)
                        ) {
                            IconButton(
                                onClick = { engine.pause() },
                                modifier = Modifier.testTag("pause_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Pause,
                                    contentDescription = stringResource(R.string.cd_pause_button),
                                    tint = ClusterWhite,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Progress & Integrity Bars Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Distance progress to finish
                        val distProgress = (snapshot.distanceMeters / snapshot.totalDistanceMeters.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        Column(modifier = Modifier.weight(1f)) {
                            LinearProgressIndicator(
                                progress = { distProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = ApexEmerald,
                                trackColor = AsphaltObsidian.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "${snapshot.distanceMeters.roundToInt()} / ${snapshot.totalDistanceMeters.roundToInt()} m",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClusterWhite.copy(alpha = 0.85f)
                            )
                        }

                        // Car Integrity bar
                        val hpRatio = (snapshot.integrity / 100f).coerceIn(0f, 1f)
                        val hpColor = when {
                            hpRatio > 0.55f -> ApexEmerald
                            hpRatio > 0.28f -> TachAmber
                            else -> RacingCrimson
                        }
                        Column(modifier = Modifier.width(106.dp)) {
                            LinearProgressIndicator(
                                progress = { hpRatio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = hpColor,
                                trackColor = AsphaltObsidian.copy(alpha = 0.7f)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("CAR", style = MaterialTheme.typography.labelSmall, color = ClusterMuted)
                                Text("${snapshot.integrity.roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = hpColor)
                            }
                        }
                    }

                    // Upcoming sharp turn sign
                    if (snapshot.upcomingTurnDir != 0 && snapshot.phase == DrivingPhase.RUNNING) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            color = TachAmber.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (snapshot.upcomingTurnDir < 0) Icons.Default.TurnLeft else Icons.Default.TurnRight,
                                    contentDescription = "Upcoming curve",
                                    tint = AsphaltObsidian,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (snapshot.upcomingTurnDir < 0) "CURVE LEFT" else "CURVE RIGHT",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AsphaltObsidian
                                )
                            }
                        }
                    }
                }

                // Floating Popups (NEAR MISS / IMPACT / GO!)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 72.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (popup in engine.popups) {
                        Surface(
                            color = AsphaltObsidian.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(popup.colorHex))
                        ) {
                            Text(
                                text = popup.text,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(popup.colorHex),
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Countdown 3 - 2 - 1 Overlay
                androidx.compose.animation.AnimatedVisibility(
                    visible = snapshot.phase == DrivingPhase.COUNTDOWN && snapshot.countdownValue > 0,
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    Box(
                        modifier = Modifier
                            .size(110.dp)
                            .clip(CircleShape)
                            .background(AsphaltObsidian.copy(alpha = 0.82f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = snapshot.countdownValue.toString(),
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = 62.sp),
                            color = if (snapshot.countdownValue == 1) ApexEmerald else TachAmber
                        )
                    }
                }
            }

            // BOTTOM: Realistic Dark Cockpit Dashboard & Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF0E131D), Color(0xFF080B10))
                        )
                    )
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InstrumentCluster(
                    speedKmh = snapshot.speedKmh,
                    rpmNormalized = snapshot.rpmNormalized,
                    gear = snapshot.gear,
                    speedUnit = gameState.speedUnit,
                    transmissionMode = gameState.transmissionMode,
                    headlightsOn = snapshot.headlightsOn,
                    onShiftUp = { engine.shiftUp() },
                    onShiftDown = { engine.shiftDown() },
                    onToggleLights = { lightsOn = !lightsOn },
                    onHornChange = { hornPressed = it }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(148.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (gameState.controlMode == ControlMode.WHEEL) {
                        SteeringWheelControl(
                            angleNormalized = snapshot.steeringAngle,
                            onSteeringChange = { steeringInput = it },
                            onHornPressChange = { hornPressed = it },
                            modifier = Modifier.size(144.dp)
                        )
                    } else {
                        SteeringButtonPad(
                            onSteeringChange = { steeringInput = it }
                        )
                    }

                    PedalBox(
                        gasPressed = gasPressed,
                        brakePressed = brakePressed,
                        onGasChange = { if (isPlayable) gasPressed = it else gasPressed = false },
                        onBrakeChange = { if (isPlayable) brakePressed = it else brakePressed = false }
                    )
                }
            }
        }

        // PAUSE OVERLAY
        if (snapshot.phase == DrivingPhase.PAUSED) {
            OverlayScrim {
                ResultCard(
                    title = stringResource(R.string.label_paused),
                    subtitle = "Level ${levelConfig.level} • ${levelConfig.title}",
                    accentColor = TachAmber
                ) {
                    Button(
                        onClick = { engine.resume() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("resume_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = ApexEmerald, contentColor = AsphaltObsidian)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_resume), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { runKey++ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("restart_button"),
                        border = BorderStroke(1.dp, GaugeBorder)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = ClusterWhite)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_restart), color = ClusterWhite)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onExit(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("exit_to_levels_button"),
                        border = BorderStroke(1.dp, GaugeBorder)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = ClusterMuted)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_levels), color = ClusterMuted)
                    }
                }
            }
        }

        // LEVEL COMPLETE OVERLAY
        if (snapshot.phase == DrivingPhase.COMPLETED) {
            val stars = completionResult?.starsEarned ?: snapshot.starsPreview.coerceAtLeast(1)
            val coinsAwarded = completionResult?.coinsAwarded ?: levelConfig.coinReward
            OverlayScrim {
                ResultCard(
                    title = stringResource(R.string.label_level_complete),
                    subtitle = "Level ${levelConfig.level} • ${levelConfig.title}",
                    accentColor = ApexEmerald
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = if (s <= stars) "Star earned" else "Star empty",
                                tint = if (s <= stars) TachAmber else Color(0xFF283347),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatChip("TIME", formatRaceTime(snapshot.elapsedSeconds))
                        StatChip("COINS", "+$coinsAwarded", ApexEmerald)
                        StatChip("NEAR MISS", "${snapshot.nearMissCount}")
                    }
                    Spacer(Modifier.height(18.dp))
                    if (levelNumber < 100) {
                        Button(
                            onClick = { onStartNextLevel(levelNumber + 1) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("next_level_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = ApexEmerald, contentColor = AsphaltObsidian)
                        ) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${stringResource(R.string.action_next_level)} (${levelNumber + 1})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        Text(
                            text = "ALL 100 LEVELS CLEARED!",
                            style = MaterialTheme.typography.titleLarge,
                            color = TachAmber,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { runKey++ },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("replay_level_button"),
                            border = BorderStroke(1.dp, GaugeBorder)
                        ) {
                            Text(stringResource(R.string.action_retry), color = ClusterWhite)
                        }
                        OutlinedButton(
                            onClick = { onExit(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("complete_levels_button"),
                            border = BorderStroke(1.dp, GaugeBorder)
                        ) {
                            Text(stringResource(R.string.action_levels), color = ClusterMuted)
                        }
                    }
                }
            }
        }

        // FAILED OVERLAY (Wrecked or Time Up)
        if (snapshot.phase == DrivingPhase.FAILED_WRECKED || snapshot.phase == DrivingPhase.FAILED_TIME_UP) {
            val reason = if (snapshot.phase == DrivingPhase.FAILED_WRECKED) {
                stringResource(R.string.label_wrecked)
            } else {
                stringResource(R.string.label_time_up)
            }
            OverlayScrim {
                ResultCard(
                    title = stringResource(R.string.label_level_failed),
                    subtitle = reason,
                    accentColor = RacingCrimson
                ) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        tint = RacingCrimson,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        StatChip("DIST", "${snapshot.distanceMeters.roundToInt()}m")
                        StatChip("GOAL", "${snapshot.totalDistanceMeters.roundToInt()}m")
                        StatChip("SCORE", "${snapshot.score}")
                    }
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = { runKey++ },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("retry_failed_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = RacingCrimson, contentColor = Color.White)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_retry), style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onExit(true) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fail_levels_button"),
                        border = BorderStroke(1.dp, GaugeBorder)
                    ) {
                        Text(stringResource(R.string.action_levels), color = ClusterMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayScrim(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun ResultCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp),
        color = CarbonPanel,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.8f)),
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineLarge,
                color = accentColor,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ClusterMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            content()
        }
    }
}

@Composable
private fun StatChip(label: String, value: String, valueColor: Color = ClusterWhite) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = valueColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ClusterMuted
        )
    }
}

fun formatRaceTime(seconds: Float): String {
    val safe = seconds.coerceAtLeast(0f)
    val mins = (safe / 60f).toInt()
    val secs = (safe % 60f).toInt()
    val tenths = ((safe - secs - mins * 60f) * 10f).toInt().coerceIn(0, 9)
    return "%02d:%02d.%d".format(mins, secs, tenths)
}
