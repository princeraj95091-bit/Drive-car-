package com.example.engine

import com.example.data.CarSpec
import com.example.data.LevelConfig
import com.example.data.TransmissionMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class DrivingPhase {
    COUNTDOWN,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED_WRECKED,
    FAILED_TIME_UP
}

enum class TrafficKind(
    val widthUnits: Float,
    val heightUnits: Float,
    val baseColorHex: Long,
    val roofColorHex: Long
) {
    SEDAN(0.28f, 0.24f, 0xFFCBD5E1, 0xFF94A3B8),
    HATCHBACK(0.26f, 0.23f, 0xFF38BDF8, 0xFF0284C7),
    TAXI(0.28f, 0.24f, 0xFFFACC15, 0xFFEAB308),
    SUV(0.32f, 0.30f, 0xFF475569, 0xFF334155),
    TRUCK(0.36f, 0.44f, 0xFFE2E8F0, 0xFF64748B),
    SPORTS(0.29f, 0.20f, 0xFFF97316, 0xFFEA580C),
    POLICE(0.28f, 0.25f, 0xFF0F172A, 0xFFF8FAFC)
}

data class RoadProp(
    val offsetX: Float, // negative = left side of road, positive = right side of road (in road-width units)
    val kind: PropKind
)

enum class PropKind {
    TREE_PINE, TREE_PALM, CACTUS, ROCK, LAMP_POST, BUILDING, SIGN_BOARD
}

data class RoadSegment(
    val index: Int,
    val worldZ: Float,
    val curve: Float,
    val elevation: Float,
    val isFinishLine: Boolean = false,
    val isCheckpoint: Boolean = false,
    val propLeft: RoadProp? = null,
    val propRight: RoadProp? = null
)

data class TrafficVehicle(
    val id: Int,
    var laneIndex: Int,
    var targetLaneIndex: Int,
    var laneX: Float,        // -1f..1f in road coordinates
    var worldZ: Float,       // longitudinal position in meters
    var speedKmh: Float,
    val kind: TrafficKind,
    val colorHex: Long,
    var braking: Boolean = false,
    var blinkerTimer: Float = 0f,
    var blinkerDir: Int = 0, // -1 left, +1 right
    var nearMissAwarded: Boolean = false,
    var yieldCooldown: Float = 0f
)

data class RoadParticle(
    var x: Float,      // screen normalized -1..1
    var y: Float,      // screen normalized 0..1
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val colorHex: Long
)

data class HudPopup(
    val id: Int,
    val text: String,
    val colorHex: Long,
    var life: Float,
    val maxLife: Float
)

data class DrivingInput(
    val steering: Float = 0f,      // -1f left .. +1f right
    val gas: Boolean = false,
    val brake: Boolean = false,
    val horn: Boolean = false,
    val headlightsOn: Boolean = true,
    val turnSignal: Int = 0        // -1 left, 0 off, +1 right
)

data class DrivingEvent(
    val type: EventType,
    val strength: Float = 1f
) {
    enum class EventType { CRASH, SCRAPE, NEAR_MISS, SHIFT, HORN, GO, FINISH, FAIL }
}

data class DrivingSnapshot(
    val phase: DrivingPhase = DrivingPhase.COUNTDOWN,
    val countdownValue: Int = 3,
    val speedKmh: Float = 0f,
    val maxSpeedKmh: Float = 185f,
    val rpmNormalized: Float = 0.14f, // 0..1
    val gear: Int = 1,                // -1=R, 0=N, 1..6
    val distanceMeters: Float = 0f,
    val totalDistanceMeters: Float = 1000f,
    val remainingTimeSeconds: Float = 60f,
    val elapsedSeconds: Float = 0f,
    val integrity: Float = 100f,      // 0..100
    val score: Int = 0,
    val nearMissCount: Int = 0,
    val crashCount: Int = 0,
    val topSpeedReachedKmh: Int = 0,
    val playerX: Float = 0f,
    val steeringAngle: Float = 0f,
    val isBraking: Boolean = false,
    val isOffRoad: Boolean = false,
    val screenShake: Float = 0f,
    val headlightsOn: Boolean = true,
    val turnSignal: Int = 0,
    val currentCurve: Float = 0f,
    val upcomingTurnDir: Int = 0,     // -1 sharp left, 0 straight, +1 sharp right
    val damageFlash: Float = 0f,
    val shiftFlash: Float = 0f,
    val starsPreview: Int = 3,
    val hornActive: Boolean = false
)

class DrivingEngine(
    val level: LevelConfig,
    val car: CarSpec,
    private var transmissionMode: TransmissionMode
) {
    companion object {
        const val SEGMENT_LENGTH_METERS = 10f
        const val DRAW_DISTANCE_SEGMENTS = 85
        private val TRAFFIC_PALETTE = longArrayOf(
            0xFFE2E8F0, 0xFF94A3B8, 0xFF3B82F6, 0xFF0EA5E9,
            0xFF10B981, 0xFFF59E0B, 0xFFF97316, 0xFFEF4444, 0xFF6366F1
        )
        // Upper speed ratios of car.topSpeedKmh for gears 1..6
        private val GEAR_MAX_RATIO = floatArrayOf(0.20f, 0.36f, 0.52f, 0.69f, 0.85f, 1.00f)
        private val GEAR_ACCEL_MULT = floatArrayOf(1.45f, 1.25f, 1.05f, 0.88f, 0.72f, 0.58f)
    }

    private val random = Random(level.level * 1973 + 42)
    val segments: List<RoadSegment>
    val traffic: MutableList<TrafficVehicle> = mutableListOf()
    val particles: MutableList<RoadParticle> = mutableListOf()
    val popups: MutableList<HudPopup> = mutableListOf()

    private var nextPopupId = 1
    private var phase: DrivingPhase = DrivingPhase.COUNTDOWN
    private var countdownTimer = 2.6f
    private var lastCountdownDigit = 4

    private var playerZ = 0f
    private var playerX = 0f // -1..1 on road, beyond ±1 is off-road
    private var speedKmh = 0f
    private var steeringVisual = 0f
    private var gear = 1
    private var rpm = 0.14f
    private var shiftCooldown = 0f
    private var shiftDipTimer = 0f

    private var integrity = 100f
    private var elapsedSeconds = 0f
    private var remainingTime = level.timeLimitSeconds
    private var score = 0
    private var nearMissCount = 0
    private var crashCount = 0
    private var topSpeedReachedKmh = 0

    private var screenShake = 0f
    private var damageFlash = 0f
    private var invulnTimer = 0f
    private var hornCooldown = 0f
    private var hornVisualTimer = 0f
    private var isOffRoad = false
    private var headlightState = level.biome.isNight || level.weather == com.example.data.WeatherType.RAIN || level.weather == com.example.data.WeatherType.FOG
    private var lastHeadlightToggle = false
    private var popupThrottle = 0f
    private var wheelDustTimer = 0f

    private val pendingEvents = mutableListOf<DrivingEvent>()

    init {
        segments = buildRoadSegments()
        spawnInitialTraffic()
    }

    fun setTransmissionMode(mode: TransmissionMode) {
        transmissionMode = mode
        if (mode == TransmissionMode.AUTO && gear == 0) {
            gear = 1
        }
    }

    fun toggleHeadlights(): Boolean {
        headlightState = !headlightState
        return headlightState
    }

    fun shiftUp() {
        if (phase != DrivingPhase.RUNNING && phase != DrivingPhase.COUNTDOWN) return
        if (gear < 6) {
            gear += 1
            if (gear == 0 && speedKmh > 5f) gear = 1
            shiftDipTimer = 0.14f
            pendingEvents.add(DrivingEvent(DrivingEvent.EventType.SHIFT, 0.8f))
        }
    }

    fun shiftDown() {
        if (phase != DrivingPhase.RUNNING && phase != DrivingPhase.COUNTDOWN) return
        if (gear > -1) {
            // Prevent accidental reverse while speeding forward
            if (gear == 1 && speedKmh > 18f) return
            gear -= 1
            shiftDipTimer = 0.12f
            pendingEvents.add(DrivingEvent(DrivingEvent.EventType.SHIFT, 0.7f))
        }
    }

    fun pause() {
        if (phase == DrivingPhase.RUNNING || phase == DrivingPhase.COUNTDOWN) {
            phase = DrivingPhase.PAUSED
        }
    }

    fun resume() {
        if (phase == DrivingPhase.PAUSED) {
            phase = if (countdownTimer > 0f) DrivingPhase.COUNTDOWN else DrivingPhase.RUNNING
        }
    }

    fun drainEvents(): List<DrivingEvent> {
        if (pendingEvents.isEmpty()) return emptyList()
        val copy = pendingEvents.toList()
        pendingEvents.clear()
        return copy
    }

    fun getCurrentSegmentIndex(): Int =
        ((playerZ / SEGMENT_LENGTH_METERS).toInt()).coerceIn(0, segments.lastIndex)

    fun laneCenterX(laneIndex: Int): Float {
        val count = level.laneCount.coerceAtLeast(2)
        val laneWidth = 2.0f / count
        return -1.0f + laneWidth * (laneIndex + 0.5f)
    }

    private fun buildRoadSegments(): List<RoadSegment> {
        val finishIndex = (level.distanceMeters / SEGMENT_LENGTH_METERS).roundToInt()
        val totalSegments = finishIndex + DRAW_DISTANCE_SEGMENTS + 20
        val list = ArrayList<RoadSegment>(totalSegments)

        var currentCurve = 0f
        var targetCurve = 0f
        var curveHoldRemaining = 28

        var elev = 0f
        var elevPhase = random.nextFloat() * PI.toFloat() * 2f
        val checkpointInterval = (finishIndex / 3).coerceAtLeast(25)

        for (i in 0 until totalSegments) {
            // Straight launch pad & finish pad
            if (i < 16 || i > finishIndex - 8) {
                targetCurve = 0f
                currentCurve *= 0.85f
            } else {
                curveHoldRemaining--
                if (curveHoldRemaining <= 0) {
                    val roll = random.nextFloat()
                    targetCurve = when {
                        roll < 0.25f -> 0f
                        roll < 0.625f -> -(0.35f + random.nextFloat() * 0.65f) * level.curveIntensity
                        else -> (0.35f + random.nextFloat() * 0.65f) * level.curveIntensity
                    }
                    curveHoldRemaining = 18 + random.nextInt(32)
                }
                currentCurve += (targetCurve - currentCurve) * 0.08f
            }

            elevPhase += 0.095f
            val targetElev = if (i < 12 || i > finishIndex - 6) 0f else sin(elevPhase) * 260f * level.hillIntensity
            elev += (targetElev - elev) * 0.14f

            val isLamp = i % 6 == 0
            val propLeft = pickProp(i, side = -1, isLamp = isLamp)
            val propRight = pickProp(i, side = 1, isLamp = isLamp)

            list.add(
                RoadSegment(
                    index = i,
                    worldZ = i * SEGMENT_LENGTH_METERS,
                    curve = currentCurve,
                    elevation = elev,
                    isFinishLine = i == finishIndex,
                    isCheckpoint = i > 0 && i < finishIndex && i % checkpointInterval == 0,
                    propLeft = propLeft,
                    propRight = propRight
                )
            )
        }
        return list
    }

    private fun pickProp(index: Int, side: Int, isLamp: Boolean): RoadProp? {
        if (level.biome.isNight) {
            if (isLamp) return RoadProp(side * 1.28f, PropKind.LAMP_POST)
            if (index % 4 == 0) {
                return RoadProp(side * (2.05f + random.nextFloat() * 1.1f), PropKind.BUILDING)
            }
            return null
        }

        if (index % 18 == 0 && side == 1) {
            return RoadProp(1.38f, PropKind.SIGN_BOARD)
        }
        if (index % 3 != 0) return null

        val kind = when (level.biome) {
            com.example.data.Biome.SUNRISE -> PropKind.TREE_PINE
            com.example.data.Biome.COASTAL -> PropKind.TREE_PALM
            com.example.data.Biome.CANYON -> if (random.nextFloat() < 0.45f) PropKind.CACTUS else PropKind.ROCK
            com.example.data.Biome.ALPINE -> if (random.nextFloat() < 0.72f) PropKind.TREE_PINE else PropKind.ROCK
            com.example.data.Biome.NIGHT_CITY -> PropKind.BUILDING
        }
        return RoadProp(side * (1.42f + random.nextFloat() * 1.35f), kind)
    }

    private fun spawnInitialTraffic() {
        val spacing = (level.distanceMeters / level.trafficCount.coerceAtLeast(1)).coerceAtLeast(52f)
        for (i in 0 until level.trafficCount) {
            val z = 115f + i * spacing + random.nextFloat() * 26f
            val lane = random.nextInt(level.laneCount)
            val kind = pickTrafficKind()
            val color = if (kind == TrafficKind.TAXI || kind == TrafficKind.POLICE || kind == TrafficKind.TRUCK) {
                kind.baseColorHex
            } else {
                TRAFFIC_PALETTE[random.nextInt(TRAFFIC_PALETTE.size)]
            }
            val speedRange = (level.trafficSpeedMaxKmh - level.trafficSpeedMinKmh).coerceAtLeast(10f)
            val spd = level.trafficSpeedMinKmh + random.nextFloat() * speedRange * (if (kind == TrafficKind.TRUCK) 0.72f else 1.0f)

            traffic.add(
                TrafficVehicle(
                    id = i + 1,
                    laneIndex = lane,
                    targetLaneIndex = lane,
                    laneX = laneCenterX(lane),
                    worldZ = z,
                    speedKmh = spd,
                    kind = kind,
                    colorHex = color
                )
            )
        }
    }

    private fun pickTrafficKind(): TrafficKind {
        val roll = random.nextFloat()
        return when {
            roll < 0.30f -> TrafficKind.SEDAN
            roll < 0.48f -> TrafficKind.HATCHBACK
            roll < 0.62f -> TrafficKind.SUV
            roll < 0.74f -> TrafficKind.TAXI
            roll < 0.85f -> TrafficKind.TRUCK
            roll < 0.94f -> TrafficKind.SPORTS
            else -> TrafficKind.POLICE
        }
    }

    fun step(rawDt: Float, input: DrivingInput): DrivingSnapshot {
        val dt = rawDt.coerceIn(0f, 0.05f)
        if (input.headlightsOn != lastHeadlightToggle) {
            lastHeadlightToggle = input.headlightsOn
            headlightState = input.headlightsOn
        }

        if (phase == DrivingPhase.PAUSED || phase == DrivingPhase.COMPLETED ||
            phase == DrivingPhase.FAILED_WRECKED || phase == DrivingPhase.FAILED_TIME_UP
        ) {
            return snapshot(input)
        }

        // Countdown phase — allows revving engine at the start line!
        if (phase == DrivingPhase.COUNTDOWN) {
            countdownTimer -= dt
            val digit = when {
                countdownTimer > 1.7f -> 3
                countdownTimer > 0.85f -> 2
                countdownTimer > 0f -> 1
                else -> 0
            }
            if (digit != lastCountdownDigit) {
                lastCountdownDigit = digit
                if (digit == 0) {
                    phase = DrivingPhase.RUNNING
                    pendingEvents.add(DrivingEvent(DrivingEvent.EventType.GO, 1f))
                    spawnPopup("GO!", 0xFF00E59B)
                }
            }
            val revTarget = if (input.gas) 0.78f else 0.16f
            rpm += (revTarget - rpm) * (dt * 7f)
            steeringVisual += (input.steering - steeringVisual) * (dt * 12f)
            updateParticles(dt)
            updatePopups(dt)
            return snapshot(input)
        }

        // ACTIVE RUNNING STEP
        elapsedSeconds += dt
        remainingTime = (remainingTime - dt).coerceAtLeast(0f)
        invulnTimer = max(0f, invulnTimer - dt)
        screenShake = max(0f, screenShake - dt * 2.8f)
        damageFlash = max(0f, damageFlash - dt * 2.2f)
        shiftCooldown = max(0f, shiftCooldown - dt)
        shiftDipTimer = max(0f, shiftDipTimer - dt)
        hornCooldown = max(0f, hornCooldown - dt)
        hornVisualTimer = max(0f, hornVisualTimer - dt)
        popupThrottle = max(0f, popupThrottle - dt)

        // Horn interaction makes nearby cars gently yield!
        if (input.horn && hornCooldown <= 0f) {
            hornCooldown = 0.55f
            hornVisualTimer = 0.28f
            pendingEvents.add(DrivingEvent(DrivingEvent.EventType.HORN, 1f))
            triggerTrafficYield()
        }

        // Steering smoothing & tire response
        steeringVisual += (input.steering - steeringVisual) * (dt * 11f)
        val seg = segments[getCurrentSegmentIndex()]
        val speedNorm = (abs(speedKmh) / car.topSpeedKmh).coerceIn(0f, 1.25f)
        val effectiveGrip = (car.grip * 0.65f + 0.35f) * level.gripFactor * (if (isOffRoad) 0.62f else 1.0f)

        // Acceleration & Braking Physics (per-gear torque curve!)
        val accelBase = 48f + car.acceleration * 42f
        val brakeBase = 78f + car.braking * 65f

        when {
            gear == -1 -> {
                // Reverse gear
                if (input.gas) {
                    speedKmh = max(-42f, speedKmh - accelBase * 0.7f * dt)
                } else if (input.brake) {
                    speedKmh = min(0f, speedKmh + brakeBase * dt)
                } else {
                    speedKmh *= (1f - 2.2f * dt)
                }
            }
            gear == 0 -> {
                // Neutral coasts gently
                if (input.brake) {
                    speedKmh = moveTowardZero(speedKmh, brakeBase * dt)
                } else {
                    speedKmh = moveTowardZero(speedKmh, 14f * dt)
                }
            }
            else -> {
                val gearIndex = (gear - 1).coerceIn(0, 5)
                val gearMaxSpeed = car.topSpeedKmh * GEAR_MAX_RATIO[gearIndex]
                val gearTorque = accelBase * GEAR_ACCEL_MULT[gearIndex]
                val gradeSlope = if (seg.index < segments.lastIndex) {
                    (segments[seg.index + 1].elevation - seg.elevation) * 0.08f
                } else 0f

                if (input.gas) {
                    if (speedKmh < gearMaxSpeed) {
                        val hillPenalty = (gradeSlope * 0.6f).coerceIn(-12f, 12f)
                        val drag = speedKmh * 0.14f
                        speedKmh += max(6f, gearTorque - drag - hillPenalty) * dt
                    } else if (transmissionMode == TransmissionMode.MANUAL) {
                        // Hit rev limiter in manual gear until user shifts up!
                        speedKmh += (gearMaxSpeed - speedKmh) * (dt * 6f)
                    }
                } else if (input.brake) {
                    if (speedKmh > 2f) {
                        speedKmh = max(0f, speedKmh - brakeBase * dt)
                    } else if (transmissionMode == TransmissionMode.AUTO) {
                        // Gentle reverse when holding brake from standstill in Auto
                        speedKmh = max(-36f, speedKmh - 26f * dt)
                    } else {
                        speedKmh = max(0f, speedKmh)
                    }
                } else {
                    // Realistic engine braking & rolling resistance
                    speedKmh = moveTowardZero(speedKmh, (16f + speedKmh * 0.09f) * dt)
                }

                // Off-road gravel resistance
                if (isOffRoad && speedKmh > 68f) {
                    speedKmh = max(68f, speedKmh - 56f * dt)
                    screenShake = max(screenShake, 0.16f)
                }
                speedKmh = speedKmh.coerceIn(-42f, car.topSpeedKmh)
            }
        }

        // Automatic gear shifting logic
        if (transmissionMode == TransmissionMode.AUTO) {
            if (speedKmh < -2f) {
                gear = -1
            } else {
                if (gear < 1) gear = 1
                val ratio = (speedKmh / car.topSpeedKmh).coerceIn(0f, 1f)
                val targetGear = when {
                    ratio < 0.17f -> 1
                    ratio < 0.32f -> 2
                    ratio < 0.48f -> 3
                    ratio < 0.65f -> 4
                    ratio < 0.81f -> 5
                    else -> 6
                }
                if (targetGear != gear && shiftCooldown <= 0f) {
                    if (targetGear > gear && input.gas) {
                        gear = targetGear
                        shiftCooldown = 0.28f
                        shiftDipTimer = 0.13f
                        pendingEvents.add(DrivingEvent(DrivingEvent.EventType.SHIFT, 0.55f))
                    } else if (targetGear < gear) {
                        gear = targetGear
                        shiftCooldown = 0.24f
                    }
                }
            }
        }

        // RPM calculation
        rpm = when (gear) {
            0 -> if (input.gas) min(0.95f, rpm + dt * 2.4f) else max(0.14f, rpm - dt * 2.2f)
            -1 -> (0.18f + (abs(speedKmh) / 42f) * 0.72f).coerceIn(0.15f, 0.96f)
            else -> {
                val gIdx = (gear - 1).coerceIn(0, 5)
                val prevMax = if (gIdx == 0) 0f else car.topSpeedKmh * GEAR_MAX_RATIO[gIdx - 1] * 0.78f
                val curMax = car.topSpeedKmh * GEAR_MAX_RATIO[gIdx]
                val span = (curMax - prevMax).coerceAtLeast(18f)
                val rawRpm = 0.20f + ((speedKmh - prevMax) / span) * 0.76f
                val targetRpm = rawRpm.coerceIn(0.14f, 0.98f) * (if (shiftDipTimer > 0f) 0.72f else 1f)
                rpm + (targetRpm - rpm) * (dt * 12f)
            }
        }

        // Lateral motion: player steering + curve centrifugal drift!
        val steerRate = (1.35f + car.handling * 0.85f) * effectiveGrip * (0.35f + min(1f, speedNorm * 1.4f) * 0.75f)
        val dirSign = if (speedKmh >= -0.5f) 1f else -1f
        playerX += steeringVisual * steerRate * dirSign * dt

        // Centrifugal push toward outside of curve (makes steering into bends feel REAL!)
        val centrifugal = seg.curve * (speedNorm * speedNorm) * (1.28f - car.grip * 0.30f) / level.gripFactor
        playerX -= centrifugal * dt
        playerX = playerX.coerceIn(-1.58f, 1.58f)
        isOffRoad = abs(playerX) > 1.04f

        // Advance forward distance (meters/sec = km/h / 3.6)
        playerZ = max(0f, playerZ + (speedKmh / 3.6f) * dt)
        val speedInt = speedKmh.roundToInt()
        if (speedInt > topSpeedReachedKmh) topSpeedReachedKmh = speedInt

        // Score trickle for driving fast & clean
        if (speedKmh > 60f && !isOffRoad) {
            score += (speedKmh * dt * 0.14f).roundToInt()
        }

        // Off-road gravel dust particles
        if (isOffRoad && abs(speedKmh) > 25f) {
            wheelDustTimer -= dt
            if (wheelDustTimer <= 0f) {
                wheelDustTimer = 0.05f
                spawnDustParticle()
            }
        }

        // Update Traffic & Collisions
        updateTraffic(dt)
        updateParticles(dt)
        updatePopups(dt)

        // Check End Conditions
        if (integrity <= 0f) {
            phase = DrivingPhase.FAILED_WRECKED
            pendingEvents.add(DrivingEvent(DrivingEvent.EventType.FAIL, 1f))
            return snapshot(input)
        }
        if (playerZ >= level.distanceMeters) {
            phase = DrivingPhase.COMPLETED
            val timeBonus = (remainingTime * 25f).roundToInt()
            val healthBonus = (integrity * 8f).roundToInt()
            score += timeBonus + healthBonus
            pendingEvents.add(DrivingEvent(DrivingEvent.EventType.FINISH, 1f))
            return snapshot(input)
        }
        if (remainingTime <= 0f) {
            phase = DrivingPhase.FAILED_TIME_UP
            pendingEvents.add(DrivingEvent(DrivingEvent.EventType.FAIL, 1f))
            return snapshot(input)
        }

        return snapshot(input)
    }

    private fun triggerTrafficYield() {
        for (v in traffic) {
            val dz = v.worldZ - playerZ
            if (dz in 14f..78f && abs(v.laneX - playerX) < 0.42f && v.yieldCooldown <= 0f) {
                val target = when {
                    v.laneIndex == 0 -> 1
                    v.laneIndex == level.laneCount - 1 -> level.laneCount - 2
                    playerX > v.laneX -> v.laneIndex - 1
                    else -> v.laneIndex + 1
                }.coerceIn(0, level.laneCount - 1)
                if (target != v.laneIndex) {
                    v.targetLaneIndex = target
                    v.blinkerDir = if (target > v.laneIndex) 1 else -1
                    v.blinkerTimer = 1.6f
                    v.yieldCooldown = 4f
                }
            }
        }
    }

    private fun updateTraffic(dt: Float) {
        val playerHalfWidth = 0.145f * car.widthScale
        for (v in traffic) {
            v.yieldCooldown = max(0f, v.yieldCooldown - dt)
            if (v.blinkerTimer > 0f) {
                v.blinkerTimer = max(0f, v.blinkerTimer - dt)
            }

            // Smooth lane change movement
            val targetX = laneCenterX(v.targetLaneIndex)
            val dxLane = targetX - v.laneX
            if (abs(dxLane) > 0.008f) {
                val stepLane = 0.55f * dt * (if (dxLane > 0) 1f else -1f)
                v.laneX = if (abs(stepLane) >= abs(dxLane)) {
                    v.laneIndex = v.targetLaneIndex
                    targetX
                } else {
                    v.laneX + stepLane
                }
            } else {
                v.laneIndex = v.targetLaneIndex
            }

            // Periodic lane change AI on higher levels
            if (level.laneChangeChance > 0f && v.worldZ in (playerZ + 45f)..(playerZ + 180f) &&
                v.laneIndex == v.targetLaneIndex && random.nextFloat() < level.laneChangeChance * dt * 0.25f
            ) {
                val dir = if (random.nextBoolean()) 1 else -1
                val candidate = (v.laneIndex + dir).coerceIn(0, level.laneCount - 1)
                if (candidate != v.laneIndex && isLaneClearAround(candidate, v.worldZ, v.id)) {
                    v.targetLaneIndex = candidate
                    v.blinkerDir = dir
                    v.blinkerTimer = 1.3f
                }
            }

            v.braking = false
            v.worldZ += (v.speedKmh / 3.6f) * dt

            // Wrap traffic ahead if left far behind so road stays lively until finish line
            if (v.worldZ < playerZ - 26f && playerZ < level.distanceMeters - 160f) {
                val aheadZ = playerZ + 220f + random.nextFloat() * 140f
                if (aheadZ < level.distanceMeters - 25f) {
                    val lane = random.nextInt(level.laneCount)
                    v.worldZ = aheadZ
                    v.laneIndex = lane
                    v.targetLaneIndex = lane
                    v.laneX = laneCenterX(lane)
                    v.nearMissAwarded = false
                    v.blinkerTimer = 0f
                }
            }

            // Collision & Near-Miss Check
            val dz = v.worldZ - playerZ
            val vHalfWidth = v.kind.widthUnits * 0.44f
            val overlapX = (playerHalfWidth + vHalfWidth) - abs(playerX - v.laneX)

            if (dz in -4.2f..6.2f && overlapX > 0.01f && invulnTimer <= 0f) {
                val relSpeed = max(18f, abs(speedKmh - v.speedKmh))
                val isGlancing = overlapX < 0.11f
                val armorMitigation = 1.15f - car.armor * 0.52f
                val rawDamage = if (isGlancing) 11f + relSpeed * 0.09f else 21f + relSpeed * 0.22f
                val dmg = (rawDamage * armorMitigation).coerceIn(8f, 40f)

                integrity = max(0f, integrity - dmg)
                crashCount += 1
                invulnTimer = 0.72f
                screenShake = if (isGlancing) 0.55f else 1.0f
                damageFlash = if (isGlancing) 0.45f else 0.90f
                v.braking = true

                // Bounce player clear of the obstacle
                val pushDir = if (playerX >= v.laneX) 1f else -1f
                playerX = (playerX + pushDir * (overlapX + 0.12f)).coerceIn(-1.45f, 1.45f)
                speedKmh = if (isGlancing) max(25f, speedKmh * 0.80f) else max(18f, speedKmh * 0.48f)

                spawnSparkBurst(if (playerX > v.laneX) -0.1f else 0.1f)
                spawnPopup(if (isGlancing) "SCRAPE" else "IMPACT!", 0xFFFF3B30)
                pendingEvents.add(
                    DrivingEvent(
                        if (isGlancing) DrivingEvent.EventType.SCRAPE else DrivingEvent.EventType.CRASH,
                        if (isGlancing) 0.6f else 1.0f
                    )
                )
            } else if (!v.nearMissAwarded && dz in -4.5f..1.0f && speedKmh >= 85f && invulnTimer <= 0f) {
                val lateralDist = abs(playerX - v.laneX)
                val closeThreshold = playerHalfWidth + vHalfWidth + 0.24f
                if (lateralDist < closeThreshold) {
                    v.nearMissAwarded = true
                    nearMissCount += 1
                    score += 120
                    if (popupThrottle <= 0f) {
                        spawnPopup("NEAR MISS +120", 0xFF00E59B)
                        popupThrottle = 0.65f
                    }
                    pendingEvents.add(DrivingEvent(DrivingEvent.EventType.NEAR_MISS, 0.7f))
                }
            }
        }
    }

    private fun isLaneClearAround(lane: Int, z: Float, excludeId: Int): Boolean {
        for (other in traffic) {
            if (other.id == excludeId) continue
            if ((other.laneIndex == lane || other.targetLaneIndex == lane) && abs(other.worldZ - z) < 28f) {
                return false
            }
        }
        return true
    }

    private fun spawnSparkBurst(sideOffset: Float) {
        for (i in 0 until 14) {
            val angle = random.nextFloat() * PI.toFloat() * 2f
            val speed = 0.35f + random.nextFloat() * 0.9f
            particles.add(
                RoadParticle(
                    x = sideOffset + (random.nextFloat() - 0.5f) * 0.18f,
                    y = 0.78f + (random.nextFloat() - 0.5f) * 0.08f,
                    vx = kotlin.math.cos(angle) * speed,
                    vy = -abs(sin(angle) * speed) * 0.8f,
                    life = 0.38f,
                    maxLife = 0.38f,
                    size = 3f + random.nextFloat() * 4f,
                    colorHex = if (i % 2 == 0) 0xFFFFD166 else 0xFFFF5E3A
                )
            )
        }
    }

    private fun spawnDustParticle() {
        val side = if (playerX > 0) 0.16f else -0.16f
        particles.add(
            RoadParticle(
                x = side + (random.nextFloat() - 0.5f) * 0.08f,
                y = 0.86f,
                vx = (random.nextFloat() - 0.5f) * 0.18f,
                vy = 0.08f + random.nextFloat() * 0.15f,
                life = 0.42f,
                maxLife = 0.42f,
                size = 6f + random.nextFloat() * 7f,
                colorHex = level.biome.grassLightHex
            )
        )
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 1.4f * dt
            p.life -= dt
            if (p.life <= 0f) it.remove()
        }
    }

    private fun spawnPopup(text: String, colorHex: Long) {
        popups.add(HudPopup(nextPopupId++, text, colorHex, life = 1.05f, maxLife = 1.05f))
        if (popups.size > 3) popups.removeAt(0)
    }

    private fun updatePopups(dt: Float) {
        val it = popups.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) it.remove()
        }
    }

    private fun computeStars(): Int {
        if (integrity <= 0f) return 0
        var stars = 1
        if (integrity >= 60f || remainingTime >= level.timeLimitSeconds * 0.16f) stars = 2
        if (integrity >= 78f && remainingTime >= level.timeLimitSeconds * 0.12f) stars = 3
        if (nearMissCount >= 3 && integrity >= 65f) stars = 3
        return stars
    }

    private fun moveTowardZero(value: Float, delta: Float): Float = when {
        value > delta -> value - delta
        value < -delta -> value + delta
        else -> 0f
    }

    fun getPlayerZ(): Float = playerZ

    private fun snapshot(input: DrivingInput): DrivingSnapshot {
        val curIdx = getCurrentSegmentIndex()
        val curSeg = segments[curIdx]
        // Look ahead ~22 segments for upcoming sharp curve warning indicator
        var maxAhead = 0f
        for (k in 8..28) {
            val s = segments[(curIdx + k).coerceAtMost(segments.lastIndex)]
            if (abs(s.curve) > abs(maxAhead)) maxAhead = s.curve
        }
        val upcomingDir = when {
            maxAhead < -0.58f -> -1
            maxAhead > 0.58f -> 1
            else -> 0
        }

        val digit = when {
            phase != DrivingPhase.COUNTDOWN -> 0
            countdownTimer > 1.7f -> 3
            countdownTimer > 0.85f -> 2
            else -> 1
        }

        return DrivingSnapshot(
            phase = phase,
            countdownValue = digit,
            speedKmh = speedKmh,
            maxSpeedKmh = car.topSpeedKmh,
            rpmNormalized = rpm,
            gear = gear,
            distanceMeters = playerZ.coerceAtMost(level.distanceMeters),
            totalDistanceMeters = level.distanceMeters,
            remainingTimeSeconds = remainingTime,
            elapsedSeconds = elapsedSeconds,
            integrity = integrity,
            score = score,
            nearMissCount = nearMissCount,
            crashCount = crashCount,
            topSpeedReachedKmh = topSpeedReachedKmh,
            playerX = playerX,
            steeringAngle = steeringVisual,
            isBraking = input.brake && speedKmh > 2f,
            isOffRoad = isOffRoad,
            screenShake = screenShake,
            headlightsOn = headlightState,
            turnSignal = input.turnSignal,
            currentCurve = curSeg.curve,
            upcomingTurnDir = upcomingDir,
            damageFlash = damageFlash,
            shiftFlash = if (shiftDipTimer > 0f) shiftDipTimer / 0.14f else 0f,
            starsPreview = computeStars(),
            hornActive = hornVisualTimer > 0f
        )
    }
}
