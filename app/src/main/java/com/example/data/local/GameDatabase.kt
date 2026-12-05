package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.game.model.SteeringMode
import com.example.game.model.TransmissionMode
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val moneyInr: Int = 5000,
    val totalDeliveries: Int = 0,
    val totalDistanceKm: Float = 0f,
    val selectedTruckId: String = "bharat_1613",
    val selectedPaintId: String = "saffron_gold",
    val unlockedTruckIdsCsv: String = "bharat_1613",
    val completedMissionIdsCsv: String = "",
    val highestUnlockedMission: Int = 1
)

@Entity(tableName = "truck_upgrades")
data class TruckUpgradeEntity(
    @PrimaryKey val truckId: String,
    val engineLevel: Int = 1,
    val brakesLevel: Int = 1,
    val suspensionLevel: Int = 1,
    val fuelTankLevel: Int = 1
)

@Entity(tableName = "mission_records")
data class MissionRecordEntity(
    @PrimaryKey val missionId: Int,
    val bestTimeSeconds: Int,
    val bestCargoIntegrity: Float,
    val starsEarned: Int,
    val timesCompleted: Int
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val transmissionMode: String = TransmissionMode.AUTOMATIC.name,
    val steeringMode: String = SteeringMode.BUTTONS.name,
    val steeringSensitivity: Float = 1.0f,
    val soundEnabled: Boolean = true,
    val highGraphics: Boolean = true
)

@Dao
interface GameDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM truck_upgrades")
    fun observeUpgrades(): Flow<List<TruckUpgradeEntity>>

    @Query("SELECT * FROM truck_upgrades WHERE truckId = :truckId")
    suspend fun getUpgradeOnce(truckId: String): TruckUpgradeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUpgrade(upgrade: TruckUpgradeEntity)

    @Query("SELECT * FROM mission_records")
    fun observeMissionRecords(): Flow<List<MissionRecordEntity>>

    @Query("SELECT * FROM mission_records WHERE missionId = :missionId")
    suspend fun getMissionRecordOnce(missionId: Int): MissionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMissionRecord(record: MissionRecordEntity)

    @Query("SELECT * FROM game_settings WHERE id = 1")
    fun observeSettings(): Flow<GameSettingsEntity?>

    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun getSettingsOnce(): GameSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: GameSettingsEntity)
}

@Database(
    entities = [
        PlayerProfileEntity::class,
        TruckUpgradeEntity::class,
        MissionRecordEntity::class,
        GameSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class GameDatabase : RoomDatabase() {
    abstract fun gameDao(): GameDao

    companion object {
        @Volatile
        private var INSTANCE: GameDatabase? = null

        fun getInstance(context: Context): GameDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GameDatabase::class.java,
                    "dangerous_truck_india.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
