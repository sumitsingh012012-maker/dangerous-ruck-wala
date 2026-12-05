package com.example.game.engine

import com.example.game.model.EnvironmentBiome
import com.example.game.model.MinimapNode
import com.example.game.model.MinimapNodeKind
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class TrackSample(
    val s: Float,
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val tx: Float,
    val tz: Float,
    val nx: Float,
    val nz: Float,
    val slopeRad: Float,
    val curvature: Float,
    val isBridge: Boolean,
    val isWaterFord: Boolean,
    val isMudZone: Boolean,
    val isBrokenZone: Boolean
)

enum class HazardKind {
    POTHOLE, MUD_PATCH, LANDSLIDE_ROCKS, FALLING_BOULDER, WILDLIFE_ELEPHANT
}

data class RoadHazard(
    val id: Int,
    val kind: HazardKind,
    val s: Float,
    val lateralOffset: Float,
    val radius: Float,
    var yOffset: Float = 0f,
    var vy: Float = 0f,
    var triggered: Boolean = false,
    var lateralWalkDir: Float = 1f,
    var currentLateral: Float = lateralOffset
)

enum class StationKind {
    FUEL_STATION, REPAIR_GARAGE
}

data class RoadStation(
    val kind: StationKind,
    val s: Float,
    val sideSign: Float // -1 left, +1 right
)

enum class TrafficKind {
    CAR, BUS, TRUCK
}

data class TrafficVehicle(
    val id: Int,
    val kind: TrafficKind,
    var s: Float,
    val laneOffset: Float,
    val baseSpeedMs: Float,
    val direction: Float, // +1 same direction, -1 oncoming
    val colorRgb: FloatArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TrafficVehicle) return false
        return id == other.id
    }

    override fun hashCode(): Int = id
}

data class SceneryProp(
    val s: Float,
    val lateralOffset: Float,
    val kind: SceneryKind,
    val scale: Float,
    val yaw: Float
)

enum class SceneryKind {
    JUNGLE_TREE, PINE_TREE, CLIFF_ROCK, HIGHWAY_SIGN, WOOD_PYLON
}

class WorldTrack(
    val biome: EnvironmentBiome,
    val totalLengthMeters: Float,
    seed: Long = biome.ordinal * 9973L + totalLengthMeters.toLong()
) {
    val samples: List<TrackSample>
    val hazards: MutableList<RoadHazard> = mutableListOf()
    val stations: MutableList<RoadStation> = mutableListOf()
    val traffic: MutableList<TrafficVehicle> = mutableListOf()
    val scenery: MutableList<SceneryProp> = mutableListOf()
    val minimapNodes: List<MinimapNode>
    val stepMeters = 6.0f

    init {
        val rng = Random(seed)
        val count = (totalLengthMeters / stepMeters).toInt() + 20
        val rawPoints = ArrayList<FloatArray>(count)

        var x = 0f
        var y = 0f
        var z = 0f
        var heading = 0f

        // Predefine biome special zones (bridges, river fords, mud zones, broken stretches)
        val bridgeRanges = mutableListOf<ClosedFloatingPointRange<Float>>()
        val waterRanges = mutableListOf<ClosedFloatingPointRange<Float>>()
        val mudRanges = mutableListOf<ClosedFloatingPointRange<Float>>()
        val brokenRanges = mutableListOf<ClosedFloatingPointRange<Float>>()

        when (biome) {
            EnvironmentBiome.RIVER_BRIDGE -> {
                bridgeRanges.add((totalLengthMeters * 0.24f)..(totalLengthMeters * 0.34f))
                waterRanges.add((totalLengthMeters * 0.48f)..(totalLengthMeters * 0.56f))
                bridgeRanges.add((totalLengthMeters * 0.72f)..(totalLengthMeters * 0.82f))
            }
            EnvironmentBiome.MUDDY_FOREST -> {
                mudRanges.add((totalLengthMeters * 0.16f)..(totalLengthMeters * 0.25f))
                mudRanges.add((totalLengthMeters * 0.42f)..(totalLengthMeters * 0.54f))
                mudRanges.add((totalLengthMeters * 0.70f)..(totalLengthMeters * 0.81f))
                waterRanges.add((totalLengthMeters * 0.58f)..(totalLengthMeters * 0.62f))
            }
            EnvironmentBiome.DAMAGED_HIGHWAY -> {
                brokenRanges.add((totalLengthMeters * 0.15f)..(totalLengthMeters * 0.36f))
                brokenRanges.add((totalLengthMeters * 0.52f)..(totalLengthMeters * 0.78f))
                bridgeRanges.add((totalLengthMeters * 0.40f)..(totalLengthMeters * 0.46f))
            }
            EnvironmentBiome.JUNGLE -> {
                mudRanges.add((totalLengthMeters * 0.30f)..(totalLengthMeters * 0.37f))
                waterRanges.add((totalLengthMeters * 0.62f)..(totalLengthMeters * 0.67f))
            }
            EnvironmentBiome.MOUNTAIN, EnvironmentBiome.LANDSLIDE_ROUTE -> {
                brokenRanges.add((totalLengthMeters * 0.28f)..(totalLengthMeters * 0.42f))
                bridgeRanges.add((totalLengthMeters * 0.58f)..(totalLengthMeters * 0.65f))
            }
            EnvironmentBiome.RAINY_NIGHT -> {
                mudRanges.add((totalLengthMeters * 0.25f)..(totalLengthMeters * 0.32f))
                brokenRanges.add((totalLengthMeters * 0.55f)..(totalLengthMeters * 0.70f))
            }
            EnvironmentBiome.LONG_HIGHWAY -> {
                brokenRanges.add((totalLengthMeters * 0.44f)..(totalLengthMeters * 0.52f))
                bridgeRanges.add((totalLengthMeters * 0.66f)..(totalLengthMeters * 0.72f))
            }
        }

        for (i in 0 until count) {
            val s = i * stepMeters
            val safeZone = s < 80f || s > totalLengthMeters - 90f

            val turnRate = if (safeZone) 0f else when (biome) {
                EnvironmentBiome.MOUNTAIN, EnvironmentBiome.LANDSLIDE_ROUTE ->
                    sin(s * 0.011f) * 0.036f + cos(s * 0.023f) * 0.024f
                EnvironmentBiome.JUNGLE, EnvironmentBiome.MUDDY_FOREST ->
                    sin(s * 0.013f) * 0.026f + cos(s * 0.007f) * 0.015f
                EnvironmentBiome.RIVER_BRIDGE ->
                    if (bridgeRanges.any { s in it }) 0f else sin(s * 0.012f) * 0.022f
                EnvironmentBiome.RAINY_NIGHT ->
                    sin(s * 0.010f) * 0.024f + cos(s * 0.018f) * 0.016f
                EnvironmentBiome.DAMAGED_HIGHWAY, EnvironmentBiome.LONG_HIGHWAY ->
                    sin(s * 0.0045f) * 0.011f
            }
            heading += turnRate

            val inBridge = bridgeRanges.any { s in it }
            val inWater = waterRanges.any { s in it }

            val grade = if (safeZone || inBridge) 0f else when (biome) {
                EnvironmentBiome.MOUNTAIN, EnvironmentBiome.LANDSLIDE_ROUTE ->
                    sin(s * 0.0065f) * 0.145f + 0.035f
                EnvironmentBiome.JUNGLE, EnvironmentBiome.MUDDY_FOREST ->
                    sin(s * 0.008f) * 0.055f
                EnvironmentBiome.RAINY_NIGHT ->
                    sin(s * 0.006f) * 0.075f
                EnvironmentBiome.RIVER_BRIDGE ->
                    if (inWater) -0.04f else sin(s * 0.009f) * 0.045f
                EnvironmentBiome.DAMAGED_HIGHWAY, EnvironmentBiome.LONG_HIGHWAY ->
                    sin(s * 0.004f) * 0.035f
            }

            rawPoints.add(floatArrayOf(s, x, y, z, heading, grade))
            x += sin(heading) * stepMeters
            z -= cos(heading) * stepMeters
            y += grade * stepMeters
            if (inWater) {
                y -= 0.15f * sin(((s % 60f) / 60f) * PI.toFloat())
            }
        }

        val built = ArrayList<TrackSample>(count)
        for (i in 0 until count) {
            val cur = rawPoints[i]
            val next = rawPoints[(i + 1).coerceAtMost(count - 1)]
            val prev = rawPoints[(i - 1).coerceAtLeast(0)]
            val dx = next[1] - prev[1]
            val dy = next[2] - prev[2]
            val dz = next[3] - prev[3]
            val horiz = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)
            val tx = dx / horiz
            val tz = dz / horiz
            val nx = -tz
            val nz = tx
            val slopeRad = atan2(dy, horiz)
            val dHeading = next[4] - prev[4]
            val s = cur[0]
            built.add(
                TrackSample(
                    s = s,
                    cx = cur[1],
                    cy = cur[2],
                    cz = cur[3],
                    tx = tx,
                    tz = tz,
                    nx = nx,
                    nz = nz,
                    slopeRad = slopeRad,
                    curvature = dHeading / (2f * stepMeters),
                    isBridge = bridgeRanges.any { s in it },
                    isWaterFord = waterRanges.any { s in it },
                    isMudZone = mudRanges.any { s in it },
                    isBrokenZone = brokenRanges.any { s in it }
                )
            )
        }
        samples = built

        // Stations: Fuel & Repair distributed along route
        val fuel1 = (totalLengthMeters * 0.34f)
        val fuel2 = (totalLengthMeters * 0.68f)
        val repair1 = (totalLengthMeters * 0.50f)
        stations.add(RoadStation(StationKind.FUEL_STATION, fuel1, 1f))
        stations.add(RoadStation(StationKind.REPAIR_GARAGE, repair1, -1f))
        if (totalLengthMeters > 2400f) {
            stations.add(RoadStation(StationKind.FUEL_STATION, fuel2, 1f))
        }

        // Hazards
        var hazardId = 1
        var hs = 140f
        while (hs < totalLengthMeters - 130f) {
            val sample = sampleAt(hs)
            if (!sample.isBridge) {
                val halfW = biome.roadWidthMeters * 0.42f
                when {
                    sample.isMudZone -> {
                        hazards.add(
                            RoadHazard(
                                id = hazardId++,
                                kind = HazardKind.MUD_PATCH,
                                s = hs,
                                lateralOffset = rng.nextFloat() * halfW - halfW * 0.5f,
                                radius = 2.2f
                            )
                        )
                    }
                    sample.isBrokenZone -> {
                        hazards.add(
                            RoadHazard(
                                id = hazardId++,
                                kind = HazardKind.POTHOLE,
                                s = hs,
                                lateralOffset = (rng.nextFloat() * 2f - 1f) * (halfW * 0.7f),
                                radius = 1.45f
                            )
                        )
                    }
                    biome == EnvironmentBiome.LANDSLIDE_ROUTE -> {
                        val kind = if (rng.nextFloat() < 0.48f) HazardKind.FALLING_BOULDER else HazardKind.LANDSLIDE_ROCKS
                        hazards.add(
                            RoadHazard(
                                id = hazardId++,
                                kind = kind,
                                s = hs,
                                lateralOffset = if (rng.nextBoolean()) -halfW * 0.45f else halfW * 0.45f,
                                radius = 1.55f,
                                yOffset = if (kind == HazardKind.FALLING_BOULDER) 15f else 0f
                            )
                        )
                    }
                    biome == EnvironmentBiome.MOUNTAIN && rng.nextFloat() < 0.45f -> {
                        hazards.add(
                            RoadHazard(
                                id = hazardId++,
                                kind = HazardKind.FALLING_BOULDER,
                                s = hs,
                                lateralOffset = (rng.nextFloat() * 2f - 1f) * halfW * 0.55f,
                                radius = 1.35f,
                                yOffset = 14f
                            )
                        )
                    }
                    (biome == EnvironmentBiome.JUNGLE || biome == EnvironmentBiome.MUDDY_FOREST) && rng.nextFloat() < 0.30f -> {
                        hazards.add(
                            RoadHazard(
                                id = hazardId++,
                                kind = HazardKind.WILDLIFE_ELEPHANT,
                                s = hs,
                                lateralOffset = -halfW * 0.8f,
                                radius = 1.7f,
                                currentLateral = -halfW * 0.8f
                            )
                        )
                    }
                    rng.nextFloat() < 0.40f -> {
                        hazards.add(
                            RoadHazard(
                                id = hazardId++,
                                kind = HazardKind.POTHOLE,
                                s = hs,
                                lateralOffset = (rng.nextFloat() * 2f - 1f) * halfW * 0.65f,
                                radius = 1.3f
                            )
                        )
                    }
                }
            }
            hs += when (biome) {
                EnvironmentBiome.LANDSLIDE_ROUTE, EnvironmentBiome.DAMAGED_HIGHWAY -> 75f + rng.nextFloat() * 55f
                else -> 105f + rng.nextFloat() * 75f
            }
        }

        // Traffic
        val trafficCount = when (biome) {
            EnvironmentBiome.DAMAGED_HIGHWAY, EnvironmentBiome.LONG_HIGHWAY -> 16
            EnvironmentBiome.RAINY_NIGHT -> 10
            EnvironmentBiome.JUNGLE, EnvironmentBiome.MOUNTAIN -> 7
            else -> 8
        }
        val palette = listOf(
            floatArrayOf(0.95f, 0.78f, 0.15f), // Yellow taxi/bus
            floatArrayOf(0.85f, 0.18f, 0.18f), // Red state bus
            floatArrayOf(0.92f, 0.94f, 0.96f), // White sedan
            floatArrayOf(0.14f, 0.48f, 0.82f), // Blue cargo truck
            floatArrayOf(0.16f, 0.65f, 0.45f)  // Green van
        )
        val laneHalf = biome.roadWidthMeters * 0.24f
        for (i in 0 until trafficCount) {
            val oncoming = i % 2 == 0
            val kind = when (i % 3) {
                0 -> TrafficKind.CAR
                1 -> TrafficKind.BUS
                else -> TrafficKind.TRUCK
            }
            val startS = 180f + (i.toFloat() / trafficCount) * (totalLengthMeters - 260f)
            traffic.add(
                TrafficVehicle(
                    id = i + 1,
                    kind = kind,
                    s = startS,
                    laneOffset = if (oncoming) -laneHalf else laneHalf,
                    baseSpeedMs = when (kind) {
                        TrafficKind.CAR -> 13.5f
                        TrafficKind.BUS -> 10.5f
                        TrafficKind.TRUCK -> 9.0f
                    },
                    direction = if (oncoming) -1f else 1f,
                    colorRgb = palette[i % palette.size]
                )
            )
        }

        // Scenery props along the entire corridor
        var ps = 18f
        while (ps < totalLengthMeters + 40f) {
            val sample = sampleAt(ps)
            val halfRoad = biome.roadWidthMeters * 0.5f
            for (side in listOf(-1f, 1f)) {
                if (sample.isBridge) {
                    scenery.add(
                        SceneryProp(
                            s = ps,
                            lateralOffset = side * (halfRoad + 0.35f),
                            kind = SceneryKind.WOOD_PYLON,
                            scale = 1.0f,
                            yaw = 0f
                        )
                    )
                } else {
                    val distOut = halfRoad + 3.0f + rng.nextFloat() * 14f
                    val kind = when (biome) {
                        EnvironmentBiome.JUNGLE, EnvironmentBiome.MUDDY_FOREST, EnvironmentBiome.RIVER_BRIDGE ->
                            if (rng.nextFloat() < 0.82f) SceneryKind.JUNGLE_TREE else SceneryKind.CLIFF_ROCK
                        EnvironmentBiome.MOUNTAIN, EnvironmentBiome.LANDSLIDE_ROUTE ->
                            if (side < 0f) SceneryKind.CLIFF_ROCK else SceneryKind.PINE_TREE
                        EnvironmentBiome.DAMAGED_HIGHWAY, EnvironmentBiome.LONG_HIGHWAY, EnvironmentBiome.RAINY_NIGHT ->
                            if (rng.nextFloat() < 0.25f) SceneryKind.HIGHWAY_SIGN else SceneryKind.JUNGLE_TREE
                    }
                    scenery.add(
                        SceneryProp(
                            s = ps,
                            lateralOffset = side * distOut,
                            kind = kind,
                            scale = 0.85f + rng.nextFloat() * 0.75f,
                            yaw = rng.nextFloat() * 360f
                        )
                    )
                }
            }
            ps += if (biome == EnvironmentBiome.JUNGLE || biome == EnvironmentBiome.MUDDY_FOREST) 14f else 18f
        }

        // Minimap nodes
        val nodes = mutableListOf<MinimapNode>()
        for (i in 0..40) {
            val p = i / 40f
            val sm = sampleAt(p * totalLengthMeters)
            nodes.add(MinimapNode(p, (sm.curvature * 12f).coerceIn(-1f, 1f), MinimapNodeKind.ROAD_CENTER))
        }
        stations.forEach { st ->
            nodes.add(
                MinimapNode(
                    progress = (st.s / totalLengthMeters).coerceIn(0f, 1f),
                    lateralOffsetNorm = st.sideSign,
                    kind = if (st.kind == StationKind.FUEL_STATION) MinimapNodeKind.FUEL_STATION else MinimapNodeKind.REPAIR_GARAGE
                )
            )
        }
        hazards.filter { it.kind == HazardKind.LANDSLIDE_ROCKS || it.kind == HazardKind.FALLING_BOULDER }
            .take(8)
            .forEach { hz ->
                nodes.add(
                    MinimapNode(
                        progress = (hz.s / totalLengthMeters).coerceIn(0f, 1f),
                        lateralOffsetNorm = (hz.lateralOffset / (biome.roadWidthMeters * 0.5f)).coerceIn(-1f, 1f),
                        kind = MinimapNodeKind.HAZARD_ROCK
                    )
                )
            }
        nodes.add(MinimapNode(1.0f, 0f, MinimapNodeKind.DESTINATION))
        minimapNodes = nodes
    }

    fun sampleAt(s: Float): TrackSample {
        val clamped = s.coerceIn(0f, (samples.size - 2) * stepMeters)
        val idx = (clamped / stepMeters).toInt().coerceIn(0, samples.size - 2)
        val frac = (clamped - idx * stepMeters) / stepMeters
        val a = samples[idx]
        val b = samples[idx + 1]
        val tx = a.tx + (b.tx - a.tx) * frac
        val tz = a.tz + (b.tz - a.tz) * frac
        val len = sqrt(tx * tx + tz * tz).coerceAtLeast(0.001f)
        val ntx = tx / len
        val ntz = tz / len
        return TrackSample(
            s = clamped,
            cx = a.cx + (b.cx - a.cx) * frac,
            cy = a.cy + (b.cy - a.cy) * frac,
            cz = a.cz + (b.cz - a.cz) * frac,
            tx = ntx,
            tz = ntz,
            nx = -ntz,
            nz = ntx,
            slopeRad = a.slopeRad + (b.slopeRad - a.slopeRad) * frac,
            curvature = a.curvature + (b.curvature - a.curvature) * frac,
            isBridge = a.isBridge,
            isWaterFord = a.isWaterFord,
            isMudZone = a.isMudZone,
            isBrokenZone = a.isBrokenZone
        )
    }
}
