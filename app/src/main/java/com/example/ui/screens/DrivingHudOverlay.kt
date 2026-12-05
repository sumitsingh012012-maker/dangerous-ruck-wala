package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.HazardAlertType
import com.example.game.model.HudState
import com.example.game.model.MinimapNodeKind
import com.example.game.model.MissionOutcome
import com.example.game.model.SteeringMode
import com.example.game.model.TransmissionMode
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabSlate
import com.example.ui.theme.HazardCrimson
import com.example.ui.theme.HighwayCyan
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DrivingHudOverlay(
    hud: HudState,
    playerMoneyInr: Int,
    onThrottleChanged: (Boolean) -> Unit,
    onBrakeChanged: (Boolean) -> Unit,
    onSteerLeftChanged: (Boolean) -> Unit,
    onSteerRightChanged: (Boolean) -> Unit,
    onWheelSteerDrag: (Float?) -> Unit,
    onHornChanged: (Boolean) -> Unit,
    onToggleHandbrake: () -> Unit,
    onToggleReverse: () -> Unit,
    onGearUp: () -> Unit,
    onGearDown: () -> Unit,
    onToggleHeadlights: () -> Unit,
    onToggleWipers: () -> Unit,
    onToggleLeftIndicator: () -> Unit,
    onToggleRightIndicator: () -> Unit,
    onCycleCamera: () -> Unit,
    onTogglePause: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(10.dp)
    ) {
        // TOP BAR: Minimap + Mission Telemetry + Meters + Camera/Pause
        Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Left: GPS Minimap + Biome badge
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GpsMinimap(hud = hud)
                    Surface(
                        color = CabSlate.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${hud.biome.displayName} • ${hud.weatherType.displayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = HighwayCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Center: Destination, Distance Remaining, Timer & Money
                Surface(
                    color = CabSlate.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(hud.destinationName, style = MaterialTheme.typography.labelLarge, color = SaffronPrimary)
                            val distText = if (hud.distanceRemainingMeters >= 1000f) {
                                String.format("%.2f km left", hud.distanceRemainingMeters / 1000f)
                            } else {
                                "${hud.distanceRemainingMeters.toInt()} m left"
                            }
                            Text("$distText • ${hud.cargoName}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            val timeDisplay = if (hud.isFreeRoam) {
                                formatSeconds(hud.elapsedSeconds.toInt())
                            } else {
                                formatSeconds((hud.timeLimitSeconds - hud.elapsedSeconds.toInt()).coerceAtLeast(0))
                            }
                            Text(
                                text = timeDisplay,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (!hud.isFreeRoam && hud.timeLimitSeconds - hud.elapsedSeconds < 30f) HazardCrimson else MarigoldAmber
                            )
                            Text("₹$playerMoneyInr", style = MaterialTheme.typography.labelSmall, color = JungleEmerald)
                        }
                    }
                }

                // Right: Fuel, Truck Health, Cargo Condition, Brake Temp & Action Buttons
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = CabSlate.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .border(1.dp, SteelBorder, RoundedCornerShape(10.dp))
                                .clickable { onCycleCamera() }
                                .testTag("hud_camera_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Videocam, contentDescription = "Switch camera", tint = HighwayCyan, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(hud.cameraMode.label, style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                        Surface(
                            color = CabSlate.copy(alpha = 0.9f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.border(1.dp, SteelBorder, RoundedCornerShape(10.dp))
                        ) {
                            IconButton(
                                onClick = onTogglePause,
                                modifier = Modifier.size(40.dp).testTag("hud_pause_button")
                            ) {
                                Icon(Icons.Filled.Pause, contentDescription = "Pause game", tint = TextPrimary)
                            }
                        }
                    }

                    // Telemetry Meters Card
                    Surface(
                        color = CabSlate.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.width(172.dp).border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            TelemetryBar(
                                label = "FUEL",
                                valueText = "${hud.fuelLiters.toInt()}L",
                                ratio = (hud.fuelLiters / hud.maxFuelLiters).coerceIn(0f, 1f),
                                color = if (hud.fuelLiters < hud.maxFuelLiters * 0.2f) HazardCrimson else JungleEmerald
                            )
                            TelemetryBar(
                                label = "TRUCK",
                                valueText = "${hud.truckHealth.toInt()}%",
                                ratio = (hud.truckHealth / 100f).coerceIn(0f, 1f),
                                color = if (hud.truckHealth < 35f) HazardCrimson else HighwayCyan
                            )
                            TelemetryBar(
                                label = "CARGO",
                                valueText = "${hud.cargoHealth.toInt()}%",
                                ratio = (hud.cargoHealth / 100f).coerceIn(0f, 1f),
                                color = if (hud.cargoHealth < 45f) WarningOrange else SaffronPrimary
                            )
                            TelemetryBar(
                                label = "BRAKE",
                                valueText = "${hud.brakeTempC.toInt()}°C",
                                ratio = ((hud.brakeTempC - 40f) / 190f).coerceIn(0f, 1f),
                                color = if (hud.isBrakeOverheated) HazardCrimson else MarigoldAmber
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Dynamic Hazard Alert Banner
            AnimatedVisibility(visible = hud.hazardAlert != HazardAlertType.NONE, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                val isPositive = hud.hazardAlert == HazardAlertType.REFUELING || hud.hazardAlert == HazardAlertType.REPAIRING
                Surface(
                    color = if (isPositive) JungleEmerald else HazardCrimson,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (hud.hazardAlert) {
                                HazardAlertType.REFUELING -> Icons.Filled.LocalGasStation
                                HazardAlertType.REPAIRING -> Icons.Filled.Build
                                else -> Icons.Filled.Warning
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(hud.hazardAlert.message, style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }

        // BOTTOM CONTROLS: Steering (Left), Speedometer & Utility Switches (Center), Pedals & Gearbox (Right)
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // LEFT: Steering Buttons OR Interactive Steering Wheel
            if (hud.steeringMode == SteeringMode.WHEEL) {
                SteeringWheelControl(
                    steerNorm = hud.steeringAngleNorm,
                    onSteerDrag = onWheelSteerDrag
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    HoldControlButton(
                        label = "LEFT",
                        isActive = hud.steeringAngleNorm < -0.15f,
                        activeColor = SaffronPrimary,
                        onHoldChanged = onSteerLeftChanged,
                        modifier = Modifier.size(72.dp).testTag("btn_steer_left")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Steer Left", tint = TextPrimary, modifier = Modifier.size(38.dp))
                    }
                    HoldControlButton(
                        label = "RIGHT",
                        isActive = hud.steeringAngleNorm > 0.15f,
                        activeColor = SaffronPrimary,
                        onHoldChanged = onSteerRightChanged,
                        modifier = Modifier.size(72.dp).testTag("btn_steer_right")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Steer Right", tint = TextPrimary, modifier = Modifier.size(38.dp))
                    }
                }
            }

            // CENTER: Speedometer + Indicators + Headlights/Wipers/Horn
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Utility Switch Bar
                Surface(
                    color = CabSlate.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HudIconToggle("◀", hud.isLeftIndicatorOn, MarigoldAmber, onToggleLeftIndicator)
                        HudIconToggle("HL", hud.isHeadlightsOn, MarigoldAmber, onToggleHeadlights, icon = Icons.Filled.Highlight)
                        HoldControlButton(
                            label = "HORN",
                            isActive = false,
                            activeColor = SaffronPrimary,
                            onHoldChanged = onHornChanged,
                            modifier = Modifier.size(46.dp).testTag("btn_horn")
                        ) {
                            Icon(Icons.Filled.Campaign, contentDescription = "Horn", tint = SaffronPrimary, modifier = Modifier.size(22.dp))
                        }
                        HudIconToggle("WP", hud.isWipersOn, HighwayCyan, onToggleWipers, icon = Icons.Filled.CleaningServices)
                        HudIconToggle("▶", hud.isRightIndicatorOn, MarigoldAmber, onToggleRightIndicator)
                    }
                }

                // Speedometer + Gear
                SpeedometerGauge(hud = hud)
            }

            // RIGHT: Gearbox, Handbrake, Reverse, Brake & Accelerator Pedals
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (hud.transmissionMode == TransmissionMode.MANUAL) {
                        SmallTapChip("-", SteelCard, TextPrimary, onGearDown)
                        SmallTapChip("G:${gearLabel(hud.gear)}", CabSlate, SaffronPrimary) {}
                        SmallTapChip("+", SteelCard, TextPrimary, onGearUp)
                    } else {
                        SmallTapChip(
                            label = if (hud.isReverse) "REV" else "DRIVE",
                            bg = if (hud.isReverse) WarningOrange else SteelCard,
                            fg = if (hud.isReverse) AsphaltDark else TextPrimary,
                            onClick = onToggleReverse
                        )
                    }
                    SmallTapChip(
                        label = "P-BRAKE",
                        bg = if (hud.isHandbrakeOn) HazardCrimson else SteelCard,
                        fg = TextPrimary,
                        onClick = onToggleHandbrake
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    HoldControlButton(
                        label = "BRAKE",
                        isActive = false,
                        activeColor = HazardCrimson,
                        onHoldChanged = onBrakeChanged,
                        modifier = Modifier.width(68.dp).height(84.dp).testTag("btn_brake")
                    ) {
                        Text("BRAKE", style = MaterialTheme.typography.labelLarge, color = HazardCrimson)
                    }
                    HoldControlButton(
                        label = "GAS",
                        isActive = false,
                        activeColor = JungleEmerald,
                        onHoldChanged = onThrottleChanged,
                        modifier = Modifier.width(72.dp).height(98.dp).testTag("btn_accelerate")
                    ) {
                        Text("GAS", style = MaterialTheme.typography.titleMedium, color = JungleEmerald)
                    }
                }
            }
        }

        // PAUSE MODAL
        if (hud.isPaused && hud.outcome is MissionOutcome.Active) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AsphaltDark.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = CabSlate,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .width(340.dp)
                        .border(1.5.dp, SaffronPrimary, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("JOURNEY PAUSED", style = MaterialTheme.typography.headlineMedium, color = SaffronPrimary)
                        Text("${hud.destinationName} • ${hud.cargoName}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Button(
                            onClick = onTogglePause,
                            colors = ButtonDefaults.buttonColors(containerColor = JungleEmerald, contentColor = AsphaltDark),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("pause_resume_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Resume Journey", style = MaterialTheme.typography.labelLarge)
                        }
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_restart_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = HighwayCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("Restart Route", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = onExitToMenu,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pause_exit_button")
                        ) {
                            Text("Exit to Warehouse", color = HazardCrimson)
                        }
                    }
                }
            }
        }

        // MISSION OUTCOME MODAL
        when (val outcome = hud.outcome) {
            is MissionOutcome.Completed -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(AsphaltDark.copy(alpha = 0.84f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = CabSlate,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.width(360.dp).border(2.dp, JungleEmerald, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = MarigoldAmber, modifier = Modifier.size(48.dp))
                            Text("DELIVERY COMPLETE!", style = MaterialTheme.typography.headlineMedium, color = JungleEmerald)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(3) { idx ->
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (idx < outcome.stars) MarigoldAmber else SteelCard,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text("Time: ${outcome.elapsedSeconds}s • Cargo Safety: ${outcome.cargoIntegrity.toInt()}%", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Surface(color = AsphaltDark, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    RewardRow("Base Pay", "₹${outcome.baseRewardInr}")
                                    RewardRow("Cargo Safety Bonus", "+₹${outcome.cargoBonusInr}")
                                    RewardRow("Time Bonus", "+₹${outcome.timeBonusInr}")
                                    RewardRow("TOTAL EARNED", "₹${outcome.totalEarnedInr}", highlight = true)
                                }
                            }
                            Button(
                                onClick = onExitToMenu,
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = AsphaltDark),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("outcome_continue_button")
                            ) {
                                Text("Continue", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            }
            is MissionOutcome.Failed -> {
                Box(
                    modifier = Modifier.fillMaxSize().background(AsphaltDark.copy(alpha = 0.84f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        color = CabSlate,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.width(350.dp).border(2.dp, HazardCrimson, RoundedCornerShape(20.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = HazardCrimson, modifier = Modifier.size(48.dp))
                            Text("DELIVERY FAILED", style = MaterialTheme.typography.headlineMedium, color = HazardCrimson)
                            Text(outcome.reason, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            Button(
                                onClick = onRestart,
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = AsphaltDark),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("failed_retry_button")
                            ) {
                                Text("Retry Route", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedButton(
                                onClick = onExitToMenu,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("failed_exit_button")
                            ) {
                                Text("Back to Menu", color = TextPrimary)
                            }
                        }
                    }
                }
            }
            MissionOutcome.Active -> Unit
        }
    }
}

@Composable
private fun GpsMinimap(hud: HudState) {
    Surface(
        color = CabSlate.copy(alpha = 0.88f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .size(width = 128.dp, height = 96.dp)
            .border(1.dp, HighwayCyan.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val w = size.width
            val h = size.height
            val roadPts = hud.minimapNodes.filter { it.kind == MinimapNodeKind.ROAD_CENTER }.sortedBy { it.progress }
            if (roadPts.size >= 2) {
                val path = Path()
                roadPts.forEachIndexed { idx, node ->
                    val px = w * 0.5f + node.lateralOffsetNorm * w * 0.34f
                    val py = h * (1f - node.progress)
                    if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(path, color = Color(0xFF475569), style = Stroke(width = 6f, cap = StrokeCap.Round))
            }

            // Fuel & Repair & Hazard pins
            for (node in hud.minimapNodes) {
                val py = h * (1f - node.progress)
                val px = w * 0.5f + node.lateralOffsetNorm * w * 0.32f
                when (node.kind) {
                    MinimapNodeKind.FUEL_STATION -> drawCircle(Color(0xFF10B981), radius = 4.5f, center = Offset(px, py))
                    MinimapNodeKind.REPAIR_GARAGE -> drawCircle(Color(0xFF38BDF8), radius = 4.5f, center = Offset(px, py))
                    MinimapNodeKind.HAZARD_ROCK -> drawCircle(Color(0xFFEF4444), radius = 3.5f, center = Offset(px, py))
                    MinimapNodeKind.DESTINATION -> drawCircle(Color(0xFFFFB703), radius = 6f, center = Offset(w * 0.5f, 4f))
                    else -> Unit
                }
            }

            // Player position dot
            val pyPlayer = h * (1f - hud.progressRatio)
            val pxPlayer = w * 0.5f + hud.playerLateralNorm * w * 0.2f
            drawCircle(Color(0xFFFF9933), radius = 6f, center = Offset(pxPlayer, pyPlayer))
        }
    }
}

@Composable
private fun SpeedometerGauge(hud: HudState) {
    Surface(
        color = CabSlate.copy(alpha = 0.88f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .size(width = 132.dp, height = 84.dp)
            .border(1.dp, SteelBorder, RoundedCornerShape(16.dp))
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                val arcSize = Size(size.width * 0.85f, size.height * 1.4f)
                val topLeft = Offset((size.width - arcSize.width) / 2f, 4f)
                drawArc(
                    color = Color(0xFF334155),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
                val sweep = ((hud.speedKmh / 115f).coerceIn(0f, 1f)) * 180f
                drawArc(
                    color = if (hud.speedKmh > 75f) WarningOrange else SaffronPrimary,
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = 8f, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(top = 12.dp)) {
                Text("${hud.speedKmh.toInt()}", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("KM/H • ${gearLabel(hud.gear)}", style = MaterialTheme.typography.labelSmall, color = SaffronPrimary)
            }
        }
    }
}

@Composable
private fun SteeringWheelControl(
    steerNorm: Float,
    onSteerDrag: (Float?) -> Unit
) {
    Surface(
        color = CabSlate.copy(alpha = 0.85f),
        shape = CircleShape,
        modifier = Modifier
            .size(126.dp)
            .border(2.dp, SaffronPrimary.copy(alpha = 0.7f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onSteerDrag(null) },
                    onDragCancel = { onSteerDrag(null) }
                ) { change, _ ->
                    change.consume()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val angle = atan2(change.position.x - cx, cy - change.position.y)
                    val norm = (angle / (PI.toFloat() * 0.55f)).coerceIn(-1f, 1f)
                    onSteerDrag(norm)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            rotate(steerNorm * 110f) {
                drawCircle(Color(0xFF94A3B8), style = Stroke(width = 12f))
                drawLine(Color(0xFFFF9933), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 10f)
                drawLine(Color(0xFF94A3B8), Offset(size.width / 2f, size.height / 2f), Offset(size.width / 2f, size.height), strokeWidth = 10f)
                drawCircle(Color(0xFFFF9933), radius = 12f)
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    label: String,
    isActive: Boolean,
    activeColor: Color,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        color = if (isActive) activeColor.copy(alpha = 0.35f) else CabSlate.copy(alpha = 0.86f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(1.5.dp, if (isActive) activeColor else SteelBorder, RoundedCornerShape(14.dp))
            .pointerInput(label) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onHoldChanged(true)
                    waitForUpOrCancellation()
                    onHoldChanged(false)
                }
            }
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
private fun HudIconToggle(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        color = if (active) activeColor.copy(alpha = 0.25f) else AsphaltDark,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .size(44.dp)
            .border(1.dp, if (active) activeColor else SteelBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = label, tint = if (active) activeColor else TextSecondary, modifier = Modifier.size(20.dp))
            } else {
                Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) activeColor else TextSecondary)
            }
        }
    }
}

@Composable
private fun SmallTapChip(label: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Surface(
        color = bg.copy(alpha = 0.9f),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .border(1.dp, SteelBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TelemetryBar(label: String, valueText: String, ratio: Float, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = color)
        }
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            trackColor = AsphaltDark,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
private fun RewardRow(label: String, amount: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = if (highlight) SaffronPrimary else TextSecondary)
        Text(amount, style = MaterialTheme.typography.titleMedium, color = if (highlight) JungleEmerald else TextPrimary)
    }
}

private fun gearLabel(gear: Int): String = when (gear) {
    -1 -> "R"
    0 -> "N"
    else -> gear.toString()
}

private fun formatSeconds(totalSec: Int): String {
    val m = totalSec / 60
    val s = totalSec % 60
    return String.format("%02d:%02d", m, s)
}
