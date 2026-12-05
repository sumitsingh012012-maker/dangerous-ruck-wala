package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PlayerProfileEntity
import com.example.game.model.GameCatalog
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabSlate
import com.example.ui.theme.HighwayCyan
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    profile: PlayerProfileEntity,
    onCareerClick: () -> Unit,
    onFreeRoamClick: () -> Unit,
    onGarageClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val activeTruck = GameCatalog.truckById(profile.selectedTruckId)
    val activePaint = GameCatalog.paintById(profile.selectedPaintId)

    Box(modifier = Modifier.fillMaxSize().background(AsphaltDark)) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_truck),
            contentDescription = "Indian truck driving on misty mountain pass",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            AsphaltDark.copy(alpha = 0.72f),
                            AsphaltDark.copy(alpha = 0.52f),
                            AsphaltDark.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            val isWide = maxWidth > 680.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Header & Career Status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = CabSlate.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, SaffronPrimary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Verified, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.developer_credit),
                                style = MaterialTheme.typography.labelSmall,
                                color = MarigoldAmber
                            )
                        }
                    }

                    Surface(
                        color = CabSlate.copy(alpha = 0.92f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, JungleEmerald.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "₹${profile.moneyInr}",
                                style = MaterialTheme.typography.titleLarge,
                                color = JungleEmerald
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "${profile.totalDeliveries} Runs",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Title Hero Block
                Column(modifier = Modifier.widthIn(max = 640.dp)) {
                    Surface(
                        color = SaffronPrimary,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "3D HEAVY CARGO SIMULATOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = AsphaltDark,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.game_title_full),
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MarigoldAmber
                    )
                    Spacer(Modifier.height(14.dp))

                    // Active Fleet Chip
                    Surface(
                        color = SteelCard.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(activePaint.cabColor)
                            )
                            Spacer(Modifier.width(10.dp))
                            Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = activeTruck.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${activePaint.name} • ${activeTruck.horsepower} HP • Max ${activeTruck.maxCargoTons.toInt()}t",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // Action Menu Buttons
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MenuPrimaryButton(
                            title = stringResource(R.string.btn_career_missions),
                            subtitle = "8 Dangerous Routes",
                            icon = Icons.Filled.Route,
                            containerColor = SaffronPrimary,
                            contentColor = AsphaltDark,
                            tag = "btn_career_missions",
                            onClick = onCareerClick,
                            modifier = Modifier.weight(1f)
                        )
                        MenuPrimaryButton(
                            title = stringResource(R.string.btn_open_world),
                            subtitle = "Custom Biome & Weather",
                            icon = Icons.Filled.Explore,
                            containerColor = HighwayCyan,
                            contentColor = AsphaltDark,
                            tag = "btn_open_world",
                            onClick = onFreeRoamClick,
                            modifier = Modifier.weight(1f)
                        )
                        MenuSecondaryButton(
                            title = stringResource(R.string.btn_garage),
                            subtitle = "Trucks, Paint & Upgrades",
                            icon = Icons.Filled.Build,
                            tag = "btn_garage",
                            onClick = onGarageClick,
                            modifier = Modifier.weight(1f)
                        )
                        MenuSecondaryButton(
                            title = stringResource(R.string.btn_settings),
                            subtitle = "Gearbox, Controls & Audio",
                            icon = Icons.Filled.Settings,
                            tag = "btn_settings",
                            onClick = onSettingsClick,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MenuPrimaryButton(
                            title = stringResource(R.string.btn_career_missions),
                            subtitle = "8 Dangerous Indian Cargo Routes • Unlockable Fleet",
                            icon = Icons.Filled.Route,
                            containerColor = SaffronPrimary,
                            contentColor = AsphaltDark,
                            tag = "btn_career_missions",
                            onClick = onCareerClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                        MenuPrimaryButton(
                            title = stringResource(R.string.btn_open_world),
                            subtitle = "Pick Any Biome, Cargo, Weather & Day/Night Cycle",
                            icon = Icons.Filled.Explore,
                            containerColor = HighwayCyan,
                            contentColor = AsphaltDark,
                            tag = "btn_open_world",
                            onClick = onFreeRoamClick,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MenuSecondaryButton(
                                title = "Garage",
                                subtitle = "Trucks & Upgrades",
                                icon = Icons.Filled.Build,
                                tag = "btn_garage",
                                onClick = onGarageClick,
                                modifier = Modifier.weight(1f)
                            )
                            MenuSecondaryButton(
                                title = "Settings",
                                subtitle = "Controls & Audio",
                                icon = Icons.Filled.Settings,
                                tag = "btn_settings",
                                onClick = onSettingsClick,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuPrimaryButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = containerColor, contentColor = contentColor),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(68.dp).testTag(tag)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = contentColor.copy(alpha = 0.82f), maxLines = 1)
        }
    }
}

@Composable
private fun MenuSecondaryButton(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = CabSlate.copy(alpha = 0.88f),
            contentColor = TextPrimary
        ),
        border = androidx.compose.foundation.BorderStroke(1.dp, SteelBorder),
        modifier = modifier.height(64.dp).testTag(tag)
    ) {
        Icon(icon, contentDescription = null, tint = SaffronPrimary, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, maxLines = 1)
        }
    }
}
