package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class CompletionResult(
    val level: Int,
    val starsEarned: Int,
    val coinsAwarded: Int,
    val isNewBestTime: Boolean,
    val isNewHighScore: Boolean,
    val unlockedNextLevel: Boolean
)

class GameRepository(
    private val database: GameDatabase
) {
    private val profileDao = database.playerProfileDao()
    private val levelDao = database.levelProgressDao()
    private val carDao = database.unlockedCarDao()

    val gameState: Flow<GameSnapshotState> = combine(
        profileDao.observeProfile(),
        levelDao.observeAll(),
        carDao.observeAll()
    ) { profile, levels, cars ->
        GameSnapshotState(
            profile = profile ?: PlayerProfileEntity(),
            levelProgressMap = levels.associateBy { it.level },
            unlockedCarIds = (cars.map { it.carId } + "civic_gt").toSet()
        )
    }

    suspend fun ensureSeeded() {
        if (profileDao.getProfile() == null) {
            profileDao.upsertProfile(PlayerProfileEntity())
        }
        carDao.unlock(UnlockedCarEntity("civic_gt"))
    }

    suspend fun recordLevelCompletion(
        level: Int,
        elapsedSeconds: Float,
        starsEarned: Int,
        score: Int,
        nearMissBonusCoins: Int,
        topSpeedKmh: Int
    ): CompletionResult {
        ensureSeeded()
        val config = LevelGenerator.getLevel(level)
        val existing = levelDao.getLevel(level)
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()

        val prevStars = existing?.stars ?: 0
        val newStars = maxOf(prevStars, starsEarned.coerceIn(1, 3))
        val isNewBestTime = existing == null || existing.bestTimeSeconds <= 0f || elapsedSeconds < existing.bestTimeSeconds
        val newBestTime = if (isNewBestTime) elapsedSeconds else existing.bestTimeSeconds
        val isNewHighScore = existing == null || score > existing.bestScore
        val newBestScore = maxOf(existing?.bestScore ?: 0, score)

        levelDao.upsert(
            LevelProgressEntity(
                level = level,
                completed = true,
                stars = newStars,
                bestTimeSeconds = newBestTime,
                bestScore = newBestScore
            )
        )

        val firstClearBonus = if (existing?.completed != true) config.coinReward else config.coinReward / 3
        val starDiffBonus = maxOf(0, starsEarned - prevStars) * 35
        val totalCoinsEarned = firstClearBonus + starDiffBonus + nearMissBonusCoins

        val nextUnlocked = (level + 1).coerceAtMost(100)
        val unlockedNew = nextUnlocked > profile.highestUnlockedLevel

        profileDao.upsertProfile(
            profile.copy(
                coins = profile.coins + totalCoinsEarned,
                highestUnlockedLevel = maxOf(profile.highestUnlockedLevel, nextUnlocked),
                bestSpeedKmh = maxOf(profile.bestSpeedKmh, topSpeedKmh)
            )
        )

        return CompletionResult(
            level = level,
            starsEarned = starsEarned,
            coinsAwarded = totalCoinsEarned,
            isNewBestTime = isNewBestTime,
            isNewHighScore = isNewHighScore,
            unlockedNextLevel = unlockedNew && level < 100
        )
    }

    suspend fun recordBestSpeed(speedKmh: Int) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        if (speedKmh > profile.bestSpeedKmh) {
            profileDao.upsertProfile(profile.copy(bestSpeedKmh = speedKmh))
        }
    }

    suspend fun buyAndEquipCar(car: CarSpec): Boolean {
        ensureSeeded()
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        if (profile.coins < car.price) return false
        carDao.unlock(UnlockedCarEntity(car.id))
        profileDao.upsertProfile(
            profile.copy(
                coins = profile.coins - car.price,
                selectedCarId = car.id
            )
        )
        return true
    }

    suspend fun selectCar(carId: String) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        profileDao.upsertProfile(profile.copy(selectedCarId = carId))
    }

    suspend fun selectPaint(paintId: String) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        profileDao.upsertProfile(profile.copy(selectedPaintId = paintId))
    }

    suspend fun updateControlMode(mode: ControlMode) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        profileDao.upsertProfile(profile.copy(controlMode = mode.name))
    }

    suspend fun updateTransmissionMode(mode: TransmissionMode) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        profileDao.upsertProfile(profile.copy(transmissionMode = mode.name))
    }

    suspend fun updateSpeedUnit(unit: SpeedUnit) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        profileDao.upsertProfile(profile.copy(speedUnit = unit.name))
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        profileDao.upsertProfile(profile.copy(soundEnabled = enabled))
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        val profile = profileDao.getProfile() ?: PlayerProfileEntity()
        profileDao.upsertProfile(profile.copy(hapticsEnabled = enabled))
    }

    suspend fun resetAllProgress() {
        levelDao.clear()
        carDao.clear()
        profileDao.clear()
        ensureSeeded()
    }
}
