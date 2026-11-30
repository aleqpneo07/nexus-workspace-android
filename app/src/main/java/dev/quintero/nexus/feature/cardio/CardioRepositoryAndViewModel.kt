package dev.quintero.nexus.feature.cardio

import android.app.Application
import android.content.Context
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt

enum class CardioTab(val labelEs: String) {
    LIVE_WATCH("Grabar y Reloj"),
    ACTIVITIES("Actividades"),
    STATS("Récords y Volumen")
}

data class CardioStepDayPoint(
    val dateIso: String,
    val shortLabel: String,
    val steps: Int,
    val goalReached: Boolean
)

data class CardioActivityDisplayItem(
    val entity: CardioActivityEntity,
    val sport: CardioSportType,
    val source: CardioSourceType,
    val previewPoints: List<CardioTrackPointDto>,
    val paceOrSpeedLabel: String,
    val hasRouteMap: Boolean
)

data class CardioInspectedActivity(
    val entity: CardioActivityEntity,
    val sport: CardioSportType,
    val source: CardioSourceType,
    val points: List<CardioTrackPointDto>,
    val splits: List<CardioSplitDto>
)

data class CardioEditDraft(
    val id: String,
    val title: String,
    val sportType: CardioSportType,
    val notes: String
)

private data class CardioControlsState(
    val activeTab: CardioTab = CardioTab.LIVE_WATCH,
    val hcStatus: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val hasHealthPermissions: Boolean = false,
    val isSyncingHealth: Boolean = false,
    val preferXiaomiOnly: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val selectedSportFilter: CardioSportType? = null,
    val onlyWatchFilter: Boolean = false,
    val searchQuery: String = "",
    val inspectedActivityId: String? = null,
    val editingDraft: CardioEditDraft? = null,
    val showGoalDialog: Boolean = false,
    val showBackupDialog: Boolean = false,
    val showFinishConfirmDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

data class CardioUiState(
    val activeTab: CardioTab = CardioTab.LIVE_WATCH,
    val hcStatus: HealthConnectStatus = HealthConnectStatus.UNAVAILABLE,
    val hasHealthPermissions: Boolean = false,
    val isSyncingHealth: Boolean = false,
    val preferXiaomiOnly: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val todayIso: String = DateTimeHelper.todayIso(),
    val profile: CardioGoalProfileEntity = CardioGoalProfileEntity(),
    val liveState: CardioLiveState = CardioLiveState(),
    val todaySteps: CardioDailyStepsEntity = CardioDailyStepsEntity(dateIso = DateTimeHelper.todayIso()),
    val stepsGoalPercent: Int = 0,
    val last7DaysSteps: List<CardioStepDayPoint> = emptyList(),
    val allActivities: List<CardioActivityEntity> = emptyList(),
    val filteredActivities: List<CardioActivityDisplayItem> = emptyList(),
    val selectedSportFilter: CardioSportType? = null,
    val onlyWatchFilter: Boolean = false,
    val searchQuery: String = "",
    val weekDistanceMeters: Double = 0.0,
    val weekGoalPercent: Int = 0,
    val weekActivitiesCount: Int = 0,
    val weekMovingDurationMs: Long = 0L,
    val weekElevationGainMeters: Double = 0.0,
    val monthDistanceMeters: Double = 0.0,
    val personalRecords: CardioPersonalRecords = CardioPersonalRecords(),
    val inspectedActivity: CardioInspectedActivity? = null,
    val editingDraft: CardioEditDraft? = null,
    val showGoalDialog: Boolean = false,
    val showBackupDialog: Boolean = false,
    val showFinishConfirmDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

class CardioRepository(
    private val context: Context,
    private val dao: CardioDao
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val prefs = context.applicationContext.getSharedPreferences("nexus_cardio_prefs", Context.MODE_PRIVATE)

    private val backupAdapter = moshi.adapter(CardioBackupPayloadDto::class.java).indent("  ")

    fun getPreferXiaomiOnly(): Boolean = prefs.getBoolean("prefer_xiaomi_only", true)

    fun setPreferXiaomiOnly(enabled: Boolean) {
        prefs.edit().putBoolean("prefer_xiaomi_only", enabled).apply()
    }

    val profileFlow: Flow<CardioGoalProfileEntity?> = dao.observeProfile()
    val dailyStepsFlow: Flow<List<CardioDailyStepsEntity>> = dao.observeAllDailySteps()
    val activitiesFlow: Flow<List<CardioActivityEntity>> = dao.observeAllActivities()

    suspend fun getProfileOrDefault(fallbackWeightKg: Double = 75.0): CardioGoalProfileEntity =
        withContext(Dispatchers.IO) {
            dao.getProfileOnce() ?: CardioGoalProfileEntity(
                athleteWeightKg = fallbackWeightKg.coerceIn(35.0, 220.0)
            ).also { dao.upsertProfile(it) }
        }

    suspend fun saveProfile(profile: CardioGoalProfileEntity) = withContext(Dispatchers.IO) {
        dao.upsertProfile(profile.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun saveActivity(activity: CardioActivityEntity) = withContext(Dispatchers.IO) {
        dao.upsertActivity(activity)
    }

    suspend fun updateActivityMeta(
        id: String,
        title: String,
        sport: CardioSportType,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val existing = dao.getAllActivitiesOnce().firstOrNull { it.id == id } ?: return@withContext
        dao.upsertActivity(
            existing.copy(
                title = title.trim().ifBlank { existing.title },
                sportType = sport.name,
                notes = notes.trim(),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteActivity(id: String) = withContext(Dispatchers.IO) {
        dao.deleteActivityById(id)
    }

    /**
     * Syncs steps, heart rate, active kcal, and workouts from Xiaomi Watch 2 / Mi Fitness via Health Connect.
     */
    suspend fun syncFromHealthConnect(
        daysBack: Int = 10,
        preferXiaomiOnly: Boolean = getPreferXiaomiOnly()
    ): Result<HealthConnectSyncReport> =
        withContext(Dispatchers.IO) {
            val profile = getProfileOrDefault()
            val reportRes = HealthConnectBridge.syncRecentData(
                context = context,
                daysBack = daysBack,
                athleteWeightKg = profile.athleteWeightKg,
                preferXiaomiOnly = preferXiaomiOnly
            )
            reportRes.onSuccess { report ->
                if (report.dailySteps.isNotEmpty()) {
                    dao.upsertDailyStepsAll(report.dailySteps)
                }
                for (workout in report.importedWorkouts) {
                    val existing = if (workout.externalSyncId.isNotBlank()) {
                        dao.getActivityByExternalSyncId(workout.externalSyncId)
                    } else null
                    if (existing == null) {
                        dao.upsertActivity(workout)
                    } else {
                        // Preserve user's custom title/notes while refreshing route/HR metrics if newly synced
                        dao.upsertActivity(
                            workout.copy(
                                id = existing.id,
                                title = existing.title,
                                notes = existing.notes.ifBlank { workout.notes },
                                trackPointsJson = if (existing.trackPointsJson != "[]") existing.trackPointsJson else workout.trackPointsJson,
                                splitsJson = if (existing.splitsJson != "[]") existing.splitsJson else workout.splitsJson
                            )
                        )
                    }
                }
            }
            reportRes
        }

    suspend fun importGpxXml(rawXml: String): Result<CardioActivityEntity> = withContext(Dispatchers.IO) {
        val profile = getProfileOrDefault()
        CardioTrackEngine.parseGpxXml(rawXml).map { parsed ->
            val kcal = CardioTrackEngine.estimateCaloriesKcal(
                sport = parsed.sportType,
                movingDurationMs = parsed.movingDurationMs,
                distanceMeters = parsed.distanceMeters,
                weightKg = profile.athleteWeightKg
            )
            val steps = CardioTrackEngine.estimateStepsFromDistance(parsed.sportType, parsed.distanceMeters)
            val entity = CardioActivityEntity(
                id = "gpx_${UUID.randomUUID()}",
                externalSyncId = "",
                title = parsed.title,
                sportType = parsed.sportType.name,
                sourceType = CardioSourceType.GPX_IMPORT.name,
                dateIso = CardioTrackEngine.epochToLocalDateIso(parsed.startTimeMillis),
                startTimeMillis = parsed.startTimeMillis,
                endTimeMillis = parsed.endTimeMillis,
                movingDurationMs = parsed.movingDurationMs,
                elapsedDurationMs = parsed.elapsedDurationMs,
                distanceMeters = parsed.distanceMeters,
                elevationGainMeters = parsed.elevationGainMeters,
                elevationLossMeters = parsed.elevationLossMeters,
                caloriesKcal = kcal,
                stepsCount = steps,
                avgHeartRateBpm = parsed.avgHeartRateBpm,
                maxHeartRateBpm = parsed.maxHeartRateBpm,
                maxSpeedMps = parsed.maxSpeedMps,
                trackPointsJson = CardioTrackEngine.encodePointsJson(parsed.points),
                splitsJson = CardioTrackEngine.encodeSplitsJson(parsed.splits),
                notes = "Importado desde archivo GPX",
                updatedAtMillis = System.currentTimeMillis()
            )
            dao.upsertActivity(entity)
            entity
        }
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        val profile = getProfileOrDefault().toDto()
        val steps = dao.getAllDailyStepsOnce().map { it.toDto() }
        val activities = dao.getAllActivitiesOnce().map { it.toDto() }
        backupAdapter.toJson(
            CardioBackupPayloadDto(
                version = 1,
                exportedAt = DateTimeHelper.todayIso(),
                profile = profile,
                dailySteps = steps,
                activities = activities
            )
        )
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = backupAdapter.fromJson(rawJson)
                ?: error("Archivo JSON de Cardio no válido.")
            val profile = parsed.profile?.toEntity()
            val steps = parsed.dailySteps.map { it.toEntity() }
            val acts = parsed.activities.map { it.toEntity() }
            dao.replaceAllFromBackup(profile = profile, dailySteps = steps, activities = acts)
            acts.size
        }
    }
}

class CardioViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val db = NexusDatabase.getInstance(appContext)
    private val repo = CardioRepository(appContext, db.cardioDao())

    private val controlsFlow = MutableStateFlow(
        CardioControlsState(
            hcStatus = HealthConnectBridge.checkStatus(appContext),
            preferXiaomiOnly = repo.getPreferXiaomiOnly(),
            hasLocationPermission = CardioTrackingService.hasLocationPermission(appContext)
        )
    )

    private val dbBundleFlow = combine(
        repo.profileFlow,
        repo.dailyStepsFlow,
        repo.activitiesFlow
    ) { profile, steps, activities ->
        Triple(profile ?: CardioGoalProfileEntity(), steps, activities)
    }

    val uiState: StateFlow<CardioUiState> = combine(
        controlsFlow,
        dbBundleFlow,
        CardioLiveTrackerController.liveState
    ) { ctrl, (profile, stepsList, activitiesList), live ->
        buildUiState(ctrl, profile, stepsList, activitiesList, live)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CardioUiState(
            hcStatus = controlsFlow.value.hcStatus,
            hasLocationPermission = controlsFlow.value.hasLocationPermission
        )
    )

    init {
        viewModelScope.launch {
            val nutWeight = runCatching {
                db.nutritionDao().getProfile()?.weightKg?.toDouble()
            }.getOrNull() ?: 75.0
            val prof = repo.getProfileOrDefault(fallbackWeightKg = nutWeight)
            CardioLiveTrackerController.configureIdleOptions(
                sport = CardioSportType.RUNNING,
                autoPause = prof.autoPauseEnabled,
                voiceCues = prof.voiceCuesEnabled
            )
            seedPreviewLocationIfPermitted()
            refreshPermissionsAndHealthSync(silent = true)
        }
    }

    fun onAppForeground() {
        refreshPermissionsAndHealthSync(silent = true)
    }

    fun refreshPermissionsAndHealthSync(silent: Boolean = false) {
        val locGranted = CardioTrackingService.hasLocationPermission(appContext)
        val hcStat = HealthConnectBridge.checkStatus(appContext)
        controlsFlow.update {
            it.copy(
                hasLocationPermission = locGranted,
                hcStatus = hcStat
            )
        }
        if (locGranted) {
            seedPreviewLocationIfPermitted()
        }

        viewModelScope.launch {
            val hcPerm = HealthConnectBridge.hasCorePermissions(appContext)
            controlsFlow.update { it.copy(hasHealthPermissions = hcPerm) }
            if (hcPerm) {
                controlsFlow.update { it.copy(isSyncingHealth = true) }
                val res = repo.syncFromHealthConnect(
                    daysBack = 10,
                    preferXiaomiOnly = controlsFlow.value.preferXiaomiOnly
                )
                controlsFlow.update { it.copy(isSyncingHealth = false) }
                if (!silent) {
                    res.onSuccess { report ->
                        showToast("Sincronizado (${report.detectedSourceLabel})")
                    }.onFailure { err ->
                        showToast(err.message ?: "Error al sincronizar reloj", positive = false)
                    }
                }
            } else if (!silent) {
                showToast("Concede permisos de Health Connect primero", positive = false)
            }
        }
    }

    fun togglePreferXiaomiOnly() {
        val next = !controlsFlow.value.preferXiaomiOnly
        repo.setPreferXiaomiOnly(next)
        controlsFlow.update { it.copy(preferXiaomiOnly = next) }
        refreshPermissionsAndHealthSync(silent = false)
    }

    fun onHealthPermissionsResult(grantedSet: Set<String>) {
        val anyGranted = grantedSet.intersect(HealthConnectBridge.requiredPermissions).isNotEmpty()
        controlsFlow.update { it.copy(hasHealthPermissions = anyGranted) }
        if (anyGranted) {
            refreshPermissionsAndHealthSync(silent = false)
        } else {
            showToast("Permisos de Health Connect no concedidos", positive = false)
        }
    }

    fun onLocationPermissionResult(granted: Boolean) {
        controlsFlow.update { it.copy(hasLocationPermission = granted) }
        if (granted) {
            seedPreviewLocationIfPermitted()
            showToast("GPS listo para grabar tu ruta")
        } else {
            showToast("Permiso de ubicación necesario para trazar la ruta", positive = false)
        }
    }

    fun selectTab(tab: CardioTab) {
        controlsFlow.update { it.copy(activeTab = tab) }
    }

    fun selectLiveSport(sport: CardioSportType) {
        val live = CardioLiveTrackerController.liveState.value
        CardioLiveTrackerController.configureIdleOptions(
            sport = sport,
            autoPause = live.autoPauseEnabled,
            voiceCues = live.voiceCuesEnabled
        )
    }

    fun toggleAutoPause() {
        val live = CardioLiveTrackerController.liveState.value
        val next = !live.autoPauseEnabled
        CardioLiveTrackerController.configureIdleOptions(
            sport = live.sportType,
            autoPause = next,
            voiceCues = live.voiceCuesEnabled
        )
        viewModelScope.launch {
            val prof = repo.getProfileOrDefault()
            repo.saveProfile(prof.copy(autoPauseEnabled = next))
        }
    }

    fun toggleVoiceCues() {
        val live = CardioLiveTrackerController.liveState.value
        val next = !live.voiceCuesEnabled
        CardioLiveTrackerController.configureIdleOptions(
            sport = live.sportType,
            autoPause = live.autoPauseEnabled,
            voiceCues = next
        )
        viewModelScope.launch {
            val prof = repo.getProfileOrDefault()
            repo.saveProfile(prof.copy(voiceCuesEnabled = next))
        }
    }

    fun startLiveRecording() {
        if (!CardioTrackingService.hasLocationPermission(appContext)) {
            showToast("Activa el permiso de ubicación GPS primero", positive = false)
            return
        }
        val live = CardioLiveTrackerController.liveState.value
        CardioTrackingService.startRecording(
            context = appContext,
            sportType = live.sportType,
            autoPause = live.autoPauseEnabled,
            voiceCues = live.voiceCuesEnabled
        )
    }

    fun pauseLiveRecording() {
        CardioTrackingService.sendCommand(appContext, CardioTrackingService.ACTION_PAUSE)
    }

    fun resumeLiveRecording() {
        CardioTrackingService.sendCommand(appContext, CardioTrackingService.ACTION_RESUME)
    }

    fun requestFinishLiveRecording() {
        controlsFlow.update { it.copy(showFinishConfirmDialog = true) }
    }

    fun dismissFinishConfirmDialog() {
        controlsFlow.update { it.copy(showFinishConfirmDialog = false) }
    }

    fun confirmSaveLiveRecording() {
        controlsFlow.update { it.copy(showFinishConfirmDialog = false) }
        viewModelScope.launch {
            val prof = repo.getProfileOrDefault()
            val finished = CardioLiveTrackerController.buildFinishedActivityAndReset(prof.athleteWeightKg)
            CardioTrackingService.sendCommand(appContext, CardioTrackingService.ACTION_STOP)
            if (finished != null) {
                repo.saveActivity(finished)
                controlsFlow.update {
                    it.copy(
                        activeTab = CardioTab.ACTIVITIES,
                        inspectedActivityId = finished.id
                    )
                }
                showToast("Actividad guardada · ${CardioTrackEngine.formatDistanceKm(finished.distanceMeters)}")
            } else {
                showToast("Sesión demasiado corta (< 15 m), descartada", positive = false)
            }
        }
    }

    fun discardLiveRecording() {
        controlsFlow.update { it.copy(showFinishConfirmDialog = false) }
        CardioLiveTrackerController.discardAndReset()
        CardioTrackingService.sendCommand(appContext, CardioTrackingService.ACTION_STOP)
        showToast("Grabación descartada")
    }

    fun selectSportFilter(sport: CardioSportType?) {
        controlsFlow.update {
            it.copy(selectedSportFilter = if (it.selectedSportFilter == sport) null else sport)
        }
    }

    fun toggleOnlyWatchFilter() {
        controlsFlow.update { it.copy(onlyWatchFilter = !it.onlyWatchFilter) }
    }

    fun updateSearchQuery(query: String) {
        controlsFlow.update { it.copy(searchQuery = query) }
    }

    fun inspectActivity(id: String) {
        controlsFlow.update { it.copy(inspectedActivityId = id) }
    }

    fun dismissInspectedActivity() {
        controlsFlow.update { it.copy(inspectedActivityId = null) }
    }

    fun openEditActivity(entity: CardioActivityEntity) {
        controlsFlow.update {
            it.copy(
                editingDraft = CardioEditDraft(
                    id = entity.id,
                    title = entity.title,
                    sportType = CardioSportType.fromName(entity.sportType),
                    notes = entity.notes
                )
            )
        }
    }

    fun dismissEditActivity() {
        controlsFlow.update { it.copy(editingDraft = null) }
    }

    fun saveEditedActivity(id: String, title: String, sport: CardioSportType, notes: String) {
        viewModelScope.launch {
            repo.updateActivityMeta(id, title, sport, notes)
            controlsFlow.update { it.copy(editingDraft = null) }
            showToast("Actividad actualizada")
        }
    }

    fun deleteActivity(id: String) {
        viewModelScope.launch {
            repo.deleteActivity(id)
            controlsFlow.update {
                it.copy(inspectedActivityId = if (it.inspectedActivityId == id) null else it.inspectedActivityId)
            }
            showToast("Actividad eliminada")
        }
    }

    fun importGpxContent(rawXml: String) {
        viewModelScope.launch {
            repo.importGpxXml(rawXml)
                .onSuccess { entity ->
                    controlsFlow.update {
                        it.copy(
                            activeTab = CardioTab.ACTIVITIES,
                            inspectedActivityId = entity.id
                        )
                    }
                    showToast("Ruta GPX importada (${CardioTrackEngine.formatDistanceKm(entity.distanceMeters)})")
                }
                .onFailure { err ->
                    showToast(err.message ?: "No se pudo leer el GPX", positive = false)
                }
        }
    }

    fun openGoalDialog() {
        controlsFlow.update { it.copy(showGoalDialog = true) }
    }

    fun dismissGoalDialog() {
        controlsFlow.update { it.copy(showGoalDialog = false) }
    }

    fun saveGoals(dailyStepsGoal: Int, weeklyDistanceGoalKm: Double, weightKg: Double) {
        viewModelScope.launch {
            val current = repo.getProfileOrDefault()
            repo.saveProfile(
                current.copy(
                    dailyStepsGoal = dailyStepsGoal.coerceIn(2_000, 50_000),
                    weeklyDistanceGoalKm = weeklyDistanceGoalKm.coerceIn(2.0, 300.0),
                    athleteWeightKg = weightKg.coerceIn(35.0, 220.0)
                )
            )
            controlsFlow.update { it.copy(showGoalDialog = false) }
            showToast("Objetivos de Cardio actualizados")
        }
    }

    fun openBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = true) }
    }

    fun dismissBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = false) }
    }

    suspend fun exportBackupJsonAsync(): String = repo.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repo.importBackupJson(rawJson)
                .onSuccess { count ->
                    controlsFlow.update { it.copy(showBackupDialog = false) }
                    showToast("Backup restaurado ($count actividades)")
                }
                .onFailure { err ->
                    showToast(err.message ?: "Error al restaurar JSON", positive = false)
                }
        }
    }

    fun showToast(message: String, positive: Boolean = true) {
        controlsFlow.update { it.copy(toastMessage = message, toastPositive = positive) }
    }

    fun clearToast() {
        controlsFlow.update { it.copy(toastMessage = null) }
    }

    private fun seedPreviewLocationIfPermitted() {
        if (!CardioTrackingService.hasLocationPermission(appContext)) return
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return
        val fix = runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull()
            ?: runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        if (fix != null) {
            CardioLiveTrackerController.updatePreviewLocation(
                lat = fix.latitude,
                lon = fix.longitude,
                accuracy = if (fix.hasAccuracy()) fix.accuracy else 15f
            )
        }
    }

    private fun buildUiState(
        ctrl: CardioControlsState,
        profile: CardioGoalProfileEntity,
        stepsList: List<CardioDailyStepsEntity>,
        activities: List<CardioActivityEntity>,
        live: CardioLiveState
    ): CardioUiState {
        val todayIso = DateTimeHelper.todayIso()
        val stepsMap = stepsList.associateBy { it.dateIso }

        // Combine Health Connect steps with any local GPS steps recorded today if HC hasn't synced yet
        val hcToday = stepsMap[todayIso]
        val localTodayGpsSteps = activities
            .filter { it.dateIso == todayIso && it.sourceType == CardioSourceType.NEXUS_GPS.name }
            .sumOf { it.stepsCount }
        val localTodayGpsDist = activities
            .filter { it.dateIso == todayIso && it.sourceType == CardioSourceType.NEXUS_GPS.name }
            .sumOf { it.distanceMeters }
        val localTodayGpsKcal = activities
            .filter { it.dateIso == todayIso && it.sourceType == CardioSourceType.NEXUS_GPS.name }
            .sumOf { it.caloriesKcal }

        val mergedTodaySteps = if (hcToday != null && hcToday.stepsCount >= localTodayGpsSteps) {
            hcToday
        } else {
            CardioDailyStepsEntity(
                dateIso = todayIso,
                stepsCount = maxOf(hcToday?.stepsCount ?: 0, localTodayGpsSteps),
                distanceMeters = maxOf(hcToday?.distanceMeters ?: 0.0, localTodayGpsDist),
                activeKcal = maxOf(hcToday?.activeKcal ?: 0, localTodayGpsKcal),
                avgHeartRateBpm = hcToday?.avgHeartRateBpm ?: 0,
                maxHeartRateBpm = hcToday?.maxHeartRateBpm ?: 0,
                latestHeartRateBpm = hcToday?.latestHeartRateBpm ?: 0,
                sourceLabel = hcToday?.sourceLabel?.ifBlank { "GPS Local" } ?: "GPS Local"
            )
        }

        val stepsGoal = profile.dailyStepsGoal.coerceAtLeast(1_000)
        val stepsGoalPct = ((mergedTodaySteps.stepsCount.toDouble() / stepsGoal.toDouble()) * 100.0).roundToInt()

        val last7DaysSteps = (6 downTo 0).map { offset ->
            val iso = DateTimeHelper.addDaysToIso(todayIso, -offset)
            val st = if (iso == todayIso) mergedTodaySteps.stepsCount else (stepsMap[iso]?.stepsCount ?: 0)
            CardioStepDayPoint(
                dateIso = iso,
                shortLabel = if (offset == 0) "Hoy" else shortDayNameEs(iso),
                steps = st,
                goalReached = st >= stepsGoal
            )
        }

        val query = ctrl.searchQuery.trim().lowercase()
        val filtered = activities
            .filter { act ->
                val sport = CardioSportType.fromName(act.sportType)
                val sportOk = ctrl.selectedSportFilter == null || sport == ctrl.selectedSportFilter
                val watchOk = !ctrl.onlyWatchFilter || act.sourceType == CardioSourceType.HEALTH_CONNECT.name
                val queryOk = query.isEmpty() ||
                    act.title.lowercase().contains(query) ||
                    act.notes.lowercase().contains(query) ||
                    sport.labelEs.lowercase().contains(query)
                sportOk && watchOk && queryOk
            }
            .map { act ->
                val sport = CardioSportType.fromName(act.sportType)
                val source = CardioSourceType.fromName(act.sourceType)
                val pts = CardioTrackEngine.decodePointsJson(act.trackPointsJson)
                val preview = if (pts.size > 80) {
                    val step = (pts.size / 60).coerceAtLeast(1)
                    pts.filterIndexed { idx, _ -> idx % step == 0 || idx == pts.lastIndex }
                } else pts
                val paceOrSpeed = if (sport.prefersSpeedKmh) {
                    CardioTrackEngine.formatSpeedKmh(act.movingDurationMs, act.distanceMeters)
                } else {
                    CardioTrackEngine.formatPaceMinPerKm(act.movingDurationMs, act.distanceMeters)
                }
                CardioActivityDisplayItem(
                    entity = act,
                    sport = sport,
                    source = source,
                    previewPoints = preview,
                    paceOrSpeedLabel = paceOrSpeed,
                    hasRouteMap = pts.size >= 2
                )
            }

        val mondayIso = CardioTrackEngine.currentWeekMondayIso(todayIso)
        val weekActs = activities.filter { it.dateIso >= mondayIso && it.dateIso <= todayIso }
        val weekDistMeters = weekActs.sumOf { it.distanceMeters }
        val weekGoalMeters = (profile.weeklyDistanceGoalKm.coerceAtLeast(1.0) * 1000.0)
        val weekGoalPct = ((weekDistMeters / weekGoalMeters) * 100.0).roundToInt()

        val monthPrefix = todayIso.substring(0, 7)
        val monthDistMeters = activities
            .filter { it.dateIso.startsWith(monthPrefix) }
            .sumOf { it.distanceMeters }

        val inspected = ctrl.inspectedActivityId?.let { targetId ->
            activities.firstOrNull { it.id == targetId }?.let { act ->
                CardioInspectedActivity(
                    entity = act,
                    sport = CardioSportType.fromName(act.sportType),
                    source = CardioSourceType.fromName(act.sourceType),
                    points = CardioTrackEngine.decodePointsJson(act.trackPointsJson),
                    splits = CardioTrackEngine.decodeSplitsJson(act.splitsJson)
                )
            }
        }

        val prs = CardioTrackEngine.computePersonalRecords(activities, stepsList + mergedTodaySteps)

        return CardioUiState(
            activeTab = ctrl.activeTab,
            hcStatus = ctrl.hcStatus,
            hasHealthPermissions = ctrl.hasHealthPermissions,
            isSyncingHealth = ctrl.isSyncingHealth,
            preferXiaomiOnly = ctrl.preferXiaomiOnly,
            hasLocationPermission = ctrl.hasLocationPermission,
            todayIso = todayIso,
            profile = profile,
            liveState = live,
            todaySteps = mergedTodaySteps,
            stepsGoalPercent = stepsGoalPct,
            last7DaysSteps = last7DaysSteps,
            allActivities = activities,
            filteredActivities = filtered,
            selectedSportFilter = ctrl.selectedSportFilter,
            onlyWatchFilter = ctrl.onlyWatchFilter,
            searchQuery = ctrl.searchQuery,
            weekDistanceMeters = weekDistMeters,
            weekGoalPercent = weekGoalPct,
            weekActivitiesCount = weekActs.size,
            weekMovingDurationMs = weekActs.sumOf { it.movingDurationMs },
            weekElevationGainMeters = weekActs.sumOf { it.elevationGainMeters },
            monthDistanceMeters = monthDistMeters,
            personalRecords = prs,
            inspectedActivity = inspected,
            editingDraft = ctrl.editingDraft,
            showGoalDialog = ctrl.showGoalDialog,
            showBackupDialog = ctrl.showBackupDialog,
            showFinishConfirmDialog = ctrl.showFinishConfirmDialog,
            toastMessage = ctrl.toastMessage,
            toastPositive = ctrl.toastPositive
        )
    }

    private fun shortDayNameEs(dateIso: String): String {
        val d = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return ""
        return when (d.dayOfWeek.value) {
            1 -> "Lun"
            2 -> "Mar"
            3 -> "Mié"
            4 -> "Jue"
            5 -> "Vie"
            6 -> "Sáb"
            7 -> "Dom"
            else -> ""
        }
    }
}
