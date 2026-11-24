package dev.quintero.nexus.feature.finance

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
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import kotlin.math.roundToInt

enum class FinanceCategory(val labelEs: String, val shortEs: String) {
    SUPERMERCADO("Supermercado y Nutrición", "Súper"),
    UNIVERSIDAD("Universidad y Material", "Universidad"),
    DEPORTE("Gimnasio y Suplementos", "Deporte"),
    SUSCRIPCIONES("Suscripciones Digitales", "Suscripciones"),
    TRANSPORTE("Transporte y Movilidad", "Transporte"),
    OCIO("Ocio y Salidas", "Ocio"),
    OTROS("Otros Gastos", "Otros");

    companion object {
        fun fromName(raw: String): FinanceCategory =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OTROS
    }
}

enum class SubscriptionBillingCycle(val labelEs: String, val shortSuffix: String) {
    MENSUAL("Mensual", "/mes"),
    ANUAL("Anual", "/año");

    companion object {
        fun fromName(raw: String): SubscriptionBillingCycle =
            entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: MENSUAL
    }
}

enum class FinanceTab(val labelEs: String) {
    EXPENSES("Gastos del mes"),
    SUBSCRIPTIONS("Suscripciones"),
    BREAKDOWN("Desglose")
}

@Entity(tableName = "finance_profile")
data class FinanceProfileEntity(
    @PrimaryKey val id: String = "primary",
    val monthlyBudgetEuros: Double = 450.0,
    val savingsGoalEuros: Double = 100.0,
    val currencySymbol: String = "€",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_expenses")
data class FinanceExpenseEntity(
    @PrimaryKey val id: String,
    val title: String,
    val amountEuros: Double,
    val category: String = FinanceCategory.SUPERMERCADO.name,
    val dateIso: String,
    val paymentMethod: String = "Tarjeta",
    val notes: String = "",
    val isSubscriptionCharge: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "finance_subscriptions")
data class FinanceSubscriptionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val amountEuros: Double,
    val billingCycle: String = SubscriptionBillingCycle.MENSUAL.name,
    val billingDayOfMonth: Int = 1,
    val category: String = FinanceCategory.SUSCRIPCIONES.name,
    val isActive: Boolean = true,
    val notes: String = "",
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class FinanceProfileDto(
    @param:Json(name = "monthlyBudgetEuros") val monthlyBudgetEuros: Double = 450.0,
    @param:Json(name = "savingsGoalEuros") val savingsGoalEuros: Double = 100.0,
    @param:Json(name = "currencySymbol") val currencySymbol: String = "€",
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class FinanceExpenseDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "title") val title: String,
    @param:Json(name = "amountEuros") val amountEuros: Double,
    @param:Json(name = "category") val category: String = FinanceCategory.SUPERMERCADO.name,
    @param:Json(name = "dateIso") val dateIso: String,
    @param:Json(name = "paymentMethod") val paymentMethod: String = "Tarjeta",
    @param:Json(name = "notes") val notes: String = "",
    @param:Json(name = "isSubscriptionCharge") val isSubscriptionCharge: Boolean = false,
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class FinanceSubscriptionDto(
    @param:Json(name = "id") val id: String,
    @param:Json(name = "name") val name: String,
    @param:Json(name = "amountEuros") val amountEuros: Double,
    @param:Json(name = "billingCycle") val billingCycle: String = SubscriptionBillingCycle.MENSUAL.name,
    @param:Json(name = "billingDayOfMonth") val billingDayOfMonth: Int = 1,
    @param:Json(name = "category") val category: String = FinanceCategory.SUSCRIPCIONES.name,
    @param:Json(name = "isActive") val isActive: Boolean = true,
    @param:Json(name = "notes") val notes: String = "",
    @param:Json(name = "updatedAtMillis") val updatedAtMillis: Long = 0L
)

@JsonClass(generateAdapter = true)
data class FinanceSeedPayloadDto(
    @param:Json(name = "version") val version: Int = 1,
    @param:Json(name = "exportedAt") val exportedAt: String = "",
    @param:Json(name = "profile") val profile: FinanceProfileDto = FinanceProfileDto(),
    @param:Json(name = "expenses") val expenses: List<FinanceExpenseDto> = emptyList(),
    @param:Json(name = "subscriptions") val subscriptions: List<FinanceSubscriptionDto> = emptyList()
)

fun FinanceProfileEntity.toDto(): FinanceProfileDto = FinanceProfileDto(
    monthlyBudgetEuros = monthlyBudgetEuros,
    savingsGoalEuros = savingsGoalEuros,
    currencySymbol = currencySymbol,
    updatedAtMillis = updatedAtMillis
)

fun FinanceProfileDto.toEntity(): FinanceProfileEntity = FinanceProfileEntity(
    id = "primary",
    monthlyBudgetEuros = monthlyBudgetEuros.coerceAtLeast(10.0),
    savingsGoalEuros = savingsGoalEuros.coerceAtLeast(0.0),
    currencySymbol = currencySymbol.ifBlank { "€" },
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

fun FinanceExpenseEntity.toDto(): FinanceExpenseDto = FinanceExpenseDto(
    id = id,
    title = title,
    amountEuros = amountEuros,
    category = category,
    dateIso = dateIso,
    paymentMethod = paymentMethod,
    notes = notes,
    isSubscriptionCharge = isSubscriptionCharge,
    updatedAtMillis = updatedAtMillis
)

fun FinanceExpenseDto.toEntity(todayIso: String = DateTimeHelper.todayIso()): FinanceExpenseEntity =
    FinanceExpenseEntity(
        id = id,
        title = title,
        amountEuros = amountEuros.coerceAtLeast(0.0),
        category = FinanceCategory.fromName(category).name,
        dateIso = if (dateIso.equals("TODAY", ignoreCase = true) || dateIso.isBlank()) todayIso else dateIso,
        paymentMethod = paymentMethod.ifBlank { "Tarjeta" },
        notes = notes,
        isSubscriptionCharge = isSubscriptionCharge,
        updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
    )

fun FinanceSubscriptionEntity.toDto(): FinanceSubscriptionDto = FinanceSubscriptionDto(
    id = id,
    name = name,
    amountEuros = amountEuros,
    billingCycle = billingCycle,
    billingDayOfMonth = billingDayOfMonth,
    category = category,
    isActive = isActive,
    notes = notes,
    updatedAtMillis = updatedAtMillis
)

fun FinanceSubscriptionDto.toEntity(): FinanceSubscriptionEntity = FinanceSubscriptionEntity(
    id = id,
    name = name,
    amountEuros = amountEuros.coerceAtLeast(0.0),
    billingCycle = SubscriptionBillingCycle.fromName(billingCycle).name,
    billingDayOfMonth = billingDayOfMonth.coerceIn(1, 31),
    category = FinanceCategory.fromName(category).name,
    isActive = isActive,
    notes = notes,
    updatedAtMillis = if (updatedAtMillis > 0L) updatedAtMillis else System.currentTimeMillis()
)

data class CategorySpendSummary(
    val category: FinanceCategory,
    val amountEuros: Double,
    val sharePercent: Int,
    val transactionsCount: Int
)

@Dao
interface FinanceDao {
    @Query("SELECT * FROM finance_profile WHERE id = 'primary' LIMIT 1")
    fun observeProfile(): Flow<FinanceProfileEntity?>

    @Query("SELECT * FROM finance_profile WHERE id = 'primary' LIMIT 1")
    suspend fun getProfileOnce(): FinanceProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: FinanceProfileEntity)

    @Query("SELECT * FROM finance_expenses ORDER BY dateIso DESC, updatedAtMillis DESC")
    fun observeExpenses(): Flow<List<FinanceExpenseEntity>>

    @Query("SELECT * FROM finance_expenses ORDER BY dateIso DESC, updatedAtMillis DESC")
    suspend fun getAllExpensesOnce(): List<FinanceExpenseEntity>

    @Query("SELECT COUNT(*) FROM finance_expenses")
    suspend fun countExpenses(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpense(expense: FinanceExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpenses(expenses: List<FinanceExpenseEntity>)

    @Query("DELETE FROM finance_expenses WHERE id = :id")
    suspend fun deleteExpenseById(id: String)

    @Query("DELETE FROM finance_expenses")
    suspend fun deleteAllExpenses()

    @Query("SELECT * FROM finance_subscriptions ORDER BY isActive DESC, billingDayOfMonth ASC, name ASC")
    fun observeSubscriptions(): Flow<List<FinanceSubscriptionEntity>>

    @Query("SELECT * FROM finance_subscriptions ORDER BY isActive DESC, billingDayOfMonth ASC, name ASC")
    suspend fun getAllSubscriptionsOnce(): List<FinanceSubscriptionEntity>

    @Query("SELECT COUNT(*) FROM finance_subscriptions")
    suspend fun countSubscriptions(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscription(subscription: FinanceSubscriptionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubscriptions(subscriptions: List<FinanceSubscriptionEntity>)

    @Query("DELETE FROM finance_subscriptions WHERE id = :id")
    suspend fun deleteSubscriptionById(id: String)

    @Query("DELETE FROM finance_subscriptions")
    suspend fun deleteAllSubscriptions()

    @Transaction
    suspend fun replaceAllFromSync(
        profile: FinanceProfileEntity,
        expenses: List<FinanceExpenseEntity>,
        subscriptions: List<FinanceSubscriptionEntity>
    ) {
        upsertProfile(profile)
        deleteAllExpenses()
        if (expenses.isNotEmpty()) upsertExpenses(expenses)
        deleteAllSubscriptions()
        if (subscriptions.isNotEmpty()) upsertSubscriptions(subscriptions)
    }
}

object FinanceDomainHelper {

    fun formatEuros(amount: Double, symbol: String = "€"): String {
        val formatted = String.format(Locale("es", "ES"), "%.2f", amount)
        return "$formatted $symbol"
    }

    fun monthlyEquivalent(sub: FinanceSubscriptionEntity): Double {
        if (!sub.isActive) return 0.0
        return when (SubscriptionBillingCycle.fromName(sub.billingCycle)) {
            SubscriptionBillingCycle.MENSUAL -> sub.amountEuros
            SubscriptionBillingCycle.ANUAL -> sub.amountEuros / 12.0
        }
    }

    fun computeFixedMonthlyTotal(subscriptions: List<FinanceSubscriptionEntity>): Double =
        subscriptions.sumOf { monthlyEquivalent(it) }

    fun filterExpensesForYearMonth(
        expenses: List<FinanceExpenseEntity>,
        yearMonthPrefix: String
    ): List<FinanceExpenseEntity> =
        expenses.filter { it.dateIso.startsWith(yearMonthPrefix) }

    fun daysUntilNextRenewal(todayIso: String, billingDayOfMonth: Int): Int {
        val today = runCatching { LocalDate.parse(todayIso) }.getOrElse { LocalDate.now() }
        val ym = YearMonth.from(today)
        val clampedCurrentDay = billingDayOfMonth.coerceIn(1, ym.lengthOfMonth())
        val thisMonthDate = today.withDayOfMonth(clampedCurrentDay)
        val nextDate = if (!thisMonthDate.isBefore(today)) {
            thisMonthDate
        } else {
            val nextYm = ym.plusMonths(1)
            nextYm.atDay(billingDayOfMonth.coerceIn(1, nextYm.lengthOfMonth()))
        }
        return DateTimeHelper.daysBetweenIso(today.toString(), nextDate.toString())
    }

    fun computeCategoryBreakdown(
        monthExpenses: List<FinanceExpenseEntity>,
        activeSubscriptions: List<FinanceSubscriptionEntity>
    ): List<CategorySpendSummary> {
        val totalsByCat = mutableMapOf<FinanceCategory, Double>()
        val countsByCat = mutableMapOf<FinanceCategory, Int>()

        monthExpenses.forEach { exp ->
            val cat = FinanceCategory.fromName(exp.category)
            totalsByCat[cat] = (totalsByCat[cat] ?: 0.0) + exp.amountEuros
            countsByCat[cat] = (countsByCat[cat] ?: 0) + 1
        }

        activeSubscriptions.filter { it.isActive }.forEach { sub ->
            val cat = FinanceCategory.fromName(sub.category)
            totalsByCat[cat] = (totalsByCat[cat] ?: 0.0) + monthlyEquivalent(sub)
            countsByCat[cat] = (countsByCat[cat] ?: 0) + 1
        }

        val grandTotal = totalsByCat.values.sum()
        if (grandTotal <= 0.0) return emptyList()

        return totalsByCat.entries
            .filter { it.value > 0.0 }
            .sortedByDescending { it.value }
            .map { (cat, sum) ->
                CategorySpendSummary(
                    category = cat,
                    amountEuros = sum,
                    sharePercent = ((sum / grandTotal) * 100.0).roundToInt().coerceIn(1, 100),
                    transactionsCount = countsByCat[cat] ?: 0
                )
            }
    }

    fun shiftYearMonth(yearMonthPrefix: String, deltaMonths: Long): String {
        val parsed = runCatching { YearMonth.parse(yearMonthPrefix) }.getOrElse { YearMonth.now() }
        return parsed.plusMonths(deltaMonths).toString()
    }

    fun formatYearMonthEs(yearMonthPrefix: String): String {
        val iso = "$yearMonthPrefix-01"
        return DateTimeHelper.formatMonthYearEs(iso).replaceFirstChar { it.uppercaseChar() }
    }
}
