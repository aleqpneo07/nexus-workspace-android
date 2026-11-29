package dev.quintero.nexus.feature.cardio

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.flow.Flow

enum class CardioSportType(
    val labelEs: String,
    val defaultTitlePrefixEs: String,
    val gpxType: String,
    val maxRealisticSpeedMps: Double,
    val defaultMet: Double,
    val prefersSpeedKmh: Boolean = false
) {
    RUNNING(
        labelEs = "Correr",
        defaultTitlePrefixEs = "Carrera",
        gpxType = "running",
        maxRealisticSpeedMps = 12.5,
        defaultMet = 9.8,
        prefersSpeedKmh = false
    ),
    WALKING(
        labelEs = "Caminar",
        defaultTitlePrefixEs = "Caminata",
        gpxType = "walking",
        maxRealisticSpeedMps = 5.5,
        defaultMet = 3.8,
        prefersSpeedKmh = false
    ),
    CYCLING(
        labelEs = "Ciclismo",
        defaultTitlePrefixEs = "Ruta en bici",
        gpxType = "cycling",
        maxRealisticSpeedMps = 26.0,
        defaultMet = 7.5,
        prefersSpeedKmh = true
    ),
    HIKING(
        labelEs = "Senderismo",
        defaultTitlePrefixEs = "Ruta senderismo",
        gpxType = "hiking",
        maxRealisticSpeedMps = 6.5,
        defaultMet = 5.3,
        prefersSpeedKmh = false
    );

    companion object {
        fun fromName(raw: String?): CardioSportType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
                ?: entries.firstOrNull { it.gpxType.equals(raw?.trim(), ignoreCase = true) }
                ?: RUNNING
    }
}

enum class CardioSourceType(val badgeEs: String) {
    NEXUS_GPS("GPS NEXUS"),
    HEALTH_CONNECT("XIAOMI WATCH / HC"),
    GPX_IMPORT("ARCHIVO GPX");

    companion object {
        fun fromName(raw: String?): CardioSourceType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NEXUS_GPS
    }
}

@Entity(tableName = "nexus_cardio_profile")
data class CardioGoalProfileEntity(
    @PrimaryKey val id: String = "default",
    val dailyStepsGoal: Int = 10_000,
    val weeklyDistanceGoalKm: Double = 20.0,
    val athleteWeightKg: Double = 75.0,
    val autoPauseEnabled: Boolean = true,
    val voiceCuesEnabled: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "nexus_cardio_daily_steps")
data class CardioDailyStepsEntity(
    @PrimaryKey val dateIso: String,
    val stepsCount: Int = 0,
    val distanceMeters: Double = 0.0,
    val activeKcal: Int = 0,
    val avgHeartRateBpm: Int = 0,
    val maxHeartRateBpm: Int = 0,
    val latestHeartRateBpm: Int = 0,
    val sourceLabel: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "nexus_cardio_activities")
data class CardioActivityEntity(
    @PrimaryKey val id: String,
    val externalSyncId: String = "",
    val title: String,
    val sportType: String = CardioSportType.RUNNING.name,
    val sourceType: String = CardioSourceType.NEXUS_GPS.name,
    val dateIso: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val movingDurationMs: Long,
    val elapsedDurationMs: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double = 0.0,
    val elevationLossMeters: Double = 0.0,
    val caloriesKcal: Int = 0,
    val stepsCount: Int = 0,
    val avgHeartRateBpm: Int = 0,
    val maxHeartRateBpm: Int = 0,
    val maxSpeedMps: Double = 0.0,
    val trackPointsJson: String = "[]",
    val splitsJson: String = "[]",
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class CardioTrackPointDto(
    @param:Json(name = "lat") val lat: Double,
    @param:Json(name = "lon") val lon: Double,
    @param:Json(name = "ele") val ele: Double? = null,
    @param:Json(name = "t") val epochMillis: Long = 0L,
    @param:Json(name = "spd") val speedMps: Float = 0f,
    @param:Json(name = "hr") val heartRateBpm: Int = 0
)

@JsonClass(generateAdapter = true)
data class CardioSplitDto(
    @param:Json(name = "km") val kmIndex: Int,
    @param:Json(name = "durMs") val durationMs: Long,
    @param:Json(name = "distM") val distanceMeters: Double = 1000.0,
    @param:Json(name = "eleDelta") val elevationDeltaMeters: Double = 0.0,
    @param:Json(name = "avgHr") val avgHeartRateBpm: Int = 0
)

@JsonClass(generateAdapter = true)
data class CardioGoalProfileDto(
    @param:Json(name = "id") val id: String = "default",
    @param:Json(name = "dailyStepsGoal") val dailyStepsGoal: Int = 10_000,
    @param:Json(name = "weeklyDistanceGoalKm") val weeklyDistanceGoalKm: Double = 20.0,
    @param:Json(name = "athleteWeightKg") val athleteWeightKg: Double = 75.0,
    @param:Json(name = "autoPauseEnabled") val autoPauseEnabled: Boolean = true,
    @param:Json(name = "voiceCuesEnabled") val voiceCuesEnabled: Boolean = true,
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class CardioDailyStepsDto(
    @param:Json(name = "dateIso") val dateIso: String,
    @param:Json(name = "stepsCount") val stepsCount: Int = 0,
    @param:Json(name = "distanceMeters") val distanceMeters: Double = 0.0,
    @param:Json(name = "activeKcal") val activeKcal: Int = 0,
    @param:Json(name = "avgHeartRateBpm") val avgHeartRateBpm: Int = 0,
    @param:Json(name = "maxHeartRateBpm") val maxHeartRateBpm: Int = 0,
    @param:Json(name = "latestHeartRateBpm") val latestHeartRateBpm: Int = 0,
    @param:Json(name = "sourceLabel") val sourceLabel: String = "",
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class CardioActivityBackupDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "externalSyncId") val externalSyncId: String = "",
    @param:Json(name = "title") val title: String,
    @param:Json(name = "sportType") val sportType: String = CardioSportType.RUNNING.name,
    @param:Json(name = "sourceType") val sourceType: String = CardioSourceType.NEXUS_GPS.name,
    @param:Json(name = "dateIso") val dateIso: String,
    @param:Json(name = "startTimeMillis") val startTimeMillis: Long,
    @param:Json(name = "endTimeMillis") val endTimeMillis: Long,
    @param:Json(name = "movingDurationMs") val movingDurationMs: Long,
    @param:Json(name = "elapsedDurationMs") val elapsedDurationMs: Long,
    @param:Json(name = "distanceMeters") val distanceMeters: Double,
    @param:Json(name = "elevationGainMeters") val elevationGainMeters: Double = 0.0,
    @param:Json(name = "elevationLossMeters") val elevationLossMeters: Double = 0.0,
    @param:Json(name = "caloriesKcal") val caloriesKcal: Int = 0,
    @param:Json(name = "stepsCount") val stepsCount: Int = 0,
    @param:Json(name = "avgHeartRateBpm") val avgHeartRateBpm: Int = 0,
    @param:Json(name = "maxHeartRateBpm") val maxHeartRateBpm: Int = 0,
    @param:Json(name = "maxSpeedMps") val maxSpeedMps: Double = 0.0,
    @param:Json(name = "trackPointsJson") val trackPointsJson: String = "[]",
    @param:Json(name = "splitsJson") val splitsJson: String = "[]",
    @param:Json(name = "notes") val notes: String = "",
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class CardioBackupPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "exportedAt") val exportedAt: String = "",
    @param:Json(name = "profile") val profile: CardioGoalProfileDto? = null,
    @param:Json(name = "dailySteps") val dailySteps: List<CardioDailyStepsDto> = emptyList(),
    @param:Json(name = "activities") val activities: List<CardioActivityBackupDto> = emptyList()
)

fun CardioGoalProfileEntity.toDto() = CardioGoalProfileDto(
    id = id,
    dailyStepsGoal = dailyStepsGoal,
    weeklyDistanceGoalKm = weeklyDistanceGoalKm,
    athleteWeightKg = athleteWeightKg,
    autoPauseEnabled = autoPauseEnabled,
    voiceCuesEnabled = voiceCuesEnabled,
    updatedAtMillis = updatedAtMillis
)

fun CardioGoalProfileDto.toEntity() = CardioGoalProfileEntity(
    id = id.ifBlank { "default" },
    dailyStepsGoal = dailyStepsGoal.coerceIn(1_000, 100_000),
    weeklyDistanceGoalKm = weeklyDistanceGoalKm.coerceIn(1.0, 500.0),
    athleteWeightKg = athleteWeightKg.coerceIn(30.0, 250.0),
    autoPauseEnabled = autoPauseEnabled,
    voiceCuesEnabled = voiceCuesEnabled,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

fun CardioDailyStepsEntity.toDto() = CardioDailyStepsDto(
    dateIso = dateIso,
    stepsCount = stepsCount,
    distanceMeters = distanceMeters,
    activeKcal = activeKcal,
    avgHeartRateBpm = avgHeartRateBpm,
    maxHeartRateBpm = maxHeartRateBpm,
    latestHeartRateBpm = latestHeartRateBpm,
    sourceLabel = sourceLabel,
    updatedAtMillis = updatedAtMillis
)

fun CardioDailyStepsDto.toEntity() = CardioDailyStepsEntity(
    dateIso = dateIso,
    stepsCount = stepsCount.coerceAtLeast(0),
    distanceMeters = distanceMeters.coerceAtLeast(0.0),
    activeKcal = activeKcal.coerceAtLeast(0),
    avgHeartRateBpm = avgHeartRateBpm.coerceAtLeast(0),
    maxHeartRateBpm = maxHeartRateBpm.coerceAtLeast(0),
    latestHeartRateBpm = latestHeartRateBpm.coerceAtLeast(0),
    sourceLabel = sourceLabel,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

fun CardioActivityEntity.toDto() = CardioActivityBackupDto(
    id = id,
    externalSyncId = externalSyncId,
    title = title,
    sportType = sportType,
    sourceType = sourceType,
    dateIso = dateIso,
    startTimeMillis = startTimeMillis,
    endTimeMillis = endTimeMillis,
    movingDurationMs = movingDurationMs,
    elapsedDurationMs = elapsedDurationMs,
    distanceMeters = distanceMeters,
    elevationGainMeters = elevationGainMeters,
    elevationLossMeters = elevationLossMeters,
    caloriesKcal = caloriesKcal,
    stepsCount = stepsCount,
    avgHeartRateBpm = avgHeartRateBpm,
    maxHeartRateBpm = maxHeartRateBpm,
    maxSpeedMps = maxSpeedMps,
    trackPointsJson = trackPointsJson,
    splitsJson = splitsJson,
    notes = notes,
    updatedAtMillis = updatedAtMillis
)

fun CardioActivityBackupDto.toEntity() = CardioActivityEntity(
    id = id,
    externalSyncId = externalSyncId,
    title = title,
    sportType = CardioSportType.fromName(sportType).name,
    sourceType = CardioSourceType.fromName(sourceType).name,
    dateIso = dateIso,
    startTimeMillis = startTimeMillis,
    endTimeMillis = endTimeMillis,
    movingDurationMs = movingDurationMs.coerceAtLeast(0L),
    elapsedDurationMs = elapsedDurationMs.coerceAtLeast(movingDurationMs.coerceAtLeast(0L)),
    distanceMeters = distanceMeters.coerceAtLeast(0.0),
    elevationGainMeters = elevationGainMeters.coerceAtLeast(0.0),
    elevationLossMeters = elevationLossMeters.coerceAtLeast(0.0),
    caloriesKcal = caloriesKcal.coerceAtLeast(0),
    stepsCount = stepsCount.coerceAtLeast(0),
    avgHeartRateBpm = avgHeartRateBpm.coerceAtLeast(0),
    maxHeartRateBpm = maxHeartRateBpm.coerceAtLeast(0),
    maxSpeedMps = maxSpeedMps.coerceAtLeast(0.0),
    trackPointsJson = trackPointsJson.ifBlank { "[]" },
    splitsJson = splitsJson.ifBlank { "[]" },
    notes = notes,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

@Dao
interface CardioDao {
    @Query("SELECT * FROM nexus_cardio_profile WHERE id = 'default' LIMIT 1")
    fun observeProfile(): Flow<CardioGoalProfileEntity?>

    @Query("SELECT * FROM nexus_cardio_profile WHERE id = 'default' LIMIT 1")
    suspend fun getProfileOnce(): CardioGoalProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: CardioGoalProfileEntity)

    @Query("SELECT * FROM nexus_cardio_daily_steps ORDER BY dateIso DESC")
    fun observeAllDailySteps(): Flow<List<CardioDailyStepsEntity>>

    @Query("SELECT * FROM nexus_cardio_daily_steps ORDER BY dateIso DESC")
    suspend fun getAllDailyStepsOnce(): List<CardioDailyStepsEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailySteps(entry: CardioDailyStepsEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyStepsAll(entries: List<CardioDailyStepsEntity>)

    @Query("SELECT * FROM nexus_cardio_activities ORDER BY startTimeMillis DESC")
    fun observeAllActivities(): Flow<List<CardioActivityEntity>>

    @Query("SELECT * FROM nexus_cardio_activities ORDER BY startTimeMillis DESC")
    suspend fun getAllActivitiesOnce(): List<CardioActivityEntity>

    @Query("SELECT * FROM nexus_cardio_activities WHERE externalSyncId = :externalSyncId LIMIT 1")
    suspend fun getActivityByExternalSyncId(externalSyncId: String): CardioActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivity(activity: CardioActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivities(activities: List<CardioActivityEntity>)

    @Query("DELETE FROM nexus_cardio_activities WHERE id = :id")
    suspend fun deleteActivityById(id: String)

    @Query("DELETE FROM nexus_cardio_daily_steps")
    suspend fun deleteAllDailySteps()

    @Query("DELETE FROM nexus_cardio_activities")
    suspend fun deleteAllActivities()

    @Transaction
    suspend fun replaceAllFromBackup(
        profile: CardioGoalProfileEntity?,
        dailySteps: List<CardioDailyStepsEntity>,
        activities: List<CardioActivityEntity>
    ) {
        if (profile != null) upsertProfile(profile)
        deleteAllDailySteps()
        deleteAllActivities()
        if (dailySteps.isNotEmpty()) upsertDailyStepsAll(dailySteps)
        if (activities.isNotEmpty()) upsertActivities(activities)
    }
}
