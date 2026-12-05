package com.example.ui.screens

import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.GameSettingsEntity
import com.example.data.local.PlayerProfileEntity
import com.example.data.local.TruckUpgradeEntity
import com.example.game.audio.TruckAudioEngine
import com.example.game.engine.ControlInputs
import com.example.game.engine.TruckGlRenderer
import com.example.game.engine.TruckPhysics
import com.example.game.engine.WorldTrack
import com.example.game.model.CameraMode
import com.example.game.model.CargoType
import com.example.game.model.EnvironmentBiome
import com.example.game.model.GameCatalog
import com.example.game.model.HudState
import com.example.game.model.MissionOutcome
import com.example.game.model.MissionSpec
import com.example.game.model.SteeringMode
import com.example.game.model.TimeOfDay
import com.example.game.model.TransmissionMode
import com.example.game.model.WeatherType

@Composable
fun DrivingScreen(
    sessionId: Int,
    mission: MissionSpec?,
    cargo: CargoType,
    biome: EnvironmentBiome,
    weather: WeatherType,
    timeOfDay: TimeOfDay,
    profile: PlayerProfileEntity,
    upgrades: Map<String, TruckUpgradeEntity>,
    settings: GameSettingsEntity,
    onMissionCompleted: (missionId: Int?, earnedInr: Int, distanceKm: Float, elapsedSec: Int, cargoIntegrity: Float, stars: Int) -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val truck = remember(profile.selectedTruckId) { GameCatalog.truckById(profile.selectedTruckId) }
    val paint = remember(profile.selectedPaintId) { GameCatalog.paintById(profile.selectedPaintId) }
    val truckUpgrade = remember(upgrades, truck.id) { upgrades[truck.id] ?: TruckUpgradeEntity(truck.id) }
    val transMode = remember(settings.transmissionMode) {
        runCatching { TransmissionMode.valueOf(settings.transmissionMode) }.getOrDefault(TransmissionMode.AUTOMATIC)
    }
    val steerMode = remember(settings.steeringMode) {
        runCatching { SteeringMode.valueOf(settings.steeringMode) }.getOrDefault(SteeringMode.BUTTONS)
    }

    val audioEngine = remember(sessionId) {
        TruckAudioEngine().apply { setSoundEnabled(settings.soundEnabled) }
    }

    val physics = remember(sessionId) {
        val trackLen = mission?.distanceMeters ?: 4200f
        val track = WorldTrack(biome = biome, totalLengthMeters = trackLen)
        TruckPhysics(
            truck = truck,
            upgrades = truckUpgrade,
            cargo = cargo,
            mission = mission,
            track = track,
            initialWeather = weather,
            initialTimeOfDay = timeOfDay,
            transmissionMode = transMode,
            steeringMode = steerMode,
            steeringSensitivity = settings.steeringSensitivity
        ).apply {
            onCollision = { intensity -> audioEngine.triggerCollision(intensity) }
            onGearChanged = { audioEngine.triggerGearShift() }
        }
    }

    var hudState by remember(sessionId) {
        mutableStateOf(
            HudState(
                totalDistanceMeters = physics.totalDistanceMeters,
                distanceRemainingMeters = physics.totalDistanceMeters,
                destinationName = physics.destinationName,
                cargoName = cargo.displayName,
                biome = biome,
                weatherType = weather,
                transmissionMode = transMode,
                steeringMode = steerMode,
                isFreeRoam = mission == null
            )
        )
    }

    val renderer = remember(sessionId) {
        TruckGlRenderer(
            physics = physics,
            paint = paint,
            audioEngine = audioEngine,
            onHudUpdate = { hudState = it }
        ).apply {
            highGraphics = settings.highGraphics
        }
    }

    // Record completion reward once
    var rewardRecorded by remember(sessionId) { mutableStateOf(false) }
    LaunchedEffect(hudState.outcome) {
        val out = hudState.outcome
        if (out is MissionOutcome.Completed && !rewardRecorded) {
            rewardRecorded = true
            onMissionCompleted(
                mission?.id,
                out.totalEarnedInr,
                physics.totalDistanceMeters / 1000f,
                out.elapsedSeconds,
                out.cargoIntegrity,
                out.stars
            )
        }
    }

    // Pause / Back button handling
    BackHandler {
        renderer.paused = !renderer.paused
    }

    // Input state holder synced atomically to GL thread
    var inputState by remember(sessionId) { mutableStateOf(ControlInputs()) }
    fun updateInputs(transform: (ControlInputs) -> ControlInputs) {
        val next = transform(inputState)
        inputState = next
        renderer.controlsRef.set(next)
    }

    // Focus requester for PC / Laptop keyboard controls
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(sessionId) {
        runCatching { focusRequester.requestFocus() }
    }

    // Audio lifecycle + GLSurfaceView lifecycle
    var glSurfaceViewRef by remember { mutableStateOf<GLSurfaceView?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, sessionId) {
        audioEngine.start()
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> {
                    glSurfaceViewRef?.onPause()
                    renderer.paused = true
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(obs)
            audioEngine.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false

                when (event.key) {
                    Key.W, Key.DirectionUp -> {
                        updateInputs { it.copy(throttle = isDown) }
                        true
                    }
                    Key.S, Key.DirectionDown -> {
                        updateInputs { it.copy(brake = isDown) }
                        true
                    }
                    Key.A, Key.DirectionLeft -> {
                        updateInputs { it.copy(steerLeft = isDown) }
                        true
                    }
                    Key.D, Key.DirectionRight -> {
                        updateInputs { it.copy(steerRight = isDown) }
                        true
                    }
                    Key.Spacebar -> {
                        updateInputs { it.copy(handbrake = isDown) }
                        true
                    }
                    Key.H -> {
                        updateInputs { it.copy(horn = isDown) }
                        true
                    }
                    Key.L -> {
                        if (isDown) physics.isHeadlightsOn = !physics.isHeadlightsOn
                        true
                    }
                    Key.C -> {
                        if (isDown) {
                            val modes = CameraMode.entries
                            renderer.cameraMode = modes[(renderer.cameraMode.ordinal + 1) % modes.size]
                        }
                        true
                    }
                    Key.E -> {
                        if (isDown) physics.shiftGearUp()
                        true
                    }
                    Key.Q -> {
                        if (isDown) physics.shiftGearDown()
                        true
                    }
                    Key.Escape -> {
                        if (isDown) renderer.paused = !renderer.paused
                        true
                    }
                    else -> false
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(2)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                    glSurfaceViewRef = this
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        DrivingHudOverlay(
            hud = hudState,
            playerMoneyInr = profile.moneyInr,
            onThrottleChanged = { down -> updateInputs { it.copy(throttle = down) } },
            onBrakeChanged = { down -> updateInputs { it.copy(brake = down) } },
            onSteerLeftChanged = { down -> updateInputs { it.copy(steerLeft = down) } },
            onSteerRightChanged = { down -> updateInputs { it.copy(steerRight = down) } },
            onWheelSteerDrag = { norm -> updateInputs { it.copy(wheelSteerNorm = norm) } },
            onHornChanged = { down -> updateInputs { it.copy(horn = down) } },
            onToggleHandbrake = { updateInputs { it.copy(handbrake = !it.handbrake) } },
            onToggleReverse = {
                val nextRev = physics.gear != -1
                physics.setReverseMode(nextRev)
                updateInputs { it.copy(reverseHeld = nextRev) }
            },
            onGearUp = { physics.shiftGearUp() },
            onGearDown = { physics.shiftGearDown() },
            onToggleHeadlights = { physics.isHeadlightsOn = !physics.isHeadlightsOn },
            onToggleWipers = { physics.isWipersOn = !physics.isWipersOn },
            onToggleLeftIndicator = {
                physics.isLeftIndicatorOn = !physics.isLeftIndicatorOn
                if (physics.isLeftIndicatorOn) physics.isRightIndicatorOn = false
            },
            onToggleRightIndicator = {
                physics.isRightIndicatorOn = !physics.isRightIndicatorOn
                if (physics.isRightIndicatorOn) physics.isLeftIndicatorOn = false
            },
            onCycleCamera = {
                val modes = CameraMode.entries
                renderer.cameraMode = modes[(renderer.cameraMode.ordinal + 1) % modes.size]
            },
            onTogglePause = { renderer.paused = !renderer.paused },
            onRestart = onRestart,
            onExitToMenu = onExitToMenu
        )
    }
}
