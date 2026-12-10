package com.example.core.backup

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure JVM & Android API 24+ cryptographic utilities for portable encrypted backups:
 * - PBKDF2WithHmacSHA256 key derivation with random 16-byte salt
 * - AES-256-GCM authenticated encryption with random 12-byte IV
 * - SHA-256 integrity hashing
 */
object BackupCrypto {

    const val PBKDF2_ITERATIONS = 120_000

    fun encryptAesGcm(plaintext: ByteArray, passphrase: String, iterations: Int = PBKDF2_ITERATIONS): EncryptedPayload {
        require(passphrase.isNotBlank())
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(passphrase, salt, iterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext)

        return EncryptedPayload(
            saltBase64 = encodeBase64(salt),
            ivBase64 = encodeBase64(iv),
            ciphertextBase64 = encodeBase64(ciphertext),
            iterations = iterations,
        )
    }

    fun decryptAesGcm(payload: EncryptedPayload, passphrase: String): ByteArray {
        val salt = decodeBase64(payload.saltBase64)
        val iv = decodeBase64(payload.ivBase64)
        val ciphertext = decodeBase64(payload.ciphertextBase64)
        val key = deriveAesKey(passphrase, salt, payload.iterations.coerceAtLeast(10_000))

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return cipher.doFinal(ciphertext)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        val raw = factory.generateSecret(spec).encoded
        return SecretKeySpec(raw, "AES")
    }

    private const val B64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun encodeBase64(bytes: ByteArray): String {
        val out = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2

            out.append(B64_CHARS[(triple ushr 18) and 0x3F])
            out.append(B64_CHARS[(triple ushr 12) and 0x3F])
            out.append(if (hasB1) B64_CHARS[(triple ushr 6) and 0x3F] else '=')
            out.append(if (hasB2) B64_CHARS[triple and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    fun decodeBase64(input: String): ByteArray {
        val clean = input.filter { !it.isWhitespace() }
        if (clean.isEmpty()) return ByteArray(0)
        require(clean.length % 4 == 0) { "Invalid base64 length" }
        val padding = clean.takeLast(2).count { it == '=' }
        val out = ByteArray((clean.length / 4) * 3 - padding)
        var outIdx = 0
        var i = 0
        while (i < clean.length) {
            val c0 = B64_CHARS.indexOf(clean[i])
            val c1 = B64_CHARS.indexOf(clean[i + 1])
            val c2 = if (clean[i + 2] == '=') 0 else B64_CHARS.indexOf(clean[i + 2])
            val c3 = if (clean[i + 3] == '=') 0 else B64_CHARS.indexOf(clean[i + 3])
            require(c0 >= 0 && c1 >= 0 && c2 >= 0 && c3 >= 0) { "Invalid base64 char" }
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            if (outIdx < out.size) out[outIdx++] = ((triple ushr 16) and 0xFF).toByte()
            if (outIdx < out.size) out[outIdx++] = ((triple ushr 8) and 0xFF).toByte()
            if (outIdx < out.size) out[outIdx++] = (triple and 0xFF).toByte()
            i += 4
        }
        return out
    }

    data class EncryptedPayload(
        val saltBase64: String,
        val ivBase64: String,
        val ciphertextBase64: String,
        val iterations: Int,
    )
}
