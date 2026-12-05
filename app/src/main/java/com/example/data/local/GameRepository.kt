package com.example.data.local

import com.example.game.model.GameCatalog
import com.example.game.model.SteeringMode
import com.example.game.model.TransmissionMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.max

class GameRepository(private val dao: GameDao) {

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val upgradesFlow: Flow<Map<String, TruckUpgradeEntity>> = dao.observeUpgrades().map { list ->
        list.associateBy { it.truckId }
    }
    val missionRecordsFlow: Flow<Map<Int, MissionRecordEntity>> = dao.observeMissionRecords().map { list ->
        list.associateBy { it.missionId }
    }
    val settingsFlow: Flow<GameSettingsEntity> = dao.observeSettings().map { it ?: GameSettingsEntity() }

    suspend fun ensureSeeded() {
        if (dao.getProfileOnce() == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        for (truck in GameCatalog.trucks) {
            if (dao.getUpgradeOnce(truck.id) == null) {
                dao.upsertUpgrade(TruckUpgradeEntity(truckId = truck.id))
            }
        }
        if (dao.getSettingsOnce() == null) {
            dao.upsertSettings(GameSettingsEntity())
        }
    }

    suspend fun selectTruck(truckId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = current.unlockedTruckIdsCsv.split(",").filter { it.isNotBlank() }
        if (truckId in unlocked) {
            dao.upsertProfile(current.copy(selectedTruckId = truckId))
        }
    }

    suspend fun selectPaint(paintId: String) {
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(current.copy(selectedPaintId = paintId))
    }

    suspend fun buyTruck(truckId: String): Boolean {
        val truck = GameCatalog.truckById(truckId)
        val current = dao.getProfileOnce() ?: PlayerProfileEntity()
        val unlocked = current.unlockedTruckIdsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        if (truckId in unlocked) {
            dao.upsertProfile(current.copy(selectedTruckId = truckId))
            return true
        }
        if (current.moneyInr < truck.priceInr) return false
        unlocked.add(truckId)
        dao.upsertProfile(
            current.copy(
                moneyInr = current.moneyInr - truck.priceInr,
                unlockedTruckIdsCsv = unlocked.joinToString(","),
                selectedTruckId = truckId
            )
        )
        return true
    }

    suspend fun upgradeTruckPart(truckId: String, part: UpgradePart): Boolean {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val upgrade = dao.getUpgradeOnce(truckId) ?: TruckUpgradeEntity(truckId = truckId)
        val currentLevel = when (part) {
            UpgradePart.ENGINE -> upgrade.engineLevel
            UpgradePart.BRAKES -> upgrade.brakesLevel
            UpgradePart.SUSPENSION -> upgrade.suspensionLevel
            UpgradePart.FUEL_TANK -> upgrade.fuelTankLevel
        }
        if (currentLevel >= 5) return false
        val cost = upgradeCost(currentLevel)
        if (profile.moneyInr < cost) return false

        val updatedUpgrade = when (part) {
            UpgradePart.ENGINE -> upgrade.copy(engineLevel = currentLevel + 1)
            UpgradePart.BRAKES -> upgrade.copy(brakesLevel = currentLevel + 1)
            UpgradePart.SUSPENSION -> upgrade.copy(suspensionLevel = currentLevel + 1)
            UpgradePart.FUEL_TANK -> upgrade.copy(fuelTankLevel = currentLevel + 1)
        }
        dao.upsertUpgrade(updatedUpgrade)
        dao.upsertProfile(profile.copy(moneyInr = profile.moneyInr - cost))
        return true
    }

    suspend fun recordMissionComplete(
        missionId: Int?,
        earnedInr: Int,
        distanceKm: Float,
        elapsedSeconds: Int,
        cargoIntegrity: Float,
        stars: Int
    ) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        val completedSet = profile.completedMissionIdsCsv.split(",").filter { it.isNotBlank() }.toMutableSet()
        var nextHighest = profile.highestUnlockedMission
        if (missionId != null && missionId > 0) {
            completedSet.add(missionId.toString())
            nextHighest = max(profile.highestUnlockedMission, (missionId + 1).coerceAtMost(8))

            val existing = dao.getMissionRecordOnce(missionId)
            val updatedRecord = if (existing == null) {
                MissionRecordEntity(
                    missionId = missionId,
                    bestTimeSeconds = elapsedSeconds,
                    bestCargoIntegrity = cargoIntegrity,
                    starsEarned = stars,
                    timesCompleted = 1
                )
            } else {
                existing.copy(
                    bestTimeSeconds = minOf(existing.bestTimeSeconds, elapsedSeconds),
                    bestCargoIntegrity = max(existing.bestCargoIntegrity, cargoIntegrity),
                    starsEarned = max(existing.starsEarned, stars),
                    timesCompleted = existing.timesCompleted + 1
                )
            }
            dao.upsertMissionRecord(updatedRecord)
        }

        dao.upsertProfile(
            profile.copy(
                moneyInr = profile.moneyInr + earnedInr,
                totalDeliveries = profile.totalDeliveries + 1,
                totalDistanceKm = profile.totalDistanceKm + distanceKm,
                completedMissionIdsCsv = completedSet.joinToString(","),
                highestUnlockedMission = nextHighest
            )
        )
    }

    suspend fun addFreeRoamReward(earnedInr: Int, distanceKm: Float) {
        val profile = dao.getProfileOnce() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                moneyInr = profile.moneyInr + earnedInr,
                totalDistanceKm = profile.totalDistanceKm + distanceKm
            )
        )
    }

    suspend fun updateSettings(
        transmissionMode: TransmissionMode? = null,
        steeringMode: SteeringMode? = null,
        steeringSensitivity: Float? = null,
        soundEnabled: Boolean? = null,
        highGraphics: Boolean? = null
    ) {
        val current = dao.getSettingsOnce() ?: GameSettingsEntity()
        dao.upsertSettings(
            current.copy(
                transmissionMode = transmissionMode?.name ?: current.transmissionMode,
                steeringMode = steeringMode?.name ?: current.steeringMode,
                steeringSensitivity = steeringSensitivity ?: current.steeringSensitivity,
                soundEnabled = soundEnabled ?: current.soundEnabled,
                highGraphics = highGraphics ?: current.highGraphics
            )
        )
    }

    companion object {
        fun upgradeCost(currentLevel: Int): Int = 3500 * currentLevel
    }
}

enum class UpgradePart(val label: String, val benefit: String) {
    ENGINE("Turbo Diesel Engine", "+14% Horsepower & Hill Climb Torque"),
    BRAKES("Air-Cooled Brakes", "+18% Brake Power & Overheat Cooling"),
    SUSPENSION("Leaf-Spring & Mud Tires", "+16% Traction, Stability & Cargo Safety"),
    FUEL_TANK("Auxiliary Diesel Tank", "+40L Fuel Capacity")
}
