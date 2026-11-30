package dev.quintero.nexus.feature.cardio

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseRouteResult
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.metadata.DataOrigin
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class HealthConnectStatus {
    AVAILABLE,
    UPDATE_REQUIRED,
    UNAVAILABLE
}

data class HealthConnectSyncReport(
    val dailySteps: List<CardioDailyStepsEntity>,
    val importedWorkouts: List<CardioActivityEntity>,
    val detectedSourceLabel: String,
    val filteredToXiaomiOnly: Boolean,
    val allOriginsCount: Int
)

object HealthConnectBridge {

    const val PROVIDER_PACKAGE = "com.google.android.apps.healthdata"

    private val permSteps = HealthPermission.getReadPermission(StepsRecord::class)
    private val permDistance = HealthPermission.getReadPermission(DistanceRecord::class)
    private val permActiveCal = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
    private val permTotalCal = HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class)
    private val permHeartRate = HealthPermission.getReadPermission(HeartRateRecord::class)
    private val permRestingHeartRate = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
    private val permExercise = HealthPermission.getReadPermission(ExerciseSessionRecord::class)

    val requiredPermissions: Set<String> = setOf(
        permSteps,
        permDistance,
        permActiveCal,
        permTotalCal,
        permHeartRate,
        permRestingHeartRate,
        permExercise
    )

    fun createPermissionsContract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract()

    fun checkStatus(context: Context): HealthConnectStatus {
        val status = runCatching {
            HealthConnectClient.getSdkStatus(context, PROVIDER_PACKAGE)
        }.getOrDefault(HealthConnectClient.SDK_UNAVAILABLE)

        return when (status) {
            HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.AVAILABLE
            HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.UPDATE_REQUIRED
            else -> HealthConnectStatus.UNAVAILABLE
        }
    }

    suspend fun getGrantedPermissions(context: Context): Set<String> {
        if (checkStatus(context) != HealthConnectStatus.AVAILABLE) return emptySet()
        return runCatching {
            HealthConnectClient.getOrCreate(context)
                .permissionController
                .getGrantedPermissions()
        }.getOrDefault(emptySet())
    }

    suspend fun hasCorePermissions(context: Context): Boolean {
        val granted = getGrantedPermissions(context)
        return permSteps in granted || permExercise in granted
    }

    suspend fun hasAllPermissions(context: Context): Boolean {
        val granted = getGrantedPermissions(context)
        return granted.containsAll(requiredPermissions)
    }

    fun openHealthConnectSettingsOrStore(context: Context) {
        val status = checkStatus(context)
        if (status == HealthConnectStatus.UPDATE_REQUIRED) {
            val marketIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("market://details?id=$PROVIDER_PACKAGE&url=healthconnect%3A%2F%2Fonboarding")
            ).apply {
                setPackage("com.android.vending")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(marketIntent) }.isSuccess) return
        }

        val hcSettingsIntent = Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(hcSettingsIntent) }.isFailure) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$PROVIDER_PACKAGE")
            ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun openMiFitnessIfInstalled(context: Context): Boolean {
        val pm = context.packageManager
        val candidates = listOf("com.mi.health", "com.xiaomi.wearable", "com.xiaomi.hm.health")
        for (pkg in candidates) {
            val launch = pm.getLaunchIntentForPackage(pkg)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launch != null && runCatching { context.startActivity(launch) }.isSuccess) {
                return true
            }
        }
        return false
    }

    /**
     * Reads daily steps, distance, active kcal, heart rate, and Xiaomi Watch 2 ExerciseSessions
     * from Android Health Connect.
     *
     * When [preferXiaomiOnly] is true and Xiaomi/Mi Fitness data origins are detected in Health Connect,
     * aggregation is filtered strictly to Xiaomi/Mi Fitness origins via `dataOriginFilter` so step counts
     * match Mi Fitness 1:1 instead of double-counting phone sensors / Google Fit.
     */
    suspend fun syncRecentData(
        context: Context,
        daysBack: Int = 7,
        athleteWeightKg: Double = 75.0,
        preferXiaomiOnly: Boolean = true
    ): Result<HealthConnectSyncReport> = runCatching {
        if (checkStatus(context) != HealthConnectStatus.AVAILABLE) {
            error("Health Connect no está disponible en este dispositivo.")
        }

        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (granted.intersect(requiredPermissions).isEmpty()) {
            error("Concede permisos de Health Connect para leer pasos y entrenos del reloj.")
        }

        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val nowInstant = Instant.now()
        val nowMillis = nowInstant.toEpochMilli()

        val canReadSteps = permSteps in granted
        val canReadDist = permDistance in granted
        val canReadActiveCal = permActiveCal in granted
        val canReadTotalCal = permTotalCal in granted
        val canReadHr = permHeartRate in granted
        val canReadRestingHr = permRestingHeartRate in granted
        val canReadExercise = permExercise in granted

        // 1. Discover which apps have written Steps / Activity data over the last 7 days
        val discoveredOrigins = linkedSetOf<DataOrigin>()
        if (canReadSteps) {
            val probeStart = today.minusDays(daysBack.toLong()).atStartOfDay(zone).toInstant()
            val probeAgg = runCatching {
                client.aggregate(
                    AggregateRequest(
                        metrics = setOf(StepsRecord.COUNT_TOTAL),
                        timeRangeFilter = TimeRangeFilter.between(probeStart, nowInstant)
                    )
                )
            }.getOrNull()
            probeAgg?.dataOrigins?.let { discoveredOrigins.addAll(it) }
        }

        val xiaomiOrigins = discoveredOrigins.filter { isXiaomiOrWearOrigin(it.packageName) }.toSet()
        val useStrictXiaomiFilter = preferXiaomiOnly && xiaomiOrigins.isNotEmpty()
        val activeOriginFilter: Set<DataOrigin> = if (useStrictXiaomiFilter) xiaomiOrigins else emptySet()

        val originPackages = linkedSetOf<String>()
        discoveredOrigins.forEach { originPackages.add(it.packageName) }

        val dailyList = ArrayList<CardioDailyStepsEntity>(daysBack)

        for (offset in 0 until daysBack.coerceIn(1, 30)) {
            val date = today.minusDays(offset.toLong())
            val startOfDay = date.atStartOfDay(zone).toInstant()
            val endOfDay = if (offset == 0) {
                nowInstant
            } else {
                date.plusDays(1).atStartOfDay(zone).toInstant()
            }
            if (!endOfDay.isAfter(startOfDay)) continue

            val metricsToAggregate = buildSet {
                if (canReadSteps) add(StepsRecord.COUNT_TOTAL)
                if (canReadDist) add(DistanceRecord.DISTANCE_TOTAL)
                if (canReadActiveCal) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
                if (canReadTotalCal) add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
                if (canReadHr) {
                    add(HeartRateRecord.BPM_AVG)
                    add(HeartRateRecord.BPM_MAX)
                }
            }

            // Primary aggregation (filtered to Mi Fitness if preferred & available)
            val agg = if (metricsToAggregate.isNotEmpty()) {
                runCatching {
                    client.aggregate(
                        AggregateRequest(
                            metrics = metricsToAggregate,
                            timeRangeFilter = TimeRangeFilter.between(startOfDay, endOfDay),
                            dataOriginFilter = activeOriginFilter
                        )
                    )
                }.getOrNull()
            } else null

            agg?.dataOrigins?.forEach { originPackages.add(it.packageName) }

            // If Xiaomi filter returned 0 steps on an older day where only non-Xiaomi data existed, fallback only when !preferXiaomiOnly
            val steps = (agg?.get(StepsRecord.COUNT_TOTAL) ?: 0L).toInt().coerceAtLeast(0)
            val distMeters = agg?.get(DistanceRecord.DISTANCE_TOTAL)?.inMeters
                ?: if (steps > 0) steps * 0.65 else 0.0

            val activeKcalFromHc = agg?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories?.roundToInt()
            val activeKcal = activeKcalFromHc
                ?: if (steps > 0) (steps * 0.045).roundToInt() else 0

            var avgHr = (agg?.get(HeartRateRecord.BPM_AVG) ?: 0L).toInt()
            var maxHr = (agg?.get(HeartRateRecord.BPM_MAX) ?: 0L).toInt()
            var latestHr = 0

            if (offset == 0) {
                // Read HeartRateRecord over the last 24h (handles Mi Fitness delayed/UTC batching cleanly)
                if (canReadHr) {
                    val hrWindowStart = nowInstant.minusSeconds(24 * 3600L)
                    val hrRecords = runCatching {
                        client.readRecords(
                            ReadRecordsRequest(
                                recordType = HeartRateRecord::class,
                                timeRangeFilter = TimeRangeFilter.between(hrWindowStart, nowInstant),
                                dataOriginFilter = activeOriginFilter
                            )
                        ).records
                    }.getOrDefault(emptyList()).ifEmpty {
                        // Fallback without origin filter in case Mi Fitness writes HR under a secondary companion package
                        if (activeOriginFilter.isNotEmpty()) {
                            runCatching {
                                client.readRecords(
                                    ReadRecordsRequest(
                                        recordType = HeartRateRecord::class,
                                        timeRangeFilter = TimeRangeFilter.between(hrWindowStart, nowInstant)
                                    )
                                ).records
                            }.getOrDefault(emptyList())
                        } else emptyList()
                    }

                    hrRecords.forEach { originPackages.add(it.metadata.dataOrigin.packageName) }
                    val allSamples = hrRecords.flatMap { it.samples }
                    val latestSample = allSamples.maxByOrNull { it.time }
                    if (latestSample != null) {
                        latestHr = latestSample.beatsPerMinute.toInt()
                    }
                    if (avgHr == 0 && allSamples.isNotEmpty()) {
                        avgHr = allSamples.map { it.beatsPerMinute }.average().roundToInt()
                    }
                    if (maxHr == 0 && allSamples.isNotEmpty()) {
                        maxHr = allSamples.maxOf { it.beatsPerMinute }.toInt()
                    }
                }

                // Secondary fallback: RestingHeartRateRecord (last 48h) if instant HR wasn't pushed yet
                if (latestHr == 0 && avgHr == 0 && canReadRestingHr) {
                    val restingRecords = runCatching {
                        client.readRecords(
                            ReadRecordsRequest(
                                recordType = RestingHeartRateRecord::class,
                                timeRangeFilter = TimeRangeFilter.between(
                                    nowInstant.minusSeconds(48 * 3600L),
                                    nowInstant
                                )
                            )
                        ).records
                    }.getOrDefault(emptyList())
                    val latestResting = restingRecords.maxByOrNull { it.time }
                    if (latestResting != null) {
                        latestHr = latestResting.beatsPerMinute.toInt()
                        avgHr = latestHr
                    }
                }
            }

            val sourceLabel = buildSourceLabel(
                packages = originPackages,
                filteredToXiaomi = useStrictXiaomiFilter,
                totalOrigins = discoveredOrigins.size
            )

            if (offset == 0 || steps > 0 || distMeters > 0.0 || avgHr > 0 || latestHr > 0) {
                dailyList.add(
                    CardioDailyStepsEntity(
                        dateIso = date.toString(),
                        stepsCount = steps,
                        distanceMeters = distMeters,
                        activeKcal = activeKcal,
                        avgHeartRateBpm = avgHr,
                        maxHeartRateBpm = maxHr,
                        latestHeartRateBpm = latestHr,
                        sourceLabel = sourceLabel,
                        updatedAtMillis = nowMillis
                    )
                )
            }
        }

        // Read recent ExerciseSessions (last 14 days) recorded on Xiaomi Watch 2 / Mi Fitness
        val importedActivities = ArrayList<CardioActivityEntity>()
        if (canReadExercise) {
            val sessionsStart = today.minusDays(14).atStartOfDay(zone).toInstant()
            val sessions = runCatching {
                client.readRecords(
                    ReadRecordsRequest(
                        recordType = ExerciseSessionRecord::class,
                        timeRangeFilter = TimeRangeFilter.between(sessionsStart, nowInstant),
                        dataOriginFilter = activeOriginFilter
                    )
                ).records
            }.getOrDefault(emptyList())

            for (session in sessions) {
                val sport = mapExerciseTypeToSport(session.exerciseType) ?: continue
                originPackages.add(session.metadata.dataOrigin.packageName)

                val sStart = session.startTime
                val sEnd = session.endTime
                val durMs = (sEnd.toEpochMilli() - sStart.toEpochMilli()).coerceAtLeast(1_000L)

                val sessionOriginSet = setOf(session.metadata.dataOrigin)
                val sessionMetrics = buildSet {
                    if (canReadSteps) add(StepsRecord.COUNT_TOTAL)
                    if (canReadDist) add(DistanceRecord.DISTANCE_TOTAL)
                    if (canReadActiveCal) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
                    if (canReadHr) {
                        add(HeartRateRecord.BPM_AVG)
                        add(HeartRateRecord.BPM_MAX)
                    }
                }
                val sAgg = if (sessionMetrics.isNotEmpty()) {
                    runCatching {
                        client.aggregate(
                            AggregateRequest(
                                metrics = sessionMetrics,
                                timeRangeFilter = TimeRangeFilter.between(sStart, sEnd),
                                dataOriginFilter = sessionOriginSet
                            )
                        )
                    }.getOrNull()
                } else null

                val routeResult = session.exerciseRouteResult
                var pointsJson = "[]"
                var splitsJson = "[]"
                var routeDistMeters = 0.0
                var eleGain = 0.0
                var eleLoss = 0.0
                var maxSpeed = 0.0

                if (routeResult is ExerciseRouteResult.Data && routeResult.exerciseRoute.route.size >= 2) {
                    val acc = CardioLiveSessionAccumulator(sportType = sport, autoPauseEnabled = true)
                    for (loc in routeResult.exerciseRoute.route.sortedBy { it.time }) {
                        acc.onLocationSample(
                            RawGpsSample(
                                lat = loc.latitude,
                                lon = loc.longitude,
                                altitudeMeters = loc.altitude?.inMeters,
                                accuracyMeters = loc.horizontalAccuracy?.inMeters?.toFloat() ?: 5f,
                                timestampMillis = loc.time.toEpochMilli()
                            )
                        )
                    }
                    val pts = acc.snapshotPoints()
                    if (pts.size >= 2) {
                        pointsJson = CardioTrackEngine.encodePointsJson(pts)
                        splitsJson = CardioTrackEngine.encodeSplitsJson(acc.snapshotSplits(includePartialFinal = true))
                        routeDistMeters = acc.distanceMeters
                        eleGain = acc.elevationGainMeters
                        eleLoss = acc.elevationLossMeters
                        maxSpeed = acc.maxSpeedMps
                    }
                }

                val stepsInSession = (sAgg?.get(StepsRecord.COUNT_TOTAL) ?: 0L).toInt()
                val distMeters = sAgg?.get(DistanceRecord.DISTANCE_TOTAL)?.inMeters
                    ?: routeDistMeters.takeIf { it > 0.0 }
                    ?: (stepsInSession * 0.82)

                if (distMeters < 40.0 && durMs < 120_000L) continue

                val kcal = sAgg?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories?.roundToInt()
                    ?: CardioTrackEngine.estimateCaloriesKcal(sport, durMs, distMeters, athleteWeightKg)
                val avgHr = (sAgg?.get(HeartRateRecord.BPM_AVG) ?: 0L).toInt()
                val maxHr = (sAgg?.get(HeartRateRecord.BPM_MAX) ?: 0L).toInt()

                val originPkg = session.metadata.dataOrigin.packageName
                val originTag = if (isXiaomiOrWearOrigin(originPkg)) "Xiaomi Watch 2" else "Health Connect"
                val defaultTitle = session.title?.takeIf { it.isNotBlank() }
                    ?: "${CardioTrackEngine.defaultActivityTitle(sport, sStart.toEpochMilli())} · $originTag"

                val hcId = session.metadata.id.ifBlank {
                    "hc_${sStart.toEpochMilli()}_${sport.name}"
                }

                importedActivities.add(
                    CardioActivityEntity(
                        id = "hc_$hcId",
                        externalSyncId = hcId,
                        title = defaultTitle,
                        sportType = sport.name,
                        sourceType = CardioSourceType.HEALTH_CONNECT.name,
                        dateIso = sStart.atZone(zone).toLocalDate().toString(),
                        startTimeMillis = sStart.toEpochMilli(),
                        endTimeMillis = sEnd.toEpochMilli(),
                        movingDurationMs = durMs,
                        elapsedDurationMs = durMs,
                        distanceMeters = distMeters,
                        elevationGainMeters = eleGain,
                        elevationLossMeters = eleLoss,
                        caloriesKcal = kcal,
                        stepsCount = stepsInSession.takeIf { it > 0 }
                            ?: CardioTrackEngine.estimateStepsFromDistance(sport, distMeters),
                        avgHeartRateBpm = avgHr,
                        maxHeartRateBpm = maxHr,
                        maxSpeedMps = maxSpeed,
                        trackPointsJson = pointsJson,
                        splitsJson = splitsJson,
                        notes = session.notes.orEmpty(),
                        updatedAtMillis = nowMillis
                    )
                )
            }
        }

        val overallSource = buildSourceLabel(
            packages = originPackages,
            filteredToXiaomi = useStrictXiaomiFilter,
            totalOrigins = discoveredOrigins.size
        )
        HealthConnectSyncReport(
            dailySteps = dailyList,
            importedWorkouts = importedActivities,
            detectedSourceLabel = overallSource,
            filteredToXiaomiOnly = useStrictXiaomiFilter,
            allOriginsCount = discoveredOrigins.size
        )
    }

    private fun mapExerciseTypeToSport(exerciseType: Int): CardioSportType? = when (exerciseType) {
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
        ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL -> CardioSportType.RUNNING

        ExerciseSessionRecord.EXERCISE_TYPE_WALKING -> CardioSportType.WALKING

        ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
        ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY -> CardioSportType.CYCLING

        ExerciseSessionRecord.EXERCISE_TYPE_HIKING -> CardioSportType.HIKING

        else -> null
    }

    private fun isXiaomiOrWearOrigin(pkg: String): Boolean {
        val lower = pkg.lowercase()
        return lower.contains("xiaomi") || lower.contains("mi.health") || lower.contains("wearable")
    }

    private fun buildSourceLabel(
        packages: Set<String>,
        filteredToXiaomi: Boolean,
        totalOrigins: Int
    ): String {
        if (filteredToXiaomi) {
            return "Solo Mi Fitness · Xiaomi Watch 2"
        }
        if (packages.any { isXiaomiOrWearOrigin(it) }) {
            return if (totalOrigins > 1) "Mi Fitness + ${totalOrigins - 1} fuente(s) HC" else "Xiaomi Watch 2 · Mi Fitness"
        }
        if (packages.any { it.contains("fit") }) {
            return "Google Fit · Health Connect"
        }
        return if (packages.isNotEmpty()) "Health Connect" else "Sincronizado"
    }
}
