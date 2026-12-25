package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerProfileDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfile(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("DELETE FROM player_profile")
    suspend fun clear()
}

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress ORDER BY level ASC")
    fun observeAll(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE level = :level")
    suspend fun getLevel(level: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(progress: LevelProgressEntity)

    @Query("DELETE FROM level_progress")
    suspend fun clear()
}

@Dao
interface UnlockedCarDao {
    @Query("SELECT * FROM unlocked_cars")
    fun observeAll(): Flow<List<UnlockedCarEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun unlock(car: UnlockedCarEntity)

    @Query("DELETE FROM unlocked_cars")
    suspend fun clear()
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        LevelProgressEntity::class,
        UnlockedCarEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun playerProfileDao(): PlayerProfileDao
    abstract fun levelProgressDao(): LevelProgressDao
    abstract fun unlockedCarDao(): UnlockedCarDao

    companion object {
        @Volatile
        private var instance: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "apex_drive_db"
                ).build().also { instance = it }
            }
        }
    }
}
