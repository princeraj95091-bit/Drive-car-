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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ControlMode
import com.example.data.GameSnapshotState
import com.example.data.SpeedUnit
import com.example.data.TransmissionMode
import com.example.ui.theme.ApexEmerald
import com.example.ui.theme.AsphaltObsidian
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ClusterMuted
import com.example.ui.theme.ClusterWhite
import com.example.ui.theme.GaugeBorder
import com.example.ui.theme.RacingCrimson
import com.example.ui.theme.TachAmber

@Composable
fun SettingsScreen(
    gameState: GameSnapshotState,
    onControlModeChange: (ControlMode) -> Unit,
    onTransmissionModeChange: (TransmissionMode) -> Unit,
    onSpeedUnitChange: (SpeedUnit) -> Unit,
    onSoundChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    var confirmReset by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AsphaltObsidian),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.label_settings_title).uppercase(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = ClusterWhite
                    )
                    Text(
                        text = "Customize cockpit feel, controls, and feedback",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClusterMuted
                    )
                }
            }

            // Steering Control Mode
            item {
                SettingGroupCard(title = stringResource(R.string.label_control_mode)) {
                    SegmentedChoiceRow(
                        options = listOf(
                            ControlMode.WHEEL to stringResource(R.string.label_steering_wheel),
                            ControlMode.BUTTONS to stringResource(R.string.label_touch_buttons)
                        ),
                        selected = gameState.controlMode,
                        onSelect = onControlModeChange,
                        accent = ApexEmerald
                    )
                }
            }

            // Transmission Mode
            item {
                SettingGroupCard(title = stringResource(R.string.label_transmission)) {
                    SegmentedChoiceRow(
                        options = listOf(
                            TransmissionMode.AUTO to stringResource(R.string.label_auto),
                            TransmissionMode.MANUAL to stringResource(R.string.label_manual)
                        ),
                        selected = gameState.transmissionMode,
                        onSelect = onTransmissionModeChange,
                        accent = TachAmber
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (gameState.transmissionMode == TransmissionMode.MANUAL) {
                            "Use the ↑ / ↓ paddles beside the gear box to shift R / N / 1–6 yourself."
                        } else {
                            "Car shifts smoothly through gears 1–6 automatically as RPM climbs."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClusterMuted
                    )
                }
            }

            // Speedometer Unit
            item {
                SettingGroupCard(title = stringResource(R.string.label_speed_unit)) {
                    SegmentedChoiceRow(
                        options = listOf(
                            SpeedUnit.KMH to "KM/H",
                            SpeedUnit.MPH to "MPH"
                        ),
                        selected = gameState.speedUnit,
                        onSelect = onSpeedUnitChange,
                        accent = Color(0xFF38BDF8)
                    )
                }
            }

            // Feedback Toggles
            item {
                SettingGroupCard(title = "AUDIO & FEEL") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.label_sound_fx), style = MaterialTheme.typography.titleMedium, color = ClusterWhite)
                            Text("Synthesized engine purr, horn & impact effects", style = MaterialTheme.typography.bodyMedium, color = ClusterMuted)
                        }
                        Switch(
                            checked = gameState.profile.soundEnabled,
                            onCheckedChange = onSoundChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AsphaltObsidian,
                                checkedTrackColor = ApexEmerald
                            ),
                            modifier = Modifier.testTag("sound_switch")
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.label_haptics), style = MaterialTheme.typography.titleMedium, color = ClusterWhite)
                            Text("Subtle vibrations on gear shifts, near-misses & crashes", style = MaterialTheme.typography.bodyMedium, color = ClusterMuted)
                        }
                        Switch(
                            checked = gameState.profile.hapticsEnabled,
                            onCheckedChange = onHapticsChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = AsphaltObsidian,
                                checkedTrackColor = ApexEmerald
                            ),
                            modifier = Modifier.testTag("haptics_switch")
                        )
                    }
                }
            }

            // Reset Local Progress
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = CarbonPanel,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, RacingCrimson.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("LOCAL SAVE DATA", style = MaterialTheme.typography.labelLarge, color = RacingCrimson)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "All 100 levels, stars, best times, coins, and unlocked cars are saved offline on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClusterMuted
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { confirmReset = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("reset_progress_button"),
                            border = BorderStroke(1.dp, RacingCrimson.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RacingCrimson)
                        ) {
                            Icon(Icons.Default.DeleteForever, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.label_reset_progress), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = CarbonPanel,
            title = { Text(stringResource(R.string.label_reset_confirm_title), color = ClusterWhite) },
            text = { Text(stringResource(R.string.label_reset_confirm_body), color = ClusterMuted) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmReset = false
                        onResetProgress()
                    },
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text(stringResource(R.string.action_reset), color = RacingCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(stringResource(R.string.action_cancel), color = ClusterMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = CarbonPanel,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, GaugeBorder)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = ClusterMuted)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun <T> SegmentedChoiceRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AsphaltObsidian)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for ((value, label) in options) {
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) accent else Color.Transparent)
                    .clickable { onSelect(value) }
                    .testTag("setting_option_${label.lowercase().replace(" ", "_").replace("/", "")}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) AsphaltObsidian else ClusterMuted,
                    maxLines = 1
                )
            }
        }
    }
}
