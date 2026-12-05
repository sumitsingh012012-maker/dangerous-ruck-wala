package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.MissionRecordEntity
import com.example.data.local.PlayerProfileEntity
import com.example.game.model.GameCatalog
import com.example.game.model.MissionSpec
import com.example.ui.theme.AsphaltDark
import com.example.ui.theme.CabSlate
import com.example.ui.theme.HighwayCyan
import com.example.ui.theme.JungleEmerald
import com.example.ui.theme.MarigoldAmber
import com.example.ui.theme.SaffronPrimary
import com.example.ui.theme.SteelBorder
import com.example.ui.theme.SteelCard
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MissionSelectScreen(
    profile: PlayerProfileEntity,
    records: Map<Int, MissionRecordEntity>,
    onSelectMission: (MissionSpec) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltDark)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CabSlate)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("mission_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("CAREER MISSIONS", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                Text("Complete routes to unlock tougher cargo & terrain", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
            Surface(color = SteelCard, shape = RoundedCornerShape(10.dp)) {
                Text(
                    text = "₹${profile.moneyInr}",
                    style = MaterialTheme.typography.titleMedium,
                    color = JungleEmerald,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(GameCatalog.missions, key = { it.id }) { mission ->
                val isUnlocked = mission.id <= profile.highestUnlockedMission
                val record = records[mission.id]
                MissionCard(
                    mission = mission,
                    isUnlocked = isUnlocked,
                    record = record,
                    onClick = { onSelectMission(mission) }
                )
            }
        }
    }
}

@Composable
private fun MissionCard(
    mission: MissionSpec,
    isUnlocked: Boolean,
    record: MissionRecordEntity?,
    onClick: () -> Unit
) {
    val borderColor = when {
        record != null -> JungleEmerald.copy(alpha = 0.6f)
        isUnlocked -> SaffronPrimary.copy(alpha = 0.65f)
        else -> SteelBorder
    }

    Surface(
        color = if (isUnlocked) CabSlate else CabSlate.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (isUnlocked) SaffronPrimary else SteelCard,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "MISSION ${mission.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isUnlocked) AsphaltDark else TextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Row {
                        repeat(mission.difficultyStars) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = MarigoldAmber, modifier = Modifier.size(15.dp))
                        }
                    }
                }
                Text(
                    text = "₹${mission.baseRewardInr}+",
                    style = MaterialTheme.typography.titleLarge,
                    color = JungleEmerald
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(mission.title, style = MaterialTheme.typography.titleLarge, color = if (isUnlocked) TextPrimary else TextMuted)
            Text(
                text = "${mission.originCity} → ${mission.destinationCity} • ${(mission.distanceMeters / 1000f)} km",
                style = MaterialTheme.typography.bodyMedium,
                color = HighwayCyan
            )

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoChip(mission.cargoType.displayName)
                InfoChip(mission.biome.displayName)
                InfoChip("${mission.weather.displayName} • ${mission.timeOfDay.displayName}")
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = MarigoldAmber, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(mission.hazardsSummary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (record != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = JungleEmerald, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Best: ${record.bestTimeSeconds}s • ${record.bestCargoIntegrity.toInt()}% Cargo (${record.starsEarned}★)",
                            style = MaterialTheme.typography.labelSmall,
                            color = JungleEmerald
                        )
                    }
                } else {
                    Text(
                        text = if (isUnlocked) "Time Limit: ${mission.timeLimitSeconds}s" else "Complete Mission ${mission.id - 1} to unlock",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                Button(
                    onClick = onClick,
                    enabled = isUnlocked,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaffronPrimary,
                        contentColor = AsphaltDark,
                        disabledContainerColor = SteelCard,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("mission_select_${mission.id}")
                ) {
                    Icon(
                        imageVector = if (isUnlocked) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isUnlocked) "Load Cargo" else "Locked", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun InfoChip(label: String) {
    Surface(
        color = SteelCard,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
