package dev.quintero.nexus.feature.nutrition

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dev.quintero.nexus.BuildConfig
import dev.quintero.nexus.core.crypto.DeviceKeystoreCrypto
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.flow.Flow
import java.time.Instant

class NutritionRepository(
    context: Context,
    private val dao: NutritionDao
) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("nexus_nutrition_prefs", Context.MODE_PRIVATE)

    private val appContext = context.applicationContext

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val backupAdapter = moshi.adapter(NutritionBackupPayloadDto::class.java)

    val profileFlow: Flow<NutritionProfileEntity?> = dao.observeProfile()
    val allMealLogsFlow: Flow<List<NutritionMealLogEntity>> = dao.observeAllMealLogs()
    val allDailyMetricsFlow: Flow<List<NutritionDailyMetricEntity>> = dao.observeAllDailyMetrics()

    fun getGeminiApiKey(): String {
        val stored = DeviceKeystoreCrypto.readAndMigrateSecret(prefs, KEY_GEMINI_API_KEY)
        return stored.ifEmpty { BuildConfig.DEFAULT_GEMINI_API_KEY.trim() }
    }

    fun saveGeminiApiKey(apiKey: String) {
        DeviceKeystoreCrypto.writeEncryptedSecret(prefs, KEY_GEMINI_API_KEY, apiKey)
    }

    suspend fun ensureSeededIfEmpty() {
        val existingProfile = dao.getProfile()
        val alreadySeeded = prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)
        val hasMeals = dao.countMealLogs() > 0
        if (existingProfile != null && (alreadySeeded || hasMeals)) return

        val seedJson = readAssetOrNull(PERSONAL_SEED_ASSET)
            ?: readAssetOrNull(DEMO_SEED_ASSET)
        val parsed = seedJson?.let { runCatching { backupAdapter.fromJson(it.trim()) }.getOrNull() }

        val today = DateTimeHelper.todayIso()
        if (existingProfile == null) {
            val profile = parsed?.profile?.toEntity() ?: NutritionDomainHelper.calculateTargets(
                weightKg = 75.0,
                targetWeightKg = 75.0,
                heightCm = 175,
                ageYears = 25,
                activity = NutritionActivityLevel.MODERATE,
                goal = NutritionGoalType.MAINTAIN,
                customDailyCalories = 2400
            )
            dao.upsertProfile(profile)
        }

        if (!alreadySeeded && !hasMeals && parsed != null) {
            val starterMeals = parsed.mealLogs
                .filter { it.id.isNotBlank() && it.foodName.isNotBlank() }
                .map { dto ->
                    val resolvedDate = if (dto.dateIso.isBlank() || dto.dateIso.equals("TODAY", ignoreCase = true)) {
                        today
                    } else {
                        dto.dateIso
                    }
                    dto.copy(dateIso = resolvedDate).toEntity()
                }
            if (starterMeals.isNotEmpty()) {
                dao.upsertMealLogs(starterMeals)
            }
            val starterMetrics = parsed.dailyMetrics.map { dto ->
                val resolvedDate = if (dto.dateIso.isBlank() || dto.dateIso.equals("TODAY", ignoreCase = true)) {
                    today
                } else {
                    dto.dateIso
                }
                dto.copy(dateIso = resolvedDate).toEntity()
            }
            if (starterMetrics.isNotEmpty()) {
                dao.upsertDailyMetrics(starterMetrics)
            }
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        }
    }

    private fun readAssetOrNull(assetName: String): String? = runCatching {
        appContext.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    suspend fun getProfileOrDefault(): NutritionProfileEntity {
        return dao.getProfile() ?: NutritionProfileEntity()
    }

    suspend fun getAllMealLogs(): List<NutritionMealLogEntity> = dao.getAllMealLogs()

    suspend fun getAllDailyMetrics(): List<NutritionDailyMetricEntity> = dao.getAllDailyMetrics()

    suspend fun saveProfile(profile: NutritionProfileEntity) {
        dao.upsertProfile(profile.copy(id = "primary", updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun saveMealLog(entry: NutritionMealLogEntity) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.upsertMealLog(entry.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun deleteMealLog(id: String) {
        dao.deleteMealLogById(id)
    }

    suspend fun saveDailyMetric(metric: NutritionDailyMetricEntity) {
        dao.upsertDailyMetric(metric.copy(updatedAtMillis = System.currentTimeMillis()))
    }

    suspend fun replaceAllFromSync(
        profile: NutritionProfileEntity,
        mealLogs: List<NutritionMealLogEntity>,
        dailyMetrics: List<NutritionDailyMetricEntity>
    ) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.replaceAll(profile, mealLogs, dailyMetrics)
    }

    fun exportBackupJson(
        profile: NutritionProfileEntity,
        mealLogs: List<NutritionMealLogEntity>,
        dailyMetrics: List<NutritionDailyMetricEntity>
    ): String {
        val payload = NutritionBackupPayloadDto(
            version = 1,
            exportedAt = Instant.now().toString(),
            profile = profile.toDto(),
            mealLogs = mealLogs.map { it.toDto() },
            dailyMetrics = dailyMetrics.map { it.toDto() }
        )
        return backupAdapter.indent("  ").toJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> {
        return runCatching {
            val parsed = backupAdapter.fromJson(rawJson.trim())
                ?: throw IllegalArgumentException("Formato JSON de nutrición inválido")
            val profileEntity = parsed.profile.toEntity()
            val mealEntities = parsed.mealLogs
                .filter { it.id.isNotBlank() && it.dateIso.isNotBlank() }
                .map { it.toEntity() }
            val metricEntities = parsed.dailyMetrics
                .filter { it.dateIso.isNotBlank() }
                .map { it.toEntity() }

            dao.replaceAll(
                profile = profileEntity,
                mealLogs = mealEntities,
                dailyMetrics = metricEntities
            )
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
            mealEntities.size
        }
    }

    companion object {
        private const val KEY_INITIAL_SEED_DONE = "nutrition_initial_seed_v1"
        private const val KEY_GEMINI_API_KEY = "nutrition_gemini_api_key"
        private const val PERSONAL_SEED_ASSET = "nutrition_seed.json"
        private const val DEMO_SEED_ASSET = "demo_nutrition.json"
    }
}
