package com.example

import com.example.data.local.TruckUpgradeEntity
import com.example.game.engine.ControlInputs
import com.example.game.engine.TruckPhysics
import com.example.game.engine.WorldTrack
import com.example.game.model.CargoType
import com.example.game.model.EnvironmentBiome
import com.example.game.model.GameCatalog
import com.example.game.model.MissionOutcome
import com.example.game.model.SteeringMode
import com.example.game.model.TimeOfDay
import com.example.game.model.TransmissionMode
import com.example.game.model.WeatherType
import org.junit.Assert.assertTrue
import org.junit.Test

class TruckPhysicsUnitTest {

    @Test
    fun heavyCargoReducesAccelerationComparedToLightCargo() {
        val truck = GameCatalog.trucks.first()
        val upgrades = TruckUpgradeEntity(truck.id)
        val trackLight = WorldTrack(EnvironmentBiome.LONG_HIGHWAY, 2000f, seed = 42L)
        val trackHeavy = WorldTrack(EnvironmentBiome.LONG_HIGHWAY, 2000f, seed = 42L)

        val lightPhysics = TruckPhysics(
            truck, upgrades, CargoType.FOOD_SUPPLIES, null, trackLight,
            WeatherType.CLEAR, TimeOfDay.DAY, TransmissionMode.AUTOMATIC, SteeringMode.BUTTONS
        )
        val heavyPhysics = TruckPhysics(
            truck, upgrades, CargoType.HEAVY_MACHINERY, null, trackHeavy,
            WeatherType.CLEAR, TimeOfDay.DAY, TransmissionMode.AUTOMATIC, SteeringMode.BUTTONS
        )

        val gas = ControlInputs(throttle = true)
        repeat(80) {
            lightPhysics.step(0.03f, gas)
            heavyPhysics.step(0.03f, gas)
        }
        assertTrue(lightPhysics.speedMs > heavyPhysics.speedMs)
    }

    @Test
    fun prolongedBrakingCausesBrakeOverheat() {
        val truck = GameCatalog.trucks.first()
        val track = WorldTrack(EnvironmentBiome.MOUNTAIN, 2000f, seed = 99L)
        val physics = TruckPhysics(
            truck, TruckUpgradeEntity(truck.id), CargoType.CEMENT_BAGS, null, track,
            WeatherType.CLEAR, TimeOfDay.DAY, TransmissionMode.AUTOMATIC, SteeringMode.BUTTONS
        )
        physics.speedMs = 18f
        val braking = ControlInputs(brake = true)
        repeat(240) {
            physics.speedMs = 16f
            physics.step(0.04f, braking)
        }
        assertTrue(physics.isBrakeOverheated || physics.brakeTempC > 180f)
    }

    @Test
    fun missionCompletesWhenReachingDestination() {
        val mission = GameCatalog.missionById(1)
        val track = WorldTrack(mission.biome, mission.distanceMeters, seed = 7L)
        val physics = TruckPhysics(
            GameCatalog.trucks.first(), TruckUpgradeEntity("bharat_1613"),
            mission.cargoType, mission, track,
            mission.weather, mission.timeOfDay, TransmissionMode.AUTOMATIC, SteeringMode.BUTTONS
        )
        physics.s = mission.distanceMeters - 10f
        physics.speedMs = 8f
        physics.step(0.02f, ControlInputs(throttle = true))
        assertTrue(physics.outcome is MissionOutcome.Completed)
    }
}
