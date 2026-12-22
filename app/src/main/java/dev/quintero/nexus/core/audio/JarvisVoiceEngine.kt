package dev.quintero.nexus.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dev.quintero.nexus.R
import dev.quintero.nexus.core.crypto.NexusAppSecurityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.ArrayDeque
import java.util.Locale
import kotlin.math.roundToInt

enum class JarvisAudioCue(
    val rawResId: Int,
    val customFileKey: String,
    val labelEs: String,
    val spokenText: String
) {
    WELCOME_INDUSTRIES(
        rawResId = R.raw.jarvis_welcome_industries,
        customFileKey = "welcome_industries",
        labelEs = "Encendido · Industrias Alejandro",
        spokenText = "Bienvenido, Industrias Alejandro."
    ),
    GREETING_BOSS(
        rawResId = R.raw.jarvis_greeting_boss,
        customFileKey = "greeting_boss",
        labelEs = "Saludo en acceso J.A.R.V.I.S.",
        spokenText = "Buenos días, jefe. ¿Qué hacemos hoy?"
    ),
    ACCESS_GRANTED(
        rawResId = R.raw.jarvis_access_granted,
        customFileKey = "access_granted",
        labelEs = "Acceso concedido",
        spokenText = "Accediendo al sistema."
    ),
    ACCESS_DENIED(
        rawResId = R.raw.jarvis_access_denied,
        customFileKey = "access_denied",
        labelEs = "Acceso denegado",
        spokenText = "Acceso denegado."
    ),
    PIN_SEALED(
        rawResId = R.raw.jarvis_pin_sealed,
        customFileKey = "pin_sealed",
        labelEs = "PIN de 6 dígitos sellado",
        spokenText = "Protocolo de seguridad activado."
    ),
    SYSTEM_LOCKED(
        rawResId = R.raw.jarvis_system_locked,
        customFileKey = "system_locked",
        labelEs = "Sistema bloqueado",
        spokenText = "Sistema bloqueado."
    ),
    HABITS_COMPLETE(
        rawResId = R.raw.jarvis_habits_complete,
        customFileKey = "habits_complete",
        labelEs = "Hábitos completados",
        spokenText = "Todos los hábitos completados, jefe. Excelente trabajo."
    )
}

data class VoiceCandidateInfo(
    val name: String,
    val language: String,
    val country: String,
    val isNetworkRequired: Boolean,
    val quality: Int
)

/**
 * Centralized J.A.R.V.I.S. audio engine handling bundled neural OGG voice cues,
 * user-imported custom clips, haptic keypad ticks, audio ducking, and on-demand
 * daily HUD briefing readout via local TextToSpeech.
 */
class JarvisVoiceEngine private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val securityManager = NexusAppSecurityManager.getInstance(appContext)
    private val audioManager by lazy {
        runCatching { appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()
    }
    private val mainHandler = Handler(Looper.getMainLooper())
    private val customDir: File by lazy {
        File(appContext.filesDir, CUSTOM_AUDIO_DIR).apply { mkdirs() }
    }

    private val lock = Any()
    private val pendingQueue = ArrayDeque<JarvisAudioCue>()
    private var mediaPlayer: MediaPlayer? = null
    private var activeCuePlaying = false
    private var activeDuckFocusRequest: AudioFocusRequest? = null
    private val safetyReleaseFocusRunnable = Runnable { abandonDuckAudioFocus() }

    private var soundPool: SoundPool? = null
    private var keyTickSoundId: Int = 0
    private var keyTickLoaded = false

    private var tts: TextToSpeech? = null
    private var ttsInitializing = false
    private var ttsReady = false
    private var pendingBriefingText: String? = null
    private var isBriefingSpeaking = false

    private val _isSpeakingFlow = MutableStateFlow(false)
    val isSpeakingFlow: StateFlow<Boolean> = _isSpeakingFlow.asStateFlow()

    private val _customOverridesFlow = MutableStateFlow(loadExistingOverrides())
    val customOverridesFlow: StateFlow<Set<JarvisAudioCue>> = _customOverridesFlow.asStateFlow()

    private val _availableSpanishVoicesFlow = MutableStateFlow<List<String>>(emptyList())
    val availableSpanishVoicesFlow: StateFlow<List<String>> = _availableSpanishVoicesFlow.asStateFlow()

    private val _activeTtsVoiceNameFlow = MutableStateFlow("")
    val activeTtsVoiceNameFlow: StateFlow<String> = _activeTtsVoiceNameFlow.asStateFlow()

    private fun loadExistingOverrides(): Set<JarvisAudioCue> {
        return runCatching {
            JarvisAudioCue.entries.filter { cue ->
                customFileFor(cue).let { it.exists() && it.length() > 0L }
            }.toSet()
        }.getOrElse { emptySet() }
    }

    private fun customFileFor(cue: JarvisAudioCue): File =
        File(customDir, "${cue.customFileKey}.audio")

    fun hasCustomAudio(cue: JarvisAudioCue): Boolean =
        cue in _customOverridesFlow.value

    fun importCustomAudio(cue: JarvisAudioCue, uri: Uri): Result<Unit> = runCatching {
        val target = customFileFor(cue)
        val temp = File(customDir, "${cue.customFileKey}.tmp")
        appContext.contentResolver.openInputStream(uri)?.use { input ->
            temp.outputStream().use { out ->
                input.copyTo(out)
                out.flush()
            }
        } ?: error("No se pudo abrir el archivo de audio seleccionado.")
        if (temp.length() <= 0L) {
            temp.delete()
            error("El archivo de audio está vacío.")
        }
        if (target.exists()) target.delete()
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        _customOverridesFlow.value = loadExistingOverrides()
    }

    fun clearCustomAudio(cue: JarvisAudioCue) {
        runCatching {
            val target = customFileFor(cue)
            if (target.exists()) target.delete()
        }
        _customOverridesFlow.value = loadExistingOverrides()
    }

    fun playCue(cue: JarvisAudioCue, interrupt: Boolean = false) {
        val cfg = securityManager.currentConfig
        val ringerMode = runCatching { audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL }
            .getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        if (!shouldPlayForRingerMode(cfg.jarvisVoiceEnabled, cfg.jarvisRespectSilentMode, ringerMode)) {
            return
        }

        mainHandler.post {
            runCatching {
                stopTtsOnly()
                synchronized(lock) {
                    if (interrupt) {
                        releaseMediaPlayerLocked()
                        pendingQueue.clear()
                        activeCuePlaying = false
                    }
                    if (!activeCuePlaying) {
                        startCueLocked(cue)
                    } else if (pendingQueue.lastOrNull() != cue) {
                        pendingQueue.addLast(cue)
                    }
                }
            }.onFailure {
                synchronized(lock) {
                    releaseMediaPlayerLocked()
                    activeCuePlaying = false
                }
                abandonDuckAudioFocus()
                updateSpeakingState()
            }
        }
    }

    fun playKeyTick() {
        val cfg = securityManager.currentConfig
        val ringerMode = runCatching { audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL }
            .getOrDefault(AudioManager.RINGER_MODE_NORMAL)
        if (!shouldPlayForRingerMode(cfg.jarvisHudSfxEnabled, cfg.jarvisRespectSilentMode, ringerMode)) {
            return
        }

        runCatching {
            ensureSoundPool()
            val pool = soundPool ?: return
            if (keyTickLoaded && keyTickSoundId != 0) {
                pool.play(keyTickSoundId, 0.30f, 0.30f, 1, 0, 1.0f)
            }
        }
    }

    fun toggleDailyBriefingSpeech(briefingText: String) {
        if (isBriefingSpeaking) {
            stopAll()
            return
        }
        val clean = briefingText.trim()
        if (clean.isEmpty()) return

        mainHandler.post {
            runCatching {
                synchronized(lock) {
                    releaseMediaPlayerLocked()
                    pendingQueue.clear()
                    activeCuePlaying = false
                }
                if (ttsReady && tts != null) {
                    speakBriefingNow(clean)
                } else {
                    pendingBriefingText = clean
                    initTtsIfNeeded()
                }
            }
        }
    }

    fun prepareInAppVoiceList() {
        mainHandler.post {
            if (ttsReady && tts != null) {
                refreshAvailableVoicesLocked(tts!!)
            } else {
                initTtsIfNeeded()
            }
        }
    }

    fun cycleOrSelectInAppVoice(voiceName: String) {
        securityManager.setPreferredTtsVoiceName(voiceName)
        mainHandler.post {
            val engine = tts
            if (ttsReady && engine != null) {
                val chosen = configureJarvisTtsVoice(engine, voiceName)
                _activeTtsVoiceNameFlow.value = chosen.orEmpty()
                refreshAvailableVoicesLocked(engine)
            } else {
                _activeTtsVoiceNameFlow.value = voiceName
                initTtsIfNeeded()
            }
        }
    }

    fun testInAppVoice() {
        val sample = "Sistemas internos de Industrias Alejandro sincronizados y en línea, jefe."
        mainHandler.post {
            runCatching {
                synchronized(lock) {
                    releaseMediaPlayerLocked()
                    pendingQueue.clear()
                    activeCuePlaying = false
                }
                if (ttsReady && tts != null) {
                    speakBriefingNow(sample)
                } else {
                    pendingBriefingText = sample
                    initTtsIfNeeded()
                }
            }
        }
    }

    private fun refreshAvailableVoicesLocked(engine: TextToSpeech) {
        runCatching {
            val spanishNames = engine.voices
                ?.filter { it.locale?.language.equals("es", ignoreCase = true) }
                ?.sortedWith(
                    compareByDescending<android.speech.tts.Voice> {
                        it.locale?.country.equals("ES", ignoreCase = true)
                    }.thenBy { it.name }
                )
                ?.map { it.name }
                ?.distinct()
                .orEmpty()
            _availableSpanishVoicesFlow.value = spanishNames
        }
    }

    fun stopAll() {
        mainHandler.post {
            runCatching {
                synchronized(lock) {
                    releaseMediaPlayerLocked()
                    pendingQueue.clear()
                    activeCuePlaying = false
                }
                stopTtsOnly()
                abandonDuckAudioFocus()
                updateSpeakingState()
            }
        }
    }

    private fun startCueLocked(cue: JarvisAudioCue) {
        requestDuckAudioFocus()
        val mp = MediaPlayer()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        mp.setAudioAttributes(attrs)

        val customFile = customFileFor(cue)
        val loadedCustom = if (customFile.exists() && customFile.length() > 0L) {
            runCatching {
                mp.setDataSource(customFile.absolutePath)
                true
            }.getOrDefault(false)
        } else {
            false
        }

        if (!loadedCustom) {
            val afd = appContext.resources.openRawResourceFd(cue.rawResId)
                ?: run {
                    mp.release()
                    onCueFinishedLocked()
                    return
                }
            afd.use {
                mp.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
        }

        mp.setOnCompletionListener {
            mainHandler.post {
                synchronized(lock) {
                    onCueFinishedLocked()
                }
            }
        }
        mp.setOnErrorListener { _, _, _ ->
            mainHandler.post {
                synchronized(lock) {
                    onCueFinishedLocked()
                }
            }
            true
        }
        mp.prepare()
        mediaPlayer = mp
        activeCuePlaying = true
        updateSpeakingState()
        mp.start()
    }

    private fun onCueFinishedLocked() {
        releaseMediaPlayerLocked()
        val nextCue = pendingQueue.pollFirst()
        if (nextCue != null) {
            runCatching {
                startCueLocked(nextCue)
            }.onFailure {
                releaseMediaPlayerLocked()
                activeCuePlaying = false
                abandonDuckAudioFocus()
                updateSpeakingState()
            }
        } else {
            activeCuePlaying = false
            abandonDuckAudioFocus()
            updateSpeakingState()
        }
    }

    private fun releaseMediaPlayerLocked() {
        val current = mediaPlayer
        mediaPlayer = null
        if (current != null) {
            runCatching {
                if (current.isPlaying) current.stop()
            }
            runCatching { current.reset() }
            runCatching { current.release() }
        }
    }

    private fun ensureSoundPool() {
        if (soundPool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(attrs)
            .build()
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0 && sampleId == keyTickSoundId) {
                keyTickLoaded = true
            }
        }
        soundPool = pool
        keyTickSoundId = pool.load(appContext, R.raw.jarvis_key_tick, 1)
    }

    private fun initTtsIfNeeded() {
        if (tts != null || ttsInitializing) return
        ttsInitializing = true
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                ttsInitializing = false
                if (status == TextToSpeech.SUCCESS) {
                    val engine = tts ?: return@TextToSpeech
                    val res = engine.setLanguage(Locale.forLanguageTag("es-ES"))
                    val chosen = configureJarvisTtsVoice(
                        tts = engine,
                        preferredVoiceName = securityManager.currentConfig.preferredTtsVoiceName
                    )
                    _activeTtsVoiceNameFlow.value = chosen.orEmpty()
                    refreshAvailableVoicesLocked(engine)
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            isBriefingSpeaking = true
                            updateSpeakingState()
                        }

                        override fun onDone(utteranceId: String?) {
                            isBriefingSpeaking = false
                            abandonDuckAudioFocus()
                            updateSpeakingState()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            isBriefingSpeaking = false
                            abandonDuckAudioFocus()
                            updateSpeakingState()
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            isBriefingSpeaking = false
                            abandonDuckAudioFocus()
                            updateSpeakingState()
                        }
                    })
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                    val queued = pendingBriefingText
                    pendingBriefingText = null
                    if (ttsReady && !queued.isNullOrBlank()) {
                        mainHandler.post { speakBriefingNow(queued) }
                    }
                }
            }
        }.onFailure {
            ttsInitializing = false
            ttsReady = false
        }
    }

    private fun speakBriefingNow(text: String) {
        requestDuckAudioFocus()
        isBriefingSpeaking = true
        updateSpeakingState()
        runCatching {
            val engine = tts
            if (engine != null) {
                val chosen = configureJarvisTtsVoice(
                    tts = engine,
                    preferredVoiceName = securityManager.currentConfig.preferredTtsVoiceName
                )
                if (!chosen.isNullOrBlank()) {
                    _activeTtsVoiceNameFlow.value = chosen
                }
                engine.speak(
                    text,
                    TextToSpeech.QUEUE_FLUSH,
                    createNormalizedSpeechParams(),
                    "jarvis_briefing_${System.currentTimeMillis()}"
                )
            }
        }.onFailure {
            isBriefingSpeaking = false
            abandonDuckAudioFocus()
            updateSpeakingState()
        }
    }

    private fun stopTtsOnly() {
        pendingBriefingText = null
        if (isBriefingSpeaking) {
            isBriefingSpeaking = false
            runCatching { tts?.stop() }
        }
    }

    private fun updateSpeakingState() {
        _isSpeakingFlow.value = activeCuePlaying || isBriefingSpeaking
    }

    private fun requestDuckAudioFocus() {
        runCatching {
            val am = audioManager ?: return
            abandonDuckAudioFocus()
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                .setAudioAttributes(attrs)
                .setAcceptsDelayedFocusGain(false)
                .setOnAudioFocusChangeListener { }
                .build()
            if (am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
                activeDuckFocusRequest = req
                mainHandler.removeCallbacks(safetyReleaseFocusRunnable)
                mainHandler.postDelayed(safetyReleaseFocusRunnable, FOCUS_SAFETY_TIMEOUT_MS)
            }
        }
    }

    private fun abandonDuckAudioFocus() {
        mainHandler.removeCallbacks(safetyReleaseFocusRunnable)
        runCatching {
            val req = activeDuckFocusRequest ?: return
            activeDuckFocusRequest = null
            audioManager?.abandonAudioFocusRequest(req)
        }
    }

    companion object {
        private const val CUSTOM_AUDIO_DIR = "jarvis_custom_audio"
        private const val FOCUS_SAFETY_TIMEOUT_MS = 12_000L

        @Volatile
        private var INSTANCE: JarvisVoiceEngine? = null

        fun getInstance(context: Context): JarvisVoiceEngine {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: JarvisVoiceEngine(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }

        fun shouldPlayForRingerMode(
            voiceEnabled: Boolean,
            respectSilentMode: Boolean,
            ringerMode: Int
        ): Boolean {
            if (!voiceEnabled) return false
            if (!respectSilentMode) return true
            return ringerMode == AudioManager.RINGER_MODE_NORMAL
        }

        fun selectBestCastilianMaleVoiceName(
            candidates: List<VoiceCandidateInfo>,
            preferredName: String = ""
        ): String? {
            if (candidates.isEmpty()) return null
            val cleanPref = preferredName.trim()
            if (cleanPref.isNotEmpty()) {
                val explicit = candidates.firstOrNull { it.name == cleanPref }
                if (explicit != null) return explicit.name
            }
            val spanishCandidates = candidates.filter { it.language.equals("es", ignoreCase = true) }
            if (spanishCandidates.isEmpty()) return null

            val maleTokens = listOf("eef", "eed", "male", "hombre", "alvaro", "jorge", "enrique", "pablo", "sergio", "diego")
            val femaleTokens = listOf("eea", "eec", "eee", "female", "mujer", "elena", "elvira", "lucia", "monica")

            return spanishCandidates.maxByOrNull { c ->
                val lowerName = c.name.lowercase(Locale.US)
                var score = 0
                if (c.country.equals("ES", ignoreCase = true)) score += 100
                if (maleTokens.any { lowerName.contains(it) }) score += 60
                if (femaleTokens.any { lowerName.contains(it) }) score -= 40
                if (!c.isNetworkRequired) score += 15
                if (c.quality >= 400) {
                    score += 20
                } else if (c.quality >= 300) {
                    score += 10
                }
                score
            }?.name
        }

        fun configureJarvisTtsVoice(
            tts: TextToSpeech,
            preferredVoiceName: String = ""
        ): String? {
            return runCatching {
                tts.setLanguage(Locale.forLanguageTag("es-ES"))
                val voices = tts.voices?.toList().orEmpty()
                val infos = voices.map { v ->
                    VoiceCandidateInfo(
                        name = v.name,
                        language = v.locale?.language.orEmpty(),
                        country = v.locale?.country.orEmpty(),
                        isNetworkRequired = v.isNetworkConnectionRequired,
                        quality = v.quality
                    )
                }
                val selectedName = selectBestCastilianMaleVoiceName(infos, preferredVoiceName)
                val matched = selectedName?.let { name -> voices.firstOrNull { it.name == name } }
                if (matched != null) {
                    tts.voice = matched
                }
                tts.setPitch(0.96f)
                tts.setSpeechRate(0.94f)
                matched?.name
            }.getOrNull()
        }

        fun createNormalizedSpeechParams(): Bundle = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        fun buildDailyBriefingSpeech(
            cityName: String,
            tempC: Double?,
            conditionLabel: String,
            classOrTasksSummary: String,
            workoutSummary: String,
            habitsDone: Int,
            habitsTotal: Int
        ): String {
            val weatherPart = if (tempC != null) {
                "En $cityName hay ${tempC.roundToInt()} grados, ${conditionLabel.lowercase(Locale.forLanguageTag("es-ES"))}."
            } else {
                "Clima de $cityName listo para actualizar."
            }
            val habitsPart = if (habitsTotal > 0) {
                "Llevas $habitsDone de $habitsTotal hábitos completados."
            } else {
                ""
            }
            return listOf(
                "Resumen del día, jefe.",
                weatherPart,
                classOrTasksSummary.trim().ifBlank { "" }.let { if (it.isNotEmpty() && !it.endsWith(".")) "$it." else it },
                workoutSummary.trim().ifBlank { "" }.let { if (it.isNotEmpty() && !it.endsWith(".")) "$it." else it },
                habitsPart
            ).filter { it.isNotBlank() }.joinToString(" ")
        }
    }
}
