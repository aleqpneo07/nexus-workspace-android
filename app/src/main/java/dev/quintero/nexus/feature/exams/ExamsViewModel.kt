package dev.quintero.nexus.feature.exams

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.core.util.DateTimeHelper
import dev.quintero.nexus.feature.schedule.UniSubject
import dev.quintero.nexus.sync.MisCosasCloudSyncManager
import dev.quintero.nexus.sync.SyncModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class ExamsTab(val labelEs: String) {
    UPCOMING("Próximas"),
    COMPLETED("Superadas")
}

data class ExamCardUi(
    val entity: ExamDateEntity,
    val category: ExamCategory,
    val steps: List<ExamStudyStepDto>,
    val daysRemaining: Int,
    val urgency: ExamUrgencyTier,
    val countdownNumber: String,
    val countdownUnit: String,
    val prepPercent: Int
)

data class ExamEditorState(
    val isOpen: Boolean = false,
    val editingId: String? = null,
    val title: String = "",
    val subjectAbbr: String = "",
    val category: ExamCategory = ExamCategory.EXAMEN,
    val examType: String = "Teórico / Práctico",
    val dateIso: String = DateTimeHelper.addDaysToIso(DateTimeHelper.todayIso(), 7),
    val timeHHmm: String = "09:00",
    val location: String = "",
    val notes: String = "",
    val topicsCsv: String = "",
    val errorMessage: String? = null
)

data class ExamsUiState(
    val isLoading: Boolean = true,
    val referenceDateIso: String = DateTimeHelper.todayIso(),
    val todayIso: String = DateTimeHelper.todayIso(),
    val isCustomReferenceDate: Boolean = false,
    val activeTab: ExamsTab = ExamsTab.UPCOMING,
    val selectedCategory: ExamCategory? = null,
    val expandedExamIds: Set<String> = emptySet(),
    val upcomingItems: List<ExamCardUi> = emptyList(),
    val completedItems: List<ExamCardUi> = emptyList(),
    val allEntriesRaw: List<ExamDateEntity> = emptyList(),
    val nextUpcomingExam: ExamCardUi? = null,
    val pendingCount: Int = 0,
    val averagePrepPct: Int = 0,
    val editor: ExamEditorState = ExamEditorState(),
    val gradePromptExam: ExamDateEntity? = null,
    val deleteConfirmExam: ExamDateEntity? = null,
    val isBackupDialogOpen: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

class ExamsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexusDatabase.getInstance(application)
    private val repository = ExamRepository(application, db.examDao())
    private val syncManager = MisCosasCloudSyncManager.getInstance(application)

    private val _uiState = MutableStateFlow(ExamsUiState())
    val uiState: StateFlow<ExamsUiState> = _uiState.asStateFlow()

    private val viewControls = MutableStateFlow(ViewControls())
    private var toastJob: Job? = null

    private data class ViewControls(
        val todayIso: String = DateTimeHelper.todayIso(),
        val referenceDateIso: String = DateTimeHelper.todayIso(),
        val isCustomReferenceDate: Boolean = false,
        val activeTab: ExamsTab = ExamsTab.UPCOMING,
        val selectedCategory: ExamCategory? = null,
        val expandedExamIds: Set<String> = emptySet()
    )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeededIfEmpty(DateTimeHelper.todayIso())
        }

        viewModelScope.launch {
            combine(
                repository.entriesFlow,
                viewControls
            ) { rawEntries, ctrl ->
                val refDate = ctrl.referenceDateIso
                val cards = rawEntries.map { entity ->
                    val steps = repository.decodeSteps(entity.stepsJson)
                    val days = ExamDomainHelper.daysRemaining(refDate, entity.dateIso)
                    val urgency = ExamDomainHelper.resolveUrgency(days, entity.isDone)
                    val (mainNum, unit) = ExamDomainHelper.formatCountdownMain(days, entity.isDone, entity.grade)
                    val prep = ExamDomainHelper.computePrepPercent(steps)
                    ExamCardUi(
                        entity = entity,
                        category = ExamCategory.fromName(entity.category),
                        steps = steps,
                        daysRemaining = days,
                        urgency = urgency,
                        countdownNumber = mainNum,
                        countdownUnit = unit,
                        prepPercent = prep
                    )
                }

                val filteredByCategory = if (ctrl.selectedCategory == null) {
                    cards
                } else {
                    cards.filter { it.category == ctrl.selectedCategory }
                }

                val allUpcoming = cards
                    .filter { !it.entity.isDone }
                    .sortedWith(compareBy<ExamCardUi> { it.entity.dateIso }.thenBy { it.entity.timeHHmm })

                val upcomingFiltered = filteredByCategory
                    .filter { !it.entity.isDone }
                    .sortedWith(compareBy<ExamCardUi> { it.entity.dateIso }.thenBy { it.entity.timeHHmm })

                val completedFiltered = filteredByCategory
                    .filter { it.entity.isDone }
                    .sortedWith(compareByDescending<ExamCardUi> { it.entity.dateIso }.thenBy { it.entity.timeHHmm })

                val nextUpcoming = allUpcoming.firstOrNull { it.daysRemaining >= 0 } ?: allUpcoming.firstOrNull()
                val withSteps = allUpcoming.filter { it.steps.isNotEmpty() }
                val avgPrep = if (withSteps.isEmpty()) 0 else {
                    (withSteps.sumOf { it.prepPercent } / withSteps.size.toDouble()).toInt()
                }

                _uiState.value.copy(
                    isLoading = false,
                    todayIso = ctrl.todayIso,
                    referenceDateIso = ctrl.referenceDateIso,
                    isCustomReferenceDate = ctrl.isCustomReferenceDate,
                    activeTab = ctrl.activeTab,
                    selectedCategory = ctrl.selectedCategory,
                    expandedExamIds = ctrl.expandedExamIds,
                    upcomingItems = upcomingFiltered,
                    completedItems = completedFiltered,
                    allEntriesRaw = rawEntries,
                    nextUpcomingExam = nextUpcoming,
                    pendingCount = allUpcoming.size,
                    averagePrepPct = avgPrep
                )
            }.collect { combined ->
                _uiState.value = combined
            }
        }
    }

    fun refreshTodayDateIfNeeded() {
        val currentToday = DateTimeHelper.todayIso()
        viewControls.update { ctrl ->
            if (ctrl.todayIso != currentToday) {
                ctrl.copy(
                    todayIso = currentToday,
                    referenceDateIso = if (ctrl.isCustomReferenceDate) ctrl.referenceDateIso else currentToday
                )
            } else {
                ctrl
            }
        }
    }

    fun setReferenceDate(dateIso: String) {
        val currentToday = DateTimeHelper.todayIso()
        viewControls.update {
            it.copy(
                todayIso = currentToday,
                referenceDateIso = dateIso,
                isCustomReferenceDate = dateIso != currentToday
            )
        }
    }

    fun resetReferenceDateToToday() {
        val currentToday = DateTimeHelper.todayIso()
        viewControls.update {
            it.copy(
                todayIso = currentToday,
                referenceDateIso = currentToday,
                isCustomReferenceDate = false
            )
        }
        showToast("Cuenta atrás actualizada a hoy")
    }

    fun selectTab(tab: ExamsTab) {
        viewControls.update { it.copy(activeTab = tab) }
    }

    fun selectCategoryFilter(category: ExamCategory?) {
        viewControls.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun toggleExpanded(examId: String) {
        viewControls.update { ctrl ->
            val updated = ctrl.expandedExamIds.toMutableSet()
            if (!updated.add(examId)) updated.remove(examId)
            ctrl.copy(expandedExamIds = updated)
        }
    }

    fun openNewExamEditor(defaultCategory: ExamCategory = ExamCategory.EXAMEN) {
        val baseDate = DateTimeHelper.addDaysToIso(DateTimeHelper.todayIso(), 7)
        _uiState.update {
            it.copy(
                editor = ExamEditorState(
                    isOpen = true,
                    editingId = null,
                    category = defaultCategory,
                    examType = if (defaultCategory == ExamCategory.GENERAL) "Recordatorio" else "Teórico / Práctico",
                    dateIso = baseDate,
                    timeHHmm = "09:00"
                )
            )
        }
    }

    fun openEditExamEditor(card: ExamCardUi) {
        val entity = card.entity
        _uiState.update {
            it.copy(
                editor = ExamEditorState(
                    isOpen = true,
                    editingId = entity.id,
                    title = entity.title,
                    subjectAbbr = entity.subjectAbbr,
                    category = card.category,
                    examType = entity.examType,
                    dateIso = entity.dateIso,
                    timeHHmm = entity.timeHHmm,
                    location = entity.location,
                    notes = entity.notes,
                    topicsCsv = ""
                )
            )
        }
    }

    fun dismissEditor() {
        _uiState.update { it.copy(editor = ExamEditorState(isOpen = false)) }
    }

    fun updateEditor(transform: (ExamEditorState) -> ExamEditorState) {
        _uiState.update { state ->
            state.copy(editor = transform(state.editor).copy(errorMessage = null))
        }
    }

    fun applySubjectChipToEditor(subject: UniSubject) {
        updateEditor { ed ->
            ed.copy(
                title = if (ed.title.isBlank() || ed.subjectAbbr.isNotBlank()) {
                    "${subject.fullName} (${subject.abbr})"
                } else {
                    ed.title
                },
                subjectAbbr = subject.abbr
            )
        }
    }

    fun saveEditorExam() {
        val state = _uiState.value
        val ed = state.editor
        val cleanTitle = ed.title.trim()
        if (cleanTitle.isEmpty()) {
            _uiState.update {
                it.copy(editor = ed.copy(errorMessage = "Escribe un título o asignatura para la fecha."))
            }
            return
        }

        val now = System.currentTimeMillis()
        val existing = ed.editingId?.let { id ->
            state.allEntriesRaw.firstOrNull { it.id == id }
        }
        val stepsJson = when {
            ed.topicsCsv.isNotBlank() -> {
                val generated = ExamDomainHelper.generateRoadmapFromTopics(ed.topicsCsv, now)
                repository.encodeSteps(generated)
            }
            existing != null -> existing.stepsJson
            else -> "[]"
        }

        val entry = ExamDateEntity(
            id = existing?.id ?: "exam-${ed.dateIso}-${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            subjectAbbr = ed.subjectAbbr.trim().uppercase(),
            category = ed.category.name,
            examType = ed.examType.trim().ifBlank { ed.category.labelEs },
            dateIso = ed.dateIso.trim().ifBlank { DateTimeHelper.todayIso() },
            timeHHmm = ed.timeHHmm.trim().ifBlank { "09:00" },
            location = ed.location.trim(),
            notes = ed.notes.trim(),
            stepsJson = stepsJson,
            isDone = existing?.isDone ?: false,
            grade = existing?.grade.orEmpty(),
            updatedAtMillis = now
        )

        _uiState.update { it.copy(editor = ExamEditorState(isOpen = false)) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertEntry(entry)
            syncManager.notifyLocalMutation(SyncModule.FECHAS)
        }
        showToast(if (existing != null) "Fecha actualizada" else "Fecha añadida a la cuenta atrás")
    }

    fun toggleStudyStep(examId: String, stepId: String) {
        val existing = _uiState.value.allEntriesRaw.firstOrNull { it.id == examId } ?: return
        val steps = repository.decodeSteps(existing.stepsJson).map { step ->
            if (step.id == stepId) step.copy(done = !step.done) else step
        }
        val updated = existing.copy(
            stepsJson = repository.encodeSteps(steps),
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertEntry(updated)
            syncManager.notifyLocalMutation(SyncModule.FECHAS)
        }
    }

    fun requestMarkDonePrompt(entity: ExamDateEntity) {
        _uiState.update { it.copy(gradePromptExam = entity) }
    }

    fun dismissGradePrompt() {
        _uiState.update { it.copy(gradePromptExam = null) }
    }

    fun confirmMarkDone(entity: ExamDateEntity, grade: String) {
        val updated = entity.copy(
            isDone = true,
            grade = grade.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        _uiState.update { it.copy(gradePromptExam = null) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertEntry(updated)
            syncManager.notifyLocalMutation(SyncModule.FECHAS)
        }
        showToast("Marcado como superado")
    }

    fun reopenExam(entity: ExamDateEntity) {
        val updated = entity.copy(
            isDone = false,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.upsertEntry(updated)
            syncManager.notifyLocalMutation(SyncModule.FECHAS)
        }
        showToast("Movido de nuevo a Próximas")
    }

    fun requestDeleteExam(entity: ExamDateEntity) {
        _uiState.update { it.copy(deleteConfirmExam = entity) }
    }

    fun dismissDeleteExam() {
        _uiState.update { it.copy(deleteConfirmExam = null) }
    }

    fun confirmDeleteExam(entity: ExamDateEntity) {
        _uiState.update { it.copy(deleteConfirmExam = null) }
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteEntry(entity.id)
            syncManager.markExamDeleted(entity.id)
        }
        showToast("Fecha eliminada")
    }

    fun openBackupDialog() {
        _uiState.update { it.copy(isBackupDialogOpen = true) }
    }

    fun dismissBackupDialog() {
        _uiState.update { it.copy(isBackupDialogOpen = false) }
    }

    fun buildExportJson(): String = repository.exportBackupJson(_uiState.value.allEntriesRaw)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.importBackupJson(rawJson)
            withContext(Dispatchers.Main) {
                res.onSuccess { count ->
                    syncManager.notifyLocalMutation(SyncModule.FECHAS)
                    _uiState.update { it.copy(isBackupDialogOpen = false) }
                    showToast("Importadas $count fecha(s)")
                }.onFailure { err ->
                    showToast(err.message ?: "Error al importar JSON", positive = false)
                }
            }
        }
    }

    fun showToast(message: String, positive: Boolean = true) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message, toastPositive = positive) }
        toastJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }
}
