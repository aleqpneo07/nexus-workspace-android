package dev.quintero.nexus.feature.exams

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class ExamRepository(
    private val context: Context,
    private val dao: ExamDao
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("nexus_exams_prefs", Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val seedAdapter = moshi.adapter(ExamSeedPayloadDto::class.java)
    private val backupAdapter = moshi.adapter(ExamBackupPayloadDto::class.java).indent("  ")
    private val stepsListType = Types.newParameterizedType(List::class.java, ExamStudyStepDto::class.java)
    private val stepsAdapter = moshi.adapter<List<ExamStudyStepDto>>(stepsListType)

    val entriesFlow: Flow<List<ExamDateEntity>> = dao.observeAll()

    suspend fun ensureSeededIfEmpty(todayIso: String = DateTimeHelper.todayIso()) {
        if (prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)) return
        if (dao.count() > 0) {
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
            return
        }

        val personalJson = readAssetOrNull(PERSONAL_SEED_ASSET)
        if (personalJson != null) {
            seedFromRawJson(personalJson, todayIso)
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
            return
        }

        val demoJson = readAssetOrNull(DEMO_SEED_ASSET)
        if (demoJson != null) {
            seedFromRawJson(demoJson, todayIso)
        }
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
    }

    suspend fun seedFromAssetForTest(assetName: String, todayIso: String): Int {
        val raw = readAssetOrNull(assetName) ?: return 0
        return seedFromRawJson(raw, todayIso)
    }

    private suspend fun seedFromRawJson(rawJson: String, todayIso: String): Int {
        val parsed = runCatching { seedAdapter.fromJson(rawJson.trim()) }.getOrNull() ?: return 0
        if (parsed.entries.isEmpty()) return 0
        val entities = parsed.entries.mapIndexed { idx, dto ->
            val resolvedDate = when {
                dto.dateIso.isNotBlank() -> dto.dateIso
                dto.daysFromToday != null -> DateTimeHelper.addDaysToIso(todayIso, dto.daysFromToday)
                else -> DateTimeHelper.addDaysToIso(todayIso, 7)
            }
            ExamDateEntity(
                id = dto.id,
                title = dto.title,
                subjectAbbr = dto.subjectAbbr,
                category = ExamCategory.fromName(dto.category).name,
                examType = dto.examType,
                dateIso = resolvedDate,
                timeHHmm = dto.timeHHmm.ifBlank { "09:00" },
                location = dto.location,
                notes = dto.notes,
                stepsJson = encodeSteps(dto.steps),
                isDone = dto.isDone,
                grade = dto.grade,
                updatedAtMillis = (idx + 1).toLong()
            )
        }
        dao.upsertAll(entities)
        return entities.size
    }

    fun decodeSteps(stepsJson: String): List<ExamStudyStepDto> {
        if (stepsJson.isBlank() || stepsJson == "[]") return emptyList()
        return runCatching { stepsAdapter.fromJson(stepsJson).orEmpty() }.getOrDefault(emptyList())
    }

    fun encodeSteps(steps: List<ExamStudyStepDto>): String =
        runCatching { stepsAdapter.toJson(steps) }.getOrDefault("[]")

    suspend fun getAllOnce(): List<ExamDateEntity> = dao.getAllOnce()

    suspend fun upsertEntry(entry: ExamDateEntity) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.upsert(entry)
    }

    suspend fun deleteEntry(id: String) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.deleteById(id)
    }

    suspend fun replaceAllFromSync(entries: List<ExamDateEntity>) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.replaceAll(entries)
    }

    fun exportBackupJson(entries: List<ExamDateEntity>): String {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val payload = ExamBackupPayloadDto(
            version = 1,
            exportedAt = nowIso,
            entries = entries.sortedBy { it.dateIso }.map { it.toBackupDto() }
        )
        return backupAdapter.toJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val cleaned = rawJson.trim().removePrefix("\uFEFF").trim()
        val parsed = backupAdapter.fromJson(cleaned)
            ?: error("El archivo JSON no corresponde a un backup de Fechas / Exámenes.")
        val entities = parsed.entries
            .filter { it.id.isNotBlank() && it.title.isNotBlank() && it.dateIso.isNotBlank() }
            .map { it.toEntity() }
        dao.upsertAll(entities)
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        entities.size
    }

    private fun readAssetOrNull(assetName: String): String? = runCatching {
        context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    companion object {
        private const val KEY_INITIAL_SEED_DONE = "exams_initial_seed_v1"
        private const val PERSONAL_SEED_ASSET = "exams.json"
        private const val DEMO_SEED_ASSET = "demo_exams.json"
    }
}
