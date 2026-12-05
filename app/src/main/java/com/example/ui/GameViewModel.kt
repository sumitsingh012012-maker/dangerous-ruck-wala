package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.GameDatabase
import com.example.data.local.GameRepository
import com.example.data.local.GameSettingsEntity
import com.example.data.local.MissionRecordEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TruckUpgradeEntity
import com.example.data.local.UpgradePart
import com.example.game.model.CargoType
import com.example.game.model.EnvironmentBiome
import com.example.game.model.MissionSpec
import com.example.game.model.SteeringMode
import com.example.game.model.TimeOfDay
import com.example.game.model.TransmissionMode
import com.example.game.model.WeatherType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface GameScreen {
    data object MainMenu : GameScreen
    data object MissionSelect : GameScreen
    data object FreeRoamSetup : GameScreen
    data class WarehouseLoading(
        val mission: MissionSpec?,
        val biome: EnvironmentBiome,
        val weather: WeatherType,
        val timeOfDay: TimeOfDay,
        val initialCargo: CargoType
    ) : GameScreen
    data object TruckGarage : GameScreen
    data object Settings : GameScreen
    data class Driving(
        val sessionId: Int,
        val mission: MissionSpec?,
        val cargo: CargoType,
        val biome: EnvironmentBiome,
        val weather: WeatherType,
        val timeOfDay: TimeOfDay
    ) : GameScreen
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GameRepository(GameDatabase.getInstance(application).gameDao())

    val profile: StateFlow<PlayerProfileEntity> = repo.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val upgrades: StateFlow<Map<String, TruckUpgradeEntity>> = repo.upgradesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val missionRecords: StateFlow<Map<Int, MissionRecordEntity>> = repo.missionRecordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val settings: StateFlow<GameSettingsEntity> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettingsEntity())

    private val _screen = MutableStateFlow<GameScreen>(GameScreen.MainMenu)
    val screen: StateFlow<GameScreen> = _screen.asStateFlow()

    private var nextSessionId = 1

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    fun navigateTo(target: GameScreen) {
        _screen.value = target
    }

    fun navigateBack() {
        _screen.value = when (val cur = _screen.value) {
            is GameScreen.MainMenu -> GameScreen.MainMenu
            is GameScreen.MissionSelect,
            is GameScreen.FreeRoamSetup,
            is GameScreen.TruckGarage,
            is GameScreen.Settings -> GameScreen.MainMenu
            is GameScreen.WarehouseLoading -> if (cur.mission != null) GameScreen.MissionSelect else GameScreen.FreeRoamSetup
            is GameScreen.Driving -> if (cur.mission != null) GameScreen.MissionSelect else GameScreen.MainMenu
        }
    }

    fun openMissionWarehouse(mission: MissionSpec) {
        _screen.value = GameScreen.WarehouseLoading(
            mission = mission,
            biome = mission.biome,
            weather = mission.weather,
            timeOfDay = mission.timeOfDay,
            initialCargo = mission.cargoType
        )
    }

    fun openFreeRoamWarehouse(biome: EnvironmentBiome, weather: WeatherType, timeOfDay: TimeOfDay) {
        _screen.value = GameScreen.WarehouseLoading(
            mission = null,
            biome = biome,
            weather = weather,
            timeOfDay = timeOfDay,
            initialCargo = CargoType.FOOD_SUPPLIES
        )
    }

    fun launchDrivingSession(
        mission: MissionSpec?,
        cargo: CargoType,
        biome: EnvironmentBiome,
        weather: WeatherType,
        timeOfDay: TimeOfDay
    ) {
        _screen.value = GameScreen.Driving(
            sessionId = nextSessionId++,
            mission = mission,
            cargo = cargo,
            biome = biome,
            weather = weather,
            timeOfDay = timeOfDay
        )
    }

    fun restartCurrentDriving() {
        val cur = _screen.value as? GameScreen.Driving ?: return
        _screen.value = cur.copy(sessionId = nextSessionId++)
    }

    fun selectTruck(truckId: String) {
        viewModelScope.launch { repo.selectTruck(truckId) }
    }

    fun buyTruck(truckId: String) {
        viewModelScope.launch { repo.buyTruck(truckId) }
    }

    fun selectPaint(paintId: String) {
        viewModelScope.launch { repo.selectPaint(paintId) }
    }

    fun upgradePart(truckId: String, part: UpgradePart) {
        viewModelScope.launch { repo.upgradeTruckPart(truckId, part) }
    }

    fun recordMissionCompleted(
        missionId: Int?,
        earnedInr: Int,
        distanceKm: Float,
        elapsedSeconds: Int,
        cargoIntegrity: Float,
        stars: Int
    ) {
        viewModelScope.launch {
            repo.recordMissionComplete(missionId, earnedInr, distanceKm, elapsedSeconds, cargoIntegrity, stars)
        }
    }

    fun updateSettings(
        transmissionMode: TransmissionMode? = null,
        steeringMode: SteeringMode? = null,
        steeringSensitivity: Float? = null,
        soundEnabled: Boolean? = null,
        highGraphics: Boolean? = null
    ) {
        viewModelScope.launch {
            repo.updateSettings(transmissionMode, steeringMode, steeringSensitivity, soundEnabled, highGraphics)
        }
    }
}
