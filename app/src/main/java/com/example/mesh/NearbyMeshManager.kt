package com.example.mesh

import android.content.Context
import android.os.Build
import android.os.ParcelFileDescriptor
import com.example.util.AppLog
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.AdvertisingOptions
import com.google.android.gms.nearby.connection.ConnectionInfo
import com.google.android.gms.nearby.connection.ConnectionLifecycleCallback
import com.google.android.gms.nearby.connection.ConnectionOptions
import com.google.android.gms.nearby.connection.ConnectionResolution
import com.google.android.gms.nearby.connection.ConnectionType
import com.google.android.gms.nearby.connection.ConnectionsStatusCodes
import com.google.android.gms.nearby.connection.DiscoveredEndpointInfo
import com.google.android.gms.nearby.connection.DiscoveryOptions
import com.google.android.gms.nearby.connection.EndpointDiscoveryCallback
import com.google.android.gms.nearby.connection.Payload
import com.google.android.gms.nearby.connection.PayloadCallback
import com.google.android.gms.nearby.connection.PayloadTransferUpdate
import com.google.android.gms.nearby.connection.Strategy
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random
import com.example.util.BeamNotificationHelper
import com.example.util.NearbyPermissionsHelper
import com.example.util.ScanSoundPlayer
import com.google.android.gms.common.api.ApiException
import kotlinx.coroutines.Job
import org.json.JSONArray
import com.example.data.BarcodeItem
import com.example.data.CategoryEntity
import com.example.util.PasswordSecurityUtil
import com.example.util.VisualFeatureExtractor


class NearbyMeshManager(context: Context) {

    private val appContext: Context = context.applicationContext.also {
        VisualFeatureExtractor.initialize(it)
    }
    private val prefs = appContext.getSharedPreferences("pos_prefs", Context.MODE_PRIVATE)
    private val meshRoomStore = MeshRoomStore(appContext)

    companion object {
        private const val TAG = "NearbyMeshManager"
        private const val ACK_PAYLOAD_PREFIX = "ACK_SUCCESS"
        private const val HEARTBEAT_PING_PREFIX = "HEARTBEAT_PING:"
        private const val HEARTBEAT_PONG_PREFIX = "HEARTBEAT_PONG:"
        const val MESH_AUTH_PREFIX = "MESH_AUTH_V1:"
        const val MESH_BANNED_PREFIX = "MESH_BANNED_V1:"
        const val ADMIN_BAN_SYNC_PREFIX = "ADMIN_BAN_SYNC_V1:"
        const val STORE_CODE_ROTATE_PREFIX = "STORE_CODE_ROTATE_V1:"
        const val HUB_RELAY_MAINT_PREFIX = "HUB_RELAY_MAINT_V1:"
        const val HUB_RELAY_MAINT_ACK_PREFIX = "HUB_RELAY_MAINT_ACK_V1:"
        const val MIN_DEVICE_NAME_LENGTH = 3
        const val MAX_DEVICE_NAME_LENGTH = 12
        const val SYNC_PAYLOAD_PREFIX = "POS_CATALOG_SYNC_V1:"
        const val STATS_SYNC_PAYLOAD_PREFIX = "POS_STATS_SYNC_V1:"
        const val MAINTENANCE_COMMAND_PREFIX = "POS_ADMIN_MAINT_V1:"
        const val MAINTENANCE_ACK_PREFIX = "POS_ADMIN_MAINT_ACK_V1:"
        const val MAINTENANCE_SYNC_STATUS_PREFIX = "POS_ADMIN_MAINT_SYNC_V1:"
        const val HUB_ROSTER_PREFIX = "HUB_ROSTER_V1:"
        const val HUB_RELAY_BEAM_PREFIX = "HUB_RELAY_BEAM_V1:"
        const val HUB_RELAY_ACK_PREFIX = "HUB_RELAY_ACK_V1:"
        const val HUB_YIELD_TO_ADMIN_PREFIX = "HUB_YIELD_TO_ADMIN_V1:"
        const val RELAY_ENDPOINT_PREFIX = "relay:"
        const val ENDPOINT_TOKEN_DELIMITER = "::"
        const val MAX_RECEIVED_BEAM_HISTORY = 15
        private const val STATUS_BLUETOOTH_ERROR_CODE = 8007
        private const val MAX_MAINTENANCE_TS_ENTRIES = 1000
        private const val MAX_SAFE_SYNC_PAYLOAD_BYTES = 26_000
        private const val SYNC_CONTROL_BYTES_THRESHOLD = 18_000
        internal const val FILE_KIND_CONTROL = "CONTROL"
        internal const val FILE_KIND_BUNDLE = "BUNDLE"
        private const val MAX_RECONNECT_RETRIES = 6
        private const val BASE_RECONNECT_DELAY_MS = 1000L
        private const val MAX_RECONNECT_DELAY_MS = 5000L
        private const val ACK_TIMEOUT_MS = 1400L
        private const val MAX_ACK_RETRIES = 2
        private const val MAX_SYNC_PAYLOAD_RETRIES = 2
        private const val HANDSHAKE_WATCHDOG_TIMEOUT_MS = 12_000L
        private const val SOCKET_STABILIZATION_DELAY_MS = 150L
        private const val RESPONDER_HEALTH_SWEEP_FALLBACK_MS = 4500L
        private const val PEER_ADMIN_HUNT_GRACE_MS = 2500L
        private const val PEER_SPOKE_YIELD_GRACE_MS = 1200L
        private const val MESH_HEALTH_MONITOR_INTERVAL_MS = 3000L
        private const val MESH_HEALTH_MONITOR_BACKGROUND_INTERVAL_MS = 8000L
        private const val HEARTBEAT_MAX_MISSED_PINGS = 2
        private const val HEARTBEAT_DEAD_LINK_TIMEOUT_MS = 10000L
        private const val HEARTBEAT_BACKGROUND_MAX_MISSED_PINGS = 3
        private const val HEARTBEAT_BACKGROUND_DEAD_LINK_TIMEOUT_MS = 24_000L
        private const val HEARTBEAT_BULK_MAX_MISSED_PINGS = 5
        private const val HEARTBEAT_BULK_DEAD_LINK_TIMEOUT_MS = 25000L
        private const val FILE_TRANSFER_STALL_TIMEOUT_MS = 20_000L
        private const val STAGED_CONFIRM_TIMEOUT_MS = 15_000L
        private const val DISCOVERY_STALE_REFRESH_MS = 5000L
        private const val MAX_DIAGNOSTIC_LOG_ENTRIES = 200

        internal data class StarRadioTarget(
            val shouldAdvertise: Boolean,
            val shouldDiscover: Boolean
        )

        internal fun computeStarRadioTarget(
            role: LocalStarRole,
            directPeersCount: Int,
            isAppForeground: Boolean,
            isBulkTransferActive: Boolean = false
        ): StarRadioTarget {
            val allowDiscovery = isAppForeground && !isBulkTransferActive
            return when (role) {
                LocalStarRole.IDLE -> StarRadioTarget(shouldAdvertise = false, shouldDiscover = false)
                LocalStarRole.CONNECTED_SPOKE -> StarRadioTarget(shouldAdvertise = false, shouldDiscover = false)
                LocalStarRole.SPOKE_HUNTING_ADMIN -> StarRadioTarget(
                    shouldAdvertise = false,
                    shouldDiscover = allowDiscovery
                )
                LocalStarRole.PEER_DUAL_ELECTION -> StarRadioTarget(
                    shouldAdvertise = true,
                    shouldDiscover = allowDiscovery
                )
                LocalStarRole.ADMIN_HUB -> StarRadioTarget(
                    shouldAdvertise = true,
                    shouldDiscover = directPeersCount == 0 && allowDiscovery
                )
                LocalStarRole.TEMP_PEER_HUB -> StarRadioTarget(
                    shouldAdvertise = true,
                    shouldDiscover = directPeersCount == 0 && allowDiscovery
                )
            }
        }

        fun isRelayedEndpoint(endpointId: String): Boolean =
            endpointId.startsWith(RELAY_ENDPOINT_PREFIX)

        fun formatTransferBytes(bytes: Long): String {
            return when {
                bytes >= 1024L * 1024L -> String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
                bytes >= 1024L -> String.format(java.util.Locale.US, "%.0f KB", bytes / 1024.0)
                else -> "$bytes B"
            }
        }

        @Volatile
        private var INSTANCE: NearbyMeshManager? = null

        fun getInstance(context: Context): NearbyMeshManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NearbyMeshManager(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun validateDeviceName(raw: String): String? {
            val trimmed = raw.trim()
            return if (trimmed.length in MIN_DEVICE_NAME_LENGTH..MAX_DEVICE_NAME_LENGTH) trimmed else null
        }

        fun sanitizeDeviceName(raw: String, fallbackToken: String = ""): String {
            val trimmed = raw.trim()
            if (trimmed.length in MIN_DEVICE_NAME_LENGTH..MAX_DEVICE_NAME_LENGTH) return trimmed
            if (trimmed.length > MAX_DEVICE_NAME_LENGTH) return trimmed.take(MAX_DEVICE_NAME_LENGTH).trim().ifBlank { getDefaultDeviceName(fallbackToken) }
            return getDefaultDeviceName(fallbackToken)
        }

        fun getDefaultDeviceName(fallbackToken: String = ""): String {
            val suffix = fallbackToken.trim().uppercase().take(4)
            return if (suffix.length == 4) "Reg-$suffix" else "Register"
        }

        /**
         * Parses an advertised or initiating Nearby endpoint string formatted as
         * `"<DisplayName>::<NodeToken>"` or `"<DisplayName>::<NodeToken>|A|P"`
         * into `(cleanDisplayName, peerNodeToken)` with optional role suffix stripped.
         */
        fun parsePeerEndpointIdentity(rawEndpointName: String): Pair<String, String?> {
            val trimmed = rawEndpointName.trim()
            if (trimmed.contains(ENDPOINT_TOKEN_DELIMITER)) {
                val cleanName = trimmed.substringBeforeLast(ENDPOINT_TOKEN_DELIMITER).trim().ifBlank { "Register" }
                val rawTokenPart = trimmed.substringAfterLast(ENDPOINT_TOKEN_DELIMITER).trim()
                val token = rawTokenPart.substringBefore("|").trim().takeIf { it.isNotEmpty() }
                return cleanName to token
            }
            return trimmed.ifBlank { "Register" } to null
        }

        /**
         * Parses the Smart P2P_STAR role suffix (`|A` = Admin Hub, `|P` = Peer, absent = LEGACY).
         */
        fun parsePeerEndpointRole(rawEndpointName: String): PeerNodeRole {
            val trimmed = rawEndpointName.trim()
            if (!trimmed.contains(ENDPOINT_TOKEN_DELIMITER)) return PeerNodeRole.LEGACY
            val rawTokenPart = trimmed.substringAfterLast(ENDPOINT_TOKEN_DELIMITER).trim()
            if (!rawTokenPart.contains("|")) return PeerNodeRole.LEGACY
            return when (rawTokenPart.substringAfterLast("|").trim().uppercase()) {
                "A" -> PeerNodeRole.ADMIN
                "P" -> PeerNodeRole.PEER
                else -> PeerNodeRole.LEGACY
            }
        }

        /**
         * Smart P2P_STAR role election:
         * - Admin always serves as Hub over non-admin Peers.
         * - Same-role pairs (Peer↔Peer or Admin↔Admin) elect the higher token deterministically as Hub.
         */
        fun shouldBecomeStarHub(
            localIsAdmin: Boolean,
            localNodeToken: String,
            remoteRole: PeerNodeRole,
            remoteToken: String?
        ): Boolean {
            if (localIsAdmin && remoteRole != PeerNodeRole.ADMIN) return true
            if (!localIsAdmin && remoteRole == PeerNodeRole.ADMIN) return false
            val cleanLocal = localNodeToken.trim().lowercase()
            val cleanRemote = remoteToken?.trim()?.lowercase().orEmpty()
            if (cleanRemote.isEmpty()) return localIsAdmin
            if (cleanLocal == cleanRemote) return localIsAdmin
            return cleanLocal > cleanRemote
        }

        internal fun shouldInitiateStarConnection(
            localRole: LocalStarRole,
            localIsAdmin: Boolean,
            localNodeToken: String,
            remoteRole: PeerNodeRole,
            remoteToken: String?,
            activeDirectPeersCount: Int
        ): Boolean {
            if (localRole == LocalStarRole.IDLE) return false
            if (localRole == LocalStarRole.CONNECTED_SPOKE && activeDirectPeersCount > 0) return false
            if ((localRole == LocalStarRole.ADMIN_HUB || localRole == LocalStarRole.TEMP_PEER_HUB) &&
                activeDirectPeersCount > 0
            ) {
                return false
            }
            return !shouldBecomeStarHub(
                localIsAdmin = localIsAdmin,
                localNodeToken = localNodeToken,
                remoteRole = remoteRole,
                remoteToken = remoteToken
            )
        }

        /**
         * Determines whether a discovered or initiating endpoint represents this device itself.
         */
        fun isSelfEndpointIdentity(
            localDisplayName: String,
            localNodeToken: String,
            rawEndpointName: String
        ): Boolean {
            val (cleanName, peerToken) = parsePeerEndpointIdentity(rawEndpointName)
            if (peerToken != null && localNodeToken.isNotBlank()) {
                return peerToken.equals(localNodeToken.trim(), ignoreCase = true)
            }
            return cleanName.equals(localDisplayName.trim(), ignoreCase = true)
        }

        /**
         * Symmetrical deterministic tie-breaker ensuring that between any two registers,
         * exactly one evaluates to true (primary initiator) and the other evaluates to false (pure listener).
         */
        fun isDeterministicPrimaryInitiator(
            localDisplayName: String,
            localNodeToken: String,
            remoteEndpointId: String,
            rawRemoteEndpointName: String,
            cachedRemoteToken: String? = null
        ): Boolean {
            val (cleanRemoteName, parsedToken) = parsePeerEndpointIdentity(rawRemoteEndpointName)
            val peerToken = (cachedRemoteToken ?: parsedToken)?.trim()
            val cleanLocalToken = localNodeToken.trim()
            if (!peerToken.isNullOrEmpty() && cleanLocalToken.isNotEmpty() &&
                !peerToken.equals(cleanLocalToken, ignoreCase = true)
            ) {
                return cleanLocalToken.lowercase() > peerToken.lowercase()
            }
            val cleanLocalName = localDisplayName.trim()
            val nameCmp = cleanLocalName.compareTo(cleanRemoteName, ignoreCase = true)
            if (nameCmp != 0) {
                return nameCmp > 0
            }
            val exactCmp = cleanLocalName.compareTo(cleanRemoteName)
            if (exactCmp != 0) {
                return exactCmp > 0
            }
            return cleanLocalToken > remoteEndpointId
        }

        /**
         * Computes barcodes present in [senderBarcodes] that are missing from [receiverBarcodes]
         * by comparing strictly on trimmed barcode number (ignoring item names).
         */
        fun computeMissingBarcodes(
            senderBarcodes: Collection<String>,
            receiverBarcodes: Collection<String>
        ): List<String> {
            val receiverSet = receiverBarcodes
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toHashSet()
            val missing = LinkedHashSet<String>()
            for (rawCode in senderBarcodes) {
                val trimmed = rawCode.trim()
                if (trimmed.isNotEmpty() && !receiverSet.contains(trimmed)) {
                    missing.add(trimmed)
                }
            }
            return missing.toList()
        }

        fun formatNearbyStatusCode(statusCode: Int): String {
            return when (statusCode) {
                ConnectionsStatusCodes.STATUS_OK -> "STATUS_OK"
                ConnectionsStatusCodes.STATUS_ERROR -> "STATUS_ERROR"
                ConnectionsStatusCodes.STATUS_OUT_OF_ORDER_API_CALL -> "STATUS_OUT_OF_ORDER_API_CALL"
                ConnectionsStatusCodes.STATUS_ALREADY_HAVE_ACTIVE_STRATEGY -> "STATUS_ALREADY_HAVE_ACTIVE_STRATEGY"
                ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING -> "STATUS_ALREADY_ADVERTISING"
                ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING -> "STATUS_ALREADY_DISCOVERING"
                ConnectionsStatusCodes.STATUS_ALREADY_CONNECTED_TO_ENDPOINT -> "STATUS_ALREADY_CONNECTED_TO_ENDPOINT"
                ConnectionsStatusCodes.STATUS_NOT_CONNECTED_TO_ENDPOINT -> "STATUS_NOT_CONNECTED_TO_ENDPOINT"
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED -> "STATUS_CONNECTION_REJECTED"
                STATUS_BLUETOOTH_ERROR_CODE -> "STATUS_BLUETOOTH_ERROR"
                ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR -> "STATUS_ENDPOINT_IO_ERROR"
                ConnectionsStatusCodes.STATUS_ENDPOINT_UNKNOWN -> "STATUS_ENDPOINT_UNKNOWN"
                else -> try {
                    ConnectionsStatusCodes.getStatusCodeString(statusCode)
                } catch (_: Throwable) {
                    "STATUS_$statusCode"
                }
            }
        }
    }

    private data class PendingAckDelivery(
        val endpointId: String,
        val payload: SharedBarcodePayload,
        val attempt: Int,
        val sentAtMs: Long = System.currentTimeMillis(),
        val onResult: (Boolean) -> Unit = {}
    )

    private data class PendingSyncPayloadTransfer(
        val payloadId: Long,
        val endpointId: String,
        val json: JSONObject,
        val attempt: Int,
        val onSendFailure: (() -> Unit)? = null
    )

    private val coroutineScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    var onIncomingStatsSyncPayload: ((endpointId: String, payloadStr: String) -> Unit)? = null
    var onPeerConnectedListener: ((endpointId: String, peerPersistentId: String) -> Unit)? = null
    var onPeerDisconnectedListener: ((endpointId: String) -> Unit)? = null
    var onMeshStoppedListener: (() -> Unit)? = null
    var onMaintenanceActiveForPeer: ((endpointId: String) -> Unit)? = null
    var awaitPeerStatsSyncFinished: (suspend (endpointId: String, timeoutMs: Long) -> Boolean)? = null
    var onExecuteMaintenanceCommand: (suspend (AdminMaintenanceCommand) -> Boolean)? = null
    var onIncomingSyncError: ((String) -> Unit)? = null

    val localOriginDeviceId: String = prefs.getString("pos_local_device_id", null) ?: run {
        val id = UUID.randomUUID().toString()
        prefs.edit().putString("pos_local_device_id", id).apply()
        id
    }

    fun registerEndpointOriginDeviceId(endpointId: String, originDeviceId: String) {
        val cleanEndpoint = endpointId.trim()
        val cleanOrigin = originDeviceId.trim()
        if (cleanEndpoint.isNotEmpty() &&
            cleanOrigin.isNotEmpty() &&
            !cleanOrigin.equals(cleanEndpoint, ignoreCase = true)
        ) {
            endpointOriginDeviceIds[cleanEndpoint] = cleanOrigin
        }
    }

    fun getEndpointOriginDeviceId(endpointId: String): String? {
        val cleanEndpoint = endpointId.trim()
        val origin = endpointOriginDeviceIds[cleanEndpoint]?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals(cleanEndpoint, ignoreCase = true)
        }
        return origin
    }

    fun getPersistentPeerId(endpointId: String): String {
        val originId = getEndpointOriginDeviceId(endpointId)
        if (originId != null) return originId
        val token = endpointNodeTokens[endpointId]?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals(endpointId, ignoreCase = true)
        }
        if (token != null) return token
        val rawName = _connectedPeers.value[endpointId]
            ?: endpointNamesCache[endpointId]
            ?: discoveredEndpoints[endpointId]
            ?: ""
        val (cleanName, parsedToken) = parsePeerEndpointIdentity(rawName)
        return parsedToken?.takeIf {
            it.isNotEmpty() && !it.equals(endpointId, ignoreCase = true)
        } ?: cleanName.takeIf {
            it.isNotBlank() && !it.equals(endpointId, ignoreCase = true)
        }.orEmpty()
    }

    fun sendStatsSyncMessage(endpointId: String, jsonPayload: String) {
        coroutineScope.launch {
            val remainingStabilizationMs = getRemainingSocketStabilizationMs(endpointId)
            if (remainingStabilizationMs > 0L) {
                delay(remainingStabilizationMs)
            }
            if (!_isMeshActive.value && !_connectedPeers.value.containsKey(endpointId)) return@launch
            try {
                val wireBytes = "$STATS_SYNC_PAYLOAD_PREFIX$jsonPayload".toByteArray(Charsets.UTF_8)
                getConnectionsClientSafely()?.sendPayload(endpointId, Payload.fromBytes(wireBytes))
            } catch (e: Exception) {
                AppLog.e(TAG, "Failed to send stats sync payload to $endpointId", e)
            }
        }
    }

    // Stable tie-breaker token per session for deterministic P2P_CLUSTER initiator negotiation
    private val localNodeSessionToken: String = prefs.getString("mesh_node_token", null) ?: run {
        val generated = UUID.randomUUID().toString().take(8)
        prefs.edit().putString("mesh_node_token", generated).apply()
        generated
    }

    private val diagnosticListeners = ConcurrentHashMap.newKeySet<DiagnosticLogListener>()
    @Volatile
    private var primaryDiagnosticListener: DiagnosticLogListener? = null

    private val _diagnosticLogs = MutableStateFlow<List<MeshDiagnosticLogEntry>>(emptyList())
    val diagnosticLogs: StateFlow<List<MeshDiagnosticLogEntry>> = _diagnosticLogs.asStateFlow()

    private val _diagnosticLogEvents = MutableSharedFlow<MeshDiagnosticLogEntry>(extraBufferCapacity = 64)
    val diagnosticLogEvents: SharedFlow<MeshDiagnosticLogEntry> = _diagnosticLogEvents.asSharedFlow()

    private val _endpointStates = MutableStateFlow<Map<String, EndpointHandshakeState>>(emptyMap())
    val endpointStates: StateFlow<Map<String, EndpointHandshakeState>> = _endpointStates.asStateFlow()

    fun addDiagnosticLogListener(listener: DiagnosticLogListener) {
        diagnosticListeners.add(listener)
    }

    fun removeDiagnosticLogListener(listener: DiagnosticLogListener) {
        diagnosticListeners.remove(listener)
    }

    fun setDiagnosticLogListener(listener: DiagnosticLogListener?) {
        primaryDiagnosticListener = listener
    }

    fun clearDiagnosticLogs() {
        _diagnosticLogs.value = emptyList()
    }

    private fun updateEndpointHandshakeState(endpointId: String, state: EndpointHandshakeState) {
        val updated = _endpointStates.value.toMutableMap()
        updated[endpointId] = state
        _endpointStates.value = updated
    }

    private fun emitDiagnosticLog(
        level: DiagnosticLogLevel,
        phase: MeshHandshakePhase,
        message: String,
        endpointId: String? = null,
        peerName: String? = null,
        statusCode: Int? = null,
        handshakeState: EndpointHandshakeState? = null,
        elapsedMs: Long? = null,
        throwable: Throwable? = null
    ) {
        if (endpointId != null && handshakeState != null) {
            updateEndpointHandshakeState(endpointId, handshakeState)
        }
        val resolvedPeerName = peerName
            ?: (endpointId?.let { endpointNamesCache[it] ?: _connectedPeers.value[it] })
        val resolvedStatusName = statusCode?.let { formatNearbyStatusCode(it) }
        val entry = MeshDiagnosticLogEntry(
            level = level,
            phase = phase,
            endpointId = endpointId,
            peerName = resolvedPeerName,
            statusCode = statusCode,
            statusName = resolvedStatusName,
            handshakeState = handshakeState ?: (endpointId?.let { _endpointStates.value[it] }),
            elapsedMs = elapsedMs,
            message = message
        )

        val formattedLine = entry.formatSummaryLine()
        when (level) {
            DiagnosticLogLevel.INFO -> AppLog.d(TAG, formattedLine)
            DiagnosticLogLevel.WARN -> if (throwable != null) AppLog.w(TAG, formattedLine, throwable) else AppLog.w(TAG, formattedLine)
            DiagnosticLogLevel.ERROR -> if (throwable != null) AppLog.e(TAG, formattedLine, throwable) else AppLog.e(TAG, formattedLine)
        }

        synchronized(this) {
            val updated = (listOf(entry) + _diagnosticLogs.value).take(MAX_DIAGNOSTIC_LOG_ENTRIES)
            _diagnosticLogs.value = updated
        }
        _diagnosticLogEvents.tryEmit(entry)

        try {
            primaryDiagnosticListener?.onDiagnosticLog(entry)
            diagnosticListeners.forEach { listener ->
                listener.onDiagnosticLog(entry)
            }
        } catch (t: Throwable) {
            AppLog.e(TAG, "Exception notifying DiagnosticLogListener", t)
        }
    }

    private fun isVirtualOrEmulatorDevice(): Boolean {
        return try {
            val abis = Build.SUPPORTED_ABIS?.joinToString(",")?.lowercase() ?: ""
            val fingerprint = (Build.FINGERPRINT ?: "").lowercase()
            val model = (Build.MODEL ?: "").lowercase()
            val manufacturer = (Build.MANUFACTURER ?: "").lowercase()
            val brand = (Build.BRAND ?: "").lowercase()
            val device = (Build.DEVICE ?: "").lowercase()
            val product = (Build.PRODUCT ?: "").lowercase()
            val hardware = (Build.HARDWARE ?: "").lowercase()
            val board = (Build.BOARD ?: "").lowercase()

            abis.contains("x86") ||
                fingerprint.startsWith("generic") ||
                fingerprint.startsWith("unknown") ||
                fingerprint.contains("emulator") ||
                fingerprint.contains("sdk_gphone") ||
                fingerprint.contains("cuttlefish") ||
                fingerprint.contains("aosp_cf") ||
                model.contains("google_sdk") ||
                model.contains("emulator") ||
                model.contains("android sdk built for") ||
                model.contains("sdk_gphone") ||
                model.contains("cuttlefish") ||
                manufacturer.contains("genymotion") ||
                (brand.startsWith("generic") && device.startsWith("generic")) ||
                device.contains("vsoc") ||
                device.contains("emulator") ||
                device.contains("generic") ||
                product.contains("sdk") ||
                product.contains("emulator") ||
                product.contains("simulator") ||
                product.contains("cuttlefish") ||
                product.contains("cf_") ||
                product.contains("aosp_cf") ||
                hardware.contains("goldfish") ||
                hardware.contains("ranchu") ||
                hardware.contains("cutf") ||
                hardware.contains("vsoc") ||
                board.contains("cutf") ||
                board.contains("goldfish")
        } catch (_: Throwable) {
            true
        }
    }

    private fun hasPhysicalNearbyRadio(): Boolean {
        if (isVirtualOrEmulatorDevice()) return false
        return try {
            val btManager = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            val adapter = btManager?.adapter ?: return false
            adapter.isEnabled && adapter.bluetoothLeAdvertiser != null
        } catch (_: Throwable) {
            false
        }
    }

    private fun getConnectionsClientSafely(): com.google.android.gms.nearby.connection.ConnectionsClient? {
        if (!hasPhysicalNearbyRadio()) return null
        return try {
            Nearby.getConnectionsClient(appContext)
        } catch (t: Throwable) {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.ERROR,
                phase = MeshHandshakePhase.MESH_LIFECYCLE,
                message = "Failed to obtain Nearby ConnectionsClient: ${t.message}",
                throwable = t
            )
            null
        }
    }

    private val _isMeshActive = MutableStateFlow(false)
    val isMeshActive: StateFlow<Boolean> = _isMeshActive.asStateFlow()

    private val _isAdvertising = MutableStateFlow(false)
    val isAdvertising: StateFlow<Boolean> = _isAdvertising.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _currentDeviceName = MutableStateFlow(getDefaultDeviceName())
    val currentDeviceName: StateFlow<String> = _currentDeviceName.asStateFlow()

    // Map of active connected endpointId -> displayName
    private val _connectedPeers = MutableStateFlow<Map<String, String>>(emptyMap())
    val connectedPeers: StateFlow<Map<String, String>> = _connectedPeers.asStateFlow()

    // Persistent received beam history & chronological (by sent order) incoming popup queue
    private val _receivedBeamHistory = MutableStateFlow(loadReceivedBeamHistoryFromPrefs())
    val receivedBeamHistory: StateFlow<List<SharedBarcodePayload>> = _receivedBeamHistory.asStateFlow()

    private val _pendingIncomingQueue = MutableStateFlow(loadPendingIncomingQueueFromPrefs())
    val pendingIncomingQueue: StateFlow<List<SharedBarcodePayload>> = _pendingIncomingQueue.asStateFlow()

    private val _roomConfig = MutableStateFlow(meshRoomStore.loadConfig())
    val roomConfig: StateFlow<MeshRoomConfig> = _roomConfig.asStateFlow()

    // Admin Mode is strictly derived from holding a valid Managed Store Admin keypair
    private val _isLocalAdminMode = MutableStateFlow(_roomConfig.value.isStoreAdmin)
    val isLocalAdminMode: StateFlow<Boolean> = _isLocalAdminMode.asStateFlow()

    private val _knownMeshPeers = MutableStateFlow(loadKnownMeshPeersFromPrefs())
    val knownMeshPeers: StateFlow<List<KnownMeshPeer>> = _knownMeshPeers.asStateFlow()

    private val _newRegisterJoinedEvents = MutableSharedFlow<NewRegisterJoinedEvent>(extraBufferCapacity = 16)
    val newRegisterJoinedEvents: SharedFlow<NewRegisterJoinedEvent> = _newRegisterJoinedEvents.asSharedFlow()

    private val _meshBannerEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val meshBannerEvents: SharedFlow<String> = _meshBannerEvents.asSharedFlow()

    private val authenticatedEndpoints = ConcurrentHashMap<String, Boolean>()
    private val verifiedAdminEndpoints = ConcurrentHashMap<String, Boolean>()
    private val localAuthNonces = ConcurrentHashMap<String, String>()
    // Maps "<targetPhysicalEpId>|<commandId>" -> originating spoke Admin physical endpointId
    private val relayedMaintenanceOrigins = ConcurrentHashMap<String, String>()

    init {
        // Clear any legacy activation / dead-man prefs left from older private builds
        if (prefs.contains("initial_app_activated_v1") ||
            prefs.contains("dead_man_killed_locked_v1") ||
            prefs.contains("admin_mode_enabled")
        ) {
            prefs.edit()
                .remove("initial_app_activated_v1")
                .remove("dead_man_killed_locked_v1")
                .remove("dead_man_killed_by_admin_v1")
                .remove("dead_man_killed_at_ms_v1")
                .remove("admin_mode_enabled")
                .apply()
        }
        val initialSanitized = sanitizeDeviceName(_currentDeviceName.value, localNodeSessionToken)
        if (_currentDeviceName.value != initialSanitized) {
            _currentDeviceName.value = initialSanitized
        }
    }

    private fun activeServiceId(): String =
        MeshRoomSecurity.deriveServiceId(_roomConfig.value.roomCode)

    private val _adminMaintenanceCommands = MutableStateFlow<List<AdminMaintenanceCommand>>(loadAdminMaintenanceCommandsFromPrefs())
    val adminMaintenanceCommands: StateFlow<List<AdminMaintenanceCommand>> = _adminMaintenanceCommands.asStateFlow()

    private val _maintenanceSyncBadgeState = MutableStateFlow(MaintenanceSyncBadgeState())
    val maintenanceSyncBadgeState: StateFlow<MaintenanceSyncBadgeState> = _maintenanceSyncBadgeState.asStateFlow()

    private val maintenanceQueueLock = Any()
    private val pendingMaintenancePeerQueue = ArrayDeque<String>()
    @Volatile
    private var activeMaintenancePeerEndpointId: String? = null
    private var maintenanceQueueProcessorJob: Job? = null
    private var maintenanceCompletionResetJob: Job? = null
    private val pendingMaintenanceAckWaiters = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    @Volatile
    private var activeIncomingMaintenanceAdminEndpointId: String? = null
    @Volatile
    private var incomingMaintenanceSessionId: Long = 0L
    @Volatile
    private var incomingMaintenanceTotal: Int = 0
    private val incomingMaintenanceProcessedIds = ConcurrentHashMap.newKeySet<String>()
    private var incomingMaintenanceWatchdogJob: Job? = null

    private val executedMaintenanceResultsCache: LinkedHashMap<String, Boolean> = loadExecutedMaintenanceResultsFromPrefs()
    private val barcodeLastMaintenanceTs: LinkedHashMap<String, Long> = loadBarcodeLastMaintenanceTsFromPrefs()

    private fun loadBarcodeLastMaintenanceTsFromPrefs(): LinkedHashMap<String, Long> {
        val map = LinkedHashMap<String, Long>()
        val raw = prefs.getString("maintenance_barcode_last_ts_v1", null) ?: return map
        return try {
            val obj = JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optLong(k, 0L)
            }
            map
        } catch (_: Exception) {
            map
        }
    }

    private fun recordBarcodeLastMaintenanceTs(barcode: String, timestampMs: Long) {
        val key = barcode.trim().lowercase()
        if (key.isEmpty()) return
        synchronized(barcodeLastMaintenanceTs) {
            val prev = barcodeLastMaintenanceTs[key] ?: 0L
            if (timestampMs >= prev) {
                barcodeLastMaintenanceTs.remove(key)
                barcodeLastMaintenanceTs[key] = timestampMs
                while (barcodeLastMaintenanceTs.size > MAX_MAINTENANCE_TS_ENTRIES) {
                    val eldestKey = barcodeLastMaintenanceTs.keys.firstOrNull() ?: break
                    barcodeLastMaintenanceTs.remove(eldestKey)
                }
                try {
                    val obj = JSONObject()
                    for ((k, v) in barcodeLastMaintenanceTs) {
                        obj.put(k, v)
                    }
                    prefs.edit().putString("maintenance_barcode_last_ts_v1", obj.toString()).apply()
                } catch (e: Exception) {
                    AppLog.e(TAG, "Failed saving maintenance barcode timestamps", e)
                }
            }
        }
    }

    private fun getBarcodeLastMaintenanceTs(barcode: String): Long {
        val key = barcode.trim().lowercase()
        return synchronized(barcodeLastMaintenanceTs) {
            barcodeLastMaintenanceTs[key] ?: 0L
        }
    }

    private fun loadExecutedMaintenanceResultsFromPrefs(): LinkedHashMap<String, Boolean> {
        val map = LinkedHashMap<String, Boolean>()
        val raw = prefs.getString("executed_maintenance_commands_v1", null) ?: return map
        return try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("commandId", "").trim()
                if (id.isNotEmpty()) {
                    map[id] = obj.optBoolean("isFound", false)
                }
            }
            map
        } catch (_: Exception) {
            map
        }
    }

    private fun recordExecutedMaintenanceResult(commandId: String, isFound: Boolean) {
        synchronized(executedMaintenanceResultsCache) {
            executedMaintenanceResultsCache.remove(commandId)
            executedMaintenanceResultsCache[commandId] = isFound
            while (executedMaintenanceResultsCache.size > 200) {
                val eldestKey = executedMaintenanceResultsCache.keys.firstOrNull() ?: break
                executedMaintenanceResultsCache.remove(eldestKey)
            }
            try {
                val arr = JSONArray()
                for ((id, found) in executedMaintenanceResultsCache) {
                    arr.put(
                        JSONObject().apply {
                            put("commandId", id)
                            put("isFound", found)
                        }
                    )
                }
                prefs.edit().putString("executed_maintenance_commands_v1", arr.toString()).apply()
            } catch (e: Exception) {
                AppLog.e(TAG, "Failed saving executed maintenance results", e)
            }
        }
    }

    private fun loadAdminMaintenanceCommandsFromPrefs(): List<AdminMaintenanceCommand> {
        val raw = prefs.getString("admin_item_maintenance_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<AdminMaintenanceCommand>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val cmd = AdminMaintenanceCommand.fromJson(obj) ?: continue
                list.add(cmd)
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAdminMaintenanceCommandsToPrefs(commands: List<AdminMaintenanceCommand>) {
        try {
            val arr = JSONArray()
            commands.forEach { arr.put(it.toJson()) }
            prefs.edit().putString("admin_item_maintenance_v1", arr.toString()).apply()
        } catch (e: Exception) {
            AppLog.e(TAG, "Failed saving admin maintenance commands", e)
        }
    }

    fun queueMaintenanceDelete(targetBarcode: String) {
        val config = _roomConfig.value
        if (!config.isStoreAdmin) return
        val clean = targetBarcode.trim()
        if (clean.isEmpty()) return
        val adminName = _currentDeviceName.value.ifBlank { "Admin" }
        val unsigned = AdminMaintenanceCommand(
            type = MaintenanceCommandType.DELETE,
            targetBarcode = clean,
            senderAdminName = adminName
        )
        val sig = MeshRoomSecurity.signWithAdminKey(config.adminPrivateKeyB64, unsigned.canonicalSigningPayload())
        val command = unsigned.copy(signatureB64 = sig)
        // Auto-replace redundant active calls targeting this same barcode
        val deduplicated = _adminMaintenanceCommands.value.filterNot { existing ->
            existing.targetBarcode.equals(clean, ignoreCase = true) ||
                (existing.type == MaintenanceCommandType.OVERWRITE &&
                    existing.newBarcode.equals(clean, ignoreCase = true))
        }
        val updated = deduplicated + command
        _adminMaintenanceCommands.value = updated
        saveAdminMaintenanceCommandsToPrefs(updated)
        broadcastMaintenanceCommand(command)
    }

    fun queueMaintenanceOverwrite(
        oldBarcode: String,
        newBarcode: String? = null,
        newName: String? = null,
        newCategory: String? = null,
        newPrice: String? = null,
        newNotes: String? = null
    ) {
        val config = _roomConfig.value
        if (!config.isStoreAdmin) return
        val cleanOld = oldBarcode.trim()
        if (cleanOld.isEmpty()) return
        val cleanNewBarcode = newBarcode?.trim()?.takeIf { it.isNotEmpty() && it != cleanOld }
        val cleanNewName = newName?.trim()?.takeIf { it.isNotEmpty() }
        val cleanNewCategory = newCategory?.trim()
        val cleanNewPrice = newPrice?.trim()
        val cleanNewNotes = newNotes?.trim()
        val hasAnyChange = cleanNewBarcode != null ||
            cleanNewName != null ||
            cleanNewCategory != null ||
            cleanNewPrice != null ||
            cleanNewNotes != null
        if (!hasAnyChange) return
        val adminName = _currentDeviceName.value.ifBlank { "Admin" }
        val unsigned = AdminMaintenanceCommand(
            type = MaintenanceCommandType.OVERWRITE,
            targetBarcode = cleanOld,
            newBarcode = cleanNewBarcode,
            newName = cleanNewName,
            newCategory = cleanNewCategory,
            newPrice = cleanNewPrice,
            newNotes = cleanNewNotes,
            senderAdminName = adminName
        )
        val sig = MeshRoomSecurity.signWithAdminKey(config.adminPrivateKeyB64, unsigned.canonicalSigningPayload())
        val command = unsigned.copy(signatureB64 = sig)
        // Auto-replace redundant active calls targeting cleanOld or deleting cleanNewBarcode
        val deduplicated = _adminMaintenanceCommands.value.filterNot { existing ->
            existing.targetBarcode.equals(cleanOld, ignoreCase = true) ||
                (cleanNewBarcode != null &&
                    existing.type == MaintenanceCommandType.DELETE &&
                    existing.targetBarcode.equals(cleanNewBarcode, ignoreCase = true))
        }
        val updated = deduplicated + command
        _adminMaintenanceCommands.value = updated
        saveAdminMaintenanceCommandsToPrefs(updated)
        broadcastMaintenanceCommand(command)
    }

    fun cancelMaintenanceCommand(commandId: String) {
        val updated = _adminMaintenanceCommands.value.filterNot { it.commandId == commandId }
        _adminMaintenanceCommands.value = updated
        saveAdminMaintenanceCommandsToPrefs(updated)
    }

    private fun broadcastMaintenanceCommand(command: AdminMaintenanceCommand) {
        if (!_isLocalAdminMode.value) return
        coroutineScope.launch {
            for (endpointId in _connectedPeers.value.keys) {
                flushPendingMaintenanceCommandsForEndpoint(endpointId)
            }
        }
    }

    private fun getPendingMaintenanceCommandsForEndpoint(endpointId: String): List<AdminMaintenanceCommand> {
        val peerPersistentId = getPersistentPeerId(endpointId)
        return _adminMaintenanceCommands.value
            .sortedBy { it.timestamp }
            .filter { cmd ->
                cmd.acknowledgedPeers.none { it.peerPersistentId.equals(peerPersistentId, ignoreCase = true) }
            }
    }

    private fun dispatchMaintenanceCommandWire(endpointId: String, cmd: AdminMaintenanceCommand) {
        val client = getConnectionsClientSafely() ?: return
        if (isRelayedEndpoint(endpointId)) {
            val stripped = endpointId.removePrefix(RELAY_ENDPOINT_PREFIX)
            val hubEndpointId = stripped.substringBefore(":")
            val targetSpokeId = stripped.substringAfter(":", "")
            if (hubEndpointId.isEmpty() || targetSpokeId.isEmpty() || !directPhysicalPeers.containsKey(hubEndpointId)) {
                return
            }
            val wrapper = JSONObject().apply {
                put("targetEndpointId", targetSpokeId)
                put("originAdminToken", localNodeSessionToken)
                put("commandJson", cmd.toJson())
            }
            val wireStr = "$HUB_RELAY_MAINT_PREFIX$wrapper"
            client.sendPayload(hubEndpointId, Payload.fromBytes(wireStr.toByteArray(Charsets.UTF_8)))
        } else {
            val wireStr = "$MAINTENANCE_COMMAND_PREFIX${cmd.toJson()}"
            client.sendPayload(endpointId, Payload.fromBytes(wireStr.toByteArray(Charsets.UTF_8)))
        }
    }

    private fun sendMaintenanceSyncStatus(
        endpointId: String,
        status: String,
        total: Int = 0,
        sessionId: Long = 0L
    ) {
        if (isRelayedEndpoint(endpointId)) return
        if (!_isMeshActive.value || !_connectedPeers.value.containsKey(endpointId)) return
        try {
            val payloadJson = JSONObject().apply {
                put("status", status)
                if (total > 0) put("total", total)
                if (sessionId != 0L) put("sessionId", sessionId)
            }
            val wireBytes = "$MAINTENANCE_SYNC_STATUS_PREFIX$payloadJson".toByteArray(Charsets.UTF_8)
            getConnectionsClientSafely()?.sendPayload(endpointId, Payload.fromBytes(wireBytes))
        } catch (e: Exception) {
            AppLog.e(TAG, "Failed sending maintenance sync status ($status) to $endpointId", e)
        }
    }

    fun flushPendingMaintenanceCommandsForEndpoint(endpointId: String) {
        if (!_isLocalAdminMode.value) return
        if (verifiedAdminEndpoints[endpointId] == true) return
        if (!_isMeshActive.value || !_connectedPeers.value.containsKey(endpointId)) return
        if (getPendingMaintenanceCommandsForEndpoint(endpointId).isEmpty()) return

        var shouldNotifyQueued = false
        var shouldStartProcessor = false
        synchronized(maintenanceQueueLock) {
            if (activeMaintenancePeerEndpointId == endpointId) {
                // Re-queue at tail if a new command arrived mid-session so it runs right after
                if (!pendingMaintenancePeerQueue.contains(endpointId)) {
                    pendingMaintenancePeerQueue.addLast(endpointId)
                }
            } else if (!pendingMaintenancePeerQueue.contains(endpointId)) {
                pendingMaintenancePeerQueue.addLast(endpointId)
                val busyWithOtherPeer = activeMaintenancePeerEndpointId != null ||
                    (maintenanceQueueProcessorJob?.isActive == true && pendingMaintenancePeerQueue.size > 1)
                if (busyWithOtherPeer) {
                    shouldNotifyQueued = true
                }
            }
            if (maintenanceQueueProcessorJob?.isActive != true) {
                shouldStartProcessor = true
            }
        }

        if (shouldNotifyQueued) {
            sendMaintenanceSyncStatus(endpointId, "QUEUED")
        }
        if (shouldStartProcessor) {
            maintenanceQueueProcessorJob = coroutineScope.launch {
                processMaintenancePeerQueue()
            }
        }
    }

    private suspend fun processMaintenancePeerQueue() {
        while (true) {
            val nextEndpointId = synchronized(maintenanceQueueLock) {
                if (!_isMeshActive.value || !_isLocalAdminMode.value) {
                    pendingMaintenancePeerQueue.clear()
                    activeMaintenancePeerEndpointId = null
                    null
                } else {
                    val popped = pendingMaintenancePeerQueue.removeFirstOrNull()
                    activeMaintenancePeerEndpointId = popped
                    popped
                }
            } ?: break

            // Notify any peers waiting behind this one so they display circling dots
            val queuedSnapshot = synchronized(maintenanceQueueLock) { pendingMaintenancePeerQueue.toList() }
            queuedSnapshot.forEach { queuedEp ->
                if (queuedEp != nextEndpointId && _connectedPeers.value.containsKey(queuedEp)) {
                    sendMaintenanceSyncStatus(queuedEp, "QUEUED")
                }
            }

            if (!_isMeshActive.value || !_isLocalAdminMode.value || !_connectedPeers.value.containsKey(nextEndpointId)) {
                synchronized(maintenanceQueueLock) {
                    if (activeMaintenancePeerEndpointId == nextEndpointId) {
                        activeMaintenancePeerEndpointId = null
                    }
                }
                continue
            }

            val remainingStabilizationMs = getRemainingSocketStabilizationMs(nextEndpointId)
            if (remainingStabilizationMs > 0L) {
                delay(remainingStabilizationMs)
            }
            if (!_isMeshActive.value || !_isLocalAdminMode.value || !_connectedPeers.value.containsKey(nextEndpointId)) {
                synchronized(maintenanceQueueLock) {
                    if (activeMaintenancePeerEndpointId == nextEndpointId) {
                        activeMaintenancePeerEndpointId = null
                    }
                }
                continue
            }

            val commands = getPendingMaintenanceCommandsForEndpoint(nextEndpointId)
            if (commands.isEmpty()) {
                synchronized(maintenanceQueueLock) {
                    if (activeMaintenancePeerEndpointId == nextEndpointId) {
                        activeMaintenancePeerEndpointId = null
                    }
                }
                continue
            }

            val sessionId = System.nanoTime()
            val peerName = _connectedPeers.value[nextEndpointId] ?: endpointNamesCache[nextEndpointId] ?: "Register"
            val total = commands.size
            var ackedCount = 0

            onMaintenanceActiveForPeer?.invoke(nextEndpointId)
            maintenanceCompletionResetJob?.cancel()
            _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                phase = MaintenanceSyncBadgePhase.SYNCING,
                completedCount = 0,
                totalCount = total,
                peerName = peerName,
                sessionId = sessionId
            )

            sendMaintenanceSyncStatus(nextEndpointId, "START", total = total, sessionId = sessionId)
            delay(60L)

            var aborted = false
            for (cmd in commands) {
                if (!_isMeshActive.value || !_isLocalAdminMode.value || !_connectedPeers.value.containsKey(nextEndpointId)) {
                    aborted = true
                    break
                }

                val peerPersistentId = getPersistentPeerId(nextEndpointId)
                val latestCmd = _adminMaintenanceCommands.value.find { it.commandId == cmd.commandId }
                if (latestCmd == null || latestCmd.acknowledgedPeers.any { it.peerPersistentId.equals(peerPersistentId, ignoreCase = true) }) {
                    ackedCount++
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.SYNCING,
                        completedCount = ackedCount.coerceAtMost(total),
                        totalCount = total,
                        peerName = peerName,
                        sessionId = sessionId
                    )
                    continue
                }

                val waiterKey = "$nextEndpointId|${cmd.commandId}"
                var gotAck = false
                for (attempt in 0..1) {
                    if (!_isMeshActive.value || !_isLocalAdminMode.value || !_connectedPeers.value.containsKey(nextEndpointId)) {
                        aborted = true
                        break
                    }
                    val deferred = CompletableDeferred<Boolean>()
                    pendingMaintenanceAckWaiters[waiterKey] = deferred
                    try {
                        dispatchMaintenanceCommandWire(nextEndpointId, cmd)
                    } catch (e: Exception) {
                        pendingMaintenanceAckWaiters.remove(waiterKey)
                        AppLog.e(TAG, "Failed sending maintenance command to $nextEndpointId", e)
                        continue
                    }

                    val acked = withTimeoutOrNull(2500L) { deferred.await() } ?: false
                    pendingMaintenanceAckWaiters.remove(waiterKey)
                    if (acked) {
                        gotAck = true
                        break
                    }
                }

                if (aborted) break

                if (gotAck) {
                    ackedCount++
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.SYNCING,
                        completedCount = ackedCount.coerceAtMost(total),
                        totalCount = total,
                        peerName = peerName,
                        sessionId = sessionId
                    )
                }
                delay(40L)
            }

            synchronized(maintenanceQueueLock) {
                if (activeMaintenancePeerEndpointId == nextEndpointId) {
                    activeMaintenancePeerEndpointId = null
                }
            }

            if (aborted) {
                val hasMorePeers = synchronized(maintenanceQueueLock) { pendingMaintenancePeerQueue.isNotEmpty() }
                if (!hasMorePeers || !_isMeshActive.value || !_isLocalAdminMode.value) {
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState()
                }
            } else {
                if (_connectedPeers.value.containsKey(nextEndpointId)) {
                    sendMaintenanceSyncStatus(nextEndpointId, "DONE", total = total, sessionId = sessionId)
                }
                val finalCompleted = ackedCount.coerceAtMost(total)
                val hasMorePeers = synchronized(maintenanceQueueLock) { pendingMaintenancePeerQueue.isNotEmpty() }
                if (finalCompleted > 0) {
                    val sweepMs = if (hasMorePeers) 180L else 280L
                    val minSingleCheckMs = if (hasMorePeers) 220L else 350L
                    val doubleCheckHoldMs = if (hasMorePeers) 650L else 1350L
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.SYNCING,
                        completedCount = finalCompleted,
                        totalCount = total,
                        peerName = peerName,
                        sessionId = sessionId
                    )
                    delay(sweepMs)
                    val singleCheckShownAt = System.currentTimeMillis()
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.COMPLETED,
                        completedCount = finalCompleted,
                        totalCount = total,
                        peerName = peerName,
                        sessionId = sessionId
                    )
                    val statsFinished = awaitPeerStatsSyncFinished?.invoke(nextEndpointId, 10_000L) ?: false
                    val elapsedSingleCheck = System.currentTimeMillis() - singleCheckShownAt
                    if (elapsedSingleCheck < minSingleCheckMs) {
                        delay(minSingleCheckMs - elapsedSingleCheck)
                    }
                    if (statsFinished && _isMeshActive.value && _isLocalAdminMode.value) {
                        _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                            phase = MaintenanceSyncBadgePhase.COMPLETED_DOUBLE,
                            completedCount = finalCompleted,
                            totalCount = total,
                            peerName = peerName,
                            sessionId = sessionId
                        )
                        delay(doubleCheckHoldMs)
                    } else if (_isMeshActive.value && _isLocalAdminMode.value) {
                        delay(if (hasMorePeers) 450L else 900L)
                    }
                }
                val stillHasMorePeers = synchronized(maintenanceQueueLock) { pendingMaintenancePeerQueue.isNotEmpty() }
                if (!stillHasMorePeers) {
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState()
                }
            }
        }
    }

    private fun resetIncomingMaintenanceWatchdog(endpointId: String, timeoutMs: Long) {
        incomingMaintenanceWatchdogJob?.cancel()
        incomingMaintenanceWatchdogJob = coroutineScope.launch {
            delay(timeoutMs)
            if (activeIncomingMaintenanceAdminEndpointId == endpointId) {
                activeIncomingMaintenanceAdminEndpointId = null
                incomingMaintenanceTotal = 0
                incomingMaintenanceProcessedIds.clear()
                if (activeMaintenancePeerEndpointId == null) {
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState()
                }
            }
        }
    }

    private fun handleIncomingMaintenanceSyncStatus(senderEndpointId: String, payloadStr: String) {
        // Do not overwrite an active outgoing admin sync on this device
        if (activeMaintenancePeerEndpointId != null) return
        try {
            val jsonStr = payloadStr.removePrefix(MAINTENANCE_SYNC_STATUS_PREFIX)
            val json = JSONObject(jsonStr)
            val status = json.optString("status", "").trim().uppercase()
            val total = json.optInt("total", 0)
            val sessionId = json.optLong("sessionId", System.nanoTime())
            val peerName = _connectedPeers.value[senderEndpointId] ?: endpointNamesCache[senderEndpointId] ?: "Admin"

            when (status) {
                "QUEUED" -> {
                    val current = _maintenanceSyncBadgeState.value
                    if (current.phase == MaintenanceSyncBadgePhase.SYNCING && activeIncomingMaintenanceAdminEndpointId == senderEndpointId) {
                        return
                    }
                    onMaintenanceActiveForPeer?.invoke(senderEndpointId)
                    maintenanceCompletionResetJob?.cancel()
                    activeIncomingMaintenanceAdminEndpointId = senderEndpointId
                    incomingMaintenanceTotal = 0
                    incomingMaintenanceProcessedIds.clear()
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.WAITING_TURN,
                        peerName = peerName,
                        sessionId = sessionId
                    )
                    resetIncomingMaintenanceWatchdog(senderEndpointId, 45_000L)
                }
                "START" -> {
                    val safeTotal = total.coerceAtLeast(1)
                    onMaintenanceActiveForPeer?.invoke(senderEndpointId)
                    maintenanceCompletionResetJob?.cancel()
                    activeIncomingMaintenanceAdminEndpointId = senderEndpointId
                    incomingMaintenanceSessionId = sessionId
                    incomingMaintenanceTotal = safeTotal
                    incomingMaintenanceProcessedIds.clear()
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.SYNCING,
                        completedCount = 0,
                        totalCount = safeTotal,
                        peerName = peerName,
                        sessionId = sessionId
                    )
                    resetIncomingMaintenanceWatchdog(senderEndpointId, 20_000L)
                }
                "DONE" -> {
                    if (activeIncomingMaintenanceAdminEndpointId == senderEndpointId) {
                        incomingMaintenanceWatchdogJob?.cancel()
                        val finalTotal = incomingMaintenanceTotal.coerceAtLeast(total).coerceAtLeast(1)
                        val finalDone = incomingMaintenanceProcessedIds.size.coerceAtLeast(1).coerceAtMost(finalTotal)
                        val currentSession = incomingMaintenanceSessionId.takeIf { it != 0L } ?: sessionId
                        activeIncomingMaintenanceAdminEndpointId = null
                        incomingMaintenanceTotal = 0
                        incomingMaintenanceProcessedIds.clear()
                        maintenanceCompletionResetJob?.cancel()
                        maintenanceCompletionResetJob = coroutineScope.launch {
                            _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                                phase = MaintenanceSyncBadgePhase.SYNCING,
                                completedCount = finalDone,
                                totalCount = finalTotal,
                                peerName = peerName,
                                sessionId = currentSession
                            )
                            delay(280L)
                            val singleCheckShownAt = System.currentTimeMillis()
                            _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                                phase = MaintenanceSyncBadgePhase.COMPLETED,
                                completedCount = finalDone,
                                totalCount = finalTotal,
                                peerName = peerName,
                                sessionId = currentSession
                            )
                            val statsFinished = awaitPeerStatsSyncFinished?.invoke(senderEndpointId, 10_000L) ?: false
                            val elapsedSingleCheck = System.currentTimeMillis() - singleCheckShownAt
                            if (elapsedSingleCheck < 350L) {
                                delay(350L - elapsedSingleCheck)
                            }
                            if (statsFinished && activeMaintenancePeerEndpointId == null && activeIncomingMaintenanceAdminEndpointId == null) {
                                _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                                    phase = MaintenanceSyncBadgePhase.COMPLETED_DOUBLE,
                                    completedCount = finalDone,
                                    totalCount = finalTotal,
                                    peerName = peerName,
                                    sessionId = currentSession
                                )
                                delay(1350L)
                            } else {
                                delay(900L)
                            }
                            if (activeMaintenancePeerEndpointId == null && activeIncomingMaintenanceAdminEndpointId == null) {
                                _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState()
                            }
                        }
                    }
                }
                "CANCEL" -> {
                    if (activeIncomingMaintenanceAdminEndpointId == senderEndpointId) {
                        incomingMaintenanceWatchdogJob?.cancel()
                        maintenanceCompletionResetJob?.cancel()
                        activeIncomingMaintenanceAdminEndpointId = null
                        incomingMaintenanceTotal = 0
                        incomingMaintenanceProcessedIds.clear()
                        _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState()
                    }
                }
            }
        } catch (e: Exception) {
            AppLog.e(TAG, "Error handling maintenance sync status from $senderEndpointId", e)
        }
    }

    private fun handlePeerDisconnectedForMaintenanceSync(endpointId: String) {
        synchronized(maintenanceQueueLock) {
            pendingMaintenancePeerQueue.remove(endpointId)
        }
        val prefix = "$endpointId|"
        pendingMaintenanceAckWaiters.keys
            .filter { it.startsWith(prefix) }
            .forEach { key ->
                pendingMaintenanceAckWaiters.remove(key)?.complete(false)
            }
        if (activeIncomingMaintenanceAdminEndpointId == endpointId) {
            incomingMaintenanceWatchdogJob?.cancel()
            activeIncomingMaintenanceAdminEndpointId = null
            incomingMaintenanceTotal = 0
            incomingMaintenanceProcessedIds.clear()
            val curPhase = _maintenanceSyncBadgeState.value.phase
            if (curPhase != MaintenanceSyncBadgePhase.COMPLETED &&
                curPhase != MaintenanceSyncBadgePhase.COMPLETED_DOUBLE &&
                activeMaintenancePeerEndpointId == null
            ) {
                _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState()
            }
        }
    }

    private fun clearAllMaintenanceSyncState(notifyConnectedPeers: Boolean = false) {
        val activeEp: String?
        val queuedEps: List<String>
        synchronized(maintenanceQueueLock) {
            activeEp = activeMaintenancePeerEndpointId
            queuedEps = pendingMaintenancePeerQueue.toList()
            pendingMaintenancePeerQueue.clear()
            activeMaintenancePeerEndpointId = null
        }
        if (notifyConnectedPeers) {
            activeEp?.let { sendMaintenanceSyncStatus(it, "CANCEL") }
            queuedEps.forEach { sendMaintenanceSyncStatus(it, "CANCEL") }
        }
        maintenanceQueueProcessorJob?.cancel()
        maintenanceQueueProcessorJob = null
        maintenanceCompletionResetJob?.cancel()
        maintenanceCompletionResetJob = null
        incomingMaintenanceWatchdogJob?.cancel()
        incomingMaintenanceWatchdogJob = null
        pendingMaintenanceAckWaiters.values.forEach { it.complete(false) }
        pendingMaintenanceAckWaiters.clear()
        activeIncomingMaintenanceAdminEndpointId = null
        incomingMaintenanceTotal = 0
        incomingMaintenanceProcessedIds.clear()
        _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState()
    }

    private fun handleIncomingMaintenanceCommand(senderEndpointId: String, payloadStr: String) {
        coroutineScope.launch {
            try {
                val jsonStr = payloadStr.removePrefix(MAINTENANCE_COMMAND_PREFIX)
                val json = JSONObject(jsonStr)
                val command = AdminMaintenanceCommand.fromJson(json) ?: return@launch

                // Cryptographic enforcement: only Managed Store Cashiers execute signed commands from their pinned Admin
                val config = _roomConfig.value
                if (!config.isManagedStore || config.adminPublicKeyB64.isBlank()) {
                    AppLog.w(TAG, "Rejected maintenance command ${command.commandId}: device is not in a Managed Store")
                    return@launch
                }
                val isSignatureValid = MeshRoomSecurity.verifyWithAdminKey(
                    publicKeyB64 = config.adminPublicKeyB64,
                    payload = command.canonicalSigningPayload(),
                    signatureB64 = command.signatureB64
                )
                if (!isSignatureValid) {
                    AppLog.w(TAG, "Rejected maintenance command ${command.commandId}: invalid or missing Admin signature")
                    return@launch
                }

                // Receiver-side idempotency: if already executed, return cached result so dropped ACKs never report false Not Found
                val cachedOutcome = synchronized(executedMaintenanceResultsCache) {
                    executedMaintenanceResultsCache[command.commandId]
                }
                val isFound = if (cachedOutcome != null) {
                    cachedOutcome
                } else {
                    // Last-Write-Wins conflict safety across multiple Admins
                    val lastAppliedTs = getBarcodeLastMaintenanceTs(command.targetBarcode)
                    if (command.timestamp < lastAppliedTs) {
                        AppLog.d(
                            TAG,
                            "Skipping stale maintenance command ${command.commandId} for ${command.targetBarcode} (cmdTs=${command.timestamp} < lastTs=$lastAppliedTs)"
                        )
                        recordExecutedMaintenanceResult(command.commandId, true)
                        true
                    } else {
                        val executed = onExecuteMaintenanceCommand?.invoke(command) ?: false
                        recordExecutedMaintenanceResult(command.commandId, executed)
                        if (executed) {
                            recordBarcodeLastMaintenanceTs(command.targetBarcode, command.timestamp)
                            if (!command.newBarcode.isNullOrBlank()) {
                                recordBarcodeLastMaintenanceTs(command.newBarcode, command.timestamp)
                            }
                        }
                        executed
                    }
                }

                // Respond with ACK back to sender
                val localPeerId = localNodeSessionToken
                val localDisplayName = _currentDeviceName.value.ifBlank { "Register" }
                val ackJson = JSONObject().apply {
                    put("commandId", command.commandId)
                    put("peerPersistentId", localPeerId)
                    put("peerDisplayName", localDisplayName)
                    put("isFound", isFound)
                }
                val wireBytes = "$MAINTENANCE_ACK_PREFIX$ackJson".toByteArray(Charsets.UTF_8)
                getConnectionsClientSafely()?.sendPayload(senderEndpointId, Payload.fromBytes(wireBytes))

                if (activeIncomingMaintenanceAdminEndpointId == senderEndpointId && incomingMaintenanceTotal > 0) {
                    incomingMaintenanceProcessedIds.add(command.commandId)
                    val doneCount = incomingMaintenanceProcessedIds.size.coerceAtMost(incomingMaintenanceTotal)
                    val peerName = _connectedPeers.value[senderEndpointId] ?: endpointNamesCache[senderEndpointId] ?: "Admin"
                    _maintenanceSyncBadgeState.value = MaintenanceSyncBadgeState(
                        phase = MaintenanceSyncBadgePhase.SYNCING,
                        completedCount = doneCount,
                        totalCount = incomingMaintenanceTotal,
                        peerName = peerName,
                        sessionId = incomingMaintenanceSessionId
                    )
                    resetIncomingMaintenanceWatchdog(senderEndpointId, 20_000L)
                }
            } catch (e: Exception) {
                AppLog.e(TAG, "Error handling maintenance command from $senderEndpointId", e)
            }
        }
    }

    /**
     * Test helper allowing Robolectric tests to exercise incoming signed maintenance commands directly.
     */
    internal fun handleIncomingMaintenanceCommandForTesting(senderEndpointId: String, payloadStr: String) {
        handleIncomingMaintenanceCommand(senderEndpointId, payloadStr)
    }

    private fun handleIncomingMaintenanceAck(senderEndpointId: String, payloadStr: String) {
        try {
            val jsonStr = payloadStr.removePrefix(MAINTENANCE_ACK_PREFIX)
            val json = JSONObject(jsonStr)
            val commandId = json.optString("commandId", "").trim()
            val peerPersistentId = json.optString("peerPersistentId", "").trim()
            val peerDisplayName = json.optString("peerDisplayName", "Register").trim()
            val isFound = json.optBoolean("isFound", true)

            if (commandId.isEmpty() || peerPersistentId.isEmpty()) return

            // If Hub Admin relayed this command on behalf of a spoke Admin, forward the ACK back
            val relayAdminOriginEpId = relayedMaintenanceOrigins.remove("$senderEndpointId|$commandId")
            if (relayAdminOriginEpId != null && directPhysicalPeers.containsKey(relayAdminOriginEpId)) {
                val relayAckWrapper = JSONObject().apply {
                    put("fromEndpointId", senderEndpointId)
                    put("ackJson", json)
                }
                val wire = "$HUB_RELAY_MAINT_ACK_PREFIX$relayAckWrapper"
                getConnectionsClientSafely()?.sendPayload(
                    relayAdminOriginEpId,
                    Payload.fromBytes(wire.toByteArray(Charsets.UTF_8))
                )
            }

            val currentList = _adminMaintenanceCommands.value
            val targetCommand = currentList.find { it.commandId == commandId } ?: return

            // Wake up sequential ACK waiter even if command was already acknowledged on an earlier retry
            pendingMaintenanceAckWaiters.remove("$senderEndpointId|$commandId")?.complete(true)

            // Check if already acknowledged
            if (targetCommand.acknowledgedPeers.any { it.peerPersistentId.equals(peerPersistentId, ignoreCase = true) }) {
                return
            }

            val newRecord = PeerAckRecord(
                peerPersistentId = peerPersistentId,
                peerDisplayName = peerDisplayName,
                isFound = isFound,
                timestamp = System.currentTimeMillis()
            )
            val updatedCommand = targetCommand.copy(
                acknowledgedPeers = targetCommand.acknowledgedPeers + newRecord
            )
            val updatedList = currentList.map { if (it.commandId == commandId) updatedCommand else it }
            _adminMaintenanceCommands.value = updatedList
            saveAdminMaintenanceCommandsToPrefs(updatedList)
        } catch (e: Exception) {
            AppLog.e(TAG, "Error handling maintenance ACK from $senderEndpointId", e)
        }
    }

    internal enum class LocalStarRole {
        IDLE,
        ADMIN_HUB,
        SPOKE_HUNTING_ADMIN,
        PEER_DUAL_ELECTION,
        TEMP_PEER_HUB,
        CONNECTED_SPOKE
    }

    private data class OutgoingFileTransferMeta(
        val payloadId: Long,
        val endpointId: String,
        val peerName: String,
        val sessionId: String,
        val tempFile: File,
        val isSyncBundle: Boolean,
        @Volatile var lastProgressAtMs: Long = System.currentTimeMillis(),
        @Volatile var lastBytesTransferred: Long = 0L,
        @Volatile var totalBytes: Long = 0L,
        @Volatile var stallWatchdogJob: Job? = null
    )

    // Discovered endpoint names cache, node tokens, role tags, active discovery range set, connection state, watchdog & ACK tracking maps
    private val endpointNamesCache = ConcurrentHashMap<String, String>()
    private val endpointNodeTokens = ConcurrentHashMap<String, String>()
    private val endpointRoles = ConcurrentHashMap<String, PeerNodeRole>()
    private val endpointOriginDeviceIds = ConcurrentHashMap<String, String>()
    private val directPhysicalPeers = ConcurrentHashMap<String, String>()
    private val relayedPeers = ConcurrentHashMap<String, String>()
    private val relayOriginMap = ConcurrentHashMap<String, String>()
    private val discoveredEndpoints = ConcurrentHashMap<String, String>()
    private val connectingEndpoints = ConcurrentHashMap.newKeySet<String>()
    private val handshakeStartTimes = ConcurrentHashMap<String, Long>()
    private val handshakeWatchdogJobs = ConcurrentHashMap<String, Job>()
    private val pendingInitiationJobs = ConcurrentHashMap<String, Job>()
    private val reconnectRetryCount = ConcurrentHashMap<String, Int>()
    private val reconnectJobs = ConcurrentHashMap<String, Job>()
    private val pendingAckDeliveries = ConcurrentHashMap<String, PendingAckDelivery>()
    private val pendingAckTimeoutJobs = ConcurrentHashMap<String, Job>()
    private val outgoingNearbyPayloadMap = ConcurrentHashMap<Long, String>()
    private val outgoingSyncPayloadMap = ConcurrentHashMap<Long, PendingSyncPayloadTransfer>()
    private val incomingFilePayloads = ConcurrentHashMap<Long, Pair<String, Payload>>()
    private val incomingExpectedFileKinds = ConcurrentHashMap<Long, String>()
    private val incomingFileLastBytes = ConcurrentHashMap<Long, Long>()
    private val outgoingFilePayloads = ConcurrentHashMap<Long, OutgoingFileTransferMeta>()
    private val activeBulkTransferEndpoints = ConcurrentHashMap.newKeySet<String>()
    private val cancelledSyncSessionIds = ConcurrentHashMap.newKeySet<String>()
    private val lastPeerContactTimestampMs = ConcurrentHashMap<String, Long>()
    private val missedHeartbeatPings = ConcurrentHashMap<String, Int>()
    private val endpointDiscoveredAtMs = ConcurrentHashMap<String, Long>()
    private val peerConnectedTimestampMs = ConcurrentHashMap<String, Long>()
    private val socketStabilizationJobs = ConcurrentHashMap<String, Job>()
    private var meshHealthMonitorJob: Job? = null
    private var peerFallbackAdvJob: Job? = null
    private var discoveryCycleJob: Job? = null
    @Volatile
    private var lastDiscoveryStartMs: Long = 0L
    @Volatile
    private var localStarRole: LocalStarRole = LocalStarRole.IDLE
    @Volatile
    private var isAdvertisingStartInFlight: Boolean = false
    @Volatile
    private var isDiscoveryStartInFlight: Boolean = false
    private val pendingIncomingConnectionRole = ConcurrentHashMap<String, Boolean>()

    /**
     * Admin Mode is derived strictly from the active Managed Store Admin keypair.
     * Room creation/joining/leaving updates this state automatically.
     */
    private fun syncAdminModeFromRoomConfig(config: MeshRoomConfig) {
        val enabled = config.isStoreAdmin
        val changed = _isLocalAdminMode.value != enabled
        _isLocalAdminMode.value = enabled
        if (!enabled) {
            clearAllMaintenanceSyncState(notifyConnectedPeers = true)
        }
        if (changed && _isMeshActive.value) {
            reconfigureStarRoleForCurrentMode()
        }
    }

    fun createPeerRoom(): MeshRoomConfig {
        val config = meshRoomStore.createPeerRoom()
        _roomConfig.value = config
        syncAdminModeFromRoomConfig(config)
        clearRoomScopedState()
        restartMeshForRoomChange()
        return config
    }

    fun createManagedStore(localPin: String): Result<MeshRoomConfig> {
        val normalizedPin = PasswordSecurityUtil.normalizeAndValidateLocalPin(localPin)
            ?: return Result.failure(IllegalArgumentException("PIN must be ${PasswordSecurityUtil.MIN_LOCAL_PIN_LENGTH}–${PasswordSecurityUtil.MAX_LOCAL_PIN_LENGTH} digits."))
        val config = meshRoomStore.createManagedStore(normalizedPin)
        _roomConfig.value = config
        syncAdminModeFromRoomConfig(config)
        clearRoomScopedState()
        restartMeshForRoomChange()
        return Result.success(config)
    }

    fun joinRoomOrStoreFromQr(rawQr: String): Result<MeshRoomMode> {
        val parsed = MeshRoomSecurity.parseQrPayload(rawQr)
            ?: return Result.failure(IllegalArgumentException("Unrecognized or invalid room/store QR code."))
        return when (parsed) {
            is ParsedMeshQrPayload.PeerRoom -> {
                val config = meshRoomStore.joinPeerRoom(parsed.roomCode)
                    ?: return Result.failure(IllegalArgumentException("Invalid peer room code."))
                _roomConfig.value = config
                syncAdminModeFromRoomConfig(config)
                clearRoomScopedState()
                restartMeshForRoomChange()
                Result.success(config.mode)
            }
            is ParsedMeshQrPayload.StoreJoin -> {
                val config = meshRoomStore.joinManagedStoreViaQr(parsed.roomCode, parsed.adminPublicKeyB64)
                    ?: return Result.failure(IllegalArgumentException("Invalid store join QR code."))
                _roomConfig.value = config
                syncAdminModeFromRoomConfig(config)
                clearRoomScopedState()
                restartMeshForRoomChange()
                Result.success(config.mode)
            }
            is ParsedMeshQrPayload.AdminClone -> {
                // Caller must collect a local Admin PIN first via cloneAdminFromQr()
                Result.failure(IllegalStateException("ADMIN_CLONE_REQUIRES_PIN"))
            }
        }
    }

    fun joinRoomByTypedCode(rawCode: String): Result<MeshRoomMode> {
        val config = meshRoomStore.joinByShortCode(rawCode)
            ?: return Result.failure(IllegalArgumentException("Code must be 12 valid characters (XXXX-XXXX-XXXX)."))
        _roomConfig.value = config
        syncAdminModeFromRoomConfig(config)
        clearRoomScopedState()
        restartMeshForRoomChange()
        return Result.success(config.mode)
    }

    fun cloneAdminFromQr(rawQr: String, newLocalPin: String): Result<MeshRoomConfig> {
        val parsed = MeshRoomSecurity.parseQrPayload(rawQr) as? ParsedMeshQrPayload.AdminClone
            ?: return Result.failure(IllegalArgumentException("Invalid Admin Clone QR or backup key."))
        val normalizedPin = PasswordSecurityUtil.normalizeAndValidateLocalPin(newLocalPin)
            ?: return Result.failure(IllegalArgumentException("PIN must be ${PasswordSecurityUtil.MIN_LOCAL_PIN_LENGTH}–${PasswordSecurityUtil.MAX_LOCAL_PIN_LENGTH} digits."))
        val config = meshRoomStore.cloneManagedStoreAdmin(
            rawRoomCode = parsed.roomCode,
            adminPrivateKeyB64 = parsed.adminPrivateKeyB64,
            adminPublicKeyB64 = parsed.adminPublicKeyB64,
            newLocalPin = normalizedPin
        ) ?: return Result.failure(IllegalArgumentException("Admin keypair validation failed."))
        _roomConfig.value = config
        syncAdminModeFromRoomConfig(config)
        clearRoomScopedState()
        restartMeshForRoomChange()
        return Result.success(config)
    }

    fun verifyLocalAdminPin(rawPin: String): Boolean = meshRoomStore.verifyLocalAdminPin(rawPin)

    fun updateLocalAdminPin(currentPin: String, newPin: String): Boolean =
        meshRoomStore.updateLocalAdminPin(currentPin, newPin)

    fun getCashierJoinQrPayload(): String {
        val cfg = _roomConfig.value
        if (!cfg.isStoreAdmin) return ""
        return MeshRoomSecurity.encodeStoreJoinQr(cfg.roomCode, cfg.adminPublicKeyB64)
    }

    fun getPeerRoomQrPayload(): String {
        val cfg = _roomConfig.value
        if (cfg.mode != MeshRoomMode.PEER_GROUP) return ""
        return MeshRoomSecurity.encodePeerRoomQr(cfg.roomCode)
    }

    fun getAdminCloneQrPayload(): String {
        val cfg = _roomConfig.value
        if (!cfg.isStoreAdmin) return ""
        return MeshRoomSecurity.encodeAdminCloneQr(cfg.roomCode, cfg.adminPrivateKeyB64, cfg.adminPublicKeyB64)
    }

    fun rotateStoreCode(): Boolean {
        val current = _roomConfig.value
        if (!current.isStoreAdmin) return false
        val (updated, newCode) = meshRoomStore.rotateStoreCode() ?: return false
        val timestamp = System.currentTimeMillis()
        val payloadToSign = "ROTATE:$newCode:${updated.keyVersion}:$timestamp"
        val signature = MeshRoomSecurity.signWithAdminKey(current.adminPrivateKeyB64, payloadToSign)
        val rotateJson = JSONObject().apply {
            put("newCode", newCode)
            put("keyVersion", updated.keyVersion)
            put("timestamp", timestamp)
            put("signature", signature)
        }
        val wire = "$STORE_CODE_ROTATE_PREFIX$rotateJson"
        val client = getConnectionsClientSafely()
        if (client != null && _isMeshActive.value) {
            val bytes = wire.toByteArray(Charsets.UTF_8)
            for (epId in directPhysicalPeers.keys.toList()) {
                if (isPeerEndpointBanned(epId)) continue
                try {
                    client.sendPayload(epId, Payload.fromBytes(bytes))
                } catch (_: Throwable) {
                }
            }
        }
        _roomConfig.value = updated
        _meshBannerEvents.tryEmit("Store code rotated. Active registers notified.")
        coroutineScope.launch {
            delay(450L)
            restartMeshForRoomChange()
        }
        return true
    }

    /**
     * Leaves the current Peer Room or Managed Store and clears mesh-scoped peer/maintenance state.
     * Never deletes local catalog items, categories, keywords, or scan analytics.
     */
    fun leaveCurrentRoom() {
        val wasActive = _isMeshActive.value
        if (wasActive) {
            stopMesh()
        }
        val cleared = meshRoomStore.leaveRoom()
        _roomConfig.value = cleared
        syncAdminModeFromRoomConfig(cleared)
        clearRoomScopedState()
    }

    private fun clearRoomScopedState() {
        authenticatedEndpoints.clear()
        verifiedAdminEndpoints.clear()
        localAuthNonces.clear()
        relayedMaintenanceOrigins.clear()
        _knownMeshPeers.value = emptyList()
        saveKnownMeshPeersToPrefs(emptyList())
        _adminMaintenanceCommands.value = emptyList()
        saveAdminMaintenanceCommandsToPrefs(emptyList())
        synchronized(executedMaintenanceResultsCache) {
            executedMaintenanceResultsCache.clear()
            prefs.edit().remove("executed_maintenance_commands_v1").apply()
        }
        synchronized(barcodeLastMaintenanceTs) {
            barcodeLastMaintenanceTs.clear()
            prefs.edit().remove("maintenance_barcode_last_ts_v1").apply()
        }
    }

    private fun restartMeshForRoomChange() {
        val wasActive = _isMeshActive.value
        if (wasActive) {
            stopMesh()
        }
        if (wasActive && _roomConfig.value.isConfigured) {
            startMesh(_currentDeviceName.value)
        }
    }

    private fun reconfigureStarRoleForCurrentMode() {
        peerFallbackAdvJob?.cancel()
        peerFallbackAdvJob = null
        if (_isLocalAdminMode.value) {
            localStarRole = LocalStarRole.ADMIN_HUB
            if (directPhysicalPeers.isNotEmpty() && hasPhysicalNearbyRadio()) {
                // Keep existing spoke links if we're already Hub; otherwise restart cleanly to advertise as |A
                if (_isAdvertising.value) {
                    restartAdvertising()
                } else {
                    startAdvertising()
                }
            } else {
                restartAdvertising()
                if (!_isDiscovering.value && isAppForeground) {
                    startDiscovery()
                }
            }
        } else {
            if (localStarRole == LocalStarRole.ADMIN_HUB) {
                if (directPhysicalPeers.isNotEmpty()) {
                    localStarRole = LocalStarRole.TEMP_PEER_HUB
                    if (_isDiscovering.value || isDiscoveryStartInFlight) {
                        try {
                            getConnectionsClientSafely()?.stopDiscovery()
                        } catch (_: Throwable) {
                        }
                        _isDiscovering.value = false
                        isDiscoveryStartInFlight = false
                    }
                    restartAdvertising()
                } else {
                    if (_isAdvertising.value || isAdvertisingStartInFlight) {
                        try {
                            getConnectionsClientSafely()?.stopAdvertising()
                        } catch (_: Throwable) {
                        }
                        _isAdvertising.value = false
                        isAdvertisingStartInFlight = false
                    }
                    startSmartPeerDiscoveryPhase()
                }
            } else if (directPhysicalPeers.isEmpty()) {
                startSmartPeerDiscoveryPhase()
            }
        }
    }

    private fun syncConnectedPeersSnapshot() {
        val merged = LinkedHashMap<String, String>()
        merged.putAll(directPhysicalPeers)
        merged.putAll(relayedPeers)
        _connectedPeers.value = merged
    }

    private fun broadcastHubRosterToSpokes() {
        if (localStarRole != LocalStarRole.ADMIN_HUB && localStarRole != LocalStarRole.TEMP_PEER_HUB) return
        val client = getConnectionsClientSafely() ?: return
        val spokes = directPhysicalPeers.entries.filter { !isRelayedEndpoint(it.key) }
        for ((targetEpId, _) in spokes) {
            val rosterArr = JSONArray()
            for ((otherEpId, otherName) in spokes) {
                if (otherEpId == targetEpId) continue
                rosterArr.put(
                    JSONObject().apply {
                        put("endpointId", otherEpId)
                        put("displayName", otherName)
                    }
                )
            }
            val wire = "$HUB_ROSTER_PREFIX$rosterArr"
            try {
                client.sendPayload(targetEpId, Payload.fromBytes(wire.toByteArray(Charsets.UTF_8)))
            } catch (_: Throwable) {
            }
        }
    }

    private fun handleIncomingHubRoster(hubEndpointId: String, payloadStr: String) {
        val raw = payloadStr.removePrefix(HUB_ROSTER_PREFIX).trim()
        try {
            val arr = JSONArray(raw)
            // Replace virtual relayed peers associated with this hub
            val prefix = "$RELAY_ENDPOINT_PREFIX$hubEndpointId:"
            relayedPeers.keys.filter { it.startsWith(prefix) }.forEach { relayedPeers.remove(it) }
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val spokeId = obj.optString("endpointId", "").trim()
                val spokeName = obj.optString("displayName", "Register").trim().ifBlank { "Register" }
                if (spokeId.isNotEmpty()) {
                    relayedPeers["$prefix$spokeId"] = spokeName
                }
            }
            syncConnectedPeersSnapshot()
            if (_roomConfig.value.isStoreAdmin) {
                relayedPeers.keys.filter { it.startsWith(prefix) }.forEach { virtualEpId ->
                    flushPendingMaintenanceCommandsForEndpoint(virtualEpId)
                }
            }
        } catch (t: Throwable) {
            AppLog.w(TAG, "Failed parsing HUB_ROSTER from $hubEndpointId", t)
        }
    }

    private fun handleIncomingHubRelayBeam(originEndpointId: String, payloadStr: String) {
        val body = payloadStr.removePrefix(HUB_RELAY_BEAM_PREFIX).trim()
        try {
            val wrapper = JSONObject(body)
            val targetEndpointId = wrapper.optString("targetEndpointId", "").trim()
            val innerJson = wrapper.optString("payloadJson", "").trim()
            val senderName = endpointNamesCache[originEndpointId]
                ?: directPhysicalPeers[originEndpointId]
                ?: "Peer Register"
            if (targetEndpointId.isEmpty() || innerJson.isEmpty()) return
            if (!directPhysicalPeers.containsKey(targetEndpointId)) return

            val parsed = SharedBarcodePayload.fromJson(innerJson) ?: return
            val forwardedPayload = if (parsed.senderDeviceName.isBlank() || parsed.senderDeviceName == "Peer Register") {
                parsed.copy(senderDeviceName = senderName)
            } else {
                parsed
            }
            if (forwardedPayload.payloadId.isNotBlank()) {
                relayOriginMap["$targetEndpointId|${forwardedPayload.payloadId}"] = originEndpointId
            }
            val client = getConnectionsClientSafely() ?: return
            client.sendPayload(
                targetEndpointId,
                Payload.fromBytes(forwardedPayload.toJson().toByteArray(Charsets.UTF_8))
            )
        } catch (t: Throwable) {
            AppLog.w(TAG, "Failed relaying beam from $originEndpointId", t)
        }
    }

    private fun handleIncomingHubRelayMaint(originEndpointId: String, payloadStr: String) {
        val config = _roomConfig.value
        if (!config.isStoreAdmin) return
        val body = payloadStr.removePrefix(HUB_RELAY_MAINT_PREFIX).trim()
        try {
            val wrapper = JSONObject(body)
            val targetEndpointId = wrapper.optString("targetEndpointId", "").trim()
            val commandObj = wrapper.optJSONObject("commandJson") ?: return
            val command = AdminMaintenanceCommand.fromJson(commandObj) ?: return
            if (targetEndpointId.isEmpty() || !directPhysicalPeers.containsKey(targetEndpointId)) return
            val validSig = MeshRoomSecurity.verifyWithAdminKey(
                publicKeyB64 = config.adminPublicKeyB64,
                payload = command.canonicalSigningPayload(),
                signatureB64 = command.signatureB64
            )
            if (!validSig) {
                AppLog.w(TAG, "Dropped relayed maintenance command with invalid Admin signature")
                return
            }
            relayedMaintenanceOrigins["$targetEndpointId|${command.commandId}"] = originEndpointId
            val wire = "$MAINTENANCE_COMMAND_PREFIX${command.toJson()}"
            getConnectionsClientSafely()?.sendPayload(
                targetEndpointId,
                Payload.fromBytes(wire.toByteArray(Charsets.UTF_8))
            )
        } catch (t: Throwable) {
            AppLog.w(TAG, "Failed relaying maintenance command from $originEndpointId", t)
        }
    }

    private fun handleIncomingHubRelayMaintAck(hubEndpointId: String, payloadStr: String) {
        val body = payloadStr.removePrefix(HUB_RELAY_MAINT_ACK_PREFIX).trim()
        try {
            val wrapper = JSONObject(body)
            val fromSpokeEpId = wrapper.optString("fromEndpointId", "").trim()
            val ackObj = wrapper.optJSONObject("ackJson") ?: return
            val virtualEpId = if (fromSpokeEpId.isNotEmpty()) {
                "$RELAY_ENDPOINT_PREFIX$hubEndpointId:$fromSpokeEpId"
            } else {
                hubEndpointId
            }
            handleIncomingMaintenanceAck(virtualEpId, "$MAINTENANCE_ACK_PREFIX$ackObj")
        } catch (t: Throwable) {
            AppLog.w(TAG, "Failed handling HUB_RELAY_MAINT_ACK", t)
        }
    }

    private fun handleIncomingHubRelayAck(hubEndpointId: String, payloadStr: String) {
        val body = payloadStr.removePrefix(HUB_RELAY_ACK_PREFIX).trim()
        try {
            val json = JSONObject(body)
            val originSpokeId = json.optString("fromEndpointId", "").trim()
            val payloadId = json.optString("payloadId", "").trim()
            val peerName = json.optString("peerName", "Peer Register").trim().ifBlank { "Peer Register" }
            val virtualEpId = if (originSpokeId.isNotEmpty()) {
                "$RELAY_ENDPOINT_PREFIX$hubEndpointId:$originSpokeId"
            } else {
                hubEndpointId
            }
            handleReceivedAck(
                DeliveryAckEvent(
                    endpointId = virtualEpId,
                    peerName = peerName,
                    payloadId = payloadId
                )
            )
        } catch (t: Throwable) {
            AppLog.w(TAG, "Failed handling HUB_RELAY_ACK", t)
        }
    }

    private fun sendRelayedBarcodePayload(virtualEndpointId: String, payload: SharedBarcodePayload, onResult: (Boolean) -> Unit) {
        val stripped = virtualEndpointId.removePrefix(RELAY_ENDPOINT_PREFIX)
        val hubEndpointId = stripped.substringBefore(":")
        val targetSpokeId = stripped.substringAfter(":", "")
        if (hubEndpointId.isEmpty() || targetSpokeId.isEmpty() || !directPhysicalPeers.containsKey(hubEndpointId)) {
            onResult(false)
            return
        }
        val client = getConnectionsClientSafely()
        if (client == null) {
            onResult(false)
            return
        }
        val wrapper = JSONObject().apply {
            put("targetEndpointId", targetSpokeId)
            put("payloadJson", payload.toJson())
        }
        val wire = "$HUB_RELAY_BEAM_PREFIX$wrapper"
        val key = deliveryKey(virtualEndpointId, payload.payloadId)
        pendingAckDeliveries[key] = PendingAckDelivery(
            endpointId = virtualEndpointId,
            payload = payload,
            attempt = 1,
            onResult = onResult
        )
        scheduleAckTimeoutCheck(key)
        client.sendPayload(hubEndpointId, Payload.fromBytes(wire.toByteArray(Charsets.UTF_8)))
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { onResult(false) }
    }

    private fun handleIncomingYieldToAdmin(hubEndpointId: String) {
        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.MESH_LIFECYCLE,
            endpointId = hubEndpointId,
            message = "Temporary Peer Hub yielded to Admin Hub; reconnecting to hunt Admin"
        )
        pruneDeadEndpointState(hubEndpointId, disconnectGms = true)
        if (!_isLocalAdminMode.value && _isMeshActive.value) {
            startSmartPeerDiscoveryPhase()
        }
    }

    private fun computePeerKey(cleanPeerName: String, peerNodeToken: String?): String {
        val cleanToken = peerNodeToken?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        if (cleanToken != null) return cleanToken
        return "name:${cleanPeerName.trim().lowercase().ifEmpty { "register" }}"
    }

    private fun loadKnownMeshPeersFromPrefs(): List<KnownMeshPeer> {
        val raw = prefs.getString("known_mesh_peers_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<KnownMeshPeer>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val peer = KnownMeshPeer.fromJson(obj) ?: continue
                if (list.none { it.peerKey.equals(peer.peerKey, ignoreCase = true) }) {
                    list.add(peer)
                }
            }
            list.sortedByDescending { it.lastConnectedAtMs }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun saveKnownMeshPeersToPrefs(peers: List<KnownMeshPeer>) {
        try {
            val arr = JSONArray()
            for (peer in peers) {
                arr.put(peer.toJson())
            }
            prefs.edit().putString("known_mesh_peers_v1", arr.toString()).apply()
        } catch (_: Throwable) {
        }
    }

    @Synchronized
    private fun refreshKnownPeersOnlineStatus() {
        val connectedMap = _connectedPeers.value
        val currentList = _knownMeshPeers.value
        if (currentList.isEmpty()) return
        val updated = currentList.map { peer ->
            val onlineNow = connectedMap.entries.any { (epId, epName) ->
                val epToken = endpointNodeTokens[epId]
                val matchesToken = !peer.nodeToken.isNullOrBlank() &&
                    !epToken.isNullOrBlank() &&
                    peer.nodeToken.equals(epToken, ignoreCase = true)
                val matchesEndpoint = !peer.lastEndpointId.isNullOrBlank() && peer.lastEndpointId == epId
                val matchesName = peer.displayName.equals(epName.trim(), ignoreCase = true)
                matchesToken || matchesEndpoint || matchesName
            }
            if (peer.isOnline != onlineNow) peer.copy(isOnline = onlineNow) else peer
        }
        _knownMeshPeers.value = updated
    }

    @Synchronized
    internal fun recordOrUpdateKnownMeshPeer(
        endpointId: String,
        cleanPeerName: String,
        peerNodeToken: String?,
        isOnline: Boolean,
        isAdminPeer: Boolean = false
    ): Pair<KnownMeshPeer, Boolean> {
        val normalizedName = cleanPeerName.trim().ifEmpty { "Register" }
        val cleanToken = peerNodeToken?.trim()?.takeIf { it.isNotEmpty() }
        val key = computePeerKey(normalizedName, cleanToken)
        val now = System.currentTimeMillis()
        val currentList = _knownMeshPeers.value.toMutableList()
        val existingIdx = currentList.indexOfFirst { existing ->
            existing.peerKey.equals(key, ignoreCase = true) ||
                (!cleanToken.isNullOrBlank() && existing.nodeToken?.equals(cleanToken, ignoreCase = true) == true) ||
                (existing.nodeToken.isNullOrBlank() && cleanToken != null && existing.displayName.equals(normalizedName, ignoreCase = true))
        }
        val isFirstTimeJoin = existingIdx < 0
        val updatedPeer = if (existingIdx >= 0) {
            val prev = currentList[existingIdx]
            prev.copy(
                peerKey = if (!cleanToken.isNullOrBlank()) cleanToken.lowercase() else prev.peerKey,
                displayName = normalizedName,
                nodeToken = cleanToken ?: prev.nodeToken,
                lastEndpointId = endpointId,
                lastConnectedAtMs = now,
                isOnline = isOnline,
                isAdminPeer = prev.isAdminPeer || isAdminPeer
            ).also {
                currentList[existingIdx] = it
            }
        } else {
            KnownMeshPeer(
                peerKey = key,
                displayName = normalizedName,
                nodeToken = cleanToken,
                lastEndpointId = endpointId,
                lastConnectedAtMs = now,
                isOnline = isOnline,
                isBanned = false,
                bannedAtMs = 0L,
                isAdminPeer = isAdminPeer,
                firstJoinedAtMs = now
            ).also {
                currentList.add(0, it)
            }
        }
        val sorted = currentList.sortedWith(
            compareByDescending<KnownMeshPeer> { it.isOnline }
                .thenByDescending { it.lastConnectedAtMs }
        )
        _knownMeshPeers.value = sorted
        saveKnownMeshPeersToPrefs(sorted)
        return updatedPeer to isFirstTimeJoin
    }

    internal fun isPeerTokenOrNameBanned(cleanPeerName: String, peerNodeToken: String?): Boolean {
        if (!_roomConfig.value.isStoreAdmin) return false
        val cleanToken = peerNodeToken?.trim()?.takeIf { it.isNotEmpty() }
        return _knownMeshPeers.value.any { peer ->
            peer.isBanned && (
                (!cleanToken.isNullOrBlank() && peer.nodeToken?.equals(cleanToken, ignoreCase = true) == true) ||
                    (!cleanToken.isNullOrBlank() && peer.peerKey.equals(cleanToken, ignoreCase = true)) ||
                    (cleanToken.isNullOrBlank() && peer.displayName.equals(cleanPeerName.trim(), ignoreCase = true))
                )
        }
    }

    internal fun isPeerEndpointBanned(endpointId: String): Boolean {
        val name = endpointNamesCache[endpointId] ?: _connectedPeers.value[endpointId] ?: return false
        val token = endpointNodeTokens[endpointId]
        return isPeerTokenOrNameBanned(name, token)
    }

    @Synchronized
    fun setPeerBanned(peerKey: String, banned: Boolean) {
        if (!_roomConfig.value.isStoreAdmin) return
        val targetKey = peerKey.trim()
        if (targetKey.isEmpty()) return
        val now = System.currentTimeMillis()
        val currentList = _knownMeshPeers.value.toMutableList()
        val idx = currentList.indexOfFirst { it.peerKey.equals(targetKey, ignoreCase = true) }
        if (idx < 0) return
        val updatedPeer = currentList[idx].copy(
            isBanned = banned,
            bannedAtMs = now
        )
        currentList[idx] = updatedPeer
        _knownMeshPeers.value = currentList
        saveKnownMeshPeersToPrefs(currentList)

        if (banned) {
            disconnectMatchingBannedPeer(updatedPeer)
        }
        broadcastAdminBanSyncToCoAdmins()
    }

    private fun disconnectMatchingBannedPeer(targetPeer: KnownMeshPeer) {
        val matchingEndpointIds = _connectedPeers.value.entries.filter { (epId, epName) ->
            if (isRelayedEndpoint(epId)) return@filter false
            val epToken = endpointNodeTokens[epId]
            val matchesToken = !targetPeer.nodeToken.isNullOrBlank() &&
                !epToken.isNullOrBlank() &&
                targetPeer.nodeToken.equals(epToken, ignoreCase = true)
            val matchesEndpoint = !targetPeer.lastEndpointId.isNullOrBlank() && targetPeer.lastEndpointId == epId
            val matchesName = targetPeer.nodeToken.isNullOrBlank() && targetPeer.displayName.equals(epName.trim(), ignoreCase = true)
            matchesToken || matchesEndpoint || matchesName
        }.map { it.key }

        for (epId in matchingEndpointIds) {
            sendBannedNoticeAndDisconnect(epId)
        }
    }

    private fun sendBannedNoticeAndDisconnect(endpointId: String) {
        try {
            val client = getConnectionsClientSafely()
            if (client != null) {
                val json = JSONObject().apply {
                    put("reason", "Removed from this store network by Admin.")
                    put("timestamp", System.currentTimeMillis())
                }
                client.sendPayload(
                    endpointId,
                    Payload.fromBytes("$MESH_BANNED_PREFIX$json".toByteArray(Charsets.UTF_8))
                )
            }
        } catch (_: Throwable) {
        }
        coroutineScope.launch {
            delay(280L)
            pruneDeadEndpointState(endpointId, disconnectGms = true)
            refreshKnownPeersOnlineStatus()
        }
    }

    internal fun buildSignedBanSyncPayload(): String? {
        val config = _roomConfig.value
        if (!config.isStoreAdmin) return null
        val arr = JSONArray()
        _knownMeshPeers.value.forEach { arr.put(it.toJson()) }
        val ts = System.currentTimeMillis()
        val dataStr = arr.toString()
        val sig = MeshRoomSecurity.signWithAdminKey(config.adminPrivateKeyB64, "BAN_SYNC:$ts:$dataStr")
        val wrapper = JSONObject().apply {
            put("timestamp", ts)
            put("peersJson", dataStr)
            put("signature", sig)
        }
        return "$ADMIN_BAN_SYNC_PREFIX$wrapper"
    }

    private fun broadcastAdminBanSyncToCoAdmins() {
        val wire = buildSignedBanSyncPayload() ?: return
        val client = getConnectionsClientSafely() ?: return
        val bytes = wire.toByteArray(Charsets.UTF_8)
        for ((epId, verified) in verifiedAdminEndpoints.entries) {
            if (verified && directPhysicalPeers.containsKey(epId)) {
                try {
                    client.sendPayload(epId, Payload.fromBytes(bytes))
                } catch (_: Throwable) {
                }
            }
        }
    }

    private fun sendAdminBanSyncToEndpoint(endpointId: String) {
        val wire = buildSignedBanSyncPayload() ?: return
        try {
            getConnectionsClientSafely()?.sendPayload(endpointId, Payload.fromBytes(wire.toByteArray(Charsets.UTF_8)))
        } catch (_: Throwable) {
        }
    }

    internal fun handleIncomingAdminBanSync(payloadStr: String): Boolean {
        val config = _roomConfig.value
        if (!config.isStoreAdmin || config.adminPublicKeyB64.isBlank()) return false
        return try {
            val body = payloadStr.removePrefix(ADMIN_BAN_SYNC_PREFIX).trim()
            val wrapper = JSONObject(body)
            val ts = wrapper.optLong("timestamp", 0L)
            val peersJson = wrapper.optString("peersJson", "")
            val signature = wrapper.optString("signature", "")
            if (!MeshRoomSecurity.verifyWithAdminKey(config.adminPublicKeyB64, "BAN_SYNC:$ts:$peersJson", signature)) {
                AppLog.w(TAG, "Rejected ADMIN_BAN_SYNC with invalid signature")
                return false
            }
            val arr = JSONArray(peersJson)
            val mergedMap = LinkedHashMap<String, KnownMeshPeer>()
            _knownMeshPeers.value.forEach { mergedMap[it.peerKey.lowercase()] = it }
            val newlyBanned = mutableListOf<KnownMeshPeer>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val incoming = KnownMeshPeer.fromJson(obj) ?: continue
                val key = incoming.peerKey.lowercase()
                val existing = mergedMap[key]
                if (existing == null) {
                    mergedMap[key] = incoming.copy(isOnline = false)
                    if (incoming.isBanned) newlyBanned.add(incoming)
                } else {
                    val useIncomingBanState = incoming.bannedAtMs > existing.bannedAtMs
                    val merged = existing.copy(
                        displayName = if (incoming.lastConnectedAtMs > existing.lastConnectedAtMs) incoming.displayName else existing.displayName,
                        nodeToken = existing.nodeToken ?: incoming.nodeToken,
                        isBanned = if (useIncomingBanState) incoming.isBanned else existing.isBanned,
                        bannedAtMs = maxOf(existing.bannedAtMs, incoming.bannedAtMs),
                        isAdminPeer = existing.isAdminPeer || incoming.isAdminPeer,
                        firstJoinedAtMs = minOf(existing.firstJoinedAtMs, incoming.firstJoinedAtMs)
                    )
                    if (!existing.isBanned && merged.isBanned) newlyBanned.add(merged)
                    mergedMap[key] = merged
                }
            }
            val sorted = mergedMap.values.sortedWith(
                compareByDescending<KnownMeshPeer> { it.isOnline }
                    .thenByDescending { it.lastConnectedAtMs }
            )
            _knownMeshPeers.value = sorted
            saveKnownMeshPeersToPrefs(sorted)
            refreshKnownPeersOnlineStatus()
            newlyBanned.forEach { disconnectMatchingBannedPeer(it) }
            true
        } catch (t: Throwable) {
            AppLog.w(TAG, "Failed handling ADMIN_BAN_SYNC", t)
            false
        }
    }

    private fun sendMeshAuthFrame(endpointId: String) {
        val config = _roomConfig.value
        if (!config.isConfigured) return
        val client = getConnectionsClientSafely() ?: return
        val nonce = UUID.randomUUID().toString().take(16)
        localAuthNonces[endpointId] = nonce
        val roleStr = if (config.isStoreAdmin) "ADMIN" else "PEER"
        val authContext = "$localNodeSessionToken|$localOriginDeviceId|$nonce"
        val authProof = MeshRoomSecurity.computeRoomAuthProof(config.roomCode, authContext)
        val json = JSONObject().apply {
            put("nodeToken", localNodeSessionToken)
            put("originDeviceId", localOriginDeviceId)
            put("displayName", _currentDeviceName.value)
            put("role", roleStr)
            put("nonce", nonce)
            put("authProof", authProof)
            if (config.isStoreAdmin) {
                put("adminPubKey", config.adminPublicKeyB64)
                val claimPayload = "ADMIN_CLAIM:${config.roomCode}:$localNodeSessionToken:$nonce"
                put("adminClaimSig", MeshRoomSecurity.signWithAdminKey(config.adminPrivateKeyB64, claimPayload))
            }
        }
        try {
            client.sendPayload(
                endpointId,
                Payload.fromBytes("$MESH_AUTH_PREFIX$json".toByteArray(Charsets.UTF_8))
            )
        } catch (_: Throwable) {
        }
    }

    internal fun handleIncomingMeshAuth(endpointId: String, payloadStr: String) {
        val config = _roomConfig.value
        if (!config.isConfigured) return
        try {
            val json = JSONObject(payloadStr.removePrefix(MESH_AUTH_PREFIX).trim())
            val peerToken = json.optString("nodeToken", "").trim()
            val peerOriginId = json.optString("originDeviceId", "").trim()
            val rawName = json.optString("displayName", "").trim()
            val nonce = json.optString("nonce", "").trim()
            val authProof = json.optString("authProof", "").trim()
            val claimedAdminPub = json.optString("adminPubKey", "").trim()
            val claimedAdminSig = json.optString("adminClaimSig", "").trim()

            if (peerToken.isEmpty() || nonce.isEmpty()) {
                pruneDeadEndpointState(endpointId, disconnectGms = true)
                return
            }
            val authContext = "$peerToken|$peerOriginId|$nonce"
            if (!MeshRoomSecurity.verifyRoomAuthProof(config.roomCode, authContext, authProof)) {
                AppLog.w(TAG, "Disconnecting endpoint $endpointId: failed room auth proof")
                pruneDeadEndpointState(endpointId, disconnectGms = true)
                return
            }

            val cleanName = sanitizeDeviceName(rawName, peerToken)
            endpointNodeTokens[endpointId] = peerToken
            endpointNamesCache[endpointId] = cleanName
            directPhysicalPeers[endpointId] = cleanName
            if (peerOriginId.isNotEmpty() && !peerOriginId.equals(localOriginDeviceId, ignoreCase = true)) {
                registerEndpointOriginDeviceId(endpointId, peerOriginId)
            }
            syncConnectedPeersSnapshot()

            // Verify Store Admin cryptographic claim if provided
            var peerIsVerifiedAdmin = false
            if (claimedAdminPub.isNotEmpty() && claimedAdminSig.isNotEmpty()) {
                val claimPayload = "ADMIN_CLAIM:${config.roomCode}:$peerToken:$nonce"
                val sigOk = MeshRoomSecurity.verifyWithAdminKey(claimedAdminPub, claimPayload, claimedAdminSig)
                if (sigOk) {
                    if (config.isManagedStore && config.adminPublicKeyB64.isNotBlank()) {
                        peerIsVerifiedAdmin = PasswordSecurityUtil.constantTimeEquals(
                            claimedAdminPub,
                            config.adminPublicKeyB64
                        )
                    } else if (config.canAutoPinAdminFromCode) {
                        val promoted = meshRoomStore.pinAdminKeyAndPromoteToCashier(claimedAdminPub)
                        if (promoted != null) {
                            _roomConfig.value = promoted
                            syncAdminModeFromRoomConfig(promoted)
                            peerIsVerifiedAdmin = true
                            _meshBannerEvents.tryEmit("Joined Managed Store ($cleanName verified).")
                        }
                    }
                }
            }

            if (peerIsVerifiedAdmin) {
                verifiedAdminEndpoints[endpointId] = true
            } else {
                verifiedAdminEndpoints.remove(endpointId)
            }

            // Enforce ban list on Store Admin
            if (config.isStoreAdmin && !peerIsVerifiedAdmin && isPeerTokenOrNameBanned(cleanName, peerToken)) {
                sendBannedNoticeAndDisconnect(endpointId)
                return
            }

            authenticatedEndpoints[endpointId] = true

            // Record known peer & emit first-time join notification on Store Admin
            if (config.isStoreAdmin) {
                val (recordedPeer, isFirstTimeJoin) = recordOrUpdateKnownMeshPeer(
                    endpointId = endpointId,
                    cleanPeerName = cleanName,
                    peerNodeToken = peerToken,
                    isOnline = true,
                    isAdminPeer = peerIsVerifiedAdmin
                )
                if (isFirstTimeJoin) {
                    emitFirstTimeRegisterJoined(recordedPeer)
                }
                if (peerIsVerifiedAdmin) {
                    sendAdminBanSyncToEndpoint(endpointId)
                }
            }
        } catch (t: Throwable) {
            AppLog.w(TAG, "Error handling MESH_AUTH from $endpointId", t)
        }
    }

    internal fun emitFirstTimeRegisterJoined(peer: KnownMeshPeer) {
        _newRegisterJoinedEvents.tryEmit(
            NewRegisterJoinedEvent(
                peerKey = peer.peerKey,
                displayName = peer.displayName,
                isAdminPeer = peer.isAdminPeer
            )
        )
        if (BeamNotificationHelper.shouldShowBackgroundOrLockScreenNotification(appContext)) {
            BeamNotificationHelper.showRegisterJoinedNotification(appContext, peer.displayName)
        }
    }

    private fun handleIncomingStoreCodeRotate(payloadStr: String) {
        val config = _roomConfig.value
        if (!config.isManagedStore || config.adminPublicKeyB64.isBlank()) return
        try {
            val json = JSONObject(payloadStr.removePrefix(STORE_CODE_ROTATE_PREFIX).trim())
            val newCode = json.optString("newCode", "").trim()
            val keyVersion = json.optLong("keyVersion", 0L)
            val timestamp = json.optLong("timestamp", 0L)
            val signature = json.optString("signature", "").trim()
            val signedPayload = "ROTATE:$newCode:$keyVersion:$timestamp"
            if (!MeshRoomSecurity.verifyWithAdminKey(config.adminPublicKeyB64, signedPayload, signature)) {
                AppLog.w(TAG, "Rejected STORE_CODE_ROTATE with invalid Admin signature")
                return
            }
            val updated = meshRoomStore.applyRotatedStoreCode(newCode, keyVersion) ?: return
            _roomConfig.value = updated
            _meshBannerEvents.tryEmit("Store code updated by Admin. Reconnecting…")
            coroutineScope.launch {
                delay(250L)
                restartMeshForRoomChange()
            }
        } catch (t: Throwable) {
            AppLog.w(TAG, "Failed handling STORE_CODE_ROTATE", t)
        }
    }

    @Synchronized
    fun removeKnownMeshPeer(peerKey: String) {
        val updated = _knownMeshPeers.value.filterNot { it.peerKey.equals(peerKey.trim(), ignoreCase = true) }
        _knownMeshPeers.value = updated
        saveKnownMeshPeersToPrefs(updated)
    }

    private fun buildLocalAdvertisedEndpointName(): String {
        val roleSuffix = if (_isLocalAdminMode.value) "A" else "P"
        return "${_currentDeviceName.value.trim()}$ENDPOINT_TOKEN_DELIMITER$localNodeSessionToken|$roleSuffix"
    }

    private fun isSelfEndpoint(endpointId: String, cleanPeerName: String, peerNodeToken: String?): Boolean {
        if (endpointId.equals(localNodeSessionToken, ignoreCase = true)) return true
        if (peerNodeToken != null && peerNodeToken.equals(localNodeSessionToken, ignoreCase = true)) return true
        return false
    }

    private fun evictSingleStaleEndpoint(staleEndpointId: String, disconnectGms: Boolean = true) {
        handshakeWatchdogJobs.remove(staleEndpointId)?.cancel()
        handshakeStartTimes.remove(staleEndpointId)
        pendingInitiationJobs.remove(staleEndpointId)?.cancel()
        reconnectJobs.remove(staleEndpointId)?.cancel()
        reconnectRetryCount.remove(staleEndpointId)
        connectingEndpoints.remove(staleEndpointId)
        discoveredEndpoints.remove(staleEndpointId)
        endpointNamesCache.remove(staleEndpointId)
        endpointNodeTokens.remove(staleEndpointId)
        endpointOriginDeviceIds.remove(staleEndpointId)
        lastPeerContactTimestampMs.remove(staleEndpointId)
        missedHeartbeatPings.remove(staleEndpointId)
        endpointDiscoveredAtMs.remove(staleEndpointId)
        peerConnectedTimestampMs.remove(staleEndpointId)
        socketStabilizationJobs.remove(staleEndpointId)?.cancel()

        if (_endpointStates.value.containsKey(staleEndpointId)) {
            val updatedStates = _endpointStates.value.toMutableMap()
            updatedStates.remove(staleEndpointId)
            _endpointStates.value = updatedStates
        }
        if (_connectedPeers.value.containsKey(staleEndpointId)) {
            directPhysicalPeers.remove(staleEndpointId)
            relayedPeers.remove(staleEndpointId)
            syncConnectedPeersSnapshot()
            refreshKnownPeersOnlineStatus()
        }
        endpointRoles.remove(staleEndpointId)
        pendingIncomingConnectionRole.remove(staleEndpointId)
        if (disconnectGms) {
            try {
                getConnectionsClientSafely()?.disconnectFromEndpoint(staleEndpointId)
            } catch (_: Throwable) {
            }
        }
    }

    /**
     * Evicts any stale or duplicate `endpointId` entries that belong to the same physical peer
     * (matched by [peerNodeToken], or by [cleanPeerName] only when the other endpoint is not actively connected)
     * so each connected peer device appears reliably in the register list.
     */
    @Synchronized
    internal fun evictDuplicatePeerEndpoints(
        keepEndpointId: String,
        cleanPeerName: String,
        peerNodeToken: String?,
        keepOnlyIfNotConnected: Boolean = false
    ): Boolean {
        val candidateIds = LinkedHashSet<String>().apply {
            addAll(_connectedPeers.value.keys)
            addAll(discoveredEndpoints.keys)
            addAll(endpointNamesCache.keys)
            addAll(endpointNodeTokens.keys)
        }
        for (otherId in candidateIds) {
            if (otherId == keepEndpointId) continue
            val otherToken = endpointNodeTokens[otherId]
            val otherName = (endpointNamesCache[otherId] ?: discoveredEndpoints[otherId] ?: _connectedPeers.value[otherId])?.trim()
            val sameToken = peerNodeToken != null && otherToken != null && peerNodeToken.equals(otherToken, ignoreCase = true)
            val isOtherConnected = _connectedPeers.value.containsKey(otherId)
            val sameStaleName = !isOtherConnected &&
                peerNodeToken == null &&
                otherToken == null &&
                otherName != null &&
                otherName.equals(cleanPeerName.trim(), ignoreCase = true)

            if (sameToken || sameStaleName) {
                if (keepOnlyIfNotConnected && isOtherConnected) {
                    // An active connected endpoint for this exact peer already exists; caller should skip the new duplicate discovery
                    return true
                }
                evictSingleStaleEndpoint(otherId, disconnectGms = true)
            }
        }
        return false
    }

    @Synchronized
    internal fun purgeSelfAndDuplicateEndpoints() {
        val allIds = LinkedHashSet<String>().apply {
            addAll(_connectedPeers.value.keys)
            addAll(discoveredEndpoints.keys)
            addAll(endpointNamesCache.keys)
            addAll(endpointNodeTokens.keys)
        }
        val seenTokens = HashSet<String>()
        // Prioritize keeping currently connected endpoints first
        val sortedIds = allIds.sortedByDescending { _connectedPeers.value.containsKey(it) }
        for (id in sortedIds) {
            val rawName = endpointNamesCache[id] ?: discoveredEndpoints[id] ?: _connectedPeers.value[id] ?: ""
            val (cleanName, parsedToken) = parsePeerEndpointIdentity(rawName)
            val token = endpointNodeTokens[id] ?: parsedToken
            if (isSelfEndpoint(id, cleanName, token)) {
                evictSingleStaleEndpoint(id, disconnectGms = true)
                continue
            }
            if (token != null && !seenTokens.add(token.lowercase())) {
                evictSingleStaleEndpoint(id, disconnectGms = true)
            } else if (_connectedPeers.value.containsKey(id) && _connectedPeers.value[id] != cleanName) {
                val updated = _connectedPeers.value.toMutableMap()
                updated[id] = cleanName
                _connectedPeers.value = updated
            }
        }
    }

    // Event flow for incoming barcode payloads
    private val _incomingPayloadEvents = MutableSharedFlow<SharedBarcodePayload>(extraBufferCapacity = 16)
    val incomingPayloadEvents: SharedFlow<SharedBarcodePayload> = _incomingPayloadEvents.asSharedFlow()

    // Event flow for delivery acknowledgments (endpointId to peerName)
    private val _ackEvents = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 16)
    val ackEvents: SharedFlow<Pair<String, String>> = _ackEvents.asSharedFlow()

    // Detailed delivery acknowledgment events including payloadId
    private val _deliveryAckDetails = MutableSharedFlow<DeliveryAckEvent>(extraBufferCapacity = 16)
    val deliveryAckDetails: SharedFlow<DeliveryAckEvent> = _deliveryAckDetails.asSharedFlow()

    // Differential catalog sync & wireless update state & staging buffers
    @Volatile
    private var localCatalogBarcodesProvider: (() -> Set<String>)? = null

    @Volatile
    private var localCatalogItemsProvider: (() -> List<BarcodeItem>)? = null

    @Volatile
    private var localCategoriesProvider: (() -> List<CategoryEntity>)? = null

    @Volatile
    private var localKeywordGroupsProvider: (() -> List<CatalogSyncKeywordGroupPayload>)? = null

    fun setLocalCatalogBarcodesProvider(provider: () -> Set<String>) {
        localCatalogBarcodesProvider = provider
    }

    fun setLocalCatalogItemsProvider(provider: () -> List<BarcodeItem>) {
        localCatalogItemsProvider = provider
    }

    fun setLocalCategoriesProvider(provider: () -> List<CategoryEntity>) {
        localCategoriesProvider = provider
    }

    fun setLocalKeywordGroupsProvider(provider: () -> List<CatalogSyncKeywordGroupPayload>) {
        localKeywordGroupsProvider = provider
    }

    private val _catalogSyncProgress = MutableStateFlow(CatalogSyncProgress())
    val catalogSyncProgress: StateFlow<CatalogSyncProgress> = _catalogSyncProgress.asStateFlow()

    private val _incomingSyncTransferProgress = MutableStateFlow(IncomingSyncTransferProgress())
    val incomingSyncTransferProgress: StateFlow<IncomingSyncTransferProgress> = _incomingSyncTransferProgress.asStateFlow()

    val isCatalogSyncTransferActive: Boolean
        get() = activeBulkTransferEndpoints.isNotEmpty() ||
            outgoingFilePayloads.isNotEmpty() ||
            incomingFilePayloads.isNotEmpty() ||
            outgoingPeerSyncTrackers.values.any {
                !it.isCompletedOrUpToDate && !it.isFailed && !it.hasReceivedStageConfirmation
            }

    val isAnySyncOrTransferActive: Boolean
        get() = isCatalogSyncTransferActive ||
            _incomingSyncTransferProgress.value.isReceiving ||
            _catalogSyncProgress.value.phase == CatalogSyncPhase.COMPARING_CATALOGS ||
            _catalogSyncProgress.value.phase == CatalogSyncPhase.SENDING_CHUNKS ||
            _maintenanceSyncBadgeState.value.phase == MaintenanceSyncBadgePhase.SYNCING ||
            _maintenanceSyncBadgeState.value.phase == MaintenanceSyncBadgePhase.RECEIVING_SYNC ||
            pendingAckDeliveries.isNotEmpty()

    private fun currentStarRadioTarget(): StarRadioTarget = computeStarRadioTarget(
        role = localStarRole,
        directPeersCount = directPhysicalPeers.size,
        isAppForeground = isAppForeground,
        isBulkTransferActive = isCatalogSyncTransferActive
    )

    private val _pendingUnifiedSyncOffers = MutableStateFlow<List<UnifiedSyncOffer>>(emptyList())
    val pendingUnifiedSyncOffers: StateFlow<List<UnifiedSyncOffer>> = _pendingUnifiedSyncOffers.asStateFlow()

    private data class IncomingCatalogStagingSession(
        val sessionId: String,
        val endpointId: String,
        val senderDeviceName: String,
        val expectedItemsCount: Int,
        val categories: List<CatalogSyncCategoryPayload>,
        val isUnifiedSync: Boolean = true,
        val unifiedFieldSelection: UnifiedSyncFieldSelection = UnifiedSyncFieldSelection(),
        val keywordGroups: List<CatalogSyncKeywordGroupPayload> = emptyList(),
        val receivedChunks: ConcurrentHashMap<Int, CatalogSyncItemPayload> = ConcurrentHashMap(),
        @Volatile var startedAtMs: Long = System.currentTimeMillis()
    )

    private data class OutgoingPeerSyncTracker(
        val sessionId: String,
        val endpointId: String,
        val peerName: String,
        val senderItemsByBarcode: Map<String, CatalogSyncItemPayload>,
        val senderCategoriesByName: Map<String, CatalogSyncCategoryPayload>,
        val isUnifiedSync: Boolean = true,
        val unifiedFieldSelection: UnifiedSyncFieldSelection = UnifiedSyncFieldSelection(),
        val senderKeywordGroups: List<CatalogSyncKeywordGroupPayload> = emptyList(),
        val senderRawItemsByBarcode: Map<String, BarcodeItem> = emptyMap(),
        val ackedChunks: MutableSet<Int> = ConcurrentHashMap.newKeySet(),
        val pendingChunkPayloadIds: MutableSet<Long> = ConcurrentHashMap.newKeySet(),
        @Volatile var totalChunksForPeer: Int = 0,
        @Volatile var newItemsSentForPeer: Int = 0,
        @Volatile var updatedItemsSentForPeer: Int = 0,
        @Volatile var categoriesSentForPeer: Int = 0,
        @Volatile var keywordsSentForPeer: Int = 0,
        @Volatile var allChunksDispatchedToGms: Boolean = false,
        @Volatile var allChunksConfirmedByGms: Boolean = false,
        @Volatile var hasReceivedStageConfirmation: Boolean = false,
        @Volatile var commitJsonToPing: JSONObject? = null,
        @Volatile var isCompletedOrUpToDate: Boolean = false,
        @Volatile var isDeclined: Boolean = false,
        @Volatile var isFailed: Boolean = false,
        @Volatile var sendJob: Job? = null,
        @Volatile var confirmationPingJob: Job? = null,
        @Volatile var watchdogJob: Job? = null,
        @Volatile var activeFilePayloadId: Long? = null,
        @Volatile var activeTempZipFile: File? = null
    )

    private val incomingCatalogStagingSessions = ConcurrentHashMap<String, IncomingCatalogStagingSession>()
    private val completedIncomingSyncResponses = ConcurrentHashMap<String, JSONObject>()
    private val outgoingPeerSyncTrackers = ConcurrentHashMap<String, OutgoingPeerSyncTracker>()
    private var activeOutgoingSyncWatchdogJob: Job? = null

    private fun deliveryKey(endpointId: String, payloadId: String): String = "$endpointId|$payloadId"

    /**
     * Determines whether this device should act as the primary connection initiator when both
     * peers discover each other simultaneously in P2P_CLUSTER.
     * Uses deterministic String tie-breaking (`localEndpointId > discoveredEndpointId`) to prevent simultaneous requestConnection glare.
     */
    private fun shouldActAsPrimaryInitiator(endpointId: String, remoteEndpointName: String): Boolean {
        return isDeterministicPrimaryInitiator(
            localDisplayName = _currentDeviceName.value,
            localNodeToken = localNodeSessionToken,
            remoteEndpointId = endpointId,
            rawRemoteEndpointName = remoteEndpointName,
            cachedRemoteToken = endpointNodeTokens[endpointId]
        )
    }

    private fun getRemainingSocketStabilizationMs(endpointId: String): Long {
        val connectedAt = peerConnectedTimestampMs[endpointId] ?: return 0L
        val elapsed = (System.currentTimeMillis() - connectedAt).coerceAtLeast(0L)
        return (SOCKET_STABILIZATION_DELAY_MS - elapsed).coerceAtLeast(0L)
    }

    /**
     * Schedules a watchdog timer for an in-flight P2P_CLUSTER handshake phase.
     * If `onConnectionResult(STATUS_OK)` does not complete within `HANDSHAKE_WATCHDOG_TIMEOUT_MS`,
     * the hung half-open endpoint is cleanly disconnected and retried with exponential backoff.
     */
    private fun scheduleHandshakeWatchdog(
        endpointId: String,
        phase: MeshHandshakePhase,
        state: EndpointHandshakeState
    ) {
        handshakeWatchdogJobs.remove(endpointId)?.cancel()
        handshakeStartTimes.putIfAbsent(endpointId, System.currentTimeMillis())

        val watchdogJob = coroutineScope.launch {
            delay(HANDSHAKE_WATCHDOG_TIMEOUT_MS)
            if (!_isMeshActive.value || _connectedPeers.value.containsKey(endpointId)) {
                return@launch
            }
            val startedAt = handshakeStartTimes.remove(endpointId) ?: System.currentTimeMillis()
            val elapsed = (System.currentTimeMillis() - startedAt).coerceAtLeast(HANDSHAKE_WATCHDOG_TIMEOUT_MS)

            emitDiagnosticLog(
                level = DiagnosticLogLevel.WARN,
                phase = MeshHandshakePhase.HANDSHAKE_WATCHDOG,
                endpointId = endpointId,
                handshakeState = EndpointHandshakeState.HANDSHAKE_TIMED_OUT,
                elapsedMs = elapsed,
                message = "P2P_CLUSTER handshake hung in phase ${phase.name} (${state.name}) for ${elapsed}ms; resetting half-open socket and scheduling retry"
            )

            connectingEndpoints.remove(endpointId)
            pendingInitiationJobs.remove(endpointId)?.cancel()
            val wasIncoming = pendingIncomingConnectionRole.remove(endpointId) == true

            // Force-clear hung half-open state in GMS ConnectionsClient so the next requestConnection
            // does not fail with STATUS_OUT_OF_ORDER_API_CALL (8009).
            try {
                getConnectionsClientSafely()?.disconnectFromEndpoint(endpointId)
            } catch (t: Throwable) {
                AppLog.w(TAG, "Error disconnecting hung endpoint $endpointId during watchdog recovery", t)
            }

            if (wasIncoming) {
                // Hub/listener role never dials back toward an incoming spoke; keep advertising healthy and let spoke reconnect.
                ensureMeshRadioDiscoveryHealthy()
            } else {
                retryConnectionWithBackoff(
                    endpointId = endpointId,
                    reasonStatusCode = ConnectionsStatusCodes.STATUS_ERROR,
                    diagnosticReason = "Watchdog timeout after ${elapsed}ms in ${phase.name}"
                )
            }
        }
        handshakeWatchdogJobs[endpointId] = watchdogJob
    }

    private fun cancelHandshakeWatchdog(endpointId: String): Long? {
        handshakeWatchdogJobs.remove(endpointId)?.cancel()
        val startedAt = handshakeStartTimes.remove(endpointId)
        return startedAt?.let { (System.currentTimeMillis() - it).coerceAtLeast(0L) }
    }

    private fun sendHeartbeatFrame(endpointId: String, isPong: Boolean) {
        try {
            val client = getConnectionsClientSafely() ?: return
            val prefix = if (isPong) HEARTBEAT_PONG_PREFIX else HEARTBEAT_PING_PREFIX
            val wire = "$prefix${System.currentTimeMillis()}|${buildLocalAdvertisedEndpointName()}|$localOriginDeviceId"
            val payload = Payload.fromBytes(wire.toByteArray(Charsets.UTF_8))
            client.sendPayload(endpointId, payload)
                .addOnFailureListener { e ->
                    val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR
                    if (code == ConnectionsStatusCodes.STATUS_NOT_CONNECTED_TO_ENDPOINT ||
                        code == ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR ||
                        code == ConnectionsStatusCodes.STATUS_ENDPOINT_UNKNOWN
                    ) {
                        handleSilentLinkDrop(endpointId, "Heartbeat send failed (${formatNearbyStatusCode(code)})")
                    }
                }
        } catch (_: Throwable) {
        }
    }

    private fun updatePeerIdentityFromHeartbeat(endpointId: String, rawHeartbeat: String, prefix: String) {
        missedHeartbeatPings.remove(endpointId)
        val body = rawHeartbeat.removePrefix(prefix)
        val parts = body.split("|")
        val rawIdentity = parts.getOrNull(1)?.trim().orEmpty()
        val remoteOriginId = parts.getOrNull(2)?.trim()?.takeIf {
            it.isNotEmpty() && !it.equals(endpointId, ignoreCase = true) && !it.equals(localOriginDeviceId, ignoreCase = true)
        }
        val wasKnownOriginId = getEndpointOriginDeviceId(endpointId)
        if (remoteOriginId != null) {
            registerEndpointOriginDeviceId(endpointId, remoteOriginId)
        }
        if (rawIdentity.isNotEmpty()) {
            val (cleanName, parsedToken) = parsePeerEndpointIdentity(rawIdentity)
            if (parsedToken != null) {
                endpointNodeTokens[endpointId] = parsedToken
            }
            if (!isSelfEndpoint(endpointId, cleanName, parsedToken)) {
                endpointNamesCache[endpointId] = cleanName
                if (discoveredEndpoints.containsKey(endpointId)) {
                    discoveredEndpoints[endpointId] = cleanName
                }
                if (_connectedPeers.value[endpointId] != cleanName) {
                    val updated = _connectedPeers.value.toMutableMap()
                    updated[endpointId] = cleanName
                    _connectedPeers.value = updated
                }
                if (isPeerTokenOrNameBanned(cleanName, parsedToken ?: endpointNodeTokens[endpointId])) {
                    sendBannedNoticeAndDisconnect(endpointId)
                    return
                }
                if (wasKnownOriginId == null && remoteOriginId != null && _connectedPeers.value.containsKey(endpointId)) {
                    onPeerConnectedListener?.invoke(endpointId, remoteOriginId)
                }
                return
            }
        }
        if (!_connectedPeers.value.containsKey(endpointId)) {
            markPeerConnected(endpointId)
        } else if (wasKnownOriginId == null && remoteOriginId != null) {
            onPeerConnectedListener?.invoke(endpointId, remoteOriginId)
        }
    }

    /**
     * Immediately cleans up connection state and prunes a dead or disconnected endpoint.
     */
    private fun pruneDeadEndpointState(endpointId: String, disconnectGms: Boolean): String? {
        cancelHandshakeWatchdog(endpointId)
        pendingInitiationJobs.remove(endpointId)?.cancel()
        connectingEndpoints.remove(endpointId)
        discoveredEndpoints.remove(endpointId)
        endpointDiscoveredAtMs.remove(endpointId)
        lastPeerContactTimestampMs.remove(endpointId)
        missedHeartbeatPings.remove(endpointId)
        peerConnectedTimestampMs.remove(endpointId)
        socketStabilizationJobs.remove(endpointId)?.cancel()

        val wasPeerName = directPhysicalPeers[endpointId] ?: _connectedPeers.value[endpointId] ?: endpointNamesCache[endpointId]
        directPhysicalPeers.remove(endpointId)
        relayedPeers.remove(endpointId)
        authenticatedEndpoints.remove(endpointId)
        verifiedAdminEndpoints.remove(endpointId)
        localAuthNonces.remove(endpointId)
        relayedMaintenanceOrigins.entries.removeAll { it.value == endpointId || it.key.startsWith("$endpointId|") }
        // If a Hub disconnected, drop all virtual peers reached through it
        val relayPrefix = "$RELAY_ENDPOINT_PREFIX$endpointId:"
        relayedPeers.keys.filter { it.startsWith(relayPrefix) }.forEach { relayedPeers.remove(it) }
        // If a spoke disconnected from us as Hub, tell remaining spokes
        if (localStarRole == LocalStarRole.ADMIN_HUB || localStarRole == LocalStarRole.TEMP_PEER_HUB) {
            broadcastHubRosterToSpokes()
        }
        syncConnectedPeersSnapshot()
        refreshKnownPeersOnlineStatus()
        updateEndpointHandshakeState(endpointId, EndpointHandshakeState.DISCONNECTED)
        handlePeerDisconnectedForCatalogSync(endpointId, wasPeerName ?: "Peer Register")
        handlePeerDisconnectedForMaintenanceSync(endpointId)
        onPeerDisconnectedListener?.invoke(endpointId)

        activeBulkTransferEndpoints.remove(endpointId)
        incomingFilePayloads.entries
            .filter { it.value.first == endpointId }
            .map { it.key }
            .forEach { pid ->
                incomingFilePayloads.remove(pid)
                incomingExpectedFileKinds.remove(pid)
                incomingFileLastBytes.remove(pid)
            }
        if (_incomingSyncTransferProgress.value.isReceiving && !hasActiveNonControlIncomingFiles()) {
            _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
        }
        endpointRoles.remove(endpointId)
        pendingIncomingConnectionRole.remove(endpointId)

        if (disconnectGms) {
            try {
                getConnectionsClientSafely()?.disconnectFromEndpoint(endpointId)
            } catch (_: Throwable) {
            }
        }
        if (directPhysicalPeers.isEmpty() && _isMeshActive.value) {
            if (_isLocalAdminMode.value) {
                localStarRole = LocalStarRole.ADMIN_HUB
                if (!_isAdvertising.value) startAdvertising()
            } else {
                startSmartPeerDiscoveryPhase()
            }
        }
        return wasPeerName
    }

    private fun handleSilentLinkDrop(endpointId: String, reason: String) {
        if (!_isMeshActive.value) return
        val wasPeerName = pruneDeadEndpointState(endpointId, disconnectGms = true)
        emitDiagnosticLog(
            level = DiagnosticLogLevel.WARN,
            phase = MeshHandshakePhase.HEALTH_MONITOR,
            endpointId = endpointId,
            peerName = wasPeerName,
            handshakeState = EndpointHandshakeState.RETRY_BACKOFF,
            message = "Pruned dead peer link ($reason); resetting socket & auto-reconnecting with exponential backoff"
        )
        retryConnectionWithBackoff(
            endpointId = endpointId,
            reasonStatusCode = ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR,
            diagnosticReason = reason
        )
    }

    private fun startMeshHealthMonitor() {
        meshHealthMonitorJob?.cancel()
        meshHealthMonitorJob = coroutineScope.launch {
            while (_isMeshActive.value) {
                val loopIntervalMs = if (isAppForeground) {
                    MESH_HEALTH_MONITOR_INTERVAL_MS
                } else {
                    MESH_HEALTH_MONITOR_BACKGROUND_INTERVAL_MS
                }
                delay(loopIntervalMs)
                if (!_isMeshActive.value) break

                ensureMeshRadioDiscoveryHealthy()

                val now = System.currentTimeMillis()
                // 1. PING/PONG heartbeat loop: relax thresholds while bulk file transfers, medium upgrades, or background mode are active
                for ((endpointId, _) in directPhysicalPeers.entries) {
                    if (!_isMeshActive.value) break
                    if (isRelayedEndpoint(endpointId)) continue
                    if (getRemainingSocketStabilizationMs(endpointId) > 0L) continue
                    val isBulkActive = activeBulkTransferEndpoints.contains(endpointId)
                    val (maxMissed, deadTimeoutMs) = when {
                        isBulkActive -> HEARTBEAT_BULK_MAX_MISSED_PINGS to HEARTBEAT_BULK_DEAD_LINK_TIMEOUT_MS
                        !isAppForeground -> HEARTBEAT_BACKGROUND_MAX_MISSED_PINGS to HEARTBEAT_BACKGROUND_DEAD_LINK_TIMEOUT_MS
                        else -> HEARTBEAT_MAX_MISSED_PINGS to HEARTBEAT_DEAD_LINK_TIMEOUT_MS
                    }
                    val lastContact = lastPeerContactTimestampMs[endpointId] ?: now
                    val silentElapsed = (now - lastContact).coerceAtLeast(0L)
                    if (silentElapsed >= loopIntervalMs) {
                        val missedCount = (missedHeartbeatPings[endpointId] ?: 0) + 1
                        missedHeartbeatPings[endpointId] = missedCount
                        if ((missedCount >= maxMissed || silentElapsed >= deadTimeoutMs) &&
                            hasPhysicalNearbyRadio()
                        ) {
                            handleSilentLinkDrop(
                                endpointId = endpointId,
                                reason = "$missedCount missed heartbeat pings (${silentElapsed}ms silence, bulk=$isBulkActive)"
                            )
                            continue
                        }
                    } else {
                        missedHeartbeatPings.remove(endpointId)
                    }
                    if (!isBulkActive) {
                        sendHeartbeatFrame(endpointId, isPong = false)
                    }
                }

                // 2. Inspect discovered endpoints that have not yet reached Connected state
                for ((endpointId, peerName) in discoveredEndpoints.entries) {
                    if (!_isMeshActive.value) break
                    val isConnected = _connectedPeers.value.containsKey(endpointId)
                    val isConnecting = connectingEndpoints.contains(endpointId)
                    val hasPendingInit = pendingInitiationJobs[endpointId]?.isActive == true
                    val hasPendingRetry = reconnectJobs[endpointId]?.isActive == true

                    if (!isConnected && !isConnecting && !hasPendingInit && !hasPendingRetry) {
                        emitDiagnosticLog(
                            level = DiagnosticLogLevel.INFO,
                            phase = MeshHandshakePhase.HEALTH_MONITOR,
                            endpointId = endpointId,
                            peerName = peerName,
                            handshakeState = EndpointHandshakeState.DISCOVERED,
                            message = "Health monitor detected discovered peer $peerName not yet connected; initiating handshake"
                        )
                        initiateHandshakeWithEndpoint(
                            endpointId = endpointId,
                            peerName = peerName,
                            sourcePhase = MeshHandshakePhase.HEALTH_MONITOR
                        )
                    }
                }
            }
        }
    }

    private fun buildExplicitAckString(payloadId: String): String {
        val json = JSONObject()
        json.put("type", ACK_PAYLOAD_PREFIX)
        json.put("payloadId", payloadId)
        json.put("receiverDeviceName", _currentDeviceName.value)
        json.put("timestamp", System.currentTimeMillis())
        return "$ACK_PAYLOAD_PREFIX:${json}"
    }

    private fun parseExplicitAckString(raw: String, endpointId: String): DeliveryAckEvent? {
        if (!raw.startsWith(ACK_PAYLOAD_PREFIX)) return null
        val fallbackPeerName = endpointNamesCache[endpointId]
            ?: _connectedPeers.value[endpointId]
            ?: "Peer Register"
        val suffix = raw.removePrefix(ACK_PAYLOAD_PREFIX).removePrefix(":").trim()
        if (suffix.isEmpty()) {
            return DeliveryAckEvent(
                endpointId = endpointId,
                peerName = fallbackPeerName,
                payloadId = ""
            )
        }
        return try {
            if (suffix.startsWith("{")) {
                val json = JSONObject(suffix)
                val payloadId = json.optString("payloadId", "")
                val peerName = json.optString("receiverDeviceName", fallbackPeerName).ifBlank { fallbackPeerName }
                val ts = json.optLong("timestamp", System.currentTimeMillis())
                DeliveryAckEvent(
                    endpointId = endpointId,
                    peerName = peerName,
                    payloadId = payloadId,
                    timestamp = ts
                )
            } else {
                val parts = suffix.split(":", limit = 2)
                val payloadId = parts.getOrNull(0).orEmpty()
                val peerName = parts.getOrNull(1)?.takeIf { it.isNotBlank() } ?: fallbackPeerName
                DeliveryAckEvent(
                    endpointId = endpointId,
                    peerName = peerName,
                    payloadId = payloadId
                )
            }
        } catch (_: Exception) {
            DeliveryAckEvent(
                endpointId = endpointId,
                peerName = fallbackPeerName,
                payloadId = ""
            )
        }
    }

    private fun sendExplicitDeliveryAck(endpointId: String, payloadId: String, attempt: Int = 1) {
        try {
            val client = getConnectionsClientSafely() ?: return
            val ackStr = buildExplicitAckString(payloadId)
            val ackPayload = Payload.fromBytes(ackStr.toByteArray(Charsets.UTF_8))
            client.sendPayload(endpointId, ackPayload)
                .addOnSuccessListener {
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.INFO,
                        phase = MeshHandshakePhase.PAYLOAD_ACK,
                        endpointId = endpointId,
                        message = "Sent explicit ACK for payloadId=$payloadId"
                    )
                }
                .addOnFailureListener { e ->
                    val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ERROR
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.WARN,
                        phase = MeshHandshakePhase.PAYLOAD_ACK,
                        endpointId = endpointId,
                        statusCode = code,
                        message = "Failed sending explicit ACK (attempt $attempt) for payloadId=$payloadId: ${e.message}",
                        throwable = e
                    )
                    if (attempt < 2 && _isMeshActive.value) {
                        coroutineScope.launch {
                            delay(350L)
                            sendExplicitDeliveryAck(endpointId, payloadId, attempt + 1)
                        }
                    }
                }
        } catch (t: Throwable) {
            AppLog.e(TAG, "Exception sending explicit ACK to $endpointId", t)
        }
    }

    private fun handleReceivedAck(ackEvent: DeliveryAckEvent) {
        val endpointId = ackEvent.endpointId
        val peerName = ackEvent.peerName
        if (peerName.isNotBlank() && peerName != "Peer Register") {
            endpointNamesCache[endpointId] = peerName
        }

        var rttMs: Long? = null
        if (ackEvent.payloadId.isNotBlank()) {
            val key = deliveryKey(endpointId, ackEvent.payloadId)
            pendingAckTimeoutJobs.remove(key)?.cancel()
            val removed = pendingAckDeliveries.remove(key)
            if (removed != null) {
                rttMs = (System.currentTimeMillis() - removed.sentAtMs).coerceAtLeast(0L)
            }
        } else {
            // Fallback: clear oldest pending delivery for this endpoint
            val matchingKey = pendingAckDeliveries.keys().toList()
                .firstOrNull { it.startsWith("$endpointId|") }
            if (matchingKey != null) {
                pendingAckTimeoutJobs.remove(matchingKey)?.cancel()
                val removed = pendingAckDeliveries.remove(matchingKey)
                if (removed != null) {
                    rttMs = (System.currentTimeMillis() - removed.sentAtMs).coerceAtLeast(0L)
                }
            }
        }

        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.PAYLOAD_ACK,
            endpointId = endpointId,
            peerName = peerName,
            elapsedMs = rttMs,
            message = "Confirmed explicit delivery ACK for payloadId=${ackEvent.payloadId}"
        )
        // If this ACK belongs to a beam that we relayed as Hub, forward ACK back to originating spoke
        if (ackEvent.payloadId.isNotBlank()) {
            val relayKey = "$endpointId|${ackEvent.payloadId}"
            val originSpokeId = relayOriginMap.remove(relayKey)
            if (originSpokeId != null && directPhysicalPeers.containsKey(originSpokeId)) {
                val ackJson = JSONObject().apply {
                    put("fromEndpointId", endpointId)
                    put("payloadId", ackEvent.payloadId)
                    put("peerName", peerName)
                }
                val wire = "$HUB_RELAY_ACK_PREFIX$ackJson"
                try {
                    getConnectionsClientSafely()?.sendPayload(originSpokeId, Payload.fromBytes(wire.toByteArray(Charsets.UTF_8)))
                } catch (_: Throwable) {
                }
            }
        }
        _deliveryAckDetails.tryEmit(ackEvent)
        _ackEvents.tryEmit(endpointId to peerName)
    }

    private fun scheduleAckTimeoutCheck(key: String) {
        pendingAckTimeoutJobs.remove(key)?.cancel()
        val job = coroutineScope.launch {
            delay(ACK_TIMEOUT_MS)
            val pending = pendingAckDeliveries[key] ?: return@launch
            if (!_isMeshActive.value) {
                pendingAckDeliveries.remove(key)
                pendingAckTimeoutJobs.remove(key)
                return@launch
            }
            if (pending.attempt <= MAX_ACK_RETRIES) {
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.WARN,
                    phase = MeshHandshakePhase.PAYLOAD_ACK,
                    endpointId = pending.endpointId,
                    message = "ACK timeout (${ACK_TIMEOUT_MS}ms) for payload ${pending.payload.payloadId}; retrying (attempt ${pending.attempt + 1}/$MAX_ACK_RETRIES)"
                )
                if (_connectedPeers.value.containsKey(pending.endpointId)) {
                    transmitPayloadInternal(
                        endpointId = pending.endpointId,
                        payload = pending.payload,
                        attempt = pending.attempt + 1,
                        onResult = pending.onResult
                    )
                } else {
                    // Peer temporarily disconnected during high-traffic beaming; trigger reconnect
                    // and keep pending delivery queued so it flushes on reconnect.
                    retryConnectionWithBackoff(
                        endpointId = pending.endpointId,
                        reasonStatusCode = ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR,
                        diagnosticReason = "ACK timeout while peer disconnected"
                    )
                }
            } else {
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.ERROR,
                    phase = MeshHandshakePhase.PAYLOAD_ACK,
                    endpointId = pending.endpointId,
                    message = "Exhausted ACK retries ($MAX_ACK_RETRIES) for payload ${pending.payload.payloadId}"
                )
                pendingAckDeliveries.remove(key)
                pendingAckTimeoutJobs.remove(key)
            }
        }
        pendingAckTimeoutJobs[key] = job
    }

    private fun flushPendingPayloadsForEndpoint(endpointId: String) {
        val pendingForPeer = pendingAckDeliveries.entries
            .filter { it.value.endpointId == endpointId }
            .sortedBy { it.value.sentAtMs }
        if (pendingForPeer.isEmpty()) return

        coroutineScope.launch {
            val remainingStabilizationMs = getRemainingSocketStabilizationMs(endpointId)
            if (remainingStabilizationMs > 0L) {
                delay(remainingStabilizationMs)
            }
            for ((key, pending) in pendingForPeer) {
                if (!_isMeshActive.value || !_connectedPeers.value.containsKey(endpointId)) break
                if (pendingAckDeliveries.containsKey(key)) {
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.INFO,
                        phase = MeshHandshakePhase.PAYLOAD_ACK,
                        endpointId = endpointId,
                        message = "Flushing queued payload ${pending.payload.payloadId} after reconnect"
                    )
                    transmitPayloadInternal(
                        endpointId = endpointId,
                        payload = pending.payload,
                        attempt = pending.attempt + 1,
                        onResult = pending.onResult
                    )
                    delay(80L)
                }
            }
        }
    }

    private val recentReceivedPayloadKeys = LinkedHashSet<String>()

    private fun loadReceivedBeamHistoryFromPrefs(): List<SharedBarcodePayload> {
        val raw = prefs.getString("received_beam_history_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<SharedBarcodePayload>()
            for (i in 0 until arr.length()) {
                val itemJson = arr.optString(i, "")
                if (itemJson.isNotBlank()) {
                    SharedBarcodePayload.fromJson(itemJson)?.let { parsed ->
                        if (!parsed.restrictSavingAndScreenshots) {
                            result.add(parsed)
                        }
                    }
                }
            }
            result.take(MAX_RECEIVED_BEAM_HISTORY)
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveReceivedBeamHistoryToPrefs(list: List<SharedBarcodePayload>) {
        try {
            val arr = JSONArray()
            list.filterNot { it.restrictSavingAndScreenshots }.take(MAX_RECEIVED_BEAM_HISTORY).forEach { arr.put(it.toJson()) }
            prefs.edit().putString("received_beam_history_v1", arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun loadPendingIncomingQueueFromPrefs(): List<SharedBarcodePayload> {
        val raw = prefs.getString("pending_incoming_beam_queue_v1", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<SharedBarcodePayload>()
            for (i in 0 until arr.length()) {
                val itemJson = arr.optString(i, "")
                if (itemJson.isNotBlank()) {
                    SharedBarcodePayload.fromJson(itemJson)?.let { parsed ->
                        result.add(parsed)
                    }
                }
            }
            result.sortedBy { it.timestamp }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePendingIncomingQueueToPrefs(list: List<SharedBarcodePayload>) {
        try {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJson()) }
            prefs.edit().putString("pending_incoming_beam_queue_v1", arr.toString()).apply()
        } catch (_: Exception) {
        }
    }

    private fun isSamePayload(a: SharedBarcodePayload, b: SharedBarcodePayload): Boolean {
        return (a.payloadId.isNotBlank() && b.payloadId.isNotBlank() && a.payloadId == b.payloadId) ||
            (a.timestamp == b.timestamp &&
                a.barcode == b.barcode &&
                a.name == b.name &&
                a.senderDeviceName == b.senderDeviceName)
    }

    @Synchronized
    internal fun enqueueAndRecordIncomingPayload(payload: SharedBarcodePayload, requireMeshActive: Boolean = true): Boolean {
        if (requireMeshActive && !_isMeshActive.value) return false

        val dedupKey = payload.payloadId.ifBlank {
            "${payload.timestamp}_${payload.barcode}_${payload.name}_${payload.senderDeviceName}"
        }
        val existingHistory = _receivedBeamHistory.value
        val alreadyInQueue = _pendingIncomingQueue.value.any { isSamePayload(it, payload) }
        val alreadyReceived = recentReceivedPayloadKeys.contains(dedupKey) ||
            alreadyInQueue ||
            existingHistory.any { isSamePayload(it, payload) }
        if (alreadyReceived) {
            // Deduplicate retried payload transmissions when an earlier ACK was lost in transit
            return false
        }

        recentReceivedPayloadKeys.add(dedupKey)
        if (recentReceivedPayloadKeys.size > 200) {
            val first = recentReceivedPayloadKeys.firstOrNull()
            if (first != null) recentReceivedPayloadKeys.remove(first)
        }

        if (!payload.restrictSavingAndScreenshots) {
            val updatedHistory = (listOf(payload) + existingHistory).take(MAX_RECEIVED_BEAM_HISTORY)
            _receivedBeamHistory.value = updatedHistory
            saveReceivedBeamHistoryToPrefs(updatedHistory)
        }

        // Order strictly by sent timestamp ascending so multiple received barcodes appear in the exact order sent
        val updatedQueue = (_pendingIncomingQueue.value + payload).sortedBy { it.timestamp }
        _pendingIncomingQueue.value = updatedQueue
        savePendingIncomingQueueToPrefs(updatedQueue)

        ScanSoundPlayer.playBeamReceived()

        if (BeamNotificationHelper.shouldShowBackgroundOrLockScreenNotification(appContext)) {
            BeamNotificationHelper.showIncomingBeamNotification(
                context = appContext,
                payload = payload,
                queuedCount = updatedQueue.size
            )
        }
        return true
    }

    @Synchronized
    fun popPendingIncomingPayload(): SharedBarcodePayload? {
        val current = _pendingIncomingQueue.value
        if (current.isEmpty()) return null
        val head = current.first()
        val updated = current.drop(1)
        _pendingIncomingQueue.value = updated
        savePendingIncomingQueueToPrefs(updated)
        return head
    }

    @Synchronized
    fun removePendingIncomingPayload(payload: SharedBarcodePayload): SharedBarcodePayload? {
        val current = _pendingIncomingQueue.value
        val matchIndex = current.indexOfFirst { isSamePayload(it, payload) }
        if (matchIndex < 0) return null
        val removed = current[matchIndex]
        val updated = current.toMutableList().also { it.removeAt(matchIndex) }
        _pendingIncomingQueue.value = updated
        savePendingIncomingQueueToPrefs(updated)
        if (updated.isEmpty()) {
            BeamNotificationHelper.cancelAllBeamNotifications(appContext)
        }
        return removed
    }

    @Synchronized
    fun clearPendingIncomingQueue() {
        _pendingIncomingQueue.value = emptyList()
        savePendingIncomingQueueToPrefs(emptyList())
        BeamNotificationHelper.cancelAllBeamNotifications(appContext)
    }

    @Synchronized
    fun reopenHistoryPayload(payload: SharedBarcodePayload) {
        val current = _pendingIncomingQueue.value
        if (current.firstOrNull()?.let { isSamePayload(it, payload) } != true) {
            val updated = listOf(payload) + current.filterNot { isSamePayload(it, payload) }
            _pendingIncomingQueue.value = updated
            savePendingIncomingQueueToPrefs(updated)
        }
    }

    @Synchronized
    fun deleteReceivedHistoryItem(payload: SharedBarcodePayload) {
        val updated = _receivedBeamHistory.value.filterNot {
            it.timestamp == payload.timestamp &&
                it.barcode == payload.barcode &&
                it.name == payload.name &&
                it.senderDeviceName == payload.senderDeviceName
        }
        _receivedBeamHistory.value = updated
        saveReceivedBeamHistoryToPrefs(updated)
    }

    @Synchronized
    fun clearReceivedBeamHistory() {
        _receivedBeamHistory.value = emptyList()
        saveReceivedBeamHistoryToPrefs(emptyList())
    }

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (!_isMeshActive.value) return
            lastPeerContactTimestampMs[endpointId] = System.currentTimeMillis()
            missedHeartbeatPings.remove(endpointId)
            try {
                if (payload.type == Payload.Type.FILE) {
                    val peerName = endpointNamesCache[endpointId] ?: directPhysicalPeers[endpointId] ?: "Peer Register"
                    incomingFilePayloads[payload.id] = endpointId to payload
                    activeBulkTransferEndpoints.add(endpointId)
                    val expectedKind = incomingExpectedFileKinds[payload.id]
                    if (expectedKind != FILE_KIND_CONTROL) {
                        incomingFileLastBytes.remove(payload.id)
                        _incomingSyncTransferProgress.value = IncomingSyncTransferProgress(
                            payloadId = payload.id,
                            senderDeviceName = peerName,
                            isReceiving = true,
                            bytesTransferred = 0L,
                            totalBytes = 0L,
                            isUnpacking = false,
                            statusMessage = "Receiving sync from $peerName…"
                        )
                    }
                    return
                }
                if (payload.type == Payload.Type.BYTES) {
                    val bytes = payload.asBytes() ?: return
                    val payloadStr = String(bytes, Charsets.UTF_8)

                    // -1. Handle room/store authentication, ban notices, ban sync, and store code rotation
                    if (payloadStr.startsWith(MESH_AUTH_PREFIX)) {
                        handleIncomingMeshAuth(endpointId, payloadStr)
                        return
                    }
                    if (payloadStr.startsWith(MESH_BANNED_PREFIX)) {
                        _meshBannerEvents.tryEmit("You were removed from this store network by Admin.")
                        pruneDeadEndpointState(endpointId, disconnectGms = true)
                        return
                    }
                    if (payloadStr.startsWith(ADMIN_BAN_SYNC_PREFIX)) {
                        handleIncomingAdminBanSync(payloadStr)
                        return
                    }
                    if (payloadStr.startsWith(STORE_CODE_ROTATE_PREFIX)) {
                        handleIncomingStoreCodeRotate(payloadStr)
                        return
                    }

                    // 0. Check if this payload is a lightweight keep-alive heartbeat ping/pong
                    if (payloadStr.startsWith(HEARTBEAT_PING_PREFIX)) {
                        updatePeerIdentityFromHeartbeat(endpointId, payloadStr, HEARTBEAT_PING_PREFIX)
                        sendHeartbeatFrame(endpointId, isPong = true)
                        return
                    }
                    if (payloadStr.startsWith(HEARTBEAT_PONG_PREFIX)) {
                        updatePeerIdentityFromHeartbeat(endpointId, payloadStr, HEARTBEAT_PONG_PREFIX)
                        return
                    }

                    // 0.5 Smart P2P_STAR Hub roster / relay / yield frames
                    if (payloadStr.startsWith(HUB_ROSTER_PREFIX)) {
                        handleIncomingHubRoster(endpointId, payloadStr)
                        return
                    }
                    if (payloadStr.startsWith(HUB_RELAY_BEAM_PREFIX)) {
                        handleIncomingHubRelayBeam(endpointId, payloadStr)
                        return
                    }
                    if (payloadStr.startsWith(HUB_RELAY_ACK_PREFIX)) {
                        handleIncomingHubRelayAck(endpointId, payloadStr)
                        return
                    }
                    if (payloadStr.startsWith(HUB_RELAY_MAINT_PREFIX)) {
                        handleIncomingHubRelayMaint(endpointId, payloadStr)
                        return
                    }
                    if (payloadStr.startsWith(HUB_RELAY_MAINT_ACK_PREFIX)) {
                        handleIncomingHubRelayMaintAck(endpointId, payloadStr)
                        return
                    }
                    if (payloadStr.startsWith(HUB_YIELD_TO_ADMIN_PREFIX)) {
                        handleIncomingYieldToAdmin(endpointId)
                        return
                    }

                    if (!directPhysicalPeers.containsKey(endpointId)) {
                        markPeerConnected(endpointId)
                    }

                    // 1. Check if this payload is an explicit ACK confirmation from a peer
                    val ackEvent = parseExplicitAckString(payloadStr, endpointId)
                    if (ackEvent != null) {
                        handleReceivedAck(ackEvent)
                        return
                    }

                    // 2. Check if this payload is a differential catalog sync message
                    if (payloadStr.startsWith(SYNC_PAYLOAD_PREFIX)) {
                        handleIncomingCatalogSyncMessage(endpointId, payloadStr)
                        return
                    }

                    // 2.5 Check if this payload is an analytics statistics sync message
                    if (payloadStr.startsWith(STATS_SYNC_PAYLOAD_PREFIX)) {
                        val content = payloadStr.removePrefix(STATS_SYNC_PAYLOAD_PREFIX)
                        onIncomingStatsSyncPayload?.invoke(endpointId, content)
                        return
                    }

                    // 2.7 Check if this payload is an Admin Remote Maintenance Command
                    if (payloadStr.startsWith(MAINTENANCE_COMMAND_PREFIX)) {
                        handleIncomingMaintenanceCommand(endpointId, payloadStr)
                        return
                    }

                    // 2.8 Check if this payload is an Admin Remote Maintenance ACK
                    if (payloadStr.startsWith(MAINTENANCE_ACK_PREFIX)) {
                        handleIncomingMaintenanceAck(endpointId, payloadStr)
                        return
                    }

                    // 2.9 Check if this payload is an Admin Maintenance Sync Status signal (QUEUED/START/DONE/CANCEL)
                    if (payloadStr.startsWith(MAINTENANCE_SYNC_STATUS_PREFIX)) {
                        handleIncomingMaintenanceSyncStatus(endpointId, payloadStr)
                        return
                    }

                    // 3. Parse incoming barcode / message payload
                    val parsed = SharedBarcodePayload.fromJson(payloadStr)
                    if (parsed != null && (parsed.barcode.isNotBlank() || parsed.name.isNotBlank() || parsed.notes.isNotBlank())) {
                        if (parsed.senderDeviceName.isNotBlank() && parsed.senderDeviceName != "Peer Register") {
                            endpointNamesCache[endpointId] = parsed.senderDeviceName
                            if (_connectedPeers.value[endpointId] != parsed.senderDeviceName) {
                                val updated = _connectedPeers.value.toMutableMap()
                                updated[endpointId] = parsed.senderDeviceName
                                _connectedPeers.value = updated
                            }
                        }
                        val peerName = endpointNamesCache[endpointId] ?: _connectedPeers.value[endpointId] ?: "Peer Register"
                        val isVerifiedAdminSender = _roomConfig.value.isManagedStore && verifiedAdminEndpoints[endpointId] == true
                        val itemWithSender = parsed.copy(
                            senderDeviceName = parsed.senderDeviceName.ifBlank { peerName },
                            // Enforce View-Only restriction strictly for verified Managed Store Admins
                            restrictSavingAndScreenshots = parsed.restrictSavingAndScreenshots && isVerifiedAdminSender
                        )

                        // Always return explicit delivery ACK immediately (even if duplicate retry)
                        sendExplicitDeliveryAck(endpointId, itemWithSender.payloadId)

                        val isNewPayload = enqueueAndRecordIncomingPayload(itemWithSender)
                        if (isNewPayload) {
                            _incomingPayloadEvents.tryEmit(itemWithSender)
                        }
                    }
                }
            } catch (t: Throwable) {
                AppLog.e(TAG, "Error processing incoming payload from $endpointId", t)
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {
            try {
                // Any active progress/completion proves the link is alive (prevents false drops during Wi-Fi Direct upgrades)
                if (update.status == PayloadTransferUpdate.Status.IN_PROGRESS ||
                    update.status == PayloadTransferUpdate.Status.SUCCESS
                ) {
                    lastPeerContactTimestampMs[endpointId] = System.currentTimeMillis()
                    missedHeartbeatPings.remove(endpointId)
                }

                // 0A. Outgoing FILE payload (Sync V2 archive or oversized control JSON)
                val outFileMeta = outgoingFilePayloads[update.payloadId]
                if (outFileMeta != null) {
                    handleOutgoingFileTransferUpdate(outFileMeta, update)
                    return
                }

                // 0B. Incoming FILE payload (Sync V2 archive or oversized control JSON)
                val inFileEntry = incomingFilePayloads[update.payloadId]
                if (inFileEntry != null) {
                    handleIncomingFileTransferUpdate(update.payloadId, inFileEntry.first, inFileEntry.second, update)
                    return
                }

                // 1. Handle catalog / wireless / unified sync payload transfer updates & auto-retries
                val syncTransfer = outgoingSyncPayloadMap[update.payloadId]
                if (syncTransfer != null) {
                    when (update.status) {
                        PayloadTransferUpdate.Status.SUCCESS -> {
                            outgoingSyncPayloadMap.remove(update.payloadId)
                            handleSyncPayloadTransferSuccess(
                                endpointId = syncTransfer.endpointId,
                                payloadId = update.payloadId,
                                json = syncTransfer.json
                            )
                        }
                        PayloadTransferUpdate.Status.FAILURE,
                        PayloadTransferUpdate.Status.CANCELED -> {
                            outgoingSyncPayloadMap.remove(update.payloadId)
                            handleSyncPayloadTransferFailure(
                                endpointId = syncTransfer.endpointId,
                                json = syncTransfer.json,
                                attempt = syncTransfer.attempt,
                                onSendFailure = syncTransfer.onSendFailure,
                                reason = "PayloadTransferUpdate status=${update.status}"
                            )
                        }
                        else -> Unit
                    }
                    return
                }

                // 2. Handle barcode payload transfer updates & auto-retries
                val deliveryKey = outgoingNearbyPayloadMap[update.payloadId] ?: return
                when (update.status) {
                    PayloadTransferUpdate.Status.SUCCESS -> {
                        outgoingNearbyPayloadMap.remove(update.payloadId)
                    }
                    PayloadTransferUpdate.Status.FAILURE,
                    PayloadTransferUpdate.Status.CANCELED -> {
                        outgoingNearbyPayloadMap.remove(update.payloadId)
                        val pending = pendingAckDeliveries[deliveryKey] ?: return
                        if (pending.attempt <= MAX_ACK_RETRIES && _isMeshActive.value) {
                            emitDiagnosticLog(
                                level = DiagnosticLogLevel.WARN,
                                phase = MeshHandshakePhase.PAYLOAD_ACK,
                                endpointId = endpointId,
                                message = "Payload transfer status=${update.status} for ${pending.payload.payloadId}; scheduling immediate retry (${pending.attempt}/$MAX_ACK_RETRIES)"
                            )
                            coroutineScope.launch {
                                delay(300L)
                                if (_connectedPeers.value.containsKey(endpointId)) {
                                    transmitPayloadInternal(
                                        endpointId = endpointId,
                                        payload = pending.payload,
                                        attempt = pending.attempt + 1,
                                        onResult = pending.onResult
                                    )
                                } else {
                                    retryConnectionWithBackoff(
                                        endpointId = endpointId,
                                        reasonStatusCode = ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR,
                                        diagnosticReason = "Payload transfer failed while peer disconnected"
                                    )
                                }
                            }
                        } else {
                            pendingAckTimeoutJobs.remove(deliveryKey)?.cancel()
                            pendingAckDeliveries.remove(deliveryKey)
                            emitDiagnosticLog(
                                level = DiagnosticLogLevel.ERROR,
                                phase = MeshHandshakePhase.PAYLOAD_ACK,
                                endpointId = endpointId,
                                message = "Payload transfer failed after $MAX_ACK_RETRIES retries for ${pending.payload.payloadId} (status=${update.status})"
                            )
                            pending.onResult(false)
                        }
                    }
                    else -> Unit
                }
            } catch (t: Throwable) {
                AppLog.e(TAG, "Error in onPayloadTransferUpdate for $endpointId", t)
            }
        }
    }

    private fun markPeerConnected(endpointId: String, statusCode: Int = ConnectionsStatusCodes.STATUS_OK) {
        val elapsedHandshakeMs = cancelHandshakeWatchdog(endpointId)
        pendingInitiationJobs.remove(endpointId)?.cancel()
        connectingEndpoints.remove(endpointId)
        reconnectRetryCount.remove(endpointId)
        reconnectJobs.remove(endpointId)?.cancel()
        missedHeartbeatPings.remove(endpointId)

        val rawPeerName = endpointNamesCache[endpointId]
            ?: discoveredEndpoints[endpointId]
            ?: _connectedPeers.value[endpointId]
            ?: "Register"
        val (peerName, parsedToken) = parsePeerEndpointIdentity(rawPeerName)
        val peerToken = endpointNodeTokens[endpointId] ?: parsedToken
        if (peerToken != null) {
            endpointNodeTokens[endpointId] = peerToken
        }

        if (isSelfEndpoint(endpointId, peerName, peerToken)) {
            evictSingleStaleEndpoint(endpointId, disconnectGms = true)
            return
        }

        val wasAlreadyConnected = directPhysicalPeers.containsKey(endpointId) ||
            directPhysicalPeers.values.any { it.equals(peerName, ignoreCase = true) }

        // Evict any older/duplicate endpointIds representing this same physical peer device
        evictDuplicatePeerEndpoints(
            keepEndpointId = endpointId,
            cleanPeerName = peerName,
            peerNodeToken = peerToken,
            keepOnlyIfNotConnected = false
        )

        val nowMs = System.currentTimeMillis()
        endpointNamesCache[endpointId] = peerName
        if (discoveredEndpoints.containsKey(endpointId)) {
            discoveredEndpoints[endpointId] = peerName
        }
        lastPeerContactTimestampMs[endpointId] = nowMs
        peerConnectedTimestampMs[endpointId] = nowMs
        directPhysicalPeers[endpointId] = peerName
        syncConnectedPeersSnapshot()

        // Smart P2P_STAR post-connect role transition
        val wasIncoming = pendingIncomingConnectionRole.remove(endpointId) ?: _isLocalAdminMode.value
        val remoteRole = endpointRoles[endpointId] ?: PeerNodeRole.LEGACY
        if (!wasIncoming || (!_isLocalAdminMode.value && remoteRole == PeerNodeRole.ADMIN)) {
            localStarRole = LocalStarRole.CONNECTED_SPOKE
            peerFallbackAdvJob?.cancel()
            peerFallbackAdvJob = null
            // Connected Spoke stops advertising/discovering to keep the star topology clean and radio quiet
            try {
                getConnectionsClientSafely()?.stopAdvertising()
            } catch (_: Throwable) {
            }
            _isAdvertising.value = false
            isAdvertisingStartInFlight = false
            try {
                getConnectionsClientSafely()?.stopDiscovery()
            } catch (_: Throwable) {
            }
            _isDiscovering.value = false
            isDiscoveryStartInFlight = false
        } else {
            localStarRole = if (_isLocalAdminMode.value) LocalStarRole.ADMIN_HUB else LocalStarRole.TEMP_PEER_HUB
            peerFallbackAdvJob?.cancel()
            peerFallbackAdvJob = null
            // Hub keeps advertising for additional spokes (2nd receiver), stops discovery once a non-admin spoke joins
            if (remoteRole != PeerNodeRole.ADMIN && (_isDiscovering.value || isDiscoveryStartInFlight)) {
                try {
                    getConnectionsClientSafely()?.stopDiscovery()
                } catch (_: Throwable) {
                }
                _isDiscovering.value = false
                isDiscoveryStartInFlight = false
            }
            broadcastHubRosterToSpokes()
        }

        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.CONNECTED,
            endpointId = endpointId,
            peerName = peerName,
            statusCode = statusCode,
            handshakeState = EndpointHandshakeState.CONNECTED,
            elapsedMs = elapsedHandshakeMs,
            message = "Peer reached Connected state (role=$localStarRole, active peers=${_connectedPeers.value.size}); stabilizing socket (${SOCKET_STABILIZATION_DELAY_MS}ms)"
        )

        if (isPeerTokenOrNameBanned(peerName, peerToken)) {
            sendBannedNoticeAndDisconnect(endpointId)
            return
        }

        if (!wasAlreadyConnected) {
            ScanSoundPlayer.playRegisterFoundSound()
        }

        val knownOriginDeviceId = getEndpointOriginDeviceId(endpointId).orEmpty()
        socketStabilizationJobs.remove(endpointId)?.cancel()
        val stabilizationJob = coroutineScope.launch {
            delay(SOCKET_STABILIZATION_DELAY_MS)
            if (!_isMeshActive.value || !_connectedPeers.value.containsKey(endpointId)) return@launch

            sendMeshAuthFrame(endpointId)
            sendHeartbeatFrame(endpointId, isPong = false)
            flushPendingPayloadsForEndpoint(endpointId)
            flushPendingMaintenanceCommandsForEndpoint(endpointId)
            onPeerConnectedListener?.invoke(
                endpointId,
                getEndpointOriginDeviceId(endpointId) ?: knownOriginDeviceId
            )
        }
        socketStabilizationJobs[endpointId] = stabilizationJob
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, connectionInfo: ConnectionInfo) {
            if (!_isMeshActive.value) {
                try {
                    getConnectionsClientSafely()?.rejectConnection(endpointId)
                } catch (_: Throwable) {
                }
                evictSingleStaleEndpoint(endpointId, disconnectGms = true)
                return
            }

            val rawName = connectionInfo.endpointName.ifBlank {
                endpointNamesCache[endpointId] ?: "Register"
            }
            val (peerName, parsedToken) = parsePeerEndpointIdentity(rawName)
            val parsedRole = parsePeerEndpointRole(rawName)
            if (parsedRole != PeerNodeRole.LEGACY) {
                endpointRoles[endpointId] = parsedRole
            }
            val peerToken = parsedToken ?: endpointNodeTokens[endpointId]
            if (peerToken != null) {
                endpointNodeTokens[endpointId] = peerToken
            }

            // Block self-connection if this device sees its own advertisement or loopback
            if (isSelfEndpoint(endpointId, peerName, peerToken)) {
                try {
                    getConnectionsClientSafely()?.rejectConnection(endpointId)
                } catch (_: Throwable) {
                }
                evictSingleStaleEndpoint(endpointId, disconnectGms = true)
                return
            }

            // Immediately reject banned peers at connection initiation on Store Admin
            if (isPeerTokenOrNameBanned(peerName, peerToken)) {
                try {
                    getConnectionsClientSafely()?.rejectConnection(endpointId)
                } catch (_: Throwable) {
                }
                evictSingleStaleEndpoint(endpointId, disconnectGms = true)
                return
            }

            // Strictly preserve P2P_STAR topology: a connected Spoke or a node with an active outgoing
            // requestConnection() must not simultaneously accept an incoming Hub connection.
            if (connectionInfo.isIncomingConnection) {
                val hasActiveOutgoingDial = connectingEndpoints.any {
                    it != endpointId && pendingIncomingConnectionRole[it] == false
                }
                if ((localStarRole == LocalStarRole.CONNECTED_SPOKE && directPhysicalPeers.isNotEmpty()) ||
                    hasActiveOutgoingDial
                ) {
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.INFO,
                        phase = MeshHandshakePhase.CONNECTION_INITIATED,
                        endpointId = endpointId,
                        peerName = peerName,
                        message = "Rejecting incoming connection to preserve P2P_STAR spoke topology (role=$localStarRole, activeOutgoing=$hasActiveOutgoingDial)"
                    )
                    try {
                        getConnectionsClientSafely()?.rejectConnection(endpointId)
                    } catch (_: Throwable) {
                    }
                    return
                }
            }

            pendingIncomingConnectionRole[endpointId] = connectionInfo.isIncomingConnection

            // Evict any stale endpointIds for the same peer device so it never appears twice
            evictDuplicatePeerEndpoints(
                keepEndpointId = endpointId,
                cleanPeerName = peerName,
                peerNodeToken = peerToken,
                keepOnlyIfNotConnected = false
            )

            endpointNamesCache[endpointId] = peerName
            if (discoveredEndpoints.containsKey(endpointId)) {
                discoveredEndpoints[endpointId] = peerName
            }

            // Cancel any pending tie-break wait or retry jobs since handshake is now actively initiated
            pendingInitiationJobs.remove(endpointId)?.cancel()
            reconnectJobs.remove(endpointId)?.cancel()
            connectingEndpoints.add(endpointId)

            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.CONNECTION_INITIATED,
                endpointId = endpointId,
                peerName = peerName,
                handshakeState = EndpointHandshakeState.CONNECTION_INITIATED,
                message = "onConnectionInitiated (incoming=${connectionInfo.isIncomingConnection}, authDigits=${connectionInfo.authenticationDigits}); auto-accepting P2P_CLUSTER connection"
            )

            // Refresh handshake watchdog for the ACCEPT_CONNECTION -> onConnectionResult phase
            scheduleHandshakeWatchdog(
                endpointId = endpointId,
                phase = MeshHandshakePhase.ACCEPT_CONNECTION,
                state = EndpointHandshakeState.ACCEPTING_CONNECTION
            )

            // Auto-accept connection immediately from discovered peers in P2P_CLUSTER mesh
            try {
                val client = getConnectionsClientSafely()
                if (client != null) {
                    updateEndpointHandshakeState(endpointId, EndpointHandshakeState.ACCEPTING_CONNECTION)
                    client.acceptConnection(endpointId, payloadCallback)
                        .addOnSuccessListener {
                            emitDiagnosticLog(
                                level = DiagnosticLogLevel.INFO,
                                phase = MeshHandshakePhase.ACCEPT_CONNECTION,
                                endpointId = endpointId,
                                peerName = peerName,
                                handshakeState = EndpointHandshakeState.ACCEPTING_CONNECTION,
                                message = "acceptConnection() call succeeded; awaiting onConnectionResult"
                            )
                        }
                        .addOnFailureListener { e ->
                            cancelHandshakeWatchdog(endpointId)
                            connectingEndpoints.remove(endpointId)
                            val statusCode = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ERROR
                            if (statusCode == ConnectionsStatusCodes.STATUS_ALREADY_CONNECTED_TO_ENDPOINT) {
                                emitDiagnosticLog(
                                    level = DiagnosticLogLevel.INFO,
                                    phase = MeshHandshakePhase.ACCEPT_CONNECTION,
                                    endpointId = endpointId,
                                    peerName = peerName,
                                    statusCode = statusCode,
                                    message = "Endpoint already connected during acceptConnection; marking Connected"
                                )
                                markPeerConnected(endpointId, statusCode)
                            } else {
                                emitDiagnosticLog(
                                    level = DiagnosticLogLevel.WARN,
                                    phase = MeshHandshakePhase.ACCEPT_CONNECTION,
                                    endpointId = endpointId,
                                    peerName = peerName,
                                    statusCode = statusCode,
                                    message = "acceptConnection() failed: ${e.message}",
                                    throwable = e
                                )
                                retryConnectionWithBackoff(
                                    endpointId = endpointId,
                                    reasonStatusCode = statusCode,
                                    diagnosticReason = "acceptConnection failure"
                                )
                            }
                        }
                } else {
                    cancelHandshakeWatchdog(endpointId)
                    connectingEndpoints.remove(endpointId)
                }
            } catch (t: Throwable) {
                cancelHandshakeWatchdog(endpointId)
                connectingEndpoints.remove(endpointId)
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.ERROR,
                    phase = MeshHandshakePhase.ACCEPT_CONNECTION,
                    endpointId = endpointId,
                    peerName = peerName,
                    statusCode = ConnectionsStatusCodes.STATUS_ERROR,
                    message = "Exception in acceptConnection: ${t.message}",
                    throwable = t
                )
                retryConnectionWithBackoff(
                    endpointId = endpointId,
                    reasonStatusCode = ConnectionsStatusCodes.STATUS_ERROR,
                    diagnosticReason = "acceptConnection exception"
                )
            }
        }

        override fun onConnectionResult(endpointId: String, resolution: ConnectionResolution) {
            connectingEndpoints.remove(endpointId)
            pendingInitiationJobs.remove(endpointId)?.cancel()
            val statusCode = resolution.status.statusCode
            val peerName = endpointNamesCache[endpointId] ?: discoveredEndpoints[endpointId] ?: "Register"

            when (statusCode) {
                ConnectionsStatusCodes.STATUS_OK,
                ConnectionsStatusCodes.STATUS_ALREADY_CONNECTED_TO_ENDPOINT -> {
                    markPeerConnected(endpointId, statusCode)
                }
                ConnectionsStatusCodes.STATUS_CONNECTION_REJECTED,
                ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR,
                STATUS_BLUETOOTH_ERROR_CODE,
                ConnectionsStatusCodes.STATUS_OUT_OF_ORDER_API_CALL,
                ConnectionsStatusCodes.STATUS_ERROR -> {
                    pendingIncomingConnectionRole.remove(endpointId)
                    val elapsedMs = cancelHandshakeWatchdog(endpointId)
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.WARN,
                        phase = MeshHandshakePhase.CONNECTION_RESULT,
                        endpointId = endpointId,
                        peerName = peerName,
                        statusCode = statusCode,
                        handshakeState = EndpointHandshakeState.RETRY_BACKOFF,
                        elapsedMs = elapsedMs,
                        message = "Handshake failed with transient status; cleaning endpoint state and scheduling retry"
                    )
                    if (statusCode == ConnectionsStatusCodes.STATUS_OUT_OF_ORDER_API_CALL) {
                        try {
                            getConnectionsClientSafely()?.disconnectFromEndpoint(endpointId)
                        } catch (_: Throwable) {
                        }
                    }
                    retryConnectionWithBackoff(
                        endpointId = endpointId,
                        reasonStatusCode = statusCode,
                        diagnosticReason = "onConnectionResult(${formatNearbyStatusCode(statusCode)})"
                    )
                }
                ConnectionsStatusCodes.STATUS_ENDPOINT_UNKNOWN -> {
                    pendingIncomingConnectionRole.remove(endpointId)
                    discoveredEndpoints.remove(endpointId)
                    endpointDiscoveredAtMs.remove(endpointId)
                    val elapsedMs = cancelHandshakeWatchdog(endpointId)
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.WARN,
                        phase = MeshHandshakePhase.CONNECTION_RESULT,
                        endpointId = endpointId,
                        peerName = peerName,
                        statusCode = statusCode,
                        handshakeState = EndpointHandshakeState.RETRY_BACKOFF,
                        elapsedMs = elapsedMs,
                        message = "Endpoint unknown during connection resolution; refreshing radio discovery & retrying"
                    )
                    ensureMeshRadioDiscoveryHealthy()
                    retryConnectionWithBackoff(
                        endpointId = endpointId,
                        reasonStatusCode = statusCode,
                        diagnosticReason = "STATUS_ENDPOINT_UNKNOWN"
                    )
                }
                else -> {
                    pendingIncomingConnectionRole.remove(endpointId)
                    val elapsedMs = cancelHandshakeWatchdog(endpointId)
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.WARN,
                        phase = MeshHandshakePhase.CONNECTION_RESULT,
                        endpointId = endpointId,
                        peerName = peerName,
                        statusCode = statusCode,
                        handshakeState = EndpointHandshakeState.RETRY_BACKOFF,
                        elapsedMs = elapsedMs,
                        message = "Connection resolution returned unexpected status; scheduling retry"
                    )
                    retryConnectionWithBackoff(
                        endpointId = endpointId,
                        reasonStatusCode = statusCode,
                        diagnosticReason = "onConnectionResult(status=$statusCode)"
                    )
                }
            }
        }

        override fun onDisconnected(endpointId: String) {
            val wasPeerName = pruneDeadEndpointState(endpointId, disconnectGms = false)

            if (_isMeshActive.value && wasPeerName != null) {
                ScanSoundPlayer.playPeerDisconnectedSound()
            }

            emitDiagnosticLog(
                level = DiagnosticLogLevel.WARN,
                phase = MeshHandshakePhase.DISCONNECTED,
                endpointId = endpointId,
                peerName = wasPeerName,
                handshakeState = EndpointHandshakeState.DISCONNECTED,
                message = "Disconnected from peer (remaining connected=${_connectedPeers.value.size})"
            )

            // Auto-reconnect with exponential backoff if mesh is still active and connection dropped unexpectedly
            if (_isMeshActive.value && wasPeerName != null) {
                retryConnectionWithBackoff(
                    endpointId = endpointId,
                    reasonStatusCode = ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR,
                    diagnosticReason = "Unexpected peer disconnect"
                )
            }
        }
    }

    private fun ensureMeshRadioDiscoveryHealthy() {
        if (!_isMeshActive.value || !hasPhysicalNearbyRadio()) return
        val target = currentStarRadioTarget()
        if (target.shouldAdvertise && !_isAdvertising.value) {
            startAdvertising()
        } else if (!target.shouldAdvertise && (_isAdvertising.value || isAdvertisingStartInFlight)) {
            try {
                getConnectionsClientSafely()?.stopAdvertising()
            } catch (_: Throwable) {
            }
            _isAdvertising.value = false
            isAdvertisingStartInFlight = false
        }
        if (target.shouldDiscover && !_isDiscovering.value) {
            startDiscovery()
        } else if (!target.shouldDiscover && (_isDiscovering.value || isDiscoveryStartInFlight)) {
            try {
                getConnectionsClientSafely()?.stopDiscovery()
            } catch (_: Throwable) {
            }
            _isDiscovering.value = false
            isDiscoveryStartInFlight = false
        }
    }

    /**
     * Actively restarts advertising and discovery so a device that lost range or dropped
     * cleanly rejoins the P2P_STAR mesh while respecting the current star role and power state.
     */
    private fun restartMeshDiscoveryAndAdvertising() {
        if (!_isMeshActive.value) return
        val target = currentStarRadioTarget()
        val canStopAdvertising = directPhysicalPeers.isEmpty()
        if (!hasPhysicalNearbyRadio()) {
            _isAdvertising.value = target.shouldAdvertise || !canStopAdvertising
            _isDiscovering.value = target.shouldDiscover
            return
        }
        try {
            val client = getConnectionsClientSafely()
            if (canStopAdvertising) {
                client?.stopAdvertising()
                _isAdvertising.value = false
                isAdvertisingStartInFlight = false
            }
            client?.stopDiscovery()
            _isDiscovering.value = false
            isDiscoveryStartInFlight = false
        } catch (t: Throwable) {
            AppLog.w(TAG, "Error cycling Nearby radio discovery/advertising", t)
        }
        // Clear stale unconnected discovery IDs so we wait for fresh IDs from onEndpointFound()
        val staleDiscoveryIds = discoveredEndpoints.keys.filter { !directPhysicalPeers.containsKey(it) }
        staleDiscoveryIds.forEach {
            discoveredEndpoints.remove(it)
            endpointDiscoveredAtMs.remove(it)
        }
        if (target.shouldAdvertise && !_isAdvertising.value) {
            startAdvertising()
        }
        if (target.shouldDiscover) {
            startDiscovery()
        }
    }

    /**
     * Executes `client.requestConnection(...)` with `ConnectionOptions.Builder().setLowPower(false).build()`,
     * full diagnostic telemetry, and watchdog protection.
     */
    private fun performRequestConnection(
        endpointId: String,
        peerName: String,
        sourcePhase: MeshHandshakePhase,
        attemptNumber: Int = 1
    ) {
        if (!_isMeshActive.value || _connectedPeers.value.containsKey(endpointId)) {
            connectingEndpoints.remove(endpointId)
            return
        }
        if (!connectingEndpoints.add(endpointId)) {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = sourcePhase,
                endpointId = endpointId,
                peerName = peerName,
                message = "Skipping duplicate requestConnection; handshake already in flight for $endpointId"
            )
            return
        }

        pendingIncomingConnectionRole[endpointId] = false
        handshakeStartTimes[endpointId] = System.currentTimeMillis()
        scheduleHandshakeWatchdog(
            endpointId = endpointId,
            phase = MeshHandshakePhase.REQUEST_CONNECTION,
            state = EndpointHandshakeState.REQUESTING_CONNECTION
        )

        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.REQUEST_CONNECTION,
            endpointId = endpointId,
            peerName = peerName,
            handshakeState = EndpointHandshakeState.REQUESTING_CONNECTION,
            message = "Calling requestConnection(lowPower=false) [source=${sourcePhase.name}, attempt=$attemptNumber]"
        )

        try {
            val client = getConnectionsClientSafely()
            if (client != null) {
                val connectionOptions = ConnectionOptions.Builder()
                    .setConnectionType(ConnectionType.DISRUPTIVE)
                    .setLowPower(false)
                    .build()

                client.requestConnection(
                    buildLocalAdvertisedEndpointName(),
                    endpointId,
                    connectionLifecycleCallback,
                    connectionOptions
                ).addOnSuccessListener {
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.INFO,
                        phase = MeshHandshakePhase.REQUEST_CONNECTION,
                        endpointId = endpointId,
                        peerName = peerName,
                        handshakeState = EndpointHandshakeState.REQUESTING_CONNECTION,
                        message = "requestConnection() dispatched to GMS; awaiting onConnectionInitiated"
                    )
                }.addOnFailureListener { e ->
                    cancelHandshakeWatchdog(endpointId)
                    connectingEndpoints.remove(endpointId)
                    val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ERROR
                    if (code == ConnectionsStatusCodes.STATUS_ALREADY_CONNECTED_TO_ENDPOINT) {
                        emitDiagnosticLog(
                            level = DiagnosticLogLevel.INFO,
                            phase = MeshHandshakePhase.REQUEST_CONNECTION,
                            endpointId = endpointId,
                            peerName = peerName,
                            statusCode = code,
                            message = "Peer already connected when calling requestConnection; marking Connected"
                        )
                        markPeerConnected(endpointId, code)
                    } else {
                        pendingIncomingConnectionRole.remove(endpointId)
                        if (code == ConnectionsStatusCodes.STATUS_ENDPOINT_UNKNOWN) {
                            discoveredEndpoints.remove(endpointId)
                            endpointDiscoveredAtMs.remove(endpointId)
                        }
                        emitDiagnosticLog(
                            level = DiagnosticLogLevel.WARN,
                            phase = MeshHandshakePhase.REQUEST_CONNECTION,
                            endpointId = endpointId,
                            peerName = peerName,
                            statusCode = code,
                            handshakeState = EndpointHandshakeState.RETRY_BACKOFF,
                            message = "requestConnection() failed: ${e.message}",
                            throwable = e
                        )
                        if (code == ConnectionsStatusCodes.STATUS_OUT_OF_ORDER_API_CALL) {
                            try {
                                client.disconnectFromEndpoint(endpointId)
                            } catch (_: Throwable) {
                            }
                        }
                        retryConnectionWithBackoff(
                            endpointId = endpointId,
                            reasonStatusCode = code,
                            diagnosticReason = "requestConnection failure (${formatNearbyStatusCode(code)})"
                        )
                    }
                }
            } else {
                cancelHandshakeWatchdog(endpointId)
                connectingEndpoints.remove(endpointId)
                pendingIncomingConnectionRole.remove(endpointId)
            }
        } catch (t: Throwable) {
            cancelHandshakeWatchdog(endpointId)
            connectingEndpoints.remove(endpointId)
            pendingIncomingConnectionRole.remove(endpointId)
            emitDiagnosticLog(
                level = DiagnosticLogLevel.ERROR,
                phase = MeshHandshakePhase.REQUEST_CONNECTION,
                endpointId = endpointId,
                peerName = peerName,
                statusCode = ConnectionsStatusCodes.STATUS_ERROR,
                message = "Exception calling requestConnection(): ${t.message}",
                throwable = t
            )
            retryConnectionWithBackoff(
                endpointId = endpointId,
                reasonStatusCode = ConnectionsStatusCodes.STATUS_ERROR,
                diagnosticReason = "requestConnection exception"
            )
        }
    }

    /**
     * Initiates a P2P_CLUSTER connection using String tie-breaking (`localEndpointId > discoveredEndpointId`).
     * The tie-break winner immediately sends `requestConnection()` with zero delay, while the responder
     * schedules a short fallback timer to initiate if the winner's request does not arrive promptly.
     */
    private fun initiateHandshakeWithEndpoint(
        endpointId: String,
        peerName: String,
        sourcePhase: MeshHandshakePhase
    ) {
        if (!_isMeshActive.value || directPhysicalPeers.containsKey(endpointId)) return
        if (connectingEndpoints.contains(endpointId)) return

        val remoteRole = endpointRoles[endpointId] ?: PeerNodeRole.LEGACY
        val remoteToken = endpointNodeTokens[endpointId]

        // 1. Admin Hub priority: Admin never initiates toward a non-admin Peer; non-admin connects immediately to Admin
        if (_isLocalAdminMode.value) {
            if (remoteRole != PeerNodeRole.ADMIN) {
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.INFO,
                    phase = MeshHandshakePhase.TIE_BREAK_NEGOTIATION,
                    endpointId = endpointId,
                    peerName = peerName,
                    handshakeState = EndpointHandshakeState.TIE_BREAK_WAITING,
                    message = "Admin Hub staying in listener role for peer $peerName (role=$remoteRole)"
                )
                return
            }
        } else if (remoteRole == PeerNodeRole.ADMIN) {
            // If we were acting as a Temporary Peer Hub with spokes, yield gracefully so everyone joins Admin Hub
            if (localStarRole == LocalStarRole.TEMP_PEER_HUB && directPhysicalPeers.isNotEmpty()) {
                val client = getConnectionsClientSafely()
                for ((spokeEp, _) in directPhysicalPeers.entries.toList()) {
                    try {
                        client?.sendPayload(spokeEp, Payload.fromBytes(HUB_YIELD_TO_ADMIN_PREFIX.toByteArray(Charsets.UTF_8)))
                    } catch (_: Throwable) {
                    }
                    pruneDeadEndpointState(spokeEp, disconnectGms = true)
                }
            }
            peerFallbackAdvJob?.cancel()
            peerFallbackAdvJob = null
            if (_isAdvertising.value || isAdvertisingStartInFlight) {
                try {
                    getConnectionsClientSafely()?.stopAdvertising()
                } catch (_: Throwable) {
                }
                _isAdvertising.value = false
                isAdvertisingStartInFlight = false
            }
            pendingInitiationJobs.remove(endpointId)?.cancel()
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.TIE_BREAK_NEGOTIATION,
                endpointId = endpointId,
                peerName = peerName,
                handshakeState = EndpointHandshakeState.DISCOVERED,
                message = "Admin Hub $peerName detected; immediately connecting as Spoke"
            )
            performRequestConnection(
                endpointId = endpointId,
                peerName = peerName,
                sourcePhase = sourcePhase,
                attemptNumber = 1
            )
            return
        }

        // Already connected as a Spoke or Hub -> don't start a conflicting outgoing link in P2P_STAR
        if (localStarRole == LocalStarRole.CONNECTED_SPOKE && directPhysicalPeers.isNotEmpty()) {
            return
        }
        if ((localStarRole == LocalStarRole.ADMIN_HUB || localStarRole == LocalStarRole.TEMP_PEER_HUB) &&
            directPhysicalPeers.isNotEmpty()
        ) {
            return
        }

        // 2. Same-role election (Peer↔Peer or Admin↔Admin)
        val shouldBeHub = shouldBecomeStarHub(
            localIsAdmin = _isLocalAdminMode.value,
            localNodeToken = localNodeSessionToken,
            remoteRole = remoteRole,
            remoteToken = remoteToken
        )
        pendingInitiationJobs.remove(endpointId)?.cancel()

        if (!shouldBeHub) {
            // Lower token connects as Spoke. If still hunting Admin, give a short grace before linking peer-to-peer.
            if (!_isLocalAdminMode.value && localStarRole == LocalStarRole.SPOKE_HUNTING_ADMIN) {
                val initJob = coroutineScope.launch {
                    delay(PEER_SPOKE_YIELD_GRACE_MS)
                    if (!_isMeshActive.value || directPhysicalPeers.containsKey(endpointId) || connectingEndpoints.contains(endpointId)) {
                        return@launch
                    }
                    // If an Admin was discovered during the grace window, skip peer-to-peer link
                    if (endpointRoles.values.any { it == PeerNodeRole.ADMIN }) return@launch
                    if (_isAdvertising.value || isAdvertisingStartInFlight) {
                        try {
                            getConnectionsClientSafely()?.stopAdvertising()
                        } catch (_: Throwable) {
                        }
                        _isAdvertising.value = false
                        isAdvertisingStartInFlight = false
                    }
                    performRequestConnection(
                        endpointId = endpointId,
                        peerName = peerName,
                        sourcePhase = sourcePhase,
                        attemptNumber = 1
                    )
                }
                pendingInitiationJobs[endpointId] = initJob
                return
            }
            if (_isAdvertising.value || isAdvertisingStartInFlight) {
                try {
                    getConnectionsClientSafely()?.stopAdvertising()
                } catch (_: Throwable) {
                }
                _isAdvertising.value = false
                isAdvertisingStartInFlight = false
            }
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.TIE_BREAK_NEGOTIATION,
                endpointId = endpointId,
                peerName = peerName,
                handshakeState = EndpointHandshakeState.DISCOVERED,
                message = "Elected Spoke role against $peerName; immediately sending requestConnection()"
            )
            performRequestConnection(
                endpointId = endpointId,
                peerName = peerName,
                sourcePhase = sourcePhase,
                attemptNumber = 1
            )
            return
        }

        // Hub role: ensure advertising is active and accept incoming connection.
        // Only fall back to initiating after RESPONDER_HEALTH_SWEEP_FALLBACK_MS when idle non-admin with a discovered peer.
        if (!_isAdvertising.value) {
            startAdvertising()
        }
        val discoveredAt = endpointDiscoveredAtMs.getOrPut(endpointId) { System.currentTimeMillis() }
        val unconnectedElapsedMs = (System.currentTimeMillis() - discoveredAt).coerceAtLeast(0L)
        if (!_isLocalAdminMode.value &&
            directPhysicalPeers.isEmpty() &&
            connectingEndpoints.isEmpty() &&
            discoveredEndpoints.containsKey(endpointId) &&
            sourcePhase == MeshHandshakePhase.HEALTH_MONITOR &&
            unconnectedElapsedMs >= RESPONDER_HEALTH_SWEEP_FALLBACK_MS
        ) {
            endpointDiscoveredAtMs[endpointId] = System.currentTimeMillis()
            if (_isAdvertising.value || isAdvertisingStartInFlight) {
                try {
                    getConnectionsClientSafely()?.stopAdvertising()
                } catch (_: Throwable) {
                }
                _isAdvertising.value = false
                isAdvertisingStartInFlight = false
            }
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.HEALTH_MONITOR,
                endpointId = endpointId,
                peerName = peerName,
                handshakeState = EndpointHandshakeState.DISCOVERED,
                message = "Star Hub fallback after ${unconnectedElapsedMs}ms silence from $peerName; initiating connection"
            )
            performRequestConnection(
                endpointId = endpointId,
                peerName = peerName,
                sourcePhase = sourcePhase,
                attemptNumber = 1
            )
            return
        }

        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.TIE_BREAK_NEGOTIATION,
            endpointId = endpointId,
            peerName = peerName,
            handshakeState = EndpointHandshakeState.TIE_BREAK_WAITING,
            message = "Elected Star Hub role against $peerName; awaiting incoming connection"
        )
    }

    private fun retryConnectionWithBackoff(
        endpointId: String,
        reasonStatusCode: Int = ConnectionsStatusCodes.STATUS_ERROR,
        diagnosticReason: String = "Transient failure"
    ) {
        if (!_isMeshActive.value) return
        if (_connectedPeers.value.containsKey(endpointId)) {
            reconnectRetryCount.remove(endpointId)
            reconnectJobs.remove(endpointId)?.cancel()
            return
        }

        val peerName = endpointNamesCache[endpointId] ?: discoveredEndpoints[endpointId] ?: "Register"
        val remoteRole = endpointRoles[endpointId] ?: PeerNodeRole.LEGACY
        val remoteToken = endpointNodeTokens[endpointId]
        val shouldInitiate = shouldInitiateStarConnection(
            localRole = localStarRole,
            localIsAdmin = _isLocalAdminMode.value,
            localNodeToken = localNodeSessionToken,
            remoteRole = remoteRole,
            remoteToken = remoteToken,
            activeDirectPeersCount = directPhysicalPeers.size
        )
        if (!shouldInitiate) {
            // Hub / active listener role: yield active retry initiation to the Spoke
            reconnectJobs.remove(endpointId)?.cancel()
            reconnectRetryCount.remove(endpointId)
            ensureMeshRadioDiscoveryHealthy()
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.RECONNECT_BACKOFF,
                endpointId = endpointId,
                peerName = peerName,
                statusCode = reasonStatusCode,
                handshakeState = EndpointHandshakeState.TIE_BREAK_WAITING,
                message = "Listener/Hub role awaiting incoming reconnect from Spoke $peerName (role=$localStarRole, reason=$diagnosticReason)"
            )
            return
        }

        val currentRetries = reconnectRetryCount.getOrDefault(endpointId, 0)
        if (currentRetries >= MAX_RECONNECT_RETRIES) {
            reconnectRetryCount.remove(endpointId)
            reconnectJobs.remove(endpointId)?.cancel()
            discoveredEndpoints.remove(endpointId)
            endpointDiscoveredAtMs.remove(endpointId)
            emitDiagnosticLog(
                level = DiagnosticLogLevel.WARN,
                phase = MeshHandshakePhase.RECONNECT_BACKOFF,
                endpointId = endpointId,
                peerName = peerName,
                statusCode = reasonStatusCode,
                handshakeState = EndpointHandshakeState.DISCONNECTED,
                message = "Reached max reconnect retries ($MAX_RECONNECT_RETRIES); restarting discovery to obtain fresh endpointId"
            )
            restartMeshDiscoveryAndAdvertising()
            return
        }

        val nextAttempt = currentRetries + 1
        reconnectRetryCount[endpointId] = nextAttempt
        reconnectJobs.remove(endpointId)?.cancel()

        // Clean exponential backoff with jitter to prevent socket request spamming
        val expBackoff = (BASE_RECONNECT_DELAY_MS * (1L shl (nextAttempt - 1))).coerceAtMost(MAX_RECONNECT_DELAY_MS)
        val jitter = Random.nextLong(40L, 160L)
        val delayMs = expBackoff + jitter

        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.RECONNECT_BACKOFF,
            endpointId = endpointId,
            peerName = peerName,
            statusCode = reasonStatusCode,
            handshakeState = EndpointHandshakeState.RETRY_BACKOFF,
            message = "Scheduled reconnect attempt $nextAttempt/$MAX_RECONNECT_RETRIES in ${delayMs}ms (reason=$diagnosticReason)"
        )

        val job = coroutineScope.launch {
            delay(delayMs)
            if (!_isMeshActive.value ||
                _connectedPeers.value.containsKey(endpointId) ||
                connectingEndpoints.contains(endpointId)
            ) {
                return@launch
            }
            if (!discoveredEndpoints.containsKey(endpointId) ||
                reasonStatusCode == ConnectionsStatusCodes.STATUS_ENDPOINT_UNKNOWN ||
                nextAttempt >= 3
            ) {
                // Restart discovery cleanly and wait for onEndpointFound() to deliver a fresh endpointId
                discoveredEndpoints.remove(endpointId)
                endpointDiscoveredAtMs.remove(endpointId)
                reconnectRetryCount.remove(endpointId)
                try {
                    getConnectionsClientSafely()?.stopDiscovery()
                } catch (_: Throwable) {
                }
                _isDiscovering.value = false
                isDiscoveryStartInFlight = false
                delay(250L)
                ensureMeshRadioDiscoveryHealthy()
                return@launch
            }
            if (!_isLocalAdminMode.value && (_isAdvertising.value || isAdvertisingStartInFlight)) {
                try {
                    getConnectionsClientSafely()?.stopAdvertising()
                } catch (_: Throwable) {
                }
                _isAdvertising.value = false
                isAdvertisingStartInFlight = false
            }
            ensureMeshRadioDiscoveryHealthy()
            performRequestConnection(
                endpointId = endpointId,
                peerName = peerName,
                sourcePhase = MeshHandshakePhase.RECONNECT_BACKOFF,
                attemptNumber = nextAttempt
            )
        }
        reconnectJobs[endpointId] = job
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            if (!_isMeshActive.value) return

            val (peerName, peerToken) = parsePeerEndpointIdentity(info.endpointName)
            val peerRole = parsePeerEndpointRole(info.endpointName)
            if (isSelfEndpoint(endpointId, peerName, peerToken)) {
                // Ignore self-advertisement reflection / loopback
                evictSingleStaleEndpoint(endpointId, disconnectGms = false)
                return
            }
            if (isPeerTokenOrNameBanned(peerName, peerToken)) {
                evictSingleStaleEndpoint(endpointId, disconnectGms = false)
                return
            }

            if (peerToken != null) {
                endpointNodeTokens[endpointId] = peerToken
            }
            if (peerRole != PeerNodeRole.LEGACY) {
                endpointRoles[endpointId] = peerRole
            }

            // If this physical peer is already actively connected under another endpointId, ignore duplicate discovery
            val alreadyConnectedUnderOtherId = evictDuplicatePeerEndpoints(
                keepEndpointId = endpointId,
                cleanPeerName = peerName,
                peerNodeToken = peerToken,
                keepOnlyIfNotConnected = true
            )
            if (alreadyConnectedUnderOtherId) {
                return
            }

            endpointNamesCache[endpointId] = peerName
            discoveredEndpoints[endpointId] = peerName
            endpointDiscoveredAtMs.putIfAbsent(endpointId, System.currentTimeMillis())
            reconnectRetryCount.remove(endpointId)

            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.ENDPOINT_FOUND,
                endpointId = endpointId,
                peerName = peerName,
                handshakeState = if (_connectedPeers.value.containsKey(endpointId)) {
                    EndpointHandshakeState.CONNECTED
                } else {
                    EndpointHandshakeState.DISCOVERED
                },
                message = "Discovered peer endpoint on service ${info.serviceId}"
            )

            // Decentralized mesh: initiate connection with tie-break glare protection if not connected/connecting
            if (!_connectedPeers.value.containsKey(endpointId) && !connectingEndpoints.contains(endpointId)) {
                initiateHandshakeWithEndpoint(
                    endpointId = endpointId,
                    peerName = peerName,
                    sourcePhase = MeshHandshakePhase.ENDPOINT_FOUND
                )
            }
        }

        override fun onEndpointLost(endpointId: String) {
            val peerName = endpointNamesCache[endpointId] ?: discoveredEndpoints[endpointId]
            discoveredEndpoints.remove(endpointId)
            endpointDiscoveredAtMs.remove(endpointId)
            pendingInitiationJobs.remove(endpointId)?.cancel()
            if (!_connectedPeers.value.containsKey(endpointId)) {
                cancelHandshakeWatchdog(endpointId)
                connectingEndpoints.remove(endpointId)
                endpointNodeTokens.remove(endpointId)
                endpointOriginDeviceIds.remove(endpointId)
            }
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.DISCOVERY,
                endpointId = endpointId,
                peerName = peerName,
                message = "Endpoint lost from discovery range (stillConnected=${_connectedPeers.value.containsKey(endpointId)})"
            )
        }
    }

    fun setDeviceName(name: String): Boolean {
        val valid = validateDeviceName(name) ?: return false
        if (_currentDeviceName.value != valid) {
            _currentDeviceName.value = valid
            purgeSelfAndDuplicateEndpoints()
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.MESH_LIFECYCLE,
                message = "Updated register display name to '$valid'"
            )
            // If mesh is currently active, restart advertising and notify connected peers of the new display name
            if (_isMeshActive.value) {
                restartAdvertising()
                for (endpointId in _connectedPeers.value.keys) {
                    sendHeartbeatFrame(endpointId, isPong = false)
                }
            }
        }
        return true
    }

    private fun startSmartPeerDiscoveryPhase() {
        peerFallbackAdvJob?.cancel()
        localStarRole = LocalStarRole.SPOKE_HUNTING_ADMIN
        if (!_isDiscovering.value && isAppForeground) {
            startDiscovery()
        }
        // Give Admin Hub 2.5s to be found cleanly without advertising contention;
        // if no Admin responds, automatically enable peer advertising for rare non-admin <-> non-admin links.
        peerFallbackAdvJob = coroutineScope.launch {
            delay(PEER_ADMIN_HUNT_GRACE_MS)
            if (!_isMeshActive.value || _isLocalAdminMode.value) return@launch
            if (directPhysicalPeers.isEmpty() && connectingEndpoints.isEmpty()) {
                localStarRole = LocalStarRole.PEER_DUAL_ELECTION
                if (!_isAdvertising.value) {
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.INFO,
                        phase = MeshHandshakePhase.MESH_LIFECYCLE,
                        message = "No Admin Hub found after ${PEER_ADMIN_HUNT_GRACE_MS}ms; enabling fallback peer advertising for direct cashier-to-cashier links"
                    )
                    startAdvertising()
                }
            }
        }
    }

    fun startMesh(customName: String? = null) {
        if (!_roomConfig.value.isConfigured) {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.MESH_LIFECYCLE,
                message = "Cannot start Nearby Mesh: no room or store configured yet"
            )
            _isMeshActive.value = false
            _isAdvertising.value = false
            _isDiscovering.value = false
            return
        }
        if (!NearbyPermissionsHelper.hasRequiredNearbyPermissions(appContext)) {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.WARN,
                phase = MeshHandshakePhase.MESH_LIFECYCLE,
                message = "Cannot start Nearby Mesh: required runtime permissions are not granted"
            )
            _isMeshActive.value = false
            _isAdvertising.value = false
            _isDiscovering.value = false
            return
        }
        if (customName != null) {
            _currentDeviceName.value = sanitizeDeviceName(customName, localNodeSessionToken)
        }
        coroutineScope.launch(Dispatchers.IO) {
            UnifiedSyncArchiveCodec.cleanupStaleSyncTempDirs(appContext)
        }
        if (_isMeshActive.value && (_isAdvertising.value || _isDiscovering.value || isAdvertisingStartInFlight || isDiscoveryStartInFlight)) {
            if (_isLocalAdminMode.value && !_isAdvertising.value) startAdvertising()
            if (!_isDiscovering.value && directPhysicalPeers.isEmpty()) startDiscovery()
            if (meshHealthMonitorJob?.isActive != true) startMeshHealthMonitor()
            return
        }
        _isMeshActive.value = true
        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.MESH_LIFECYCLE,
            message = "Starting Smart P2P_STAR mesh as '${_currentDeviceName.value}' (admin=${_isLocalAdminMode.value}, token=$localNodeSessionToken)"
        )
        if (_isLocalAdminMode.value) {
            localStarRole = LocalStarRole.ADMIN_HUB
            startAdvertising()
            if (directPhysicalPeers.isEmpty()) {
                startDiscovery()
            }
        } else {
            startSmartPeerDiscoveryPhase()
        }
        startMeshHealthMonitor()
    }

    private var isAppForeground: Boolean = true

    /**
     * Updates app foreground state for adaptive radio battery saving.
     * When backgrounded, pauses discovery RX scanning while keeping active connections.
     */
    fun setAppForegroundState(isForeground: Boolean) {
        if (isAppForeground == isForeground) return
        isAppForeground = isForeground
        if (!_isMeshActive.value) return

        if (!isForeground) {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.MESH_LIFECYCLE,
                message = "App in background: pausing high-power discovery radio to save battery"
            )
            try {
                getConnectionsClientSafely()?.stopDiscovery()
            } catch (t: Throwable) {
                AppLog.e(TAG, "Error pausing discovery in background", t)
            }
            _isDiscovering.value = false
            isDiscoveryStartInFlight = false
        } else {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.MESH_LIFECYCLE,
                message = "App in foreground: resuming role-appropriate radio and health monitor"
            )
            ensureMeshRadioDiscoveryHealthy()
            startMeshHealthMonitor()
        }
    }

    /**
     * Wakes discovery into continuous active mode when the current star role allows discovery.
     */
    fun wakeDiscoveryFullPower() {
        if (_isMeshActive.value && !_isDiscovering.value && currentStarRadioTarget().shouldDiscover) {
            startDiscovery()
        }
    }

    /**
     * Immediately wakes advertising/discovery radios, sends a lightweight keep-alive ping to
     * connected peers, and initiates handshakes with any discovered unconnected registers.
     */
    fun wakeAndBoostConnections() {
        if (!_isMeshActive.value) return
        ensureMeshRadioDiscoveryHealthy()
        if (meshHealthMonitorJob?.isActive != true) {
            startMeshHealthMonitor()
        }
        val target = currentStarRadioTarget()
        // Recover from stale Android BLE discovery after Doze/sleep when 0 peers are connected
        val discoveryAgeMs = System.currentTimeMillis() - lastDiscoveryStartMs
        if (target.shouldDiscover && directPhysicalPeers.isEmpty() && _isDiscovering.value &&
            discoveryAgeMs > DISCOVERY_STALE_REFRESH_MS && hasPhysicalNearbyRadio()
        ) {
            discoveryCycleJob?.cancel()
            discoveryCycleJob = coroutineScope.launch {
                try {
                    getConnectionsClientSafely()?.stopDiscovery()
                } catch (_: Throwable) {
                }
                _isDiscovering.value = false
                isDiscoveryStartInFlight = false
                delay(200L)
                if (_isMeshActive.value && directPhysicalPeers.isEmpty() && currentStarRadioTarget().shouldDiscover) {
                    startDiscovery()
                }
            }
        }
        if (localStarRole == LocalStarRole.TEMP_PEER_HUB && !_isDiscovering.value &&
            isAppForeground && !isCatalogSyncTransferActive
        ) {
            startDiscovery()
        }
        for ((endpointId, _) in directPhysicalPeers.entries) {
            if (!isRelayedEndpoint(endpointId)) {
                sendHeartbeatFrame(endpointId, isPong = false)
            }
        }
        sweepUnconnectedDiscoveredPeers(MeshHandshakePhase.HEALTH_MONITOR)
    }

    private fun sweepUnconnectedDiscoveredPeers(sourcePhase: MeshHandshakePhase) {
        if (!_isMeshActive.value) return
        for ((endpointId, peerName) in discoveredEndpoints.entries) {
            val isConnected = _connectedPeers.value.containsKey(endpointId)
            val isConnecting = connectingEndpoints.contains(endpointId)
            val hasPendingInit = pendingInitiationJobs[endpointId]?.isActive == true
            if (!isConnected && !isConnecting && !hasPendingInit) {
                reconnectJobs.remove(endpointId)?.cancel()
                reconnectRetryCount.remove(endpointId)
                initiateHandshakeWithEndpoint(
                    endpointId = endpointId,
                    peerName = peerName,
                    sourcePhase = sourcePhase
                )
            }
        }
    }

    fun stopMesh() {
        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.MESH_LIFECYCLE,
            message = "Stopping P2P_CLUSTER mesh and disconnecting all endpoints"
        )
        _isMeshActive.value = false
        _isAdvertising.value = false
        _isDiscovering.value = false
        isAdvertisingStartInFlight = false
        isDiscoveryStartInFlight = false
        // Preserve _pendingIncomingQueue so barcodes received while screen is off remain ready to view when opening the app
        // Clean up staged files for any pending offers before clearing
        _pendingUnifiedSyncOffers.value.forEach { offer ->
            UnifiedSyncArchiveCodec.cleanupStagingDir(offer.stagingDirPath)
        }
        _pendingUnifiedSyncOffers.value = emptyList()
        _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
        cancelActiveCatalogSync()
        coroutineScope.launch(Dispatchers.IO) {
            UnifiedSyncArchiveCodec.cleanupStaleSyncTempDirs(appContext, maxAgeMs = 0L)
        }
        clearAllMaintenanceSyncState(notifyConnectedPeers = false)
        onMeshStoppedListener?.invoke()
        BeamNotificationHelper.cancelAllBeamNotifications(appContext)
        meshHealthMonitorJob?.cancel()
        meshHealthMonitorJob = null
        peerFallbackAdvJob?.cancel()
        peerFallbackAdvJob = null
        discoveryCycleJob?.cancel()
        discoveryCycleJob = null
        localStarRole = LocalStarRole.IDLE
        pendingIncomingConnectionRole.clear()
        incomingFilePayloads.clear()
        incomingExpectedFileKinds.clear()
        incomingFileLastBytes.clear()
        outgoingFilePayloads.values.forEach {
            it.stallWatchdogJob?.cancel()
            UnifiedSyncArchiveCodec.cleanupFileQuietly(it.tempFile)
        }
        outgoingFilePayloads.clear()
        activeBulkTransferEndpoints.clear()
        cancelledSyncSessionIds.clear()
        directPhysicalPeers.clear()
        relayedPeers.clear()
        relayOriginMap.clear()
        endpointRoles.clear()
        authenticatedEndpoints.clear()
        verifiedAdminEndpoints.clear()
        localAuthNonces.clear()
        relayedMaintenanceOrigins.clear()
        pendingInitiationJobs.values.forEach { it.cancel() }
        pendingInitiationJobs.clear()
        handshakeWatchdogJobs.values.forEach { it.cancel() }
        handshakeWatchdogJobs.clear()
        handshakeStartTimes.clear()
        reconnectJobs.values.forEach { it.cancel() }
        reconnectJobs.clear()
        pendingAckTimeoutJobs.values.forEach { it.cancel() }
        pendingAckTimeoutJobs.clear()
        pendingAckDeliveries.clear()
        outgoingNearbyPayloadMap.clear()
        outgoingSyncPayloadMap.clear()
        completedIncomingSyncResponses.clear()
        socketStabilizationJobs.values.forEach { it.cancel() }
        socketStabilizationJobs.clear()
        peerConnectedTimestampMs.clear()
        endpointDiscoveredAtMs.clear()
        try {
            getConnectionsClientSafely()?.stopAdvertising()
        } catch (t: Throwable) {
            AppLog.e(TAG, "Error stopping Nearby advertising", t)
        }
        try {
            getConnectionsClientSafely()?.stopDiscovery()
        } catch (t: Throwable) {
            AppLog.e(TAG, "Error stopping Nearby discovery", t)
        }
        try {
            getConnectionsClientSafely()?.stopAllEndpoints()
        } catch (t: Throwable) {
            AppLog.e(TAG, "Error stopping Nearby endpoints", t)
        }
        discoveredEndpoints.clear()
        connectingEndpoints.clear()
        reconnectRetryCount.clear()
        endpointNamesCache.clear()
        endpointNodeTokens.clear()
        endpointOriginDeviceIds.clear()
        lastPeerContactTimestampMs.clear()
        missedHeartbeatPings.clear()
        _endpointStates.value = emptyMap()
        _connectedPeers.value = emptyMap()
        refreshKnownPeersOnlineStatus()
    }

    private fun startAdvertising() {
        val serviceId = activeServiceId()
        if (serviceId.isEmpty()) {
            _isAdvertising.value = false
            return
        }
        if (!NearbyPermissionsHelper.hasRequiredNearbyPermissions(appContext)) {
            _isAdvertising.value = false
            return
        }
        if (!hasPhysicalNearbyRadio()) {
            _isAdvertising.value = _isMeshActive.value
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.ADVERTISING,
                message = "Virtual/non-BLE environment detected; advertising state simulated=${_isAdvertising.value}"
            )
            return
        }
        if (_isAdvertising.value || isAdvertisingStartInFlight) return
        try {
            val client = getConnectionsClientSafely()
            if (client == null) {
                _isAdvertising.value = false
                return
            }

            // Smart P2P_STAR + DISRUPTIVE allows automatic offline Wi-Fi Direct / Local-Only Hotspot upgrades
            val advertisingOptions = AdvertisingOptions.Builder()
                .setStrategy(Strategy.P2P_STAR)
                .setConnectionType(ConnectionType.DISRUPTIVE)
                .setLowPower(false)
                .build()

            isAdvertisingStartInFlight = true
            client.startAdvertising(
                buildLocalAdvertisedEndpointName(),
                serviceId,
                connectionLifecycleCallback,
                advertisingOptions
            ).addOnSuccessListener {
                isAdvertisingStartInFlight = false
                _isAdvertising.value = true
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.INFO,
                    phase = MeshHandshakePhase.ADVERTISING,
                    statusCode = ConnectionsStatusCodes.STATUS_OK,
                    message = "Advertising active in Strategy.P2P_STAR (DISRUPTIVE) as '${_currentDeviceName.value}'"
                )
                sweepUnconnectedDiscoveredPeers(MeshHandshakePhase.ADVERTISING)
            }.addOnFailureListener { e ->
                isAdvertisingStartInFlight = false
                val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ERROR
                if (code == ConnectionsStatusCodes.STATUS_ALREADY_ADVERTISING) {
                    _isAdvertising.value = true
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.INFO,
                        phase = MeshHandshakePhase.ADVERTISING,
                        statusCode = code,
                        message = "Already advertising in Strategy.P2P_STAR"
                    )
                } else {
                    _isAdvertising.value = false
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.ERROR,
                        phase = MeshHandshakePhase.ADVERTISING,
                        statusCode = code,
                        message = "Failed to start advertising: ${e.message}",
                        throwable = e
                    )
                }
            }
        } catch (t: Throwable) {
            isAdvertisingStartInFlight = false
            _isAdvertising.value = false
            emitDiagnosticLog(
                level = DiagnosticLogLevel.ERROR,
                phase = MeshHandshakePhase.ADVERTISING,
                message = "Exception starting advertising: ${t.message}",
                throwable = t
            )
        }
    }

    private fun restartAdvertising() {
        if (!hasPhysicalNearbyRadio()) {
            _isAdvertising.value = _isMeshActive.value
            return
        }
        try {
            getConnectionsClientSafely()?.stopAdvertising()
        } catch (t: Throwable) {
            AppLog.e(TAG, "Error stopping advertising for rename", t)
        }
        _isAdvertising.value = false
        isAdvertisingStartInFlight = false
        startAdvertising()
    }

    private fun startDiscovery() {
        val serviceId = activeServiceId()
        if (serviceId.isEmpty()) {
            _isDiscovering.value = false
            return
        }
        if (!NearbyPermissionsHelper.hasRequiredNearbyPermissions(appContext)) {
            _isDiscovering.value = false
            return
        }
        if (!hasPhysicalNearbyRadio()) {
            _isDiscovering.value = _isMeshActive.value
            emitDiagnosticLog(
                level = DiagnosticLogLevel.INFO,
                phase = MeshHandshakePhase.DISCOVERY,
                message = "Virtual/non-BLE environment detected; discovery state simulated=${_isDiscovering.value}"
            )
            return
        }
        if (_isDiscovering.value || isDiscoveryStartInFlight) return
        try {
            val client = getConnectionsClientSafely()
            if (client == null) {
                _isDiscovering.value = false
                return
            }

            val discoveryOptions = DiscoveryOptions.Builder()
                .setStrategy(Strategy.P2P_STAR)
                .setLowPower(false)
                .build()

            lastDiscoveryStartMs = System.currentTimeMillis()
            isDiscoveryStartInFlight = true
            client.startDiscovery(
                serviceId,
                endpointDiscoveryCallback,
                discoveryOptions
            ).addOnSuccessListener {
                isDiscoveryStartInFlight = false
                _isDiscovering.value = true
                lastDiscoveryStartMs = System.currentTimeMillis()
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.INFO,
                    phase = MeshHandshakePhase.DISCOVERY,
                    statusCode = ConnectionsStatusCodes.STATUS_OK,
                    message = "Discovery active in Strategy.P2P_STAR on service $serviceId"
                )
                sweepUnconnectedDiscoveredPeers(MeshHandshakePhase.DISCOVERY)
            }.addOnFailureListener { e ->
                isDiscoveryStartInFlight = false
                val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ERROR
                if (code == ConnectionsStatusCodes.STATUS_ALREADY_DISCOVERING) {
                    _isDiscovering.value = true
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.INFO,
                        phase = MeshHandshakePhase.DISCOVERY,
                        statusCode = code,
                        message = "Already discovering in Strategy.P2P_STAR"
                    )
                } else {
                    _isDiscovering.value = false
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.ERROR,
                        phase = MeshHandshakePhase.DISCOVERY,
                        statusCode = code,
                        message = "Failed to start discovery: ${e.message}",
                        throwable = e
                    )
                }
            }
        } catch (t: Throwable) {
            isDiscoveryStartInFlight = false
            _isDiscovering.value = false
            emitDiagnosticLog(
                level = DiagnosticLogLevel.ERROR,
                phase = MeshHandshakePhase.DISCOVERY,
                message = "Exception starting discovery: ${t.message}",
                throwable = t
            )
        }
    }

    private fun transmitPayloadInternal(
        endpointId: String,
        payload: SharedBarcodePayload,
        attempt: Int,
        onResult: (Boolean) -> Unit
    ) {
        val key = deliveryKey(endpointId, payload.payloadId)
        pendingAckDeliveries[key] = PendingAckDelivery(
            endpointId = endpointId,
            payload = payload,
            attempt = attempt,
            onResult = onResult
        )
        scheduleAckTimeoutCheck(key)

        val remainingStabilizationMs = getRemainingSocketStabilizationMs(endpointId)
        if (remainingStabilizationMs > 0L) {
            coroutineScope.launch {
                delay(remainingStabilizationMs)
                if (!_isMeshActive.value || !_connectedPeers.value.containsKey(endpointId)) return@launch
                if (pendingAckDeliveries.containsKey(key)) {
                    transmitPayloadInternal(endpointId, payload, attempt, onResult)
                }
            }
            return
        }

        try {
            val client = getConnectionsClientSafely()
            if (client == null) {
                pendingAckTimeoutJobs.remove(key)?.cancel()
                pendingAckDeliveries.remove(key)
                if (attempt == 1) onResult(false)
                return
            }

            val bytes = payload.toJson().toByteArray(Charsets.UTF_8)
            val nearbyPayload = Payload.fromBytes(bytes)
            outgoingNearbyPayloadMap[nearbyPayload.id] = key

            client.sendPayload(endpointId, nearbyPayload)
                .addOnSuccessListener {
                    if (attempt == 1) {
                        onResult(true)
                    }
                }
                .addOnFailureListener { e ->
                    outgoingNearbyPayloadMap.remove(nearbyPayload.id)
                    val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.WARN,
                        phase = MeshHandshakePhase.PAYLOAD_ACK,
                        endpointId = endpointId,
                        statusCode = code,
                        message = "Failed sending payload ${payload.payloadId} (attempt $attempt): ${e.message}",
                        throwable = e
                    )
                    if (attempt == 1) {
                        onResult(false)
                    }
                    retryConnectionWithBackoff(
                        endpointId = endpointId,
                        reasonStatusCode = code,
                        diagnosticReason = "sendPayload failure"
                    )
                }
        } catch (t: Throwable) {
            AppLog.e(TAG, "Exception sending payload ${payload.payloadId} to $endpointId", t)
            if (attempt == 1) {
                onResult(false)
            }
        }
    }

    /**
     * Sends a barcode payload to a specific connected peer with explicit delivery ACK tracking and retry.
     */
    fun sendBarcodePayload(endpointId: String, payload: SharedBarcodePayload, onResult: (Boolean) -> Unit = {}) {
        val payloadWithSender = if (payload.senderDeviceName.isBlank()) {
            payload.copy(
                senderDeviceName = _currentDeviceName.value,
                payloadId = payload.payloadId.ifBlank { UUID.randomUUID().toString() }
            )
        } else if (payload.payloadId.isBlank()) {
            payload.copy(payloadId = UUID.randomUUID().toString())
        } else {
            payload
        }
        if (isRelayedEndpoint(endpointId)) {
            sendRelayedBarcodePayload(endpointId, payloadWithSender, onResult)
            return
        }
        transmitPayloadInternal(
            endpointId = endpointId,
            payload = payloadWithSender,
            attempt = 1,
            onResult = onResult
        )
    }

    /**
     * Broadcasts a barcode payload to all currently connected peers (direct + relayed via Hub)
     * with per-endpoint explicit ACK tracking.
     */
    fun broadcastBarcodePayload(payload: SharedBarcodePayload, onResult: (Int, Int) -> Unit = { _, _ -> }) {
        try {
            val allTargets = _connectedPeers.value.keys.toList()
            if (allTargets.isEmpty()) {
                onResult(0, 0)
                return
            }

            val directTargets = allTargets.filterNot { isRelayedEndpoint(it) }
            val relayTargets = allTargets.filter { isRelayedEndpoint(it) }

            val client = getConnectionsClientSafely()
            if (client == null) {
                onResult(0, allTargets.size)
                return
            }

            val payloadWithSender = if (payload.senderDeviceName.isBlank()) {
                payload.copy(
                    senderDeviceName = _currentDeviceName.value,
                    payloadId = payload.payloadId.ifBlank { UUID.randomUUID().toString() }
                )
            } else if (payload.payloadId.isBlank()) {
                payload.copy(payloadId = UUID.randomUUID().toString())
            } else {
                payload
            }

            relayTargets.forEach { virtualId ->
                sendRelayedBarcodePayload(virtualId, payloadWithSender) {}
            }

            if (directTargets.isEmpty()) {
                onResult(relayTargets.size, allTargets.size)
                return
            }

            directTargets.forEach { targetEndpointId ->
                val key = deliveryKey(targetEndpointId, payloadWithSender.payloadId)
                pendingAckDeliveries[key] = PendingAckDelivery(
                    endpointId = targetEndpointId,
                    payload = payloadWithSender,
                    attempt = 1
                )
                scheduleAckTimeoutCheck(key)
            }

            val bytes = payloadWithSender.toJson().toByteArray(Charsets.UTF_8)
            val nearbyPayload = Payload.fromBytes(bytes)

            client.sendPayload(directTargets, nearbyPayload)
                .addOnSuccessListener {
                    onResult(allTargets.size, allTargets.size)
                }
                .addOnFailureListener { e ->
                    val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.WARN,
                        phase = MeshHandshakePhase.PAYLOAD_ACK,
                        statusCode = code,
                        message = "Failed broadcasting payload ${payloadWithSender.payloadId} to ${directTargets.size} peers: ${e.message}",
                        throwable = e
                    )
                    onResult(relayTargets.size, allTargets.size)
                    directTargets.forEach { endpointId ->
                        retryConnectionWithBackoff(
                            endpointId = endpointId,
                            reasonStatusCode = code,
                            diagnosticReason = "Broadcast sendPayload failure"
                        )
                    }
                }
        } catch (t: Throwable) {
            AppLog.e(TAG, "Exception broadcasting payload", t)
            onResult(0, 0)
        }
    }

    /**
     * Sends a barcode payload to a chosen subset of target peer endpoints (direct + relayed).
     */
    fun sendBarcodePayloadToTargets(
        targetEndpointIds: Collection<String>,
        payload: SharedBarcodePayload,
        onResult: (Int, Int) -> Unit = { _, _ -> }
    ) {
        val targets = targetEndpointIds.filter { _connectedPeers.value.containsKey(it) }
        if (targets.isEmpty()) {
            onResult(0, 0)
            return
        }
        if (targets.size == 1) {
            sendBarcodePayload(targets.first(), payload) { success ->
                onResult(if (success) 1 else 0, 1)
            }
            return
        }
        try {
            val client = getConnectionsClientSafely()
            if (client == null) {
                onResult(0, targets.size)
                return
            }

            val payloadWithSender = if (payload.senderDeviceName.isBlank()) {
                payload.copy(
                    senderDeviceName = _currentDeviceName.value,
                    payloadId = payload.payloadId.ifBlank { UUID.randomUUID().toString() }
                )
            } else if (payload.payloadId.isBlank()) {
                payload.copy(payloadId = UUID.randomUUID().toString())
            } else {
                payload
            }

            val directTargets = targets.filterNot { isRelayedEndpoint(it) }
            val relayTargets = targets.filter { isRelayedEndpoint(it) }

            relayTargets.forEach { virtualId ->
                sendRelayedBarcodePayload(virtualId, payloadWithSender) {}
            }

            if (directTargets.isEmpty()) {
                onResult(relayTargets.size, targets.size)
                return
            }

            directTargets.forEach { targetEndpointId ->
                val key = deliveryKey(targetEndpointId, payloadWithSender.payloadId)
                pendingAckDeliveries[key] = PendingAckDelivery(
                    endpointId = targetEndpointId,
                    payload = payloadWithSender,
                    attempt = 1
                )
                scheduleAckTimeoutCheck(key)
            }

            val bytes = payloadWithSender.toJson().toByteArray(Charsets.UTF_8)
            val nearbyPayload = Payload.fromBytes(bytes)

            client.sendPayload(directTargets, nearbyPayload)
                .addOnSuccessListener {
                    onResult(targets.size, targets.size)
                }
                .addOnFailureListener { e ->
                    val code = (e as? ApiException)?.statusCode ?: ConnectionsStatusCodes.STATUS_ENDPOINT_IO_ERROR
                    emitDiagnosticLog(
                        level = DiagnosticLogLevel.WARN,
                        phase = MeshHandshakePhase.PAYLOAD_ACK,
                        statusCode = code,
                        message = "Failed sending payload to ${directTargets.size} chosen peers: ${e.message}",
                        throwable = e
                    )
                    onResult(relayTargets.size, targets.size)
                }
        } catch (t: Throwable) {
            AppLog.e(TAG, "Exception sending payload to targets", t)
            onResult(0, targets.size)
        }
    }

    // =========================================================================
    // Differential Barcode Catalog Sync (Safe Two-Phase Staging Protocol)
    // =========================================================================

    private fun stagingKey(endpointId: String, sessionId: String): String = "$endpointId|$sessionId"

    @Synchronized
    fun dismissUnifiedSyncOffer(sessionId: String) {
        val current = _pendingUnifiedSyncOffers.value
        val offer = current.firstOrNull { it.sessionId == sessionId }
        _pendingUnifiedSyncOffers.value = current.filterNot { it.sessionId == sessionId }
        if (offer != null) {
            UnifiedSyncArchiveCodec.cleanupStagingDir(offer.stagingDirPath)
            val resp = JSONObject().apply {
                put("msgType", "UNIFIED_SYNC_RECEIVER_DECISION")
                put("sessionId", sessionId)
                put("accepted", false)
                put("addedCount", 0)
                put("updatedCount", 0)
                put("categoriesCount", 0)
                put("addedKeywordsCount", 0)
                put("receiverDeviceName", _currentDeviceName.value)
            }
            sendCatalogSyncControlMessage(offer.senderEndpointId, resp)
        }
    }

    fun notifyReceiverAppliedUnifiedSyncOffer(
        offer: UnifiedSyncOffer,
        addedCount: Int,
        updatedCount: Int,
        categoriesCount: Int,
        addedKeywordsCount: Int
    ) {
        synchronized(this) {
            _pendingUnifiedSyncOffers.value =
                _pendingUnifiedSyncOffers.value.filterNot { it.sessionId == offer.sessionId }
        }
        val resp = JSONObject().apply {
            put("msgType", "UNIFIED_SYNC_RECEIVER_DECISION")
            put("sessionId", offer.sessionId)
            put("accepted", true)
            put("addedCount", addedCount)
            put("updatedCount", updatedCount)
            put("categoriesCount", categoriesCount)
            put("addedKeywordsCount", addedKeywordsCount)
            put("receiverDeviceName", _currentDeviceName.value)
        }
        sendCatalogSyncControlMessage(offer.senderEndpointId, resp)
    }

    private fun computeFieldDigest(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty()) "" else "${trimmed.length}:${trimmed.hashCode()}"
    }

    private fun computeNameDigest(rawName: String?, barcode: String): String {
        val trimmed = rawName?.trim().orEmpty()
        val cleanBarcode = barcode.trim()
        return if (trimmed.isEmpty() || trimmed == cleanBarcode) "" else "${trimmed.length}:${trimmed.hashCode()}"
    }

    private fun computeCategoryDigest(rawCategory: String?): String {
        val trimmed = rawCategory?.trim().orEmpty()
        return if (trimmed.isEmpty() || trimmed.equals("GENERAL", ignoreCase = true)) {
            ""
        } else {
            "${trimmed.length}:${trimmed.hashCode()}"
        }
    }

    private fun computePhotoDigest(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        val clean = trimmed.substringAfter("base64,", trimmed)
            .replace("\n", "")
            .replace("\r", "")
            .trim()
        return if (clean.isEmpty()) "" else "${clean.length}:${clean.hashCode()}"
    }

    /**
     * Initiates a unified differential sync to a specific connected peer ([targetEndpointId])
     * or to all connected peers when [targetEndpointId] is null.
     * Enforces Restrict Sync filtering (`restrictSavingAndScreenshots == false`), automatically includes
     * missing items on the receiver, and compares digests of the 6 selectable data attributes
     * (Names, Item Photos, Categories, Prices, Notes, Keywords) using Fill-the-Blanks + Overwrite rules.
     */
    fun startUnifiedSyncToPeers(
        targetEndpointId: String?,
        items: List<BarcodeItem>,
        categories: List<CategoryEntity>,
        keywordGroups: List<CatalogSyncKeywordGroupPayload>,
        fieldSelection: UnifiedSyncFieldSelection
    ) {
        cancelActiveCatalogSync()

        if (!fieldSelection.hasAnySelected) {
            _catalogSyncProgress.value = CatalogSyncProgress(
                phase = CatalogSyncPhase.FAILED_DISCONNECTED,
                statusMessage = "Please select at least one attribute to sync.",
                isUnifiedSync = true,
                unifiedFieldSelection = fieldSelection
            )
            return
        }

        val peersSnapshot = directPhysicalPeers.toMap()
        val targets: Map<String, String> = if (targetEndpointId != null) {
            if (isRelayedEndpoint(targetEndpointId)) {
                emptyMap()
            } else {
                val name = peersSnapshot[targetEndpointId] ?: endpointNamesCache[targetEndpointId]
                if (name != null) mapOf(targetEndpointId to name) else emptyMap()
            }
        } else {
            peersSnapshot
        }

        if (targets.isEmpty()) {
            _catalogSyncProgress.value = CatalogSyncProgress(
                phase = CatalogSyncPhase.FAILED_DISCONNECTED,
                statusMessage = "No directly connected registers available for bulk sync.",
                isUnifiedSync = true,
                unifiedFieldSelection = fieldSelection
            )
            return
        }

        val sessionId = UUID.randomUUID().toString()
        val targetLabel = if (targets.size == 1) {
            targets.values.first()
        } else {
            "All Connected Registers (${targets.size})"
        }

        val initialPeerStatuses = targets.values.associateWith { "Comparing selected attributes…" }
        _catalogSyncProgress.value = CatalogSyncProgress(
            sessionId = sessionId,
            targetLabel = targetLabel,
            phase = CatalogSyncPhase.COMPARING_CATALOGS,
            sentChunks = 0,
            totalChunks = 0,
            missingCount = 0,
            statusMessage = "Preparing fast diff for ${fieldSelection.selectedFieldLabels().size} attribute(s)…",
            peerStatuses = initialPeerStatuses,
            isUnifiedSync = true,
            unifiedFieldSelection = fieldSelection
        )

        // All disk I/O, photo SHA-256 hashing, and archive prep happen strictly off the Main thread
        val itemsSnapshot = items.toList()
        val categoriesSnapshot = categories.toList()
        val keywordsSnapshot = keywordGroups.toList()
        coroutineScope.launch(Dispatchers.IO) {
            val rawItemsByBarcode = LinkedHashMap<String, BarcodeItem>()
            for (item in itemsSnapshot) {
                if (item.restrictSavingAndScreenshots) continue
                val cleanCode = item.barcode.trim()
                if (cleanCode.isEmpty() || rawItemsByBarcode.containsKey(cleanCode)) continue
                rawItemsByBarcode[cleanCode] = item
            }

            val categoriesByName = LinkedHashMap<String, CatalogSyncCategoryPayload>()
            if (fieldSelection.syncCategories) {
                for (cat in categoriesSnapshot) {
                    val cleanName = cat.name.trim()
                    if (cleanName.isNotEmpty()) {
                        categoriesByName[cleanName.lowercase()] = CatalogSyncCategoryPayload.fromCategoryEntity(cat)
                    }
                }
            }

            val effectiveKeywords = if (fieldSelection.syncKeywords) {
                keywordsSnapshot.filter { it.words.isNotEmpty() }
            } else {
                emptyList()
            }

            if (rawItemsByBarcode.isEmpty() && categoriesByName.isEmpty() && effectiveKeywords.isEmpty()) {
                _catalogSyncProgress.value = CatalogSyncProgress(
                    sessionId = sessionId,
                    phase = CatalogSyncPhase.UP_TO_DATE,
                    statusMessage = "No non-restricted local data available for the selected attributes.",
                    isUnifiedSync = true,
                    unifiedFieldSelection = fieldSelection
                )
                return@launch
            }

            // Build lightweight digest map using cached file SHA-256 (zero Base64 encoding!)
            val itemDigestsJson = JSONObject()
            for ((barcode, item) in rawItemsByBarcode) {
                val digestObj = JSONObject().apply {
                    if (fieldSelection.syncNames) {
                        put("n", computeNameDigest(item.name, barcode))
                    }
                    if (fieldSelection.syncPrices) {
                        put("p", computeFieldDigest(item.price))
                    }
                    if (fieldSelection.syncCategories) {
                        put("c", computeCategoryDigest(item.category))
                    }
                    if (fieldSelection.syncNotes) {
                        put("nt", computeFieldDigest(item.notes))
                    }
                    if (fieldSelection.syncPhotos) {
                        val sha = if (item.imagePath.isNotBlank()) {
                            VisualFeatureExtractor.computeImageFileSha256(item.imagePath, appContext)
                        } else {
                            ""
                        }
                        put("ph", sha)
                    }
                }
                itemDigestsJson.put(barcode, digestObj)
            }

            val categoryDigestsJson = JSONObject()
            for ((lowerName, catPayload) in categoriesByName) {
                categoryDigestsJson.put(lowerName, catPayload.iconKey.trim().ifBlank { "BASKET" })
            }

            val keywordDigestsArr = JSONArray()
            effectiveKeywords.forEach { keywordDigestsArr.put(it.toJson()) }

            val reqJson = JSONObject().apply {
                put("msgType", "UNIFIED_SYNC_REQ")
                put("archiveType", UnifiedSyncArchiveCodec.ARCHIVE_TYPE_REQ)
                put("protocolVersion", UnifiedSyncArchiveCodec.SYNC_PROTOCOL_VERSION)
                put("sessionId", sessionId)
                put("senderDeviceName", _currentDeviceName.value)
                put("fieldSelection", fieldSelection.toJson())
                put("itemDigests", itemDigestsJson)
                put("categoryDigests", categoryDigestsJson)
                put("keywordGroups", keywordDigestsArr)
            }

            for ((endpointId, peerName) in targets) {
                if (!_isMeshActive.value || !directPhysicalPeers.containsKey(endpointId)) continue
                val trackerKey = stagingKey(endpointId, sessionId)
                val tracker = OutgoingPeerSyncTracker(
                    sessionId = sessionId,
                    endpointId = endpointId,
                    peerName = peerName,
                    senderItemsByBarcode = emptyMap(),
                    senderCategoriesByName = categoriesByName,
                    isUnifiedSync = true,
                    unifiedFieldSelection = fieldSelection,
                    senderKeywordGroups = effectiveKeywords,
                    senderRawItemsByBarcode = rawItemsByBarcode
                )
                outgoingPeerSyncTrackers[trackerKey] = tracker
                schedulePerPeerSyncWatchdog(tracker, 25_000L, "Timed out waiting for peer diff response.")
                sendSyncControlPayloadSmart(endpointId, sessionId, peerName, reqJson, "req") {
                    failSinglePeerTracker(tracker, "Failed sending sync request to $peerName.")
                }
            }
        }
    }

    private fun schedulePerPeerSyncWatchdog(
        tracker: OutgoingPeerSyncTracker,
        timeoutMs: Long,
        timeoutMessage: String
    ) {
        tracker.watchdogJob?.cancel()
        tracker.watchdogJob = coroutineScope.launch {
            delay(timeoutMs)
            if (tracker.hasReceivedStageConfirmation || tracker.isCompletedOrUpToDate || tracker.isFailed) {
                return@launch
            }
            // Also cancel active file payload if one is stuck so receiver never receives a late orphan
            tracker.activeFilePayloadId?.let { pid ->
                try {
                    getConnectionsClientSafely()?.cancelPayload(pid)
                } catch (_: Throwable) {
                }
                outgoingFilePayloads.remove(pid)?.let { UnifiedSyncArchiveCodec.cleanupFileQuietly(it.tempFile) }
            }
            activeBulkTransferEndpoints.remove(tracker.endpointId)
            sendSyncCancelControl(tracker.endpointId, tracker.sessionId)
            failSinglePeerTracker(tracker, "${tracker.peerName}: $timeoutMessage")
        }
    }

    private fun failSinglePeerTracker(tracker: OutgoingPeerSyncTracker, reason: String) {
        if (tracker.isCompletedOrUpToDate || tracker.hasReceivedStageConfirmation || tracker.isFailed) return
        tracker.isFailed = true
        tracker.sendJob?.cancel()
        tracker.confirmationPingJob?.cancel()
        tracker.watchdogJob?.cancel()
        tracker.activeFilePayloadId?.let { pid ->
            outgoingFilePayloads.remove(pid)?.let { meta ->
                meta.stallWatchdogJob?.cancel()
                UnifiedSyncArchiveCodec.cleanupFileQuietly(meta.tempFile)
            }
        }
        tracker.activeTempZipFile?.let { UnifiedSyncArchiveCodec.cleanupFileQuietly(it) }
        tracker.activeTempZipFile = null
        activeBulkTransferEndpoints.remove(tracker.endpointId)

        val current = _catalogSyncProgress.value
        if (current.sessionId == tracker.sessionId) {
            val updatedPeers = current.peerStatuses.toMutableMap()
            updatedPeers[tracker.peerName] = reason
            val sessionTrackers = outgoingPeerSyncTrackers.values.filter { it.sessionId == tracker.sessionId }
            val allDoneOrFailed = sessionTrackers.isNotEmpty() && sessionTrackers.all { it.isCompletedOrUpToDate || it.isFailed }
            val anySucceeded = sessionTrackers.any { it.isCompletedOrUpToDate }
            val nextPhase = when {
                allDoneOrFailed && anySucceeded -> CatalogSyncPhase.COMPLETED
                allDoneOrFailed -> CatalogSyncPhase.FAILED_DISCONNECTED
                else -> current.phase
            }
            _catalogSyncProgress.value = current.copy(
                phase = nextPhase,
                statusMessage = reason,
                peerStatuses = updatedPeers
            )
        }
    }

    private fun sendSyncCancelControl(endpointId: String, sessionId: String) {
        if (sessionId.isBlank()) return
        val cancelJson = JSONObject().apply {
            put("msgType", "UNIFIED_SYNC_CANCEL")
            put("sessionId", sessionId)
            put("senderDeviceName", _currentDeviceName.value)
        }
        try {
            val wireBytes = "${SYNC_PAYLOAD_PREFIX}$cancelJson".toByteArray(Charsets.UTF_8)
            getConnectionsClientSafely()?.sendPayload(endpointId, Payload.fromBytes(wireBytes))
        } catch (_: Throwable) {
        }
    }

    private fun sendSyncControlPayloadSmart(
        endpointId: String,
        sessionId: String,
        peerName: String,
        json: JSONObject,
        filePrefix: String,
        onSendFailure: (() -> Unit)? = null
    ) {
        val wireBytes = "$SYNC_PAYLOAD_PREFIX$json".toByteArray(Charsets.UTF_8)
        if (wireBytes.size <= SYNC_CONTROL_BYTES_THRESHOLD) {
            sendCatalogSyncControlMessage(endpointId, json, onSendFailure = onSendFailure)
            return
        }
        coroutineScope.launch(Dispatchers.IO) {
            val zipFile = UnifiedSyncArchiveCodec.packControlJsonToZipFile(appContext, filePrefix, sessionId, json)
            if (zipFile == null) {
                onSendFailure?.invoke()
                return@launch
            }
            val client = getConnectionsClientSafely()
            if (client == null) {
                UnifiedSyncArchiveCodec.cleanupFileQuietly(zipFile)
                onSendFailure?.invoke()
                return@launch
            }
            try {
                val payload = Payload.fromFile(zipFile)
                sendSyncFileKindHeader(
                    endpointId = endpointId,
                    sessionId = sessionId,
                    payloadId = payload.id,
                    kind = FILE_KIND_CONTROL,
                    totalBytes = zipFile.length()
                )
                val meta = OutgoingFileTransferMeta(
                    payloadId = payload.id,
                    endpointId = endpointId,
                    peerName = peerName,
                    sessionId = sessionId,
                    tempFile = zipFile,
                    isSyncBundle = false
                )
                outgoingFilePayloads[payload.id] = meta
                activeBulkTransferEndpoints.add(endpointId)
                client.sendPayload(endpointId, payload)
                    .addOnFailureListener { e ->
                        outgoingFilePayloads.remove(payload.id)
                        activeBulkTransferEndpoints.remove(endpointId)
                        UnifiedSyncArchiveCodec.cleanupFileQuietly(zipFile)
                        AppLog.e(TAG, "Failed sending control ZIP ($filePrefix) to $endpointId", e)
                        onSendFailure?.invoke()
                    }
            } catch (t: Throwable) {
                activeBulkTransferEndpoints.remove(endpointId)
                UnifiedSyncArchiveCodec.cleanupFileQuietly(zipFile)
                AppLog.e(TAG, "Exception sending control ZIP ($filePrefix) to $endpointId", t)
                onSendFailure?.invoke()
            }
        }
    }

    private fun handleOutgoingFileTransferUpdate(
        meta: OutgoingFileTransferMeta,
        update: PayloadTransferUpdate
    ) {
        val tracker = outgoingPeerSyncTrackers[stagingKey(meta.endpointId, meta.sessionId)]
        when (update.status) {
            PayloadTransferUpdate.Status.IN_PROGRESS -> {
                if (update.bytesTransferred > meta.lastBytesTransferred) {
                    meta.lastBytesTransferred = update.bytesTransferred
                    meta.totalBytes = update.totalBytes
                    meta.lastProgressAtMs = System.currentTimeMillis()
                    if (tracker != null && meta.isSyncBundle) {
                        schedulePerPeerSyncWatchdog(
                            tracker,
                            FILE_TRANSFER_STALL_TIMEOUT_MS,
                            "Transfer stalled with no progress for ${FILE_TRANSFER_STALL_TIMEOUT_MS / 1000}s."
                        )
                    }
                }
                if (meta.isSyncBundle && update.totalBytes > 0L) {
                    val current = _catalogSyncProgress.value
                    if (current.sessionId == meta.sessionId) {
                        val rawFraction = (update.bytesTransferred.toFloat() / update.totalBytes.toFloat()).coerceIn(0f, 1f)
                        val fraction = maxOf(current.transferProgressFraction, rawFraction)
                        val updatedPeers = current.peerStatuses.toMutableMap()
                        updatedPeers[meta.peerName] = "Sending ${formatTransferBytes(update.bytesTransferred)} / ${formatTransferBytes(update.totalBytes)}"
                        _catalogSyncProgress.value = current.copy(
                            phase = CatalogSyncPhase.SENDING_CHUNKS,
                            bytesTransferred = maxOf(current.bytesTransferred, update.bytesTransferred).coerceAtMost(update.totalBytes),
                            totalBytes = update.totalBytes,
                            transferProgressFraction = fraction,
                            statusMessage = "Sending ${formatTransferBytes(update.bytesTransferred)} / ${formatTransferBytes(update.totalBytes)} to ${meta.peerName}…",
                            peerStatuses = updatedPeers
                        )
                    }
                }
            }
            PayloadTransferUpdate.Status.SUCCESS -> {
                outgoingFilePayloads.remove(update.payloadId)
                meta.stallWatchdogJob?.cancel()
                if (outgoingFilePayloads.values.none { it.endpointId == meta.endpointId } &&
                    incomingFilePayloads.values.none { it.first == meta.endpointId }
                ) {
                    activeBulkTransferEndpoints.remove(meta.endpointId)
                }
                UnifiedSyncArchiveCodec.cleanupFileQuietly(meta.tempFile)
                if (tracker != null && meta.isSyncBundle) {
                    tracker.activeFilePayloadId = null
                    tracker.activeTempZipFile = null
                    tracker.allChunksDispatchedToGms = true
                    tracker.allChunksConfirmedByGms = true
                    val current = _catalogSyncProgress.value
                    if (current.sessionId == meta.sessionId && !tracker.hasReceivedStageConfirmation) {
                        val updatedPeers = current.peerStatuses.toMutableMap()
                        updatedPeers[meta.peerName] = "Verifying archive integrity on ${meta.peerName}…"
                        _catalogSyncProgress.value = current.copy(
                            transferProgressFraction = 1f,
                            statusMessage = "Transfer complete — verifying on ${meta.peerName}…",
                            peerStatuses = updatedPeers
                        )
                    }
                    schedulePerPeerSyncWatchdog(
                        tracker,
                        STAGED_CONFIRM_TIMEOUT_MS,
                        "Timed out waiting for receiver archive verification."
                    )
                }
            }
            PayloadTransferUpdate.Status.FAILURE,
            PayloadTransferUpdate.Status.CANCELED -> {
                outgoingFilePayloads.remove(update.payloadId)
                meta.stallWatchdogJob?.cancel()
                if (outgoingFilePayloads.values.none { it.endpointId == meta.endpointId } &&
                    incomingFilePayloads.values.none { it.first == meta.endpointId }
                ) {
                    activeBulkTransferEndpoints.remove(meta.endpointId)
                }
                UnifiedSyncArchiveCodec.cleanupFileQuietly(meta.tempFile)
                if (tracker != null) {
                    sendSyncCancelControl(meta.endpointId, meta.sessionId)
                    failSinglePeerTracker(
                        tracker,
                        if (update.status == PayloadTransferUpdate.Status.CANCELED) {
                            "Transfer canceled with ${meta.peerName}."
                        } else {
                            "Transfer failed with ${meta.peerName}."
                        }
                    )
                }
            }
            else -> Unit
        }
    }

    private fun hasActiveNonControlIncomingFiles(): Boolean {
        return incomingFilePayloads.keys.any { incomingExpectedFileKinds[it] != FILE_KIND_CONTROL }
    }

    private fun sendSyncFileKindHeader(
        endpointId: String,
        sessionId: String,
        payloadId: Long,
        kind: String,
        totalBytes: Long
    ) {
        try {
            val header = JSONObject().apply {
                put("msgType", "SYNC_FILE_KIND")
                put("sessionId", sessionId)
                put("payloadId", payloadId)
                put("kind", kind)
                put("totalBytes", totalBytes)
            }
            val wireBytes = "$SYNC_PAYLOAD_PREFIX$header".toByteArray(Charsets.UTF_8)
            getConnectionsClientSafely()?.sendPayload(endpointId, Payload.fromBytes(wireBytes))
        } catch (_: Throwable) {
        }
    }

    internal fun handleIncomingFilePayloadForTesting(
        payloadId: Long,
        endpointId: String,
        status: Int,
        bytesTransferred: Long,
        totalBytes: Long
    ) {
        val peerName = endpointNamesCache[endpointId] ?: directPhysicalPeers[endpointId] ?: "Peer Register"
        val expectedKind = incomingExpectedFileKinds[payloadId]
        when (status) {
            PayloadTransferUpdate.Status.IN_PROGRESS -> {
                if (expectedKind == FILE_KIND_CONTROL) return
                if (totalBytes > 0L) {
                    val prevBytes = incomingFileLastBytes[payloadId] ?: 0L
                    val safeBytes = maxOf(prevBytes, bytesTransferred).coerceAtMost(totalBytes)
                    incomingFileLastBytes[payloadId] = safeBytes
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress(
                        payloadId = payloadId,
                        senderDeviceName = peerName,
                        isReceiving = true,
                        bytesTransferred = safeBytes,
                        totalBytes = totalBytes,
                        isUnpacking = false,
                        statusMessage = "Receiving ${formatTransferBytes(safeBytes)} / ${formatTransferBytes(totalBytes)} from $peerName…"
                    )
                }
            }
            PayloadTransferUpdate.Status.SUCCESS -> {
                val prevProgress = _incomingSyncTransferProgress.value
                val finalTotal = if (totalBytes > 0L) totalBytes else prevProgress.totalBytes
                incomingFilePayloads.remove(payloadId)
                incomingFileLastBytes.remove(payloadId)
                val kind = incomingExpectedFileKinds.remove(payloadId)
                if (kind != FILE_KIND_CONTROL) {
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress(
                        payloadId = payloadId,
                        senderDeviceName = peerName,
                        isReceiving = true,
                        bytesTransferred = finalTotal.coerceAtLeast(1L),
                        totalBytes = finalTotal.coerceAtLeast(1L),
                        isUnpacking = true,
                        statusMessage = "Verifying sync package from $peerName…"
                    )
                } else if (!hasActiveNonControlIncomingFiles() && prevProgress.payloadId == payloadId) {
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
                }
            }
            PayloadTransferUpdate.Status.FAILURE,
            PayloadTransferUpdate.Status.CANCELED -> {
                incomingFilePayloads.remove(payloadId)
                incomingFileLastBytes.remove(payloadId)
                val kind = incomingExpectedFileKinds.remove(payloadId)
                if (kind != FILE_KIND_CONTROL) {
                    onIncomingSyncError?.invoke("Incoming sync from $peerName was interrupted")
                }
                if (!hasActiveNonControlIncomingFiles()) {
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
                }
            }
        }
    }

    internal fun recordIncomingFilePayloadRegistrationForTesting(payloadId: Long, endpointId: String, payload: Payload) {
        incomingFilePayloads[payloadId] = endpointId to payload
        val peerName = endpointNamesCache[endpointId] ?: directPhysicalPeers[endpointId] ?: "Peer Register"
        if (incomingExpectedFileKinds[payloadId] != FILE_KIND_CONTROL) {
            incomingFileLastBytes.remove(payloadId)
            _incomingSyncTransferProgress.value = IncomingSyncTransferProgress(
                payloadId = payloadId,
                senderDeviceName = peerName,
                isReceiving = true,
                bytesTransferred = 0L,
                totalBytes = 0L,
                isUnpacking = false,
                statusMessage = "Receiving sync from $peerName…"
            )
        }
    }

    private fun handleIncomingFileTransferUpdate(
        payloadId: Long,
        endpointId: String,
        payload: Payload,
        update: PayloadTransferUpdate
    ) {
        val peerName = endpointNamesCache[endpointId] ?: directPhysicalPeers[endpointId] ?: "Peer Register"
        val expectedKind = incomingExpectedFileKinds[payloadId]
        when (update.status) {
            PayloadTransferUpdate.Status.IN_PROGRESS -> {
                if (expectedKind == FILE_KIND_CONTROL) return
                if (update.totalBytes > 0L) {
                    val prevBytes = incomingFileLastBytes[payloadId] ?: 0L
                    val safeBytes = maxOf(prevBytes, update.bytesTransferred).coerceAtMost(update.totalBytes)
                    incomingFileLastBytes[payloadId] = safeBytes
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress(
                        payloadId = payloadId,
                        senderDeviceName = peerName,
                        isReceiving = true,
                        bytesTransferred = safeBytes,
                        totalBytes = update.totalBytes,
                        isUnpacking = false,
                        statusMessage = "Receiving ${formatTransferBytes(safeBytes)} / ${formatTransferBytes(update.totalBytes)} from $peerName…"
                    )
                }
            }
            PayloadTransferUpdate.Status.SUCCESS -> {
                val prevProgress = _incomingSyncTransferProgress.value
                val finalTotal = if (update.totalBytes > 0L) update.totalBytes else prevProgress.totalBytes
                incomingFilePayloads.remove(payloadId)
                incomingFileLastBytes.remove(payloadId)
                val kind = incomingExpectedFileKinds.remove(payloadId)
                if (outgoingFilePayloads.values.none { it.endpointId == endpointId } &&
                    incomingFilePayloads.values.none { it.first == endpointId }
                ) {
                    activeBulkTransferEndpoints.remove(endpointId)
                }
                if (kind != FILE_KIND_CONTROL) {
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress(
                        payloadId = payloadId,
                        senderDeviceName = peerName,
                        isReceiving = true,
                        bytesTransferred = finalTotal.coerceAtLeast(1L),
                        totalBytes = finalTotal.coerceAtLeast(1L),
                        isUnpacking = true,
                        statusMessage = "Verifying sync package from $peerName…"
                    )
                } else if (!hasActiveNonControlIncomingFiles() && prevProgress.payloadId == payloadId) {
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
                }
                coroutineScope.launch(Dispatchers.IO) {
                    val fileObj = payload.asFile()
                    val inputStream = try {
                        val pfd = fileObj?.asParcelFileDescriptor()
                        if (pfd != null) {
                            ParcelFileDescriptor.AutoCloseInputStream(pfd)
                        } else {
                            fileObj?.asUri()?.let { appContext.contentResolver.openInputStream(it) }
                        }
                    } catch (t: Throwable) {
                        AppLog.e(TAG, "Failed opening incoming Nearby file payload $payloadId", t)
                        null
                    }

                    if (inputStream == null) {
                        if (kind != FILE_KIND_CONTROL) {
                            onIncomingSyncError?.invoke("Incoming sync from $peerName could not be read")
                        }
                        if (!hasActiveNonControlIncomingFiles()) {
                            _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
                        }
                        return@launch
                    }

                    val unpacked = UnifiedSyncArchiveCodec.unpackArchiveFromStream(appContext, inputStream)

                    // Delete Nearby's temporary received copy so Downloads/Nearby never leaks storage
                    try {
                        fileObj?.asUri()?.let { uri ->
                            appContext.contentResolver.delete(uri, null, null)
                        }
                    } catch (_: Throwable) {
                    }
                    try {
                        @Suppress("DEPRECATION")
                        fileObj?.asJavaFile()?.delete()
                    } catch (_: Throwable) {
                    }

                    if (unpacked is UnifiedSyncArchiveCodec.UnpackedSyncArchive.Invalid) {
                        onIncomingSyncError?.invoke("Incoming sync archive was corrupted or incomplete")
                    }

                    if (!hasActiveNonControlIncomingFiles()) {
                        _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
                    }

                    handleUnpackedIncomingSyncArchive(endpointId, unpacked)
                }
            }
            PayloadTransferUpdate.Status.FAILURE,
            PayloadTransferUpdate.Status.CANCELED -> {
                incomingFilePayloads.remove(payloadId)
                incomingFileLastBytes.remove(payloadId)
                val kind = incomingExpectedFileKinds.remove(payloadId)
                if (outgoingFilePayloads.values.none { it.endpointId == endpointId } &&
                    incomingFilePayloads.values.none { it.first == endpointId }
                ) {
                    activeBulkTransferEndpoints.remove(endpointId)
                }
                if (kind != FILE_KIND_CONTROL) {
                    onIncomingSyncError?.invoke("Incoming sync from $peerName was interrupted")
                }
                if (!hasActiveNonControlIncomingFiles()) {
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
                }
            }
            else -> Unit
        }
    }

    internal fun handleUnpackedIncomingSyncArchive(
        endpointId: String,
        unpacked: UnifiedSyncArchiveCodec.UnpackedSyncArchive
    ) {
        when (unpacked) {
            is UnifiedSyncArchiveCodec.UnpackedSyncArchive.ControlJson -> {
                handleIncomingCatalogSyncMessage(endpointId, "$SYNC_PAYLOAD_PREFIX${unpacked.json}")
            }
            is UnifiedSyncArchiveCodec.UnpackedSyncArchive.SyncBundle -> {
                if (cancelledSyncSessionIds.remove(unpacked.sessionId)) {
                    UnifiedSyncArchiveCodec.cleanupStagingDir(unpacked.stagingDirPath)
                    return
                }
                val key = stagingKey(endpointId, unpacked.sessionId)
                val cachedResp = completedIncomingSyncResponses[key]
                if (cachedResp != null) {
                    UnifiedSyncArchiveCodec.cleanupStagingDir(unpacked.stagingDirPath)
                    sendCatalogSyncControlMessage(endpointId, cachedResp)
                    return
                }
                promoteIncomingSyncBundleToOffer(endpointId, unpacked)
            }
            is UnifiedSyncArchiveCodec.UnpackedSyncArchive.Invalid -> {
                AppLog.w(TAG, "Invalid incoming sync archive from $endpointId: ${unpacked.reason}")
                val badSession = unpacked.sessionId
                if (!badSession.isNullOrBlank()) {
                    val failResp = JSONObject().apply {
                        put("msgType", "SYNC_STAGING_INCOMPLETE")
                        put("sessionId", badSession)
                        put("receiverDeviceName", _currentDeviceName.value)
                        put("reason", unpacked.reason)
                    }
                    sendCatalogSyncControlMessage(endpointId, failResp)
                }
            }
        }
    }

    private fun promoteIncomingSyncBundleToOffer(
        endpointId: String,
        bundle: UnifiedSyncArchiveCodec.UnpackedSyncArchive.SyncBundle
    ) {
        val localItemsMap = try {
            (localCatalogItemsProvider?.invoke() ?: emptyList())
                .associateBy { it.barcode.trim() }
        } catch (_: Throwable) {
            emptyMap()
        }
        val localCategoriesMap = try {
            (localCategoriesProvider?.invoke() ?: emptyList())
                .associateBy { it.name.trim().lowercase() }
        } catch (_: Throwable) {
            emptyMap()
        }
        val localKwGroups = try {
            localKeywordGroupsProvider?.invoke() ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }

        val fields = bundle.fieldSelection
        val candidates = mutableListOf<UnifiedSyncItemCandidate>()

        for (inc in bundle.items) {
            val cleanBarcode = inc.barcode.trim()
            if (cleanBarcode.isEmpty()) continue
            val local = localItemsMap[cleanBarcode]
            if (local == null) {
                val differing = mutableListOf("Barcodes")
                val forced = mutableListOf<String>()
                val defaultAccepted = mutableListOf("Barcodes")

                if (fields.syncNames && inc.name.isNotBlank() && inc.name.trim() != cleanBarcode) {
                    differing.add("Names"); defaultAccepted.add("Names")
                    if (fields.forceNames) forced.add("Names")
                }
                if (fields.syncPrices && inc.price.isNotBlank()) {
                    differing.add("Prices"); defaultAccepted.add("Prices")
                    if (fields.forcePrices) forced.add("Prices")
                }
                if (fields.syncCategories && inc.category.isNotBlank() && !inc.category.trim().equals("GENERAL", ignoreCase = true)) {
                    differing.add("Categories"); defaultAccepted.add("Categories")
                    if (fields.forceCategories) forced.add("Categories")
                }
                if (fields.syncNotes && inc.notes.isNotBlank()) {
                    differing.add("Notes"); defaultAccepted.add("Notes")
                    if (fields.forceNotes) forced.add("Notes")
                }
                if (fields.syncPhotos && !inc.stagedPhotoPath.isNullOrBlank()) {
                    differing.add("Item Photos"); defaultAccepted.add("Item Photos")
                    if (fields.forcePhotos) forced.add("Item Photos")
                }

                candidates.add(
                    UnifiedSyncItemCandidate(
                        barcode = cleanBarcode,
                        isNewBarcode = true,
                        localItem = null,
                        incomingItem = inc,
                        differingFields = differing,
                        forcedFields = forced,
                        defaultAcceptedFields = defaultAccepted
                    )
                )
            } else {
                val differing = mutableListOf<String>()
                val forced = mutableListOf<String>()
                val defaultAccepted = mutableListOf<String>()

                val incNameValid = inc.name.isNotBlank() && inc.name.trim() != cleanBarcode
                val localNameEmpty = local.name.isBlank() || local.name.trim() == cleanBarcode
                if (fields.syncNames && incNameValid &&
                    if (fields.forceNames) inc.name.trim() != local.name.trim() else localNameEmpty
                ) {
                    differing.add("Names"); defaultAccepted.add("Names")
                    if (fields.forceNames) forced.add("Names")
                }

                val incPriceValid = inc.price.isNotBlank()
                val localPriceEmpty = local.price.isBlank()
                if (fields.syncPrices && incPriceValid &&
                    if (fields.forcePrices) inc.price.trim() != local.price.trim() else localPriceEmpty
                ) {
                    differing.add("Prices"); defaultAccepted.add("Prices")
                    if (fields.forcePrices) forced.add("Prices")
                }

                val incCatValid = inc.category.isNotBlank() && !inc.category.trim().equals("GENERAL", ignoreCase = true)
                val localCatEmpty = local.category.isBlank() || local.category.trim().equals("GENERAL", ignoreCase = true)
                if (fields.syncCategories && incCatValid &&
                    if (fields.forceCategories) !inc.category.trim().equals(local.category.trim(), ignoreCase = true) else localCatEmpty
                ) {
                    differing.add("Categories"); defaultAccepted.add("Categories")
                    if (fields.forceCategories) forced.add("Categories")
                }

                val incNotesValid = inc.notes.isNotBlank()
                val localNotesEmpty = local.notes.isBlank()
                if (fields.syncNotes && incNotesValid &&
                    if (fields.forceNotes) inc.notes.trim() != local.notes.trim() else localNotesEmpty
                ) {
                    differing.add("Notes"); defaultAccepted.add("Notes")
                    if (fields.forceNotes) forced.add("Notes")
                }

                val incPhotoSha = inc.photoSha256?.trim().orEmpty()
                val hasIncomingPhoto = !inc.stagedPhotoPath.isNullOrBlank()
                val localPhotoSha = if (local.imagePath.isNotBlank()) {
                    VisualFeatureExtractor.computeImageFileSha256(local.imagePath, appContext)
                } else {
                    ""
                }
                val photoShouldInclude = fields.syncPhotos && hasIncomingPhoto &&
                    if (fields.forcePhotos) {
                        incPhotoSha.isEmpty() || !incPhotoSha.equals(localPhotoSha, ignoreCase = true)
                    } else {
                        localPhotoSha.isEmpty()
                    }
                if (photoShouldInclude) {
                    differing.add("Item Photos"); defaultAccepted.add("Item Photos")
                    if (fields.forcePhotos) forced.add("Item Photos")
                }

                if (differing.isNotEmpty()) {
                    candidates.add(
                        UnifiedSyncItemCandidate(
                            barcode = cleanBarcode,
                            isNewBarcode = false,
                            localItem = local,
                            incomingItem = inc,
                            differingFields = differing,
                            forcedFields = forced,
                            defaultAcceptedFields = defaultAccepted
                        )
                    )
                }
            }
        }

        val filteredCategories = if (fields.syncCategories) {
            bundle.categories.filter { incCat ->
                val localCat = localCategoriesMap[incCat.name.trim().lowercase()]
                localCat == null || (fields.forceCategories && !localCat.iconKey.trim().ifBlank { "BASKET" }.equals(incCat.iconKey.trim().ifBlank { "BASKET" }, ignoreCase = true))
            }
        } else {
            emptyList()
        }

        val filteredKeywords = if (fields.syncKeywords) {
            bundle.keywordGroups.filter { incGroup ->
                val matchingLocal = localKwGroups.find { lg ->
                    lg.id == incGroup.id ||
                        lg.words.any { lw -> incGroup.words.any { iw -> lw.equals(iw, ignoreCase = true) } }
                }
                if (matchingLocal == null) incGroup.words.isNotEmpty()
                else incGroup.words.any { iw -> matchingLocal.words.none { lw -> lw.equals(iw, ignoreCase = true) } }
            }
        } else {
            emptyList()
        }

        val key = stagingKey(endpointId, bundle.sessionId)
        if (candidates.isEmpty() && filteredCategories.isEmpty() && filteredKeywords.isEmpty()) {
            UnifiedSyncArchiveCodec.cleanupStagingDir(bundle.stagingDirPath)
            val upToDateResp = JSONObject().apply {
                put("msgType", "UNIFIED_SYNC_ALREADY_UP_TO_DATE")
                put("sessionId", bundle.sessionId)
                put("receiverDeviceName", _currentDeviceName.value)
            }
            completedIncomingSyncResponses[key] = upToDateResp
            sendCatalogSyncControlMessage(endpointId, upToDateResp)
            return
        }

        val offer = UnifiedSyncOffer(
            sessionId = bundle.sessionId,
            senderEndpointId = endpointId,
            senderDeviceName = bundle.senderDeviceName,
            fieldSelection = fields,
            itemCandidates = candidates,
            categories = filteredCategories,
            keywordGroups = filteredKeywords,
            stagingDirPath = bundle.stagingDirPath
        )

        var addedOffer = false
        synchronized(this) {
            val existing = _pendingUnifiedSyncOffers.value
            if (existing.none { it.sessionId == bundle.sessionId }) {
                _pendingUnifiedSyncOffers.value = existing + offer
                addedOffer = true
            }
        }
        if (!addedOffer) {
            UnifiedSyncArchiveCodec.cleanupStagingDir(bundle.stagingDirPath)
            return
        }

        ScanSoundPlayer.playBeamReceived()

        val stagedOk = JSONObject().apply {
            put("msgType", "UNIFIED_SYNC_STAGED_OK")
            put("sessionId", bundle.sessionId)
            put("receiverDeviceName", _currentDeviceName.value)
            put("stagedNewCount", candidates.count { it.isNewBarcode })
            put("stagedUpdateCount", candidates.count { !it.isNewBarcode })
            put("stagedCategoriesCount", filteredCategories.size)
            put("stagedKeywordsCount", filteredKeywords.size)
        }
        completedIncomingSyncResponses[key] = stagedOk
        sendCatalogSyncControlMessage(endpointId, stagedOk)
    }

    private fun handleUnifiedSyncReqV2(endpointId: String, senderName: String, sessionId: String, json: JSONObject) {
        val fieldSelection = UnifiedSyncFieldSelection.fromJson(json.optJSONObject("fieldSelection"))
        val itemDigestsObj = json.optJSONObject("itemDigests") ?: JSONObject()
        val categoryDigestsObj = json.optJSONObject("categoryDigests") ?: JSONObject()
        val kwArr = json.optJSONArray("keywordGroups") ?: JSONArray()

        val localItemsMap = try {
            (localCatalogItemsProvider?.invoke() ?: emptyList()).associateBy { it.barcode.trim() }
        } catch (_: Throwable) {
            emptyMap()
        }
        val localCategoriesMap = try {
            (localCategoriesProvider?.invoke() ?: emptyList()).associateBy { it.name.trim().lowercase() }
        } catch (_: Throwable) {
            emptyMap()
        }
        val localKwGroups = try {
            localKeywordGroupsProvider?.invoke() ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }

        val missingBarcodesArr = JSONArray()
        val updatedBarcodesArr = JSONArray()
        val needPhotoBarcodesArr = JSONArray()

        val itemKeys = itemDigestsObj.keys()
        while (itemKeys.hasNext()) {
            val barcode = itemKeys.next().trim()
            if (barcode.isEmpty()) continue
            val digestObj = itemDigestsObj.optJSONObject(barcode) ?: continue
            val senderN = digestObj.optString("n", "")
            val senderP = digestObj.optString("p", "")
            val senderC = digestObj.optString("c", "")
            val senderNt = digestObj.optString("nt", "")
            val senderPh = digestObj.optString("ph", "").lowercase()

            val localItem = localItemsMap[barcode]
            if (localItem == null) {
                missingBarcodesArr.put(barcode)
                if (fieldSelection.syncPhotos && senderPh.isNotEmpty()) {
                    needPhotoBarcodesArr.put(barcode)
                }
            } else {
                val localNameDigest = computeNameDigest(localItem.name, barcode)
                val nameDiff = fieldSelection.syncNames && senderN.isNotEmpty() &&
                    if (fieldSelection.forceNames) senderN != localNameDigest else localNameDigest.isEmpty()

                val localPriceDigest = computeFieldDigest(localItem.price)
                val priceDiff = fieldSelection.syncPrices && senderP.isNotEmpty() &&
                    if (fieldSelection.forcePrices) senderP != localPriceDigest else localPriceDigest.isEmpty()

                val localCatDigest = computeCategoryDigest(localItem.category)
                val catDiff = fieldSelection.syncCategories && senderC.isNotEmpty() &&
                    if (fieldSelection.forceCategories) senderC != localCatDigest else localCatDigest.isEmpty()

                val localNotesDigest = computeFieldDigest(localItem.notes)
                val notesDiff = fieldSelection.syncNotes && senderNt.isNotEmpty() &&
                    if (fieldSelection.forceNotes) senderNt != localNotesDigest else localNotesDigest.isEmpty()

                val photoDiff = if (fieldSelection.syncPhotos && senderPh.isNotEmpty()) {
                    val localPhotoSha = if (localItem.imagePath.isNotBlank()) {
                        VisualFeatureExtractor.computeImageFileSha256(localItem.imagePath, appContext)
                    } else {
                        ""
                    }
                    if (fieldSelection.forcePhotos) {
                        !senderPh.equals(localPhotoSha, ignoreCase = true)
                    } else {
                        localPhotoSha.isEmpty()
                    }
                } else {
                    false
                }

                if (nameDiff || priceDiff || catDiff || notesDiff || photoDiff) {
                    updatedBarcodesArr.put(barcode)
                    if (photoDiff) needPhotoBarcodesArr.put(barcode)
                }
            }
        }

        val differingCategoriesArr = JSONArray()
        if (fieldSelection.syncCategories) {
            val catKeys = categoryDigestsObj.keys()
            while (catKeys.hasNext()) {
                val lowerCatName = catKeys.next().trim().lowercase()
                if (lowerCatName.isEmpty()) continue
                val senderIconKey = categoryDigestsObj.optString(lowerCatName, "BASKET").ifBlank { "BASKET" }
                val localCat = localCategoriesMap[lowerCatName]
                if (localCat == null || (fieldSelection.forceCategories && !localCat.iconKey.trim().ifBlank { "BASKET" }.equals(senderIconKey, ignoreCase = true))) {
                    differingCategoriesArr.put(lowerCatName)
                }
            }
        }

        val differingKeywordIdsArr = JSONArray()
        if (fieldSelection.syncKeywords) {
            for (i in 0 until kwArr.length()) {
                val kwObj = kwArr.optJSONObject(i) ?: continue
                val incGroup = CatalogSyncKeywordGroupPayload.fromJson(kwObj) ?: continue
                val matchingLocal = localKwGroups.find { lg ->
                    lg.id == incGroup.id ||
                        lg.words.any { lw -> incGroup.words.any { iw -> lw.equals(iw, ignoreCase = true) } }
                }
                val hasDiff = if (matchingLocal == null) incGroup.words.isNotEmpty()
                else incGroup.words.any { iw -> matchingLocal.words.none { lw -> lw.equals(iw, ignoreCase = true) } }
                if (hasDiff) differingKeywordIdsArr.put(incGroup.id)
            }
        }

        val diffResp = JSONObject().apply {
            put("msgType", "UNIFIED_SYNC_DIFF_RESP")
            put("archiveType", UnifiedSyncArchiveCodec.ARCHIVE_TYPE_DIFF_RESP)
            put("protocolVersion", UnifiedSyncArchiveCodec.SYNC_PROTOCOL_VERSION)
            put("sessionId", sessionId)
            put("receiverDeviceName", _currentDeviceName.value)
            put("missingBarcodes", missingBarcodesArr)
            put("updatedBarcodes", updatedBarcodesArr)
            put("needPhotoBarcodes", needPhotoBarcodesArr)
            put("differingCategories", differingCategoriesArr)
            put("differingKeywordIds", differingKeywordIdsArr)
        }
        emitDiagnosticLog(
            level = DiagnosticLogLevel.INFO,
            phase = MeshHandshakePhase.PAYLOAD_ACK,
            endpointId = endpointId,
            peerName = senderName,
            message = "Unified sync V2 diff: ${missingBarcodesArr.length()} missing, ${updatedBarcodesArr.length()} updated, ${needPhotoBarcodesArr.length()} photos"
        )
        sendSyncControlPayloadSmart(endpointId, sessionId, senderName, diffResp, "diff")
    }

    private fun handleUnifiedSyncDiffRespV2(
        endpointId: String,
        sessionId: String,
        tracker: OutgoingPeerSyncTracker,
        receiverName: String,
        json: JSONObject
    ) {
        tracker.watchdogJob?.cancel()
        val fields = tracker.unifiedFieldSelection

        fun parseStringList(arr: JSONArray?): List<String> {
            if (arr == null) return emptyList()
            val list = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val s = arr.optString(i, "").trim()
                if (s.isNotEmpty()) list.add(s)
            }
            return list
        }

        val missingList = parseStringList(json.optJSONArray("missingBarcodes")).distinct()
        val updatedList = parseStringList(json.optJSONArray("updatedBarcodes")).distinct()
        val needPhotoSet = parseStringList(json.optJSONArray("needPhotoBarcodes")).toHashSet()
        val diffCatSet = parseStringList(json.optJSONArray("differingCategories")).map { it.lowercase() }.toHashSet()
        val diffKwIdSet = parseStringList(json.optJSONArray("differingKeywordIds")).toHashSet()

        val allDifferingBarcodes = (missingList + updatedList).distinct()
        val bundleSources = allDifferingBarcodes.mapNotNull { code ->
            val rawItem = tracker.senderRawItemsByBarcode[code] ?: return@mapNotNull null
            val includePhoto = fields.syncPhotos && needPhotoSet.contains(code) && rawItem.imagePath.isNotBlank()
            val file = if (includePhoto) VisualFeatureExtractor.resolveImageFile(rawItem.imagePath, appContext) else null
            val sha = if (file != null) VisualFeatureExtractor.computeImageFileSha256(file.absolutePath, appContext) else null
            UnifiedSyncArchiveCodec.SyncBundleItemSource(
                item = rawItem,
                includePhoto = includePhoto && file != null,
                sourceImageFile = file,
                photoSha256 = sha
            )
        }

        val categoriesToSend = if (fields.syncCategories) {
            val referencedLower = bundleSources
                .map { it.item.category.trim().lowercase() }
                .filter { it.isNotEmpty() && !it.equals("general", ignoreCase = true) }
                .toSet()
            tracker.senderCategoriesByName
                .filterKeys { it in diffCatSet || it in referencedLower }
                .values
                .toList()
        } else {
            emptyList()
        }

        val keywordsToSend = if (fields.syncKeywords) {
            tracker.senderKeywordGroups.filter { it.id in diffKwIdSet }
        } else {
            emptyList()
        }

        tracker.newItemsSentForPeer = missingList.size
        tracker.updatedItemsSentForPeer = updatedList.size
        tracker.categoriesSentForPeer = categoriesToSend.size
        tracker.keywordsSentForPeer = keywordsToSend.size
        tracker.totalChunksForPeer = bundleSources.size + categoriesToSend.size + keywordsToSend.size

        if (bundleSources.isEmpty() && categoriesToSend.isEmpty() && keywordsToSend.isEmpty()) {
            tracker.isCompletedOrUpToDate = true
            updateSenderSyncProgressAfterPeerUpdate(
                sessionId = sessionId,
                peerName = receiverName,
                peerStatusText = "Already up to date (0 differences in selected attributes)"
            )
            return
        }

        val currentBeforeSend = _catalogSyncProgress.value
        if (currentBeforeSend.sessionId == sessionId) {
            val updatedPeers = currentBeforeSend.peerStatuses.toMutableMap()
            updatedPeers[receiverName] = "Packaging ${bundleSources.size} item(s)…"
            _catalogSyncProgress.value = currentBeforeSend.copy(
                phase = CatalogSyncPhase.SENDING_CHUNKS,
                newItemsSentCount = missingList.size,
                updatedItemsSentCount = updatedList.size,
                categoriesSentCount = categoriesToSend.size,
                keywordsSentCount = keywordsToSend.size,
                missingCount = tracker.totalChunksForPeer,
                statusMessage = "Packaging fast sync archive (${bundleSources.size} item(s))…",
                peerStatuses = updatedPeers
            )
        }

        val zipFile = UnifiedSyncArchiveCodec.packSyncBundleToZipFile(
            context = appContext,
            sessionId = sessionId,
            senderDeviceName = _currentDeviceName.value,
            fieldSelection = fields,
            items = bundleSources,
            categories = categoriesToSend,
            keywordGroups = keywordsToSend
        )
        if (zipFile == null) {
            failSinglePeerTracker(tracker, "Insufficient storage to package sync archive for $receiverName.")
            return
        }
        val client = getConnectionsClientSafely()
        if (client == null || (!directPhysicalPeers.containsKey(endpointId) && hasPhysicalNearbyRadio())) {
            UnifiedSyncArchiveCodec.cleanupFileQuietly(zipFile)
            failSinglePeerTracker(tracker, "Peer $receiverName disconnected before transfer started.")
            return
        }

        try {
            val payload = Payload.fromFile(zipFile)
            val totalFileSize = zipFile.length()
            sendSyncFileKindHeader(
                endpointId = endpointId,
                sessionId = sessionId,
                payloadId = payload.id,
                kind = FILE_KIND_BUNDLE,
                totalBytes = totalFileSize
            )
            tracker.activeFilePayloadId = payload.id
            tracker.activeTempZipFile = zipFile
            val meta = OutgoingFileTransferMeta(
                payloadId = payload.id,
                endpointId = endpointId,
                peerName = receiverName,
                sessionId = sessionId,
                tempFile = zipFile,
                isSyncBundle = true,
                totalBytes = totalFileSize
            )
            outgoingFilePayloads[payload.id] = meta
            activeBulkTransferEndpoints.add(endpointId)
            schedulePerPeerSyncWatchdog(
                tracker,
                FILE_TRANSFER_STALL_TIMEOUT_MS,
                "Transfer stalled with no progress for ${FILE_TRANSFER_STALL_TIMEOUT_MS / 1000}s."
            )

            val currentSending = _catalogSyncProgress.value
            if (currentSending.sessionId == sessionId) {
                _catalogSyncProgress.value = currentSending.copy(
                    phase = CatalogSyncPhase.SENDING_CHUNKS,
                    totalBytes = totalFileSize,
                    bytesTransferred = 0L,
                    transferProgressFraction = 0f,
                    statusMessage = "Sending ${formatTransferBytes(totalFileSize)} to $receiverName…"
                )
            }

            client.sendPayload(endpointId, payload)
                .addOnFailureListener { e ->
                    outgoingFilePayloads.remove(payload.id)
                    activeBulkTransferEndpoints.remove(endpointId)
                    UnifiedSyncArchiveCodec.cleanupFileQuietly(zipFile)
                    sendSyncCancelControl(endpointId, sessionId)
                    failSinglePeerTracker(tracker, "Failed sending archive to $receiverName: ${e.message}")
                }
        } catch (t: Throwable) {
            activeBulkTransferEndpoints.remove(endpointId)
            UnifiedSyncArchiveCodec.cleanupFileQuietly(zipFile)
            sendSyncCancelControl(endpointId, sessionId)
            failSinglePeerTracker(tracker, "Error sending archive to $receiverName: ${t.message}")
        }
    }

    private fun refreshOutgoingSyncWatchdog(sessionId: String, timeoutMs: Long = 25_000L) {
        activeOutgoingSyncWatchdogJob?.cancel()
        activeOutgoingSyncWatchdogJob = coroutineScope.launch {
            delay(timeoutMs)
            val current = _catalogSyncProgress.value
            if (current.sessionId == sessionId &&
                (current.phase == CatalogSyncPhase.COMPARING_CATALOGS || current.phase == CatalogSyncPhase.SENDING_CHUNKS)
            ) {
                val anyStillRunning = outgoingPeerSyncTrackers.values.any {
                    it.sessionId == sessionId && !it.hasReceivedStageConfirmation && !it.isCompletedOrUpToDate && !it.isFailed
                }
                if (anyStillRunning) {
                    _catalogSyncProgress.value = current.copy(
                        phase = CatalogSyncPhase.FAILED_DISCONNECTED,
                        statusMessage = "Sync timed out waiting for peer response. No changes were made."
                    )
                    cancelActiveCatalogSync()
                }
            }
        }
    }

    private fun handleSyncPayloadTransferSuccess(
        endpointId: String,
        payloadId: Long,
        json: JSONObject
    ) {
        val sessionId = json.optString("sessionId", "")
        if (sessionId.isEmpty()) return
        val tracker = outgoingPeerSyncTrackers[stagingKey(endpointId, sessionId)] ?: return
        tracker.pendingChunkPayloadIds.remove(payloadId)
        if (!tracker.hasReceivedStageConfirmation && !tracker.isCompletedOrUpToDate && !tracker.isFailed) {
            refreshOutgoingSyncWatchdog(sessionId, 25_000L)
            if (tracker.allChunksDispatchedToGms && tracker.pendingChunkPayloadIds.isEmpty()) {
                tracker.allChunksConfirmedByGms = true
                startConfirmationPingRetryLoop(tracker)
            }
        }
    }

    private fun startConfirmationPingRetryLoop(tracker: OutgoingPeerSyncTracker) {
        if (tracker.hasReceivedStageConfirmation || tracker.isCompletedOrUpToDate || tracker.isFailed) return
        if (tracker.confirmationPingJob?.isActive == true) return

        val current = _catalogSyncProgress.value
        if (current.sessionId == tracker.sessionId &&
            !tracker.hasReceivedStageConfirmation &&
            !tracker.isCompletedOrUpToDate &&
            !tracker.isFailed
        ) {
            val updatedPeers = current.peerStatuses.toMutableMap()
            updatedPeers[tracker.peerName] = "Verifying delivery confirmation with ${tracker.peerName}…"
            _catalogSyncProgress.value = current.copy(
                statusMessage = "All data chunks transferred — verifying confirmation with ${tracker.peerName}…",
                peerStatuses = updatedPeers
            )
        }

        tracker.confirmationPingJob = coroutineScope.launch {
            for (attempt in 1..6) {
                delay(2_200L)
                if (tracker.hasReceivedStageConfirmation || tracker.isCompletedOrUpToDate || tracker.isFailed) {
                    return@launch
                }
                if (!_isMeshActive.value || (!_connectedPeers.value.containsKey(tracker.endpointId) && hasPhysicalNearbyRadio())) {
                    return@launch
                }
                val commitPing = tracker.commitJsonToPing ?: JSONObject().apply {
                    put("msgType", "UNIFIED_SYNC_COMMIT_OFFER")
                    put("sessionId", tracker.sessionId)
                    put("senderDeviceName", _currentDeviceName.value)
                    put("totalItems", tracker.newItemsSentForPeer + tracker.updatedItemsSentForPeer)
                }
                refreshOutgoingSyncWatchdog(tracker.sessionId, 18_000L)
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.INFO,
                    phase = MeshHandshakePhase.PAYLOAD_ACK,
                    endpointId = tracker.endpointId,
                    peerName = tracker.peerName,
                    message = "Sending confirmation ping #$attempt/6 for session ${tracker.sessionId}"
                )
                sendCatalogSyncControlMessage(tracker.endpointId, commitPing)
            }
        }
    }

    fun resetCatalogSyncProgress() {
        cancelActiveCatalogSync()
        _catalogSyncProgress.value = CatalogSyncProgress()
    }

    fun cancelActiveCatalogSync() {
        activeOutgoingSyncWatchdogJob?.cancel()
        activeOutgoingSyncWatchdogJob = null
        val client = getConnectionsClientSafely()
        outgoingFilePayloads.values.toList().forEach { meta ->
            meta.stallWatchdogJob?.cancel()
            try {
                client?.cancelPayload(meta.payloadId)
            } catch (_: Throwable) {
            }
            UnifiedSyncArchiveCodec.cleanupFileQuietly(meta.tempFile)
            activeBulkTransferEndpoints.remove(meta.endpointId)
        }
        outgoingFilePayloads.clear()
        outgoingPeerSyncTrackers.values.toList().forEach { tracker ->
            tracker.sendJob?.cancel()
            tracker.confirmationPingJob?.cancel()
            tracker.watchdogJob?.cancel()
            tracker.activeTempZipFile?.let { UnifiedSyncArchiveCodec.cleanupFileQuietly(it) }
            if (!tracker.isCompletedOrUpToDate && !tracker.hasReceivedStageConfirmation && !tracker.isFailed) {
                sendSyncCancelControl(tracker.endpointId, tracker.sessionId)
            }
            activeBulkTransferEndpoints.remove(tracker.endpointId)
        }
        outgoingPeerSyncTrackers.clear()
        outgoingSyncPayloadMap.clear()
    }

    /**
     * Discards any incomplete staging sessions from [endpointId] and safely aborts any in-flight
     * outgoing sync to [endpointId] if a connection drops mid-transfer.
     */
    internal fun handlePeerDisconnectedForCatalogSync(endpointId: String, peerName: String) {
        // 0. Clear any pending sync payload transfer trackers for this endpoint
        val removedPayloadIds = outgoingSyncPayloadMap.entries
            .filter { it.value.endpointId == endpointId }
            .map { it.key }
        for (payloadId in removedPayloadIds) {
            outgoingSyncPayloadMap.remove(payloadId)
        }
        val removedFilePayloadIds = outgoingFilePayloads.entries
            .filter { it.value.endpointId == endpointId }
            .map { it.key }
        for (payloadId in removedFilePayloadIds) {
            outgoingFilePayloads.remove(payloadId)?.let { meta ->
                meta.stallWatchdogJob?.cancel()
                UnifiedSyncArchiveCodec.cleanupFileQuietly(meta.tempFile)
            }
        }
        activeBulkTransferEndpoints.remove(endpointId)

        // 1. Receiver side: discard any unverified staging buffers from this disconnected sender
        val removedStagingKeys = incomingCatalogStagingSessions.keys.filter { it.startsWith("$endpointId|") }
        for (key in removedStagingKeys) {
            incomingCatalogStagingSessions.remove(key)
        }
        val removedCompletedKeys = completedIncomingSyncResponses.keys.filter { it.startsWith("$endpointId|") }
        for (key in removedCompletedKeys) {
            completedIncomingSyncResponses.remove(key)
        }

        // 2. Sender side: if we were syncing to this peer, abort its tracker and report safe rollback
        val affectedTrackers = outgoingPeerSyncTrackers.entries.filter { it.value.endpointId == endpointId }
        if (affectedTrackers.isNotEmpty()) {
            for ((_, tracker) in affectedTrackers) {
                if (!tracker.isCompletedOrUpToDate && !tracker.hasReceivedStageConfirmation) {
                    tracker.isFailed = true
                    tracker.sendJob?.cancel()
                    tracker.confirmationPingJob?.cancel()
                    tracker.watchdogJob?.cancel()
                    tracker.activeTempZipFile?.let { UnifiedSyncArchiveCodec.cleanupFileQuietly(it) }
                    tracker.activeTempZipFile = null
                    val current = _catalogSyncProgress.value
                    if (current.sessionId == tracker.sessionId) {
                        val updatedPeers = current.peerStatuses.toMutableMap()
                        updatedPeers[tracker.peerName] = "Disconnected — aborted safely (no harm done)"
                        val allDoneOrFailed = outgoingPeerSyncTrackers.values
                            .filter { it.sessionId == tracker.sessionId }
                            .all { it.isCompletedOrUpToDate || it.isFailed }
                        _catalogSyncProgress.value = current.copy(
                            phase = if (allDoneOrFailed) CatalogSyncPhase.FAILED_DISCONNECTED else current.phase,
                            statusMessage = "Connection to $peerName lost mid-sync. Incomplete transfer was safely discarded on receiver.",
                            peerStatuses = updatedPeers
                        )
                    }
                }
            }
        }
    }

    private fun handleSyncPayloadTransferFailure(
        endpointId: String,
        json: JSONObject,
        attempt: Int,
        onSendFailure: (() -> Unit)?,
        reason: String
    ) {
        val msgType = json.optString("msgType", "SYNC_MSG")
        if (_isMeshActive.value && attempt <= MAX_SYNC_PAYLOAD_RETRIES) {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.WARN,
                phase = MeshHandshakePhase.PAYLOAD_ACK,
                endpointId = endpointId,
                message = "Sync payload ($msgType) failed ($reason); auto-retrying ($attempt/$MAX_SYNC_PAYLOAD_RETRIES)"
            )
            coroutineScope.launch {
                delay(250L * attempt)
                if (_isMeshActive.value && (_connectedPeers.value.containsKey(endpointId) || !hasPhysicalNearbyRadio())) {
                    sendCatalogSyncControlMessage(
                        endpointId = endpointId,
                        json = json,
                        attempt = attempt + 1,
                        onSendFailure = onSendFailure
                    )
                } else {
                    onSendFailure?.invoke()
                }
            }
        } else {
            emitDiagnosticLog(
                level = DiagnosticLogLevel.ERROR,
                phase = MeshHandshakePhase.PAYLOAD_ACK,
                endpointId = endpointId,
                message = "Sync payload ($msgType) exhausted $MAX_SYNC_PAYLOAD_RETRIES retries ($reason); reporting failure"
            )
            onSendFailure?.invoke()
        }
    }

    private fun sendCatalogSyncControlMessage(
        endpointId: String,
        json: JSONObject,
        attempt: Int = 1,
        onDispatchedPayloadId: ((Long) -> Unit)? = null,
        onSendFailure: (() -> Unit)? = null
    ) {
        val remainingStabilizationMs = getRemainingSocketStabilizationMs(endpointId)
        if (remainingStabilizationMs > 0L) {
            coroutineScope.launch {
                delay(remainingStabilizationMs)
                if (!_isMeshActive.value || !_connectedPeers.value.containsKey(endpointId)) return@launch
                sendCatalogSyncControlMessage(endpointId, json, attempt, onDispatchedPayloadId, onSendFailure)
            }
            return
        }
        try {
            val client = getConnectionsClientSafely()
            if (client == null) {
                onSendFailure?.invoke()
                return
            }
            val wireString = "$SYNC_PAYLOAD_PREFIX$json"
            val bytes = wireString.toByteArray(Charsets.UTF_8)
            val payload = Payload.fromBytes(bytes)
            onDispatchedPayloadId?.invoke(payload.id)
            outgoingSyncPayloadMap[payload.id] = PendingSyncPayloadTransfer(
                payloadId = payload.id,
                endpointId = endpointId,
                json = json,
                attempt = attempt,
                onSendFailure = onSendFailure
            )
            client.sendPayload(endpointId, payload)
                .addOnFailureListener { e ->
                    outgoingSyncPayloadMap.remove(payload.id)
                    handleSyncPayloadTransferFailure(
                        endpointId = endpointId,
                        json = json,
                        attempt = attempt,
                        onSendFailure = onSendFailure,
                        reason = "sendPayload error: ${e.message}"
                    )
                }
        } catch (t: Throwable) {
            AppLog.e(TAG, "Error sending catalog sync message to $endpointId", t)
            handleSyncPayloadTransferFailure(
                endpointId = endpointId,
                json = json,
                attempt = attempt,
                onSendFailure = onSendFailure,
                reason = "sendPayload exception: ${t.message}"
            )
        }
    }

    internal fun handleIncomingCatalogSyncMessage(endpointId: String, wirePayload: String) {
        val rawJson = wirePayload.removePrefix(SYNC_PAYLOAD_PREFIX).trim()
        if (rawJson.isEmpty()) return

        val json = try {
            JSONObject(rawJson)
        } catch (e: Exception) {
            AppLog.e(TAG, "Malformed catalog sync JSON from $endpointId", e)
            return
        }

        val msgType = json.optString("msgType", "")
        val sessionId = json.optString("sessionId", "")
        if (msgType.isEmpty() || sessionId.isEmpty()) return

        val peerName = endpointNamesCache[endpointId] ?: _connectedPeers.value[endpointId] ?: "Peer Register"

        when (msgType) {
            "SYNC_FILE_KIND" -> {
                val payloadId = json.optLong("payloadId", -1L)
                val kind = json.optString("kind", "").trim().uppercase()
                val totalBytes = json.optLong("totalBytes", 0L)
                if (payloadId != -1L && (kind == FILE_KIND_CONTROL || kind == FILE_KIND_BUNDLE)) {
                    incomingExpectedFileKinds[payloadId] = kind
                    val current = _incomingSyncTransferProgress.value
                    if (kind == FILE_KIND_CONTROL && current.payloadId == payloadId) {
                        incomingFileLastBytes.remove(payloadId)
                        _incomingSyncTransferProgress.value = if (hasActiveNonControlIncomingFiles()) {
                            current
                        } else {
                            IncomingSyncTransferProgress()
                        }
                    } else if (kind == FILE_KIND_BUNDLE && incomingFilePayloads.containsKey(payloadId)) {
                        val safeBytes = (incomingFileLastBytes[payloadId] ?: 0L).let {
                            if (totalBytes > 0L) it.coerceAtMost(totalBytes) else it
                        }
                        _incomingSyncTransferProgress.value = IncomingSyncTransferProgress(
                            sessionId = sessionId,
                            payloadId = payloadId,
                            senderDeviceName = peerName,
                            isReceiving = true,
                            bytesTransferred = safeBytes,
                            totalBytes = maxOf(current.totalBytes.takeIf { current.payloadId == payloadId } ?: 0L, totalBytes),
                            isUnpacking = false,
                            statusMessage = "Receiving sync from $peerName…"
                        )
                    }
                }
            }

            "SYNC_ITEM_CHUNK" -> {
                val chunkIndex = json.optInt("chunkIndex", -1)
                val totalChunks = json.optInt("totalChunks", 0)
                val itemObj = json.optJSONObject("item") ?: return
                if (chunkIndex < 0 || totalChunks <= 0) return

                val parsedItem = CatalogSyncItemPayload.fromJson(itemObj) ?: return
                val key = stagingKey(endpointId, sessionId)
                val session = incomingCatalogStagingSessions.computeIfAbsent(key) {
                    IncomingCatalogStagingSession(
                        sessionId = sessionId,
                        endpointId = endpointId,
                        senderDeviceName = peerName,
                        expectedItemsCount = totalChunks,
                        categories = emptyList()
                    )
                }
                session.receivedChunks[chunkIndex] = parsedItem

                val ackJson = JSONObject().apply {
                    put("msgType", "SYNC_CHUNK_ACK")
                    put("sessionId", sessionId)
                    put("chunkIndex", chunkIndex)
                }
                sendCatalogSyncControlMessage(endpointId, ackJson)
            }

            "SYNC_CHUNK_ACK" -> {
                val chunkIndex = json.optInt("chunkIndex", -1)
                val tracker = outgoingPeerSyncTrackers[stagingKey(endpointId, sessionId)] ?: return
                if (chunkIndex >= 0) {
                    tracker.ackedChunks.add(chunkIndex)
                }
            }

            "SYNC_STAGING_INCOMPLETE" -> {
                val tracker = outgoingPeerSyncTrackers[stagingKey(endpointId, sessionId)] ?: return
                val receiverName = json.optString("receiverDeviceName", tracker.peerName).ifBlank { tracker.peerName }
                tracker.watchdogJob?.cancel()
                tracker.confirmationPingJob?.cancel()
                tracker.isFailed = true
                val current = _catalogSyncProgress.value
                if (current.sessionId == sessionId) {
                    val updatedPeers = current.peerStatuses.toMutableMap()
                    updatedPeers[receiverName] = "Transfer incomplete — safely discarded on $receiverName"
                    _catalogSyncProgress.value = current.copy(
                        phase = CatalogSyncPhase.FAILED_DISCONNECTED,
                        statusMessage = "Transfer to $receiverName was interrupted; receiver discarded incomplete data with no harm done.",
                        peerStatuses = updatedPeers
                    )
                }
            }

            "UNIFIED_SYNC_CANCEL" -> {
                cancelledSyncSessionIds.add(sessionId)
                val key = stagingKey(endpointId, sessionId)
                incomingCatalogStagingSessions.remove(key)
                completedIncomingSyncResponses.remove(key)
                synchronized(this) {
                    val matchingOffers = _pendingUnifiedSyncOffers.value.filter { it.sessionId == sessionId }
                    if (matchingOffers.isNotEmpty()) {
                        matchingOffers.forEach { UnifiedSyncArchiveCodec.cleanupStagingDir(it.stagingDirPath) }
                        _pendingUnifiedSyncOffers.value = _pendingUnifiedSyncOffers.value.filterNot { it.sessionId == sessionId }
                    }
                }
                if (_incomingSyncTransferProgress.value.sessionId == sessionId || incomingFilePayloads.isEmpty()) {
                    _incomingSyncTransferProgress.value = IncomingSyncTransferProgress()
                }
            }

            "UNIFIED_SYNC_REQ" -> {
                val senderName = json.optString("senderDeviceName", peerName).ifBlank { peerName }
                val protocolVersion = json.optInt("protocolVersion", 1)
                if (protocolVersion >= UnifiedSyncArchiveCodec.SYNC_PROTOCOL_VERSION) {
                    coroutineScope.launch(Dispatchers.IO) {
                        handleUnifiedSyncReqV2(endpointId, senderName, sessionId, json)
                    }
                    return
                }
                val fieldSelection = UnifiedSyncFieldSelection.fromJson(json.optJSONObject("fieldSelection"))
                val itemDigestsObj = json.optJSONObject("itemDigests") ?: JSONObject()
                val categoryDigestsObj = json.optJSONObject("categoryDigests") ?: JSONObject()
                val kwArr = json.optJSONArray("keywordGroups") ?: JSONArray()

                val localItemsMap = try {
                    (localCatalogItemsProvider?.invoke() ?: emptyList())
                        .associateBy { it.barcode.trim() }
                } catch (_: Throwable) {
                    emptyMap()
                }

                val localCategoriesMap = try {
                    (localCategoriesProvider?.invoke() ?: emptyList())
                        .associateBy { it.name.trim().lowercase() }
                } catch (_: Throwable) {
                    emptyMap()
                }

                val localKwGroups = try {
                    localKeywordGroupsProvider?.invoke() ?: emptyList()
                } catch (_: Throwable) {
                    emptyList()
                }

                val missingBarcodesArr = JSONArray()
                val updatedBarcodesArr = JSONArray()
                val needPhotoBarcodesArr = JSONArray()

                val itemKeys = itemDigestsObj.keys()
                while (itemKeys.hasNext()) {
                    val barcode = itemKeys.next().trim()
                    if (barcode.isEmpty()) continue
                    val digestObj = itemDigestsObj.optJSONObject(barcode) ?: continue
                    val senderN = digestObj.optString("n", "")
                    val senderP = digestObj.optString("p", "")
                    val senderC = digestObj.optString("c", "")
                    val senderNt = digestObj.optString("nt", "")
                    val senderPh = digestObj.optString("ph", "")

                    val localItem = localItemsMap[barcode]
                    if (localItem == null) {
                        // Rule A: Missing items are always included
                        missingBarcodesArr.put(barcode)
                        if (fieldSelection.syncPhotos && senderPh.isNotEmpty()) {
                            needPhotoBarcodesArr.put(barcode)
                        }
                    } else {
                        // Rule B: Existing items — Fill-the-Blanks (when force=false) or Explicit Overwrite (when force=true),
                        // with Empty Sender Shield (sender digest non-empty means sender field is non-empty).
                        val localNameDigest = computeNameDigest(localItem.name, barcode)
                        val nameDiff = fieldSelection.syncNames &&
                            senderN.isNotEmpty() &&
                            if (fieldSelection.forceNames) {
                                senderN != localNameDigest
                            } else {
                                localNameDigest.isEmpty()
                            }

                        val localPriceDigest = computeFieldDigest(localItem.price)
                        val priceDiff = fieldSelection.syncPrices &&
                            senderP.isNotEmpty() &&
                            if (fieldSelection.forcePrices) {
                                senderP != localPriceDigest
                            } else {
                                localPriceDigest.isEmpty()
                            }

                        val localCatDigest = computeCategoryDigest(localItem.category)
                        val catDiff = fieldSelection.syncCategories &&
                            senderC.isNotEmpty() &&
                            if (fieldSelection.forceCategories) {
                                senderC != localCatDigest
                            } else {
                                localCatDigest.isEmpty()
                            }

                        val localNotesDigest = computeFieldDigest(localItem.notes)
                        val notesDiff = fieldSelection.syncNotes &&
                            senderNt.isNotEmpty() &&
                            if (fieldSelection.forceNotes) {
                                senderNt != localNotesDigest
                            } else {
                                localNotesDigest.isEmpty()
                            }

                        val localPhotoDigest = computePhotoDigest(
                            VisualFeatureExtractor.readImagePathAsBase64(localItem.imagePath, appContext)
                        )
                        val photoDiff = fieldSelection.syncPhotos &&
                            senderPh.isNotEmpty() &&
                            if (fieldSelection.forcePhotos) {
                                senderPh != localPhotoDigest
                            } else {
                                localPhotoDigest.isEmpty()
                            }

                        if (nameDiff || priceDiff || catDiff || notesDiff || photoDiff) {
                            updatedBarcodesArr.put(barcode)
                            if (photoDiff) {
                                needPhotoBarcodesArr.put(barcode)
                            }
                        }
                    }
                }

                val differingCategoriesArr = JSONArray()
                if (fieldSelection.syncCategories) {
                    val catKeys = categoryDigestsObj.keys()
                    while (catKeys.hasNext()) {
                        val lowerCatName = catKeys.next().trim().lowercase()
                        if (lowerCatName.isEmpty()) continue
                        val senderIconKey = categoryDigestsObj.optString(lowerCatName, "BASKET").ifBlank { "BASKET" }
                        val localCat = localCategoriesMap[lowerCatName]
                        if (localCat == null || (fieldSelection.forceCategories && !localCat.iconKey.trim().ifBlank { "BASKET" }.equals(senderIconKey, ignoreCase = true))) {
                            differingCategoriesArr.put(lowerCatName)
                        }
                    }
                }

                val differingKeywordIdsArr = JSONArray()
                if (fieldSelection.syncKeywords) {
                    for (i in 0 until kwArr.length()) {
                        val kwObj = kwArr.optJSONObject(i) ?: continue
                        val incGroup = CatalogSyncKeywordGroupPayload.fromJson(kwObj) ?: continue
                        val matchingLocal = localKwGroups.find { lg ->
                            lg.id == incGroup.id ||
                                lg.words.any { lw -> incGroup.words.any { iw -> lw.equals(iw, ignoreCase = true) } }
                        }
                        val hasDiff = if (matchingLocal == null) {
                            incGroup.words.isNotEmpty()
                        } else {
                            incGroup.words.any { iw ->
                                matchingLocal.words.none { lw -> lw.equals(iw, ignoreCase = true) }
                            }
                        }
                        if (hasDiff) {
                            differingKeywordIdsArr.put(incGroup.id)
                        }
                    }
                }

                val diffResp = JSONObject().apply {
                    put("msgType", "UNIFIED_SYNC_DIFF_RESP")
                    put("sessionId", sessionId)
                    put("receiverDeviceName", _currentDeviceName.value)
                    put("missingBarcodes", missingBarcodesArr)
                    put("updatedBarcodes", updatedBarcodesArr)
                    put("needPhotoBarcodes", needPhotoBarcodesArr)
                    put("differingCategories", differingCategoriesArr)
                    put("differingKeywordIds", differingKeywordIdsArr)
                }
                emitDiagnosticLog(
                    level = DiagnosticLogLevel.INFO,
                    phase = MeshHandshakePhase.PAYLOAD_ACK,
                    endpointId = endpointId,
                    peerName = senderName,
                    message = "Unified sync diff: ${missingBarcodesArr.length()} missing, ${updatedBarcodesArr.length()} updated, ${differingCategoriesArr.length()} categories, ${differingKeywordIdsArr.length()} keyword groups"
                )
                sendCatalogSyncControlMessage(endpointId, diffResp)
            }

            "UNIFIED_SYNC_DIFF_RESP" -> {
                val trackerKey = stagingKey(endpointId, sessionId)
                val tracker = outgoingPeerSyncTrackers[trackerKey] ?: return
                val receiverName = json.optString("receiverDeviceName", tracker.peerName).ifBlank { tracker.peerName }
                val protocolVersion = json.optInt("protocolVersion", 1)
                if (protocolVersion >= UnifiedSyncArchiveCodec.SYNC_PROTOCOL_VERSION && tracker.senderRawItemsByBarcode.isNotEmpty()) {
                    coroutineScope.launch(Dispatchers.IO) {
                        handleUnifiedSyncDiffRespV2(endpointId, sessionId, tracker, receiverName, json)
                    }
                    return
                }
                val fields = tracker.unifiedFieldSelection

                fun parseStringList(arr: JSONArray?): List<String> {
                    if (arr == null) return emptyList()
                    val list = ArrayList<String>(arr.length())
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotEmpty()) list.add(s)
                    }
                    return list
                }

                val missingList = parseStringList(json.optJSONArray("missingBarcodes")).distinct()
                val updatedList = parseStringList(json.optJSONArray("updatedBarcodes")).distinct()
                val needPhotoSet = parseStringList(json.optJSONArray("needPhotoBarcodes")).toHashSet()
                val diffCatSet = parseStringList(json.optJSONArray("differingCategories")).map { it.lowercase() }.toHashSet()
                val diffKwIdSet = parseStringList(json.optJSONArray("differingKeywordIds")).toHashSet()

                val allDifferingBarcodes = (missingList + updatedList).distinct()
                val itemsToSend = allDifferingBarcodes.mapNotNull { code ->
                    val raw = tracker.senderItemsByBarcode[code] ?: return@mapNotNull null
                    val includePhoto = fields.syncPhotos && needPhotoSet.contains(code)
                    raw.copy(
                        name = if (fields.syncNames && raw.name.isNotBlank() && raw.name.trim() != code) raw.name else code,
                        price = if (fields.syncPrices) raw.price else "",
                        category = if (fields.syncCategories) raw.category else "",
                        notes = if (fields.syncNotes) raw.notes else "",
                        imageBase64 = if (includePhoto) raw.imageBase64 else null,
                        featureVectorCsv = if (includePhoto) raw.featureVectorCsv else null
                    )
                }

                val categoriesToSend = if (fields.syncCategories) {
                    val referencedLower = itemsToSend.map { it.category.trim().lowercase() }
                        .filter { it.isNotEmpty() && !it.equals("general", ignoreCase = true) }
                        .toSet()
                    tracker.senderCategoriesByName
                        .filterKeys { it in diffCatSet || it in referencedLower }
                        .values
                        .toList()
                } else {
                    emptyList()
                }

                val keywordsToSend = if (fields.syncKeywords) {
                    tracker.senderKeywordGroups.filter { it.id in diffKwIdSet }
                } else {
                    emptyList()
                }

                tracker.newItemsSentForPeer = missingList.size
                tracker.updatedItemsSentForPeer = updatedList.size
                tracker.categoriesSentForPeer = categoriesToSend.size
                tracker.keywordsSentForPeer = keywordsToSend.size
                tracker.totalChunksForPeer = itemsToSend.size + categoriesToSend.size + keywordsToSend.size

                if (itemsToSend.isEmpty() && categoriesToSend.isEmpty() && keywordsToSend.isEmpty()) {
                    tracker.isCompletedOrUpToDate = true
                    updateSenderSyncProgressAfterPeerUpdate(
                        sessionId = sessionId,
                        peerName = receiverName,
                        peerStatusText = "Already up to date (0 differences in selected attributes)"
                    )
                    return
                }

                val currentBeforeSend = _catalogSyncProgress.value
                if (currentBeforeSend.sessionId == sessionId) {
                    _catalogSyncProgress.value = currentBeforeSend.copy(
                        newItemsSentCount = missingList.size,
                        updatedItemsSentCount = updatedList.size,
                        categoriesSentCount = categoriesToSend.size,
                        keywordsSentCount = keywordsToSend.size,
                        missingCount = itemsToSend.size + categoriesToSend.size + keywordsToSend.size
                    )
                }

                val sendJob = coroutineScope.launch {
                    val beginJson = JSONObject().apply {
                        put("msgType", "UNIFIED_SYNC_BEGIN_STAGING")
                        put("sessionId", sessionId)
                        put("senderDeviceName", _currentDeviceName.value)
                        put("totalItems", itemsToSend.size)
                        put("fieldSelection", fields.toJson())
                        val catsArr = JSONArray()
                        categoriesToSend.forEach { catsArr.put(it.toJson()) }
                        put("categories", catsArr)
                        val kwArr = JSONArray()
                        keywordsToSend.forEach { kwArr.put(it.toJson()) }
                        put("keywordGroups", kwArr)
                    }
                    sendCatalogSyncControlMessage(
                        endpointId = endpointId,
                        json = beginJson,
                        onDispatchedPayloadId = { pid -> tracker.pendingChunkPayloadIds.add(pid) }
                    ) {
                        handlePeerDisconnectedForCatalogSync(endpointId, receiverName)
                    }

                    delay(25L)

                    for ((index, itemPayload) in itemsToSend.withIndex()) {
                        if (!_connectedPeers.value.containsKey(endpointId) && hasPhysicalNearbyRadio()) {
                            handlePeerDisconnectedForCatalogSync(endpointId, receiverName)
                            return@launch
                        }
                        val includePhoto = fields.syncPhotos && needPhotoSet.contains(itemPayload.barcode.trim())
                        val chunkJson = buildSafeSyncChunkJson(
                            sessionId = sessionId,
                            chunkIndex = index,
                            totalChunks = itemsToSend.size,
                            item = itemPayload,
                            includeImage = includePhoto
                        )
                        refreshOutgoingSyncWatchdog(sessionId, 25_000L)
                        sendCatalogSyncControlMessage(
                            endpointId = endpointId,
                            json = chunkJson,
                            onDispatchedPayloadId = { pid -> tracker.pendingChunkPayloadIds.add(pid) }
                        ) {
                            handlePeerDisconnectedForCatalogSync(endpointId, receiverName)
                        }

                        val current = _catalogSyncProgress.value
                        if (current.sessionId == sessionId) {
                            val updatedPeers = current.peerStatuses.toMutableMap()
                            updatedPeers[receiverName] = "Sending difference ${index + 1} of ${itemsToSend.size}…"
                            _catalogSyncProgress.value = current.copy(
                                phase = CatalogSyncPhase.SENDING_CHUNKS,
                                sentChunks = index + 1,
                                totalChunks = itemsToSend.size,
                                missingCount = itemsToSend.size,
                                statusMessage = "Transmitting ${index + 1} / ${itemsToSend.size} differing item(s) to $receiverName…",
                                peerStatuses = updatedPeers
                            )
                        }
                        delay(18L)
                    }

                    val commitJson = JSONObject().apply {
                        put("msgType", "UNIFIED_SYNC_COMMIT_OFFER")
                        put("sessionId", sessionId)
                        put("senderDeviceName", _currentDeviceName.value)
                        put("totalItems", itemsToSend.size)
                    }
                    tracker.commitJsonToPing = commitJson
                    tracker.allChunksDispatchedToGms = true
                    refreshOutgoingSyncWatchdog(sessionId, 25_000L)
                    sendCatalogSyncControlMessage(endpointId, commitJson) {
                        handlePeerDisconnectedForCatalogSync(endpointId, receiverName)
                    }
                    if (tracker.pendingChunkPayloadIds.isEmpty()) {
                        tracker.allChunksConfirmedByGms = true
                    }
                    startConfirmationPingRetryLoop(tracker)
                }
                tracker.sendJob = sendJob
            }

            "UNIFIED_SYNC_BEGIN_STAGING" -> {
                val senderName = json.optString("senderDeviceName", peerName).ifBlank { peerName }
                val totalItems = json.optInt("totalItems", 0)
                val unifiedFields = UnifiedSyncFieldSelection.fromJson(json.optJSONObject("fieldSelection"))

                val catsArr = json.optJSONArray("categories") ?: JSONArray()
                val parsedCategories = mutableListOf<CatalogSyncCategoryPayload>()
                for (i in 0 until catsArr.length()) {
                    val catObj = catsArr.optJSONObject(i) ?: continue
                    CatalogSyncCategoryPayload.fromJson(catObj)?.let { parsedCategories.add(it) }
                }

                val kwArr = json.optJSONArray("keywordGroups") ?: JSONArray()
                val parsedKeywords = mutableListOf<CatalogSyncKeywordGroupPayload>()
                for (i in 0 until kwArr.length()) {
                    val kwObj = kwArr.optJSONObject(i) ?: continue
                    CatalogSyncKeywordGroupPayload.fromJson(kwObj)?.let { parsedKeywords.add(it) }
                }

                if (totalItems <= 0 && parsedCategories.isEmpty() && parsedKeywords.isEmpty()) return

                val key = stagingKey(endpointId, sessionId)
                incomingCatalogStagingSessions[key] = IncomingCatalogStagingSession(
                    sessionId = sessionId,
                    endpointId = endpointId,
                    senderDeviceName = senderName,
                    expectedItemsCount = totalItems.coerceAtLeast(0),
                    categories = parsedCategories,
                    isUnifiedSync = true,
                    unifiedFieldSelection = unifiedFields,
                    keywordGroups = parsedKeywords
                )
            }

            "UNIFIED_SYNC_COMMIT_OFFER" -> {
                val key = stagingKey(endpointId, sessionId)
                // If this session was already committed and staged on this receiver (e.g. sender confirmation ping retry),
                // re-send the cached confirmation response idempotently so a dropped control packet never triggers a false timeout.
                val cachedResp = completedIncomingSyncResponses[key]
                if (cachedResp != null) {
                    sendCatalogSyncControlMessage(endpointId, cachedResp)
                    return
                }
                val session = incomingCatalogStagingSessions[key] ?: return
                val expected = session.expectedItemsCount

                val orderedItems = ArrayList<CatalogSyncItemPayload>(expected.coerceAtLeast(0))
                for (i in 0 until expected) {
                    val chunk = session.receivedChunks[i]
                    if (chunk == null) {
                        incomingCatalogStagingSessions.remove(key)
                        val failResp = JSONObject().apply {
                            put("msgType", "SYNC_STAGING_INCOMPLETE")
                            put("sessionId", sessionId)
                            put("receiverDeviceName", _currentDeviceName.value)
                        }
                        sendCatalogSyncControlMessage(endpointId, failResp)
                        return
                    }
                    orderedItems.add(chunk)
                }

                incomingCatalogStagingSessions.remove(key)

                val localItemsMap = try {
                    (localCatalogItemsProvider?.invoke() ?: emptyList())
                        .associateBy { it.barcode.trim() }
                } catch (_: Throwable) {
                    emptyMap()
                }

                val localCategoriesMap = try {
                    (localCategoriesProvider?.invoke() ?: emptyList())
                        .associateBy { it.name.trim().lowercase() }
                } catch (_: Throwable) {
                    emptyMap()
                }

                val localKwGroups = try {
                    localKeywordGroupsProvider?.invoke() ?: emptyList()
                } catch (_: Throwable) {
                    emptyList()
                }

                val fields = session.unifiedFieldSelection
                val candidates = mutableListOf<UnifiedSyncItemCandidate>()

                for (inc in orderedItems) {
                    val cleanBarcode = inc.barcode.trim()
                    if (cleanBarcode.isEmpty()) continue
                    val local = localItemsMap[cleanBarcode]
                    if (local == null) {
                        val differing = mutableListOf("Barcodes")
                        val forced = mutableListOf<String>()
                        val defaultAccepted = mutableListOf("Barcodes")

                        if (fields.syncNames && inc.name.isNotBlank() && inc.name.trim() != cleanBarcode) {
                            differing.add("Names")
                            defaultAccepted.add("Names")
                            if (fields.forceNames) forced.add("Names")
                        }
                        if (fields.syncPrices && inc.price.isNotBlank()) {
                            differing.add("Prices")
                            defaultAccepted.add("Prices")
                            if (fields.forcePrices) forced.add("Prices")
                        }
                        if (fields.syncCategories && inc.category.isNotBlank() && !inc.category.trim().equals("GENERAL", ignoreCase = true)) {
                            differing.add("Categories")
                            defaultAccepted.add("Categories")
                            if (fields.forceCategories) forced.add("Categories")
                        }
                        if (fields.syncNotes && inc.notes.isNotBlank()) {
                            differing.add("Notes")
                            defaultAccepted.add("Notes")
                            if (fields.forceNotes) forced.add("Notes")
                        }
                        if (fields.syncPhotos && !inc.imageBase64.isNullOrBlank()) {
                            differing.add("Item Photos")
                            defaultAccepted.add("Item Photos")
                            if (fields.forcePhotos) forced.add("Item Photos")
                        }

                        candidates.add(
                            UnifiedSyncItemCandidate(
                                barcode = cleanBarcode,
                                isNewBarcode = true,
                                localItem = null,
                                incomingItem = inc,
                                differingFields = differing,
                                forcedFields = forced,
                                defaultAcceptedFields = defaultAccepted
                            )
                        )
                    } else {
                        val differing = mutableListOf<String>()
                        val forced = mutableListOf<String>()
                        val defaultAccepted = mutableListOf<String>()

                        val incNameValid = inc.name.isNotBlank() && inc.name.trim() != cleanBarcode
                        val localNameEmpty = local.name.isBlank() || local.name.trim() == cleanBarcode
                        val nameShouldInclude = fields.syncNames && incNameValid &&
                            if (fields.forceNames) {
                                inc.name.trim() != local.name.trim()
                            } else {
                                localNameEmpty
                            }
                        if (nameShouldInclude) {
                            differing.add("Names")
                            if (fields.forceNames) forced.add("Names")
                            defaultAccepted.add("Names")
                        }

                        val incPriceValid = inc.price.isNotBlank()
                        val localPriceEmpty = local.price.isBlank()
                        val priceShouldInclude = fields.syncPrices && incPriceValid &&
                            if (fields.forcePrices) {
                                inc.price.trim() != local.price.trim()
                            } else {
                                localPriceEmpty
                            }
                        if (priceShouldInclude) {
                            differing.add("Prices")
                            if (fields.forcePrices) forced.add("Prices")
                            defaultAccepted.add("Prices")
                        }

                        val incCatValid = inc.category.isNotBlank() && !inc.category.trim().equals("GENERAL", ignoreCase = true)
                        val localCatEmpty = local.category.isBlank() || local.category.trim().equals("GENERAL", ignoreCase = true)
                        val catShouldInclude = fields.syncCategories && incCatValid &&
                            if (fields.forceCategories) {
                                !inc.category.trim().equals(local.category.trim(), ignoreCase = true)
                            } else {
                                localCatEmpty
                            }
                        if (catShouldInclude) {
                            differing.add("Categories")
                            if (fields.forceCategories) forced.add("Categories")
                            defaultAccepted.add("Categories")
                        }

                        val incNotesValid = inc.notes.isNotBlank()
                        val localNotesEmpty = local.notes.isBlank()
                        val notesShouldInclude = fields.syncNotes && incNotesValid &&
                            if (fields.forceNotes) {
                                inc.notes.trim() != local.notes.trim()
                            } else {
                                localNotesEmpty
                            }
                        if (notesShouldInclude) {
                            differing.add("Notes")
                            if (fields.forceNotes) forced.add("Notes")
                            defaultAccepted.add("Notes")
                        }

                        val incPhClean = inc.imageBase64
                            ?.substringAfter("base64,", inc.imageBase64.orEmpty())
                            ?.replace("\n", "")
                            ?.replace("\r", "")
                            ?.trim()
                            .orEmpty()
                        val localRawBase64 = VisualFeatureExtractor.readImagePathAsBase64(local.imagePath, appContext)
                        val localPhClean = localRawBase64
                            .substringAfter("base64,", localRawBase64)
                            .replace("\n", "")
                            .replace("\r", "")
                            .trim()

                        val photoShouldInclude = fields.syncPhotos && incPhClean.isNotEmpty() &&
                            if (fields.forcePhotos) {
                                incPhClean != localPhClean
                            } else {
                                localPhClean.isEmpty()
                            }
                        if (photoShouldInclude) {
                            differing.add("Item Photos")
                            if (fields.forcePhotos) forced.add("Item Photos")
                            defaultAccepted.add("Item Photos")
                        }

                        if (differing.isNotEmpty()) {
                            candidates.add(
                                UnifiedSyncItemCandidate(
                                    barcode = cleanBarcode,
                                    isNewBarcode = false,
                                    localItem = local,
                                    incomingItem = inc,
                                    differingFields = differing,
                                    forcedFields = forced,
                                    defaultAcceptedFields = defaultAccepted
                                )
                            )
                        }
                    }
                }

                val filteredCategories = if (fields.syncCategories) {
                    session.categories.filter { incCat ->
                        val localCat = localCategoriesMap[incCat.name.trim().lowercase()]
                        localCat == null || (fields.forceCategories && !localCat.iconKey.trim().ifBlank { "BASKET" }.equals(incCat.iconKey.trim().ifBlank { "BASKET" }, ignoreCase = true))
                    }
                } else {
                    emptyList()
                }

                val filteredKeywords = if (fields.syncKeywords) {
                    session.keywordGroups.filter { incGroup ->
                        val matchingLocal = localKwGroups.find { lg ->
                            lg.id == incGroup.id ||
                                lg.words.any { lw -> incGroup.words.any { iw -> lw.equals(iw, ignoreCase = true) } }
                        }
                        if (matchingLocal == null) {
                            incGroup.words.isNotEmpty()
                        } else {
                            incGroup.words.any { iw ->
                                matchingLocal.words.none { lw -> lw.equals(iw, ignoreCase = true) }
                            }
                        }
                    }
                } else {
                    emptyList()
                }

                if (candidates.isEmpty() && filteredCategories.isEmpty() && filteredKeywords.isEmpty()) {
                    val upToDateResp = JSONObject().apply {
                        put("msgType", "UNIFIED_SYNC_ALREADY_UP_TO_DATE")
                        put("sessionId", sessionId)
                        put("receiverDeviceName", _currentDeviceName.value)
                    }
                    completedIncomingSyncResponses[key] = upToDateResp
                    sendCatalogSyncControlMessage(endpointId, upToDateResp)
                    return
                }

                val offer = UnifiedSyncOffer(
                    sessionId = sessionId,
                    senderEndpointId = endpointId,
                    senderDeviceName = session.senderDeviceName,
                    fieldSelection = fields,
                    itemCandidates = candidates,
                    categories = filteredCategories,
                    keywordGroups = filteredKeywords
                )

                synchronized(this) {
                    val existing = _pendingUnifiedSyncOffers.value
                    if (existing.none { it.sessionId == sessionId }) {
                        _pendingUnifiedSyncOffers.value = existing + offer
                    }
                }

                ScanSoundPlayer.playBeamReceived()

                val stagedOk = JSONObject().apply {
                    put("msgType", "UNIFIED_SYNC_STAGED_OK")
                    put("sessionId", sessionId)
                    put("receiverDeviceName", _currentDeviceName.value)
                    put("stagedNewCount", candidates.count { it.isNewBarcode })
                    put("stagedUpdateCount", candidates.count { !it.isNewBarcode })
                    put("stagedCategoriesCount", filteredCategories.size)
                    put("stagedKeywordsCount", filteredKeywords.size)
                }
                completedIncomingSyncResponses[key] = stagedOk
                sendCatalogSyncControlMessage(endpointId, stagedOk)
            }

            "UNIFIED_SYNC_STAGED_OK" -> {
                val tracker = outgoingPeerSyncTrackers[stagingKey(endpointId, sessionId)] ?: return
                tracker.hasReceivedStageConfirmation = true
                tracker.confirmationPingJob?.cancel()
                tracker.watchdogJob?.cancel()
                val receiverName = json.optString("receiverDeviceName", tracker.peerName).ifBlank { tracker.peerName }
                val stagedNew = json.optInt("stagedNewCount", tracker.newItemsSentForPeer)
                val stagedUpdates = json.optInt("stagedUpdateCount", tracker.updatedItemsSentForPeer)
                val stagedCats = json.optInt("stagedCategoriesCount", tracker.categoriesSentForPeer)
                val stagedKeywords = json.optInt("stagedKeywordsCount", tracker.keywordsSentForPeer)
                val totalItems = stagedNew + stagedUpdates
                val current = _catalogSyncProgress.value
                if (current.sessionId == sessionId) {
                    val updatedPeers = current.peerStatuses.toMutableMap()
                    val summaryParts = buildList {
                        if (stagedNew > 0) add("$stagedNew new")
                        if (stagedUpdates > 0) add("$stagedUpdates updated")
                        if (stagedCats > 0) add("$stagedCats category")
                        if (stagedKeywords > 0) add("$stagedKeywords keyword group(s)")
                    }
                    updatedPeers[receiverName] = "Pending Receiver Confirmation (${summaryParts.joinToString(", ").ifBlank { "$totalItems item(s)" }})"
                    _catalogSyncProgress.value = current.copy(
                        phase = CatalogSyncPhase.AWAITING_RECEIVER_CONFIRMATION,
                        newItemsSentCount = stagedNew,
                        updatedItemsSentCount = stagedUpdates,
                        categoriesSentCount = stagedCats,
                        keywordsSentCount = stagedKeywords,
                        missingCount = totalItems + stagedCats + stagedKeywords,
                        statusMessage = "Pending Receiver Confirmation on $receiverName ($totalItems item(s) sent).",
                        peerStatuses = updatedPeers
                    )
                }
            }

            "UNIFIED_SYNC_ALREADY_UP_TO_DATE" -> {
                val tracker = outgoingPeerSyncTrackers[stagingKey(endpointId, sessionId)] ?: return
                tracker.hasReceivedStageConfirmation = true
                tracker.confirmationPingJob?.cancel()
                tracker.watchdogJob?.cancel()
                val receiverName = json.optString("receiverDeviceName", tracker.peerName).ifBlank { tracker.peerName }
                tracker.totalChunksForPeer = 0
                tracker.isCompletedOrUpToDate = true
                updateSenderSyncProgressAfterPeerUpdate(
                    sessionId = sessionId,
                    peerName = receiverName,
                    peerStatusText = "Already up to date (0 differences found)"
                )
            }

            "UNIFIED_SYNC_RECEIVER_DECISION" -> {
                val tracker = outgoingPeerSyncTrackers[stagingKey(endpointId, sessionId)] ?: return
                tracker.hasReceivedStageConfirmation = true
                tracker.confirmationPingJob?.cancel()
                tracker.watchdogJob?.cancel()
                val receiverName = json.optString("receiverDeviceName", tracker.peerName).ifBlank { tracker.peerName }
                val accepted = json.optBoolean("accepted", false)
                val addedCount = json.optInt("addedCount", 0)
                val updatedCount = json.optInt("updatedCount", 0)
                val categoriesCount = json.optInt("categoriesCount", 0)
                val addedKeywordsCount = json.optInt("addedKeywordsCount", 0)
                tracker.isCompletedOrUpToDate = true
                tracker.isDeclined = !accepted
                if (accepted) {
                    ScanSoundPlayer.playBatchSyncComplete()
                } else {
                    ScanSoundPlayer.playSyncDeclined()
                }
                val statusText = if (accepted) {
                    val parts = buildList {
                        if (addedCount > 0) add("+$addedCount new")
                        if (updatedCount > 0) add("$updatedCount updated")
                        if (categoriesCount > 0) add("$categoriesCount category")
                        if (addedKeywordsCount > 0) add("$addedKeywordsCount keyword group(s)")
                    }
                    "Completed (${parts.joinToString(", ").ifBlank { "Applied" }})"
                } else {
                    "Declined by receiver (no changes made)"
                }
                updateSenderSyncProgressAfterPeerUpdate(
                    sessionId = sessionId,
                    peerName = receiverName,
                    peerStatusText = statusText
                )
            }
        }
    }

    private fun updateSenderSyncProgressAfterPeerUpdate(
        sessionId: String,
        peerName: String,
        peerStatusText: String
    ) {
        val current = _catalogSyncProgress.value
        if (current.sessionId != sessionId) return
        val updatedPeers = current.peerStatuses.toMutableMap()
        updatedPeers[peerName] = peerStatusText

        val sessionTrackers = outgoingPeerSyncTrackers.values.filter { it.sessionId == sessionId }
        val allFinished = sessionTrackers.isNotEmpty() && sessionTrackers.all { it.isCompletedOrUpToDate || it.isFailed }
        val allDeclined = allFinished && sessionTrackers.all { it.isDeclined }
        val anyDeclined = sessionTrackers.any { it.isDeclined }
        val allZeroMissing = allFinished && sessionTrackers.all { it.isCompletedOrUpToDate && !it.isDeclined && it.totalChunksForPeer == 0 }

        val nextPhase = when {
            allZeroMissing -> CatalogSyncPhase.UP_TO_DATE
            allDeclined -> CatalogSyncPhase.DECLINED
            allFinished && sessionTrackers.any { it.isFailed } -> CatalogSyncPhase.FAILED_DISCONNECTED
            allFinished -> CatalogSyncPhase.COMPLETED
            else -> current.phase
        }

        val summaryMsg = when (nextPhase) {
            CatalogSyncPhase.UP_TO_DATE -> "All selected data attributes are already identical on connected registers (0 differences)."
            CatalogSyncPhase.DECLINED -> if (sessionTrackers.size <= 1) {
                "$peerName declined the sync (no changes were made)."
            } else {
                "All receivers declined the sync (no changes were made)."
            }
            CatalogSyncPhase.COMPLETED -> if (anyDeclined) {
                val acceptedPeers = sessionTrackers.count { !it.isDeclined && !it.isFailed }
                val declinedPeers = sessionTrackers.count { it.isDeclined }
                "Sync finished ($acceptedPeers applied, $declinedPeers declined)."
            } else {
                "Sync completed! ($peerName: $peerStatusText)"
            }
            else -> "$peerName: $peerStatusText"
        }

        _catalogSyncProgress.value = current.copy(
            phase = nextPhase,
            statusMessage = summaryMsg,
            peerStatuses = updatedPeers
        )
    }

    internal fun buildSafeSyncChunkJson(
        sessionId: String,
        chunkIndex: Int,
        totalChunks: Int,
        item: CatalogSyncItemPayload,
        includeImage: Boolean = true
    ): JSONObject {
        val fullObj = JSONObject().apply {
            put("msgType", "SYNC_ITEM_CHUNK")
            put("sessionId", sessionId)
            put("chunkIndex", chunkIndex)
            put("totalChunks", totalChunks)
            put("item", item.toJson(includeImage = includeImage))
        }
        val wireBytes = "$SYNC_PAYLOAD_PREFIX$fullObj".toByteArray(Charsets.UTF_8)
        if (wireBytes.size <= MAX_SAFE_SYNC_PAYLOAD_BYTES) {
            return fullObj
        }
        // If base64 image exceeds safe Nearby BYTES frame limit, compress it instead of dropping it
        if (includeImage && !item.imageBase64.isNullOrBlank()) {
            val safeBase64 = VisualFeatureExtractor.compressToSafeSyncThumbnail(item.imageBase64)
            if (!safeBase64.isNullOrBlank()) {
                val compressedItem = item.copy(imageBase64 = safeBase64)
                val safeObj = JSONObject().apply {
                    put("msgType", "SYNC_ITEM_CHUNK")
                    put("sessionId", sessionId)
                    put("chunkIndex", chunkIndex)
                    put("totalChunks", totalChunks)
                    put("item", compressedItem.toJson(includeImage = true))
                }
                val safeWireBytes = "$SYNC_PAYLOAD_PREFIX$safeObj".toByteArray(Charsets.UTF_8)
                if (safeWireBytes.size <= MAX_SAFE_SYNC_PAYLOAD_BYTES) {
                    return safeObj
                }
            }
        }
        return JSONObject().apply {
            put("msgType", "SYNC_ITEM_CHUNK")
            put("sessionId", sessionId)
            put("chunkIndex", chunkIndex)
            put("totalChunks", totalChunks)
            put("item", item.toJson(includeImage = false))
        }
    }

    internal fun handleIncomingBarcodePayloadForTesting(payload: SharedBarcodePayload) {
        if (!payload.restrictSavingAndScreenshots) {
            val updatedHistory = (listOf(payload) + _receivedBeamHistory.value).take(MAX_RECEIVED_BEAM_HISTORY)
            _receivedBeamHistory.value = updatedHistory
            saveReceivedBeamHistoryToPrefs(updatedHistory)
        }
    }
}
