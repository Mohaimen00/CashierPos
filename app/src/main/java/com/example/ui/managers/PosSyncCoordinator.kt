package com.example.ui.managers

import com.example.util.AppLog
import com.example.data.BarcodeItem
import com.example.data.BarcodeRepository
import com.example.data.CategoryEntity
import com.example.data.ScanEventEntity
import com.example.mesh.AdminMaintenanceCommand
import com.example.mesh.CatalogSyncCategoryPayload
import com.example.mesh.CatalogSyncKeywordGroupPayload
import com.example.mesh.CatalogSyncPhase
import com.example.mesh.CatalogSyncProgress
import com.example.mesh.DiagnosticLogListener
import com.example.mesh.IncomingSyncTransferProgress
import com.example.mesh.KnownMeshPeer
import com.example.mesh.MaintenanceCommandType
import com.example.mesh.MaintenanceSyncBadgePhase
import com.example.mesh.MaintenanceSyncBadgeState
import com.example.mesh.MeshHandshakePhase
import com.example.mesh.MeshRoomConfig
import com.example.mesh.NearbyMeshManager
import com.example.mesh.SharedBarcodePayload
import com.example.mesh.UnifiedSyncAppliedItemChange
import com.example.mesh.UnifiedSyncArchiveCodec
import com.example.mesh.UnifiedSyncOffer
import com.example.util.KeywordGroup
import com.example.util.ScanSoundPlayer
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class BeamTrayState(
    val items: List<BarcodeItem> = emptyList(),
    val isTransmitting: Boolean = false,
    val confirmedDeliveriesCount: Int = 0,
    val totalExpectedDeliveriesCount: Int = 0,
    val statusMessage: String? = null
)

data class MeshUiSlice(
    val isMeshEnabled: Boolean = false,
    val customDeviceName: String = "",
    val isMeshAdvertising: Boolean = false,
    val isMeshDiscovering: Boolean = false,
    val connectedPeers: Map<String, String> = emptyMap(),
    val incomingSharedItem: SharedBarcodePayload? = null,
    val incomingSharedItems: List<SharedBarcodePayload> = emptyList(),
    val incomingPayloadQueueCount: Int = 0,
    val receivedBeamHistory: List<SharedBarcodePayload> = emptyList(),
    val itemToBeam: BarcodeItem? = null,
    val beamFeedbackMessage: String? = null,
    val beamTrayState: BeamTrayState = BeamTrayState(),
    val catalogSyncProgress: CatalogSyncProgress = CatalogSyncProgress(),
    val incomingUnifiedSyncOffer: UnifiedSyncOffer? = null,
    val knownMeshPeers: List<KnownMeshPeer> = emptyList(),
    val roomConfig: MeshRoomConfig = MeshRoomConfig(),
    val maintenanceCommands: List<AdminMaintenanceCommand> = emptyList(),
    val maintenanceSyncBadgeState: MaintenanceSyncBadgeState = MaintenanceSyncBadgeState(),
    val isApplyingUnifiedSyncOffer: Boolean = false,
    val incomingSyncTransferProgress: IncomingSyncTransferProgress = IncomingSyncTransferProgress()
)

/**
 * Dedicated bridge and coordinator for P2P Nearby Mesh payload routing,
 * stats delta handshakes, catalog/wireless/unified sync offers, and diagnostic callbacks.
 */
class PosSyncCoordinator(
    private val nearbyMeshManager: NearbyMeshManager,
    private val repository: BarcodeRepository,
    private val scope: CoroutineScope,
    private val localDeviceId: String,
    val isMeshEnabledFlow: MutableStateFlow<Boolean>,
    val customDeviceNameFlow: MutableStateFlow<String>,
    val itemToBeamFlow: MutableStateFlow<BarcodeItem?>,
    val beamFeedbackFlow: MutableStateFlow<String?>,
    private val onUserActivity: () -> Unit,
    private val onAnalyticsUpdated: () -> Unit
) {

    private val meshDiagnosticListener = DiagnosticLogListener { entry ->
        if (entry.phase == MeshHandshakePhase.HANDSHAKE_WATCHDOG) {
            val targetName = entry.peerName ?: entry.endpointId ?: "peer"
            showTemporaryBeamFeedback(
                message = "Recovering stalled P2P handshake with $targetName…",
                durationMs = 2800L,
                matchPrefix = "Recovering stalled P2P handshake"
            )
        }
    }

    private data class MeshPeersBundle(
        val enabled: Boolean,
        val name: String,
        val adv: Boolean,
        val disc: Boolean,
        val peers: Map<String, String>
    )

    private data class CatalogSyncBundle(
        val progress: CatalogSyncProgress,
        val unifiedOffer: UnifiedSyncOffer?
    )

    private data class MeshRoomPeersBundle(
        val knownPeers: List<KnownMeshPeer>,
        val roomConfig: MeshRoomConfig,
        val maintenanceCommands: List<AdminMaintenanceCommand>,
        val maintenanceSyncBadgeState: MaintenanceSyncBadgeState
    )

    private val meshPeersFlow = combine(
        isMeshEnabledFlow,
        customDeviceNameFlow,
        nearbyMeshManager.isAdvertising,
        nearbyMeshManager.isDiscovering,
        nearbyMeshManager.connectedPeers
    ) { enabled, name, adv, disc, peers ->
        MeshPeersBundle(enabled, name, adv, disc, peers)
    }

    val beamTrayStateFlow = MutableStateFlow(BeamTrayState())
    val isApplyingUnifiedSyncOfferFlow = MutableStateFlow(false)
    private val applyingOfferSessionIds = ConcurrentHashMap.newKeySet<String>()
    private val pendingTrayDeliveryBarcodes = ConcurrentHashMap<String, String>()
    private var activeTrayTimeoutJob: Job? = null
    @Volatile
    private var onTrayBatchDeliveredCloseModal: (() -> Unit)? = null

    // Sequential, ACK-paced Stats Sync queue & badge state
    private val statsBadgeStateFlow = MutableStateFlow(MaintenanceSyncBadgeState())
    private val syncOutcomeBadgeFlow = MutableStateFlow(MaintenanceSyncBadgeState())
    private var syncOutcomeResetJob: Job? = null
    private val statsQueueLock = Any()
    private val pendingStatsPeerQueue = ArrayDeque<Pair<String, String>>()
    @Volatile
    private var activeStatsPeerEndpointId: String? = null
    @Volatile
    private var isStatsProcessorRunning: Boolean = false
    private var statsQueueProcessorJob: Job? = null
    private var statsBadgeResetJob: Job? = null
    private var statsBadgeWatchdogJob: Job? = null
    @Volatile
    private var statsSpinStartedAtMs: Long = 0L
    private val lastStatsSyncSucceededAtMs = ConcurrentHashMap<String, Long>()

    val isAnyTransferOrSyncActive: Boolean
        get() = nearbyMeshManager.isAnySyncOrTransferActive ||
            beamTrayStateFlow.value.isTransmitting ||
            isApplyingUnifiedSyncOfferFlow.value ||
            statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.STATS_SYNCING

    private val peerStatsCompletionWaiters = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    private val latestRemoteStatsCheck = ConcurrentHashMap<String, Pair<String, Long>>()
    private val incomingStatsCheckWaiters = ConcurrentHashMap<String, CompletableDeferred<Pair<String, Long>>>()
    private val incomingStatsDeltaWaiters = ConcurrentHashMap<String, Pair<Long, CompletableDeferred<Boolean>>>()
    private val pendingStatsAckWaiters = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()
    private val maintenanceHandledEndpoints = ConcurrentHashMap.newKeySet<String>()

    private data class SyncUiBundle(
        val progress: CatalogSyncProgress,
        val unifiedOffer: UnifiedSyncOffer?,
        val trayState: BeamTrayState,
        val isApplyingOffer: Boolean,
        val incomingTransferProgress: IncomingSyncTransferProgress
    )

    private val catalogSyncBundleFlow = combine(
        nearbyMeshManager.catalogSyncProgress,
        nearbyMeshManager.pendingUnifiedSyncOffers,
        beamTrayStateFlow,
        isApplyingUnifiedSyncOfferFlow,
        nearbyMeshManager.incomingSyncTransferProgress
    ) { progress, unifiedOffers, trayState, isApplying, incomingTransfer ->
        SyncUiBundle(progress, unifiedOffers.firstOrNull(), trayState, isApplying, incomingTransfer)
    }

    private val effectiveBadgeStateFlow = combine(
        combine(
            nearbyMeshManager.maintenanceSyncBadgeState,
            statsBadgeStateFlow,
            nearbyMeshManager.incomingSyncTransferProgress
        ) { maintBadge, statsBadge, incomingTransfer ->
            Triple(maintBadge, statsBadge, incomingTransfer)
        },
        combine(
            nearbyMeshManager.catalogSyncProgress,
            isApplyingUnifiedSyncOfferFlow,
            syncOutcomeBadgeFlow
        ) { catalogProgress, isApplying, outcomeBadge ->
            Triple(catalogProgress, isApplying, outcomeBadge)
        }
    ) { (maintBadge, statsBadge, incomingTransfer), (catalogProgress, isApplying, outcomeBadge) ->
        resolveEffectiveBadgeState(
            maintBadge = maintBadge,
            statsBadge = statsBadge,
            incomingTransfer = incomingTransfer,
            catalogProgress = catalogProgress,
            isApplying = isApplying,
            outcomeBadge = outcomeBadge
        )
    }

    private fun resolveEffectiveBadgeState(
        maintBadge: MaintenanceSyncBadgeState,
        statsBadge: MaintenanceSyncBadgeState,
        incomingTransfer: IncomingSyncTransferProgress,
        catalogProgress: CatalogSyncProgress,
        isApplying: Boolean,
        outcomeBadge: MaintenanceSyncBadgeState
    ): MaintenanceSyncBadgeState {
        return when {
            isApplying -> MaintenanceSyncBadgeState(
                phase = MaintenanceSyncBadgePhase.APPLYING_SYNC,
                sessionId = 1L,
                statusMessage = "Applying sync changes…"
            )
            incomingTransfer.isReceiving -> {
                if (incomingTransfer.isUnpacking) {
                    MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.APPLYING_SYNC,
                        peerName = incomingTransfer.senderDeviceName,
                        sessionId = incomingTransfer.payloadId,
                        progressFraction = 1f,
                        hasKnownTotalBytes = true,
                        statusMessage = incomingTransfer.statusMessage.ifBlank { "Verifying sync package…" }
                    )
                } else {
                    MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.RECEIVING_SYNC,
                        peerName = incomingTransfer.senderDeviceName,
                        sessionId = incomingTransfer.payloadId,
                        progressFraction = incomingTransfer.progressFraction,
                        hasKnownTotalBytes = incomingTransfer.totalBytes > 0L,
                        statusMessage = incomingTransfer.statusMessage.ifBlank {
                            "Receiving sync from ${incomingTransfer.senderDeviceName.ifBlank { "peer" }}…"
                        }
                    )
                }
            }
            catalogProgress.phase == CatalogSyncPhase.COMPARING_CATALOGS ||
                catalogProgress.phase == CatalogSyncPhase.SENDING_CHUNKS -> MaintenanceSyncBadgeState(
                phase = MaintenanceSyncBadgePhase.SENDING_SYNC,
                sessionId = catalogProgress.sessionId.hashCode().toLong(),
                progressFraction = catalogProgress.transferProgressFraction,
                hasKnownTotalBytes = catalogProgress.totalBytes > 0L,
                statusMessage = catalogProgress.statusMessage.ifBlank {
                    if (catalogProgress.phase == CatalogSyncPhase.COMPARING_CATALOGS) {
                        "Comparing catalog differences…"
                    } else {
                        "Sending sync…"
                    }
                },
                isReopenableSync = true
            )
            catalogProgress.phase == CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION -> MaintenanceSyncBadgeState(
                phase = MaintenanceSyncBadgePhase.AWAITING_CONFIRMATION,
                sessionId = catalogProgress.sessionId.hashCode().toLong(),
                statusMessage = catalogProgress.statusMessage.ifBlank {
                    "Waiting for receiver confirmation…"
                },
                isReopenableSync = true
            )
            maintBadge.phase != MaintenanceSyncBadgePhase.IDLE -> maintBadge.copy(
                statusMessage = maintBadge.statusMessage.ifBlank {
                    when (maintBadge.phase) {
                        MaintenanceSyncBadgePhase.WAITING_TURN -> "Waiting in maintenance queue…"
                        MaintenanceSyncBadgePhase.SYNCING -> "Admin maintenance ${maintBadge.completedCount}/${maintBadge.totalCount}"
                        MaintenanceSyncBadgePhase.COMPLETED -> "Maintenance sync complete"
                        MaintenanceSyncBadgePhase.COMPLETED_DOUBLE -> "Maintenance & stats sync complete"
                        else -> ""
                    }
                }
            )
            outcomeBadge.phase != MaintenanceSyncBadgePhase.IDLE -> outcomeBadge
            else -> statsBadge.copy(
                statusMessage = statsBadge.statusMessage.ifBlank {
                    when (statsBadge.phase) {
                        MaintenanceSyncBadgePhase.STATS_SYNCING -> "Syncing scan statistics…"
                        MaintenanceSyncBadgePhase.COMPLETED -> "Statistics synced"
                        else -> ""
                    }
                }
            )
        }
    }

    private val meshRoomPeersFlow = combine(
        nearbyMeshManager.knownMeshPeers,
        nearbyMeshManager.roomConfig,
        nearbyMeshManager.adminMaintenanceCommands,
        effectiveBadgeStateFlow
    ) { knownPeers, roomConfig, maintCommands, maintSyncBadge ->
        MeshRoomPeersBundle(
            knownPeers = knownPeers,
            roomConfig = roomConfig,
            maintenanceCommands = maintCommands,
            maintenanceSyncBadgeState = maintSyncBadge
        )
    }

    val meshStateFlow: StateFlow<MeshUiSlice> = combine(
        meshPeersFlow,
        nearbyMeshManager.pendingIncomingQueue,
        nearbyMeshManager.receivedBeamHistory,
        combine(itemToBeamFlow, beamFeedbackFlow, meshRoomPeersFlow) { toBeam, feedback, roomPeers ->
            Triple(toBeam, feedback, roomPeers)
        },
        catalogSyncBundleFlow
    ) { peersBundle, incomingQueue, history, beamTriple, syncBundle ->
        val roomPeers = beamTriple.third
        MeshUiSlice(
            isMeshEnabled = peersBundle.enabled,
            customDeviceName = peersBundle.name,
            isMeshAdvertising = peersBundle.adv,
            isMeshDiscovering = peersBundle.disc,
            connectedPeers = peersBundle.peers,
            incomingSharedItem = incomingQueue.firstOrNull(),
            incomingSharedItems = incomingQueue,
            incomingPayloadQueueCount = incomingQueue.size,
            receivedBeamHistory = history,
            itemToBeam = beamTriple.first,
            beamFeedbackMessage = beamTriple.second,
            beamTrayState = syncBundle.trayState,
            catalogSyncProgress = syncBundle.progress,
            incomingUnifiedSyncOffer = syncBundle.unifiedOffer,
            knownMeshPeers = roomPeers.knownPeers,
            roomConfig = roomPeers.roomConfig,
            maintenanceCommands = roomPeers.maintenanceCommands,
            maintenanceSyncBadgeState = roomPeers.maintenanceSyncBadgeState,
            isApplyingUnifiedSyncOffer = syncBundle.isApplyingOffer,
            incomingSyncTransferProgress = syncBundle.incomingTransferProgress
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MeshUiSlice(
            isMeshEnabled = isMeshEnabledFlow.value,
            customDeviceName = customDeviceNameFlow.value,
            incomingSharedItem = nearbyMeshManager.pendingIncomingQueue.value.firstOrNull(),
            incomingSharedItems = nearbyMeshManager.pendingIncomingQueue.value,
            incomingPayloadQueueCount = nearbyMeshManager.pendingIncomingQueue.value.size,
            receivedBeamHistory = nearbyMeshManager.receivedBeamHistory.value,
            beamTrayState = beamTrayStateFlow.value,
            knownMeshPeers = nearbyMeshManager.knownMeshPeers.value,
            roomConfig = nearbyMeshManager.roomConfig.value
        )
    )

    fun attachCallbacks(
        localItemsProvider: () -> List<BarcodeItem>,
        localCategoriesProvider: () -> List<CategoryEntity>,
        localKeywordGroupsProvider: () -> List<KeywordGroup>,
        onExecuteLocalDelete: suspend (String) -> Boolean,
        onExecuteLocalOverwrite: suspend (AdminMaintenanceCommand) -> Boolean
    ) {
        nearbyMeshManager.addDiagnosticLogListener(meshDiagnosticListener)
        nearbyMeshManager.setDeviceName(customDeviceNameFlow.value)
        nearbyMeshManager.setLocalCatalogBarcodesProvider {
            localItemsProvider()
                .map { it.barcode.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }
        nearbyMeshManager.setLocalCatalogItemsProvider {
            localItemsProvider()
        }
        nearbyMeshManager.onExecuteMaintenanceCommand = { command ->
            when (command.type) {
                MaintenanceCommandType.DELETE -> {
                    onExecuteLocalDelete(command.targetBarcode)
                }
                MaintenanceCommandType.OVERWRITE -> {
                    if (command.hasAnyOverwriteField()) {
                        onExecuteLocalOverwrite(command)
                    } else {
                        false
                    }
                }
            }
        }
        nearbyMeshManager.setLocalCategoriesProvider {
            localCategoriesProvider()
        }
        nearbyMeshManager.setLocalKeywordGroupsProvider {
            localKeywordGroupsProvider().map { group ->
                CatalogSyncKeywordGroupPayload(
                    id = group.id,
                    words = group.words
                )
            }
        }
        nearbyMeshManager.onPeerConnectedListener = { endpointId, persistentPeerId ->
            syncStatsWithConnectedPeer(endpointId, persistentPeerId)
        }
        nearbyMeshManager.onPeerDisconnectedListener = { endpointId ->
            handlePeerDisconnectedForStatsSync(endpointId)
        }
        nearbyMeshManager.onMeshStoppedListener = {
            clearAllStatsSyncState()
        }
        nearbyMeshManager.onMaintenanceActiveForPeer = { endpointId ->
            maintenanceHandledEndpoints.add(endpointId)
        }
        nearbyMeshManager.awaitPeerStatsSyncFinished = { endpointId, timeoutMs ->
            awaitStatsSyncFinishedForPeer(endpointId, timeoutMs)
        }
        nearbyMeshManager.onIncomingStatsSyncPayload = { endpointId, content ->
            handleIncomingStatsSyncPayload(endpointId, content)
        }
        nearbyMeshManager.onIncomingSyncError = { reason ->
            showTemporarySyncBadge(MaintenanceSyncBadgePhase.ERROR, reason, ERROR_BADGE_DURATION_MS)
        }
        scope.launch {
            var prevPhase = CatalogSyncPhase.IDLE
            var prevSessionId = ""
            nearbyMeshManager.catalogSyncProgress.collect { progress ->
                val isNewOutcome = progress.phase != prevPhase || progress.sessionId != prevSessionId
                if (isNewOutcome && progress.sessionId.isNotBlank()) {
                    when (progress.phase) {
                        CatalogSyncPhase.COMPLETED, CatalogSyncPhase.UP_TO_DATE -> {
                            showTemporarySyncBadge(
                                phase = MaintenanceSyncBadgePhase.COMPLETED,
                                message = progress.statusMessage.ifBlank { "Sync completed" },
                                durationMs = SUCCESS_BADGE_DURATION_MS
                            )
                        }
                        CatalogSyncPhase.DECLINED -> {
                            showTemporarySyncBadge(
                                phase = MaintenanceSyncBadgePhase.ERROR,
                                message = progress.statusMessage.ifBlank { "Sync declined by receiver" },
                                durationMs = ERROR_BADGE_DURATION_MS
                            )
                        }
                        CatalogSyncPhase.FAILED_DISCONNECTED -> {
                            showTemporarySyncBadge(
                                phase = MaintenanceSyncBadgePhase.ERROR,
                                message = progress.statusMessage.ifBlank { "Sync interrupted" },
                                durationMs = ERROR_BADGE_DURATION_MS
                            )
                        }
                        else -> Unit
                    }
                }
                prevPhase = progress.phase
                prevSessionId = progress.sessionId
            }
        }
        scope.launch {
            nearbyMeshManager.deliveryAckDetails.collect { ackEvent ->
                handleIncomingTrayDeliveryAck(ackEvent.endpointId, ackEvent.payloadId, ackEvent.peerName)
            }
        }
        scope.launch {
            nearbyMeshManager.ackEvents.collect { (_, peerName) ->
                onUserActivity()
                if (pendingTrayDeliveryBarcodes.isEmpty()) {
                    ScanSoundPlayer.playDeliveryAck()
                    showTemporaryBeamFeedback(
                        message = "Delivered & confirmed by $peerName",
                        durationMs = 3000L,
                        matchPrefix = "Delivered & confirmed"
                    )
                }
            }
        }
        scope.launch {
            nearbyMeshManager.newRegisterJoinedEvents.collect { event ->
                onUserActivity()
                val roleNote = if (event.isAdminPeer) " (Co-Admin)" else ""
                showTemporaryBeamFeedback(
                    message = "New register joined: ${event.displayName}$roleNote",
                    durationMs = 4000L,
                    matchPrefix = "New register joined:"
                )
            }
        }
        scope.launch {
            nearbyMeshManager.meshBannerEvents.collect { msg ->
                showTemporaryBeamFeedback(
                    message = msg,
                    durationMs = 3500L
                )
            }
        }
    }

    fun detachCallbacks() {
        nearbyMeshManager.removeDiagnosticLogListener(meshDiagnosticListener)
    }

    fun showTemporaryBeamFeedback(
        message: String,
        durationMs: Long = 3000L,
        matchPrefix: String? = null,
        matchSubstring: String? = null
    ) {
        beamFeedbackFlow.value = message
        scope.launch {
            delay(durationMs)
            val current = beamFeedbackFlow.value ?: return@launch
            val shouldClear = when {
                matchPrefix != null -> current.startsWith(matchPrefix)
                matchSubstring != null -> current.contains(matchSubstring)
                else -> current == message
            }
            if (shouldClear) {
                beamFeedbackFlow.value = null
            }
        }
    }

    fun showTemporarySyncBadge(
        phase: MaintenanceSyncBadgePhase,
        message: String,
        durationMs: Long
    ) {
        syncOutcomeResetJob?.cancel()
        val sessionId = System.nanoTime()
        syncOutcomeBadgeFlow.value = MaintenanceSyncBadgeState(
            phase = phase,
            sessionId = sessionId,
            statusMessage = message
        )
        syncOutcomeResetJob = scope.launch {
            delay(durationMs)
            if (syncOutcomeBadgeFlow.value.sessionId == sessionId) {
                syncOutcomeBadgeFlow.value = MaintenanceSyncBadgeState()
            }
        }
    }

    companion object {
        const val STATS_DELTA_BATCH_SIZE = 50
        const val STATS_DELTA_INTER_BATCH_DELAY_MS = 80L
        private const val STATS_ACK_TIMEOUT_MS = 2500L
        private const val STATS_MIN_SPIN_MS = 600L
        private const val STATS_DEDUP_WINDOW_MS = 3000L
        private const val STATS_BADGE_WATCHDOG_MS = 22_000L
        private const val ERROR_BADGE_DURATION_MS = 2000L
        private const val SUCCESS_BADGE_DURATION_MS = 1500L
    }

    private fun scheduleStatsBadgeWatchdog() {
        statsBadgeWatchdogJob?.cancel()
        statsBadgeWatchdogJob = scope.launch {
            delay(STATS_BADGE_WATCHDOG_MS)
            val stuckIdle = synchronized(statsQueueLock) {
                activeStatsPeerEndpointId == null && pendingStatsPeerQueue.isEmpty()
            }
            if (stuckIdle && statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.STATS_SYNCING) {
                statsBadgeStateFlow.value = MaintenanceSyncBadgeState()
            } else if (!stuckIdle && statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.STATS_SYNCING) {
                synchronized(statsQueueLock) {
                    activeStatsPeerEndpointId = null
                    pendingStatsPeerQueue.clear()
                    isStatsProcessorRunning = false
                }
                statsBadgeStateFlow.value = MaintenanceSyncBadgeState()
            }
        }
    }

    internal fun currentStatsBadgePhaseForTesting(): MaintenanceSyncBadgePhase = statsBadgeStateFlow.value.phase

    private suspend fun awaitStatsSyncFinishedForPeer(endpointId: String, timeoutMs: Long): Boolean {
        val waiter = peerStatsCompletionWaiters[endpointId] ?: return false
        return withTimeoutOrNull(timeoutMs) { waiter.await() } ?: false
    }

    private fun handlePeerDisconnectedForStatsSync(endpointId: String) {
        synchronized(statsQueueLock) {
            pendingStatsPeerQueue.removeAll { it.first == endpointId }
        }
        maintenanceHandledEndpoints.remove(endpointId)
        lastStatsSyncSucceededAtMs.remove(endpointId)
        latestRemoteStatsCheck.remove(endpointId)
        incomingStatsCheckWaiters.remove(endpointId)?.cancel()
        incomingStatsDeltaWaiters.remove(endpointId)?.second?.complete(false)
        peerStatsCompletionWaiters.remove(endpointId)?.complete(false)
        val prefix = "$endpointId|"
        pendingStatsAckWaiters.keys
            .filter { it.startsWith(prefix) }
            .forEach { key -> pendingStatsAckWaiters.remove(key)?.complete(false) }

        val noStatsLeft = synchronized(statsQueueLock) {
            pendingStatsPeerQueue.isEmpty() && activeStatsPeerEndpointId == null
        }
        if (noStatsLeft && statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.STATS_SYNCING) {
            statsBadgeStateFlow.value = MaintenanceSyncBadgeState()
        }
    }

    private fun clearAllStatsSyncState() {
        synchronized(statsQueueLock) {
            pendingStatsPeerQueue.clear()
            activeStatsPeerEndpointId = null
            isStatsProcessorRunning = false
        }
        statsQueueProcessorJob?.cancel()
        statsQueueProcessorJob = null
        statsBadgeResetJob?.cancel()
        statsBadgeResetJob = null
        statsBadgeWatchdogJob?.cancel()
        statsBadgeWatchdogJob = null
        maintenanceHandledEndpoints.clear()
        lastStatsSyncSucceededAtMs.clear()
        latestRemoteStatsCheck.clear()
        incomingStatsCheckWaiters.values.forEach { it.cancel() }
        incomingStatsCheckWaiters.clear()
        incomingStatsDeltaWaiters.values.forEach { it.second.complete(false) }
        incomingStatsDeltaWaiters.clear()
        pendingStatsAckWaiters.values.forEach { it.complete(false) }
        pendingStatsAckWaiters.clear()
        peerStatsCompletionWaiters.values.forEach { it.complete(false) }
        peerStatsCompletionWaiters.clear()
        statsBadgeStateFlow.value = MaintenanceSyncBadgeState()
    }

    fun triggerManualStatsSync() {
        val peers = nearbyMeshManager.connectedPeers.value
        peers.keys.filterNot { NearbyMeshManager.isRelayedEndpoint(it) }.forEach { endpointId ->
            val peerOriginId = nearbyMeshManager.getEndpointOriginDeviceId(endpointId).orEmpty()
            syncStatsWithConnectedPeer(endpointId, persistentPeerId = peerOriginId)
        }
    }

    internal suspend fun sendStatsDeltaBatches(
        endpointId: String,
        targetPeerId: String,
        events: List<ScanEventEntity>,
        overallMaxSeq: Long
    ): Boolean {
        if (events.isEmpty()) return true
        val chunks = events.chunked(STATS_DELTA_BATCH_SIZE)
        for ((index, batch) in chunks.withIndex()) {
            if (!nearbyMeshManager.connectedPeers.value.containsKey(endpointId)) return false
            val batchMaxSeq = if (index == chunks.lastIndex) {
                maxOf(overallMaxSeq, batch.maxOf { it.localSeq })
            } else {
                batch.maxOf { it.localSeq }
            }
            val json = JSONObject().apply {
                put("type", "STATS_DELTA")
                put("originDeviceId", localDeviceId)
                put("targetPeerId", targetPeerId)
                put("maxSeq", batchMaxSeq)
                val eventsArr = JSONArray()
                batch.forEach { ev ->
                    val evObj = JSONObject().apply {
                        put("originDeviceId", ev.originDeviceId)
                        put("localSeq", ev.localSeq)
                        put("itemId", ev.itemId)
                        put("barcode", ev.barcode)
                        put("itemName", ev.itemName)
                        put("category", ev.category)
                        put("hasBarcode", ev.hasBarcode)
                        put("dateStr", ev.dateStr)
                        put("timestamp", ev.timestamp)
                    }
                    eventsArr.put(evObj)
                }
                put("events", eventsArr)
            }
            val payloadStr = json.toString()
            val ackKey = "$endpointId|$batchMaxSeq"
            var batchAcked = false
            for (attempt in 0..1) {
                if (!nearbyMeshManager.connectedPeers.value.containsKey(endpointId)) return false
                val ackDeferred = CompletableDeferred<Boolean>()
                pendingStatsAckWaiters[ackKey] = ackDeferred
                nearbyMeshManager.sendStatsSyncMessage(endpointId, payloadStr)
                val ok = withTimeoutOrNull(STATS_ACK_TIMEOUT_MS) { ackDeferred.await() } ?: false
                pendingStatsAckWaiters.remove(ackKey)
                if (ok) {
                    batchAcked = true
                    break
                }
            }
            if (!batchAcked) return false
            if (index < chunks.lastIndex) {
                delay(STATS_DELTA_INTER_BATCH_DELAY_MS)
            }
        }
        return true
    }

    fun syncStatsWithConnectedPeer(
        endpointId: String,
        persistentPeerId: String,
        ignoreDedupWindow: Boolean = false
    ) {
        if (NearbyMeshManager.isRelayedEndpoint(endpointId)) return
        if (!nearbyMeshManager.connectedPeers.value.containsKey(endpointId)) return
        if (!ignoreDedupWindow) {
            val lastOk = lastStatsSyncSucceededAtMs[endpointId] ?: 0L
            if (lastOk > 0L && System.currentTimeMillis() - lastOk < STATS_DEDUP_WINDOW_MS) {
                return
            }
        }
        // Fresh completion deferred for this peer sync session
        peerStatsCompletionWaiters[endpointId] = CompletableDeferred()
        var shouldStartProcessor = false
        synchronized(statsQueueLock) {
            if (activeStatsPeerEndpointId != endpointId && pendingStatsPeerQueue.none { it.first == endpointId }) {
                pendingStatsPeerQueue.addLast(endpointId to persistentPeerId)
            }
            if (!isStatsProcessorRunning) {
                isStatsProcessorRunning = true
                shouldStartProcessor = true
            }
        }
        // Immediately transition to loading circle for non-maintenance peers (interrupting any lingering check)
        if (!maintenanceHandledEndpoints.contains(endpointId)) {
            statsBadgeResetJob?.cancel()
            if (statsBadgeStateFlow.value.phase != MaintenanceSyncBadgePhase.STATS_SYNCING) {
                statsSpinStartedAtMs = System.currentTimeMillis()
                statsBadgeStateFlow.value = MaintenanceSyncBadgeState(
                    phase = MaintenanceSyncBadgePhase.STATS_SYNCING,
                    sessionId = System.nanoTime(),
                    statusMessage = "Syncing scan statistics…"
                )
            }
            scheduleStatsBadgeWatchdog()
        }
        if (shouldStartProcessor) {
            statsQueueProcessorJob = scope.launch(Dispatchers.IO) {
                processStatsSyncQueue()
            }
        }
    }

    private suspend fun processStatsSyncQueue() {
        var anyStandaloneStatsSucceeded = false
        try {
            while (true) {
                val nextPair = synchronized(statsQueueLock) {
                    val popped = pendingStatsPeerQueue.removeFirstOrNull()
                    activeStatsPeerEndpointId = popped?.first
                    popped
                }
                if (nextPair == null) {
                    // Before exiting, finish minimum spin dwell if we succeeded, then re-check queue atomically
                    if (anyStandaloneStatsSucceeded &&
                        statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.STATS_SYNCING
                    ) {
                        val elapsed = System.currentTimeMillis() - statsSpinStartedAtMs
                        if (elapsed < STATS_MIN_SPIN_MS) {
                            delay(STATS_MIN_SPIN_MS - elapsed)
                        }
                    }
                    val shouldExit = synchronized(statsQueueLock) {
                        if (pendingStatsPeerQueue.isEmpty() && activeStatsPeerEndpointId == null) {
                            isStatsProcessorRunning = false
                            true
                        } else {
                            false
                        }
                    }
                    if (shouldExit) break else continue
                }

                val (endpointId, persistentPeerId) = nextPair
                var peerSucceeded = false
                try {
                    // Defer background Stats Sync while a user-initiated Unified Catalog Sync transfer is active
                    var deferWaitMs = 0L
                    while (nearbyMeshManager.isCatalogSyncTransferActive && deferWaitMs < 15_000L) {
                        delay(500L)
                        deferWaitMs += 500L
                        if (!nearbyMeshManager.connectedPeers.value.containsKey(endpointId)) break
                    }
                    if (nearbyMeshManager.connectedPeers.value.containsKey(endpointId)) {
                        if (!maintenanceHandledEndpoints.contains(endpointId) &&
                            statsBadgeStateFlow.value.phase != MaintenanceSyncBadgePhase.STATS_SYNCING
                        ) {
                            statsBadgeResetJob?.cancel()
                            statsSpinStartedAtMs = System.currentTimeMillis()
                            statsBadgeStateFlow.value = MaintenanceSyncBadgeState(
                                phase = MaintenanceSyncBadgePhase.STATS_SYNCING,
                                sessionId = System.nanoTime(),
                                statusMessage = "Syncing scan statistics…"
                            )
                            scheduleStatsBadgeWatchdog()
                        }

                        val initialOriginId = persistentPeerId.trim().takeIf {
                            it.isNotEmpty() && !it.equals(endpointId, ignoreCase = true)
                        } ?: nearbyMeshManager.getEndpointOriginDeviceId(endpointId)
                        if (initialOriginId != null) {
                            nearbyMeshManager.registerEndpointOriginDeviceId(endpointId, initialOriginId)
                        }

                        // 1) Announce our originDeviceId and localMaxSeq
                        val localMaxSeq = repository.getMaxLocalSeqForOrigin(localDeviceId)
                        val checkJson = JSONObject().apply {
                            put("type", "STATS_CHECK")
                            put("originDeviceId", localDeviceId)
                            put("targetPeerId", initialOriginId.orEmpty())
                            put("maxSeq", localMaxSeq)
                        }
                        nearbyMeshManager.sendStatsSyncMessage(endpointId, checkJson.toString())

                        // 2) Wait for remote peer's STATS_CHECK (or use cached one if it already arrived)
                        val remoteCheck = latestRemoteStatsCheck[endpointId] ?: run {
                            val checkWaiter = CompletableDeferred<Pair<String, Long>>()
                            incomingStatsCheckWaiters[endpointId] = checkWaiter
                            val cachedAfterRegister = latestRemoteStatsCheck[endpointId]
                            if (cachedAfterRegister != null) {
                                incomingStatsCheckWaiters.remove(endpointId)
                                cachedAfterRegister
                            } else {
                                val awaited = withTimeoutOrNull(4500L) { checkWaiter.await() }
                                incomingStatsCheckWaiters.remove(endpointId)
                                awaited
                            }
                        }

                        if (remoteCheck != null && nearbyMeshManager.connectedPeers.value.containsKey(endpointId)) {
                            val (remoteOriginId, remoteMaxSeq) = remoteCheck
                            val resolvedOriginId = remoteOriginId.ifBlank {
                                initialOriginId ?: nearbyMeshManager.getEndpointOriginDeviceId(endpointId).orEmpty()
                            }

                            // 3) Incoming direction: request missing scans if peer is ahead, else already up-to-date
                            var incomingOk = true
                            if (resolvedOriginId.isNotEmpty() && remoteMaxSeq > 0L) {
                                val actualHaveSeq = repository.getMaxLocalSeqForOrigin(resolvedOriginId)
                                if (actualHaveSeq < remoteMaxSeq) {
                                    val deltaDone = CompletableDeferred<Boolean>()
                                    incomingStatsDeltaWaiters[endpointId] = remoteMaxSeq to deltaDone
                                    val needJson = JSONObject().apply {
                                        put("type", "STATS_NEED_FROM")
                                        put("originDeviceId", localDeviceId)
                                        put("targetOriginDeviceId", resolvedOriginId)
                                        put("afterSeq", actualHaveSeq)
                                    }
                                    nearbyMeshManager.sendStatsSyncMessage(endpointId, needJson.toString())
                                    incomingOk = withTimeoutOrNull(9000L) { deltaDone.await() } ?: false
                                    incomingStatsDeltaWaiters.remove(endpointId)
                                }
                            }

                            // 4) Outgoing direction: push unsynced local scans sequentially & ACK-paced, or 0 to send
                            var outgoingOk = true
                            if (resolvedOriginId.isNotEmpty() && nearbyMeshManager.connectedPeers.value.containsKey(endpointId)) {
                                val (unsyncedEvents, maxSeq) = repository.getUnsyncedDeltaForPeer(localDeviceId, resolvedOriginId)
                                if (unsyncedEvents.isNotEmpty()) {
                                    outgoingOk = sendStatsDeltaBatches(
                                        endpointId = endpointId,
                                        targetPeerId = resolvedOriginId,
                                        events = unsyncedEvents,
                                        overallMaxSeq = maxSeq
                                    )
                                }
                            }

                            peerSucceeded = incomingOk && outgoingOk && nearbyMeshManager.connectedPeers.value.containsKey(endpointId)
                        }
                    }
                } catch (e: Exception) {
                    AppLog.e("PosSyncCoordinator", "Failed to sync stats delta with peer $endpointId", e)
                } finally {
                    if (peerSucceeded) {
                        lastStatsSyncSucceededAtMs[endpointId] = System.currentTimeMillis()
                    }
                    peerStatsCompletionWaiters[endpointId]?.complete(peerSucceeded)
                    if (peerSucceeded && !maintenanceHandledEndpoints.contains(endpointId)) {
                        anyStandaloneStatsSucceeded = true
                    }
                    synchronized(statsQueueLock) {
                        if (activeStatsPeerEndpointId == endpointId) {
                            activeStatsPeerEndpointId = null
                        }
                    }
                }
            }
        } finally {
            val resetStuckBadge = synchronized(statsQueueLock) {
                activeStatsPeerEndpointId = null
                isStatsProcessorRunning = false
                pendingStatsPeerQueue.isEmpty() && !anyStandaloneStatsSucceeded
            }
            if (resetStuckBadge && statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.STATS_SYNCING) {
                statsBadgeStateFlow.value = MaintenanceSyncBadgeState()
            }
            statsBadgeWatchdogJob?.cancel()
            statsBadgeWatchdogJob = null
        }

        // Queue is now empty: show single green checkmark briefly if any standalone stats peer succeeded
        val stillEmpty = synchronized(statsQueueLock) {
            pendingStatsPeerQueue.isEmpty() && activeStatsPeerEndpointId == null && !isStatsProcessorRunning
        }
        if (anyStandaloneStatsSucceeded && stillEmpty) {
            statsBadgeResetJob?.cancel()
            statsBadgeResetJob = scope.launch {
                statsBadgeStateFlow.value = MaintenanceSyncBadgeState(
                    phase = MaintenanceSyncBadgePhase.COMPLETED,
                    sessionId = System.nanoTime(),
                    statusMessage = "Statistics synced"
                )
                delay(SUCCESS_BADGE_DURATION_MS)
                val stillQuiet = synchronized(statsQueueLock) {
                    pendingStatsPeerQueue.isEmpty() && activeStatsPeerEndpointId == null
                }
                if (stillQuiet && statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.COMPLETED) {
                    statsBadgeStateFlow.value = MaintenanceSyncBadgeState()
                }
            }
        } else if (stillEmpty && statsBadgeStateFlow.value.phase == MaintenanceSyncBadgePhase.STATS_SYNCING) {
            statsBadgeStateFlow.value = MaintenanceSyncBadgeState()
        }
    }

    fun handleIncomingStatsSyncPayload(endpointId: String, payloadStr: String) {
        scope.launch(Dispatchers.IO) {
            try {
                val json = JSONObject(payloadStr)
                val peerOriginDeviceId = json.optString("originDeviceId").trim().takeIf {
                    it.isNotEmpty() && !it.equals(endpointId, ignoreCase = true)
                }.orEmpty()
                if (peerOriginDeviceId.isNotEmpty()) {
                    nearbyMeshManager.registerEndpointOriginDeviceId(endpointId, peerOriginDeviceId)
                }

                when (json.optString("type")) {
                    "STATS_DELTA" -> {
                        val maxSeq = json.optLong("maxSeq", 0L)
                        val eventsArr = json.optJSONArray("events")
                        val eventsList = mutableListOf<ScanEventEntity>()
                        if (eventsArr != null) {
                            for (i in 0 until eventsArr.length()) {
                                val evObj = eventsArr.getJSONObject(i)
                                eventsList.add(
                                    ScanEventEntity(
                                        originDeviceId = evObj.optString("originDeviceId", peerOriginDeviceId).trim()
                                            .ifEmpty { peerOriginDeviceId },
                                        localSeq = evObj.optLong("localSeq"),
                                        itemId = evObj.optLong("itemId"),
                                        barcode = evObj.optString("barcode").trim(),
                                        itemName = evObj.optString("itemName"),
                                        category = evObj.optString("category"),
                                        hasBarcode = evObj.optBoolean("hasBarcode"),
                                        dateStr = evObj.optString("dateStr"),
                                        timestamp = evObj.optLong("timestamp", System.currentTimeMillis())
                                    )
                                )
                            }
                        }
                        val checkpointKey = peerOriginDeviceId.ifEmpty {
                            nearbyMeshManager.getEndpointOriginDeviceId(endpointId).orEmpty()
                        }
                        if (checkpointKey.isNotEmpty()) {
                            repository.applyIncomingPeerDelta(eventsList, checkpointKey, maxSeq)
                        }

                        val ackJson = JSONObject().apply {
                            put("type", "STATS_ACK")
                            put("originDeviceId", localDeviceId)
                            put("targetPeerId", checkpointKey)
                            put("ackedSeq", maxSeq)
                        }
                        nearbyMeshManager.sendStatsSyncMessage(endpointId, ackJson.toString())
                        onAnalyticsUpdated()

                        val deltaWaiter = incomingStatsDeltaWaiters[endpointId]
                        if (deltaWaiter != null && maxSeq >= deltaWaiter.first) {
                            incomingStatsDeltaWaiters.remove(endpointId)
                            deltaWaiter.second.complete(true)
                        }
                    }
                    "STATS_CHECK" -> {
                        val remoteMaxSeq = json.optLong("maxSeq", 0L)
                        val resolvedPeerOriginId = peerOriginDeviceId.ifEmpty {
                            nearbyMeshManager.getEndpointOriginDeviceId(endpointId).orEmpty()
                        }
                        if (resolvedPeerOriginId.isNotEmpty()) {
                            val checkPair = resolvedPeerOriginId to remoteMaxSeq
                            latestRemoteStatsCheck[endpointId] = checkPair
                            incomingStatsCheckWaiters.remove(endpointId)?.complete(checkPair)
                            // If this peer isn't currently queued/active in our stats processor (e.g. remote initiated manual sync),
                            // enqueue it cleanly so it runs sequentially through the queue.
                            val alreadyTracked = synchronized(statsQueueLock) {
                                activeStatsPeerEndpointId == endpointId || pendingStatsPeerQueue.any { it.first == endpointId }
                            }
                            if (!alreadyTracked && peerStatsCompletionWaiters[endpointId]?.isCompleted != false) {
                                val actualHaveSeq = repository.getMaxLocalSeqForOrigin(resolvedPeerOriginId)
                                val (unsyncedEvents, _) = repository.getUnsyncedDeltaForPeer(localDeviceId, resolvedPeerOriginId)
                                if (actualHaveSeq < remoteMaxSeq || unsyncedEvents.isNotEmpty()) {
                                    syncStatsWithConnectedPeer(endpointId, resolvedPeerOriginId)
                                }
                            }
                        }
                    }
                    "STATS_NEED_FROM" -> {
                        val targetOriginId = json.optString("targetOriginDeviceId").trim()
                        val afterSeq = json.optLong("afterSeq", 0L)
                        val resolvedPeerOriginId = peerOriginDeviceId.ifEmpty {
                            nearbyMeshManager.getEndpointOriginDeviceId(endpointId).orEmpty()
                        }
                        if (targetOriginId == localDeviceId && resolvedPeerOriginId.isNotEmpty()) {
                            val missingEvents = repository.getBarcodedEventsSinceSeq(localDeviceId, afterSeq)
                            if (missingEvents.isNotEmpty()) {
                                val maxSeq = missingEvents.maxOf { it.localSeq }
                                sendStatsDeltaBatches(
                                    endpointId = endpointId,
                                    targetPeerId = resolvedPeerOriginId,
                                    events = missingEvents,
                                    overallMaxSeq = maxSeq
                                )
                            } else {
                                // Reply immediately with an empty delta so the requester does not stall for 9s
                                val maxSeq = maxOf(afterSeq, repository.getMaxLocalSeqForOrigin(localDeviceId))
                                val emptyDelta = JSONObject().apply {
                                    put("type", "STATS_DELTA")
                                    put("originDeviceId", localDeviceId)
                                    put("targetPeerId", resolvedPeerOriginId)
                                    put("maxSeq", maxSeq)
                                    put("events", JSONArray())
                                }
                                nearbyMeshManager.sendStatsSyncMessage(endpointId, emptyDelta.toString())
                            }
                        }
                    }
                    "STATS_ACK" -> {
                        val resolvedPeerOriginId = peerOriginDeviceId.ifEmpty {
                            nearbyMeshManager.getEndpointOriginDeviceId(endpointId).orEmpty()
                        }
                        val ackedSeq = json.optLong("ackedSeq", 0L)
                        if (ackedSeq > 0L && resolvedPeerOriginId.isNotEmpty()) {
                            repository.markPeerLocalSeqSynced(resolvedPeerOriginId, ackedSeq)
                        }
                        if (ackedSeq > 0L) {
                            pendingStatsAckWaiters.remove("$endpointId|$ackedSeq")?.complete(true)
                        }
                    }
                }
            } catch (e: Exception) {
                AppLog.e("PosSyncCoordinator", "Error handling incoming stats sync payload", e)
            }
        }
    }

    fun beamCustomPayload(
        barcode: String,
        text: String,
        targetEndpointIds: Set<String>? = null,
        targetDeviceName: String? = null,
        restrictSavingAndScreenshots: Boolean = false,
        isAdminMode: Boolean = false
    ) {
        onUserActivity()
        val cleanBarcode = barcode.trim()
        val cleanText = text.trim()
        if (cleanBarcode.isEmpty() && cleanText.isEmpty()) return

        val label = when {
            cleanText.isNotEmpty() && cleanBarcode.isNotEmpty() -> "$cleanText ($cleanBarcode)"
            cleanText.isNotEmpty() -> cleanText
            else -> cleanBarcode
        }

        val effectiveRestrict = restrictSavingAndScreenshots || (isAdminMode && restrictSavingAndScreenshots)
        val payload = SharedBarcodePayload(
            barcode = cleanBarcode,
            name = cleanText,
            price = "",
            notes = "",
            categoryName = "",
            senderDeviceName = customDeviceNameFlow.value,
            restrictSavingAndScreenshots = effectiveRestrict
        )

        val activeTargets = targetEndpointIds?.filter { nearbyMeshManager.connectedPeers.value.containsKey(it) }?.toSet()
        if (activeTargets != null && activeTargets.isNotEmpty()) {
            if (activeTargets.size == 1) {
                val targetEndpointId = activeTargets.first()
                val targetName = targetDeviceName ?: nearbyMeshManager.connectedPeers.value[targetEndpointId] ?: "Peer Register"
                nearbyMeshManager.sendBarcodePayload(targetEndpointId, payload) { success ->
                    if (success) ScanSoundPlayer.playBeamSent() else ScanSoundPlayer.playActionError()
                    val msg = if (success) "Beamed \"$label\" to $targetName" else "Failed to beam to $targetName"
                    showTemporaryBeamFeedback(msg, durationMs = 3000L, matchSubstring = label)
                }
            } else {
                nearbyMeshManager.sendBarcodePayloadToTargets(activeTargets, payload) { sentCount, _ ->
                    if (sentCount > 0) ScanSoundPlayer.playBeamSent() else ScanSoundPlayer.playActionError()
                    val msg = if (sentCount > 0) "Beamed \"$label\" to $sentCount register(s)" else "Failed to beam"
                    showTemporaryBeamFeedback(msg, durationMs = 3000L, matchSubstring = label)
                }
            }
        } else {
            nearbyMeshManager.broadcastBarcodePayload(payload) { sentCount, _ ->
                if (sentCount > 0) ScanSoundPlayer.playBeamSent() else ScanSoundPlayer.playActionError()
                val msg = if (sentCount > 0) "Broadcasted \"$label\" to $sentCount register(s)" else "No connected peers available"
                showTemporaryBeamFeedback(msg, durationMs = 3000L, matchSubstring = label)
            }
        }
    }

    fun beamItemToPeer(
        item: BarcodeItem,
        targetEndpointId: String?,
        targetDeviceName: String?,
        restrictSavingAndScreenshots: Boolean = false,
        isAdminMode: Boolean = false
    ) {
        val effectiveRestrict = item.restrictSavingAndScreenshots || (isAdminMode && restrictSavingAndScreenshots)
        val payload = SharedBarcodePayload(
            barcode = item.barcode,
            name = item.name,
            price = item.price,
            notes = item.notes,
            categoryName = item.category,
            senderDeviceName = customDeviceNameFlow.value,
            restrictSavingAndScreenshots = effectiveRestrict
        )
        if (targetEndpointId != null) {
            nearbyMeshManager.sendBarcodePayload(targetEndpointId, payload) { success ->
                if (success) ScanSoundPlayer.playBeamSent() else ScanSoundPlayer.playActionError()
                val targetName = targetDeviceName ?: "Peer Register"
                val msg = if (success) "Beamed \"${item.name}\" to $targetName" else "Failed to beam to $targetName"
                showTemporaryBeamFeedback(msg, durationMs = 3000L, matchSubstring = item.name)
            }
        } else {
            nearbyMeshManager.broadcastBarcodePayload(payload) { sentCount, _ ->
                if (sentCount > 0) ScanSoundPlayer.playBeamSent() else ScanSoundPlayer.playActionError()
                val msg = if (sentCount > 0) "Broadcasted \"${item.name}\" to $sentCount register(s)" else "No connected peers available"
                showTemporaryBeamFeedback(msg, durationMs = 3000L, matchSubstring = item.name)
            }
        }
    }

    fun acceptIncomingUnifiedSyncOffer(
        offer: UnifiedSyncOffer,
        itemChanges: List<UnifiedSyncAppliedItemChange>,
        selectedCategories: List<CatalogSyncCategoryPayload>,
        selectedKeywordGroups: List<CatalogSyncKeywordGroupPayload>,
        currentKeywordGroups: List<KeywordGroup>,
        onUpdateKeywordGroups: (List<KeywordGroup>) -> Unit
    ) {
        // Strict synchronous double-tap / duplicate-apply lock per sessionId
        if (!applyingOfferSessionIds.add(offer.sessionId)) return
        isApplyingUnifiedSyncOfferFlow.value = true

        scope.launch {
            try {
                val activeItemChanges = itemChanges.filter { it.acceptedFields.isNotEmpty() }
                if (activeItemChanges.isEmpty() && selectedCategories.isEmpty() && selectedKeywordGroups.isEmpty()) {
                    nearbyMeshManager.dismissUnifiedSyncOffer(offer.sessionId)
                    return@launch
                }

                val repoResult = if (activeItemChanges.isNotEmpty() || selectedCategories.isNotEmpty()) {
                    repository.applyUnifiedSyncChanges(
                        itemChanges = activeItemChanges,
                        categories = selectedCategories,
                        fieldSelection = offer.fieldSelection
                    )
                } else {
                    BarcodeRepository.UnifiedSyncApplyResult(0, 0, 0)
                }

                var mergedKeywordsCount = 0
                if (selectedKeywordGroups.isNotEmpty() && offer.fieldSelection.syncKeywords) {
                    val (mergedList, count) = PosBackupManager.mergeIncomingSyncKeywordGroups(
                        existingGroups = currentKeywordGroups,
                        incomingGroups = selectedKeywordGroups,
                        forceOverwrite = offer.fieldSelection.forceKeywords
                    )
                    mergedKeywordsCount = count
                    if (mergedKeywordsCount > 0) {
                        onUpdateKeywordGroups(mergedList)
                    }
                }

                nearbyMeshManager.notifyReceiverAppliedUnifiedSyncOffer(
                    offer = offer,
                    addedCount = repoResult.addedItemsCount,
                    updatedCount = repoResult.updatedItemsCount,
                    categoriesCount = repoResult.appliedCategoriesCount,
                    addedKeywordsCount = mergedKeywordsCount
                )

                val totalApplied = repoResult.addedItemsCount +
                    repoResult.updatedItemsCount +
                    repoResult.appliedCategoriesCount +
                    mergedKeywordsCount

                if (totalApplied > 0) {
                    onAnalyticsUpdated()
                    ScanSoundPlayer.playBatchSyncComplete()
                    val parts = buildList {
                        if (repoResult.addedItemsCount > 0) add("+${repoResult.addedItemsCount} new")
                        if (repoResult.updatedItemsCount > 0) add("${repoResult.updatedItemsCount} updated")
                        if (repoResult.appliedCategoriesCount > 0) add("${repoResult.appliedCategoriesCount} category")
                        if (mergedKeywordsCount > 0) add("$mergedKeywordsCount keyword group(s)")
                    }
                    val summary = "Sync applied: ${parts.joinToString(", ")}"
                    showTemporarySyncBadge(
                        phase = MaintenanceSyncBadgePhase.COMPLETED,
                        message = summary,
                        durationMs = SUCCESS_BADGE_DURATION_MS
                    )
                    showTemporaryBeamFeedback(
                        message = summary,
                        durationMs = 3500L
                    )
                }
            } catch (e: Exception) {
                AppLog.e("PosSyncCoordinator", "Failed applying incoming unified sync offer", e)
                showTemporarySyncBadge(
                    phase = MaintenanceSyncBadgePhase.ERROR,
                    message = "Failed to apply sync changes",
                    durationMs = ERROR_BADGE_DURATION_MS
                )
            } finally {
                UnifiedSyncArchiveCodec.cleanupStagingDir(offer.stagingDirPath)
                applyingOfferSessionIds.remove(offer.sessionId)
                isApplyingUnifiedSyncOfferFlow.value = applyingOfferSessionIds.isNotEmpty()
            }
        }
    }

    // --- Multi-Item Beam Staging Tray (Rule Override + Delivery-Verified Clear) ---

    fun addItemsToBeamTray(newItems: List<BarcodeItem>) {
        if (newItems.isEmpty()) return
        onUserActivity()
        val current = beamTrayStateFlow.value
        val merged = LinkedHashMap<String, BarcodeItem>()
        for (existing in current.items) {
            val clean = existing.barcode.trim()
            if (clean.isNotEmpty()) merged[clean] = existing
        }
        var addedCount = 0
        for (item in newItems) {
            val clean = item.barcode.trim()
            if (clean.isNotEmpty()) {
                if (!merged.containsKey(clean)) addedCount++
                merged[clean] = item
            }
        }
        val finalItems = merged.values.toList()
        beamTrayStateFlow.value = current.copy(
            items = finalItems,
            statusMessage = null
        )
        ScanSoundPlayer.triggerSelectionHaptic()
        val msg = if (addedCount > 0) {
            "Added $addedCount item(s) to Beam Tray (${finalItems.size} queued)"
        } else {
            "Items already in Beam Tray (${finalItems.size} queued)"
        }
        showTemporaryBeamFeedback(
            message = msg,
            durationMs = 2600L,
            matchSubstring = "Beam Tray"
        )
    }

    fun removeItemFromBeamTray(barcode: String) {
        val clean = barcode.trim()
        if (clean.isEmpty()) return
        val current = beamTrayStateFlow.value
        val updated = current.items.filterNot { it.barcode.trim() == clean }
        // Remove any pending ACK entries for this barcode
        val keysToRemove = pendingTrayDeliveryBarcodes.entries
            .filter { it.value == clean }
            .map { it.key }
        keysToRemove.forEach { pendingTrayDeliveryBarcodes.remove(it) }
        beamTrayStateFlow.value = current.copy(
            items = updated,
            isTransmitting = pendingTrayDeliveryBarcodes.isNotEmpty(),
            statusMessage = if (updated.isEmpty()) null else current.statusMessage
        )
        ScanSoundPlayer.playItemDeleted()
    }

    fun clearBeamTray() {
        activeTrayTimeoutJob?.cancel()
        activeTrayTimeoutJob = null
        pendingTrayDeliveryBarcodes.clear()
        onTrayBatchDeliveredCloseModal = null
        beamTrayStateFlow.value = BeamTrayState()
        ScanSoundPlayer.playItemDeleted()
    }

    fun beamTrayNow(
        targetEndpointIds: Set<String>?,
        restrictSavingAndScreenshots: Boolean = false,
        onAllConfirmedCloseModal: () -> Unit
    ) {
        onUserActivity()
        val current = beamTrayStateFlow.value
        val itemsToSend = current.items
        if (itemsToSend.isEmpty()) return

        val connected = nearbyMeshManager.connectedPeers.value
        val targets = if (targetEndpointIds.isNullOrEmpty()) {
            connected.keys.toList()
        } else {
            targetEndpointIds.filter { connected.containsKey(it) }
        }

        if (targets.isEmpty()) {
            ScanSoundPlayer.playActionError()
            beamTrayStateFlow.value = current.copy(
                isTransmitting = false,
                statusMessage = "No connected registers available. Connect a register first."
            )
            return
        }

        activeTrayTimeoutJob?.cancel()
        pendingTrayDeliveryBarcodes.clear()
        onTrayBatchDeliveredCloseModal = onAllConfirmedCloseModal

        val payloadsToSend = itemsToSend.map { item ->
            val cleanCode = item.barcode.trim()
            val payloadId = "tray_${System.currentTimeMillis()}_${UUID.randomUUID()}"
            for (epId in targets) {
                pendingTrayDeliveryBarcodes["$epId|$payloadId"] = cleanCode
            }
            SharedBarcodePayload(
                barcode = cleanCode,
                name = item.name,
                price = item.price,
                notes = item.notes,
                categoryName = item.category,
                senderDeviceName = customDeviceNameFlow.value,
                payloadId = payloadId,
                restrictSavingAndScreenshots = restrictSavingAndScreenshots
            )
        }

        val totalExpected = pendingTrayDeliveryBarcodes.size
        beamTrayStateFlow.value = current.copy(
            isTransmitting = true,
            confirmedDeliveriesCount = 0,
            totalExpectedDeliveriesCount = totalExpected,
            statusMessage = "Beaming ${itemsToSend.size} item(s) — awaiting receiver confirmation (0/$totalExpected)…"
        )

        scope.launch {
            for (payload in payloadsToSend) {
                if (targets.size == 1) {
                    nearbyMeshManager.sendBarcodePayload(targets.first(), payload)
                } else {
                    nearbyMeshManager.sendBarcodePayloadToTargets(targets, payload)
                }
                delay(35L)
            }
        }

        activeTrayTimeoutJob = scope.launch {
            delay(14_000L)
            if (pendingTrayDeliveryBarcodes.isNotEmpty()) {
                val unconfirmedBarcodes = pendingTrayDeliveryBarcodes.values.toSet()
                val currentTray = beamTrayStateFlow.value
                val remainingItems = currentTray.items.filter { it.barcode.trim() in unconfirmedBarcodes }
                pendingTrayDeliveryBarcodes.clear()
                ScanSoundPlayer.playActionError()
                beamTrayStateFlow.value = currentTray.copy(
                    items = remainingItems.ifEmpty { currentTray.items },
                    isTransmitting = false,
                    statusMessage = "Delivery confirmation timed out or interrupted. Unconfirmed items kept in tray."
                )
            }
        }
    }

    internal fun handleIncomingTrayDeliveryAck(endpointId: String, payloadId: String, peerName: String) {
        if (payloadId.isBlank() || pendingTrayDeliveryBarcodes.isEmpty()) return
        val key = "$endpointId|$payloadId"
        val confirmedBarcode = pendingTrayDeliveryBarcodes.remove(key) ?: return

        val current = beamTrayStateFlow.value
        val remainingKeysCount = pendingTrayDeliveryBarcodes.size
        val totalExpected = current.totalExpectedDeliveriesCount.coerceAtLeast(1)
        val confirmedCount = (totalExpected - remainingKeysCount).coerceIn(0, totalExpected)

        // If this barcode has no remaining unconfirmed target endpoints, remove it from the tray
        val stillPendingForBarcode = pendingTrayDeliveryBarcodes.values.any { it == confirmedBarcode }
        val updatedItems = if (!stillPendingForBarcode) {
            current.items.filterNot { it.barcode.trim() == confirmedBarcode }
        } else {
            current.items
        }

        if (remainingKeysCount == 0) {
            activeTrayTimeoutJob?.cancel()
            activeTrayTimeoutJob = null
            beamTrayStateFlow.value = BeamTrayState()
            ScanSoundPlayer.playBatchSyncComplete()
            showTemporaryBeamFeedback(
                message = "Beam Tray delivered & confirmed by $peerName!",
                durationMs = 3200L,
                matchPrefix = "Beam Tray delivered"
            )
            val closeCallback = onTrayBatchDeliveredCloseModal
            onTrayBatchDeliveredCloseModal = null
            closeCallback?.invoke()
        } else {
            beamTrayStateFlow.value = current.copy(
                items = updatedItems,
                isTransmitting = true,
                confirmedDeliveriesCount = confirmedCount,
                statusMessage = "Confirming delivery ($confirmedCount/$totalExpected) with $peerName…"
            )
        }
    }
}
