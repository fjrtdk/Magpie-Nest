package com.example.domain

import com.example.data.BenchmarkRecordEntity
import com.example.data.CloudSyncStatus
import com.example.data.FirestoreSyncRepository
import com.example.data.HealthCheckRecordEntity
import com.example.data.MagpieNetworkClient
import com.example.data.MagpieRepository
import com.example.data.ModelPreferenceEntity
import com.example.data.RoutingGroupEntity
import com.example.data.ServerProfileEntity
import com.example.security.NetworkSecurityValidator
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Coordinates optional Google Sign-In + Firestore cloud sync while keeping the app 100% functional
 * in local-first mode when no user is signed in or when Firebase is not configured.
 */
class CloudSyncCoordinator(
    private val scope: CoroutineScope,
    private val repository: MagpieRepository,
    private val cloudSync: FirestoreSyncRepository?,
    private val onBanner: (String) -> Unit
) {
    private val _cloudSyncStatus = MutableStateFlow(CloudSyncStatus())
    val cloudSyncStatus: StateFlow<CloudSyncStatus> = _cloudSyncStatus.asStateFlow()

    private var boundUserId: String? = null
    private var boundEmail: String? = null
    private var boundDisplayName: String? = null
    private val collectorJobs = mutableListOf<Job>()

    val isCloudActive: Boolean
        get() = cloudSync != null && !boundUserId.isNullOrBlank()

    fun bindUser(userId: String?, email: String?, displayName: String?) {
        val cleanId = userId?.takeIf { it.isNotBlank() }
        if (cleanId == boundUserId) return

        cancelCollectors()
        boundUserId = cleanId
        boundEmail = email
        boundDisplayName = displayName

        if (cleanId == null || cloudSync == null) {
            _cloudSyncStatus.value = CloudSyncStatus()
            return
        }

        startCollectors(cleanId, email, displayName)
    }

    private fun cancelCollectors() {
        collectorJobs.forEach { it.cancel() }
        collectorJobs.clear()
    }

    private fun startCollectors(userId: String, email: String?, displayName: String?) {
        val syncRepo = cloudSync ?: return
        collectorJobs += scope.launch {
            syncRepo.upsertUserSyncProfile(email, displayName)
        }

        collectorJobs += scope.launch {
            syncRepo.observeModelPreferences(userId)
                .catch { error -> handleCloudCollectorError(error) }
                .collect { cloudPrefs ->
                    val entities = cloudPrefs.mapNotNull { pref ->
                        if (pref.modelId.isBlank()) null
                        else ModelPreferenceEntity(
                            modelId = pref.modelId,
                            disabled = pref.disabled,
                            removed = pref.removed,
                            updatedAt = pref.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                        )
                    }
                    if (entities.isNotEmpty()) {
                        repository.saveModelPreferences(entities)
                    }
                    _cloudSyncStatus.update {
                        it.copy(
                            syncedModelPrefsCount = cloudPrefs.size,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            errorMessage = null
                        )
                    }
                }
        }

        collectorJobs += scope.launch {
            syncRepo.observeRoutingGroups(userId)
                .catch { error -> handleCloudCollectorError(error) }
                .collect { cloudGroups ->
                    val existingById = repository.getRoutingGroupsOnce().associateBy { it.groupId }
                    val merged = cloudGroups.mapNotNull { cg ->
                        if (cg.groupId.isBlank()) null
                        else {
                            val existing = existingById[cg.groupId]
                            RoutingGroupEntity(
                                groupId = cg.groupId,
                                mode = cg.mode,
                                membersCsv = cg.members.joinToString(","),
                                description = cg.description,
                                lastTestedLatencyMs = existing?.lastTestedLatencyMs,
                                lastTestedStatus = existing?.lastTestedStatus,
                                lastTestedOutput = existing?.lastTestedOutput,
                                updatedAt = cg.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
                            )
                        }
                    }
                    if (merged.isNotEmpty()) {
                        repository.saveRoutingGroups(merged)
                    }
                    _cloudSyncStatus.update {
                        it.copy(
                            syncedGroupsCount = cloudGroups.size,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            errorMessage = null
                        )
                    }
                }
        }

        collectorJobs += scope.launch {
            syncRepo.observeServerProfiles(userId)
                .catch { error -> handleCloudCollectorError(error) }
                .collect { cloudProfiles ->
                    val localProfiles = repository.getAllProfilesOnce()
                    val localKeys = localProfiles.map { "${it.host}:${it.gatewayPort}:${it.webUiPort}" }.toSet()
                    cloudProfiles.forEach { cp ->
                        val key = "${cp.host}:${cp.gatewayPort}:${cp.webUiPort}"
                        if (cp.host.isNotBlank() && !localKeys.contains(key)) {
                            val gwPort = cp.gatewayPort.toInt().coerceIn(1, 65535)
                            val inferredHttps = gwPort == 443 || !NetworkSecurityValidator.isPrivateOrLocalHost(cp.host)
                            repository.saveProfile(
                                ServerProfileEntity(
                                    name = cp.name.ifBlank { cp.host },
                                    host = cp.host,
                                    gatewayPort = gwPort,
                                    webUiPort = cp.webUiPort.toInt().coerceIn(1, 65535),
                                    useHttps = inferredHttps,
                                    secretRef = NetworkSecurityValidator.generateSecretRef(),
                                    groupsListPath = cp.groupsListPath.ifBlank { "/api/groups" },
                                    groupsSavePath = cp.groupsSavePath.ifBlank { "/api/groups/save" },
                                    isActive = false
                                )
                            )
                        }
                    }
                }
        }

        collectorJobs += scope.launch {
            syncRepo.observeBenchmarkHistory(userId)
                .catch { error -> handleCloudCollectorError(error) }
                .collect { cloudRuns ->
                    val localRuns = repository.getBenchmarkHistoryOnce()
                    val localKeys = localRuns.map { "${it.modelId}_${it.timestamp}" }.toSet()
                    cloudRuns.forEach { run ->
                        val key = "${run.modelId}_${run.recordedAtMs}"
                        if (run.modelId.isNotBlank() && !localKeys.contains(key)) {
                            repository.recordBenchmark(
                                BenchmarkRecordEntity(
                                    modelId = run.modelId,
                                    provider = run.provider.ifBlank { MagpieNetworkClient.extractProvider(run.modelId) },
                                    presetName = run.presetName.ifBlank { "Custom" },
                                    promptText = run.promptText,
                                    ttftMs = run.ttftMs,
                                    tps = run.tps,
                                    totalTimeMs = run.totalTimeMs,
                                    tokenCount = run.tokenCount.toInt(),
                                    reasoningText = "",
                                    outputText = run.outputSnippet,
                                    success = run.success,
                                    timestamp = run.recordedAtMs
                                )
                            )
                        }
                    }
                    _cloudSyncStatus.update {
                        it.copy(
                            syncedBenchmarksCount = cloudRuns.size,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            errorMessage = null
                        )
                    }
                }
        }

        collectorJobs += scope.launch {
            syncRepo.observeHealthHistory(userId)
                .catch { error -> handleCloudCollectorError(error) }
                .collect { cloudProbes ->
                    val localProbes = repository.getHealthHistoryOnce()
                    val localKeys = localProbes.map { "${it.modelId}_${it.timestamp}" }.toSet()
                    cloudProbes.forEach { probe ->
                        val key = "${probe.modelId}_${probe.recordedAtMs}"
                        if (probe.modelId.isNotBlank() && !localKeys.contains(key)) {
                            repository.recordHealthCheck(
                                HealthCheckRecordEntity(
                                    modelId = probe.modelId,
                                    provider = probe.provider.ifBlank { MagpieNetworkClient.extractProvider(probe.modelId) },
                                    status = probe.status,
                                    httpCode = probe.httpCode.toInt(),
                                    latencyMs = probe.latencyMs,
                                    timestamp = probe.recordedAtMs
                                )
                            )
                        }
                    }
                    _cloudSyncStatus.update {
                        it.copy(
                            syncedHealthCount = cloudProbes.size,
                            lastSyncedAtMs = System.currentTimeMillis(),
                            errorMessage = null
                        )
                    }
                }
        }
    }

    private fun handleCloudCollectorError(error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        _cloudSyncStatus.update {
            it.copy(
                isSyncing = false,
                errorMessage = firestoreError?.localizedMessage
                    ?: error.localizedMessage
                    ?: "Cloud sync temporarily unavailable."
            )
        }
    }

    fun triggerManualCloudSync() {
        val syncRepo = cloudSync
        if (syncRepo == null || boundUserId.isNullOrBlank()) {
            onBanner("Running in local-only mode. Sign in with Google in Account to enable Cloud Sync.")
            return
        }
        if (_cloudSyncStatus.value.isSyncing) return
        scope.launch {
            _cloudSyncStatus.update { it.copy(isSyncing = true, errorMessage = null) }
            val profileResult = syncRepo.upsertUserSyncProfile(boundEmail, boundDisplayName)

            val localPrefs = repository.getModelPreferencesOnce()
            localPrefs.forEach { syncRepo.upsertModelPreference(it) }

            val localGroups = repository.getRoutingGroupsOnce()
            localGroups.forEach { syncRepo.upsertRoutingGroup(it) }

            val localProfiles = repository.getAllProfilesOnce()
            localProfiles.forEach { syncRepo.upsertServerProfile(it) }

            val localBenchmarks = repository.getBenchmarkHistoryOnce().take(50)
            localBenchmarks.forEach { syncRepo.addBenchmarkRun(it) }

            val localHealth = repository.getHealthHistoryOnce().take(50)
            localHealth.forEach { syncRepo.addHealthCheckRun(it) }

            val errorMsg = profileResult.exceptionOrNull()?.localizedMessage
            _cloudSyncStatus.update {
                it.copy(
                    isSyncing = false,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    errorMessage = errorMsg
                )
            }
            onBanner(
                if (errorMsg == null) {
                    "Cloud sync complete (${localBenchmarks.size} benchmarks, ${localGroups.size} pools)"
                } else {
                    "Cloud sync warning: $errorMsg"
                }
            )
        }
    }

    suspend fun syncModelPreference(pref: ModelPreferenceEntity) {
        if (isCloudActive) cloudSync?.upsertModelPreference(pref)
    }

    suspend fun deleteModelPreference(modelId: String) {
        if (isCloudActive) cloudSync?.deleteModelPreference(modelId)
    }

    suspend fun syncRoutingGroup(group: RoutingGroupEntity) {
        if (isCloudActive) cloudSync?.upsertRoutingGroup(group)
    }

    suspend fun deleteRoutingGroup(groupId: String) {
        if (isCloudActive) cloudSync?.deleteRoutingGroup(groupId)
    }

    suspend fun syncServerProfile(profile: ServerProfileEntity) {
        if (isCloudActive) cloudSync?.upsertServerProfile(profile)
    }

    suspend fun syncBenchmarkRun(record: BenchmarkRecordEntity) {
        if (isCloudActive) cloudSync?.addBenchmarkRun(record)
    }

    suspend fun deleteBenchmarkRun(modelId: String, timestamp: Long) {
        if (isCloudActive) cloudSync?.deleteBenchmarkRun(modelId, timestamp)
    }

    suspend fun syncHealthCheckRun(record: HealthCheckRecordEntity) {
        if (isCloudActive) cloudSync?.addHealthCheckRun(record)
    }

    suspend fun deleteHealthCheckRun(modelId: String, timestamp: Long) {
        if (isCloudActive) cloudSync?.deleteHealthCheckRun(modelId, timestamp)
    }
}
