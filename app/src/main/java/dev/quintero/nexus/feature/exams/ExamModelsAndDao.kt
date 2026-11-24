package dev.quintero.nexus.feature.exams

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.flow.Flow
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ExamCategory(val labelEs: String, val pluralLabelEs: String) {
    EXAMEN("Examen", "Exámenes"),
    PARCIAL("Parcial", "Parciales"),
    ENTREGA("Entrega", "Entregas"),
    GENERAL("Fecha clave", "Fechas clave");

    companion object {
        fun fromName(value: String): ExamCategory =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: EXAMEN
    }
}

enum class ExamUrgencyTier {
    DONE,
    OVERDUE,
    URGENT,
    SOON,
    CALM
}

@JsonClass(generateAdapter = true)
data class ExamStudyStepDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "phase") val phase: Int = 1,
    @param:Json(name = "text") val text: String,
    @param:Json(name = "done") val done: Boolean = false
)

@Entity(tableName = "exam_dates")
data class ExamDateEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subjectAbbr: String = "",
    val category: String = ExamCategory.EXAMEN.name,
    val examType: String = "Teórico / Práctico",
    val dateIso: String,
    val timeHHmm: String = "09:00",
    val location: String = "",
    val notes: String = "",
    val stepsJson: String = "[]",
    val isDone: Boolean = false,
    val grade: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class ExamDateSeedDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "title") val title: String,
    @param:Json(name = "subjectAbbr") val subjectAbbr: String = "",
    @param:Json(name = "category") val category: String = ExamCategory.EXAMEN.name,
    @param:Json(name = "examType") val examType: String = "Teórico / Práctico",
    @param:Json(name = "daysFromToday") val daysFromToday: Int? = null,
    @param:Json(name = "dateIso") val dateIso: String = "",
    @param:Json(name = "timeHHmm") val timeHHmm: String = "09:00",
    @param:Json(name = "location") val location: String = "",
    @param:Json(name = "notes") val notes: String = "",
    @param:Json(name = "steps") val steps: List<ExamStudyStepDto> = emptyList(),
    @param:Json(name = "isDone") val isDone: Boolean = false,
    @param:Json(name = "grade") val grade: String = ""
)

@JsonClass(generateAdapter = true)
data class ExamSeedPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "entries") val entries: List<ExamDateSeedDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ExamDateBackupDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "title") val title: String,
    @param:Json(name = "subjectAbbr") val subjectAbbr: String = "",
    @param:Json(name = "category") val category: String = ExamCategory.EXAMEN.name,
    @param:Json(name = "examType") val examType: String = "Teórico / Práctico",
    @param:Json(name = "dateIso") val dateIso: String,
    @param:Json(name = "timeHHmm") val timeHHmm: String = "09:00",
    @param:Json(name = "location") val location: String = "",
    @param:Json(name = "notes") val notes: String = "",
    @param:Json(name = "stepsJson") val stepsJson: String = "[]",
    @param:Json(name = "isDone") val isDone: Boolean = false,
    @param:Json(name = "grade") val grade: String = "",
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class ExamBackupPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "exportedAt") val exportedAt: String = "",
    @param:Json(name = "entries") val entries: List<ExamDateBackupDto> = emptyList()
)

fun ExamDateEntity.toBackupDto(): ExamDateBackupDto = ExamDateBackupDto(
    id = id,
    title = title,
    subjectAbbr = subjectAbbr,
    category = category,
    examType = examType,
    dateIso = dateIso,
    timeHHmm = timeHHmm,
    location = location,
    notes = notes,
    stepsJson = stepsJson,
    isDone = isDone,
    grade = grade,
    updatedAtMillis = updatedAtMillis
)

fun ExamDateBackupDto.toEntity(): ExamDateEntity = ExamDateEntity(
    id = id,
    title = title,
    subjectAbbr = subjectAbbr,
    category = category,
    examType = examType,
    dateIso = dateIso,
    timeHHmm = timeHHmm,
    location = location,
    notes = notes,
    stepsJson = stepsJson,
    isDone = isDone,
    grade = grade,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

@Dao
interface ExamDao {
    @Query("SELECT * FROM exam_dates ORDER BY isDone ASC, dateIso ASC, timeHHmm ASC")
    fun observeAll(): Flow<List<ExamDateEntity>>

    @Query("SELECT * FROM exam_dates ORDER BY dateIso ASC, timeHHmm ASC")
    suspend fun getAllOnce(): List<ExamDateEntity>

    @Query("SELECT COUNT(*) FROM exam_dates")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: ExamDateEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<ExamDateEntity>)

    @Query("DELETE FROM exam_dates WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM exam_dates")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(entries: List<ExamDateEntity>) {
        deleteAll()
        if (entries.isNotEmpty()) upsertAll(entries)
    }
}

object ExamDomainHelper {

    fun daysRemaining(fromDateIso: String, targetDateIso: String): Int =
        DateTimeHelper.daysBetweenIso(fromDateIso, targetDateIso)

    fun resolveUrgency(daysLeft: Int, isDone: Boolean): ExamUrgencyTier = when {
        isDone -> ExamUrgencyTier.DONE
        daysLeft < 0 -> ExamUrgencyTier.OVERDUE
        daysLeft <= 7 -> ExamUrgencyTier.URGENT
        daysLeft <= 15 -> ExamUrgencyTier.SOON
        else -> ExamUrgencyTier.CALM
    }

    fun formatCountdownMain(daysLeft: Int, isDone: Boolean, grade: String): Pair<String, String> = when {
        isDone -> grade.trim().ifBlank { "OK" } to "SUPERADO"
        daysLeft < 0 -> "${abs(daysLeft)}d" to "PASADO"
        daysLeft == 0 -> "HOY" to "DÍA CLAVE"
        daysLeft == 1 -> "1" to "DÍA"
        else -> daysLeft.toString() to "DÍAS"
    }

    fun computePrepPercent(steps: List<ExamStudyStepDto>): Int {
        if (steps.isEmpty()) return 0
        val completed = steps.count { it.done }
        return ((completed.toDouble() / steps.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }

    fun generateRoadmapFromTopics(rawTopicsCsv: String, nowMillis: Long): List<ExamStudyStepDto> {
        val topics = rawTopicsCsv
            .split(",", ";", "\n")
            .map { it.trim() }
            .filter { it.isNotBlank() }
        if (topics.isEmpty()) return emptyList()

        val result = mutableListOf<ExamStudyStepDto>()
        topics.forEachIndexed { idx, topic ->
            result += ExamStudyStepDto(
                id = "st-p1-$nowMillis-$idx",
                phase = 1,
                text = "Comprender y esquematizar: $topic",
                done = false
            )
        }
        topics.forEachIndexed { idx, topic ->
            result += ExamStudyStepDto(
                id = "st-p2-$nowMillis-$idx",
                phase = 2,
                text = "Practicar sin apuntes: $topic",
                done = false
            )
        }
        result += ExamStudyStepDto(
            id = "st-p3-$nowMillis",
            phase = 3,
            text = "Simulacro completo con tiempo real",
            done = false
        )
        return result
    }
}
