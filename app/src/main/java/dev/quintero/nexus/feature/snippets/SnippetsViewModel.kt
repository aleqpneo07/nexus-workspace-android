package dev.quintero.nexus.feature.snippets

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.database.NexusDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class SnippetEditorDraft(
    val editingId: String? = null,
    val title: String = "",
    val commandText: String = "",
    val description: String = "",
    val category: SnippetCategory = SnippetCategory.LINUX,
    val isFavorite: Boolean = false
)

private data class SnippetsControlsState(
    val selectedCategory: SnippetCategory? = null,
    val onlyFavorites: Boolean = false,
    val searchQuery: String = "",
    val editorDraft: SnippetEditorDraft? = null,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

data class SnippetsUiState(
    val allSnippets: List<CommandSnippetEntity> = emptyList(),
    val visibleSnippets: List<CommandSnippetEntity> = emptyList(),
    val selectedCategory: SnippetCategory? = null,
    val onlyFavorites: Boolean = false,
    val searchQuery: String = "",
    val totalCount: Int = 0,
    val favoritesCount: Int = 0,
    val totalCopiesCount: Int = 0,
    val editorDraft: SnippetEditorDraft? = null,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

class SnippetsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexusDatabase.getInstance(application)
    private val repo = SnippetsRepository(application, db.commandSnippetDao())
    private val controlsFlow = MutableStateFlow(SnippetsControlsState())

    val uiState: StateFlow<SnippetsUiState> = combine(
        repo.snippetsFlow,
        controlsFlow
    ) { snippets, ctrl ->
        val filtered = SnippetsDomainHelper.filterAndSort(
            items = snippets,
            categoryFilter = ctrl.selectedCategory,
            onlyFavorites = ctrl.onlyFavorites,
            query = ctrl.searchQuery
        )
        SnippetsUiState(
            allSnippets = snippets,
            visibleSnippets = filtered,
            selectedCategory = ctrl.selectedCategory,
            onlyFavorites = ctrl.onlyFavorites,
            searchQuery = ctrl.searchQuery,
            totalCount = snippets.size,
            favoritesCount = snippets.count { it.isFavorite },
            totalCopiesCount = snippets.sumOf { it.usageCount },
            editorDraft = ctrl.editorDraft,
            showBackupDialog = ctrl.showBackupDialog,
            toastMessage = ctrl.toastMessage,
            toastPositive = ctrl.toastPositive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SnippetsUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeededIfEmpty()
        }
    }

    fun onSearchChange(query: String) {
        controlsFlow.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: SnippetCategory?) {
        controlsFlow.update { it.copy(selectedCategory = category, onlyFavorites = false) }
    }

    fun toggleOnlyFavorites() {
        controlsFlow.update { prev ->
            prev.copy(
                onlyFavorites = !prev.onlyFavorites,
                selectedCategory = null
            )
        }
    }

    fun onSnippetCopied(id: String) {
        viewModelScope.launch {
            repo.incrementUsage(id)
        }
        showToast("Copiado al portapapeles", positive = true)
    }

    fun toggleFavorite(item: CommandSnippetEntity) {
        viewModelScope.launch {
            repo.upsertSnippet(
                item.copy(
                    isFavorite = !item.isFavorite,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun openNewEditor() {
        controlsFlow.update {
            it.copy(
                editorDraft = SnippetEditorDraft(
                    category = it.selectedCategory ?: SnippetCategory.LINUX
                )
            )
        }
    }

    fun openEditEditor(item: CommandSnippetEntity) {
        controlsFlow.update {
            it.copy(
                editorDraft = SnippetEditorDraft(
                    editingId = item.id,
                    title = item.title,
                    commandText = item.commandText,
                    description = item.description,
                    category = SnippetCategory.fromName(item.category),
                    isFavorite = item.isFavorite
                )
            )
        }
    }

    fun updateDraft(transform: (SnippetEditorDraft) -> SnippetEditorDraft) {
        controlsFlow.update { ctrl ->
            val current = ctrl.editorDraft ?: return@update ctrl
            ctrl.copy(editorDraft = transform(current))
        }
    }

    fun dismissEditor() {
        controlsFlow.update { it.copy(editorDraft = null) }
    }

    fun saveDraft() {
        val draft = controlsFlow.value.editorDraft ?: return
        val cleanTitle = draft.title.trim()
        val cleanCmd = draft.commandText.trim()
        if (cleanTitle.isBlank() || cleanCmd.isBlank()) {
            showToast("Título y comando son obligatorios", positive = false)
            return
        }

        val existing = draft.editingId?.let { id ->
            uiState.value.allSnippets.firstOrNull { it.id == id }
        }
        val entity = CommandSnippetEntity(
            id = existing?.id ?: "snip-${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            commandText = cleanCmd,
            description = draft.description.trim(),
            category = draft.category.name,
            isFavorite = draft.isFavorite,
            usageCount = existing?.usageCount ?: 0,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.upsertSnippet(entity)
        }
        controlsFlow.update {
            it.copy(
                editorDraft = null,
                toastMessage = if (existing == null) "Snippet guardado" else "Snippet actualizado",
                toastPositive = true
            )
        }
    }

    fun deleteSnippet(id: String) {
        viewModelScope.launch {
            repo.deleteSnippet(id)
        }
        controlsFlow.update {
            it.copy(
                editorDraft = if (it.editorDraft?.editingId == id) null else it.editorDraft,
                toastMessage = "Snippet eliminado",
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

    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch {
            repo.importBackupJson(rawJson)
                .onSuccess { count ->
                    controlsFlow.update {
                        it.copy(
                            showBackupDialog = false,
                            toastMessage = "$count snippets importados",
                            toastPositive = true
                        )
                    }
                }
                .onFailure { err ->
                    showToast(err.message ?: "Error al importar JSON", positive = false)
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
