package dev.quintero.nexus.feature.vault

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.database.NexusDatabase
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

data class VaultEditorDraft(
    val editingId: String? = null,
    val title: String = "",
    val category: VaultCategory = VaultCategory.COMMAND,
    val subjectTag: String = "SO",
    val payload: String = "",
    val secondaryValue: String = "",
    val notes: String = "",
    val isSecret: Boolean = false,
    val isPinned: Boolean = false
)

private data class VaultControlsState(
    val selectedCategory: VaultCategory? = null,
    val selectedSubjectTag: String? = null,
    val onlyPinned: Boolean = false,
    val searchQuery: String = "",
    val revealedIds: Set<String> = emptySet(),
    val globalLockActive: Boolean = true,
    val editorDraft: VaultEditorDraft? = null,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

data class VaultUiState(
    val allEntries: List<VaultEntryEntity> = emptyList(),
    val visibleEntries: List<VaultEntryEntity> = emptyList(),
    val availableSubjectTags: List<String> = emptyList(),
    val selectedCategory: VaultCategory? = null,
    val selectedSubjectTag: String? = null,
    val onlyPinned: Boolean = false,
    val searchQuery: String = "",
    val revealedIds: Set<String> = emptySet(),
    val globalLockActive: Boolean = true,
    val totalCount: Int = 0,
    val pinnedCount: Int = 0,
    val secretsCount: Int = 0,
    val commandsCount: Int = 0,
    val editorDraft: VaultEditorDraft? = null,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

class VaultViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexusDatabase.getInstance(application)
    private val repo = VaultRepository(application, db.vaultDao())
    private val syncManager = MisCosasCloudSyncManager.getInstance(application)

    private val controlsFlow = MutableStateFlow(VaultControlsState())

    val uiState: StateFlow<VaultUiState> = combine(
        repo.entriesFlow,
        controlsFlow
    ) { entries, ctrl ->
        val filtered = VaultDomainHelper.filterEntries(
            entries = entries,
            categoryFilter = ctrl.selectedCategory,
            subjectFilter = ctrl.selectedSubjectTag,
            onlyPinned = ctrl.onlyPinned,
            searchQuery = ctrl.searchQuery
        )
        val distinctTags = entries
            .map { it.subjectTag.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()

        VaultUiState(
            allEntries = entries,
            visibleEntries = filtered,
            availableSubjectTags = distinctTags,
            selectedCategory = ctrl.selectedCategory,
            selectedSubjectTag = ctrl.selectedSubjectTag,
            onlyPinned = ctrl.onlyPinned,
            searchQuery = ctrl.searchQuery,
            revealedIds = ctrl.revealedIds,
            globalLockActive = ctrl.globalLockActive,
            totalCount = entries.size,
            pinnedCount = entries.count { it.isPinned },
            secretsCount = entries.count { it.isSecret },
            commandsCount = entries.count {
                it.category == VaultCategory.COMMAND.name || it.category == VaultCategory.SSH_LAB.name
            },
            editorDraft = ctrl.editorDraft,
            showBackupDialog = ctrl.showBackupDialog,
            toastMessage = ctrl.toastMessage,
            toastPositive = ctrl.toastPositive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeededIfEmpty()
        }
    }

    fun selectCategory(category: VaultCategory?) {
        controlsFlow.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun selectSubjectTag(tag: String?) {
        controlsFlow.update {
            val clean = tag?.trim()?.uppercase()
            it.copy(selectedSubjectTag = if (it.selectedSubjectTag == clean) null else clean)
        }
    }

    fun toggleOnlyPinned() {
        controlsFlow.update { it.copy(onlyPinned = !it.onlyPinned) }
    }

    fun updateSearchQuery(query: String) {
        controlsFlow.update { it.copy(searchQuery = query) }
    }

    fun toggleRevealEntry(id: String) {
        controlsFlow.update { st ->
            val next = st.revealedIds.toMutableSet()
            if (id in next) next.remove(id) else next.add(id)
            st.copy(revealedIds = next)
        }
    }

    fun lockAllSecrets() {
        controlsFlow.update {
            it.copy(
                revealedIds = emptySet(),
                globalLockActive = true,
                toastMessage = "Secretos ocultados",
                toastPositive = true
            )
        }
    }

    fun togglePin(entry: VaultEntryEntity) {
        viewModelScope.launch {
            val updated = entry.copy(
                isPinned = !entry.isPinned,
                updatedAtMillis = System.currentTimeMillis()
            )
            repo.upsertEntry(updated)
            syncManager.notifyLocalMutation(SyncModule.BOVEDA)
        }
    }

    fun openNewEntryEditor(defaultCategory: VaultCategory = VaultCategory.COMMAND) {
        controlsFlow.update {
            it.copy(
                editorDraft = VaultEditorDraft(
                    category = defaultCategory,
                    subjectTag = it.selectedSubjectTag ?: "SO",
                    isSecret = defaultCategory == VaultCategory.CREDENTIAL
                )
            )
        }
    }

    fun openEditEntryEditor(entry: VaultEntryEntity) {
        controlsFlow.update {
            it.copy(
                editorDraft = VaultEditorDraft(
                    editingId = entry.id,
                    title = entry.title,
                    category = VaultCategory.fromName(entry.category),
                    subjectTag = entry.subjectTag,
                    payload = entry.payload,
                    secondaryValue = entry.secondaryValue,
                    notes = entry.notes,
                    isSecret = entry.isSecret,
                    isPinned = entry.isPinned
                )
            )
        }
    }

    fun updateEditorDraft(transform: (VaultEditorDraft) -> VaultEditorDraft) {
        controlsFlow.update { st ->
            st.copy(editorDraft = st.editorDraft?.let(transform))
        }
    }

    fun dismissEditor() {
        controlsFlow.update { it.copy(editorDraft = null) }
    }

    fun saveEditorDraft() {
        val draft = controlsFlow.value.editorDraft ?: return
        val cleanTitle = draft.title.trim()
        val cleanPayload = draft.payload.trim()
        if (cleanTitle.isBlank() || cleanPayload.isBlank()) {
            showToast("Completa título y contenido/comando", positive = false)
            return
        }

        val now = System.currentTimeMillis()
        val entity = VaultEntryEntity(
            id = draft.editingId ?: "vault-${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            category = draft.category.name,
            subjectTag = draft.subjectTag.trim().ifBlank { "GENERAL" }.uppercase(),
            payload = cleanPayload,
            secondaryValue = draft.secondaryValue.trim(),
            notes = draft.notes.trim(),
            isSecret = draft.isSecret,
            isPinned = draft.isPinned,
            updatedAtMillis = now
        )
        viewModelScope.launch {
            repo.upsertEntry(entity)
            controlsFlow.update {
                it.copy(
                    editorDraft = null,
                    toastMessage = if (draft.editingId == null) "Elemento guardado en Bóveda" else "Elemento actualizado",
                    toastPositive = true
                )
            }
            syncManager.notifyLocalMutation(SyncModule.BOVEDA)
        }
    }

    fun deleteEntry(id: String) {
        viewModelScope.launch {
            repo.deleteEntry(id)
            syncManager.markVaultEntryDeleted(id)
            controlsFlow.update {
                it.copy(
                    editorDraft = null,
                    toastMessage = "Elemento eliminado",
                    toastPositive = true
                )
            }
        }
    }

    fun openBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = true) }
    }

    fun dismissBackupDialog() {
        controlsFlow.update { it.copy(showBackupDialog = false) }
    }

    fun exportBackupJson(): String = repo.exportBackupJson(uiState.value.allEntries)

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repo.importBackupJson(rawJson)
                .onSuccess { count ->
                    controlsFlow.update {
                        it.copy(
                            showBackupDialog = false,
                            toastMessage = "Importados $count elementos en Bóveda",
                            toastPositive = true
                        )
                    }
                    syncManager.notifyLocalMutation(SyncModule.BOVEDA)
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
