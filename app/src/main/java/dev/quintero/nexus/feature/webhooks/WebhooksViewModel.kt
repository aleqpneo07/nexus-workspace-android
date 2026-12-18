package dev.quintero.nexus.feature.webhooks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.database.NexusDatabase
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class QuickAccessEditorDraft(
    val editingId: String? = null,
    val title: String = "",
    val type: QuickAccessType = QuickAccessType.HOST_CHECK,
    val targetUrlOrHost: String = "",
    val portText: String = "",
    val httpMethod: String = "POST",
    val headersJson: String = "",
    val bodyJson: String = "",
    val requireConfirmation: Boolean = false,
    val category: String = "LAN"
)

private data class WebhooksControlsState(
    val probeResults: Map<String, ProbeResult> = emptyMap(),
    val checkingIds: Set<String> = emptySet(),
    val runningWebhookIds: Set<String> = emptySet(),
    val isPingingAll: Boolean = false,
    val pendingConfirmWebhook: QuickAccessItemEntity? = null,
    val editorDraft: QuickAccessEditorDraft? = null,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

data class WebhooksUiState(
    val allItems: List<QuickAccessItemEntity> = emptyList(),
    val hostItems: List<QuickAccessItemEntity> = emptyList(),
    val webhookItems: List<QuickAccessItemEntity> = emptyList(),
    val linkItems: List<QuickAccessItemEntity> = emptyList(),
    val probeResults: Map<String, ProbeResult> = emptyMap(),
    val checkingIds: Set<String> = emptySet(),
    val runningWebhookIds: Set<String> = emptySet(),
    val isPingingAll: Boolean = false,
    val onlineHostsCount: Int = 0,
    val totalHostsCount: Int = 0,
    val totalItemsCount: Int = 0,
    val pendingConfirmWebhook: QuickAccessItemEntity? = null,
    val editorDraft: QuickAccessEditorDraft? = null,
    val showBackupDialog: Boolean = false,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
)

class WebhooksViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexusDatabase.getInstance(application)
    private val repo = WebhooksRepository(application, db.quickAccessDao())
    private val controlsFlow = MutableStateFlow(WebhooksControlsState())

    val uiState: StateFlow<WebhooksUiState> = combine(
        repo.itemsFlow,
        controlsFlow
    ) { items, ctrl ->
        val hosts = items.filter { QuickAccessType.fromName(it.type) == QuickAccessType.HOST_CHECK }
        val hooks = items.filter { QuickAccessType.fromName(it.type) == QuickAccessType.WEBHOOK }
        val links = items.filter { QuickAccessType.fromName(it.type) == QuickAccessType.QUICK_LINK }
        val onlineCount = hosts.count { ctrl.probeResults[it.id]?.isOnline == true }

        WebhooksUiState(
            allItems = items,
            hostItems = hosts,
            webhookItems = hooks,
            linkItems = links,
            probeResults = ctrl.probeResults,
            checkingIds = ctrl.checkingIds,
            runningWebhookIds = ctrl.runningWebhookIds,
            isPingingAll = ctrl.isPingingAll,
            onlineHostsCount = onlineCount,
            totalHostsCount = hosts.size,
            totalItemsCount = items.size,
            pendingConfirmWebhook = ctrl.pendingConfirmWebhook,
            editorDraft = ctrl.editorDraft,
            showBackupDialog = ctrl.showBackupDialog,
            toastMessage = ctrl.toastMessage,
            toastPositive = ctrl.toastPositive
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = WebhooksUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeededIfEmpty()
        }
    }

    fun pingAllHosts() {
        val hosts = uiState.value.hostItems
        if (hosts.isEmpty() || controlsFlow.value.isPingingAll) return

        val hostIds = hosts.map { it.id }.toSet()
        controlsFlow.update {
            it.copy(
                isPingingAll = true,
                checkingIds = it.checkingIds + hostIds
            )
        }

        viewModelScope.launch {
            val results = coroutineScope {
                hosts.map { hostItem ->
                    async { WebhooksNetworkEngine.checkHost(hostItem) }
                }.awaitAll()
            }
            controlsFlow.update { ctrl ->
                val merged = ctrl.probeResults.toMutableMap()
                results.forEach { res -> merged[res.itemId] = res }
                val onlineNow = results.count { it.isOnline }
                ctrl.copy(
                    probeResults = merged,
                    checkingIds = ctrl.checkingIds - hostIds,
                    isPingingAll = false,
                    toastMessage = "$onlineNow/${results.size} equipos online",
                    toastPositive = onlineNow > 0
                )
            }
        }
    }

    fun pingSingleHost(item: QuickAccessItemEntity) {
        if (item.id in controlsFlow.value.checkingIds) return
        controlsFlow.update { it.copy(checkingIds = it.checkingIds + item.id) }
        viewModelScope.launch {
            val result = WebhooksNetworkEngine.checkHost(item)
            controlsFlow.update { ctrl ->
                ctrl.copy(
                    probeResults = ctrl.probeResults + (item.id to result),
                    checkingIds = ctrl.checkingIds - item.id
                )
            }
        }
    }

    fun onWebhookPressed(item: QuickAccessItemEntity) {
        if (item.requireConfirmation) {
            controlsFlow.update { it.copy(pendingConfirmWebhook = item) }
        } else {
            executeWebhook(item)
        }
    }

    fun dismissConfirmWebhook() {
        controlsFlow.update { it.copy(pendingConfirmWebhook = null) }
    }

    fun confirmAndExecutePendingWebhook() {
        val item = controlsFlow.value.pendingConfirmWebhook ?: return
        controlsFlow.update { it.copy(pendingConfirmWebhook = null) }
        executeWebhook(item)
    }

    private fun executeWebhook(item: QuickAccessItemEntity) {
        if (item.id in controlsFlow.value.runningWebhookIds) return
        controlsFlow.update { it.copy(runningWebhookIds = it.runningWebhookIds + item.id) }

        viewModelScope.launch {
            val result = WebhooksNetworkEngine.triggerWebhook(item)
            controlsFlow.update { ctrl ->
                ctrl.copy(
                    probeResults = ctrl.probeResults + (item.id to result),
                    runningWebhookIds = ctrl.runningWebhookIds - item.id,
                    toastMessage = "${item.title}: ${result.summary}",
                    toastPositive = result.isOnline
                )
            }
        }
    }

    fun openNewEditor(defaultType: QuickAccessType = QuickAccessType.HOST_CHECK) {
        controlsFlow.update {
            it.copy(
                editorDraft = QuickAccessEditorDraft(
                    type = defaultType,
                    portText = if (defaultType == QuickAccessType.HOST_CHECK) "80" else "",
                    httpMethod = if (defaultType == QuickAccessType.WEBHOOK) "POST" else "GET",
                    category = when (defaultType) {
                        QuickAccessType.HOST_CHECK -> "LAN"
                        QuickAccessType.WEBHOOK -> "HOOK"
                        QuickAccessType.QUICK_LINK -> "WEB"
                    }
                )
            )
        }
    }

    fun openEditEditor(item: QuickAccessItemEntity) {
        controlsFlow.update {
            it.copy(
                editorDraft = QuickAccessEditorDraft(
                    editingId = item.id,
                    title = item.title,
                    type = QuickAccessType.fromName(item.type),
                    targetUrlOrHost = item.targetUrlOrHost,
                    portText = if (item.port > 0) item.port.toString() else "",
                    httpMethod = item.httpMethod,
                    headersJson = item.headersJson,
                    bodyJson = item.bodyJson,
                    requireConfirmation = item.requireConfirmation,
                    category = item.category
                )
            )
        }
    }

    fun updateDraft(transform: (QuickAccessEditorDraft) -> QuickAccessEditorDraft) {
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
        val cleanTarget = draft.targetUrlOrHost.trim()
        if (cleanTitle.isBlank() || cleanTarget.isBlank()) {
            showToast("Nombre y destino/URL son obligatorios", positive = false)
            return
        }

        val parsedPort = draft.portText.trim().toIntOrNull()?.coerceIn(0, 65535) ?: 0
        val existing = draft.editingId?.let { id ->
            uiState.value.allItems.firstOrNull { it.id == id }
        }
        val entity = QuickAccessItemEntity(
            id = existing?.id ?: "qa-${UUID.randomUUID().toString().take(8)}",
            title = cleanTitle,
            type = draft.type.name,
            targetUrlOrHost = cleanTarget,
            port = parsedPort,
            httpMethod = draft.httpMethod.trim().uppercase().ifBlank { "POST" },
            headersJson = draft.headersJson.trim(),
            bodyJson = draft.bodyJson.trim(),
            requireConfirmation = draft.requireConfirmation,
            category = draft.category.trim().uppercase().ifBlank { "RED" },
            sortOrder = existing?.sortOrder ?: (uiState.value.allItems.size + 1),
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repo.upsertItem(entity)
        }
        controlsFlow.update {
            it.copy(
                editorDraft = null,
                toastMessage = if (existing == null) "Elemento guardado" else "Elemento actualizado",
                toastPositive = true
            )
        }
    }

    fun deleteItem(id: String) {
        viewModelScope.launch {
            repo.deleteItem(id)
        }
        controlsFlow.update {
            it.copy(
                editorDraft = if (it.editorDraft?.editingId == id) null else it.editorDraft,
                toastMessage = "Elemento eliminado",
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
                            toastMessage = "$count accesos importados",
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
