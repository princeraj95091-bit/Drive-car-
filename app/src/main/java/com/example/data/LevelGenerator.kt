package com.example.data

import kotlin.math.roundToInt

object LevelGenerator {

    private val stageNames = mapOf(
        Biome.SUNRISE to listOf(
            "Morning Merge", "First Gear", "Open Straight", "Warm Asphalt", "Overpass Climb",
            "Steady Lane", "Dawn Curves", "Bypass Run", "Ridge Cruise", "Sunbreak Trial",
            "Hillside Shift", "Expressway", "Slipstream", "Eastbound", "Valley Sweep",
            "Twin Bends", "Rush Hour", "Golden Mile", "Crest & Dip", "Sunrise Boss"
        ),
        Biome.COASTAL to listOf(
            "Sea Breeze", "Harbor Entry", "Boardwalk", "Cliffside", "Tidal Bend",
            "Marina Pass", "Lighthouse", "Bayshore", "Drift Current", "Pier Sprint",
            "Dune Terrace", "Salt Spray", "Blue Horizon", "Surf Bend", "Coral Arch",
            "Vista Crest", "Cape Wind", "Jetty Run", "Golden Shore", "Coastal Boss"
        ),
        Biome.CANYON to listOf(
            "Red Dust", "Mesa Approach", "Heatwave", "Badlands", "Arroyo Drop",
            "Copper Ridge", "Dry Gulch", "Sun Scorched", "Switchback", "Canyon Sprint",
            "Sandstone", "Outback Run", "Rattlesnake", "High Bluff", "Mirage Line",
            "Iron Bridge", "Basin Chase", "Ochre Wall", "Dust Devil", "Canyon Boss"
        ),
        Biome.ALPINE to listOf(
            "Pine Entry", "Mist Valley", "Cold Tarmac", "Switch Pass", "Timberline",
            "Wet Hairpin", "Cloud Ridge", "Glacier View", "Steep Grade", "Summit Run",
            "Fog Bank", "Rain Slick", "North Slope", "Tunnel Exit", "Frost Curve",
            "Granite Wall", "Storm Ridge", "High Altitude", "Thunder Pass", "Alpine Boss"
        ),
        Biome.NIGHT_CITY to listOf(
            "City Entry", "Neon Strip", "Late Shift", "Ring Road", "Midnight Loop",
            "Metro Rush", "Glass Tower", "Skybridge", "Crossfire", "Night Boss I",
            "Wet Reflection", "Redline Blvd", "Express Loop", "Overdrive", "Subway Crest",
            "Apex District", "Final Hour", "Zero Margin", "Crown Circuit", "Grand Finale"
        )
    )

    val allLevels: List<LevelConfig> by lazy {
        (1..100).map { generateLevel(it) }
    }

    fun getLevel(level: Int): LevelConfig {
        val clamped = level.coerceIn(1, 100)
        return allLevels[clamped - 1]
    }

    private fun generateLevel(level: Int): LevelConfig {
        val biome = Biome.forLevel(level)
        val indexInBiome = (level - biome.levelRange.first).coerceIn(0, 19)
        val isBoss = level % 10 == 0
        val progress = (level - 1) / 99f // 0f..1f

        val weather = when (biome) {
            Biome.SUNRISE -> if (indexInBiome >= 14) WeatherType.DUSK else WeatherType.CLEAR
            Biome.COASTAL -> if (indexInBiome >= 15) WeatherType.FOG else WeatherType.CLEAR
            Biome.CANYON -> if (indexInBiome >= 12) WeatherType.DUSK else WeatherType.CLEAR
            Biome.ALPINE -> when {
                indexInBiome in 5..9 -> WeatherType.FOG
                indexInBiome >= 10 -> WeatherType.RAIN
                else -> WeatherType.CLEAR
            }
            Biome.NIGHT_CITY -> if (indexInBiome >= 8) WeatherType.RAIN else WeatherType.NIGHT
        }

        val laneCount = when {
            level <= 12 -> 3
            level <= 55 -> 4
            else -> if (level % 3 == 0) 5 else 4
        }

        // Smooth distance progression from ~950m to ~3200m
        val distanceMeters = (950f + progress * 2150f + if (isBoss) 320f else 0f)
            .roundToInt().toFloat()

        // Fair required average speed scales gradually so starter car clears early levels easily
        // and upgraded cars shine in mid-late levels (still always achievable with clean driving)
        val targetAvgKmh = 72f + progress * 86f + if (isBoss) 8f else 0f
        val baseTime = (distanceMeters / (targetAvgKmh / 3.6f))
        val generousBuffer = when {
            level <= 5 -> 24f
            level <= 20 -> 18f
            level <= 50 -> 13f
            level <= 80 -> 9f
            else -> 6f
        }
        val timeLimitSeconds = (baseTime + generousBuffer).roundToInt().toFloat()

        val trafficCount = (8 + (progress * 26f).roundToInt() + if (isBoss) 5 else 0)
            .coerceIn(8, 38)

        val trafficMin = 48f + progress * 38f
        val trafficMax = 88f + progress * 68f

        val curveIntensity = (0.32f + progress * 0.95f + if (isBoss) 0.18f else 0f)
            .coerceAtMost(1.45f)

        val hillIntensity = (0.20f + progress * 0.85f + if (biome == Biome.ALPINE) 0.25f else 0f)
            .coerceAtMost(1.30f)

        val gripFactor = when (weather) {
            WeatherType.RAIN -> 0.80f
            WeatherType.FOG -> 0.93f
            else -> 1.0f
        }

        val laneChangeChance = if (level < 8) 0f else (0.08f + progress * 0.34f).coerceAtMost(0.45f)

        val coinReward = 65 + level * 9 + if (isBoss) 180 else 0

        val titleList = stageNames[biome].orEmpty()
        val title = titleList.getOrElse(indexInBiome) { "Stage $level" }

        return LevelConfig(
            level = level,
            title = title,
            biome = biome,
            weather = weather,
            isBoss = isBoss,
            laneCount = laneCount,
            distanceMeters = distanceMeters,
            timeLimitSeconds = timeLimitSeconds,
            targetAvgKmh = targetAvgKmh,
            trafficCount = trafficCount,
            trafficSpeedMinKmh = trafficMin,
            trafficSpeedMaxKmh = trafficMax,
            curveIntensity = curveIntensity,
            hillIntensity = hillIntensity,
            gripFactor = gripFactor,
            laneChangeChance = laneChangeChance,
            coinReward = coinReward
        )
    }
}
