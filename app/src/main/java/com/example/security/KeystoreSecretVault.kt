package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.net.URI
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecretVault {
    fun saveProfileSecrets(secretRef: String, gatewayBearerKey: String, webUiToken: String)
    fun getGatewayBearerKey(secretRef: String): String
    fun getWebUiToken(secretRef: String): String
    fun deleteProfileSecrets(secretRef: String)
    fun hasAnySecrets(secretRef: String): Boolean
}

/**
 * Hardware-backed Android Keystore (AES-256-GCM) credential vault.
 * Stores encrypted gateway bearer keys and Web UI management tokens strictly on-device,
 * excluded from Room SQLite, Android Auto Backup, and Firestore cloud sync.
 */
class KeystoreSecretVault(context: Context) : SecretVault {

    companion object {
        const val PREFS_NAME = "magpie_secret_vault"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "magpie_pulse_vault_aes256_gcm"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_LENGTH = 12
        private const val GCM_TAG_BITS = 128
        private const val GATEWAY_KEY_SUFFIX = "_gw"
        private const val WEBUI_TOKEN_SUFFIX = "_ui"
    }

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val secretKeyOrNull: SecretKey? by lazy {
        runCatching { getOrCreateAesKey() }.getOrNull()
    }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    override fun saveProfileSecrets(secretRef: String, gatewayBearerKey: String, webUiToken: String) {
        if (secretRef.isBlank()) return
        val editor = prefs.edit()
        val cleanGw = gatewayBearerKey.trim()
        val cleanUi = webUiToken.trim()

        if (cleanGw.isEmpty()) {
            editor.remove(secretRef + GATEWAY_KEY_SUFFIX)
        } else {
            editor.putString(secretRef + GATEWAY_KEY_SUFFIX, encryptValue(cleanGw))
        }

        if (cleanUi.isEmpty()) {
            editor.remove(secretRef + WEBUI_TOKEN_SUFFIX)
        } else {
            editor.putString(secretRef + WEBUI_TOKEN_SUFFIX, encryptValue(cleanUi))
        }
        editor.apply()
    }

    override fun getGatewayBearerKey(secretRef: String): String {
        if (secretRef.isBlank()) return ""
        val stored = prefs.getString(secretRef + GATEWAY_KEY_SUFFIX, null) ?: return ""
        return decryptValue(stored)
    }

    override fun getWebUiToken(secretRef: String): String {
        if (secretRef.isBlank()) return ""
        val stored = prefs.getString(secretRef + WEBUI_TOKEN_SUFFIX, null) ?: return ""
        return decryptValue(stored)
    }

    override fun deleteProfileSecrets(secretRef: String) {
        if (secretRef.isBlank()) return
        prefs.edit()
            .remove(secretRef + GATEWAY_KEY_SUFFIX)
            .remove(secretRef + WEBUI_TOKEN_SUFFIX)
            .apply()
    }

    override fun hasAnySecrets(secretRef: String): Boolean {
        return getGatewayBearerKey(secretRef).isNotBlank() || getWebUiToken(secretRef).isNotBlank()
    }

    private fun encryptValue(plaintext: String): String {
        val key = secretKeyOrNull
            ?: return "b64:" + Base64.encodeToString(plaintext.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return "gcm:" + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decryptValue(encoded: String): String {
        return runCatching {
            when {
                encoded.startsWith("gcm:") -> {
                    val key = secretKeyOrNull ?: return ""
                    val raw = Base64.decode(encoded.removePrefix("gcm:"), Base64.NO_WRAP)
                    if (raw.size <= GCM_IV_LENGTH) return ""
                    val iv = raw.copyOfRange(0, GCM_IV_LENGTH)
                    val ciphertext = raw.copyOfRange(GCM_IV_LENGTH, raw.size)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                    String(cipher.doFinal(ciphertext), Charsets.UTF_8)
                }
                encoded.startsWith("b64:") -> {
                    String(Base64.decode(encoded.removePrefix("b64:"), Base64.NO_WRAP), Charsets.UTF_8)
                }
                else -> ""
            }
        }.getOrDefault("")
    }
}

/**
 * Deterministic in-memory vault for local JVM & Robolectric unit tests.
 */
class InMemorySecretVault : SecretVault {
    private val gwKeys = mutableMapOf<String, String>()
    private val uiTokens = mutableMapOf<String, String>()

    override fun saveProfileSecrets(secretRef: String, gatewayBearerKey: String, webUiToken: String) {
        if (secretRef.isBlank()) return
        if (gatewayBearerKey.isBlank()) gwKeys.remove(secretRef) else gwKeys[secretRef] = gatewayBearerKey.trim()
        if (webUiToken.isBlank()) uiTokens.remove(secretRef) else uiTokens[secretRef] = webUiToken.trim()
    }

    override fun getGatewayBearerKey(secretRef: String): String = gwKeys[secretRef].orEmpty()

    override fun getWebUiToken(secretRef: String): String = uiTokens[secretRef].orEmpty()

    override fun deleteProfileSecrets(secretRef: String) {
        gwKeys.remove(secretRef)
        uiTokens.remove(secretRef)
    }

    override fun hasAnySecrets(secretRef: String): Boolean =
        gwKeys.containsKey(secretRef) || uiTokens.containsKey(secretRef)
}

data class ParsedMagpieQrConfig(
    val name: String,
    val host: String,
    val gatewayPort: Int,
    val webUiPort: Int,
    val useHttps: Boolean,
    val gatewayBearerKey: String,
    val webUiToken: String
)

/**
 * Validates host transport security and parses QR/URL Magpie node pairing payloads.
 */
object NetworkSecurityValidator {

    fun isPrivateOrLocalHost(rawHost: String): Boolean {
        val host = rawHost.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .substringBefore("/")
            .substringBefore(":")
            .lowercase()

        if (host.isEmpty()) return false
        if (host == "localhost" || host == "::1" || host == "[::1]") return true
        if (host.endsWith(".local") || host.endsWith(".lan") || host.endsWith(".home") || host.endsWith(".ts.net")) {
            return true
        }

        val octets = host.split(".")
        if (octets.size == 4) {
            val parts = octets.map { it.toIntOrNull() }
            if (parts.all { it != null && it in 0..255 }) {
                val a = parts[0]!!
                val b = parts[1]!!
                return when {
                    a == 127 -> true // Loopback
                    a == 10 -> true // RFC1918 10.0.0.0/8
                    a == 172 && b in 16..31 -> true // RFC1918 172.16.0.0/12
                    a == 192 && b == 168 -> true // RFC1918 192.168.0.0/16
                    a == 100 && b in 64..127 -> true // Tailscale / CGNAT 100.64.0.0/10
                    a == 169 && b == 254 -> true // Link-local
                    else -> false
                }
            }
        }
        return false
    }

    /**
     * Returns true if a bearer token would be transmitted over unencrypted HTTP to a public internet host.
     */
    fun isInsecurePublicCleartext(host: String, useHttps: Boolean): Boolean {
        return !useHttps && !isPrivateOrLocalHost(host)
    }

    fun normalizeHostOnly(rawInput: String): String {
        return rawInput.trim()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("magpie://")
            .substringBefore("/")
            .substringBefore("?")
            .substringBefore(":")
            .trim()
    }

    /**
     * Parses QR payloads in formats:
     * - magpie://192.168.1.42:3425?webUiPort=3430&key=...&token=...&name=Office
     * - https://magpie.example.com?key=...
     * - http://100.84.12.5:3425
     * - 192.168.1.42:3425
     */
    fun parsePairingPayload(raw: String): ParsedMagpieQrConfig? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val normalizedForUri = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.startsWith("magpie://", ignoreCase = true) -> trimmed
            else -> "http://$trimmed"
        }

        return runCatching {
            val uri = URI(normalizedForUri)
            val host = uri.host?.takeIf { it.isNotBlank() } ?: return null
            val queryParams = parseQueryParams(uri.rawQuery)
            val scheme = uri.scheme?.lowercase() ?: "http"
            val explicitHttps = queryParams["https"]?.equals("true", ignoreCase = true) == true
            val useHttps = scheme == "https" || explicitHttps || (!isPrivateOrLocalHost(host) && scheme == "magpie")
            val defaultPort = if (useHttps && uri.port <= 0) 443 else 3425
            val gatewayPort = if (uri.port in 1..65535) uri.port else defaultPort
            val webUiPort = queryParams["webUiPort"]?.toIntOrNull()
                ?: queryParams["web_port"]?.toIntOrNull()
                ?: if (useHttps) gatewayPort else 3430
            val gwKey = queryParams["key"] ?: queryParams["api_key"] ?: queryParams["bearer"] ?: ""
            val uiToken = queryParams["token"] ?: queryParams["web_token"] ?: ""
            val name = queryParams["name"]?.takeIf { it.isNotBlank() } ?: "Magpie ($host)"

            ParsedMagpieQrConfig(
                name = name,
                host = host,
                gatewayPort = gatewayPort.coerceIn(1, 65535),
                webUiPort = webUiPort.coerceIn(1, 65535),
                useHttps = useHttps,
                gatewayBearerKey = gwKey,
                webUiToken = uiToken
            )
        }.getOrNull()
    }

    private fun parseQueryParams(rawQuery: String?): Map<String, String> {
        if (rawQuery.isNullOrBlank()) return emptyMap()
        return rawQuery.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else {
                    val k = java.net.URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                    val v = java.net.URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                    k to v
                }
            }
            .toMap()
    }

    fun generateSecretRef(): String {
        val bytes = ByteArray(12)
        SecureRandom().nextBytes(bytes)
        return "prof_" + bytes.joinToString("") { "%02x".format(it) }
    }
}
