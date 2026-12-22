package dev.quintero.nexus.feature.cardio

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dev.quintero.nexus.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

enum class LiveRecordingStatus {
    IDLE,
    RECORDING,
    MANUAL_PAUSED,
    AUTO_PAUSED
}

data class CardioLiveState(
    val status: LiveRecordingStatus = LiveRecordingStatus.IDLE,
    val sportType: CardioSportType = CardioSportType.RUNNING,
    val autoPauseEnabled: Boolean = true,
    val voiceCuesEnabled: Boolean = true,
    val movingDurationMs: Long = 0L,
    val elapsedDurationMs: Long = 0L,
    val distanceMeters: Double = 0.0,
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0,
    val rollingSpeedMps: Double = 0.0,
    val maxSpeedMps: Double = 0.0,
    val currentLat: Double? = null,
    val currentLon: Double? = null,
    val gpsAccuracyMeters: Float? = null,
    val points: List<CardioTrackPointDto> = emptyList(),
    val splits: List<CardioSplitDto> = emptyList(),
    val latestCompletedSplit: CardioSplitDto? = null
)

/**
 * Shared in-process controller connecting CardioTrackingService with CardioViewModel/CardioScreen.
 */
object CardioLiveTrackerController {

    private val _liveState = MutableStateFlow(CardioLiveState())
    val liveState: StateFlow<CardioLiveState> = _liveState.asStateFlow()

    @Volatile
    internal var activeAccumulator: CardioLiveSessionAccumulator? = null

    fun configureIdleOptions(
        sport: CardioSportType,
        autoPause: Boolean,
        voiceCues: Boolean
    ) {
        val current = _liveState.value
        if (current.status == LiveRecordingStatus.IDLE) {
            _liveState.value = current.copy(
                sportType = sport,
                autoPauseEnabled = autoPause,
                voiceCuesEnabled = voiceCues
            )
        } else {
            activeAccumulator?.autoPauseEnabled = autoPause
            _liveState.value = current.copy(
                autoPauseEnabled = autoPause,
                voiceCuesEnabled = voiceCues
            )
        }
    }

    fun updatePreviewLocation(lat: Double, lon: Double, accuracy: Float) {
        val current = _liveState.value
        if (current.status == LiveRecordingStatus.IDLE) {
            _liveState.value = current.copy(
                currentLat = lat,
                currentLon = lon,
                gpsAccuracyMeters = accuracy
            )
        }
    }

    internal fun publishState(next: CardioLiveState) {
        _liveState.value = next
    }

    fun buildFinishedActivityAndReset(athleteWeightKg: Double): CardioActivityEntity? {
        val acc = activeAccumulator ?: return null
        val endMs = System.currentTimeMillis()
        val startMs = acc.startTimeMillis.takeIf { it > 0L } ?: endMs
        val elapsedMs = acc.currentElapsedMs(endMs).coerceAtLeast(1_000L)
        val movingMs = acc.movingDurationMs.takeIf { it > 0L } ?: elapsedMs
        val distMeters = acc.distanceMeters
        val sport = acc.sportType
        val pts = acc.snapshotPoints()
        val splits = acc.snapshotSplits(includePartialFinal = true)

        activeAccumulator = null
        _liveState.value = CardioLiveState(
            sportType = sport,
            autoPauseEnabled = acc.autoPauseEnabled,
            voiceCuesEnabled = _liveState.value.voiceCuesEnabled
        )

        if (distMeters < 15.0 && movingMs < 15_000L && pts.size < 2) {
            return null
        }

        val kcal = CardioTrackEngine.estimateCaloriesKcal(
            sport = sport,
            movingDurationMs = movingMs,
            distanceMeters = distMeters,
            weightKg = athleteWeightKg
        )
        val steps = CardioTrackEngine.estimateStepsFromDistance(sport, distMeters)

        return CardioActivityEntity(
            id = "gps_${UUID.randomUUID()}",
            externalSyncId = "",
            title = CardioTrackEngine.defaultActivityTitle(sport, startMs),
            sportType = sport.name,
            sourceType = CardioSourceType.NEXUS_GPS.name,
            dateIso = CardioTrackEngine.epochToLocalDateIso(startMs),
            startTimeMillis = startMs,
            endTimeMillis = endMs,
            movingDurationMs = movingMs,
            elapsedDurationMs = elapsedMs,
            distanceMeters = distMeters,
            elevationGainMeters = acc.elevationGainMeters,
            elevationLossMeters = acc.elevationLossMeters,
            caloriesKcal = kcal,
            stepsCount = steps,
            avgHeartRateBpm = acc.avgHeartRateBpm(),
            maxHeartRateBpm = acc.maxHeartRateBpm,
            maxSpeedMps = acc.maxSpeedMps,
            trackPointsJson = CardioTrackEngine.encodePointsJson(pts),
            splitsJson = CardioTrackEngine.encodeSplitsJson(splits),
            notes = "",
            updatedAtMillis = endMs
        )
    }

    fun discardAndReset() {
        val prev = _liveState.value
        activeAccumulator = null
        _liveState.value = CardioLiveState(
            sportType = prev.sportType,
            autoPauseEnabled = prev.autoPauseEnabled,
            voiceCuesEnabled = prev.voiceCuesEnabled
        )
    }
}

class CardioTrackingService : Service() {

    companion object {
        const val ACTION_START = "dev.quintero.nexus.cardio.START"
        const val ACTION_PAUSE = "dev.quintero.nexus.cardio.PAUSE"
        const val ACTION_RESUME = "dev.quintero.nexus.cardio.RESUME"
        const val ACTION_STOP = "dev.quintero.nexus.cardio.STOP"

        const val EXTRA_SPORT = "extra_sport"
        const val EXTRA_AUTO_PAUSE = "extra_auto_pause"
        const val EXTRA_VOICE_CUES = "extra_voice_cues"

        private const val CHANNEL_ID = "nexus_cardio_live_channel"
        private const val NOTIFICATION_ID = 4201

        fun hasLocationPermission(context: Context): Boolean {
            val fine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val coarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            return fine || coarse
        }

        fun startRecording(
            context: Context,
            sportType: CardioSportType,
            autoPause: Boolean,
            voiceCues: Boolean
        ) {
            val intent = Intent(context, CardioTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SPORT, sportType.name)
                putExtra(EXTRA_AUTO_PAUSE, autoPause)
                putExtra(EXTRA_VOICE_CUES, voiceCues)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendCommand(context: Context, action: String) {
            val intent = Intent(context, CardioTrackingService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var locationManager: LocationManager? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var audioManager: AudioManager? = null
    private var activeDuckFocusRequest: AudioFocusRequest? = null
    private var duckReleaseJob: Job? = null

    private val gpsListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleIncomingLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        override fun onProviderEnabled(provider: String) = Unit
        override fun onProviderDisabled(provider: String) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
        initTextToSpeech()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val sport = CardioSportType.fromName(intent.getStringExtra(EXTRA_SPORT))
                val autoPause = intent.getBooleanExtra(EXTRA_AUTO_PAUSE, true)
                val voiceCues = intent.getBooleanExtra(EXTRA_VOICE_CUES, true)
                beginSession(sport, autoPause, voiceCues)
            }

            ACTION_PAUSE -> {
                CardioLiveTrackerController.activeAccumulator?.pauseManual(System.currentTimeMillis())
                syncAndNotify()
            }

            ACTION_RESUME -> {
                CardioLiveTrackerController.activeAccumulator?.resumeManual(System.currentTimeMillis())
                syncAndNotify()
            }

            ACTION_STOP -> {
                stopTrackingInternal()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterLocationUpdates()
        tickerJob?.cancel()
        duckReleaseJob?.cancel()
        abandonDuckAudioFocus()
        serviceScope.cancel()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        super.onDestroy()
    }

    private fun beginSession(
        sport: CardioSportType,
        autoPause: Boolean,
        voiceCues: Boolean
    ) {
        if (!hasLocationPermission(this)) {
            stopSelf()
            return
        }

        val now = System.currentTimeMillis()
        val existing = CardioLiveTrackerController.activeAccumulator
        val acc = existing ?: CardioLiveSessionAccumulator(
            sportType = sport,
            autoPauseEnabled = autoPause
        ).also {
            it.start(now)
            CardioLiveTrackerController.activeAccumulator = it
        }
        acc.sportType = sport
        acc.autoPauseEnabled = autoPause

        CardioLiveTrackerController.publishState(
            CardioLiveTrackerController.liveState.value.copy(
                status = LiveRecordingStatus.RECORDING,
                sportType = sport,
                autoPauseEnabled = autoPause,
                voiceCuesEnabled = voiceCues
            )
        )

        val initialNotification = buildLiveNotification(CardioLiveTrackerController.liveState.value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                initialNotification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            )
        } else {
            startForeground(NOTIFICATION_ID, initialNotification)
        }

        registerLocationUpdates()
        startTicker()
    }

    private fun registerLocationUpdates() {
        unregisterLocationUpdates()
        if (!hasLocationPermission(this)) return

        val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        locationManager = lm

        runCatching {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1_200L,
                    1.5f,
                    gpsListener,
                    Looper.getMainLooper()
                )
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                if (lm.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
                    lm.requestLocationUpdates(
                        LocationManager.FUSED_PROVIDER,
                        1_500L,
                        2.0f,
                        gpsListener,
                        Looper.getMainLooper()
                    )
                }
            }
        }

        // Seed immediate map coordinates from last known fix without polluting distance
        val seedFix = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
            ?: runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        if (seedFix != null) {
            val cur = CardioLiveTrackerController.liveState.value
            if (cur.currentLat == null) {
                CardioLiveTrackerController.publishState(
                    cur.copy(
                        currentLat = seedFix.latitude,
                        currentLon = seedFix.longitude,
                        gpsAccuracyMeters = if (seedFix.hasAccuracy()) seedFix.accuracy else null
                    )
                )
            }
        }
    }

    private fun unregisterLocationUpdates() {
        runCatching { locationManager?.removeUpdates(gpsListener) }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(1_000L)
                val acc = CardioLiveTrackerController.activeAccumulator ?: break
                acc.onTimerTick(System.currentTimeMillis())
                syncAndNotify()
            }
        }
    }

    private fun handleIncomingLocation(location: Location) {
        val acc = CardioLiveTrackerController.activeAccumulator ?: return
        val sample = RawGpsSample(
            lat = location.latitude,
            lon = location.longitude,
            altitudeMeters = if (location.hasAltitude()) location.altitude else null,
            accuracyMeters = if (location.hasAccuracy()) location.accuracy else 12f,
            timestampMillis = location.time.takeIf { it > 0L } ?: System.currentTimeMillis(),
            reportedSpeedMps = if (location.hasSpeed()) location.speed else null
        )
        val completedSplit = acc.onLocationSample(sample)
        syncAndNotify(
            latestLat = location.latitude,
            latestLon = location.longitude,
            latestAcc = if (location.hasAccuracy()) location.accuracy else null,
            newSplit = completedSplit
        )
        if (completedSplit != null) {
            announceSplitMilestone(completedSplit)
        }
    }

    private fun syncAndNotify(
        latestLat: Double? = null,
        latestLon: Double? = null,
        latestAcc: Float? = null,
        newSplit: CardioSplitDto? = null
    ) {
        val acc = CardioLiveTrackerController.activeAccumulator ?: return
        val now = System.currentTimeMillis()
        val prev = CardioLiveTrackerController.liveState.value
        val status = when {
            acc.isManuallyPaused -> LiveRecordingStatus.MANUAL_PAUSED
            acc.isAutoPaused -> LiveRecordingStatus.AUTO_PAUSED
            else -> LiveRecordingStatus.RECORDING
        }

        val updated = prev.copy(
            status = status,
            sportType = acc.sportType,
            autoPauseEnabled = acc.autoPauseEnabled,
            movingDurationMs = acc.movingDurationMs.let { mov ->
                if (status == LiveRecordingStatus.RECORDING && acc.distanceMeters < 10.0) {
                    acc.currentElapsedMs(now)
                } else {
                    mov
                }
            },
            elapsedDurationMs = acc.currentElapsedMs(now),
            distanceMeters = acc.distanceMeters,
            elevationGainMeters = acc.elevationGainMeters,
            elevationLossMeters = acc.elevationLossMeters,
            rollingSpeedMps = acc.currentRollingSpeedMps(),
            maxSpeedMps = acc.maxSpeedMps,
            currentLat = latestLat ?: prev.currentLat,
            currentLon = latestLon ?: prev.currentLon,
            gpsAccuracyMeters = latestAcc ?: acc.latestAccuracyMeters.takeIf { it > 0f } ?: prev.gpsAccuracyMeters,
            points = acc.snapshotPoints(),
            splits = acc.snapshotSplits(includePartialFinal = false),
            latestCompletedSplit = newSplit ?: prev.latestCompletedSplit
        )

        CardioLiveTrackerController.publishState(updated)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.notify(NOTIFICATION_ID, buildLiveNotification(updated))
    }

    private fun stopTrackingInternal() {
        unregisterLocationUpdates()
        tickerJob?.cancel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun announceSplitMilestone(split: CardioSplitDto) {
        triggerDoubleHapticPulse()
        if (!CardioLiveTrackerController.liveState.value.voiceCuesEnabled || !ttsReady) return

        val totalSec = (split.durationMs / 1000L).toInt()
        val min = totalSec / 60
        val sec = totalSec % 60
        val speech = "Kilómetro ${split.kmIndex}. Último kilómetro en $min minutos y $sec segundos."

        requestDuckAudioFocus()
        duckReleaseJob?.cancel()
        duckReleaseJob = serviceScope.launch {
            delay(7_000L)
            abandonDuckAudioFocus()
        }

        runCatching {
            tts?.speak(
                speech,
                TextToSpeech.QUEUE_FLUSH,
                dev.quintero.nexus.core.audio.JarvisVoiceEngine.createNormalizedSpeechParams(),
                "split_${split.kmIndex}"
            )
        }.onFailure {
            abandonDuckAudioFocus()
        }
    }

    private fun requestDuckAudioFocus() {
        runCatching {
            val am = audioManager
                ?: (getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.also { audioManager = it }
                ?: return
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
            }
        }
    }

    private fun abandonDuckAudioFocus() {
        runCatching {
            val req = activeDuckFocusRequest ?: return
            activeDuckFocusRequest = null
            audioManager?.abandonAudioFocusRequest(req)
        }
    }

    private fun triggerDoubleHapticPulse() {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 180, 100, 220), -1)
                )
            }
        }
    }

    private fun initTextToSpeech() {
        runCatching {
            audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            tts = TextToSpeech(applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val ttsInstance = tts ?: return@TextToSpeech
                    val res = ttsInstance.setLanguage(Locale.forLanguageTag("es-ES"))
                    dev.quintero.nexus.core.audio.JarvisVoiceEngine.configureJarvisTtsVoice(
                        tts = ttsInstance,
                        preferredVoiceName = dev.quintero.nexus.core.crypto.NexusAppSecurityManager
                            .getInstance(applicationContext)
                            .currentConfig
                            .preferredTtsVoiceName
                    )
                    ttsInstance.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) = Unit
                        override fun onDone(utteranceId: String?) {
                            duckReleaseJob?.cancel()
                            abandonDuckAudioFocus()
                        }
                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            duckReleaseJob?.cancel()
                            abandonDuckAudioFocus()
                        }
                        override fun onError(utteranceId: String?, errorCode: Int) {
                            duckReleaseJob?.cancel()
                            abandonDuckAudioFocus()
                        }
                    })
                    ttsReady = res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Grabación GPS Cardio",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra distancia, tiempo y ritmo en vivo al correr o caminar."
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildLiveNotification(state: CardioLiveState): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("nexus_open_module", "CARDIO")
        }
        val contentPending = PendingIntent.getActivity(
            this,
            401,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val statusLabel = when (state.status) {
            LiveRecordingStatus.MANUAL_PAUSED -> "En pausa"
            LiveRecordingStatus.AUTO_PAUSED -> "Auto-pausa"
            else -> state.sportType.labelEs
        }
        val distText = CardioTrackEngine.formatDistanceKm(state.distanceMeters)
        val timeText = CardioTrackEngine.formatChrono(state.movingDurationMs)
        val paceText = if (state.sportType.prefersSpeedKmh) {
            CardioTrackEngine.formatSpeedKmh(state.movingDurationMs, state.distanceMeters)
        } else {
            CardioTrackEngine.formatPaceMinPerKm(state.movingDurationMs, state.distanceMeters)
        }

        val toggleAction = if (state.status == LiveRecordingStatus.MANUAL_PAUSED) {
            val resumePending = PendingIntent.getService(
                this,
                402,
                Intent(this, CardioTrackingService::class.java).apply { action = ACTION_RESUME },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action(0, "Reanudar", resumePending)
        } else {
            val pausePending = PendingIntent.getService(
                this,
                403,
                Intent(this, CardioTrackingService::class.java).apply { action = ACTION_PAUSE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action(0, "Pausar", pausePending)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle("$statusLabel · $distText")
            .setContentText("Tiempo $timeText · Ritmo $paceText")
            .setContentIntent(contentPending)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(toggleAction)
            .build()
    }
}
