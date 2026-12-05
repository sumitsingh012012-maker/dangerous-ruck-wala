package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.GameScreen
import com.example.ui.GameViewModel
import com.example.ui.screens.DrivingScreen
import com.example.ui.screens.FreeRoamSetupScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MissionSelectScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TruckGarageScreen
import com.example.ui.screens.WarehouseLoadingScreen
import com.example.ui.theme.DangerousTruckTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DangerousTruckTheme {
                val vm: GameViewModel = viewModel()
                val screen by vm.screen.collectAsStateWithLifecycle()
                val profile by vm.profile.collectAsStateWithLifecycle()
                val upgrades by vm.upgrades.collectAsStateWithLifecycle()
                val records by vm.missionRecords.collectAsStateWithLifecycle()
                val settings by vm.settings.collectAsStateWithLifecycle()

                when (val s = screen) {
                    GameScreen.MainMenu -> {
                        MainMenuScreen(
                            profile = profile,
                            onCareerClick = { vm.navigateTo(GameScreen.MissionSelect) },
                            onFreeRoamClick = { vm.navigateTo(GameScreen.FreeRoamSetup) },
                            onGarageClick = { vm.navigateTo(GameScreen.TruckGarage) },
                            onSettingsClick = { vm.navigateTo(GameScreen.Settings) }
                        )
                    }
                    GameScreen.MissionSelect -> {
                        MissionSelectScreen(
                            profile = profile,
                            records = records,
                            onSelectMission = { vm.openMissionWarehouse(it) },
                            onBack = { vm.navigateBack() }
                        )
                    }
                    GameScreen.FreeRoamSetup -> {
                        FreeRoamSetupScreen(
                            onProceedToWarehouse = { biome, weather, tod ->
                                vm.openFreeRoamWarehouse(biome, weather, tod)
                            },
                            onBack = { vm.navigateBack() }
                        )
                    }
                    is GameScreen.WarehouseLoading -> {
                        WarehouseLoadingScreen(
                            mission = s.mission,
                            biome = s.biome,
                            weather = s.weather,
                            timeOfDay = s.timeOfDay,
                            initialCargo = s.initialCargo,
                            selectedTruckId = profile.selectedTruckId,
                            selectedPaintId = profile.selectedPaintId,
                            onStartJourney = { cargo ->
                                vm.launchDrivingSession(
                                    mission = s.mission,
                                    cargo = cargo,
                                    biome = s.biome,
                                    weather = s.weather,
                                    timeOfDay = s.timeOfDay
                                )
                            },
                            onBack = { vm.navigateBack() }
                        )
                    }
                    GameScreen.TruckGarage -> {
                        TruckGarageScreen(
                            profile = profile,
                            upgrades = upgrades,
                            onSelectTruck = vm::selectTruck,
                            onBuyTruck = vm::buyTruck,
                            onSelectPaint = vm::selectPaint,
                            onUpgradePart = vm::upgradePart,
                            onBack = { vm.navigateBack() }
                        )
                    }
                    GameScreen.Settings -> {
                        SettingsScreen(
                            settings = settings,
                            onUpdateSettings = vm::updateSettings,
                            onBack = { vm.navigateBack() }
                        )
                    }
                    is GameScreen.Driving -> {
                        DrivingScreen(
                            sessionId = s.sessionId,
                            mission = s.mission,
                            cargo = s.cargo,
                            biome = s.biome,
                            weather = s.weather,
                            timeOfDay = s.timeOfDay,
                            profile = profile,
                            upgrades = upgrades,
                            settings = settings,
                            onMissionCompleted = vm::recordMissionCompleted,
                            onRestart = vm::restartCurrentDriving,
                            onExitToMenu = { vm.navigateBack() }
                        )
                    }
                }
            }
        }
    }
}
