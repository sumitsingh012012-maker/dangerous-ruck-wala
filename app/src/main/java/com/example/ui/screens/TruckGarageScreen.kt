package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.GameRepository
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TruckUpgradeEntity
import com.example.data.local.UpgradePart
import com.example.game.model.GameCatalog
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabSlate
import com.example.ui.theme.HighwayCyan
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TruckGarageScreen(
    profile: PlayerProfileEntity,
    upgrades: Map<String, TruckUpgradeEntity>,
    onSelectTruck: (String) -> Unit,
    onBuyTruck: (String) -> Unit,
    onSelectPaint: (String) -> Unit,
    onUpgradePart: (String, UpgradePart) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val unlockedSet = profile.unlockedTruckIdsCsv.split(",").filter { it.isNotBlank() }.toSet()
    val activeTruck = GameCatalog.truckById(profile.selectedTruckId)
    val activeUpgrade = upgrades[activeTruck.id] ?: TruckUpgradeEntity(activeTruck.id)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Garage Hero Header
        Box(modifier = Modifier.fillMaxWidth().height(130.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_garage_banner),
                contentDescription = "Indian truck repair and upgrade garage",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(AsphaltDark.copy(alpha = 0.55f), AsphaltDark.copy(alpha = 0.94f))))
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("garage_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("INDIAN TRUCK GARAGE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Buy heavy fleet, customize paint & upgrade hardware", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                Surface(color = CabSlate, shape = RoundedCornerShape(10.dp)) {
                    Text(
                        text = "₹${profile.moneyInr}",
                        style = MaterialTheme.typography.titleLarge,
                        color = JungleEmerald,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Fleet Selector
            Text("SELECT OR BUY INDIAN TRUCK", style = MaterialTheme.typography.titleLarge, color = SaffronPrimary)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GameCatalog.trucks.forEach { truck ->
                    val unlocked = truck.id in unlockedSet
                    val selected = truck.id == profile.selectedTruckId
                    val canAfford = profile.moneyInr >= truck.priceInr

                    Surface(
                        color = if (selected) SteelCard else CabSlate,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, if (selected) SaffronPrimary else SteelBorder, RoundedCornerShape(14.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.LocalShipping, contentDescription = null, tint = SaffronPrimary)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(truck.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                                        Text(truck.modelTag, style = MaterialTheme.typography.labelSmall, color = HighwayCyan)
                                    }
                                }
                                Button(
                                    onClick = { if (unlocked) onSelectTruck(truck.id) else onBuyTruck(truck.id) },
                                    enabled = unlocked || canAfford,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            selected -> JungleEmerald
                                            unlocked -> SaffronPrimary
                                            canAfford -> HighwayCyan
                                            else -> SteelCard
                                        },
                                        contentColor = AsphaltDark
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("truck_action_${truck.id}")
                                ) {
                                    Text(
                                        text = when {
                                            selected -> "Equipped"
                                            unlocked -> "Select"
                                            else -> "Buy ₹${truck.priceInr}"
                                        },
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(truck.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("${truck.horsepower} HP", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                Text("Top ${truck.topSpeedKmh.toInt()} km/h", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                Text("Tank ${truck.baseFuelCapacityLiters.toInt()}L", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                                Text("Max ${truck.maxCargoTons.toInt()}t", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            // Custom Paint Livery
            Text("TRUCK LIVERY & PAINT CUSTOMIZATION", style = MaterialTheme.typography.titleLarge, color = HighwayCyan)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(GameCatalog.paints, key = { it.id }) { paint ->
                    val isSelected = paint.id == profile.selectedPaintId
                    Surface(
                        color = if (isSelected) SteelCard else CabSlate,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .border(1.5.dp, if (isSelected) paint.cabColor else SteelBorder, RoundedCornerShape(12.dp))
                            .clickable { onSelectPaint(paint.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(paint.cabColor)
                                    .border(2.dp, paint.accentColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = AsphaltDark, modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(paint.name, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        }
                    }
                }
            }

            // Mechanical Upgrades for Selected Truck
            Text("UPGRADES FOR ${activeTruck.name.uppercase()}", style = MaterialTheme.typography.titleLarge, color = SaffronPrimary)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                UpgradePart.entries.forEach { part ->
                    val level = when (part) {
                        UpgradePart.ENGINE -> activeUpgrade.engineLevel
                        UpgradePart.BRAKES -> activeUpgrade.brakesLevel
                        UpgradePart.SUSPENSION -> activeUpgrade.suspensionLevel
                        UpgradePart.FUEL_TANK -> activeUpgrade.fuelTankLevel
                    }
                    val maxed = level >= 5
                    val cost = GameRepository.upgradeCost(level)
                    val affordable = !maxed && profile.moneyInr >= cost

                    Surface(
                        color = CabSlate,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${part.label} (Lv $level/5)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(part.benefit, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Spacer(Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repeat(5) { idx ->
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (idx < level) SaffronPrimary else AsphaltDark)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Button(
                                onClick = { onUpgradePart(activeTruck.id, part) },
                                enabled = affordable,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (maxed) JungleEmerald else SaffronPrimary,
                                    contentColor = AsphaltDark,
                                    disabledContainerColor = SteelCard,
                                    disabledContentColor = TextMuted
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("upgrade_${part.name.lowercase()}")
                            ) {
                                Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (maxed) "MAX" else "₹$cost", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
