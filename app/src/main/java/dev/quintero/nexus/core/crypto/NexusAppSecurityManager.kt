package dev.quintero.nexus.core.crypto

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class NexusAppSecurityConfig(
    val isPinEnabled: Boolean = false,
    val allowSystemCredentialFallback: Boolean = true,
    val relockTimeoutSeconds: Int = 30, // -1 = solo al abrir, 0 = inmediato, 30 = 30s, 120 = 2m
    val flagSecureInVault: Boolean = true,
    val flagSecureAppWide: Boolean = false,
    val setupPromptDismissed: Boolean = false,
    val jarvisVoiceEnabled: Boolean = true,
    val jarvisHudSfxEnabled: Boolean = true,
    val jarvisRespectSilentMode: Boolean = true,
    val preferredTtsVoiceName: String = ""
)

/**
 * App-wide Stark / J.A.R.V.I.S. 6-digit access gate & security policy manager.
 * Stores salted PBKDF2-HMAC-SHA256 PIN digests encrypted via Android Keystore.
 */
class NexusAppSecurityManager private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _configFlow = MutableStateFlow(loadConfig())
    val configFlow: StateFlow<NexusAppSecurityConfig> = _configFlow.asStateFlow()

    val currentConfig: NexusAppSecurityConfig
        get() = _configFlow.value

    private fun loadConfig(): NexusAppSecurityConfig {
        val salt = DeviceKeystoreCrypto.readAndMigrateSecret(prefs, KEY_APP_PIN_SALT)
        val hash = DeviceKeystoreCrypto.readAndMigrateSecret(prefs, KEY_APP_PIN_HASH)
        val hasPin = salt.isNotBlank() && hash.isNotBlank()
        val enabled = prefs.getBoolean(KEY_APP_PIN_ENABLED, false) && hasPin
        return NexusAppSecurityConfig(
            isPinEnabled = enabled,
            allowSystemCredentialFallback = prefs.getBoolean(KEY_ALLOW_DEVICE_FALLBACK, true),
            relockTimeoutSeconds = prefs.getInt(KEY_RELOCK_TIMEOUT_SEC, 30),
            flagSecureInVault = prefs.getBoolean(KEY_FLAG_SECURE_VAULT, true),
            flagSecureAppWide = prefs.getBoolean(KEY_FLAG_SECURE_APP, false),
            setupPromptDismissed = prefs.getBoolean(KEY_SETUP_DISMISSED, false),
            jarvisVoiceEnabled = prefs.getBoolean(KEY_JARVIS_VOICE_ENABLED, true),
            jarvisHudSfxEnabled = prefs.getBoolean(KEY_JARVIS_HUD_SFX_ENABLED, true),
            jarvisRespectSilentMode = prefs.getBoolean(KEY_JARVIS_RESPECT_SILENT, true),
            preferredTtsVoiceName = prefs.getString(KEY_PREFERRED_TTS_VOICE, "").orEmpty()
        )
    }

    fun configureSixDigitPin(pin: String) {
        val clean = pin.trim()
        require(clean.length == 6 && clean.all { it.isDigit() }) {
            "El código PIN de J.A.R.V.I.S. debe tener exactamente 6 dígitos."
        }
        val salt = DeviceKeystoreCrypto.generateSaltHex(16)
        val hash = DeviceKeystoreCrypto.hashPinPbkdf2(clean, salt)
        DeviceKeystoreCrypto.writeEncryptedSecret(prefs, KEY_APP_PIN_SALT, salt)
        DeviceKeystoreCrypto.writeEncryptedSecret(prefs, KEY_APP_PIN_HASH, hash)
        prefs.edit()
            .putBoolean(KEY_APP_PIN_ENABLED, true)
            .putBoolean(KEY_SETUP_DISMISSED, true)
            .apply()
        _configFlow.value = loadConfig()
    }

    fun verifySixDigitPin(candidatePin: String): Boolean {
        val clean = candidatePin.trim()
        if (clean.length != 6) return false
        val salt = DeviceKeystoreCrypto.readAndMigrateSecret(prefs, KEY_APP_PIN_SALT)
        val hash = DeviceKeystoreCrypto.readAndMigrateSecret(prefs, KEY_APP_PIN_HASH)
        return DeviceKeystoreCrypto.verifyPinPbkdf2(clean, salt, hash)
    }

    fun disablePinLock() {
        prefs.edit()
            .putBoolean(KEY_APP_PIN_ENABLED, false)
            .remove(KEY_APP_PIN_SALT)
            .remove(KEY_APP_PIN_HASH)
            .apply()
        _configFlow.value = loadConfig()
    }

    fun setRelockTimeoutSeconds(seconds: Int) {
        prefs.edit().putInt(KEY_RELOCK_TIMEOUT_SEC, seconds).apply()
        _configFlow.update { it.copy(relockTimeoutSeconds = seconds) }
    }

    fun setAllowSystemCredentialFallback(allow: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_DEVICE_FALLBACK, allow).apply()
        _configFlow.update { it.copy(allowSystemCredentialFallback = allow) }
    }

    fun setFlagSecureInVault(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLAG_SECURE_VAULT, enabled).apply()
        _configFlow.update { it.copy(flagSecureInVault = enabled) }
    }

    fun setFlagSecureAppWide(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLAG_SECURE_APP, enabled).apply()
        _configFlow.update { it.copy(flagSecureAppWide = enabled) }
    }

    fun dismissSetupPrompt() {
        prefs.edit().putBoolean(KEY_SETUP_DISMISSED, true).apply()
        _configFlow.update { it.copy(setupPromptDismissed = true) }
    }

    fun setJarvisVoiceEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_JARVIS_VOICE_ENABLED, enabled).apply()
        _configFlow.update { it.copy(jarvisVoiceEnabled = enabled) }
    }

    fun setJarvisHudSfxEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_JARVIS_HUD_SFX_ENABLED, enabled).apply()
        _configFlow.update { it.copy(jarvisHudSfxEnabled = enabled) }
    }

    fun setJarvisRespectSilentMode(respect: Boolean) {
        prefs.edit().putBoolean(KEY_JARVIS_RESPECT_SILENT, respect).apply()
        _configFlow.update { it.copy(jarvisRespectSilentMode = respect) }
    }

    fun setPreferredTtsVoiceName(voiceName: String) {
        val clean = voiceName.trim()
        prefs.edit().putString(KEY_PREFERRED_TTS_VOICE, clean).apply()
        _configFlow.update { it.copy(preferredTtsVoiceName = clean) }
    }

    fun shouldRelockOnForeground(lastBackgroundMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cfg = currentConfig
        if (!cfg.isPinEnabled) return false
        if (lastBackgroundMillis <= 0L) return false
        return when {
            cfg.relockTimeoutSeconds < 0 -> false // Solo al iniciar en frío
            cfg.relockTimeoutSeconds == 0 -> true // Inmediato al minimizar
            else -> (nowMillis - lastBackgroundMillis) >= (cfg.relockTimeoutSeconds * 1000L)
        }
    }

    companion object {
        private const val PREFS_NAME = "nexus_app_security_prefs"
        private const val KEY_APP_PIN_ENABLED = "jarvis_pin_enabled_v1"
        private const val KEY_APP_PIN_SALT = "jarvis_pin_salt_v1"
        private const val KEY_APP_PIN_HASH = "jarvis_pin_hash_v1"
        private const val KEY_ALLOW_DEVICE_FALLBACK = "jarvis_allow_device_cred_v1"
        private const val KEY_RELOCK_TIMEOUT_SEC = "jarvis_relock_timeout_sec_v1"
        private const val KEY_FLAG_SECURE_VAULT = "jarvis_flag_secure_vault_v1"
        private const val KEY_FLAG_SECURE_APP = "jarvis_flag_secure_app_v1"
        private const val KEY_SETUP_DISMISSED = "jarvis_setup_prompt_dismissed_v1"
        private const val KEY_JARVIS_VOICE_ENABLED = "jarvis_voice_enabled_v1"
        private const val KEY_JARVIS_HUD_SFX_ENABLED = "jarvis_hud_sfx_enabled_v1"
        private const val KEY_JARVIS_RESPECT_SILENT = "jarvis_respect_silent_v1"
        private const val KEY_PREFERRED_TTS_VOICE = "jarvis_preferred_tts_voice_v1"

        @Volatile
        private var INSTANCE: NexusAppSecurityManager? = null

        fun getInstance(context: Context): NexusAppSecurityManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NexusAppSecurityManager(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }
    }
}
