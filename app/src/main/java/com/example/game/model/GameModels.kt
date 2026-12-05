package com.example.game.model

import androidx.compose.ui.graphics.Color

enum class CargoType(
    val id: String,
    val displayName: String,
    val description: String,
    val weightTons: Float,
    val fragility: Float, // 0.3 (sturdy) .. 1.0 (very fragile)
    val cgHeightFactor: Float, // higher = more body roll on turns
    val fuelPenaltyFactor: Float,
    val rewardBonusMultiplier: Float,
    val primaryColorHex: Int
) {
    FOOD_SUPPLIES(
        id = "food_supplies",
        displayName = "Food Supplies",
        description = "Sacks of grain, spices & fresh produce crates",
        weightTons = 6.5f,
        fragility = 0.65f,
        cgHeightFactor = 1.0f,
        fuelPenaltyFactor = 1.05f,
        rewardBonusMultiplier = 1.0f,
        primaryColorHex = 0xFFD97706.toInt()
    ),
    AGRICULTURAL_PRODUCTS(
        id = "agricultural_products",
        displayName = "Agricultural Products",
        description = "Baled harvest produce & orchard baskets",
        weightTons = 7.5f,
        fragility = 0.70f,
        cgHeightFactor = 1.05f,
        fuelPenaltyFactor = 1.08f,
        rewardBonusMultiplier = 1.1f,
        primaryColorHex = 0xFF65A30D.toInt()
    ),
    CEMENT_BAGS(
        id = "cement_bags",
        displayName = "Cement Bags",
        description = "Heavy stacked 50kg Portland cement pallets",
        weightTons = 12.0f,
        fragility = 0.45f,
        cgHeightFactor = 1.15f,
        fuelPenaltyFactor = 1.22f,
        rewardBonusMultiplier = 1.25f,
        primaryColorHex = 0xFF94A3B8.toInt()
    ),
    WOODEN_LOGS(
        id = "wooden_logs",
        displayName = "Wooden Logs",
        description = "Chained teak timber trunks with high center of gravity",
        weightTons = 13.5f,
        fragility = 0.55f,
        cgHeightFactor = 1.32f,
        fuelPenaltyFactor = 1.26f,
        rewardBonusMultiplier = 1.30f,
        primaryColorHex = 0xFF92400E.toInt()
    ),
    CONSTRUCTION_MATERIALS(
        id = "construction_materials",
        displayName = "Construction Materials",
        description = "Bricks, rebar bundles & stone aggregate blocks",
        weightTons = 14.5f,
        fragility = 0.40f,
        cgHeightFactor = 1.12f,
        fuelPenaltyFactor = 1.28f,
        rewardBonusMultiplier = 1.32f,
        primaryColorHex = 0xFFB45309.toInt()
    ),
    STEEL_PIPES(
        id = "steel_pipes",
        displayName = "Steel Pipes",
        description = "Long industrial pipeline tubes strapped to flatbed",
        weightTons = 16.0f,
        fragility = 0.50f,
        cgHeightFactor = 1.20f,
        fuelPenaltyFactor = 1.34f,
        rewardBonusMultiplier = 1.40f,
        primaryColorHex = 0xFF64748B.toInt()
    ),
    FUEL_DRUMS(
        id = "fuel_drums",
        displayName = "Fuel Drums",
        description = "Pressurized diesel barrels — avoid sharp impacts!",
        weightTons = 11.0f,
        fragility = 0.92f,
        cgHeightFactor = 1.25f,
        fuelPenaltyFactor = 1.18f,
        rewardBonusMultiplier = 1.50f,
        primaryColorHex = 0xFFDC2626.toInt()
    ),
    HEAVY_MACHINERY(
        id = "heavy_machinery",
        displayName = "Heavy Machinery",
        description = "Bulldozer & turbine unit — extreme braking load",
        weightTons = 21.0f,
        fragility = 0.60f,
        cgHeightFactor = 1.38f,
        fuelPenaltyFactor = 1.45f,
        rewardBonusMultiplier = 1.70f,
        primaryColorHex = 0xFFEAB308.toInt()
    )
}

enum class EnvironmentBiome(
    val displayName: String,
    val subtitle: String,
    val roadWidthMeters: Float,
    val baseGrip: Float,
    val fogDensity: Float
) {
    JUNGLE("Dense Indian Jungle", "Narrow forest curves, mist & wildlife crossings", 8.2f, 0.90f, 0.015f),
    MOUNTAIN("Himalayan Ghat Pass", "Steep grades, hairpin cliffs & deep valleys", 7.8f, 0.88f, 0.011f),
    MUDDY_FOREST("Muddy Timber Trail", "Deep mud pits, slick ruts & fallen branches", 7.6f, 0.62f, 0.017f),
    DAMAGED_HIGHWAY("Broken NH Highway", "Heavy traffic, potholes, craters & roadwork", 11.2f, 0.86f, 0.006f),
    RIVER_BRIDGE("River Crossing & Bridge", "Shallow water fords & narrow wooden plank bridges", 7.4f, 0.78f, 0.010f),
    RAINY_NIGHT("Monsoon Night Route", "Pitch darkness, blinding downpour & slick asphalt", 8.8f, 0.64f, 0.024f),
    LANDSLIDE_ROUTE("Landslide Cliff Zone", "Falling boulders, collapsed lanes & sharp drops", 7.6f, 0.82f, 0.013f),
    LONG_HIGHWAY("Grand Trunk Express", "Multi-lane long haul with sparse fuel stations", 11.6f, 0.94f, 0.005f)
}

enum class WeatherType(
    val displayName: String,
    val gripMultiplier: Float,
    val visibilityMeters: Float,
    val rainIntensity: Float
) {
    CLEAR("Clear Sky", 1.0f, 220f, 0.0f),
    MISTY_FOG("Dense Mist", 0.92f, 95f, 0.0f),
    LIGHT_RAIN("Monsoon Drizzle", 0.78f, 130f, 0.45f),
    HEAVY_RAIN("Heavy Monsoon", 0.64f, 82f, 1.0f)
}

enum class TimeOfDay(
    val displayName: String,
    val ambientFactor: Float // 1.0 = bright day, 0.14 = night
) {
    DAY("Bright Day", 1.0f),
    DUSK("Golden Dusk", 0.58f),
    NIGHT("Midnight", 0.15f),
    DYNAMIC("Dynamic Cycle", 0.85f)
}

data class TruckSpec(
    val id: String,
    val name: String,
    val modelTag: String,
    val description: String,
    val priceInr: Int,
    val horsepower: Int,
    val maxCargoTons: Float,
    val topSpeedKmh: Float,
    val baseFuelCapacityLiters: Float,
    val baseBrakeCooling: Float,
    val baseSuspensionStability: Float,
    val defaultCabColorHex: Long
)

data class TruckPaintOption(
    val id: String,
    val name: String,
    val cabColor: Color,
    val accentColor: Color,
    val cabColorRgb: FloatArray,
    val accentColorRgb: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TruckPaintOption) return false
        return id == other.id
    }

    override fun hashCode(): Int = id.hashCode()
}

data class MissionSpec(
    val id: Int,
    val title: String,
    val originCity: String,
    val destinationCity: String,
    val cargoType: CargoType,
    val biome: EnvironmentBiome,
    val weather: WeatherType,
    val timeOfDay: TimeOfDay,
    val distanceMeters: Float,
    val timeLimitSeconds: Int,
    val baseRewardInr: Int,
    val difficultyStars: Int,
    val hazardsSummary: String,
    val startingFuelRatio: Float = 1.0f
)

enum class CameraMode(val label: String) {
    CHASE("Chase 3D"),
    CABIN("Cabin View"),
    HOOD("Hood Cam")
}

enum class TransmissionMode(val label: String) {
    AUTOMATIC("Automatic"),
    MANUAL("Manual (1-5/R)")
}

enum class SteeringMode(val label: String) {
    BUTTONS("L/R Buttons"),
    WHEEL("Steering Wheel")
}

enum class HazardAlertType(val message: String) {
    NONE(""),
    MUD_SLIP("MUD PATCH — REDUCE SPEED!"),
    STUCK_IN_MUD("STUCK IN DEEP MUD — FLOOR IT OR LOW GEAR!"),
    WET_SLIP("HYDROPLANING — TIRES LOSING GRIP!"),
    FALLING_ROCKS("WARNING: FALLING ROCKS AHEAD!"),
    LANDSLIDE("LANDSLIDE BLOCKAGE — STEER AROUND!"),
    BROKEN_BRIDGE("DAMAGED WOODEN BRIDGE — DRIVE SLOW!"),
    WATER_CROSSING("RIVER CROSSING — KEEP MOMENTUM STEADY!"),
    BRAKE_OVERHEAT("BRAKES OVERHEATING! ENGINE BRAKE OR RELEASE!"),
    CARGO_SHIFT("RECKLESS DRIVING! CARGO TAKING DAMAGE!"),
    WILDLIFE("ELEPHANT CROSSING — SOUND HORN [H]!"),
    LOW_FUEL("LOW FUEL — VISIT NEXT FUEL PUMP!"),
    REFUELING("REFUELING AT DIESEL STATION..."),
    REPAIRING("REPAIRING TRUCK AT GARAGE...")
}

data class MinimapNode(
    val progress: Float, // 0..1 along route
    val lateralOffsetNorm: Float, // -1..1
    val kind: MinimapNodeKind
)

enum class MinimapNodeKind {
    ROAD_CENTER, FUEL_STATION, REPAIR_GARAGE, HAZARD_ROCK, HAZARD_MUD, BRIDGE, DESTINATION
}

sealed class MissionOutcome {
    data object Active : MissionOutcome()
    data class Completed(
        val baseRewardInr: Int,
        val cargoBonusInr: Int,
        val timeBonusInr: Int,
        val totalEarnedInr: Int,
        val elapsedSeconds: Int,
        val cargoIntegrity: Float,
        val stars: Int
    ) : MissionOutcome()

    data class Failed(
        val reason: String
    ) : MissionOutcome()
}

data class HudState(
    val speedKmh: Float = 0f,
    val rpm: Float = 800f,
    val gear: Int = 1, // -1 = R, 0 = N, 1..5
    val isReverse: Boolean = false,
    val fuelLiters: Float = 180f,
    val maxFuelLiters: Float = 180f,
    val truckHealth: Float = 100f,
    val cargoHealth: Float = 100f,
    val brakeTempC: Float = 45f, // > 180 overheats
    val isBrakeOverheated: Boolean = false,
    val distanceRemainingMeters: Float = 2400f,
    val totalDistanceMeters: Float = 2400f,
    val elapsedSeconds: Float = 0f,
    val timeLimitSeconds: Int = 240,
    val destinationName: String = "Mysore Depot",
    val cargoName: String = "Food Supplies",
    val isHeadlightsOn: Boolean = false,
    val isLeftIndicatorOn: Boolean = false,
    val isRightIndicatorOn: Boolean = false,
    val isHandbrakeOn: Boolean = false,
    val isWipersOn: Boolean = false,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val transmissionMode: TransmissionMode = TransmissionMode.AUTOMATIC,
    val steeringMode: SteeringMode = SteeringMode.BUTTONS,
    val hazardAlert: HazardAlertType = HazardAlertType.NONE,
    val steeringAngleNorm: Float = 0f,
    val roadCurvatureAhead: Float = 0f,
    val playerLateralNorm: Float = 0f,
    val roadSlopeDeg: Float = 0f,
    val timeOfDayFactor: Float = 1.0f,
    val weatherType: WeatherType = WeatherType.CLEAR,
    val biome: EnvironmentBiome = EnvironmentBiome.JUNGLE,
    val minimapNodes: List<MinimapNode> = emptyList(),
    val progressRatio: Float = 0f,
    val outcome: MissionOutcome = MissionOutcome.Active,
    val isPaused: Boolean = false,
    val isFreeRoam: Boolean = false
)
