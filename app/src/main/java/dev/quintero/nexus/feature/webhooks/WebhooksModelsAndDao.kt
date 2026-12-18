package dev.quintero.nexus.feature.webhooks

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.flow.Flow
import org.json.JSONObject
import java.net.URI

enum class QuickAccessType(val labelEs: String) {
    HOST_CHECK("Equipo / Red"),
    WEBHOOK("Webhook / Script"),
    QUICK_LINK("Acceso directo");

    companion object {
        fun fromName(raw: String?): QuickAccessType {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.name.equals(clean, ignoreCase = true) || it.labelEs.equals(clean, ignoreCase = true)
            } ?: HOST_CHECK
        }
    }
}

@Entity(tableName = "quick_access_items")
data class QuickAccessItemEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: String = QuickAccessType.HOST_CHECK.name,
    val targetUrlOrHost: String,
    val port: Int = 0,
    val httpMethod: String = "POST",
    val headersJson: String = "",
    val bodyJson: String = "",
    val requireConfirmation: Boolean = false,
    val category: String = "RED",
    val sortOrder: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class QuickAccessItemDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "title") val title: String,
    @param:Json(name = "type") val type: String = QuickAccessType.HOST_CHECK.name,
    @param:Json(name = "targetUrlOrHost") val targetUrlOrHost: String,
    @param:Json(name = "port") val port: Int = 0,
    @param:Json(name = "httpMethod") val httpMethod: String = "POST",
    @param:Json(name = "headersJson") val headersJson: String = "",
    @param:Json(name = "bodyJson") val bodyJson: String = "",
    @param:Json(name = "requireConfirmation") val requireConfirmation: Boolean = false,
    @param:Json(name = "category") val category: String = "RED",
    @param:Json(name = "sortOrder") val sortOrder: Int = 0,
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class WebhooksBackupPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "exportedAt") val exportedAt: String = "",
    @param:Json(name = "items") val items: List<QuickAccessItemDto> = emptyList()
)

fun QuickAccessItemEntity.toDto(): QuickAccessItemDto = QuickAccessItemDto(
    id = id,
    title = title,
    type = type,
    targetUrlOrHost = targetUrlOrHost,
    port = port,
    httpMethod = httpMethod,
    headersJson = headersJson,
    bodyJson = bodyJson,
    requireConfirmation = requireConfirmation,
    category = category,
    sortOrder = sortOrder,
    updatedAtMillis = updatedAtMillis
)

fun QuickAccessItemDto.toEntity(): QuickAccessItemEntity = QuickAccessItemEntity(
    id = id,
    title = title.trim(),
    type = QuickAccessType.fromName(type).name,
    targetUrlOrHost = targetUrlOrHost.trim(),
    port = port.coerceIn(0, 65535),
    httpMethod = httpMethod.trim().uppercase().ifBlank { "POST" },
    headersJson = headersJson.trim(),
    bodyJson = bodyJson.trim(),
    requireConfirmation = requireConfirmation,
    category = category.trim().uppercase().ifBlank { "RED" },
    sortOrder = sortOrder,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

data class ProbeResult(
    val itemId: String,
    val isOnline: Boolean,
    val statusCode: Int? = null,
    val latencyMs: Long = 0L,
    val summary: String,
    val checkedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface QuickAccessDao {
    @Query("SELECT * FROM quick_access_items ORDER BY sortOrder ASC, updatedAtMillis DESC, title ASC")
    fun observeAll(): Flow<List<QuickAccessItemEntity>>

    @Query("SELECT * FROM quick_access_items ORDER BY sortOrder ASC, updatedAtMillis DESC, title ASC")
    suspend fun getAllSnapshot(): List<QuickAccessItemEntity>

    @Query("SELECT COUNT(*) FROM quick_access_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: QuickAccessItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<QuickAccessItemEntity>)

    @Query("DELETE FROM quick_access_items WHERE id = :id")
    suspend fun deleteById(id: String)
}

object WebhooksDomainHelper {

    fun isPrivateLanHost(host: String): Boolean {
        val clean = host.trim().lowercase().trim('[', ']')
        if (clean.isBlank()) return false
        if (clean == "localhost" || clean == "127.0.0.1" || clean == "::1") return true
        if (clean.endsWith(".local") || clean.endsWith(".lan")) return true

        val parts = clean.split('.')
        if (parts.size != 4) return false
        val octets = parts.map { it.toIntOrNull() ?: return false }
        if (octets.any { it !in 0..255 }) return false

        val a = octets[0]
        val b = octets[1]
        return when {
            a == 10 -> true
            a == 192 && b == 168 -> true
            a == 172 && b in 16..31 -> true
            a == 127 -> true
            else -> false
        }
    }

    fun extractHostAndPort(target: String, explicitPort: Int = 0): Pair<String, Int> {
        val clean = target.trim()
        if (clean.isBlank()) return "" to 0

        if (clean.contains("://")) {
            val uri = runCatching { URI(clean) }.getOrNull()
            val host = uri?.host.orEmpty()
            val resolvedPort = when {
                explicitPort > 0 -> explicitPort
                uri != null && uri.port > 0 -> uri.port
                uri?.scheme.equals("https", ignoreCase = true) -> 443
                else -> 80
            }
            return host to resolvedPort
        }

        // Handle raw host or host:port
        val lastColon = clean.lastIndexOf(':')
        if (lastColon > 0 && !clean.startsWith("[")) {
            val candidateHost = clean.substring(0, lastColon).trim()
            val candidatePort = clean.substring(lastColon + 1).trim().toIntOrNull()
            if (candidatePort != null && candidatePort in 1..65535) {
                val finalPort = if (explicitPort > 0) explicitPort else candidatePort
                return candidateHost to finalPort
            }
        }

        val cleanHost = clean.substringBefore('/').trim()
        val finalPort = if (explicitPort > 0) explicitPort else 80
        return cleanHost to finalPort
    }

    fun parseHeadersJson(rawJson: String): Map<String, String> {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(trimmed)
            val result = linkedMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next().trim()
                val v = obj.optString(k, "").trim()
                if (k.isNotBlank() && v.isNotBlank()) {
                    result[k] = v
                }
            }
            result
        }.getOrElse { emptyMap() }
    }

    fun normalizeOpenUrl(raw: String): String? {
        val clean = raw.trim()
        if (clean.isBlank()) return null
        val lower = clean.lowercase()
        if (lower.startsWith("javascript:") ||
            lower.startsWith("file:") ||
            lower.startsWith("content:") ||
            lower.startsWith("data:")
        ) {
            return null
        }
        return if (clean.contains("://")) {
            clean
        } else {
            val (host, _) = extractHostAndPort(clean)
            if (isPrivateLanHost(host)) "http://$clean" else "https://$clean"
        }
    }

    fun starterItems(baseMillis: Long = System.currentTimeMillis()): List<QuickAccessItemEntity> = listOf(
        QuickAccessItemEntity(
            id = "qa-host-router",
            title = "Router / Gateway",
            type = QuickAccessType.HOST_CHECK.name,
            targetUrlOrHost = "192.168.1.1",
            port = 80,
            category = "LAN",
            sortOrder = 1,
            updatedAtMillis = baseMillis
        ),
        QuickAccessItemEntity(
            id = "qa-host-jarvis-pc",
            title = "PC / J.A.R.V.I.S. LAN",
            type = QuickAccessType.HOST_CHECK.name,
            targetUrlOrHost = "192.168.1.40",
            port = 8000,
            category = "LAN",
            sortOrder = 2,
            updatedAtMillis = baseMillis - 1L
        ),
        QuickAccessItemEntity(
            id = "qa-hook-github-zen",
            title = "Ping GitHub API",
            type = QuickAccessType.WEBHOOK.name,
            targetUrlOrHost = "https://api.github.com/zen",
            port = 443,
            httpMethod = "GET",
            requireConfirmation = false,
            category = "API",
            sortOrder = 10,
            updatedAtMillis = baseMillis - 2L
        ),
        QuickAccessItemEntity(
            id = "qa-hook-local-pc",
            title = "Hook Local PC (Ejemplo)",
            type = QuickAccessType.WEBHOOK.name,
            targetUrlOrHost = "http://192.168.1.40:8000/trigger",
            port = 8000,
            httpMethod = "POST",
            bodyJson = "{\"action\":\"status\"}",
            requireConfirmation = true,
            category = "LAN",
            sortOrder = 11,
            updatedAtMillis = baseMillis - 3L
        ),
        QuickAccessItemEntity(
            id = "qa-link-moodle",
            title = "Campus Virtual UHU",
            type = QuickAccessType.QUICK_LINK.name,
            targetUrlOrHost = "https://moodle.uhu.es",
            category = "UNI",
            sortOrder = 20,
            updatedAtMillis = baseMillis - 4L
        ),
        QuickAccessItemEntity(
            id = "qa-link-github",
            title = "GitHub",
            type = QuickAccessType.QUICK_LINK.name,
            targetUrlOrHost = "https://github.com",
            category = "DEV",
            sortOrder = 21,
            updatedAtMillis = baseMillis - 5L
        ),
        QuickAccessItemEntity(
            id = "qa-link-aistudio",
            title = "Google AI Studio",
            type = QuickAccessType.QUICK_LINK.name,
            targetUrlOrHost = "https://aistudio.google.com",
            category = "IA",
            sortOrder = 22,
            updatedAtMillis = baseMillis - 6L
        ),
        QuickAccessItemEntity(
            id = "qa-link-openmeteo",
            title = "Open-Meteo",
            type = QuickAccessType.QUICK_LINK.name,
            targetUrlOrHost = "https://open-meteo.com",
            category = "RED",
            sortOrder = 23,
            updatedAtMillis = baseMillis - 7L
        )
    )
}
