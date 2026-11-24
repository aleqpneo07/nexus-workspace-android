package dev.quintero.nexus.feature.finance

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.core.util.DateTimeHelper
import dev.quintero.nexus.sync.MisCosasCloudSyncManager
import dev.quintero.nexus.sync.SyncModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class ExpenseEditorDraft(
    val editingId: String? = null,
    val title: String = "",
    val amountInput: String = "",
    val category: FinanceCategory = FinanceCategory.SUPERMERCADO,
    val dateIso: String = DateTimeHelper.todayIso(),
    val paymentMethod: String = "Tarjeta",
    val notes: String = ""
)

data class SubscriptionEditorDraft(
    val editingId: String? = null,
    val name: String = "",
    val amountInput: String = "",
    val billingCycle: SubscriptionBillingCycle = SubscriptionBillingCycle.MENSUAL,
    val billingDayInput: String = "1",
    val category: FinanceCategory = FinanceCategory.SUSCRIPCIONES,
    val isActive: Boolean = true,
    val notes: String = ""
)

private data class FinanceControlsState(
    val todayIso: String = DateTimeHelper.todayIso(),
    val selectedYearMonth: String = DateTimeHelper.todayIso().take(7),
    val activeTab: FinanceTab = FinanceTab.EXPENSES,
    val selectedCategoryFilter: FinanceCategory? = null,
    val expenseDraft: ExpenseEditorDraft? = null,
    val subscriptionDraft: SubscriptionEditorDraft? = null,
    val showBudgetDialog: Boolean = false,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

data class FinanceUiState(
    val todayIso: String = DateTimeHelper.todayIso(),
    val selectedYearMonth: String = DateTimeHelper.todayIso().take(7),
    val selectedMonthLabelEs: String = "",
    val activeTab: FinanceTab = FinanceTab.EXPENSES,
    val selectedCategoryFilter: FinanceCategory? = null,
    val profile: FinanceProfileEntity = FinanceProfileEntity(),
    val allExpenses: List<FinanceExpenseEntity> = emptyList(),
    val monthExpenses: List<FinanceExpenseEntity> = emptyList(),
    val visibleMonthExpenses: List<FinanceExpenseEntity> = emptyList(),
    val subscriptions: List<FinanceSubscriptionEntity> = emptyList(),
    val categoryBreakdown: List<CategorySpendSummary> = emptyList(),
    val variableMonthSpentEuros: Double = 0.0,
    val fixedSubscriptionsMonthlyEuros: Double = 0.0,
    val totalCommittedMonthEuros: Double = 0.0,
    val remainingBudgetEuros: Double = 450.0,
    val budgetUsedPercent: Int = 0,
    val activeSubscriptionsCount: Int = 0,
    val expenseDraft: ExpenseEditorDraft? = null,
    val subscriptionDraft: SubscriptionEditorDraft? = null,
    val showBudgetDialog: Boolean = false,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexusDatabase.getInstance(application)
    private val repo = FinanceRepository(application, db.financeDao())
    private val syncManager = MisCosasCloudSyncManager.getInstance(application)

    private val controlsFlow = MutableStateFlow(FinanceControlsState())

    val uiState: StateFlow<FinanceUiState> = combine(
        repo.profileFlow,
        repo.expensesFlow,
        repo.subscriptionsFlow,
        controlsFlow
    ) { profileEntity, allExpenses, subscriptions, ctrl ->
        val profile = profileEntity ?: FinanceProfileEntity()
        val monthExpenses = FinanceDomainHelper.filterExpensesForYearMonth(
            expenses = allExpenses,
            yearMonthPrefix = ctrl.selectedYearMonth
        )
        val visibleExpenses = if (ctrl.selectedCategoryFilter == null) {
            monthExpenses
        } else {
            monthExpenses.filter { it.category.equals(ctrl.selectedCategoryFilter.name, ignoreCase = true) }
        }

        val variableSpent = monthExpenses.sumOf { it.amountEuros }
        val fixedMonthly = FinanceDomainHelper.computeFixedMonthlyTotal(subscriptions)
        val totalCommitted = variableSpent + fixedMonthly
        val budget = profile.monthlyBudgetEuros.coerceAtLeast(10.0)
        val remaining = budget - totalCommitted
        val usedPct = ((totalCommitted / budget) * 100.0).toInt().coerceIn(0, 999)

        val breakdown = FinanceDomainHelper.computeCategoryBreakdown(
            monthExpenses = monthExpenses,
            activeSubscriptions = subscriptions
        )

        FinanceUiState(
            todayIso = ctrl.todayIso,
            selectedYearMonth = ctrl.selectedYearMonth,
            selectedMonthLabelEs = FinanceDomainHelper.formatYearMonthEs(ctrl.selectedYearMonth),
            activeTab = ctrl.activeTab,
            selectedCategoryFilter = ctrl.selectedCategoryFilter,
            profile = profile,
            allExpenses = allExpenses,
            monthExpenses = monthExpenses,
            visibleMonthExpenses = visibleExpenses,
            subscriptions = subscriptions,
            categoryBreakdown = breakdown,
            variableMonthSpentEuros = variableSpent,
            fixedSubscriptionsMonthlyEuros = fixedMonthly,
            totalCommittedMonthEuros = totalCommitted,
            remainingBudgetEuros = remaining,
            budgetUsedPercent = usedPct,
            activeSubscriptionsCount = subscriptions.count { it.isActive },
            expenseDraft = ctrl.expenseDraft,
            subscriptionDraft = ctrl.subscriptionDraft,
            showBudgetDialog = ctrl.showBudgetDialog,
            showBackupDialog = ctrl.showBackupDialog,
            toastMessage = ctrl.toastMessage,
            toastPositive = ctrl.toastPositive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeededIfEmpty()
        }
    }

    fun refreshTodayDateIfNeeded() {
        val nowIso = DateTimeHelper.todayIso()
        controlsFlow.update { st ->
            if (st.todayIso != nowIso) {
                st.copy(todayIso = nowIso)
            } else {
                st
            }
        }
    }

    fun selectTab(tab: FinanceTab) {
        controlsFlow.update { it.copy(activeTab = tab) }
    }

    fun selectCategoryFilter(category: FinanceCategory?) {
        controlsFlow.update {
            it.copy(selectedCategoryFilter = if (it.selectedCategoryFilter == category) null else category)
        }
    }

    fun shiftMonth(deltaMonths: Long) {
        controlsFlow.update {
            it.copy(selectedYearMonth = FinanceDomainHelper.shiftYearMonth(it.selectedYearMonth, deltaMonths))
        }
    }

    fun resetToCurrentMonth() {
        controlsFlow.update {
            it.copy(selectedYearMonth = DateTimeHelper.todayIso().take(7))
        }
    }

    fun openNewExpenseEditor() {
        val defaultDate = if (controlsFlow.value.selectedYearMonth == DateTimeHelper.todayIso().take(7)) {
            DateTimeHelper.todayIso()
        } else {
            "${controlsFlow.value.selectedYearMonth}-01"
        }
        controlsFlow.update {
            it.copy(
                expenseDraft = ExpenseEditorDraft(
                    category = it.selectedCategoryFilter ?: FinanceCategory.SUPERMERCADO,
                    dateIso = defaultDate
                )
            )
        }
    }

    fun openEditExpenseEditor(expense: FinanceExpenseEntity) {
        controlsFlow.update {
            it.copy(
                expenseDraft = ExpenseEditorDraft(
                    editingId = expense.id,
                    title = expense.title,
                    amountInput = String.format(java.util.Locale.US, "%.2f", expense.amountEuros),
                    category = FinanceCategory.fromName(expense.category),
                    dateIso = expense.dateIso,
                    paymentMethod = expense.paymentMethod,
                    notes = expense.notes
                )
            )
        }
    }

    fun updateExpenseDraft(transform: (ExpenseEditorDraft) -> ExpenseEditorDraft) {
        controlsFlow.update { st ->
            st.copy(expenseDraft = st.expenseDraft?.let(transform))
        }
    }

    fun dismissExpenseEditor() {
        controlsFlow.update { it.copy(expenseDraft = null) }
    }

    fun saveExpenseDraft() {
        val draft = controlsFlow.value.expenseDraft ?: return
        val cleanTitle = draft.title.trim()
        val parsedAmount = draft.amountInput.replace(',', '.').trim().toDoubleOrNull()
        if (cleanTitle.isBlank() || parsedAmount == null || parsedAmount <= 0.0) {
            showToast("Introduce concepto e importe válido (> 0 €)", positive = false)
            return
        }
        val entity = FinanceExpenseEntity(
            id = draft.editingId ?: "exp-${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            amountEuros = parsedAmount,
            category = draft.category.name,
            dateIso = draft.dateIso.ifBlank { DateTimeHelper.todayIso() },
            paymentMethod = draft.paymentMethod.trim().ifBlank { "Tarjeta" },
            notes = draft.notes.trim(),
            isSubscriptionCharge = false,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.upsertExpense(entity)
            controlsFlow.update {
                it.copy(
                    expenseDraft = null,
                    toastMessage = if (draft.editingId == null) "Gasto registrado" else "Gasto actualizado",
                    toastPositive = true
                )
            }
            syncManager.notifyLocalMutation(SyncModule.FINANZAS)
        }
    }

    fun deleteExpense(id: String) {
        viewModelScope.launch {
            repo.deleteExpense(id)
            syncManager.markFinanceItemDeleted(id)
            controlsFlow.update {
                it.copy(
                    expenseDraft = null,
                    toastMessage = "Gasto eliminado",
                    toastPositive = true
                )
            }
        }
    }

    fun openNewSubscriptionEditor() {
        controlsFlow.update {
            it.copy(subscriptionDraft = SubscriptionEditorDraft())
        }
    }

    fun openEditSubscriptionEditor(subscription: FinanceSubscriptionEntity) {
        controlsFlow.update {
            it.copy(
                subscriptionDraft = SubscriptionEditorDraft(
                    editingId = subscription.id,
                    name = subscription.name,
                    amountInput = String.format(java.util.Locale.US, "%.2f", subscription.amountEuros),
                    billingCycle = SubscriptionBillingCycle.fromName(subscription.billingCycle),
                    billingDayInput = subscription.billingDayOfMonth.toString(),
                    category = FinanceCategory.fromName(subscription.category),
                    isActive = subscription.isActive,
                    notes = subscription.notes
                )
            )
        }
    }

    fun updateSubscriptionDraft(transform: (SubscriptionEditorDraft) -> SubscriptionEditorDraft) {
        controlsFlow.update { st ->
            st.copy(subscriptionDraft = st.subscriptionDraft?.let(transform))
        }
    }

    fun dismissSubscriptionEditor() {
        controlsFlow.update { it.copy(subscriptionDraft = null) }
    }

    fun saveSubscriptionDraft() {
        val draft = controlsFlow.value.subscriptionDraft ?: return
        val cleanName = draft.name.trim()
        val parsedAmount = draft.amountInput.replace(',', '.').trim().toDoubleOrNull()
        val billingDay = (draft.billingDayInput.trim().toIntOrNull() ?: 1).coerceIn(1, 31)
        if (cleanName.isBlank() || parsedAmount == null || parsedAmount <= 0.0) {
            showToast("Introduce nombre y cuota válida (> 0 €)", positive = false)
            return
        }
        val entity = FinanceSubscriptionEntity(
            id = draft.editingId ?: "sub-${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            amountEuros = parsedAmount,
            billingCycle = draft.billingCycle.name,
            billingDayOfMonth = billingDay,
            category = draft.category.name,
            isActive = draft.isActive,
            notes = draft.notes.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.upsertSubscription(entity)
            controlsFlow.update {
                it.copy(
                    subscriptionDraft = null,
                    toastMessage = if (draft.editingId == null) "Suscripción añadida" else "Suscripción actualizada",
                    toastPositive = true
                )
            }
            syncManager.notifyLocalMutation(SyncModule.FINANZAS)
        }
    }

    fun toggleSubscriptionActive(subscription: FinanceSubscriptionEntity) {
        viewModelScope.launch {
            repo.upsertSubscription(
                subscription.copy(
                    isActive = !subscription.isActive,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            syncManager.notifyLocalMutation(SyncModule.FINANZAS)
        }
    }

    fun deleteSubscription(id: String) {
        viewModelScope.launch {
            repo.deleteSubscription(id)
            syncManager.markFinanceItemDeleted(id)
            controlsFlow.update {
                it.copy(
                    subscriptionDraft = null,
                    toastMessage = "Suscripción eliminada",
                    toastPositive = true
                )
            }
        }
    }

    fun openBudgetDialog() {
        controlsFlow.update { it.copy(showBudgetDialog = true) }
    }

    fun dismissBudgetDialog() {
        controlsFlow.update { it.copy(showBudgetDialog = false) }
    }

    fun saveMonthlyBudget(monthlyBudgetInput: String, savingsGoalInput: String) {
        val budget = monthlyBudgetInput.replace(',', '.').trim().toDoubleOrNull()
        val savings = savingsGoalInput.replace(',', '.').trim().toDoubleOrNull() ?: 0.0
        if (budget == null || budget < 10.0) {
            showToast("Introduce un presupuesto mensual válido", positive = false)
            return
        }
        viewModelScope.launch {
            val current = repo.getProfileOrDefault()
            repo.saveProfile(
                current.copy(
                    monthlyBudgetEuros = budget,
                    savingsGoalEuros = savings.coerceAtLeast(0.0),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            controlsFlow.update {
                it.copy(
                    showBudgetDialog = false,
                    toastMessage = "Presupuesto mensual actualizado",
                    toastPositive = true
                )
            }
            syncManager.notifyLocalMutation(SyncModule.FINANZAS)
        }
    }

    fun openBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = true) }
    }

    fun dismissBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = false) }
    }

    fun exportBackupJson(): String = repo.exportBackupJson(
        profile = uiState.value.profile,
        expenses = uiState.value.allExpenses,
        subscriptions = uiState.value.subscriptions
    )

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repo.importBackupJson(rawJson)
                .onSuccess { count ->
                    controlsFlow.update {
                        it.copy(
                            showBackupDialog = false,
                            toastMessage = "Importados $count registros financieros",
                            toastPositive = true
                        )
                    }
                    syncManager.notifyLocalMutation(SyncModule.FINANZAS)
                }
                .onFailure { err ->
                    showToast(err.message ?: "Error al importar backup", positive = false)
                }
        }
    }

    fun showToast(message: String, positive: Boolean = true) {
        controlsFlow.update { it.copy(toastMessage = message, toastPositive = positive) }
    }

    fun clearToast() {
        controlsFlow.update { it.copy(toastMessage = null) }
    }
}
