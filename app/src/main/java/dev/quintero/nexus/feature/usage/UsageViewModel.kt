package dev.quintero.nexus.feature.usage

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsageRuleDraft(
    val packageName: String,
    val appLabel: String,
    val categoryTag: String,
    val limitMinutesInput: String
)

private data class UsageControlsState(
    val todayIso: String = DateTimeHelper.todayIso(),
    val hasPermission: Boolean = false,
    val dailyGoalMinutes: Int = 240,
    val liveApps: List<UsageAppStatItem> = emptyList(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
    val isRefreshing: Boolean = false,
    val editingRuleDraft: UsageRuleDraft? = null,
    val showGoalDialog: Boolean = false,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

data class UsageUiState(
    val todayIso: String = DateTimeHelper.todayIso(),
    val hasPermission: Boolean = false,
    val dailyGoalMinutes: Int = 240,
    val totalMinutes: Int = 0,
    val goalPercent: Int = 0,
    val allApps: List<UsageAppStatItem> = emptyList(),
    val visibleApps: List<UsageAppStatItem> = emptyList(),
    val availableCategories: List<String> = emptyList(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
    val recentSnapshots: List<UsageDailySnapshotEntity> = emptyList(),
    val activeRulesCount: Int = 0,
    val exceededLimitsCount: Int = 0,
    val topApp: UsageAppStatItem? = null,
    val isRefreshing: Boolean = false,
    val editingRuleDraft: UsageRuleDraft? = null,
    val showGoalDialog: Boolean = false,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

class UsageViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexusDatabase.getInstance(application)
    private val repo = UsageRepository(application, db.usageDao())

    private val controlsFlow = MutableStateFlow(
        UsageControlsState(dailyGoalMinutes = repo.getDailyGoalMinutes())
    )

    val uiState: StateFlow<UsageUiState> = combine(
        repo.rulesFlow,
        repo.recentSnapshotsFlow,
        controlsFlow
    ) { rules, snapshots, ctrl ->
        val rulesMap = rules.associateBy { it.packageName }
        val baseApps = if (ctrl.liveApps.isNotEmpty()) {
            ctrl.liveApps.map { app ->
                val rule = rulesMap[app.packageName]
                app.copy(
                    dailyLimitMinutes = rule?.dailyLimitMinutes ?: app.dailyLimitMinutes,
                    categoryTag = rule?.categoryTag?.ifBlank { null } ?: app.categoryTag
                )
            }
        } else {
            val snap = snapshots.firstOrNull { it.dateIso == ctrl.todayIso }
            if (snap != null) {
                repo.decodeApps(snap.topAppsJson).map { app ->
                    val rule = rulesMap[app.packageName]
                    app.copy(dailyLimitMinutes = rule?.dailyLimitMinutes ?: app.dailyLimitMinutes)
                }
            } else {
                emptyList()
            }
        }

        val q = ctrl.searchQuery.trim().lowercase()
        val visible = baseApps.filter { app ->
            val matchesCat = ctrl.selectedCategory == null || app.categoryTag.equals(ctrl.selectedCategory, ignoreCase = true)
            val matchesQ = q.isEmpty() || app.appLabel.lowercase().contains(q) || app.packageName.lowercase().contains(q)
            matchesCat && matchesQ
        }

        val totalMins = baseApps.sumOf { it.durationMinutes }
        val categories = baseApps.map { it.categoryTag }.distinct().sorted()

        UsageUiState(
            todayIso = ctrl.todayIso,
            hasPermission = ctrl.hasPermission,
            dailyGoalMinutes = ctrl.dailyGoalMinutes,
            totalMinutes = totalMins,
            goalPercent = UsageDomainHelper.computeGoalPercent(totalMins, ctrl.dailyGoalMinutes),
            allApps = baseApps,
            visibleApps = visible,
            availableCategories = categories,
            selectedCategory = ctrl.selectedCategory,
            searchQuery = ctrl.searchQuery,
            recentSnapshots = snapshots,
            activeRulesCount = rules.count { it.dailyLimitMinutes > 0 },
            exceededLimitsCount = baseApps.count { UsageDomainHelper.isLimitExceeded(it.durationMinutes, it.dailyLimitMinutes) },
            topApp = baseApps.firstOrNull(),
            isRefreshing = ctrl.isRefreshing,
            editingRuleDraft = ctrl.editingRuleDraft,
            showGoalDialog = ctrl.showGoalDialog,
            showBackupDialog = ctrl.showBackupDialog,
            toastMessage = ctrl.toastMessage,
            toastPositive = ctrl.toastPositive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UsageUiState(dailyGoalMinutes = repo.getDailyGoalMinutes())
    )

    init {
        refreshUsageStats()
    }

    fun refreshUsageStats() {
        val today = DateTimeHelper.todayIso()
        controlsFlow.update { it.copy(todayIso = today, isRefreshing = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val rulesByPkg = repo.getAllRulesOnce().associateBy { it.packageName }
            val report = UsageSystemCollector.collectForDate(
                context = getApplication(),
                dateIso = today,
                rulesByPackage = rulesByPkg
            )
            if (report.hasPermission && report.apps.isNotEmpty()) {
                repo.saveDailySnapshot(today, report.totalMinutes, report.apps)
            }
            controlsFlow.update {
                it.copy(
                    todayIso = today,
                    hasPermission = report.hasPermission,
                    liveApps = report.apps,
                    isRefreshing = false
                )
            }
        }
    }

    fun openSystemUsageSettings() {
        UsageSystemCollector.openUsageAccessSettings(getApplication())
    }

    fun selectCategory(category: String?) {
        controlsFlow.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun updateSearchQuery(query: String) {
        controlsFlow.update { it.copy(searchQuery = query) }
    }

    fun openRuleEditor(app: UsageAppStatItem) {
        controlsFlow.update {
            it.copy(
                editingRuleDraft = UsageRuleDraft(
                    packageName = app.packageName,
                    appLabel = app.appLabel,
                    categoryTag = app.categoryTag,
                    limitMinutesInput = if (app.dailyLimitMinutes > 0) app.dailyLimitMinutes.toString() else ""
                )
            )
        }
    }

    fun updateRuleDraft(transform: (UsageRuleDraft) -> UsageRuleDraft) {
        controlsFlow.update { st -> st.copy(editingRuleDraft = st.editingRuleDraft?.let(transform)) }
    }

    fun dismissRuleEditor() {
        controlsFlow.update { it.copy(editingRuleDraft = null) }
    }

    fun saveRuleDraft() {
        val draft = controlsFlow.value.editingRuleDraft ?: return
        val limit = draft.limitMinutesInput.trim().toIntOrNull()?.coerceIn(0, 1440) ?: 0
        viewModelScope.launch {
            repo.saveRule(
                UsageAppRuleEntity(
                    packageName = draft.packageName,
                    appLabel = draft.appLabel,
                    dailyLimitMinutes = limit,
                    categoryTag = draft.categoryTag,
                    isTracked = true,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            controlsFlow.update {
                it.copy(
                    editingRuleDraft = null,
                    toastMessage = if (limit > 0) "Límite de ${draft.appLabel}: ${limit}m/día" else "Límite eliminado",
                    toastPositive = true
                )
            }
        }
    }

    fun openGoalDialog() {
        controlsFlow.update { it.copy(showGoalDialog = true) }
    }

    fun dismissGoalDialog() {
        controlsFlow.update { it.copy(showGoalDialog = false) }
    }

    fun saveDailyGoal(goalMinutesInput: String) {
        val parsed = goalMinutesInput.trim().toIntOrNull()
        if (parsed == null || parsed < 30 || parsed > 960) {
            showToast("Introduce un objetivo entre 30 y 960 minutos", positive = false)
            return
        }
        repo.setDailyGoalMinutes(parsed)
        controlsFlow.update {
            it.copy(
                dailyGoalMinutes = parsed,
                showGoalDialog = false,
                toastMessage = "Objetivo diario: ${UsageDomainHelper.formatDuration(parsed)}",
                toastPositive = true
            )
        }
    }

    fun openBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = true) }
    }

    fun dismissBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = false) }
    }

    suspend fun exportBackupJsonAsync(): String = repo.exportBackupJson(
        dailyGoalMinutes = controlsFlow.value.dailyGoalMinutes,
        rules = repo.getAllRulesOnce(),
        snapshots = repo.getAllSnapshotsOnce()
    )

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repo.importBackupJson(rawJson)
                .onSuccess { count ->
                    controlsFlow.update {
                        it.copy(
                            dailyGoalMinutes = repo.getDailyGoalMinutes(),
                            showBackupDialog = false,
                            toastMessage = "Importados $count registros de uso",
                            toastPositive = true
                        )
                    }
                    refreshUsageStats()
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
