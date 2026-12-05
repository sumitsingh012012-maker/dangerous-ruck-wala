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
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.model.EnvironmentBiome
import com.example.game.model.TimeOfDay
import com.example.game.model.WeatherType
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabSlate
import com.example.ui.theme.HighwayCyan
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FreeRoamSetupScreen(
    onProceedToWarehouse: (EnvironmentBiome, WeatherType, TimeOfDay) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedBiome by remember { mutableStateOf(EnvironmentBiome.JUNGLE) }
    var selectedWeather by remember { mutableStateOf(WeatherType.CLEAR) }
    var selectedTime by remember { mutableStateOf(TimeOfDay.DYNAMIC) }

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
            IconButton(onClick = onBack, modifier = Modifier.testTag("freeroam_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Column {
                Text("OPEN-WORLD FREE DRIVE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Configure terrain, monsoon weather & day-night cycle", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text("SELECT INDIAN TERRAIN", style = MaterialTheme.typography.titleLarge, color = SaffronPrimary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EnvironmentBiome.entries.forEach { biome ->
                    val active = biome == selectedBiome
                    Surface(
                        color = if (active) SteelCard else CabSlate,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.5.dp, if (active) SaffronPrimary else SteelBorder, RoundedCornerShape(12.dp))
                            .clickable { selectedBiome = biome }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(biome.displayName, style = MaterialTheme.typography.titleMedium, color = if (active) SaffronPrimary else TextPrimary)
                            Text(biome.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }
            }

            Text("WEATHER CONDITION", style = MaterialTheme.typography.titleLarge, color = HighwayCyan)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherType.entries.forEach { w ->
                    val active = w == selectedWeather
                    Surface(
                        color = if (active) HighwayCyan else CabSlate,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (active) HighwayCyan else SteelBorder, RoundedCornerShape(10.dp))
                            .clickable { selectedWeather = w }
                    ) {
                        Text(
                            text = w.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) AsphaltDark else TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                    }
                }
            }

            Text("TIME OF DAY", style = MaterialTheme.typography.titleLarge, color = SaffronPrimary)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TimeOfDay.entries.forEach { t ->
                    val active = t == selectedTime
                    Surface(
                        color = if (active) SaffronPrimary else CabSlate,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, if (active) SaffronPrimary else SteelBorder, RoundedCornerShape(10.dp))
                            .clickable { selectedTime = t }
                    ) {
                        Text(
                            text = t.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) AsphaltDark else TextPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        Surface(color = CabSlate, modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { onProceedToWarehouse(selectedBiome, selectedWeather, selectedTime) },
                colors = ButtonDefaults.buttonColors(containerColor = SaffronPrimary, contentColor = AsphaltDark),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(56.dp)
                    .testTag("freeroam_to_warehouse_button")
            ) {
                Icon(Icons.Filled.LocalShipping, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Go to Cargo Warehouse", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
