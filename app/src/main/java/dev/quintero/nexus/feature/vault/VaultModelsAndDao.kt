package dev.quintero.nexus.feature.vault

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

enum class VaultCategory(
    val labelEs: String,
    val pluralLabelEs: String,
    val primaryHintEs: String,
    val secondaryHintEs: String
) {
    COMMAND(
        labelEs = "Comando",
        pluralLabelEs = "Comandos",
        primaryHintEs = "Comando o snippet (ej. ipcs -a, valgrind, git...)",
        secondaryHintEs = "Entorno o flags (ej. Linux Kernel / POSIX / gcc)"
    ),
    SSH_LAB(
        labelEs = "Lab / SSH",
        pluralLabelEs = "Lab / SSH",
        primaryHintEs = "Comando SSH, IP o contenedor (ej. ssh user@host -p 2222)",
        secondaryHintEs = "Host / Puerto / Máquina virtual"
    ),
    CREDENTIAL(
        labelEs = "Credencial",
        pluralLabelEs = "Credenciales",
        primaryHintEs = "Token, clave API o contraseña",
        secondaryHintEs = "Usuario, servicio o cabecera"
    ),
    LINK(
        labelEs = "Enlace",
        pluralLabelEs = "Enlaces",
        primaryHintEs = "URL (https://...)",
        secondaryHintEs = "Portal o descripción corta"
    ),
    NOTE(
        labelEs = "Nota segura",
        pluralLabelEs = "Notas",
        primaryHintEs = "Configuración, plantilla o bloque de texto",
        secondaryHintEs = "Referencia o contexto"
    );

    companion object {
        fun fromName(raw: String): VaultCategory =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: COMMAND
    }
}

@Entity(tableName = "vault_entries")
data class VaultEntryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val category: String = VaultCategory.COMMAND.name,
    val subjectTag: String = "SO",
    val payload: String,
    val secondaryValue: String = "",
    val notes: String = "",
    val isSecret: Boolean = false,
    val isPinned: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class VaultEntrySeedDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "title") val title: String,
    @param:Json(name = "category") val category: String = VaultCategory.COMMAND.name,
    @param:Json(name = "subjectTag") val subjectTag: String = "SO",
    @param:Json(name = "payload") val payload: String,
    @param:Json(name = "secondaryValue") val secondaryValue: String = "",
    @param:Json(name = "notes") val notes: String = "",
    @param:Json(name = "isSecret") val isSecret: Boolean = false,
    @param:Json(name = "isPinned") val isPinned: Boolean = false,
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class VaultSeedPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "exportedAt") val exportedAt: String = "",
    @param:Json(name = "entries") val entries: List<VaultEntrySeedDto> = emptyList()
)

fun VaultEntryEntity.toDto(): VaultEntrySeedDto = VaultEntrySeedDto(
    id = id,
    title = title,
    category = category,
    subjectTag = subjectTag,
    payload = payload,
    secondaryValue = secondaryValue,
    notes = notes,
    isSecret = isSecret,
    isPinned = isPinned,
    updatedAtMillis = updatedAtMillis
)

fun VaultEntrySeedDto.toEntity(): VaultEntryEntity = VaultEntryEntity(
    id = id,
    title = title,
    category = VaultCategory.fromName(category).name,
    subjectTag = subjectTag.trim().ifBlank { "GENERAL" }.uppercase(),
    payload = payload,
    secondaryValue = secondaryValue,
    notes = notes,
    isSecret = isSecret,
    isPinned = isPinned,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

@Dao
interface VaultDao {
    @Query("SELECT * FROM vault_entries ORDER BY isPinned DESC, updatedAtMillis DESC, title ASC")
    fun observeAll(): Flow<List<VaultEntryEntity>>

    @Query("SELECT * FROM vault_entries ORDER BY isPinned DESC, updatedAtMillis DESC, title ASC")
    suspend fun getAllOnce(): List<VaultEntryEntity>

    @Query("SELECT COUNT(*) FROM vault_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: VaultEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<VaultEntryEntity>)

    @Query("DELETE FROM vault_entries WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM vault_entries")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entries: List<VaultEntryEntity>) {
        deleteAll()
        if (entries.isNotEmpty()) upsertAll(entries)
    }
}

object VaultDomainHelper {

    fun maskPayload(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "••••••••"
        if (trimmed.length <= 6) return "••••••••"
        val prefix = trimmed.take(3)
        val suffix = trimmed.takeLast(2)
        return "$prefix••••••••••$suffix"
    }

    fun isLikelyWebUrl(raw: String): Boolean {
        val lower = raw.trim().lowercase()
        return lower.startsWith("https://") || lower.startsWith("http://")
    }

    fun filterEntries(
        entries: List<VaultEntryEntity>,
        categoryFilter: VaultCategory?,
        subjectFilter: String?,
        onlyPinned: Boolean,
        searchQuery: String
    ): List<VaultEntryEntity> {
        val q = searchQuery.trim().lowercase()
        return entries.filter { item ->
            val matchesCat = categoryFilter == null || item.category.equals(categoryFilter.name, ignoreCase = true)
            val matchesSubj = subjectFilter.isNullOrBlank() || item.subjectTag.equals(subjectFilter, ignoreCase = true)
            val matchesPin = !onlyPinned || item.isPinned
            val matchesQuery = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.subjectTag.lowercase().contains(q) ||
                item.payload.lowercase().contains(q) ||
                item.secondaryValue.lowercase().contains(q) ||
                item.notes.lowercase().contains(q)
            matchesCat && matchesSubj && matchesPin && matchesQuery
        }.sortedWith(
            compareByDescending<VaultEntryEntity> { it.isPinned }
                .thenByDescending { it.updatedAtMillis }
                .thenBy { it.title }
        )
    }
}
