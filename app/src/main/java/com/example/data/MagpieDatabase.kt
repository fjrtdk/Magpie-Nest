package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MagpieDao {
    // Server Profiles
    @Query("SELECT * FROM server_profiles ORDER BY isActive DESC, id ASC")
    fun observeServerProfiles(): Flow<List<ServerProfileEntity>>

    @Query("SELECT * FROM server_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActiveProfile(): Flow<ServerProfileEntity?>

    @Query("SELECT * FROM server_profiles")
    suspend fun getAllProfilesOnce(): List<ServerProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: ServerProfileEntity): Long

    @Update
    suspend fun updateProfile(profile: ServerProfileEntity)

    @Query("UPDATE server_profiles SET isActive = CASE WHEN id = :profileId THEN 1 ELSE 0 END")
    suspend fun setActiveProfile(profileId: Long)

    @Query("DELETE FROM server_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)

    // Model Management Preferences (Disable / Remove)
    @Query("SELECT * FROM model_preferences ORDER BY updatedAt DESC")
    fun observeModelPreferences(): Flow<List<ModelPreferenceEntity>>

    @Query("SELECT * FROM model_preferences")
    suspend fun getModelPreferencesOnce(): List<ModelPreferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModelPreference(pref: ModelPreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModelPreferences(prefs: List<ModelPreferenceEntity>)

    @Query("DELETE FROM model_preferences WHERE modelId = :modelId")
    suspend fun deleteModelPreference(modelId: String)

    // Routing Groups
    @Query("SELECT * FROM routing_groups ORDER BY updatedAt DESC")
    fun observeRoutingGroups(): Flow<List<RoutingGroupEntity>>

    @Query("SELECT * FROM routing_groups")
    suspend fun getRoutingGroupsOnce(): List<RoutingGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutingGroup(group: RoutingGroupEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRoutingGroups(groups: List<RoutingGroupEntity>)

    @Query("DELETE FROM routing_groups WHERE groupId = :groupId")
    suspend fun deleteRoutingGroup(groupId: String)

    // Health Check Records
    @Query("SELECT * FROM health_check_records ORDER BY timestamp DESC LIMIT 300")
    fun observeHealthHistory(): Flow<List<HealthCheckRecordEntity>>

    @Query("SELECT * FROM health_check_records ORDER BY timestamp DESC LIMIT 300")
    suspend fun getHealthHistoryOnce(): List<HealthCheckRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHealthRecord(record: HealthCheckRecordEntity): Long

    @Query("DELETE FROM health_check_records WHERE id = :recordId")
    suspend fun deleteHealthRecord(recordId: Long)

    @Query("DELETE FROM health_check_records")
    suspend fun clearHealthHistory()

    // Benchmark Records
    @Query("SELECT * FROM benchmark_records ORDER BY timestamp DESC LIMIT 250")
    fun observeBenchmarkHistory(): Flow<List<BenchmarkRecordEntity>>

    @Query("SELECT * FROM benchmark_records ORDER BY timestamp DESC LIMIT 250")
    suspend fun getBenchmarkHistoryOnce(): List<BenchmarkRecordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBenchmarkRecord(record: BenchmarkRecordEntity): Long

    @Query("DELETE FROM benchmark_records WHERE id = :recordId")
    suspend fun deleteBenchmarkRecord(recordId: Long)

    @Query("DELETE FROM benchmark_records")
    suspend fun clearBenchmarkHistory()
}

@Database(
    entities = [
        ServerProfileEntity::class,
        ModelPreferenceEntity::class,
        RoutingGroupEntity::class,
        HealthCheckRecordEntity::class,
        BenchmarkRecordEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MagpieDatabase : RoomDatabase() {
    abstract fun magpieDao(): MagpieDao

    companion object {
        @Volatile
        private var INSTANCE: MagpieDatabase? = null

        fun getInstance(context: Context): MagpieDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MagpieDatabase::class.java,
                    "magpie_pulse_telemetry.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
