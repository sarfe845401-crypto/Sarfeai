package com.example.security

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import java.security.SecureRandom

object CryptoUtils {
    private const val KEY_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val secureRandom = SecureRandom()

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun normalizeLicenseKey(rawKey: String): String =
        rawKey.trim().uppercase().replace(" ", "")

    fun hashLicenseKey(rawKey: String): String =
        sha256Hex(normalizeLicenseKey(rawKey))

    @SuppressLint("HardwareIds")
    fun computeDeviceHash(context: Context): String {
        val androidId = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        }.getOrNull().orEmpty()
        val fingerprint = "${androidId}|${Build.MANUFACTURER}|${Build.MODEL}|${context.packageName}"
        return sha256Hex(fingerprint)
    }

    fun generateFormattedLicenseKey(): String {
        val group = { (1..4).map { KEY_CHARS[secureRandom.nextInt(KEY_CHARS.length)] }.joinToString("") }
        return "SARFE-${group()}-${group()}-${group()}"
    }

    fun shortHash(hash: String): String {
        if (hash.length <= 12) return hash
        return "${hash.take(6)}…${hash.takeLast(6)}"
    }
}
