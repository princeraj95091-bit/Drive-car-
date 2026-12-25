package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SpeedUnit
import com.example.data.TransmissionMode
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.BrushedTrim
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ClusterMuted
import com.example.ui.theme.ClusterWhite
import com.example.ui.theme.GaugeBorder
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.TachAmber
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

/**
 * Interactive rotating racing steering wheel with red 12-o'clock center marker
 * and automatic spring-to-center return when released.
 */
@Composable
fun SteeringWheelControl(
    angleNormalized: Float,
    onSteeringChange: (Float) -> Unit,
    onHornPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var accumulatedDrag by remember { mutableFloatStateOf(0f) }
    val wheelCd = stringResource(R.string.cd_steering_wheel)

    Box(
        modifier = modifier
            .semantics { contentDescription = wheelCd }
            .testTag("steering_wheel")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { accumulatedDrag = 0f },
                    onDragEnd = {
                        accumulatedDrag = 0f
                        onSteeringChange(0f)
                    },
                    onDragCancel = {
                        accumulatedDrag = 0f
                        onSteeringChange(0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val prev = change.previousPosition
                        val cur = change.position
                        val a1 = atan2(prev.y - cy, prev.x - cx)
                        val a2 = atan2(cur.y - cy, cur.x - cx)
                        var delta = a2 - a1
                        if (delta > PI.toFloat()) delta -= (2f * PI.toFloat())
                        if (delta < -PI.toFloat()) delta += (2f * PI.toFloat())

                        // Blend angular drag + horizontal intuitive drag for smooth mobile feel
                        val combined = delta * 0.95f + (dragAmount.x / (size.width * 0.42f)) * 0.85f
                        accumulatedDrag = (accumulatedDrag + combined).coerceIn(-1.25f, 1.25f)
                        onSteeringChange((accumulatedDrag / 1.1f).coerceIn(-1f, 1f))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = minOf(size.width, size.height) * 0.44f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val rimStroke = radius * 0.21f
            val degrees = angleNormalized * 96f

            // Subtle ambient rim shadow
            drawCircle(
                color = Color.Black.copy(alpha = 0.45f),
                radius = radius + rimStroke * 0.35f,
                center = center + Offset(0f, 6f)
            )

            rotate(degrees = degrees, pivot = center) {
                // Leather wheel rim
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF1F2735),
                            Color(0xFF333F54),
                            Color(0xFF1A212E),
                            Color(0xFF2D374A),
                            Color(0xFF1F2735)
                        ),
                        center = center
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = rimStroke)
                )

                // Inner rim stitch highlight
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = radius - rimStroke * 0.46f,
                    center = center,
                    style = Stroke(width = 1.5f)
                )

                // Red 12 o'clock centering stripe
                drawArc(
                    color = RacingCrimson,
                    startAngle = -96f,
                    sweepAngle = 12f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = rimStroke * 1.02f, cap = StrokeCap.Butt)
                )

                // 3-spoke metallic aluminum arms
                val spokeWidth = rimStroke * 0.72f
                // Left horizontal spoke
                drawLine(
                    color = Color(0xFF475569),
                    start = center,
                    end = Offset(center.x - radius + rimStroke * 0.25f, center.y + radius * 0.06f),
                    strokeWidth = spokeWidth,
                    cap = StrokeCap.Round
                )
                // Right horizontal spoke
                drawLine(
                    color = Color(0xFF475569),
                    start = center,
                    end = Offset(center.x + radius - rimStroke * 0.25f, center.y + radius * 0.06f),
                    strokeWidth = spokeWidth,
                    cap = StrokeCap.Round
                )
                // Bottom spoke
                drawLine(
                    color = Color(0xFF334155),
                    start = center,
                    end = Offset(center.x, center.y + radius - rimStroke * 0.22f),
                    strokeWidth = spokeWidth * 1.05f,
                    cap = StrokeCap.Round
                )

                // Center horn hub
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF283347), Color(0xFF10151F)),
                        center = center - Offset(4f, 4f),
                        radius = radius * 0.38f
                    ),
                    radius = radius * 0.34f,
                    center = center
                )
                drawCircle(
                    color = RacingCrimson.copy(alpha = 0.75f),
                    radius = radius * 0.31f,
                    center = center,
                    style = Stroke(width = 2.5f)
                )
                drawCircle(
                    color = RacingCrimson,
                    radius = radius * 0.08f,
                    center = center
                )
            }
        }

        // Center horn tap zone
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        onHornPressChange(true)
                        waitForUpOrCancellation()
                        onHornPressChange(false)
                    }
                }
        )
    }
}

/**
 * Alternative Left / Right steering buttons when player selects Touch Buttons mode.
 */
@Composable
fun SteeringButtonPad(
    onSteeringChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HoldSteerButton(
            isLeft = true,
            onPressed = { pressed -> onSteeringChange(if (pressed) -1f else 0f) },
            modifier = Modifier
                .size(width = 76.dp, height = 76.dp)
                .testTag("steer_left_button")
        )
        HoldSteerButton(
            isLeft = false,
            onPressed = { pressed -> onSteeringChange(if (pressed) 1f else 0f) },
            modifier = Modifier
                .size(width = 76.dp, height = 76.dp)
                .testTag("steer_right_button")
        )
    }
}

@Composable
private fun HoldSteerButton(
    isLeft: Boolean,
    onPressed: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(CarbonPanel.copy(alpha = 0.92f))
            .border(1.5.dp, GaugeBorder, RoundedCornerShape(20.dp))
            .pointerInput(isLeft) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressed(true)
                    waitForUpOrCancellation()
                    onPressed(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isLeft) Icons.AutoMirrored.Filled.KeyboardArrowLeft else Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = if (isLeft) "Steer left" else "Steer right",
            tint = ClusterWhite,
            modifier = Modifier.size(40.dp)
        )
    }
}

/**
 * Brushed metal Accelerator (Gas) and Brake/Reverse pedals with press animation.
 */
@Composable
fun PedalBox(
    gasPressed: Boolean,
    brakePressed: Boolean,
    onGasChange: (Boolean) -> Unit,
    onBrakeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val gasCd = stringResource(R.string.cd_gas_pedal)
    val brakeCd = stringResource(R.string.cd_brake_pedal)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // BRAKE pedal (wider & shorter, classic car layout)
        RealisticPedal(
            label = stringResource(R.string.label_brake),
            contentDesc = brakeCd,
            pressed = brakePressed,
            accent = RacingCrimson,
            onPressChange = onBrakeChange,
            modifier = Modifier
                .width(68.dp)
                .height(86.dp)
                .testTag("brake_pedal")
        )

        // GAS pedal (taller vertical throttle pedal)
        RealisticPedal(
            label = stringResource(R.string.label_gas),
            contentDesc = gasCd,
            pressed = gasPressed,
            accent = ApexEmerald,
            onPressChange = onGasChange,
            modifier = Modifier
                .width(72.dp)
                .height(118.dp)
                .testTag("gas_pedal")
        )
    }
}

@Composable
private fun RealisticPedal(
    label: String,
    contentDesc: String,
    pressed: Boolean,
    accent: Color,
    onPressChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val offsetY by animateDpAsState(
        targetValue = if (pressed) 6.dp else 0.dp,
        animationSpec = tween(70),
        label = "pedal_offset"
    )
    val borderColor by animateColorAsState(
        targetValue = if (pressed) accent else GaugeBorder,
        animationSpec = tween(80),
        label = "pedal_border"
    )

    Box(
        modifier = modifier
            .offset(y = offsetY)
            .semantics { contentDescription = contentDesc }
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (pressed) {
                        listOf(accent.copy(alpha = 0.42f), Color(0xFF141A24))
                    } else {
                        listOf(Color(0xFF333F54), Color(0xFF1A2230), Color(0xFF10151E))
                    }
                )
            )
            .border(2.dp, borderColor, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onPressChange(true)
                    waitForUpOrCancellation()
                    onPressChange(false)
                }
            }
            .padding(vertical = 10.dp, horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Grip rubber ribs
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (pressed) accent.copy(alpha = 0.85f) else Color(0xFF0E1219))
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.sp,
                    letterSpacing = 1.sp
                ),
                color = if (pressed) Color.White else ClusterMuted
            )
        }
    }
}

/**
 * Compact digital-analog cockpit telemetry bar (RPM arc + Speed + Gear + Utility switches).
 */
@Composable
fun InstrumentCluster(
    speedKmh: Float,
    rpmNormalized: Float,
    gear: Int,
    speedUnit: SpeedUnit,
    transmissionMode: TransmissionMode,
    headlightsOn: Boolean,
    onShiftUp: () -> Unit,
    onShiftDown: () -> Unit,
    onToggleLights: () -> Unit,
    onHornChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val displaySpeed = if (speedUnit == SpeedUnit.MPH) (speedKmh * 0.62137f).roundToInt() else speedKmh.roundToInt()
    val unitLabel = if (speedUnit == SpeedUnit.MPH) "MPH" else "KM/H"
    val gearLabel = when (gear) {
        -1 -> "R"
        0 -> "N"
        else -> gear.toString()
    }
    val rpmColor = when {
        rpmNormalized > 0.85f -> RacingCrimson
        rpmNormalized > 0.68f -> TachAmber
        else -> ApexEmerald
    }

    Surface(
        modifier = modifier,
        color = AsphaltObsidian.copy(alpha = 0.88f),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, GaugeBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Headlights + Horn column switches
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleLights,
                    modifier = Modifier.testTag("lights_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Highlight,
                        contentDescription = stringResource(R.string.cd_lights_button),
                        tint = if (headlightsOn) TachAmber else ClusterMuted,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                onHornChange(true)
                                waitForUpOrCancellation()
                                onHornChange(false)
                            }
                        }
                        .testTag("horn_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = stringResource(R.string.cd_horn_button),
                        tint = ClusterWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Center Speedometer + RPM bar
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                // RPM LED Strip
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    val litBars = (rpmNormalized * 12f).roundToInt().coerceIn(0, 12)
                    for (i in 0 until 12) {
                        val barCol = when {
                            i >= litBars -> Color(0xFF1F2838)
                            i >= 10 -> RacingCrimson
                            i >= 7 -> TachAmber
                            else -> ApexEmerald
                        }
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height(5.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(barCol)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = displaySpeed.coerceAtLeast(0).toString().padStart(3, '0'),
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = ClusterWhite
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unitLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = rpmColor,
                        modifier = Modifier.padding(bottom = 5.dp)
                    )
                }
            }

            // Gear indicator & Manual Shifter paddles
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (transmissionMode == TransmissionMode.MANUAL) {
                    IconButton(
                        onClick = onShiftDown,
                        modifier = Modifier.testTag("shift_down_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_shift_down),
                            tint = ClusterWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(BrushedTrim)
                        .border(1.5.dp, rpmColor, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = gearLabel,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp),
                            color = ClusterWhite
                        )
                    }
                }
                if (transmissionMode == TransmissionMode.MANUAL) {
                    IconButton(
                        onClick = onShiftUp,
                        modifier = Modifier.testTag("shift_up_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = stringResource(R.string.cd_shift_up),
                            tint = ApexEmerald,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                } else {
                    Text(
                        text = "AUTO",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = ClusterMuted,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }
            }
        }
    }
}
