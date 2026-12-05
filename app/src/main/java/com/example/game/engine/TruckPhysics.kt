package com.example.game.engine

import com.example.data.local.TruckUpgradeEntity
import com.example.game.model.CargoType
import com.example.game.model.HazardAlertType
import com.example.game.model.MissionOutcome
import com.example.game.model.MissionSpec
import com.example.game.model.SteeringMode
import com.example.game.model.TimeOfDay
import com.example.game.model.TransmissionMode
import com.example.game.model.TruckSpec
import com.example.game.model.WeatherType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class ControlInputs(
    val throttle: Boolean = false,
    val brake: Boolean = false,
    val reverseHeld: Boolean = false,
    val steerLeft: Boolean = false,
    val steerRight: Boolean = false,
    val wheelSteerNorm: Float? = null, // -1..1 when Steering Wheel UI is dragged
    val handbrake: Boolean = false,
    val horn: Boolean = false
)

class TruckPhysics(
    val truck: TruckSpec,
    val upgrades: TruckUpgradeEntity,
    val cargo: CargoType,
    val mission: MissionSpec?,
    val track: WorldTrack,
    val initialWeather: WeatherType,
    val initialTimeOfDay: TimeOfDay,
    var transmissionMode: TransmissionMode,
    var steeringMode: SteeringMode,
    var steeringSensitivity: Float = 1.0f
) {
    val isFreeRoam: Boolean = mission == null
    val totalDistanceMeters: Float = track.totalLengthMeters
    val destinationName: String = mission?.destinationCity ?: "All-India Free Roam Highway"

    // Effective upgraded stats
    private val enginePowerHp = truck.horsepower * (1f + (upgrades.engineLevel - 1) * 0.14f)
    private val brakePowerFactor = 1f + (upgrades.brakesLevel - 1) * 0.18f
    private val brakeCoolingFactor = truck.baseBrakeCooling * (1f + (upgrades.brakesLevel - 1) * 0.18f)
    private val suspensionStability = truck.baseSuspensionStability * (1f + (upgrades.suspensionLevel - 1) * 0.16f)
    val maxFuelLiters: Float = truck.baseFuelCapacityLiters + (upgrades.fuelTankLevel - 1) * 40f

    // Truck mass in tons (empty chassis ~7.5t + cargo weight)
    private val totalMassTons = 7.5f + cargo.weightTons
    private val topSpeedMs = (truck.topSpeedKmh / 3.6f) * (1f - (cargo.weightTons / 100f)).coerceIn(0.75f, 1.05f)

    // Dynamic physics state
    var s: Float = 16f
    var lateralOffset: Float = 0f
    var headingErrorRad: Float = 0f
    var speedMs: Float = 0f
    var rpm: Float = 820f
    var gear: Int = 1 // -1 = R, 0 = N, 1..5
    var steerInputNorm: Float = 0f
    var wheelSpinRad: Float = 0f

    // Suspension & body motion
    var pitchDeg: Float = 0f
    var rollDeg: Float = 0f
    var bounceY: Float = 0f
    private var bounceVelY: Float = 0f

    // Resources & health
    var fuelLiters: Float = maxFuelLiters * (mission?.startingFuelRatio ?: 1.0f)
    var truckHealth: Float = 100f
    var cargoHealth: Float = 100f
    var brakeTempC: Float = 45f
    var isBrakeOverheated: Boolean = false

    // Toggles
    var isHeadlightsOn: Boolean = initialTimeOfDay == TimeOfDay.NIGHT || initialTimeOfDay == TimeOfDay.DUSK
    var isLeftIndicatorOn: Boolean = false
    var isRightIndicatorOn: Boolean = false
    var isWipersOn: Boolean = initialWeather == WeatherType.LIGHT_RAIN || initialWeather == WeatherType.HEAVY_RAIN

    // Environment dynamics
    var elapsedSeconds: Float = 0f
    val timeLimitSeconds: Int = mission?.timeLimitSeconds ?: 9999
    var currentWeather: WeatherType = initialWeather
    var timeOfDayFactor: Float = initialTimeOfDay.ambientFactor

    // Status flags
    var activeAlert: HazardAlertType = HazardAlertType.NONE
    var isStuckInMud: Boolean = false
    var isInWater: Boolean = false
    var isSlipping: Boolean = false
    var nearFuelStation: Boolean = false
    var nearRepairGarage: Boolean = false
    var outcome: MissionOutcome = MissionOutcome.Active

    // Callbacks for sound triggers
    var onCollision: ((Float) -> Unit)? = null
    var onGearChanged: (() -> Unit)? = null

    private var collisionCooldown = 0f
    private var alertHoldTimer = 0f
    private var mudDragTimer = 0f
    private var wiperPhase = 0f

    fun getWiperAngleDeg(): Float {
        return if (isWipersOn) sin(wiperPhase) * 42f else -42f
    }

    fun shiftGearUp() {
        if (transmissionMode == TransmissionMode.MANUAL && gear < 5) {
            gear++
            onGearChanged?.invoke()
        }
    }

    fun shiftGearDown() {
        if (transmissionMode == TransmissionMode.MANUAL && gear > -1) {
            gear--
            onGearChanged?.invoke()
        }
    }

    fun setReverseMode(reverse: Boolean) {
        if (reverse) {
            if (gear != -1) {
                gear = -1
                onGearChanged?.invoke()
            }
        } else if (gear == -1) {
            gear = 1
            onGearChanged?.invoke()
        }
    }

    fun step(dtRaw: Float, inputs: ControlInputs) {
        if (outcome !is MissionOutcome.Active) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        elapsedSeconds += dt
        if (collisionCooldown > 0f) collisionCooldown -= dt
        if (alertHoldTimer > 0f) {
            alertHoldTimer -= dt
            if (alertHoldTimer <= 0f) activeAlert = HazardAlertType.NONE
        }
        if (isWipersOn) {
            wiperPhase += dt * if (currentWeather == WeatherType.HEAVY_RAIN) 5.2f else 3.4f
        }

        // Dynamic day-night cycle if configured
        if (initialTimeOfDay == TimeOfDay.DYNAMIC) {
            val cycle = sin(elapsedSeconds * 0.045f)
            timeOfDayFactor = (0.58f + cycle * 0.42f).coerceIn(0.15f, 1.0f)
        }

        val sample = track.sampleAt(s)
        val halfRoad = track.biome.roadWidthMeters * 0.5f

        // 1. Steering input smoothing
        val targetSteer = when {
            inputs.wheelSteerNorm != null -> inputs.wheelSteerNorm.coerceIn(-1f, 1f)
            inputs.steerLeft && !inputs.steerRight -> -1f
            inputs.steerRight && !inputs.steerLeft -> 1f
            else -> 0f
        } * steeringSensitivity.coerceIn(0.6f, 1.6f)

        val steerRate = if (abs(targetSteer) > 0.05f) 3.4f else 4.8f
        steerInputNorm += (targetSteer.coerceIn(-1f, 1f) - steerInputNorm) * (steerRate * dt).coerceAtMost(1f)

        // 2. Surface & Weather grip calculation
        val wetGrip = currentWeather.gripMultiplier
        var surfaceGrip = track.biome.baseGrip * wetGrip * (1f + (suspensionStability - 1f) * 0.25f)
        isInWater = sample.isWaterFord
        isStuckInMud = false
        isSlipping = false

        if (sample.isMudZone) {
            surfaceGrip *= 0.52f
            isSlipping = true
            setAlert(HazardAlertType.MUD_SLIP)
            if (abs(speedMs) < 3.5f && !inputs.throttle) {
                isStuckInMud = true
                setAlert(HazardAlertType.STUCK_IN_MUD)
            }
        } else if (currentWeather == WeatherType.HEAVY_RAIN && abs(speedMs) > 16f) {
            surfaceGrip *= 0.78f
            isSlipping = true
            setAlert(HazardAlertType.WET_SLIP)
        }

        if (sample.isBridge) {
            setAlert(HazardAlertType.BROKEN_BRIDGE)
            if (abs(speedMs) > 14f) {
                // Speeding over damaged wooden planks vibrates & hurts cargo
                cargoHealth = (cargoHealth - 3.5f * cargo.fragility * dt).coerceAtLeast(0f)
                bounceVelY += (sin(elapsedSeconds * 28f) * 1.6f) * dt
            }
        }

        if (isInWater) {
            setAlert(HazardAlertType.WATER_CROSSING)
            if (abs(speedMs) > 13.5f) {
                truckHealth = (truckHealth - 4.2f * dt).coerceAtLeast(0f)
            }
        }

        // 3. Transmission & Engine force
        if (inputs.reverseHeld) {
            gear = -1
        } else if (transmissionMode == TransmissionMode.AUTOMATIC) {
            if (inputs.brake && speedMs <= 0.4f && !inputs.throttle) {
                gear = -1
            } else if (inputs.throttle && gear <= 0) {
                gear = 1
            } else if (gear >= 1) {
                val speedKmh = abs(speedMs) * 3.6f
                val targetGear = when {
                    speedKmh < 16f -> 1
                    speedKmh < 32f -> 2
                    speedKmh < 52f -> 3
                    speedKmh < 74f -> 4
                    else -> 5
                }
                if (targetGear != gear) {
                    gear = targetGear
                    onGearChanged?.invoke()
                }
            }
        }

        val gearRatio = when (gear) {
            -1 -> -3.2f
            0 -> 0f
            1 -> 4.1f
            2 -> 2.75f
            3 -> 1.85f
            4 -> 1.25f
            else -> 0.90f
        }

        val effectiveThrottle = when {
            fuelLiters <= 0f -> 0f
            gear == -1 && inputs.brake && transmissionMode == TransmissionMode.AUTOMATIC -> 0.7f
            inputs.throttle -> 1f
            else -> 0f
        }

        val engineTorqueAccel = if (gear == 0 || effectiveThrottle <= 0f) {
            0f
        } else {
            val gearSign = if (gear == -1) -1f else 1f
            val baseAccel = (enginePowerHp / totalMassTons) * 0.28f * (abs(gearRatio) * 0.45f)
            val gripLimited = baseAccel * surfaceGrip.coerceIn(0.35f, 1.1f)
            gearSign * effectiveThrottle * gripLimited
        }

        // Slope gravity force (downhill accelerates, uphill slows heavy cargo!)
        val gravitySlopeAccel = -9.81f * sin(sample.slopeRad) * (1f + cargo.weightTons * 0.015f)

        // Rolling & aero & mud drag
        val mudDrag = if (sample.isMudZone) 2.8f else if (isInWater) 2.2f else 0.35f
        val dragAccel = -speedMs * (0.045f + mudDrag * 0.08f)

        // Braking & brake overheat simulation
        val brakingActive = (inputs.brake && !(gear == -1 && transmissionMode == TransmissionMode.AUTOMATIC && speedMs <= 0.3f)) || inputs.handbrake
        if (brakingActive && abs(speedMs) > 1.5f) {
            val downhillHeatBoost = if (sample.slopeRad < -0.04f) 1.85f else 1.0f
            val weightHeatBoost = 0.85f + cargo.weightTons * 0.03f
            brakeTempC = (brakeTempC + 26f * downhillHeatBoost * weightHeatBoost * dt).coerceAtMost(240f)
        } else {
            brakeTempC = (brakeTempC - 18f * brakeCoolingFactor * dt).coerceAtLeast(42f)
        }

        if (brakeTempC >= 185f) {
            isBrakeOverheated = true
            setAlert(HazardAlertType.BRAKE_OVERHEAT)
        } else if (brakeTempC < 145f) {
            isBrakeOverheated = false
        }

        val brakeEfficiency = if (isBrakeOverheated) 0.42f else 1.0f
        val brakeDecelMag = when {
            inputs.handbrake -> 11.5f * brakePowerFactor * surfaceGrip
            brakingActive -> 10.5f * brakePowerFactor * brakeEfficiency * surfaceGrip
            else -> 0f
        }

        var netAccel = engineTorqueAccel + gravitySlopeAccel + dragAccel
        if (brakeDecelMag > 0f) {
            if (abs(speedMs) < brakeDecelMag * dt) {
                speedMs = 0f
                netAccel = 0f
            } else {
                netAccel -= kotlin.math.sign(speedMs) * brakeDecelMag
            }
        }

        // Integrate speed
        val maxGearSpeedMs = when (gear) {
            -1 -> 7.5f
            1 -> topSpeedMs * 0.28f
            2 -> topSpeedMs * 0.48f
            3 -> topSpeedMs * 0.68f
            4 -> topSpeedMs * 0.86f
            else -> topSpeedMs
        }
        speedMs = (speedMs + netAccel * dt).coerceIn(-8.5f, maxGearSpeedMs * 1.12f)
        if (abs(speedMs) < 0.05f && effectiveThrottle == 0f && abs(gravitySlopeAccel) < 0.5f) {
            speedMs = 0f
        }

        // RPM calculation
        val targetRpm = if (gear == 0) {
            800f + effectiveThrottle * 1800f
        } else {
            val ratioSpeed = (abs(speedMs) / maxGearSpeedMs.coerceAtLeast(1f)).coerceIn(0f, 1.15f)
            (820f + ratioSpeed * 2250f + effectiveThrottle * 320f).coerceIn(750f, 3400f)
        }
        rpm += (targetRpm - rpm) * (6f * dt).coerceAtMost(1f)

        // 4. Steering & Lateral Movement
        val speedFactor = (abs(speedMs) / 14f).coerceIn(0f, 1f)
        val steerResponse = steerInputNorm * speedFactor * 1.18f * surfaceGrip.coerceIn(0.45f, 1.05f)
        val steerSign = if (speedMs >= -0.1f) 1f else -1f
        headingErrorRad = (headingErrorRad + steerResponse * steerSign * dt).coerceIn(-0.95f, 0.95f)

        // Subtle road curvature pulls heading naturally
        headingErrorRad -= sample.curvature * speedMs * 0.72f * dt

        val prevS = s
        s += cos(headingErrorRad) * speedMs * dt
        lateralOffset += sin(headingErrorRad) * speedMs * dt
        wheelSpinRad += (speedMs / 0.52f) * dt

        // Keep road bounds & guardrail / cliff collision
        val maxEdge = if (sample.isBridge) halfRoad - 1.15f else halfRoad - 0.6f
        if (abs(lateralOffset) > maxEdge) {
            val impactSpeed = abs(speedMs)
            lateralOffset = lateralOffset.coerceIn(-maxEdge, maxEdge)
            headingErrorRad *= 0.35f
            speedMs *= 0.65f
            if (impactSpeed > 4.5f && collisionCooldown <= 0f) {
                val dmg = (impactSpeed * 0.9f).coerceIn(2f, 18f)
                truckHealth = (truckHealth - dmg).coerceAtLeast(0f)
                cargoHealth = (cargoHealth - dmg * 0.75f * cargo.fragility).coerceAtLeast(0f)
                bounceVelY += 1.8f
                collisionCooldown = 0.65f
                onCollision?.invoke((impactSpeed / 22f).coerceIn(0.25f, 1f))
            }
        }
        if (s < 8f) {
            s = 8f
            speedMs = max(0f, speedMs)
        }

        // 5. Suspension pitch, roll, bounce & cargo stability
        val targetPitch = (-netAccel * 0.42f + (sample.slopeRad * 180f / PI.toFloat()) * 0.15f).coerceIn(-5f, 5f)
        val lateralG = steerInputNorm * (speedMs * speedMs) * 0.018f
        val targetRoll = (lateralG * cargo.cgHeightFactor / suspensionStability).coerceIn(-12f, 12f)
        pitchDeg += (targetPitch - pitchDeg) * (6f * dt).coerceAtMost(1f)
        rollDeg += (targetRoll - rollDeg) * (5.5f * dt).coerceAtMost(1f)

        // Vertical spring damper
        val springForce = -42f * bounceY - 7.5f * bounceVelY
        bounceVelY += springForce * dt
        bounceY = (bounceY + bounceVelY * dt).coerceIn(-0.45f, 0.55f)

        // Reckless cornering damages fragile cargo
        if (abs(rollDeg) > 7.8f) {
            setAlert(HazardAlertType.CARGO_SHIFT)
            cargoHealth = (cargoHealth - 5.0f * cargo.fragility * dt).coerceAtLeast(0f)
        }

        // 6. Fuel consumption
        if (fuelLiters > 0f && abs(speedMs) > 0.2f) {
            val uphillExtra = if (sample.slopeRad > 0.02f) 1.55f else 1.0f
            val consumptionPerSec = (0.045f + effectiveThrottle * 0.12f) * cargo.fuelPenaltyFactor * uphillExtra
            fuelLiters = (fuelLiters - consumptionPerSec * dt).coerceAtLeast(0f)
        }
        if (fuelLiters > 0f && fuelLiters < maxFuelLiters * 0.18f && activeAlert == HazardAlertType.NONE) {
            setAlert(HazardAlertType.LOW_FUEL)
        }

        // 7. Update hazards, wildlife & check collisions
        updateHazardsAndCollisions(dt, inputs.horn)

        // 8. Update traffic & check collisions
        updateTraffic(dt)

        // 9. Check Fuel Station & Repair Garage interaction
        nearFuelStation = false
        nearRepairGarage = false
        for (st in track.stations) {
            if (abs(s - st.s) < 16f && abs(lateralOffset - st.sideSign * (halfRoad - 1.5f)) < 5.5f) {
                if (st.kind == StationKind.FUEL_STATION) {
                    nearFuelStation = true
                    if (abs(speedMs) < 5f && fuelLiters < maxFuelLiters) {
                        fuelLiters = (fuelLiters + 32f * dt).coerceAtMost(maxFuelLiters)
                        setAlert(HazardAlertType.REFUELING)
                    }
                } else {
                    nearRepairGarage = true
                    if (abs(speedMs) < 5f && truckHealth < 100f) {
                        truckHealth = (truckHealth + 25f * dt).coerceAtMost(100f)
                        setAlert(HazardAlertType.REPAIRING)
                    }
                }
            }
        }

        // 10. Check Mission Win / Loss conditions
        if (truckHealth <= 0f) {
            outcome = MissionOutcome.Failed("Truck destroyed due to severe collision damage.")
        } else if (cargoHealth <= 0f) {
            outcome = MissionOutcome.Failed("Cargo was completely ruined from reckless driving.")
        } else if (fuelLiters <= 0f && abs(speedMs) < 0.25f) {
            outcome = MissionOutcome.Failed("Ran out of diesel before reaching a fuel station.")
        } else if (!isFreeRoam && elapsedSeconds > timeLimitSeconds) {
            outcome = MissionOutcome.Failed("Delivery time expired! Route took too long.")
        } else if (s >= totalDistanceMeters - 18f) {
            if (isFreeRoam) {
                // Loop smoothly in Free Roam!
                s = 25f
                if (prevS < totalDistanceMeters - 18f) {
                    // Keep driving seamlessly
                }
            } else {
                val base = mission!!.baseRewardInr
                val cargoBonus = ((cargoHealth / 100f) * base * 0.35f * cargo.rewardBonusMultiplier).toInt()
                val timeLeftRatio = ((timeLimitSeconds - elapsedSeconds) / timeLimitSeconds.toFloat()).coerceIn(0f, 1f)
                val timeBonus = (timeLeftRatio * base * 0.25f).toInt()
                val stars = when {
                    cargoHealth >= 88f && timeLeftRatio >= 0.25f -> 3
                    cargoHealth >= 65f -> 2
                    else -> 1
                }
                outcome = MissionOutcome.Completed(
                    baseRewardInr = base,
                    cargoBonusInr = cargoBonus,
                    timeBonusInr = timeBonus,
                    totalEarnedInr = base + cargoBonus + timeBonus,
                    elapsedSeconds = elapsedSeconds.toInt(),
                    cargoIntegrity = cargoHealth,
                    stars = stars
                )
            }
        }
    }

    private fun updateHazardsAndCollisions(dt: Float, hornPressed: Boolean) {
        val halfRoad = track.biome.roadWidthMeters * 0.5f
        for (hz in track.hazards) {
            val ds = hz.s - s
            if (abs(ds) > 95f) continue

            when (hz.kind) {
                HazardKind.FALLING_BOULDER -> {
                    if (!hz.triggered && ds in 15f..70f) {
                        hz.triggered = true
                        setAlert(HazardAlertType.FALLING_ROCKS)
                    }
                    if (hz.triggered && hz.yOffset > 0f) {
                        hz.vy -= 18f * dt
                        hz.yOffset = (hz.yOffset + hz.vy * dt).coerceAtLeast(0f)
                        if (hz.yOffset == 0f && abs(hz.vy) > 4f) {
                            hz.vy = -hz.vy * 0.28f
                        }
                    }
                    if (abs(ds) < 3.0f && hz.yOffset < 2.2f && abs(lateralOffset - hz.lateralOffset) < hz.radius + 1.0f) {
                        applyHazardHit(14f, 12f, 2.2f)
                    }
                }
                HazardKind.LANDSLIDE_ROCKS -> {
                    if (ds in 8f..55f) setAlert(HazardAlertType.LANDSLIDE)
                    if (abs(ds) < 3.0f && abs(lateralOffset - hz.lateralOffset) < hz.radius + 1.0f) {
                        applyHazardHit(13f, 11f, 2.0f)
                    }
                }
                HazardKind.POTHOLE -> {
                    if (abs(ds) < 2.2f && abs(lateralOffset - hz.lateralOffset) < hz.radius + 0.85f && abs(speedMs) > 7f) {
                        if (collisionCooldown <= 0f) {
                            bounceVelY -= 2.4f
                            val impact = (abs(speedMs) * 0.35f).coerceIn(1.5f, 7f)
                            truckHealth = (truckHealth - impact * 0.6f).coerceAtLeast(0f)
                            cargoHealth = (cargoHealth - impact * cargo.fragility).coerceAtLeast(0f)
                            collisionCooldown = 0.7f
                            onCollision?.invoke(0.35f)
                        }
                    }
                }
                HazardKind.MUD_PATCH -> {
                    if (abs(ds) < 4.5f && abs(lateralOffset - hz.lateralOffset) < hz.radius + 1.1f) {
                        mudDragTimer += dt
                        speedMs *= (1f - 1.4f * dt).coerceAtLeast(0.4f)
                        isSlipping = true
                        setAlert(HazardAlertType.MUD_SLIP)
                    }
                }
                HazardKind.WILDLIFE_ELEPHANT -> {
                    if (ds in 5f..65f) {
                        setAlert(HazardAlertType.WILDLIFE)
                    }
                    val walkSpeed = if (hornPressed && ds in -10f..75f) 4.8f else 1.4f
                    hz.currentLateral += hz.lateralWalkDir * walkSpeed * dt
                    if (hz.currentLateral > halfRoad + 2.5f) hz.lateralWalkDir = -1f
                    if (hz.currentLateral < -halfRoad - 2.5f) hz.lateralWalkDir = 1f
                    if (abs(ds) < 3.2f && abs(lateralOffset - hz.currentLateral) < hz.radius + 1.1f) {
                        applyHazardHit(16f, 14f, 1.8f)
                    }
                }
            }
        }
    }

    private fun updateTraffic(dt: Float) {
        for (tv in track.traffic) {
            tv.s += tv.direction * tv.baseSpeedMs * dt
            if (tv.s < 80f) tv.s = totalDistanceMeters - 100f
            if (tv.s > totalDistanceMeters - 90f) tv.s = 90f

            val ds = abs(tv.s - s)
            val halfLen = when (tv.kind) {
                TrafficKind.CAR -> 2.3f
                TrafficKind.BUS -> 4.6f
                TrafficKind.TRUCK -> 4.3f
            }
            if (ds < halfLen + 2.8f && abs(lateralOffset - tv.laneOffset) < 2.25f) {
                applyHazardHit(16f, 15f, 2.4f)
            }
        }
    }

    private fun applyHazardHit(truckDmgBase: Float, cargoDmgBase: Float, bounceKick: Float) {
        if (collisionCooldown > 0f) return
        val speedRatio = (abs(speedMs) / 14f).coerceIn(0.35f, 1.5f)
        truckHealth = (truckHealth - truckDmgBase * speedRatio).coerceAtLeast(0f)
        cargoHealth = (cargoHealth - cargoDmgBase * speedRatio * cargo.fragility).coerceAtLeast(0f)
        speedMs *= 0.35f
        bounceVelY += bounceKick
        collisionCooldown = 0.9f
        onCollision?.invoke(speedRatio.coerceIn(0.3f, 1f))
    }

    private fun setAlert(alert: HazardAlertType) {
        activeAlert = alert
        alertHoldTimer = 1.6f
    }
}
