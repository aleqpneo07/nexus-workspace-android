package dev.quintero.nexus.feature.finance

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class FinanceRepository(
    private val context: Context,
    private val dao: FinanceDao
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("nexus_finance_prefs", Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(FinanceSeedPayloadDto::class.java).indent("  ")

    val profileFlow: Flow<FinanceProfileEntity?> = dao.observeProfile()
    val expensesFlow: Flow<List<FinanceExpenseEntity>> = dao.observeExpenses()
    val subscriptionsFlow: Flow<List<FinanceSubscriptionEntity>> = dao.observeSubscriptions()

    suspend fun ensureSeededIfEmpty(todayIso: String = DateTimeHelper.todayIso()) {
        if (prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)) return
        if (dao.countExpenses() > 0 || dao.countSubscriptions() > 0) {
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
        val parsed = runCatching { payloadAdapter.fromJson(rawJson.trim()) }.getOrNull() ?: return 0
        dao.upsertProfile(parsed.profile.toEntity().copy(updatedAtMillis = 1L))

        val expEntities = parsed.expenses.mapIndexed { idx, dto ->
            dto.toEntity(todayIso).copy(
                updatedAtMillis = if (dto.updatedAtMillis > 0L) dto.updatedAtMillis else (idx + 1).toLong()
            )
        }
        if (expEntities.isNotEmpty()) dao.upsertExpenses(expEntities)

        val subEntities = parsed.subscriptions.mapIndexed { idx, dto ->
            dto.toEntity().copy(
                updatedAtMillis = if (dto.updatedAtMillis > 0L) dto.updatedAtMillis else (idx + 1).toLong()
            )
        }
        if (subEntities.isNotEmpty()) dao.upsertSubscriptions(subEntities)
        return expEntities.size + subEntities.size
    }

    suspend fun getProfileOrDefault(): FinanceProfileEntity =
        dao.getProfileOnce() ?: FinanceProfileEntity()

    suspend fun getAllExpensesOnce(): List<FinanceExpenseEntity> = dao.getAllExpensesOnce()

    suspend fun getAllSubscriptionsOnce(): List<FinanceSubscriptionEntity> = dao.getAllSubscriptionsOnce()

    suspend fun saveProfile(profile: FinanceProfileEntity) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.upsertProfile(profile)
    }

    suspend fun upsertExpense(expense: FinanceExpenseEntity) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.upsertExpense(expense)
    }

    suspend fun deleteExpense(id: String) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.deleteExpenseById(id)
    }

    suspend fun upsertSubscription(subscription: FinanceSubscriptionEntity) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.upsertSubscription(subscription)
    }

    suspend fun deleteSubscription(id: String) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.deleteSubscriptionById(id)
    }

    suspend fun replaceAllFromSync(
        profile: FinanceProfileEntity,
        expenses: List<FinanceExpenseEntity>,
        subscriptions: List<FinanceSubscriptionEntity>
    ) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.replaceAllFromSync(profile, expenses, subscriptions)
    }

    fun exportBackupJson(
        profile: FinanceProfileEntity,
        expenses: List<FinanceExpenseEntity>,
        subscriptions: List<FinanceSubscriptionEntity>
    ): String {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val payload = FinanceSeedPayloadDto(
            version = 1,
            exportedAt = nowIso,
            profile = profile.toDto(),
            expenses = expenses.map { it.toDto() },
            subscriptions = subscriptions.map { it.toDto() }
        )
        return payloadAdapter.toJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val cleaned = rawJson.trim().removePrefix("\uFEFF").trim()
        val parsed = payloadAdapter.fromJson(cleaned)
            ?: error("El archivo JSON no corresponde a un backup de Gastos y Suscripciones.")
        dao.upsertProfile(parsed.profile.toEntity())
        val expEntities = parsed.expenses
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }
            .map { it.toEntity() }
        val subEntities = parsed.subscriptions
            .filter { it.id.isNotBlank() && it.name.isNotBlank() }
            .map { it.toEntity() }
        if (expEntities.isNotEmpty()) dao.upsertExpenses(expEntities)
        if (subEntities.isNotEmpty()) dao.upsertSubscriptions(subEntities)
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        expEntities.size + subEntities.size
    }

    private fun readAssetOrNull(assetName: String): String? = runCatching {
        context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    companion object {
        private const val KEY_INITIAL_SEED_DONE = "finance_initial_seed_v1"
        private const val PERSONAL_SEED_ASSET = "finance.json"
        private const val DEMO_SEED_ASSET = "demo_finance.json"
    }
}
