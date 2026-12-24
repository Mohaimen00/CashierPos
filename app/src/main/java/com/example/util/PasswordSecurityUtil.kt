package com.example.util

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * General-purpose cryptographic and local PIN security utilities compatible with Android API 24+
 * and plain JVM unit tests (no hardcoded secrets, no API 26+ dependencies).
 */
object PasswordSecurityUtil {

    private const val DEFAULT_PBKDF2_ITERATIONS = 60_000
    private const val DEFAULT_SALT_BYTES = 16
    private const val DEFAULT_DERIVED_KEY_BYTES = 32
    private const val PIN_RECORD_VERSION = "v1"
    const val MIN_LOCAL_PIN_LENGTH = 4
    const val MAX_LOCAL_PIN_LENGTH = 8

    private val secureRandom = SecureRandom()
    private val HEX_ALPHABET = "0123456789abcdef".toCharArray()
    private const val BASE64_URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun generateRandomBytes(size: Int): ByteArray {
        val bytes = ByteArray(size)
        secureRandom.nextBytes(bytes)
        return bytes
    }

    /**
     * Validates a user-chosen local Admin PIN (4 to 8 digits after normalizing Eastern numerals).
     * Returns the normalized digit string when valid, or null otherwise.
     */
    fun normalizeAndValidateLocalPin(rawPin: String): String? {
        val normalized = normalizeToWesternDigits(rawPin.trim())
        if (normalized.length !in MIN_LOCAL_PIN_LENGTH..MAX_LOCAL_PIN_LENGTH) return null
        if (normalized.any { it !in '0'..'9' }) return null
        return normalized
    }

    fun validateLocalPin(rawPin: String): Boolean = normalizeAndValidateLocalPin(rawPin) != null

    /**
     * Computes SHA-256 hex digest of UTF-8 [input].
     */
    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return bytesToHex(digest.digest(input.toByteArray(StandardCharsets.UTF_8)))
    }

    /**
     * Computes HMAC-SHA256 hex digest for [keyBytes] and UTF-8 [message].
     */
    fun hmacSha256Hex(keyBytes: ByteArray, message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))
        return bytesToHex(mac.doFinal(message.toByteArray(StandardCharsets.UTF_8)))
    }

    /**
     * Pure-Kotlin PBKDF2-HMAC-SHA256 (RFC 2898) so behavior is identical on API 24–36 and JVM tests.
     */
    fun pbkdf2HmacSha256(
        password: String,
        salt: ByteArray,
        iterations: Int = DEFAULT_PBKDF2_ITERATIONS,
        keyLengthBytes: Int = DEFAULT_DERIVED_KEY_BYTES
    ): ByteArray {
        require(iterations > 0) { "iterations must be > 0" }
        require(keyLengthBytes > 0) { "keyLengthBytes must be > 0" }
        val mac = Mac.getInstance("HmacSHA256")
        val keyBytes = password.toByteArray(StandardCharsets.UTF_8)
        mac.init(SecretKeySpec(keyBytes, "HmacSHA256"))

        val hLen = mac.macLength
        val blocks = (keyLengthBytes + hLen - 1) / hLen
        val output = ByteArray(blocks * hLen)
        val blockSalt = ByteArray(salt.size + 4)
        System.arraycopy(salt, 0, blockSalt, 0, salt.size)

        for (blockIndex in 1..blocks) {
            blockSalt[salt.size] = ((blockIndex ushr 24) and 0xFF).toByte()
            blockSalt[salt.size + 1] = ((blockIndex ushr 16) and 0xFF).toByte()
            blockSalt[salt.size + 2] = ((blockIndex ushr 8) and 0xFF).toByte()
            blockSalt[salt.size + 3] = (blockIndex and 0xFF).toByte()

            var u = mac.doFinal(blockSalt)
            val t = u.copyOf()
            for (i in 1 until iterations) {
                u = mac.doFinal(u)
                for (j in t.indices) {
                    t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            System.arraycopy(t, 0, output, (blockIndex - 1) * hLen, hLen)
        }
        return output.copyOf(keyLengthBytes)
    }

    /**
     * Hashes a local Admin PIN with a random salt using PBKDF2-HMAC-SHA256.
     * Format: `v1:<iterations>:<saltHex>:<hashHex>`
     */
    fun hashLocalPin(rawPin: String, iterations: Int = DEFAULT_PBKDF2_ITERATIONS): String {
        val normalized = normalizeAndValidateLocalPin(rawPin)
            ?: throw IllegalArgumentException("Local PIN must be $MIN_LOCAL_PIN_LENGTH-$MAX_LOCAL_PIN_LENGTH digits")
        val salt = generateRandomBytes(DEFAULT_SALT_BYTES)
        val derived = pbkdf2HmacSha256(normalized, salt, iterations, DEFAULT_DERIVED_KEY_BYTES)
        return "$PIN_RECORD_VERSION:$iterations:${bytesToHex(salt)}:${bytesToHex(derived)}"
    }

    /**
     * Verifies a candidate PIN against a stored `v1:<iterations>:<saltHex>:<hashHex>` record
     * using constant-time comparison.
     */
    fun verifyLocalPin(rawPin: String, storedRecord: String): Boolean {
        val normalized = normalizeToWesternDigits(rawPin.trim())
        if (normalized.isEmpty() || storedRecord.isBlank()) return false
        val parts = storedRecord.split(":")
        if (parts.size != 4 || parts[0] != PIN_RECORD_VERSION) return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it > 0 } ?: return false
        val salt = hexToBytes(parts[2]) ?: return false
        val expectedHash = hexToBytes(parts[3]) ?: return false
        val candidateHash = pbkdf2HmacSha256(normalized, salt, iterations, expectedHash.size)
        return MessageDigest.isEqual(candidateHash, expectedHash)
    }

    /**
     * Constant-time string comparison using UTF-8 bytes.
     */
    fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(StandardCharsets.UTF_8)
        val bBytes = b.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    fun bytesToHex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_ALPHABET[v ushr 4]
            out[i * 2 + 1] = HEX_ALPHABET[v and 0x0F]
        }
        return String(out)
    }

    fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        val out = ByteArray(hex.length / 2)
        for (i in out.indices) {
            val hi = hex[i * 2].digitToIntOrNull(16) ?: return null
            val lo = hex[i * 2 + 1].digitToIntOrNull(16) ?: return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    /**
     * Pure-Kotlin Base64URL (RFC 4648 §5, unpadded) encoder compatible with API 24+ and plain JVM tests.
     */
    fun base64UrlEncode(data: ByteArray): String {
        if (data.isEmpty()) return ""
        val sb = StringBuilder((data.size * 4 + 2) / 3)
        var i = 0
        while (i < data.size) {
            val b0 = data[i].toInt() and 0xFF
            val hasB1 = i + 1 < data.size
            val hasB2 = i + 2 < data.size
            val b1 = if (hasB1) data[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) data[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2

            sb.append(BASE64_URL_ALPHABET[(triple ushr 18) and 0x3F])
            sb.append(BASE64_URL_ALPHABET[(triple ushr 12) and 0x3F])
            if (hasB1) sb.append(BASE64_URL_ALPHABET[(triple ushr 6) and 0x3F])
            if (hasB2) sb.append(BASE64_URL_ALPHABET[triple and 0x3F])
            i += 3
        }
        return sb.toString()
    }

    /**
     * Pure-Kotlin Base64URL (RFC 4648 §5, unpadded or padded) decoder compatible with API 24+ and plain JVM tests.
     */
    fun base64UrlDecode(encoded: String): ByteArray? {
        val clean = encoded.trim().trimEnd('=')
        if (clean.isEmpty()) return ByteArray(0)
        if (clean.length % 4 == 1) return null
        val out = ByteArray((clean.length * 3) / 4)
        var outIndex = 0
        var i = 0
        while (i < clean.length) {
            val c0 = decodeBase64UrlChar(clean[i]) ?: return null
            val c1 = if (i + 1 < clean.length) decodeBase64UrlChar(clean[i + 1]) ?: return null else return null
            val hasC2 = i + 2 < clean.length
            val hasC3 = i + 3 < clean.length
            val c2 = if (hasC2) decodeBase64UrlChar(clean[i + 2]) ?: return null else 0
            val c3 = if (hasC3) decodeBase64UrlChar(clean[i + 3]) ?: return null else 0

            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out[outIndex++] = ((triple ushr 16) and 0xFF).toByte()
            if (hasC2 && outIndex < out.size) {
                out[outIndex++] = ((triple ushr 8) and 0xFF).toByte()
            }
            if (hasC3 && outIndex < out.size) {
                out[outIndex++] = (triple and 0xFF).toByte()
            }
            i += 4
        }
        return out
    }

    private fun decodeBase64UrlChar(c: Char): Int? = when (c) {
        in 'A'..'Z' -> c - 'A'
        in 'a'..'z' -> c - 'a' + 26
        in '0'..'9' -> c - '0' + 52
        '-', '+' -> 62
        '_', '/' -> 63
        else -> null
    }
}
