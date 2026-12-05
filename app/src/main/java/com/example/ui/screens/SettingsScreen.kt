package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.GameSettingsEntity
import com.example.game.model.SteeringMode
import com.example.game.model.TransmissionMode
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabSlate
import com.example.ui.theme.HighwayCyan
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: GameSettingsEntity,
    onUpdateSettings: (
        transmissionMode: TransmissionMode?,
        steeringMode: SteeringMode?,
        steeringSensitivity: Float?,
        soundEnabled: Boolean?,
        highGraphics: Boolean?
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val currentTrans = runCatching { TransmissionMode.valueOf(settings.transmissionMode) }.getOrDefault(TransmissionMode.AUTOMATIC)
    val currentSteer = runCatching { SteeringMode.valueOf(settings.steeringMode) }.getOrDefault(SteeringMode.BUTTONS)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CabSlate)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text("SETTINGS & CONTROLS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Configure driving physics, controls, audio & keyboard bindings", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("TRANSMISSION MODE", style = MaterialTheme.typography.titleMedium, color = SaffronPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TransmissionMode.entries.forEach { mode ->
                    val active = mode == currentTrans
                    Surface(
                        color = if (active) SaffronPrimary else CabSlate,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (active) SaffronPrimary else SteelBorder, RoundedCornerShape(12.dp))
                            .clickable { onUpdateSettings(mode, null, null, null, null) }
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (active) AsphaltDark else TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            Text("TOUCH STEERING STYLE", style = MaterialTheme.typography.titleMedium, color = HighwayCyan)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SteeringMode.entries.forEach { mode ->
                    val active = mode == currentSteer
                    Surface(
                        color = if (active) HighwayCyan else CabSlate,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (active) HighwayCyan else SteelBorder, RoundedCornerShape(12.dp))
                            .clickable { onUpdateSettings(null, mode, null, null, null) }
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (active) AsphaltDark else TextPrimary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            Surface(
                color = CabSlate,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Steering Sensitivity (${String.format("%.1fx", settings.steeringSensitivity)})",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = settings.steeringSensitivity,
                        onValueChange = { onUpdateSettings(null, null, it, null, null) },
                        valueRange = 0.6f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = SaffronPrimary, activeTrackColor = SaffronPrimary)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Diesel Engine & Road Audio", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Synthesized engine RPM, air horn, rain & gear shifts", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(
                            checked = settings.soundEnabled,
                            onCheckedChange = { onUpdateSettings(null, null, null, it, null) },
                            colors = SwitchDefaults.colors(checkedThumbColor = AsphaltDark, checkedTrackColor = SaffronPrimary)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Extended 3D Draw Distance", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Render distant forests, cliffs & traffic further ahead", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(
                            checked = settings.highGraphics,
                            onCheckedChange = { onUpdateSettings(null, null, null, null, it) },
                            colors = SwitchDefaults.colors(checkedThumbColor = AsphaltDark, checkedTrackColor = HighwayCyan)
                        )
                    }
                }
            }

            // PC / Laptop Keyboard Controls Guide
            Surface(
                color = SteelCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("PC / LAPTOP / KEYBOARD CONTROLS", style = MaterialTheme.typography.titleMedium, color = SaffronPrimary)
                    Spacer(Modifier.height(2.dp))
                    KeyRow("W / Up Arrow", "Accelerate")
                    KeyRow("S / Down Arrow", "Brake & Reverse")
                    KeyRow("A / Left Arrow", "Steer Left")
                    KeyRow("D / Right Arrow", "Steer Right")
                    KeyRow("Spacebar", "Handbrake")
                    KeyRow("H", "Sound Air Horn")
                    KeyRow("L", "Toggle Headlights")
                    KeyRow("C", "Switch 3D Camera (Chase / Cabin / Hood)")
                    KeyRow("Q / E", "Manual Gear Down / Up")
                    KeyRow("ESC", "Pause Menu")
                }
            }

            // Developer Credits
            Surface(
                color = CabSlate,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, SaffronPrimary.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("DANGEROUS TRUCK JOURNEY – INDIA", style = MaterialTheme.typography.titleMedium, color = SaffronPrimary)
                    Text("Developer: Sumit Kumar Singh", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun KeyRow(keyName: String, action: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(keyName, style = MaterialTheme.typography.labelSmall, color = HighwayCyan)
        Text(action, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}
