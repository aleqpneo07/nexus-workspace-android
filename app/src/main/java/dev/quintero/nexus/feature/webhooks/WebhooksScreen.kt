package dev.quintero.nexus.feature.webhooks

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.NexusHudBackdrop
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusKpiTile
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NexusSectionHeader
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.ObsidianGlass
import dev.quintero.nexus.core.design.StarkCrimson
import dev.quintero.nexus.core.design.StarkGold
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.rememberArmorShape
import dev.quintero.nexus.core.util.BackupShareHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WebhooksModuleScreen(
    viewModel: WebhooksViewModel,
    onBackToHub: () -> Unit
) {
    BackHandler(enabled = true) {
        onBackToHub()
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2600)
            viewModel.clearToast()
        }
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                BackupShareHelper.writeJsonToUri(context, uri, json)
                    .onSuccess {
                        viewModel.dismissBackupDialog()
                        viewModel.showToast("Backup de Accesos guardado")
                    }
                    .onFailure {
                        viewModel.showToast("No se pudo guardar el backup", positive = false)
                    }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            BackupShareHelper.readTextFromUri(context, uri)
                .onSuccess { viewModel.importBackupJson(it) }
                .onFailure { viewModel.showToast("Error al leer el JSON", positive = false) }
        }
    }

    val openQuickLink: (QuickAccessItemEntity) -> Unit = { item ->
        val normalized = WebhooksDomainHelper.normalizeOpenUrl(item.targetUrlOrHost)
        if (normalized == null) {
            viewModel.showToast("URL no válida o no segura", positive = false)
        } else {
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                viewModel.showToast("No hay navegador disponible para abrir el enlace", positive = false)
            }
        }
    }

    Scaffold(
        containerColor = NightBgDeep,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            NexusModuleTopBar(
                title = "Accesos y webhooks",
                subtitle = "Estado LAN · Webhooks · Enlaces directos",
                icon = NexusIcons.Webhooks,
                accentColor = DoomEmerald,
                iconContainerColor = DoomEmerald.copy(alpha = 0.14f),
                onBackToHub = onBackToHub,
                backTestTag = "webhooks_back_to_hub",
                actions = {
                    Surface(
                        onClick = viewModel::pingAllHosts,
                        shape = CircleShape,
                        color = DoomEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(0.85.dp, DoomEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("webhooks_ping_all_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isPingingAll) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 1.8.dp,
                                    color = DoomEmerald
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Ping todo",
                                    tint = DoomEmerald,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = viewModel::openBackupDialog,
                        shape = CircleShape,
                        color = ObsidianGlass,
                        border = BorderStroke(0.85.dp, MinimalHairline),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Backup,
                                contentDescription = "Exportar o importar JSON",
                                tint = TextStarlight,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = { viewModel.openNewEditor() },
                        shape = RoundedCornerShape(10.dp),
                        color = DoomEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(0.9.dp, DoomEmerald.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("webhooks_add_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = DoomEmerald,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Nuevo",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = DoomEmerald
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NexusHudBackdrop()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "webhooks_kpi_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        NexusKpiTile(
                            label = "EQUIPOS",
                            value = "${state.onlineHostsCount}/${state.totalHostsCount}",
                            subtitle = "Online en red",
                            accentColor = DoomEmerald,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "WEBHOOKS",
                            value = "${state.webhookItems.size}",
                            subtitle = "HTTPS y LAN",
                            accentColor = StarkGold,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "ACCESOS",
                            value = "${state.linkItems.size}",
                            subtitle = "Apertura directa",
                            accentColor = ArcReactorCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 1. Monitor de red y equipos
                item(key = "sec_hosts") {
                    NexusSectionHeader(
                        title = "Monitor de red y equipos",
                        trailingText = if (state.hostItems.isEmpty()) "0" else "Toca para ping",
                        accentColor = DoomEmerald.copy(alpha = 0.85f)
                    )
                }

                if (state.hostItems.isEmpty()) {
                    item(key = "hosts_empty") {
                        EmptyQuickAccessHintCard(
                            text = "Sin equipos configurados. Añade un host o IP LAN para comprobar su estado.",
                            buttonLabel = "Añadir equipo",
                            accentColor = DoomEmerald,
                            onClick = { viewModel.openNewEditor(QuickAccessType.HOST_CHECK) }
                        )
                    }
                } else {
                    items(
                        items = state.hostItems.chunked(2),
                        key = { pair -> "hosts_${pair.joinToString("_") { it.id }}" }
                    ) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { hostItem ->
                                HostMonitorGridCard(
                                    item = hostItem,
                                    probe = state.probeResults[hostItem.id],
                                    isChecking = hostItem.id in state.checkingIds,
                                    onPing = { viewModel.pingSingleHost(hostItem) },
                                    onEdit = { viewModel.openEditEditor(hostItem) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // 2. Webhooks y scripts
                item(key = "sec_hooks") {
                    NexusSectionHeader(
                        title = "Webhooks y scripts",
                        trailingText = "${state.webhookItems.size}",
                        accentColor = StarkGold.copy(alpha = 0.85f)
                    )
                }

                if (state.webhookItems.isEmpty()) {
                    item(key = "hooks_empty") {
                        EmptyQuickAccessHintCard(
                            text = "Sin webhooks guardados. Añade endpoints HTTPS o de tu red LAN privada.",
                            buttonLabel = "Añadir webhook",
                            accentColor = StarkGold,
                            onClick = { viewModel.openNewEditor(QuickAccessType.WEBHOOK) }
                        )
                    }
                } else {
                    items(
                        items = state.webhookItems,
                        key = { it.id }
                    ) { hook ->
                        WebhookCardItem(
                            item = hook,
                            probe = state.probeResults[hook.id],
                            isRunning = hook.id in state.runningWebhookIds,
                            onTrigger = { viewModel.onWebhookPressed(hook) },
                            onEdit = { viewModel.openEditEditor(hook) }
                        )
                    }
                }

                // 3. Accesos directos
                item(key = "sec_links") {
                    NexusSectionHeader(
                        title = "Accesos directos",
                        trailingText = "${state.linkItems.size}",
                        accentColor = ArcReactorCyan.copy(alpha = 0.85f)
                    )
                }

                if (state.linkItems.isEmpty()) {
                    item(key = "links_empty") {
                        EmptyQuickAccessHintCard(
                            text = "Sin enlaces directos todavía. Guarda Campus Virtual, repos o servicios frecuentes.",
                            buttonLabel = "Añadir enlace",
                            accentColor = ArcReactorCyan,
                            onClick = { viewModel.openNewEditor(QuickAccessType.QUICK_LINK) }
                        )
                    }
                } else {
                    items(
                        items = state.linkItems.chunked(2),
                        key = { pair -> "links_${pair.joinToString("_") { it.id }}" }
                    ) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { linkItem ->
                                QuickLinkGridCard(
                                    item = linkItem,
                                    onOpen = { openQuickLink(linkItem) },
                                    onEdit = { viewModel.openEditEditor(linkItem) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                item(key = "webhooks_bottom_pad") {
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            AnimatedVisibility(
                visible = !state.toastMessage.isNullOrBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp, start = 20.dp, end = 20.dp)
            ) {
                val toastColor = if (state.toastPositive) DoomEmerald else ConflictWarningRed
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ObsidianGlass,
                    border = BorderStroke(1.dp, toastColor.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = toastColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
            }
        }
    }

    state.pendingConfirmWebhook?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConfirmWebhook,
            containerColor = NightCardSurface,
            titleContentColor = TextMoonlight,
            textContentColor = TextStarlight,
            title = {
                Text(
                    text = "Confirmar ejecución",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "¿Ejecutar \"${pending.title}\" (${pending.httpMethod})?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMoonlight
                    )
                    Text(
                        text = pending.targetUrlOrHost,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = StarkGold
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmAndExecutePendingWebhook,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StarkGold,
                        contentColor = Color(0xFF1A1405)
                    )
                ) {
                    Text("Ejecutar", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = viewModel::dismissConfirmWebhook) {
                    Text("Cancelar", color = TextStarlight)
                }
            }
        )
    }

    state.editorDraft?.let { draft ->
        QuickAccessEditorDialog(
            draft = draft,
            onDismiss = viewModel::dismissEditor,
            onUpdateDraft = viewModel::updateDraft,
            onSave = viewModel::saveDraft,
            onDelete = draft.editingId?.let { id -> { viewModel.deleteItem(id) } }
        )
    }

    if (state.showBackupDialog) {
        WebhooksBackupDialog(
            totalCount = state.totalItemsCount,
            onDismiss = viewModel::dismissBackupDialog,
            onExportJson = { saveBackupLauncher.launch("nexus-webhooks-backup.json") },
            onImportJson = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
        )
    }
}

@Composable
private fun HostMonitorGridCard(
    item: QuickAccessItemEntity,
    probe: ProbeResult?,
    isChecking: Boolean,
    onPing: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        isChecking -> ArcReactorCyan
        probe == null -> TextMutedSlate
        probe.isOnline -> DoomEmerald
        else -> StarkCrimson
    }
    val statusText = when {
        isChecking -> "Comprobando..."
        probe == null -> "Sin comprobar"
        else -> probe.summary
    }
    val endpointLabel = if (item.port > 0 && !item.targetUrlOrHost.contains("://")) {
        "${item.targetUrlOrHost}:${item.port}"
    } else {
        item.targetUrlOrHost
    }

    Surface(
        onClick = onPing,
        shape = rememberArmorShape(10.dp),
        color = NightCardSurface,
        border = BorderStroke(
            0.85.dp,
            when {
                probe?.isOnline == true -> DoomEmerald.copy(alpha = 0.42f)
                probe != null && !probe.isOnline -> StarkCrimson.copy(alpha = 0.38f)
                else -> MinimalHairline
            }
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(9.dp),
                            strokeWidth = 1.4.dp,
                            color = ArcReactorCyan
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar equipo",
                        tint = TextMutedSlate,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            Text(
                text = endpointLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.5.sp
                ),
                color = TextMutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = dotColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WebhookCardItem(
    item: QuickAccessItemEntity,
    probe: ProbeResult?,
    isRunning: Boolean,
    onTrigger: () -> Unit,
    onEdit: () -> Unit
) {
    Surface(
        shape = rememberArmorShape(12.dp),
        color = NightCardSurface,
        border = BorderStroke(
            0.85.dp,
            when {
                probe?.isOnline == true -> DoomEmerald.copy(alpha = 0.42f)
                probe != null && !probe.isOnline -> StarkCrimson.copy(alpha = 0.40f)
                else -> StarkGold.copy(alpha = 0.25f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = StarkGold.copy(alpha = 0.14f),
                        border = BorderStroke(0.7.dp, StarkGold.copy(alpha = 0.40f))
                    ) {
                        Text(
                            text = item.httpMethod.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = StarkGold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Text(
                    text = item.targetUrlOrHost,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp
                    ),
                    color = TextMutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (probe != null) {
                    Text(
                        text = probe.summary,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (probe.isOnline) DoomEmerald else StarkCrimson
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Editar webhook",
                    tint = TextMutedSlate,
                    modifier = Modifier.size(15.dp)
                )
            }

            Surface(
                onClick = onTrigger,
                enabled = !isRunning,
                shape = RoundedCornerShape(10.dp),
                color = StarkGold.copy(alpha = 0.16f),
                border = BorderStroke(0.85.dp, StarkGold.copy(alpha = 0.50f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(13.dp),
                            strokeWidth = 1.6.dp,
                            color = StarkGold
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = "Lanzar webhook",
                            tint = StarkGold,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = if (isRunning) "..." else "Lanzar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = StarkGold
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickLinkGridCard(
    item: QuickAccessItemEntity,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(13.dp),
        color = NightCardSurface,
        border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = null,
                        tint = ArcReactorCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Editar acceso",
                        tint = TextMutedSlate,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Text(
                text = item.targetUrlOrHost.removePrefix("https://").removePrefix("http://"),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp
                ),
                color = TextMutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyQuickAccessHintCard(
    text: String,
    buttonLabel: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NightCardSurface,
        border = BorderStroke(0.85.dp, MinimalHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedSlate,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = onClick,
                border = BorderStroke(0.85.dp, accentColor.copy(alpha = 0.5f))
            ) {
                Text(buttonLabel, color = accentColor, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun QuickAccessEditorDialog(
    draft: QuickAccessEditorDraft,
    onDismiss: () -> Unit,
    onUpdateDraft: ((QuickAccessEditorDraft) -> QuickAccessEditorDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: (() -> Unit)?
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = if (draft.editingId == null) "Nuevo acceso / red / webhook" else "Editar elemento",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tipo",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMutedSlate
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickAccessType.entries.forEach { t ->
                        val selected = draft.type == t
                        val accent = when (t) {
                            QuickAccessType.HOST_CHECK -> DoomEmerald
                            QuickAccessType.WEBHOOK -> StarkGold
                            QuickAccessType.QUICK_LINK -> ArcReactorCyan
                        }
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateDraft { it.copy(type = t) } },
                            label = { Text(t.labelEs, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.18f),
                                selectedLabelColor = accent,
                                containerColor = ObsidianGlass,
                                labelColor = TextMutedSlate
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = draft.title,
                    onValueChange = { v -> onUpdateDraft { it.copy(title = v) } },
                    label = { Text("Nombre visible") },
                    singleLine = true,
                    colors = webhookFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                val targetLabel = when (draft.type) {
                    QuickAccessType.HOST_CHECK -> "IP, host o URL (ej. 192.168.1.40)"
                    QuickAccessType.WEBHOOK -> "URL endpoint (https:// o LAN privada http://)"
                    QuickAccessType.QUICK_LINK -> "URL (https://...)"
                }
                OutlinedTextField(
                    value = draft.targetUrlOrHost,
                    onValueChange = { v -> onUpdateDraft { it.copy(targetUrlOrHost = v) } },
                    label = { Text(targetLabel) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    colors = webhookFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (draft.type == QuickAccessType.HOST_CHECK) {
                    OutlinedTextField(
                        value = draft.portText,
                        onValueChange = { v -> onUpdateDraft { it.copy(portText = v.filter { ch -> ch.isDigit() }) } },
                        label = { Text("Puerto TCP (ej. 80, 22, 8000)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = webhookFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (draft.type == QuickAccessType.WEBHOOK) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("POST", "GET", "PUT").forEach { m ->
                            val selected = draft.httpMethod.equals(m, ignoreCase = true)
                            FilterChip(
                                selected = selected,
                                onClick = { onUpdateDraft { it.copy(httpMethod = m) } },
                                label = { Text(m, fontSize = 11.sp, fontFamily = JetBrainsMonoFontFamily) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = StarkGold.copy(alpha = 0.18f),
                                    selectedLabelColor = StarkGold,
                                    containerColor = ObsidianGlass,
                                    labelColor = TextMutedSlate
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draft.headersJson,
                        onValueChange = { v -> onUpdateDraft { it.copy(headersJson = v) } },
                        label = { Text("Cabeceras JSON (opcional)") },
                        minLines = 1,
                        maxLines = 3,
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        colors = webhookFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (!draft.httpMethod.equals("GET", ignoreCase = true)) {
                        OutlinedTextField(
                            value = draft.bodyJson,
                            onValueChange = { v -> onUpdateDraft { it.copy(bodyJson = v) } },
                            label = { Text("Body JSON (opcional)") },
                            minLines = 1,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            colors = webhookFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Pedir confirmación antes de lanzar",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextStarlight
                        )
                        Switch(
                            checked = draft.requireConfirmation,
                            onCheckedChange = { c -> onUpdateDraft { it.copy(requireConfirmation = c) } },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = StarkGold,
                                checkedTrackColor = StarkGold.copy(alpha = 0.30f)
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = DoomEmerald,
                    contentColor = Color(0xFF041910)
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = StarkCrimson,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Eliminar", color = StarkCrimson)
                    }
                }
                OutlinedButton(onClick = onDismiss) {
                    Text("Cancelar", color = TextStarlight)
                }
            }
        }
    )
}

@Composable
private fun WebhooksBackupDialog(
    totalCount: Int,
    onDismiss: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Backup Accesos y Red",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exporta o importa tus $totalCount hosts, webhooks y enlaces rápidos en formato JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                Button(
                    onClick = onExportJson,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DoomEmerald,
                        contentColor = Color(0xFF041910)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Exportar JSON", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onImportJson,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = TextStarlight, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Importar JSON", color = TextStarlight)
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cerrar", color = TextStarlight)
            }
        }
    )
}

@Composable
private fun webhookFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = DoomEmerald,
    unfocusedBorderColor = MinimalHairline,
    focusedTextColor = TextMoonlight,
    unfocusedTextColor = TextMoonlight,
    focusedLabelColor = DoomEmerald,
    unfocusedLabelColor = TextMutedSlate
)
