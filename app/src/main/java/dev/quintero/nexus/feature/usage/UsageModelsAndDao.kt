package dev.quintero.nexus.feature.usage

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

@Entity(tableName = "nexus_usage_rules")
data class UsageAppRuleEntity(
    @PrimaryKey val packageName: String,
    val appLabel: String,
    val dailyLimitMinutes: Int = 0,
    val categoryTag: String = "Otros",
    val isTracked: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "nexus_usage_snapshots")
data class UsageDailySnapshotEntity(
    @PrimaryKey val dateIso: String,
    val totalMinutes: Int = 0,
    val topAppsJson: String = "[]",
    val unlocksCount: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class UsageAppStatItem(
    @param:Json(name = "packageName") val packageName: String,
    @param:Json(name = "appLabel") val appLabel: String,
    @param:Json(name = "durationMinutes") val durationMinutes: Int,
    @param:Json(name = "launchesCount") val launchesCount: Int = 0,
    @param:Json(name = "categoryTag") val categoryTag: String = "Otros",
    @param:Json(name = "dailyLimitMinutes") val dailyLimitMinutes: Int = 0
)

@JsonClass(generateAdapter = true)
data class UsageBackupPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "exportedAt") val exportedAt: String = "",
    @param:Json(name = "dailyGoalMinutes") val dailyGoalMinutes: Int = 240,
    @param:Json(name = "rules") val rules: List<UsageAppRuleDto> = emptyList(),
    @param:Json(name = "snapshots") val snapshots: List<UsageSnapshotBackupDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class UsageAppRuleDto(
    @param:Json(name = "packageName") val packageName: String,
    @param:Json(name = "appLabel") val appLabel: String,
    @param:Json(name = "dailyLimitMinutes") val dailyLimitMinutes: Int = 0,
    @param:Json(name = "categoryTag") val categoryTag: String = "Otros",
    @param:Json(name = "isTracked") val isTracked: Boolean = true,
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class UsageSnapshotBackupDto(
    @param:Json(name = "dateIso") val dateIso: String,
    @param:Json(name = "totalMinutes") val totalMinutes: Int = 0,
    @param:Json(name = "topAppsJson") val topAppsJson: String = "[]",
    @param:Json(name = "unlocksCount") val unlocksCount: Int = 0,
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

fun UsageAppRuleEntity.toDto(): UsageAppRuleDto = UsageAppRuleDto(
    packageName = packageName,
    appLabel = appLabel,
    dailyLimitMinutes = dailyLimitMinutes,
    categoryTag = categoryTag,
    isTracked = isTracked,
    updatedAtMillis = updatedAtMillis
)

fun UsageAppRuleDto.toEntity(): UsageAppRuleEntity = UsageAppRuleEntity(
    packageName = packageName,
    appLabel = appLabel,
    dailyLimitMinutes = dailyLimitMinutes.coerceAtLeast(0),
    categoryTag = categoryTag.ifBlank { "Otros" },
    isTracked = isTracked,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

fun UsageDailySnapshotEntity.toDto(): UsageSnapshotBackupDto = UsageSnapshotBackupDto(
    dateIso = dateIso,
    totalMinutes = totalMinutes,
    topAppsJson = topAppsJson,
    unlocksCount = unlocksCount,
    updatedAtMillis = updatedAtMillis
)

fun UsageSnapshotBackupDto.toEntity(): UsageDailySnapshotEntity = UsageDailySnapshotEntity(
    dateIso = dateIso,
    totalMinutes = totalMinutes.coerceAtLeast(0),
    topAppsJson = topAppsJson.ifBlank { "[]" },
    unlocksCount = unlocksCount.coerceAtLeast(0),
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

@Dao
interface UsageDao {
    @Query("SELECT * FROM nexus_usage_rules ORDER BY dailyLimitMinutes DESC, appLabel ASC")
    fun observeRules(): Flow<List<UsageAppRuleEntity>>

    @Query("SELECT * FROM nexus_usage_rules")
    suspend fun getAllRulesOnce(): List<UsageAppRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: UsageAppRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<UsageAppRuleEntity>)

    @Query("DELETE FROM nexus_usage_rules WHERE packageName = :packageName")
    suspend fun deleteRule(packageName: String)

    @Query("SELECT * FROM nexus_usage_snapshots ORDER BY dateIso DESC LIMIT 14")
    fun observeRecentSnapshots(): Flow<List<UsageDailySnapshotEntity>>

    @Query("SELECT * FROM nexus_usage_snapshots ORDER BY dateIso DESC")
    suspend fun getAllSnapshotsOnce(): List<UsageDailySnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshot(snapshot: UsageDailySnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSnapshots(snapshots: List<UsageDailySnapshotEntity>)
}

object UsageDomainHelper {

    fun formatDuration(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun computeGoalPercent(totalMinutes: Int, dailyGoalMinutes: Int): Int {
        if (dailyGoalMinutes <= 0) return 0
        return ((totalMinutes.toDouble() / dailyGoalMinutes.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(0, 999)
    }

    fun isLimitExceeded(durationMinutes: Int, limitMinutes: Int): Boolean =
        limitMinutes > 0 && durationMinutes >= limitMinutes

    fun classifyAppCategory(packageName: String, appLabel: String): String {
        val hay = "${packageName.lowercase()} ${appLabel.lowercase()}"
        return when {
            listOf("whatsapp", "instagram", "twitter", "x.android", "tiktok", "snapchat", "telegram", "discord", "facebook", "threads", "reddit", "linkedin")
                .any { it in hay } -> "Social"
            listOf("youtube", "netflix", "spotify", "twitch", "disney", "primevideo", "music", "vlc", "gallery")
                .any { it in hay } -> "Multimedia"
            listOf("chrome", "firefox", "brave", "opera", "edge", "browser", "search")
                .any { it in hay } -> "Navegación"
            listOf("docs", "sheets", "drive", "gmail", "outlook", "teams", "classroom", "notion", "obsidian", "github", "termux", "nexus", "calendar", "notes")
                .any { it in hay } -> "Productividad"
            listOf("game", "brawl", "clash", "pokemon", "minecraft", "roblox", "chess", "steam", "epic")
                .any { it in hay } -> "Juegos"
            else -> "Otros"
        }
    }
}
