package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.CargoType
import com.example.game.model.EnvironmentBiome
import com.example.game.model.GameCatalog
import com.example.game.model.MissionSpec
import com.example.game.model.TimeOfDay
import com.example.game.model.WeatherType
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
import com.example.ui.theme.WarningOrange

@Composable
fun WarehouseLoadingScreen(
    mission: MissionSpec?,
    biome: EnvironmentBiome,
    weather: WeatherType,
    timeOfDay: TimeOfDay,
    initialCargo: CargoType,
    selectedTruckId: String,
    selectedPaintId: String,
    onStartJourney: (CargoType) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val truck = GameCatalog.truckById(selectedTruckId)
    val paint = GameCatalog.paintById(selectedPaintId)
    var selectedCargo by remember { mutableStateOf(initialCargo) }
    var loadedUnits by remember { mutableIntStateOf(0) }
    val totalUnits = 4
    val isFullyLoaded = loadedUnits >= totalUnits
    val animFill by animateFloatAsState(
        targetValue = loadedUnits / totalUnits.toFloat(),
        animationSpec = spring(),
        label = "cargoLoadAnim"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Banner Header
        Box(modifier = Modifier.fillMaxWidth().height(126.dp)) {
            Image(
                painter = painterResource(id = R.drawable.img_warehouse_banner),
                contentDescription = "Cargo warehouse loading yard",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(AsphaltDark.copy(alpha = 0.65f), AsphaltDark.copy(alpha = 0.92f))))
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("warehouse_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (mission != null) "WAREHOUSE • MISSION ${mission.id}" else "WAREHOUSE • FREE DRIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SaffronPrimary
                    )
                    Text("CARGO LOADING BAY", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("${biome.displayName} • ${weather.displayName} • ${timeOfDay.displayName}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Interactive Truck Bed Loading Visualizer
            Surface(
                color = CabSlate,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SteelBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${truck.name} • Flatbed", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Text(
                            text = if (isFullyLoaded) "SECURED (${selectedCargo.weightTons}t)" else "LOADED $loadedUnits / $totalUnits UNITS",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFullyLoaded) JungleEmerald else MarigoldAmber
                        )
                    }
                    Spacer(Modifier.height(10.dp))

                    // Side-view Truck & Crane Cargo Canvas
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(115.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(AsphaltDark)
                    ) {
                        val w = size.width
                        val h = size.height
                        val groundY = h * 0.84f
                        // Ground line
                        drawLine(Color(0xFF334155), Offset(0f, groundY), Offset(w, groundY), strokeWidth = 4f)

                        // Suspension sag increases slightly with loaded cargo weight
                        val sag = animFill * (selectedCargo.weightTons / 30f) * 8f

                        // Truck Bed & Chassis
                        val bedX = w * 0.14f
                        val bedW = w * 0.48f
                        val bedY = groundY - 34f + sag
                        drawRoundRect(
                            color = Color(0xFF475569),
                            topLeft = Offset(bedX, bedY + 18f),
                            size = Size(bedW + w * 0.22f, 10f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        // Painted cargo bed sides
                        drawRoundRect(
                            color = paint.cabColor.copy(alpha = 0.85f),
                            topLeft = Offset(bedX, bedY),
                            size = Size(bedW, 20f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )

                        // Truck Cab
                        val cabX = bedX + bedW + 6f
                        val cabW = w * 0.18f
                        drawRoundRect(
                            color = paint.cabColor,
                            topLeft = Offset(cabX, bedY - 26f),
                            size = Size(cabW, 46f),
                            cornerRadius = CornerRadius(8f, 8f)
                        )
                        drawRoundRect(
                            color = Color(0xFF0EA5E9).copy(alpha = 0.45f),
                            topLeft = Offset(cabX + cabW * 0.42f, bedY - 20f),
                            size = Size(cabW * 0.48f, 18f),
                            cornerRadius = CornerRadius(4f, 4f)
                        )
                        // Wheels
                        for (wx in listOf(bedX + bedW * 0.18f, bedX + bedW * 0.45f, cabX + cabW * 0.55f)) {
                            drawCircle(Color(0xFF1E293B), radius = 14f, center = Offset(wx, groundY - 12f))
                            drawCircle(Color(0xFF94A3B8), radius = 6f, center = Offset(wx, groundY - 12f))
                        }

                        // Loaded Cargo Units stacked on bed
                        val cargoColor = Color(selectedCargo.primaryColorHex)
                        val unitW = (bedW - 18f) / totalUnits
                        for (u in 0 until loadedUnits) {
                            val ux = bedX + 6f + u * (unitW + 2f)
                            drawRoundRect(
                                color = cargoColor,
                                topLeft = Offset(ux, bedY - 26f),
                                size = Size(unitW - 4f, 26f),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { if (loadedUnits < totalUnits) loadedUnits++ },
                            enabled = !isFullyLoaded,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("load_one_unit_button")
                        ) {
                            Icon(Icons.Filled.Inventory, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Crane Load (+1)")
                        }
                        Button(
                            onClick = { loadedUnits = totalUnits },
                            enabled = !isFullyLoaded,
                            colors = ButtonDefaults.buttonColors(containerColor = HighwayCyan, contentColor = AsphaltDark),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("load_all_cargo_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isFullyLoaded) "All Loaded" else "Load Full Truck")
                        }
                    }
                }
            }

            // Cargo Weight & Physics Impact Panel
            Surface(
                color = CabSlate,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, SteelBorder, RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CARGO PHYSICS IMPACT • ${selectedCargo.displayName.uppercase()}", style = MaterialTheme.typography.titleMedium, color = SaffronPrimary)
                    Text(selectedCargo.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    ImpactBar("Weight Load", (selectedCargo.weightTons / 25f).coerceIn(0.1f, 1f), "${selectedCargo.weightTons} Tons", SaffronPrimary)
                    ImpactBar("Braking & Heat Load", (selectedCargo.weightTons / 24f).coerceIn(0.1f, 1f), if (selectedCargo.weightTons > 14f) "Heavy" else "Moderate", WarningOrange)
                    ImpactBar("Fuel Burn Penalty", ((selectedCargo.fuelPenaltyFactor - 0.9f) / 0.6f).coerceIn(0.1f, 1f), "+${((selectedCargo.fuelPenaltyFactor - 1f) * 100).toInt()}%", HighwayCyan)
                    ImpactBar("Corner Roll & Fragility", (selectedCargo.fragility).coerceIn(0.2f, 1f), if (selectedCargo.fragility > 0.7f) "Fragile" else "Standard", MarigoldAmber)
                }
            }

            // Cargo Selector (All 8 Cargo Types!)
            Text(
                text = if (mission != null) "MISSION CARGO MANIFEST (LOCKED TO CONTRACT)" else "CHOOSE CARGO TYPE (ALL 8 GOODS)",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CargoType.entries.forEach { cargo ->
                    val isSelected = cargo == selectedCargo
                    val selectable = mission == null || cargo == mission.cargoType
                    Surface(
                        color = if (isSelected) SteelCard else CabSlate.copy(alpha = if (selectable) 0.9f else 0.4f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) SaffronPrimary else SteelBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable(enabled = selectable) {
                                selectedCargo = cargo
                                loadedUnits = 0
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(cargo.primaryColorHex))
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(cargo.displayName, style = MaterialTheme.typography.titleMedium, color = if (selectable) TextPrimary else TextSecondary)
                                    Text("${cargo.weightTons}t • ${cargo.description}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                            Text(
                                text = "x${cargo.rewardBonusMultiplier}",
                                style = MaterialTheme.typography.labelSmall,
                                color = JungleEmerald
                            )
                        }
                    }
                }
            }
        }

        // Bottom Dispatch CTA
        Surface(color = CabSlate, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onStartJourney(selectedCargo) },
                enabled = isFullyLoaded,
                colors = ButtonDefaults.buttonColors(
                    containerColor = JungleEmerald,
                    contentColor = AsphaltDark,
                    disabledContainerColor = SteelCard,
                    disabledContentColor = TextSecondary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(56.dp)
                    .testTag("start_journey_button")
            ) {
                Icon(if (isFullyLoaded) Icons.Filled.PlayArrow else Icons.Filled.LocalShipping, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (isFullyLoaded) "Start Delivery Journey" else "Load Cargo Onto Truck First",
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

@Composable
private fun ImpactBar(label: String, ratio: Float, valueText: String, color: Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(valueText, style = MaterialTheme.typography.labelSmall, color = color)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio },
            color = color,
            trackColor = AsphaltDark,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
        )
    }
}
