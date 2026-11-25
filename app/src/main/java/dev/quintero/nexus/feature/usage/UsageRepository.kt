package dev.quintero.nexus.feature.usage

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class UsageRepository(
    context: Context,
    private val dao: UsageDao
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("nexus_usage_prefs", Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val appsListType = Types.newParameterizedType(List::class.java, UsageAppStatItem::class.java)
    private val appsAdapter = moshi.adapter<List<UsageAppStatItem>>(appsListType)
    private val backupAdapter = moshi.adapter(UsageBackupPayloadDto::class.java).indent("  ")

    val rulesFlow: Flow<List<UsageAppRuleEntity>> = dao.observeRules()
    val recentSnapshotsFlow: Flow<List<UsageDailySnapshotEntity>> = dao.observeRecentSnapshots()

    fun getDailyGoalMinutes(): Int =
        prefs.getInt(KEY_DAILY_GOAL_MINUTES, 240).coerceIn(30, 960)

    fun setDailyGoalMinutes(minutes: Int) {
        prefs.edit().putInt(KEY_DAILY_GOAL_MINUTES, minutes.coerceIn(30, 960)).apply()
    }

    suspend fun getAllRulesOnce(): List<UsageAppRuleEntity> = dao.getAllRulesOnce()

    suspend fun getAllSnapshotsOnce(): List<UsageDailySnapshotEntity> = dao.getAllSnapshotsOnce()

    suspend fun saveRule(rule: UsageAppRuleEntity) {
        dao.upsertRule(rule)
    }

    suspend fun deleteRule(packageName: String) {
        dao.deleteRule(packageName)
    }

    suspend fun saveDailySnapshot(dateIso: String, totalMinutes: Int, apps: List<UsageAppStatItem>) {
        val snapshot = UsageDailySnapshotEntity(
            dateIso = dateIso,
            totalMinutes = totalMinutes.coerceAtLeast(0),
            topAppsJson = encodeApps(apps.take(25)),
            unlocksCount = 0,
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertSnapshot(snapshot)
    }

    fun encodeApps(apps: List<UsageAppStatItem>): String =
        runCatching { appsAdapter.toJson(apps) }.getOrDefault("[]")

    fun decodeApps(rawJson: String): List<UsageAppStatItem> {
        if (rawJson.isBlank() || rawJson == "[]") return emptyList()
        return runCatching { appsAdapter.fromJson(rawJson).orEmpty() }.getOrDefault(emptyList())
    }

    fun exportBackupJson(
        dailyGoalMinutes: Int,
        rules: List<UsageAppRuleEntity>,
        snapshots: List<UsageDailySnapshotEntity>
    ): String {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val payload = UsageBackupPayloadDto(
            version = 1,
            exportedAt = nowIso,
            dailyGoalMinutes = dailyGoalMinutes,
            rules = rules.map { it.toDto() },
            snapshots = snapshots.map { it.toDto() }
        )
        return backupAdapter.toJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val cleaned = rawJson.trim().removePrefix("\uFEFF").trim()
        val parsed = backupAdapter.fromJson(cleaned)
            ?: error("El archivo JSON no corresponde a un backup de Tiempo de uso.")
        setDailyGoalMinutes(parsed.dailyGoalMinutes)
        val ruleEntities = parsed.rules.filter { it.packageName.isNotBlank() }.map { it.toEntity() }
        val snapEntities = parsed.snapshots.filter { it.dateIso.isNotBlank() }.map { it.toEntity() }
        if (ruleEntities.isNotEmpty()) dao.upsertRules(ruleEntities)
        if (snapEntities.isNotEmpty()) dao.upsertSnapshots(snapEntities)
        ruleEntities.size + snapEntities.size
    }

    companion object {
        private const val KEY_DAILY_GOAL_MINUTES = "usage_daily_goal_minutes"
    }
}
