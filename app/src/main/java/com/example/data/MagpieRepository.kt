package com.example.data

import com.example.security.InMemorySecretVault
import com.example.security.NetworkSecurityValidator
import com.example.security.SecretVault
import kotlinx.coroutines.flow.Flow

class MagpieRepository(
    private val dao: MagpieDao,
    val networkClient: MagpieNetworkClient,
    val secretVault: SecretVault = InMemorySecretVault()
) {
    val serverProfiles: Flow<List<ServerProfileEntity>> = dao.observeServerProfiles()
    val activeProfile: Flow<ServerProfileEntity?> = dao.observeActiveProfile()
    val modelPreferences: Flow<List<ModelPreferenceEntity>> = dao.observeModelPreferences()
    val routingGroups: Flow<List<RoutingGroupEntity>> = dao.observeRoutingGroups()
    val healthHistory: Flow<List<HealthCheckRecordEntity>> = dao.observeHealthHistory()
    val benchmarkHistory: Flow<List<BenchmarkRecordEntity>> = dao.observeBenchmarkHistory()

    suspend fun ensureDefaultProfile() {
        val existingProfiles = dao.getAllProfilesOnce()
        if (existingProfiles.isEmpty()) {
            dao.insertProfile(
                ServerProfileEntity(
                    name = "Local Gateway",
                    host = "127.0.0.1",
                    gatewayPort = 3425,
                    webUiPort = 3430,
                    useHttps = false,
                    secretRef = NetworkSecurityValidator.generateSecretRef(),
                    isActive = true
                )
            )
        }
    }

    suspend fun getAllProfilesOnce(): List<ServerProfileEntity> = dao.getAllProfilesOnce()

    suspend fun getActiveProfileOnce(): ServerProfileEntity? =
        dao.getAllProfilesOnce().firstOrNull { it.isActive } ?: dao.getAllProfilesOnce().firstOrNull()

    suspend fun saveProfile(profile: ServerProfileEntity): Long {
        val withRef = if (profile.secretRef.isBlank()) {
            profile.copy(secretRef = NetworkSecurityValidator.generateSecretRef())
        } else {
            profile
        }
        val id = dao.insertProfile(withRef)
        if (withRef.isActive) {
            dao.setActiveProfile(id)
        }
        return id
    }

    suspend fun saveProfileWithSecrets(
        profile: ServerProfileEntity,
        gatewayBearerKey: String,
        webUiToken: String
    ): Long {
        val secretRef = profile.secretRef.ifBlank { NetworkSecurityValidator.generateSecretRef() }
        secretVault.saveProfileSecrets(secretRef, gatewayBearerKey, webUiToken)
        val storedProfile = profile.copy(secretRef = secretRef)
        val id = dao.insertProfile(storedProfile)
        if (storedProfile.isActive) {
            dao.setActiveProfile(id)
        }
        return id
    }

    fun getProfileSecrets(profile: ServerProfileEntity): Pair<String, String> {
        if (profile.secretRef.isBlank()) return "" to ""
        return secretVault.getGatewayBearerKey(profile.secretRef) to secretVault.getWebUiToken(profile.secretRef)
    }

    fun hasStoredSecrets(profile: ServerProfileEntity): Boolean {
        return profile.secretRef.isNotBlank() && secretVault.hasAnySecrets(profile.secretRef)
    }

    suspend fun selectActiveProfile(profileId: Long) {
        dao.setActiveProfile(profileId)
    }

    suspend fun deleteProfile(profile: ServerProfileEntity) {
        if (profile.secretRef.isNotBlank()) {
            secretVault.deleteProfileSecrets(profile.secretRef)
        }
        dao.deleteProfile(profile.id)
    }

    suspend fun deleteProfile(profileId: Long) {
        val target = dao.getAllProfilesOnce().firstOrNull { it.id == profileId }
        if (target != null && target.secretRef.isNotBlank()) {
            secretVault.deleteProfileSecrets(target.secretRef)
        }
        dao.deleteProfile(profileId)
    }

    // Model Management Preferences
    suspend fun getModelPreferencesOnce(): List<ModelPreferenceEntity> = dao.getModelPreferencesOnce()

    suspend fun saveModelPreference(pref: ModelPreferenceEntity) {
        dao.upsertModelPreference(pref)
    }

    suspend fun saveModelPreferences(prefs: List<ModelPreferenceEntity>) {
        if (prefs.isNotEmpty()) dao.upsertModelPreferences(prefs)
    }

    suspend fun removeModelPreference(modelId: String) {
        dao.deleteModelPreference(modelId)
    }

    // Routing Groups
    suspend fun getRoutingGroupsOnce(): List<RoutingGroupEntity> = dao.getRoutingGroupsOnce()

    suspend fun saveRoutingGroup(group: RoutingGroupEntity) {
        dao.upsertRoutingGroup(group)
    }

    suspend fun saveRoutingGroups(groups: List<RoutingGroupEntity>) {
        if (groups.isNotEmpty()) dao.upsertRoutingGroups(groups)
    }

    suspend fun deleteRoutingGroup(groupId: String) {
        dao.deleteRoutingGroup(groupId)
    }

    // Telemetry History
    suspend fun getHealthHistoryOnce(): List<HealthCheckRecordEntity> = dao.getHealthHistoryOnce()

    suspend fun recordHealthCheck(record: HealthCheckRecordEntity): Long = dao.insertHealthRecord(record)

    suspend fun deleteHealthRecord(recordId: Long) {
        dao.deleteHealthRecord(recordId)
    }

    suspend fun getBenchmarkHistoryOnce(): List<BenchmarkRecordEntity> = dao.getBenchmarkHistoryOnce()

    suspend fun recordBenchmark(record: BenchmarkRecordEntity): Long = dao.insertBenchmarkRecord(record)

    suspend fun deleteBenchmarkRecord(recordId: Long) {
        dao.deleteBenchmarkRecord(recordId)
    }

    suspend fun clearAllTelemetry() {
        dao.clearBenchmarkHistory()
        dao.clearHealthHistory()
    }
}
