package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class Biome(
    val displayName: String,
    val levelRange: IntRange,
    val accentHex: Long,
    val skyTopHex: Long,
    val skyBottomHex: Long,
    val fogHex: Long,
    val grassLightHex: Long,
    val grassDarkHex: Long,
    val roadLightHex: Long,
    val roadDarkHex: Long,
    val rumbleLightHex: Long,
    val rumbleDarkHex: Long,
    val laneLineHex: Long,
    val mountainHex: Long,
    val isNight: Boolean = false
) {
    SUNRISE(
        displayName = "Sunrise Hwy",
        levelRange = 1..20,
        accentHex = 0xFFFFB020,
        skyTopHex = 0xFF1E3A5F,
        skyBottomHex = 0xFFF29F58,
        fogHex = 0xFFE89A60,
        grassLightHex = 0xFF2D6A4F,
        grassDarkHex = 0xFF23533E,
        roadLightHex = 0xFF3E4451,
        roadDarkHex = 0xFF353B47,
        rumbleLightHex = 0xFFE63946,
        rumbleDarkHex = 0xFFF1F5F9,
        laneLineHex = 0xFFF8FAFC,
        mountainHex = 0xFF3B4D6B
    ),
    COASTAL(
        displayName = "Coastal Rd",
        levelRange = 21..40,
        accentHex = 0xFF38BDF8,
        skyTopHex = 0xFF0A4D7A,
        skyBottomHex = 0xFF7DD3FC,
        fogHex = 0xFF93D8F5,
        grassLightHex = 0xFFC2B280,
        grassDarkHex = 0xFFAFA070,
        roadLightHex = 0xFF474E5B,
        roadDarkHex = 0xFF3D4450,
        rumbleLightHex = 0xFF0EA5E9,
        rumbleDarkHex = 0xFFF8FAFC,
        laneLineHex = 0xFFFDE047,
        mountainHex = 0xFF1E6B8C
    ),
    CANYON(
        displayName = "Red Canyon",
        levelRange = 41..60,
        accentHex = 0xFFF97316,
        skyTopHex = 0xFF431E2E,
        skyBottomHex = 0xFFEA580C,
        fogHex = 0xFFCB683C,
        grassLightHex = 0xFFA45238,
        grassDarkHex = 0xFF8C432C,
        roadLightHex = 0xFF3B3538,
        roadDarkHex = 0xFF312C2F,
        rumbleLightHex = 0xFFF59E0B,
        rumbleDarkHex = 0xFF292524,
        laneLineHex = 0xFFFDBA74,
        mountainHex = 0xFF6E2F2C
    ),
    ALPINE(
        displayName = "Alpine Pass",
        levelRange = 61..80,
        accentHex = 0xFF00E59B,
        skyTopHex = 0xFF1B2A38,
        skyBottomHex = 0xFF647D91,
        fogHex = 0xFF53697A,
        grassLightHex = 0xFF3D5A52,
        grassDarkHex = 0xFF2F4741,
        roadLightHex = 0xFF2C3440,
        roadDarkHex = 0xFF252C36,
        rumbleLightHex = 0xFFDC2626,
        rumbleDarkHex = 0xFFE2E8F0,
        laneLineHex = 0xFFE2E8F0,
        mountainHex = 0xFF2D3E4E
    ),
    NIGHT_CITY(
        displayName = "Neon City",
        levelRange = 81..100,
        accentHex = 0xFFFF3B30,
        skyTopHex = 0xFF05070D,
        skyBottomHex = 0xFF19223B,
        fogHex = 0xFF10172A,
        grassLightHex = 0xFF141A24,
        grassDarkHex = 0xFF0F141C,
        roadLightHex = 0xFF222834,
        roadDarkHex = 0xFF1B202B,
        rumbleLightHex = 0xFFFF3B30,
        rumbleDarkHex = 0xFF38BDF8,
        laneLineHex = 0xFFFACC15,
        mountainHex = 0xFF0D1426,
        isNight = true
    );

    companion object {
        fun forLevel(level: Int): Biome =
            entries.firstOrNull { level in it.levelRange } ?: SUNRISE
    }
}

enum class WeatherType { CLEAR, DUSK, FOG, RAIN, NIGHT }

enum class ControlMode { WHEEL, BUTTONS }

enum class TransmissionMode { AUTO, MANUAL }

enum class SpeedUnit { KMH, MPH }

data class CarPaint(
    val id: String,
    val name: String,
    val bodyHex: Long,
    val shadeHex: Long,
    val stripeHex: Long
)

val GamePaints = listOf(
    CarPaint("crimson", "Apex Red", 0xFFE52E2A, 0xFF991B1B, 0xFFF8FAFC),
    CarPaint("midnight", "Cobalt GT", 0xFF2563EB, 0xFF1E3A8A, 0xFFE2E8F0),
    CarPaint("emerald", "British Green", 0xFF059669, 0xFF065F46, 0xFFFBBF24),
    CarPaint("amber", "Solar Gold", 0xFFF59E0B, 0xFFB45309, 0xFF111827),
    CarPaint("pearl", "Arctic White", 0xFFE5E7EB, 0xFF9CA3AF, 0xFFEF4444),
    CarPaint("obsidian", "Stealth Black", 0xFF272E3B, 0xFF111827, 0xFFFF3B30)
)

data class CarSpec(
    val id: String,
    val name: String,
    val category: String,
    val price: Int,
    val topSpeedKmh: Float,
    val acceleration: Float, // 0..1 normalized UI, mapped in engine
    val braking: Float,
    val handling: Float,
    val armor: Float,        // max integrity multiplier
    val grip: Float,
    val widthScale: Float,
    val isCoupe: Boolean
)

val GameCars = listOf(
    CarSpec(
        id = "civic_gt",
        name = "Civic Apex",
        category = "Street Coupe",
        price = 0,
        topSpeedKmh = 185f,
        acceleration = 0.56f,
        braking = 0.62f,
        handling = 0.68f,
        armor = 0.62f,
        grip = 0.66f,
        widthScale = 1.0f,
        isCoupe = true
    ),
    CarSpec(
        id = "vortex_rs",
        name = "Vortex RS",
        category = "Sport Sedan",
        price = 900,
        topSpeedKmh = 212f,
        acceleration = 0.68f,
        braking = 0.72f,
        handling = 0.74f,
        armor = 0.70f,
        grip = 0.72f,
        widthScale = 1.03f,
        isCoupe = false
    ),
    CarSpec(
        id = "canyon_suv",
        name = "Atlas 4x4",
        category = "Heavy Touring",
        price = 1800,
        topSpeedKmh = 202f,
        acceleration = 0.64f,
        braking = 0.68f,
        handling = 0.64f,
        armor = 0.96f,
        grip = 0.88f,
        widthScale = 1.12f,
        isCoupe = false
    ),
    CarSpec(
        id = "stratos_r",
        name = "Stratos R",
        category = "Grand Tourer",
        price = 3200,
        topSpeedKmh = 248f,
        acceleration = 0.84f,
        braking = 0.86f,
        handling = 0.88f,
        armor = 0.74f,
        grip = 0.86f,
        widthScale = 1.04f,
        isCoupe = true
    ),
    CarSpec(
        id = "hyperion_v12",
        name = "Hyperion V12",
        category = "Track Hypercar",
        price = 5500,
        topSpeedKmh = 290f,
        acceleration = 0.98f,
        braking = 0.96f,
        handling = 0.97f,
        armor = 0.82f,
        grip = 0.96f,
        widthScale = 1.08f,
        isCoupe = true
    )
)

data class LevelConfig(
    val level: Int,
    val title: String,
    val biome: Biome,
    val weather: WeatherType,
    val isBoss: Boolean,
    val laneCount: Int,
    val distanceMeters: Float,
    val timeLimitSeconds: Float,
    val targetAvgKmh: Float,
    val trafficCount: Int,
    val trafficSpeedMinKmh: Float,
    val trafficSpeedMaxKmh: Float,
    val curveIntensity: Float,
    val hillIntensity: Float,
    val gripFactor: Float,
    val laneChangeChance: Float,
    val coinReward: Int
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val coins: Int = 250,
    val selectedCarId: String = "civic_gt",
    val selectedPaintId: String = "crimson",
    val highestUnlockedLevel: Int = 1,
    val bestSpeedKmh: Int = 0,
    val controlMode: String = ControlMode.WHEEL.name,
    val transmissionMode: String = TransmissionMode.AUTO.name,
    val speedUnit: String = SpeedUnit.KMH.name,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val level: Int,
    val completed: Boolean = false,
    val stars: Int = 0,
    val bestTimeSeconds: Float = 0f,
    val bestScore: Int = 0
)

@Entity(tableName = "unlocked_cars")
data class UnlockedCarEntity(
    @PrimaryKey val carId: String,
    val unlockedAtMillis: Long = System.currentTimeMillis()
)

data class GameSnapshotState(
    val profile: PlayerProfileEntity = PlayerProfileEntity(),
    val levelProgressMap: Map<Int, LevelProgressEntity> = emptyMap(),
    val unlockedCarIds: Set<String> = setOf("civic_gt")
) {
    val totalStars: Int get() = levelProgressMap.values.sumOf { it.stars }
    val completedCount: Int get() = levelProgressMap.values.count { it.completed }
    val selectedCar: CarSpec get() = GameCars.firstOrNull { it.id == profile.selectedCarId } ?: GameCars.first()
    val selectedPaint: CarPaint get() = GamePaints.firstOrNull { it.id == profile.selectedPaintId } ?: GamePaints.first()
    val controlMode: ControlMode get() = ControlMode.entries.firstOrNull { it.name == profile.controlMode } ?: ControlMode.WHEEL
    val transmissionMode: TransmissionMode get() = TransmissionMode.entries.firstOrNull { it.name == profile.transmissionMode } ?: TransmissionMode.AUTO
    val speedUnit: SpeedUnit get() = SpeedUnit.entries.firstOrNull { it.name == profile.speedUnit } ?: SpeedUnit.KMH
}
