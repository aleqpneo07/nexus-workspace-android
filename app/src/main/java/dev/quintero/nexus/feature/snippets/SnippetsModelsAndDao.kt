package dev.quintero.nexus.feature.snippets

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlinx.coroutines.flow.Flow

enum class SnippetCategory(val labelEs: String) {
    GIT("Git"),
    ADB("ADB"),
    DOCKER("Docker"),
    LINUX("Linux"),
    SQL("SQL"),
    REDES("Redes"),
    OTRO("Otro");

    companion object {
        fun fromName(raw: String?): SnippetCategory {
            val clean = raw?.trim().orEmpty()
            return entries.firstOrNull {
                it.name.equals(clean, ignoreCase = true) || it.labelEs.equals(clean, ignoreCase = true)
            } ?: OTRO
        }
    }
}

@Entity(tableName = "command_snippets")
data class CommandSnippetEntity(
    @PrimaryKey val id: String,
    val title: String,
    val commandText: String,
    val description: String = "",
    val category: String = SnippetCategory.LINUX.name,
    val isFavorite: Boolean = false,
    val usageCount: Int = 0,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class CommandSnippetDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "title") val title: String,
    @param:Json(name = "commandText") val commandText: String,
    @param:Json(name = "description") val description: String = "",
    @param:Json(name = "category") val category: String = SnippetCategory.LINUX.name,
    @param:Json(name = "isFavorite") val isFavorite: Boolean = false,
    @param:Json(name = "usageCount") val usageCount: Int = 0,
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class SnippetsBackupPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "exportedAt") val exportedAt: String = "",
    @param:Json(name = "snippets") val snippets: List<CommandSnippetDto> = emptyList()
)

fun CommandSnippetEntity.toDto(): CommandSnippetDto = CommandSnippetDto(
    id = id,
    title = title,
    commandText = commandText,
    description = description,
    category = category,
    isFavorite = isFavorite,
    usageCount = usageCount,
    updatedAtMillis = updatedAtMillis
)

fun CommandSnippetDto.toEntity(): CommandSnippetEntity = CommandSnippetEntity(
    id = id,
    title = title.trim(),
    commandText = commandText.trim(),
    description = description.trim(),
    category = SnippetCategory.fromName(category).name,
    isFavorite = isFavorite,
    usageCount = usageCount.coerceAtLeast(0),
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

@Dao
interface CommandSnippetDao {
    @Query("SELECT * FROM command_snippets ORDER BY isFavorite DESC, usageCount DESC, updatedAtMillis DESC, title ASC")
    fun observeAll(): Flow<List<CommandSnippetEntity>>

    @Query("SELECT * FROM command_snippets ORDER BY isFavorite DESC, usageCount DESC, updatedAtMillis DESC, title ASC")
    suspend fun getAllSnapshot(): List<CommandSnippetEntity>

    @Query("SELECT COUNT(*) FROM command_snippets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CommandSnippetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CommandSnippetEntity>)

    @Query("UPDATE command_snippets SET usageCount = usageCount + 1, updatedAtMillis = :nowMillis WHERE id = :id")
    suspend fun incrementUsage(id: String, nowMillis: Long)

    @Query("DELETE FROM command_snippets WHERE id = :id")
    suspend fun deleteById(id: String)
}

object SnippetsDomainHelper {

    fun filterAndSort(
        items: List<CommandSnippetEntity>,
        categoryFilter: SnippetCategory?,
        onlyFavorites: Boolean,
        query: String
    ): List<CommandSnippetEntity> {
        val cleanQuery = query.trim().lowercase()
        return items
            .asSequence()
            .filter { item ->
                val catMatches = categoryFilter == null ||
                    SnippetCategory.fromName(item.category) == categoryFilter
                val favMatches = !onlyFavorites || item.isFavorite
                val queryMatches = cleanQuery.isEmpty() ||
                    item.title.lowercase().contains(cleanQuery) ||
                    item.commandText.lowercase().contains(cleanQuery) ||
                    item.description.lowercase().contains(cleanQuery) ||
                    SnippetCategory.fromName(item.category).labelEs.lowercase().contains(cleanQuery)
                catMatches && favMatches && queryMatches
            }
            .sortedWith(
                compareByDescending<CommandSnippetEntity> { it.isFavorite }
                    .thenByDescending { it.usageCount }
                    .thenByDescending { it.updatedAtMillis }
                    .thenBy { it.title.lowercase() }
            )
            .toList()
    }

    fun starterSnippets(baseMillis: Long = System.currentTimeMillis()): List<CommandSnippetEntity> = listOf(
        CommandSnippetEntity(
            id = "snip-git-undo",
            title = "Deshacer último commit (mantener cambios)",
            commandText = "git reset --soft HEAD~1",
            description = "Mantiene archivos modificados en staging sin perder trabajo",
            category = SnippetCategory.GIT.name,
            isFavorite = true,
            usageCount = 4,
            updatedAtMillis = baseMillis - 10L
        ),
        CommandSnippetEntity(
            id = "snip-git-graph",
            title = "Historial compacto de ramas",
            commandText = "git log --oneline --graph --decorate -15",
            description = "Vista rápida de los últimos 15 commits y tags",
            category = SnippetCategory.GIT.name,
            isFavorite = false,
            usageCount = 2,
            updatedAtMillis = baseMillis - 20L
        ),
        CommandSnippetEntity(
            id = "snip-adb-reverse",
            title = "Túnel ADB móvil → PC (puerto 8000)",
            commandText = "adb reverse tcp:8000 tcp:8000",
            description = "Permite que el teléfono acceda a servicios locales del PC",
            category = SnippetCategory.ADB.name,
            isFavorite = true,
            usageCount = 5,
            updatedAtMillis = baseMillis - 30L
        ),
        CommandSnippetEntity(
            id = "snip-adb-logcat",
            title = "Logcat filtrado por crashes Kotlin/Android",
            commandText = "adb logcat -s AndroidRuntime:E",
            description = "Muestra solo excepciones fatales en tiempo real",
            category = SnippetCategory.ADB.name,
            isFavorite = false,
            usageCount = 1,
            updatedAtMillis = baseMillis - 40L
        ),
        CommandSnippetEntity(
            id = "snip-docker-up",
            title = "Levantar stack Docker con rebuild",
            commandText = "docker compose up -d --build",
            description = "Reconstruye imágenes y deja contenedores en segundo plano",
            category = SnippetCategory.DOCKER.name,
            isFavorite = false,
            usageCount = 3,
            updatedAtMillis = baseMillis - 50L
        ),
        CommandSnippetEntity(
            id = "snip-docker-prune",
            title = "Limpiar contenedores e imágenes huérfanas",
            commandText = "docker system prune -af",
            description = "Libera espacio en disco eliminando caché no usada",
            category = SnippetCategory.DOCKER.name,
            isFavorite = false,
            usageCount = 0,
            updatedAtMillis = baseMillis - 60L
        ),
        CommandSnippetEntity(
            id = "snip-linux-ports",
            title = "Ver puertos TCP/UDP escuchando en Linux",
            commandText = "ss -tulpn | grep LISTEN",
            description = "Lista procesos, PIDs y puertos abiertos en el sistema",
            category = SnippetCategory.LINUX.name,
            isFavorite = true,
            usageCount = 3,
            updatedAtMillis = baseMillis - 70L
        ),
        CommandSnippetEntity(
            id = "snip-sql-explain",
            title = "Analizar plan de ejecución SQLite/SQL",
            commandText = "EXPLAIN QUERY PLAN SELECT * FROM table_name WHERE column = ?;",
            description = "Comprueba si la consulta está usando índices correctamente",
            category = SnippetCategory.SQL.name,
            isFavorite = false,
            usageCount = 1,
            updatedAtMillis = baseMillis - 80L
        ),
        CommandSnippetEntity(
            id = "snip-net-scan",
            title = "Descubrir dispositivos activos en red LAN",
            commandText = "nmap -sn 192.168.1.0/24",
            description = "Barrido rápido ICMP/ARP sin escaneo invasivo de puertos",
            category = SnippetCategory.REDES.name,
            isFavorite = false,
            usageCount = 2,
            updatedAtMillis = baseMillis - 90L
        )
    )
}
