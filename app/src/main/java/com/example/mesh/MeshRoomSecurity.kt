package com.example.mesh

import android.content.Context
import com.example.util.PasswordSecurityUtil
import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec

enum class MeshRoomMode {
    NONE,
    PEER_GROUP,
    MANAGED_STORE_ADMIN,
    MANAGED_STORE_CASHIER
}

data class MeshRoomConfig(
    val mode: MeshRoomMode = MeshRoomMode.NONE,
    val roomCode: String = "",
    val adminPublicKeyB64: String = "",
    val adminPrivateKeyB64: String = "",
    val hasLocalAdminPin: Boolean = false,
    val awaitingAdminKeyPinning: Boolean = false,
    val keyVersion: Long = 1L
) {
    val isConfigured: Boolean
        get() = mode != MeshRoomMode.NONE && roomCode.isNotBlank()

    val isStoreAdmin: Boolean
        get() = mode == MeshRoomMode.MANAGED_STORE_ADMIN &&
            adminPrivateKeyB64.isNotBlank() &&
            adminPublicKeyB64.isNotBlank()

    val isManagedStore: Boolean
        get() = mode == MeshRoomMode.MANAGED_STORE_ADMIN || mode == MeshRoomMode.MANAGED_STORE_CASHIER

    val canAutoPinAdminFromCode: Boolean
        get() = awaitingAdminKeyPinning && adminPublicKeyB64.isBlank() && !isStoreAdmin
}

sealed class ParsedMeshQrPayload {
    data class PeerRoom(val roomCode: String) : ParsedMeshQrPayload()
    data class StoreJoin(val roomCode: String, val adminPublicKeyB64: String) : ParsedMeshQrPayload()
    data class AdminClone(
        val roomCode: String,
        val adminPrivateKeyB64: String,
        val adminPublicKeyB64: String
    ) : ParsedMeshQrPayload()
}

object MeshRoomSecurity {

    const val PREFS_FILE_NAME = "mesh_room_security_prefs"

    const val QR_PREFIX_PEER = "CPOS_PEER_V1:"
    const val QR_PREFIX_STORE_JOIN = "CPOS_STORE_JOIN_V1:"
    const val QR_PREFIX_ADMIN_CLONE = "CPOS_ADMIN_CLONE_V1:"

    const val ROOM_CODE_RAW_LENGTH = 12
    const val ROOM_CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val SERVICE_ID_PREFIX = "com.cashierpos.m."
    private const val SERVICE_ID_DOMAIN = "CashierPos_MeshService_v2"
    private val secureRandom = SecureRandom()

    /**
     * Generates an unambiguous 12-character room code formatted as `XXXX-XXXX-XXXX` (60 bits of entropy).
     */
    fun generateRoomCode(): String {
        val raw = StringBuilder(ROOM_CODE_RAW_LENGTH)
        repeat(ROOM_CODE_RAW_LENGTH) {
            raw.append(ROOM_CODE_ALPHABET[secureRandom.nextInt(ROOM_CODE_ALPHABET.length)])
        }
        return formatRoomCode(raw.toString())
    }

    /**
     * Strips dashes/whitespace, uppercases, and validates strict membership in [ROOM_CODE_ALPHABET].
     * Returns canonical `XXXX-XXXX-XXXX` format, or null if invalid.
     */
    fun normalizeRoomCode(raw: String): String? {
        val stripped = raw.trim().uppercase().replace("-", "").replace(" ", "")
        if (stripped.length != ROOM_CODE_RAW_LENGTH) return null
        if (stripped.any { it !in ROOM_CODE_ALPHABET }) return null
        return formatRoomCode(stripped)
    }

    fun formatRoomCode(rawAlnum: String): String {
        val clean = rawAlnum.uppercase().replace("-", "").replace(" ", "")
        if (clean.length <= 4) return clean
        val sb = StringBuilder()
        for (i in clean.indices) {
            if (i > 0 && i % 4 == 0) sb.append('-')
            sb.append(clean[i])
        }
        return sb.toString()
    }

    fun stripRoomCodeFormatting(raw: String): String =
        raw.trim().uppercase().replace("-", "").replace(" ", "")

    fun isValidRoomCode(raw: String): Boolean = normalizeRoomCode(raw) != null

    /**
     * Derives a deterministic, isolated Nearby Connections SERVICE_ID from a room/store code.
     */
    fun deriveServiceId(roomCode: String): String {
        val normalized = normalizeRoomCode(roomCode) ?: return ""
        val rawStripped = stripRoomCodeFormatting(normalized)
        val digestHex = PasswordSecurityUtil.sha256Hex("$SERVICE_ID_DOMAIN:$rawStripped")
        return "$SERVICE_ID_PREFIX${digestHex.take(16)}"
    }

    /**
     * Computes an HMAC-SHA256 proof binding [contextData] to the shared [roomCode].
     */
    fun computeRoomAuthProof(roomCode: String, contextData: String): String {
        val normalized = normalizeRoomCode(roomCode) ?: return ""
        val keyBytes = stripRoomCodeFormatting(normalized).toByteArray(StandardCharsets.UTF_8)
        return PasswordSecurityUtil.hmacSha256Hex(keyBytes, contextData)
    }

    fun verifyRoomAuthProof(roomCode: String, contextData: String, proofHex: String): Boolean {
        if (proofHex.isBlank()) return false
        val expected = computeRoomAuthProof(roomCode, contextData)
        if (expected.isEmpty()) return false
        return PasswordSecurityUtil.constantTimeEquals(expected, proofHex.trim().lowercase())
    }

    /**
     * Generates an ECDSA P-256 (secp256r1) keypair encoded in unpadded Base64URL.
     * Returns `(privateKeyPkcs8B64, publicKeyX509B64)`.
     */
    fun generateAdminKeyPair(): Pair<String, String> {
        val keyGen = KeyPairGenerator.getInstance("EC")
        keyGen.initialize(ECGenParameterSpec("secp256r1"), secureRandom)
        val pair = keyGen.generateKeyPair()
        val privB64 = PasswordSecurityUtil.base64UrlEncode(pair.private.encoded)
        val pubB64 = PasswordSecurityUtil.base64UrlEncode(pair.public.encoded)
        return privB64 to pubB64
    }

    fun isValidAdminPublicKey(publicKeyB64: String): Boolean = decodePublicKey(publicKeyB64) != null

    fun isValidAdminKeyPair(privateKeyB64: String, publicKeyB64: String): Boolean {
        val testPayload = "KEYPAIR_SELF_CHECK_V1"
        val sig = signWithAdminKey(privateKeyB64, testPayload)
        if (sig.isEmpty()) return false
        return verifyWithAdminKey(publicKeyB64, testPayload, sig)
    }

    fun signWithAdminKey(privateKeyB64: String, payload: String): String {
        return try {
            val privateKey = decodePrivateKey(privateKeyB64) ?: return ""
            val signer = Signature.getInstance("SHA256withECDSA")
            signer.initSign(privateKey, secureRandom)
            signer.update(payload.toByteArray(StandardCharsets.UTF_8))
            PasswordSecurityUtil.base64UrlEncode(signer.sign())
        } catch (_: Throwable) {
            ""
        }
    }

    fun verifyWithAdminKey(publicKeyB64: String, payload: String, signatureB64: String): Boolean {
        if (publicKeyB64.isBlank() || signatureB64.isBlank()) return false
        return try {
            val publicKey = decodePublicKey(publicKeyB64) ?: return false
            val sigBytes = PasswordSecurityUtil.base64UrlDecode(signatureB64) ?: return false
            val verifier = Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(publicKey)
            verifier.update(payload.toByteArray(StandardCharsets.UTF_8))
            verifier.verify(sigBytes)
        } catch (_: Throwable) {
            false
        }
    }

    private fun decodePrivateKey(privateKeyB64: String): PrivateKey? {
        return try {
            val bytes = PasswordSecurityUtil.base64UrlDecode(privateKeyB64) ?: return null
            if (bytes.isEmpty()) return null
            KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(bytes))
        } catch (_: Throwable) {
            null
        }
    }

    private fun decodePublicKey(publicKeyB64: String): PublicKey? {
        return try {
            val bytes = PasswordSecurityUtil.base64UrlDecode(publicKeyB64) ?: return null
            if (bytes.isEmpty()) return null
            KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
        } catch (_: Throwable) {
            null
        }
    }

    fun encodePeerRoomQr(roomCode: String): String {
        val norm = normalizeRoomCode(roomCode) ?: ""
        return if (norm.isNotEmpty()) "$QR_PREFIX_PEER$norm" else ""
    }

    fun encodeStoreJoinQr(roomCode: String, adminPublicKeyB64: String): String {
        val norm = normalizeRoomCode(roomCode) ?: ""
        return if (norm.isNotEmpty() && adminPublicKeyB64.isNotBlank()) {
            "$QR_PREFIX_STORE_JOIN$norm:$adminPublicKeyB64"
        } else {
            ""
        }
    }

    fun encodeAdminCloneQr(
        roomCode: String,
        adminPrivateKeyB64: String,
        adminPublicKeyB64: String
    ): String {
        val norm = normalizeRoomCode(roomCode) ?: ""
        return if (norm.isNotEmpty() && adminPrivateKeyB64.isNotBlank() && adminPublicKeyB64.isNotBlank()) {
            "$QR_PREFIX_ADMIN_CLONE$norm:$adminPrivateKeyB64:$adminPublicKeyB64"
        } else {
            ""
        }
    }

    fun parseQrPayload(raw: String): ParsedMeshQrPayload? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        return when {
            trimmed.startsWith(QR_PREFIX_PEER, ignoreCase = true) -> {
                val code = normalizeRoomCode(trimmed.substring(QR_PREFIX_PEER.length)) ?: return null
                ParsedMeshQrPayload.PeerRoom(code)
            }
            trimmed.startsWith(QR_PREFIX_STORE_JOIN, ignoreCase = true) -> {
                val body = trimmed.substring(QR_PREFIX_STORE_JOIN.length)
                val parts = body.split(":")
                if (parts.size != 2) return null
                val code = normalizeRoomCode(parts[0]) ?: return null
                val pub = parts[1].trim()
                if (!isValidAdminPublicKey(pub)) return null
                ParsedMeshQrPayload.StoreJoin(code, pub)
            }
            trimmed.startsWith(QR_PREFIX_ADMIN_CLONE, ignoreCase = true) -> {
                val body = trimmed.substring(QR_PREFIX_ADMIN_CLONE.length)
                val parts = body.split(":")
                if (parts.size != 3) return null
                val code = normalizeRoomCode(parts[0]) ?: return null
                val priv = parts[1].trim()
                val pub = parts[2].trim()
                if (!isValidAdminKeyPair(priv, pub)) return null
                ParsedMeshQrPayload.AdminClone(code, priv, pub)
            }
            else -> null
        }
    }

    fun maskRoomCode(roomCode: String): String {
        val norm = normalizeRoomCode(roomCode) ?: return ""
        return "${norm.take(4)}-••••-••••"
    }
}

/**
 * Dedicated local store for Mesh Room/Store credentials and local Admin PIN hash.
 * Stored in `mesh_room_security_prefs` which is excluded from Android Auto Backup and device transfer.
 */
class MeshRoomStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        MeshRoomSecurity.PREFS_FILE_NAME,
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_MODE = "room_mode"
        private const val KEY_ROOM_CODE = "room_code"
        private const val KEY_ADMIN_PUB = "admin_pub_b64"
        private const val KEY_ADMIN_PRIV = "admin_priv_b64"
        private const val KEY_LOCAL_PIN_HASH = "local_admin_pin_hash"
        private const val KEY_AWAITING_ADMIN_PINNING = "awaiting_admin_key_pinning"
        private const val KEY_VERSION = "room_key_version"
    }

    fun loadConfig(): MeshRoomConfig {
        val modeName = prefs.getString(KEY_MODE, MeshRoomMode.NONE.name) ?: MeshRoomMode.NONE.name
        val mode = try {
            MeshRoomMode.valueOf(modeName)
        } catch (_: IllegalArgumentException) {
            MeshRoomMode.NONE
        }
        val code = prefs.getString(KEY_ROOM_CODE, "")?.trim().orEmpty()
        val pub = prefs.getString(KEY_ADMIN_PUB, "")?.trim().orEmpty()
        val priv = prefs.getString(KEY_ADMIN_PRIV, "")?.trim().orEmpty()
        val pinHash = prefs.getString(KEY_LOCAL_PIN_HASH, "")?.trim().orEmpty()
        val awaiting = prefs.getBoolean(KEY_AWAITING_ADMIN_PINNING, false)
        val version = prefs.getLong(KEY_VERSION, 1L).coerceAtLeast(1L)

        if (mode == MeshRoomMode.NONE || code.isEmpty()) {
            return MeshRoomConfig()
        }
        return MeshRoomConfig(
            mode = mode,
            roomCode = code,
            adminPublicKeyB64 = pub,
            adminPrivateKeyB64 = priv,
            hasLocalAdminPin = pinHash.isNotEmpty(),
            awaitingAdminKeyPinning = awaiting,
            keyVersion = version
        )
    }

    private fun saveConfig(config: MeshRoomConfig, localPinHash: String? = null) {
        val editor = prefs.edit()
            .putString(KEY_MODE, config.mode.name)
            .putString(KEY_ROOM_CODE, config.roomCode)
            .putString(KEY_ADMIN_PUB, config.adminPublicKeyB64)
            .putString(KEY_ADMIN_PRIV, config.adminPrivateKeyB64)
            .putBoolean(KEY_AWAITING_ADMIN_PINNING, config.awaitingAdminKeyPinning)
            .putLong(KEY_VERSION, config.keyVersion)
        if (localPinHash != null) {
            editor.putString(KEY_LOCAL_PIN_HASH, localPinHash)
        }
        editor.apply()
    }

    fun createPeerRoom(): MeshRoomConfig {
        val config = MeshRoomConfig(
            mode = MeshRoomMode.PEER_GROUP,
            roomCode = MeshRoomSecurity.generateRoomCode(),
            awaitingAdminKeyPinning = false,
            keyVersion = 1L
        )
        saveConfig(config, localPinHash = "")
        return config
    }

    fun joinPeerRoom(rawRoomCode: String): MeshRoomConfig? {
        val normalized = MeshRoomSecurity.normalizeRoomCode(rawRoomCode) ?: return null
        val config = MeshRoomConfig(
            mode = MeshRoomMode.PEER_GROUP,
            roomCode = normalized,
            awaitingAdminKeyPinning = false,
            keyVersion = 1L
        )
        saveConfig(config, localPinHash = "")
        return config
    }

    /**
     * Used when joining via a typed 12-character code. Starts as Peer Group with auto-promotion
     * armed until a verified Admin authenticates on this exact room code and pins its public key.
     */
    fun joinByShortCode(rawRoomCode: String): MeshRoomConfig? {
        val normalized = MeshRoomSecurity.normalizeRoomCode(rawRoomCode) ?: return null
        val config = MeshRoomConfig(
            mode = MeshRoomMode.PEER_GROUP,
            roomCode = normalized,
            awaitingAdminKeyPinning = true,
            keyVersion = 1L
        )
        saveConfig(config, localPinHash = "")
        return config
    }

    fun createManagedStore(localPin: String): MeshRoomConfig {
        val pinHash = PasswordSecurityUtil.hashLocalPin(localPin)
        val (privB64, pubB64) = MeshRoomSecurity.generateAdminKeyPair()
        val config = MeshRoomConfig(
            mode = MeshRoomMode.MANAGED_STORE_ADMIN,
            roomCode = MeshRoomSecurity.generateRoomCode(),
            adminPublicKeyB64 = pubB64,
            adminPrivateKeyB64 = privB64,
            hasLocalAdminPin = true,
            awaitingAdminKeyPinning = false,
            keyVersion = 1L
        )
        saveConfig(config, localPinHash = pinHash)
        return config
    }

    fun joinManagedStoreViaQr(rawRoomCode: String, adminPublicKeyB64: String): MeshRoomConfig? {
        val normalized = MeshRoomSecurity.normalizeRoomCode(rawRoomCode) ?: return null
        if (!MeshRoomSecurity.isValidAdminPublicKey(adminPublicKeyB64)) return null
        val config = MeshRoomConfig(
            mode = MeshRoomMode.MANAGED_STORE_CASHIER,
            roomCode = normalized,
            adminPublicKeyB64 = adminPublicKeyB64.trim(),
            awaitingAdminKeyPinning = false,
            keyVersion = 1L
        )
        saveConfig(config, localPinHash = "")
        return config
    }

    /**
     * Promotes a device that joined via typed 12-char code into a Managed Store Cashier
     * once a Store Admin proves ownership of the keypair on that room code.
     */
    fun pinAdminKeyAndPromoteToCashier(adminPublicKeyB64: String): MeshRoomConfig? {
        val current = loadConfig()
        if (!current.canAutoPinAdminFromCode) return null
        if (!MeshRoomSecurity.isValidAdminPublicKey(adminPublicKeyB64)) return null
        val updated = current.copy(
            mode = MeshRoomMode.MANAGED_STORE_CASHIER,
            adminPublicKeyB64 = adminPublicKeyB64.trim(),
            awaitingAdminKeyPinning = false
        )
        saveConfig(updated)
        return updated
    }

    fun cloneManagedStoreAdmin(
        rawRoomCode: String,
        adminPrivateKeyB64: String,
        adminPublicKeyB64: String,
        newLocalPin: String
    ): MeshRoomConfig? {
        val normalized = MeshRoomSecurity.normalizeRoomCode(rawRoomCode) ?: return null
        if (!MeshRoomSecurity.isValidAdminKeyPair(adminPrivateKeyB64, adminPublicKeyB64)) return null
        val pinHash = PasswordSecurityUtil.hashLocalPin(newLocalPin)
        val config = MeshRoomConfig(
            mode = MeshRoomMode.MANAGED_STORE_ADMIN,
            roomCode = normalized,
            adminPublicKeyB64 = adminPublicKeyB64.trim(),
            adminPrivateKeyB64 = adminPrivateKeyB64.trim(),
            hasLocalAdminPin = true,
            awaitingAdminKeyPinning = false,
            keyVersion = 1L
        )
        saveConfig(config, localPinHash = pinHash)
        return config
    }

    fun rotateStoreCode(): Pair<MeshRoomConfig, String>? {
        val current = loadConfig()
        if (!current.isStoreAdmin) return null
        val newCode = MeshRoomSecurity.generateRoomCode()
        val updated = current.copy(
            roomCode = newCode,
            keyVersion = current.keyVersion + 1L
        )
        saveConfig(updated)
        return updated to newCode
    }

    fun applyRotatedStoreCode(newRawCode: String, newKeyVersion: Long): MeshRoomConfig? {
        val current = loadConfig()
        if (!current.isManagedStore) return null
        if (newKeyVersion <= current.keyVersion) return null
        val normalized = MeshRoomSecurity.normalizeRoomCode(newRawCode) ?: return null
        val updated = current.copy(
            roomCode = normalized,
            keyVersion = newKeyVersion
        )
        saveConfig(updated)
        return updated
    }

    fun verifyLocalAdminPin(rawPin: String): Boolean {
        val stored = prefs.getString(KEY_LOCAL_PIN_HASH, "")?.trim().orEmpty()
        if (stored.isEmpty()) return false
        return PasswordSecurityUtil.verifyLocalPin(rawPin, stored)
    }

    fun updateLocalAdminPin(currentPin: String, newPin: String): Boolean {
        val current = loadConfig()
        if (!current.isStoreAdmin) return false
        if (!verifyLocalAdminPin(currentPin)) return false
        if (!PasswordSecurityUtil.validateLocalPin(newPin)) return false
        val newHash = PasswordSecurityUtil.hashLocalPin(newPin)
        prefs.edit().putString(KEY_LOCAL_PIN_HASH, newHash).apply()
        return true
    }

    fun leaveRoom(): MeshRoomConfig {
        prefs.edit().clear().apply()
        return MeshRoomConfig()
    }
}
