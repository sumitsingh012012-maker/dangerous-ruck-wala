package com.example.game.model

import androidx.compose.ui.graphics.Color

object GameCatalog {

    val trucks: List<TruckSpec> = listOf(
        TruckSpec(
            id = "bharat_1613",
            name = "Bharat Hauler 1613",
            modelTag = "4x2 • 160 HP • Starter",
            description = "Dependable Indian highway workhorse with classic cabin bells & marigold bumper.",
            priceInr = 0,
            horsepower = 165,
            maxCargoTons = 14f,
            topSpeedKmh = 88f,
            baseFuelCapacityLiters = 180f,
            baseBrakeCooling = 1.0f,
            baseSuspensionStability = 1.0f,
            defaultCabColorHex = 0xFFFF9933
        ),
        TruckSpec(
            id = "deccan_2518",
            name = "Deccan Titan 2518",
            modelTag = "6x2 • 225 HP • All-Terrain",
            description = "High-clearance jungle and mud crawler built for Western Ghats timber routes.",
            priceInr = 14000,
            horsepower = 225,
            maxCargoTons = 20f,
            topSpeedKmh = 96f,
            baseFuelCapacityLiters = 240f,
            baseBrakeCooling = 1.15f,
            baseSuspensionStability = 1.22f,
            defaultCabColorHex = 0xFF0284C7
        ),
        TruckSpec(
            id = "himalaya_3520",
            name = "Himalaya King 3520",
            modelTag = "6x4 • 295 HP • Mountain Torque",
            description = "Twin-drive axle beast engineered for steep Ladakh passes and heavy machinery.",
            priceInr = 32000,
            horsepower = 295,
            maxCargoTons = 26f,
            topSpeedKmh = 104f,
            baseFuelCapacityLiters = 300f,
            baseBrakeCooling = 1.32f,
            baseSuspensionStability = 1.38f,
            defaultCabColorHex = 0xFF059669
        ),
        TruckSpec(
            id = "ghat_4928",
            name = "Ghat Commander 4928",
            modelTag = "8x4 • 380 HP • Heavy Flagship",
            description = "Armored long-haul flagship with massive air-cooled brakes and 380L diesel tank.",
            priceInr = 65000,
            horsepower = 380,
            maxCargoTons = 34f,
            topSpeedKmh = 115f,
            baseFuelCapacityLiters = 380f,
            baseBrakeCooling = 1.55f,
            baseSuspensionStability = 1.55f,
            defaultCabColorHex = 0xFFDC2626
        )
    )

    val paints: List<TruckPaintOption> = listOf(
        TruckPaintOption(
            id = "saffron_gold",
            name = "Saffron Marigold",
            cabColor = Color(0xFFFF8C1A),
            accentColor = Color(0xFFFFD166),
            cabColorRgb = floatArrayOf(1.0f, 0.55f, 0.10f),
            accentColorRgb = floatArrayOf(1.0f, 0.82f, 0.35f)
        ),
        TruckPaintOption(
            id = "peacock_blue",
            name = "Peacock Highway",
            cabColor = Color(0xFF0284C7),
            accentColor = Color(0xFFFACC15),
            cabColorRgb = floatArrayOf(0.05f, 0.52f, 0.78f),
            accentColorRgb = floatArrayOf(0.98f, 0.80f, 0.12f)
        ),
        TruckPaintOption(
            id = "himalaya_green",
            name = "Nilgiri Emerald",
            cabColor = Color(0xFF059669),
            accentColor = Color(0xFFFF9F1C),
            cabColorRgb = floatArrayOf(0.04f, 0.59f, 0.41f),
            accentColorRgb = floatArrayOf(1.0f, 0.62f, 0.11f)
        ),
        TruckPaintOption(
            id = "crimson_express",
            name = "Deccan Crimson",
            cabColor = Color(0xFFDC2626),
            accentColor = Color(0xFFFDE047),
            cabColorRgb = floatArrayOf(0.86f, 0.15f, 0.15f),
            accentColorRgb = floatArrayOf(0.99f, 0.88f, 0.28f)
        ),
        TruckPaintOption(
            id = "jaipur_royal",
            name = "Jaipur Royal",
            cabColor = Color(0xFF9333EA),
            accentColor = Color(0xFFFBBF24),
            cabColorRgb = floatArrayOf(0.58f, 0.20f, 0.92f),
            accentColorRgb = floatArrayOf(0.98f, 0.75f, 0.14f)
        ),
        TruckPaintOption(
            id = "obsidian_chrome",
            name = "Midnight Steel",
            cabColor = Color(0xFF334155),
            accentColor = Color(0xFF38BDF8),
            cabColorRgb = floatArrayOf(0.22f, 0.28f, 0.36f),
            accentColorRgb = floatArrayOf(0.22f, 0.74f, 0.97f)
        )
    )

    val missions: List<MissionSpec> = listOf(
        MissionSpec(
            id = 1,
            title = "Jungle Dawn Supply Run",
            originCity = "Coorg Warehouse",
            destinationCity = "Bandipur Market",
            cargoType = CargoType.FOOD_SUPPLIES,
            biome = EnvironmentBiome.JUNGLE,
            weather = WeatherType.MISTY_FOG,
            timeOfDay = TimeOfDay.DAY,
            distanceMeters = 1800f,
            timeLimitSeconds = 180,
            baseRewardInr = 6500,
            difficultyStars = 1,
            hazardsSummary = "Dense mist, narrow jungle bends, elephant crossings"
        ),
        MissionSpec(
            id = 2,
            title = "Ghat Cement Ascent",
            originCity = "Shimla Yard",
            destinationCity = "Kinnaur Dam Site",
            cargoType = CargoType.CEMENT_BAGS,
            biome = EnvironmentBiome.MOUNTAIN,
            weather = WeatherType.CLEAR,
            timeOfDay = TimeOfDay.DUSK,
            distanceMeters = 2200f,
            timeLimitSeconds = 210,
            baseRewardInr = 9500,
            difficultyStars = 2,
            hazardsSummary = "Steep grades, sharp cliff turns, brake overheating"
        ),
        MissionSpec(
            id = 3,
            title = "Monsoon Timber Haul",
            originCity = "Wayanad Saw Mill",
            destinationCity = "Nilgiri Depot",
            cargoType = CargoType.WOODEN_LOGS,
            biome = EnvironmentBiome.MUDDY_FOREST,
            weather = WeatherType.LIGHT_RAIN,
            timeOfDay = TimeOfDay.DAY,
            distanceMeters = 2350f,
            timeLimitSeconds = 225,
            baseRewardInr = 12000,
            difficultyStars = 3,
            hazardsSummary = "Deep mud pits, wheel spin, high center-of-gravity roll"
        ),
        MissionSpec(
            id = 4,
            title = "Broken Highway Heavy Load",
            originCity = "Pune Freight Hub",
            destinationCity = "Nagpur Plant",
            cargoType = CargoType.HEAVY_MACHINERY,
            biome = EnvironmentBiome.DAMAGED_HIGHWAY,
            weather = WeatherType.CLEAR,
            timeOfDay = TimeOfDay.DAY,
            distanceMeters = 2600f,
            timeLimitSeconds = 230,
            baseRewardInr = 15500,
            difficultyStars = 3,
            hazardsSummary = "21-ton load, deep craters, oncoming highway buses & trucks"
        ),
        MissionSpec(
            id = 5,
            title = "River Bridge Timber Crossing",
            originCity = "Assam Ferry Yard",
            destinationCity = "Kaziranga Outpost",
            cargoType = CargoType.CONSTRUCTION_MATERIALS,
            biome = EnvironmentBiome.RIVER_BRIDGE,
            weather = WeatherType.LIGHT_RAIN,
            timeOfDay = TimeOfDay.DUSK,
            distanceMeters = 2500f,
            timeLimitSeconds = 230,
            baseRewardInr = 18000,
            difficultyStars = 4,
            hazardsSummary = "Flooded river fords, swaying narrow wooden bridges"
        ),
        MissionSpec(
            id = 6,
            title = "Midnight Monsoon Express",
            originCity = "Mumbai Docks",
            destinationCity = "Lonavala Terminal",
            cargoType = CargoType.FUEL_DRUMS,
            biome = EnvironmentBiome.RAINY_NIGHT,
            weather = WeatherType.HEAVY_RAIN,
            timeOfDay = TimeOfDay.NIGHT,
            distanceMeters = 2800f,
            timeLimitSeconds = 245,
            baseRewardInr = 22500,
            difficultyStars = 4,
            hazardsSummary = "Pitch night, blinding rain, hydroplaning, fragile fuel drums"
        ),
        MissionSpec(
            id = 7,
            title = "Landslide Cliff Rescue",
            originCity = "Manali Base",
            destinationCity = "Rohtang Supply Camp",
            cargoType = CargoType.STEEL_PIPES,
            biome = EnvironmentBiome.LANDSLIDE_ROUTE,
            weather = WeatherType.MISTY_FOG,
            timeOfDay = TimeOfDay.DUSK,
            distanceMeters = 2950f,
            timeLimitSeconds = 250,
            baseRewardInr = 28000,
            difficultyStars = 5,
            hazardsSummary = "Falling mountain rocks, blocked road debris, cliff drops"
        ),
        MissionSpec(
            id = 8,
            title = "Grand Trunk Fuel Gamble",
            originCity = "Delhi Logistics Hub",
            destinationCity = "Jaipur Terminal",
            cargoType = CargoType.AGRICULTURAL_PRODUCTS,
            biome = EnvironmentBiome.LONG_HIGHWAY,
            weather = WeatherType.CLEAR,
            timeOfDay = TimeOfDay.DYNAMIC,
            distanceMeters = 3800f,
            timeLimitSeconds = 290,
            baseRewardInr = 35000,
            difficultyStars = 5,
            hazardsSummary = "Starts at 38% fuel — must refuel mid-route, heavy traffic",
            startingFuelRatio = 0.38f
        )
    )

    fun truckById(id: String): TruckSpec = trucks.firstOrNull { it.id == id } ?: trucks.first()
    fun paintById(id: String): TruckPaintOption = paints.firstOrNull { it.id == id } ?: paints.first()
    fun missionById(id: Int): MissionSpec = missions.firstOrNull { it.id == id } ?: missions.first()
}
