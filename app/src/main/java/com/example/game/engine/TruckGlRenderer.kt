package com.example.game.engine

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.audio.TruckAudioEngine
import com.example.game.model.CameraMode
import com.example.game.model.CargoType
import com.example.game.model.EnvironmentBiome
import com.example.game.model.HudState
import com.example.game.model.TruckPaintOption
import com.example.game.model.WeatherType
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

class TruckGlRenderer(
    val physics: TruckPhysics,
    var paint: TruckPaintOption,
    private val audioEngine: TruckAudioEngine,
    private val onHudUpdate: (HudState) -> Unit
) : GLSurfaceView.Renderer {

    val controlsRef = AtomicReference(ControlInputs())
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE
    @Volatile var paused: Boolean = false
    @Volatile var highGraphics: Boolean = true

    private lateinit var shader: GlShaderProgram
    private lateinit var boxMesh: GlMesh
    private lateinit var cylMeshY: GlMesh
    private lateinit var cylMeshX: GlMesh
    private lateinit var coneMesh: GlMesh

    // Static world ribbon meshes
    private var roadAsphaltMesh: GlMesh? = null
    private var roadBridgeMesh: GlMesh? = null
    private var roadMudMesh: GlMesh? = null
    private var roadCenterLines: GlMesh? = null
    private var waterRiverMesh: GlMesh? = null
    private var leftTerrainMesh: GlMesh? = null
    private var rightTerrainMesh: GlMesh? = null
    private val identityModel = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    // Reusable matrices (zero GC per frame)
    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)

    // Rain particle positions (x, y, z relative to camera)
    private val rainDrops = Array(90) {
        floatArrayOf(
            Random.nextFloat() * 26f - 13f,
            Random.nextFloat() * 14f,
            Random.nextFloat() * 26f - 13f
        )
    }

    private var lastFrameNanos = 0L
    private var hudPushAccum = 0f
    private var blinkTimer = 0f
    private var aspectRatio = 1.6f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)

        shader = GlShaderProgram()
        boxMesh = GlMeshFactory.createBox()
        cylMeshY = GlMeshFactory.createCylinder(12, axisX = false)
        cylMeshX = GlMeshFactory.createCylinder(12, axisX = true)
        coneMesh = GlMeshFactory.createCone(10)

        val track = physics.track
        val hw = track.biome.roadWidthMeters * 0.5f
        roadAsphaltMesh = GlMeshFactory.buildRibbonMesh(track.samples, -hw, hw, 0f) { !it.isBridge && !it.isMudZone }
        roadBridgeMesh = GlMeshFactory.buildRibbonMesh(track.samples, -hw * 0.88f, hw * 0.88f, 0.08f) { it.isBridge }
        roadMudMesh = GlMeshFactory.buildRibbonMesh(track.samples, -hw, hw, 0.01f) { it.isMudZone }
        roadCenterLines = GlMeshFactory.buildDashedCenterLine(track.samples)
        waterRiverMesh = GlMeshFactory.buildRibbonMesh(track.samples, -32f, 32f, -0.35f) { it.isWaterFord || it.isBridge }

        val isMountain = track.biome == EnvironmentBiome.MOUNTAIN || track.biome == EnvironmentBiome.LANDSLIDE_ROUTE
        leftTerrainMesh = GlMeshFactory.buildSideBankMesh(track.samples, -hw, -hw - 36f, if (isMountain) 22f else 1.6f)
        rightTerrainMesh = GlMeshFactory.buildSideBankMesh(track.samples, hw, hw + 36f, if (isMountain) -26f else 1.2f)

        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1)
        Matrix.perspectiveM(proj, 0, 56f, aspectRatio, 0.25f, 260f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = now
        blinkTimer += dt

        val inputs = controlsRef.get()
        if (!paused) {
            physics.step(dt, inputs)
            audioEngine.updateTelemetry(
                rpm = physics.rpm,
                throttle = if (inputs.throttle) 1f else 0f,
                horn = inputs.horn,
                brakingHard = (inputs.brake || inputs.handbrake) && abs(physics.speedMs) > 3f,
                reversing = physics.gear == -1 && physics.speedMs < -0.4f,
                rainIntensity = physics.currentWeather.rainIntensity,
                inWater = physics.isInWater && abs(physics.speedMs) > 1.5f
            )
        }

        // Compute sky & fog colors based on timeOfDayFactor & weather
        val amb = physics.timeOfDayFactor
        val rainDim = 1f - physics.currentWeather.rainIntensity * 0.35f
        val skyR = (0.34f * amb * rainDim + 0.04f).coerceIn(0.03f, 0.52f)
        val skyG = (0.56f * amb * rainDim + 0.05f).coerceIn(0.04f, 0.72f)
        val skyB = (0.78f * amb * rainDim + 0.08f).coerceIn(0.07f, 0.90f)

        GLES20.glClearColor(skyR, skyG, skyB, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(shader.programId)

        val sample = physics.track.sampleAt(physics.s)
        val truckX = sample.cx + sample.nx * physics.lateralOffset
        val truckY = sample.cy + physics.bounceY
        val truckZ = sample.cz + sample.nz * physics.lateralOffset

        val roadYawRad = atan2(sample.tx.toDouble(), (-sample.tz).toDouble()).toFloat()
        val truckYawRad = roadYawRad + physics.headingErrorRad
        val fwdX = sin(truckYawRad)
        val fwdZ = -cos(truckYawRad)
        val slopeSin = sin(sample.slopeRad)

        // Setup Camera
        when (cameraMode) {
            CameraMode.CHASE -> {
                val camDist = 11.8f
                val camX = truckX - fwdX * camDist
                val camZ = truckZ - fwdZ * camDist
                val camY = truckY + 4.9f - slopeSin * 3.5f
                Matrix.setLookAtM(view, 0, camX, camY, camZ, truckX + fwdX * 9f, truckY + 1.8f + slopeSin * 5f, truckZ + fwdZ * 9f, 0f, 1f, 0f)
            }
            CameraMode.CABIN -> {
                val eyeX = truckX + fwdX * 1.45f - cos(truckYawRad) * 0.45f
                val eyeZ = truckZ + fwdZ * 1.45f - sin(truckYawRad) * 0.45f
                val eyeY = truckY + 2.45f
                Matrix.setLookAtM(view, 0, eyeX, eyeY, eyeZ, eyeX + fwdX * 22f, eyeY - 0.4f + slopeSin * 14f, eyeZ + fwdZ * 22f, 0f, 1f, 0f)
            }
            CameraMode.HOOD -> {
                val hoodX = truckX + fwdX * 2.65f
                val hoodZ = truckZ + fwdZ * 2.65f
                val hoodY = truckY + 2.15f
                Matrix.setLookAtM(view, 0, hoodX, hoodY, hoodZ, hoodX + fwdX * 24f, hoodY - 0.5f + slopeSin * 14f, hoodZ + fwdZ * 24f, 0f, 1f, 0f)
            }
        }
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)

        // Lighting & Fog uniforms
        GLES20.glUniform3f(shader.uSunDir, 0.45f, 0.82f, 0.35f)
        GLES20.glUniform1f(shader.uAmbient, (0.20f + amb * 0.70f) * rainDim)
        GLES20.glUniform1f(shader.uHeadlightOn, if (physics.isHeadlightsOn) 1f else 0f)
        GLES20.glUniform3f(shader.uHeadlightPos, truckX + fwdX * 2.8f, truckY + 1.4f, truckZ + fwdZ * 2.8f)
        GLES20.glUniform3f(shader.uHeadlightDir, fwdX, slopeSin - 0.08f, fwdZ)
        GLES20.glUniform3f(shader.uFogColor, skyR, skyG, skyB)
        val fogDens = (physics.track.biome.fogDensity +
            (if (physics.currentWeather == WeatherType.MISTY_FOG) 0.011f else 0f) +
            physics.currentWeather.rainIntensity * 0.008f)
        GLES20.glUniform1f(shader.uFogDensity, fogDens)

        // Draw World Terrain & Road Ribbons
        setMvpFromModel(mvp, vp, identityModel)
        val terrainRgb = when (physics.track.biome) {
            EnvironmentBiome.JUNGLE, EnvironmentBiome.MUDDY_FOREST -> floatArrayOf(0.14f, 0.32f, 0.13f)
            EnvironmentBiome.MOUNTAIN, EnvironmentBiome.LANDSLIDE_ROUTE -> floatArrayOf(0.32f, 0.29f, 0.25f)
            EnvironmentBiome.RIVER_BRIDGE -> floatArrayOf(0.18f, 0.35f, 0.16f)
            else -> floatArrayOf(0.24f, 0.28f, 0.20f)
        }
        leftTerrainMesh?.draw(shader, mvp, identityModel, terrainRgb[0], terrainRgb[1], terrainRgb[2])
        rightTerrainMesh?.draw(shader, mvp, identityModel, terrainRgb[0] * 0.9f, terrainRgb[1] * 0.9f, terrainRgb[2] * 0.9f)

        val roadShine = if (physics.currentWeather.rainIntensity > 0.2f) 0.14f else 0.22f
        roadAsphaltMesh?.draw(shader, mvp, identityModel, roadShine, roadShine, roadShine + 0.02f)
        roadMudMesh?.draw(shader, mvp, identityModel, 0.34f, 0.23f, 0.12f)
        roadBridgeMesh?.draw(shader, mvp, identityModel, 0.45f, 0.30f, 0.16f)
        roadCenterLines?.draw(shader, mvp, identityModel, 0.92f, 0.76f, 0.16f)
        waterRiverMesh?.draw(shader, mvp, identityModel, 0.12f, 0.38f, 0.48f)

        // Draw Start Warehouse & Destination Depot Arches
        drawArchway(10f, isDestination = false)
        drawArchway(physics.totalDistanceMeters - 16f, isDestination = true)

        // Draw Scenery in view range
        val minS = physics.s - 30f
        val maxS = physics.s + (if (highGraphics) 185f else 130f)
        for (prop in physics.track.scenery) {
            if (prop.s < minS || prop.s > maxS) continue
            drawSceneryProp(prop)
        }

        // Draw Stations (Fuel & Repair)
        for (st in physics.track.stations) {
            if (st.s < minS || st.s > maxS) continue
            drawStation(st)
        }

        // Draw Road Hazards & Wildlife
        for (hz in physics.track.hazards) {
            if (hz.s < minS || hz.s > maxS) continue
            drawHazard(hz)
        }

        // Draw Traffic Vehicles
        for (tv in physics.track.traffic) {
            if (tv.s < minS || tv.s > maxS) continue
            drawTrafficVehicle(tv)
        }

        // Draw Player Truck (or Cabin Interior if in CABIN mode)
        if (cameraMode == CameraMode.CABIN) {
            drawCabinInterior(truckX, truckY, truckZ, truckYawRad, sample.slopeRad)
        } else {
            drawPlayerTruck(truckX, truckY, truckZ, truckYawRad, sample.slopeRad, inputs)
        }

        // Draw 3D Rain streaks around camera if raining
        if (physics.currentWeather.rainIntensity > 0.1f) {
            drawRainParticles(truckX, truckY, truckZ, dt)
        }

        // Push HUD state ~25 times/sec
        hudPushAccum += dt
        if (hudPushAccum >= 0.04f) {
            hudPushAccum = 0f
            pushHudSnapshot()
        }
    }

    private fun drawSceneryProp(prop: SceneryProp) {
        val sm = physics.track.sampleAt(prop.s)
        val px = sm.cx + sm.nx * prop.lateralOffset
        val py = sm.cy
        val pz = sm.cz + sm.nz * prop.lateralOffset
        when (prop.kind) {
            SceneryKind.JUNGLE_TREE -> {
                drawBoxAt(px, py + 2.1f * prop.scale, pz, 0.55f * prop.scale, 4.2f * prop.scale, 0.55f * prop.scale, 0f, 0.36f, 0.22f, 0.11f, isCyl = true)
                drawConeAt(px, py + 4.8f * prop.scale, pz, 3.6f * prop.scale, 3.4f * prop.scale, 0.09f, 0.42f, 0.14f)
                drawConeAt(px, py + 6.4f * prop.scale, pz, 2.6f * prop.scale, 2.8f * prop.scale, 0.12f, 0.48f, 0.16f)
            }
            SceneryKind.PINE_TREE -> {
                drawBoxAt(px, py + 2.2f * prop.scale, pz, 0.45f * prop.scale, 4.4f * prop.scale, 0.45f * prop.scale, 0f, 0.34f, 0.21f, 0.12f, isCyl = true)
                drawConeAt(px, py + 4.6f * prop.scale, pz, 2.8f * prop.scale, 4.2f * prop.scale, 0.08f, 0.30f, 0.18f)
                drawConeAt(px, py + 6.5f * prop.scale, pz, 1.9f * prop.scale, 3.2f * prop.scale, 0.10f, 0.35f, 0.20f)
            }
            SceneryKind.CLIFF_ROCK -> {
                drawBoxAt(px, py + 1.8f * prop.scale, pz, 3.8f * prop.scale, 3.8f * prop.scale, 3.5f * prop.scale, prop.yaw, 0.40f, 0.37f, 0.33f)
            }
            SceneryKind.HIGHWAY_SIGN -> {
                drawBoxAt(px, py + 1.6f, pz, 0.15f, 3.2f, 0.15f, 0f, 0.65f, 0.68f, 0.70f)
                drawBoxAt(px, py + 2.9f, pz, 1.4f, 0.9f, 0.12f, 0f, 0.08f, 0.55f, 0.26f)
            }
            SceneryKind.WOOD_PYLON -> {
                drawBoxAt(px, py + 0.7f, pz, 0.24f, 1.6f, 0.24f, 0f, 0.48f, 0.32f, 0.16f)
                drawBoxAt(px, py + 1.25f, pz, 0.16f, 0.18f, 6.2f, 0f, 0.55f, 0.37f, 0.18f)
            }
        }
    }

    private fun drawStation(st: RoadStation) {
        val sm = physics.track.sampleAt(st.s)
        val halfRoad = physics.track.biome.roadWidthMeters * 0.5f
        val padLat = st.sideSign * (halfRoad - 1.2f)
        val bayLat = st.sideSign * (halfRoad + 3.2f)
        val padX = sm.cx + sm.nx * padLat
        val padZ = sm.cz + sm.nz * padLat
        val bayX = sm.cx + sm.nx * bayLat
        val bayZ = sm.cz + sm.nz * bayLat
        val yawDeg = (atan2(sm.tx.toDouble(), (-sm.tz).toDouble()) * 180.0 / PI).toFloat()

        val isFuel = st.kind == StationKind.FUEL_STATION
        val r = if (isFuel) 0.1f else 0.15f
        val g = if (isFuel) 0.85f else 0.55f
        val b = if (isFuel) 0.35f else 0.95f

        // Glowing pickup zone pad on roadside
        drawBoxAt(padX, sm.cy + 0.05f, padZ, 3.4f, 0.08f, 12.0f, yawDeg, r, g, b, emissive = 0.65f)
        // Canopy & pillars
        drawBoxAt(bayX, sm.cy + 2.2f, bayZ - 3f, 0.35f, 4.4f, 0.35f, yawDeg, 0.85f, 0.85f, 0.88f)
        drawBoxAt(bayX, sm.cy + 2.2f, bayZ + 3f, 0.35f, 4.4f, 0.35f, yawDeg, 0.85f, 0.85f, 0.88f)
        drawBoxAt(bayX, sm.cy + 4.4f, bayZ, 4.6f, 0.5f, 8.8f, yawDeg, r, g, b, emissive = 0.35f)
        // Pump / Tool dispenser
        drawBoxAt(bayX - sm.nx * st.sideSign * 1.1f, sm.cy + 1.0f, bayZ - sm.nz * st.sideSign * 1.1f, 0.9f, 2.0f, 0.9f, yawDeg, 0.95f, 0.55f, 0.12f)
    }

    private fun drawArchway(sPos: Float, isDestination: Boolean) {
        val sm = physics.track.sampleAt(sPos)
        val halfRoad = physics.track.biome.roadWidthMeters * 0.5f + 0.8f
        val yawDeg = (atan2(sm.tx.toDouble(), (-sm.tz).toDouble()) * 180.0 / PI).toFloat()
        val r = if (isDestination) 0.08f else 0.95f
        val g = if (isDestination) 0.85f else 0.55f
        val b = if (isDestination) 0.45f else 0.12f
        val lx = sm.cx - sm.nx * halfRoad
        val lz = sm.cz - sm.nz * halfRoad
        val rx = sm.cx + sm.nx * halfRoad
        val rz = sm.cz + sm.nz * halfRoad
        drawBoxAt(lx, sm.cy + 3.0f, lz, 0.6f, 6.0f, 0.6f, yawDeg, 0.85f, 0.85f, 0.85f)
        drawBoxAt(rx, sm.cy + 3.0f, rz, 0.6f, 6.0f, 0.6f, yawDeg, 0.85f, 0.85f, 0.85f)
        drawBoxAt(sm.cx, sm.cy + 5.8f, sm.cz, halfRoad * 2f + 1.2f, 1.1f, 1.1f, yawDeg, r, g, b, emissive = 0.55f)
        if (isDestination) {
            drawBoxAt(sm.cx, sm.cy + 0.06f, sm.cz, halfRoad * 1.7f, 0.08f, 14f, yawDeg, 0.10f, 0.90f, 0.45f, emissive = 0.7f)
        }
    }

    private fun drawHazard(hz: RoadHazard) {
        val sm = physics.track.sampleAt(hz.s)
        val lat = if (hz.kind == HazardKind.WILDLIFE_ELEPHANT) hz.currentLateral else hz.lateralOffset
        val hx = sm.cx + sm.nx * lat
        val hzZ = sm.cz + sm.nz * lat
        val hy = sm.cy + hz.yOffset

        when (hz.kind) {
            HazardKind.POTHOLE -> {
                drawBoxAt(hx, hy + 0.02f, hzZ, hz.radius * 1.9f, 0.06f, hz.radius * 1.9f, 25f, 0.06f, 0.06f, 0.07f)
            }
            HazardKind.MUD_PATCH -> {
                drawBoxAt(hx, hy + 0.03f, hzZ, hz.radius * 2.2f, 0.07f, 7.5f, 0f, 0.28f, 0.17f, 0.08f)
            }
            HazardKind.LANDSLIDE_ROCKS, HazardKind.FALLING_BOULDER -> {
                drawBoxAt(hx, hy + hz.radius * 0.65f, hzZ, hz.radius * 1.7f, hz.radius * 1.4f, hz.radius * 1.6f, hz.id * 37f, 0.44f, 0.39f, 0.34f)
                drawBoxAt(hx + 0.8f, hy + hz.radius * 0.4f, hzZ + 0.6f, hz.radius, hz.radius * 0.85f, hz.radius, hz.id * 19f, 0.36f, 0.32f, 0.28f)
            }
            HazardKind.WILDLIFE_ELEPHANT -> {
                val walkYaw = if (hz.lateralWalkDir > 0f) 90f else -90f
                val yawDeg = (atan2(sm.tx.toDouble(), (-sm.tz).toDouble()) * 180.0 / PI).toFloat() + walkYaw
                // Stylized 3D Elephant
                drawBoxAt(hx, hy + 1.55f, hzZ, 1.5f, 1.45f, 2.7f, yawDeg, 0.42f, 0.43f, 0.45f)
                drawBoxAt(hx, hy + 1.9f, hzZ, 1.15f, 1.05f, 1.1f, yawDeg, 0.45f, 0.46f, 0.48f, localOffsetZ = 1.6f)
                // Trunk & legs
                drawBoxAt(hx, hy + 1.15f, hzZ, 0.32f, 1.1f, 0.32f, yawDeg, 0.39f, 0.40f, 0.42f, localOffsetZ = 2.25f)
                drawBoxAt(hx, hy + 0.55f, hzZ, 0.38f, 1.1f, 0.38f, yawDeg, 0.38f, 0.39f, 0.41f, localOffsetX = -0.5f, localOffsetZ = -0.8f)
                drawBoxAt(hx, hy + 0.55f, hzZ, 0.38f, 1.1f, 0.38f, yawDeg, 0.38f, 0.39f, 0.41f, localOffsetX = 0.5f, localOffsetZ = -0.8f)
                drawBoxAt(hx, hy + 0.55f, hzZ, 0.38f, 1.1f, 0.38f, yawDeg, 0.38f, 0.39f, 0.41f, localOffsetX = -0.5f, localOffsetZ = 0.8f)
                drawBoxAt(hx, hy + 0.55f, hzZ, 0.38f, 1.1f, 0.38f, yawDeg, 0.38f, 0.39f, 0.41f, localOffsetX = 0.5f, localOffsetZ = 0.8f)
            }
        }
    }

    private fun drawTrafficVehicle(tv: TrafficVehicle) {
        val sm = physics.track.sampleAt(tv.s)
        val vx = sm.cx + sm.nx * tv.laneOffset
        val vy = sm.cy
        val vz = sm.cz + sm.nz * tv.laneOffset
        val baseYaw = (atan2(sm.tx.toDouble(), (-sm.tz).toDouble()) * 180.0 / PI).toFloat()
        val yawDeg = if (tv.direction > 0f) baseYaw else baseYaw + 180f
        val slopeDeg = (sm.slopeRad * 180f / PI.toFloat()) * tv.direction

        val (w, h, len) = when (tv.kind) {
            TrafficKind.CAR -> Triple(1.85f, 1.35f, 4.1f)
            TrafficKind.BUS -> Triple(2.45f, 2.85f, 8.6f)
            TrafficKind.TRUCK -> Triple(2.40f, 2.75f, 7.6f)
        }
        val c = tv.colorRgb
        // Main body
        drawOrientedPart(vx, vy, vz, yawDeg, slopeDeg, 0f, 0f, h * 0.5f + 0.35f, 0f, w, h, len, c[0], c[1], c[2])
        // Windshield
        drawOrientedPart(vx, vy, vz, yawDeg, slopeDeg, 0f, 0f, h * 0.72f + 0.35f, len * 0.44f, w * 0.84f, h * 0.34f, 0.35f, 0.14f, 0.22f, 0.30f)
        // Headlights (bright warm) + Taillights (red)
        val hlEm = if (physics.timeOfDayFactor < 0.7f) 1.0f else 0.7f
        drawOrientedPart(vx, vy, vz, yawDeg, slopeDeg, 0f, -w * 0.33f, 0.85f, len * 0.51f, 0.32f, 0.22f, 0.12f, 1f, 0.94f, 0.72f, emissive = hlEm)
        drawOrientedPart(vx, vy, vz, yawDeg, slopeDeg, 0f,  w * 0.33f, 0.85f, len * 0.51f, 0.32f, 0.22f, 0.12f, 1f, 0.94f, 0.72f, emissive = hlEm)
        drawOrientedPart(vx, vy, vz, yawDeg, slopeDeg, 0f, -w * 0.33f, 0.85f, -len * 0.51f, 0.34f, 0.22f, 0.12f, 1f, 0.12f, 0.10f, emissive = 0.9f)
        drawOrientedPart(vx, vy, vz, yawDeg, slopeDeg, 0f,  w * 0.33f, 0.85f, -len * 0.51f, 0.34f, 0.22f, 0.12f, 1f, 0.12f, 0.10f, emissive = 0.9f)
    }

    private fun drawPlayerTruck(
        tx: Float, ty: Float, tz: Float,
        truckYawRad: Float, slopeRad: Float,
        inputs: ControlInputs
    ) {
        val yawDeg = (truckYawRad * 180.0 / PI).toFloat()
        val pitchDeg = (slopeRad * 180f / PI.toFloat()) + physics.pitchDeg
        val rollDeg = physics.rollDeg
        val cab = paint.cabColorRgb
        val acc = paint.accentColorRgb

        // Chassis frame
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 0.65f, -0.3f, 2.1f, 0.35f, 7.6f, 0.18f, 0.20f, 0.22f)
        // Cab Lower Body + Engine Hood
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 1.55f, 2.25f, 2.38f, 1.55f, 2.3f, cab[0], cab[1], cab[2])
        // Cab Upper Roof & Indian Decorative Crown
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 2.65f, 1.95f, 2.28f, 0.95f, 1.75f, cab[0] * 0.92f, cab[1] * 0.92f, cab[2] * 0.92f)
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 3.28f, 2.05f, 2.1f, 0.34f, 0.95f, acc[0], acc[1], acc[2])
        // Windshield
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 2.48f, 2.84f, 1.98f, 0.72f, 0.14f, 0.16f, 0.26f, 0.34f)
        // Front Bumper & Grille
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 0.72f, 3.45f, 2.46f, 0.42f, 0.28f, acc[0], acc[1], acc[2])
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 1.48f, 3.42f, 1.55f, 0.75f, 0.12f, 0.78f, 0.80f, 0.84f)
        // Exhaust stack
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 1.18f, 2.25f, 1.25f, 0.16f, 2.5f, 0.16f, 0.55f, 0.58f, 0.62f, isCyl = true)

        // Rear Cargo Bed + Painted Side Slats + "HORN OK PLEASE" Tailgate
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 1.05f, -1.65f, 2.42f, 0.24f, 5.1f, 0.36f, 0.24f, 0.14f)
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -1.16f, 1.82f, -1.65f, 0.14f, 1.32f, 5.05f, cab[0] * 0.85f, cab[1] * 0.85f, cab[2] * 0.85f)
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg,  1.16f, 1.82f, -1.65f, 0.14f, 1.32f, 5.05f, cab[0] * 0.85f, cab[1] * 0.85f, cab[2] * 0.85f)
        // Tailgate with colorful saffron/marigold panel
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 1.55f, -4.16f, 2.38f, 0.92f, 0.14f, acc[0], acc[1], acc[2])
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 1.56f, -4.24f, 1.45f, 0.42f, 0.06f, 0.10f, 0.65f, 0.32f)

        // Draw Loaded 3D Cargo inside bed!
        drawLoadedCargo(tx, ty, tz, yawDeg, pitchDeg, rollDeg)

        // Headlights (Front)
        val hlEm = if (physics.isHeadlightsOn) 1.0f else 0.15f
        val hlCol = if (physics.isHeadlightsOn) 1.0f else 0.6f
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -0.82f, 1.15f, 3.46f, 0.32f, 0.24f, 0.10f, hlCol, hlCol * 0.95f, hlCol * 0.70f, emissive = hlEm)
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg,  0.82f, 1.15f, 3.46f, 0.32f, 0.24f, 0.10f, hlCol, hlCol * 0.95f, hlCol * 0.70f, emissive = hlEm)

        // Brake Lights + Reverse Lights + Turn Indicators (Rear)
        val braking = inputs.brake || inputs.handbrake
        val brEm = if (braking) 1.0f else 0.28f
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -0.85f, 0.76f, -4.22f, 0.36f, 0.22f, 0.10f, 1f, 0.08f, 0.08f, emissive = brEm)
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg,  0.85f, 0.76f, -4.22f, 0.36f, 0.22f, 0.10f, 1f, 0.08f, 0.08f, emissive = brEm)

        val revEm = if (physics.gear == -1) 1.0f else 0.1f
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -0.35f, 0.76f, -4.22f, 0.24f, 0.20f, 0.10f, 0.95f, 0.97f, 1.0f, emissive = revEm)
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg,  0.35f, 0.76f, -4.22f, 0.24f, 0.20f, 0.10f, 0.95f, 0.97f, 1.0f, emissive = revEm)

        val blinkOn = ((blinkTimer * 2.8f).toInt() % 2 == 0)
        if (physics.isLeftIndicatorOn && blinkOn) {
            drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -1.12f, 0.76f, -4.22f, 0.22f, 0.22f, 0.12f, 1f, 0.65f, 0.05f, emissive = 1f)
            drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -1.12f, 1.15f,  3.46f, 0.20f, 0.20f, 0.12f, 1f, 0.65f, 0.05f, emissive = 1f)
        }
        if (physics.isRightIndicatorOn && blinkOn) {
            drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 1.12f, 0.76f, -4.22f, 0.22f, 0.22f, 0.12f, 1f, 0.65f, 0.05f, emissive = 1f)
            drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 1.12f, 1.15f,  3.46f, 0.20f, 0.20f, 0.12f, 1f, 0.65f, 0.05f, emissive = 1f)
        }

        // 6 Rotating Wheels (Front 2 visually steer)
        val wheelAngleDeg = (physics.wheelSpinRad * 180f / PI.toFloat())
        val frontSteerDeg = -physics.steerInputNorm * 28f
        val wheelPositions = listOf(
            Triple(-1.14f, 0.52f, 2.35f) to frontSteerDeg,
            Triple( 1.14f, 0.52f, 2.35f) to frontSteerDeg,
            Triple(-1.14f, 0.52f, -1.35f) to 0f,
            Triple( 1.14f, 0.52f, -1.35f) to 0f,
            Triple(-1.14f, 0.52f, -2.85f) to 0f,
            Triple( 1.14f, 0.52f, -2.85f) to 0f
        )
        for ((pos, steer) in wheelPositions) {
            drawWheel(tx, ty, tz, yawDeg, pitchDeg, rollDeg, pos.first, pos.second, pos.third, steer, wheelAngleDeg)
        }
    }

    private fun drawLoadedCargo(
        tx: Float, ty: Float, tz: Float,
        yawDeg: Float, pitchDeg: Float, rollDeg: Float
    ) {
        when (physics.cargo) {
            CargoType.WOODEN_LOGS -> {
                for (row in 0..1) {
                    for (col in -1..1) {
                        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, col * 0.62f, 1.48f + row * 0.56f, -1.65f, 0.54f, 0.54f, 4.7f, 0.48f, 0.28f, 0.13f)
                    }
                }
            }
            CargoType.FUEL_DRUMS -> {
                for (rowZ in -1..1) {
                    for (colX in listOf(-0.55f, 0.55f)) {
                        val isRed = (rowZ + 2) % 2 == 0
                        drawOrientedPart(
                            tx, ty, tz, yawDeg, pitchDeg, rollDeg,
                            colX, 1.65f, -1.65f + rowZ * 1.3f,
                            0.78f, 1.05f, 0.78f,
                            if (isRed) 0.88f else 0.14f,
                            if (isRed) 0.18f else 0.48f,
                            if (isRed) 0.14f else 0.85f,
                            isCyl = true
                        )
                    }
                }
            }
            CargoType.STEEL_PIPES -> {
                for (i in -1..1) {
                    drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, i * 0.55f, 1.52f, -1.65f, 0.44f, 0.44f, 5.1f, 0.62f, 0.66f, 0.72f)
                    drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, i * 0.55f, 1.98f, -1.65f, 0.44f, 0.44f, 5.1f, 0.54f, 0.58f, 0.64f)
                }
            }
            CargoType.HEAVY_MACHINERY -> {
                // Yellow excavator / bulldozer unit
                drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 1.85f, -1.75f, 1.95f, 1.35f, 3.2f, 0.94f, 0.72f, 0.08f)
                drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 2.75f, -1.35f, 1.25f, 0.95f, 1.35f, 0.20f, 0.24f, 0.28f)
            }
            else -> {
                // Crates / Cement bags / Food sacks / Bricks
                val col = when (physics.cargo) {
                    CargoType.CEMENT_BAGS -> floatArrayOf(0.68f, 0.70f, 0.72f)
                    CargoType.FOOD_SUPPLIES -> floatArrayOf(0.86f, 0.58f, 0.16f)
                    CargoType.AGRICULTURAL_PRODUCTS -> floatArrayOf(0.45f, 0.68f, 0.18f)
                    else -> floatArrayOf(0.75f, 0.35f, 0.16f)
                }
                drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -0.52f, 1.65f, -0.7f, 0.95f, 0.95f, 1.75f, col[0], col[1], col[2])
                drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg,  0.52f, 1.65f, -0.7f, 0.95f, 0.95f, 1.75f, col[0] * 0.9f, col[1] * 0.9f, col[2] * 0.9f)
                drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -0.52f, 1.65f, -2.7f, 0.95f, 0.95f, 1.75f, col[0] * 0.88f, col[1] * 0.88f, col[2] * 0.88f)
                drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg,  0.52f, 1.65f, -2.7f, 0.95f, 0.95f, 1.75f, col[0], col[1], col[2])
            }
        }
    }

    private fun drawCabinInterior(
        tx: Float, ty: Float, tz: Float,
        truckYawRad: Float, slopeRad: Float
    ) {
        val yawDeg = (truckYawRad * 180.0 / PI).toFloat()
        val pitchDeg = (slopeRad * 180f / PI.toFloat()) + physics.pitchDeg
        val rollDeg = physics.rollDeg
        val cab = paint.cabColorRgb

        // Dashboard console
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 1.92f, 2.35f, 2.25f, 0.42f, 0.55f, 0.12f, 0.14f, 0.17f)
        // Left & Right A-Pillars + Roof header
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, -1.06f, 2.52f, 2.38f, 0.12f, 1.1f, 0.12f, cab[0], cab[1], cab[2])
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg,  1.06f, 2.52f, 2.38f, 0.12f, 1.1f, 0.12f, cab[0], cab[1], cab[2])
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f, 3.05f, 2.38f, 2.24f, 0.16f, 0.18f, cab[0], cab[1], cab[2])

        // Rotating Steering Wheel
        val wheelRot = -physics.steerInputNorm * 145f
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, tx, ty, tz)
        Matrix.rotateM(model, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(model, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, rollDeg, 0f, 0f, 1f)
        Matrix.translateM(model, 0, -0.45f, 2.18f, 2.08f)
        Matrix.rotateM(model, 0, -28f, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, wheelRot, 0f, 0f, 1f)
        val wheelModel = model.clone()
        // Spokes
        Matrix.scaleM(model, 0, 0.42f, 0.06f, 0.05f)
        setMvpFromModel(mvp, vp, model)
        boxMesh.draw(shader, mvp, model, 0.85f, 0.55f, 0.14f)

        Matrix.scaleM(wheelModel, 0, 0.06f, 0.42f, 0.05f)
        setMvpFromModel(mvp, vp, wheelModel)
        boxMesh.draw(shader, mvp, wheelModel, 0.25f, 0.27f, 0.30f)

        // Hanging golden bell / marigold ornament swaying
        drawOrientedPart(tx, ty, tz, yawDeg, pitchDeg, rollDeg, 0f + physics.rollDeg * 0.02f, 2.86f, 2.36f, 0.10f, 0.16f, 0.10f, 1f, 0.78f, 0.12f, emissive = 0.25f)

        // Animated Windshield Wipers
        val wAng = physics.getWiperAngleDeg()
        for (wx in listOf(-0.48f, 0.42f)) {
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(model, 0, tx, ty, tz)
            Matrix.rotateM(model, 0, -yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(model, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.translateM(model, 0, wx, 2.15f, 2.42f)
            Matrix.rotateM(model, 0, wAng, 0f, 0f, 1f)
            Matrix.translateM(model, 0, 0f, 0.28f, 0f)
            Matrix.scaleM(model, 0, 0.035f, 0.56f, 0.03f)
            setMvpFromModel(mvp, vp, model)
            boxMesh.draw(shader, mvp, model, 0.08f, 0.08f, 0.09f)
        }
    }

    private fun drawWheel(
        tx: Float, ty: Float, tz: Float,
        yawDeg: Float, pitchDeg: Float, rollDeg: Float,
        lx: Float, ly: Float, lz: Float,
        steerDeg: Float, spinDeg: Float
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, tx, ty, tz)
        Matrix.rotateM(model, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(model, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, rollDeg, 0f, 0f, 1f)
        Matrix.translateM(model, 0, lx, ly, lz)
        Matrix.rotateM(model, 0, steerDeg, 0f, 1f, 0f)
        Matrix.rotateM(model, 0, spinDeg, 1f, 0f, 0f)
        val hubModel = model.clone()

        Matrix.scaleM(model, 0, 0.36f, 0.96f, 0.96f)
        setMvpFromModel(mvp, vp, model)
        cylMeshX.draw(shader, mvp, model, 0.11f, 0.11f, 0.12f)

        Matrix.scaleM(hubModel, 0, 0.40f, 0.48f, 0.48f)
        setMvpFromModel(mvp, vp, hubModel)
        cylMeshX.draw(shader, mvp, hubModel, 0.72f, 0.74f, 0.78f)
    }

    private fun drawRainParticles(cx: Float, cy: Float, cz: Float, dt: Float) {
        val count = if (physics.currentWeather == WeatherType.HEAVY_RAIN) 90 else 45
        for (i in 0 until count) {
            val d = rainDrops[i]
            d[1] -= 22f * dt
            if (d[1] < 0f) {
                d[1] = 13f
                d[0] = Random.nextFloat() * 24f - 12f
                d[2] = Random.nextFloat() * 24f - 12f
            }
            drawBoxAt(cx + d[0], cy + d[1], cz + d[2], 0.03f, 0.65f, 0.03f, 0f, 0.75f, 0.85f, 0.95f, emissive = 0.4f)
        }
    }

    private fun drawBoxAt(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        yawDeg: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
        isCyl: Boolean = false,
        localOffsetX: Float = 0f,
        localOffsetZ: Float = 0f
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(model, 0, -yawDeg, 0f, 1f, 0f)
        if (localOffsetX != 0f || localOffsetZ != 0f) {
            Matrix.translateM(model, 0, localOffsetX, 0f, localOffsetZ)
        }
        Matrix.scaleM(model, 0, sx, sy, sz)
        setMvpFromModel(mvp, vp, model)
        (if (isCyl) cylMeshY else boxMesh).draw(shader, mvp, model, r, g, b, emissive)
    }

    private fun drawConeAt(x: Float, y: Float, z: Float, diameter: Float, height: Float, r: Float, g: Float, b: Float) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, diameter, height, diameter)
        setMvpFromModel(mvp, vp, model)
        coneMesh.draw(shader, mvp, model, r, g, b)
    }

    private fun drawOrientedPart(
        tx: Float, ty: Float, tz: Float,
        yawDeg: Float, pitchDeg: Float, rollDeg: Float,
        lx: Float, ly: Float, lz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        emissive: Float = 0f,
        isCyl: Boolean = false
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, tx, ty, tz)
        Matrix.rotateM(model, 0, -yawDeg, 0f, 1f, 0f)
        Matrix.rotateM(model, 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(model, 0, rollDeg, 0f, 0f, 1f)
        Matrix.translateM(model, 0, lx, ly, lz)
        Matrix.scaleM(model, 0, sx, sy, sz)
        setMvpFromModel(mvp, vp, model)
        (if (isCyl) cylMeshY else boxMesh).draw(shader, mvp, model, r, g, b, emissive)
    }

    private fun pushHudSnapshot() {
        val sample = physics.track.sampleAt(physics.s)
        val halfW = physics.track.biome.roadWidthMeters * 0.5f
        val distRem = (physics.totalDistanceMeters - physics.s).coerceAtLeast(0f)
        onHudUpdate(
            HudState(
                speedKmh = abs(physics.speedMs) * 3.6f,
                rpm = physics.rpm,
                gear = physics.gear,
                isReverse = physics.gear == -1,
                fuelLiters = physics.fuelLiters,
                maxFuelLiters = physics.maxFuelLiters,
                truckHealth = physics.truckHealth,
                cargoHealth = physics.cargoHealth,
                brakeTempC = physics.brakeTempC,
                isBrakeOverheated = physics.isBrakeOverheated,
                distanceRemainingMeters = distRem,
                totalDistanceMeters = physics.totalDistanceMeters,
                elapsedSeconds = physics.elapsedSeconds,
                timeLimitSeconds = physics.timeLimitSeconds,
                destinationName = physics.destinationName,
                cargoName = physics.cargo.displayName,
                isHeadlightsOn = physics.isHeadlightsOn,
                isLeftIndicatorOn = physics.isLeftIndicatorOn,
                isRightIndicatorOn = physics.isRightIndicatorOn,
                isHandbrakeOn = controlsRef.get().handbrake,
                isWipersOn = physics.isWipersOn,
                cameraMode = cameraMode,
                transmissionMode = physics.transmissionMode,
                steeringMode = physics.steeringMode,
                hazardAlert = physics.activeAlert,
                steeringAngleNorm = physics.steerInputNorm,
                roadCurvatureAhead = sample.curvature,
                playerLateralNorm = (physics.lateralOffset / halfW).coerceIn(-1f, 1f),
                roadSlopeDeg = (sample.slopeRad * 180f / PI.toFloat()),
                timeOfDayFactor = physics.timeOfDayFactor,
                weatherType = physics.currentWeather,
                biome = physics.track.biome,
                minimapNodes = physics.track.minimapNodes,
                progressRatio = (physics.s / physics.totalDistanceMeters).coerceIn(0f, 1f),
                outcome = physics.outcome,
                isPaused = paused,
                isFreeRoam = physics.isFreeRoam
            )
        )
    }
}
