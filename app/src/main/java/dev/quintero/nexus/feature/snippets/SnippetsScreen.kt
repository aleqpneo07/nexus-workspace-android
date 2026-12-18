package dev.quintero.nexus.feature.snippets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.CardioOrangeSoft
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.ElectricIndigoBright
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.NexusHudBackdrop
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusKpiTile
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.NightGlassHighlight
import dev.quintero.nexus.core.design.ObsidianGlass
import dev.quintero.nexus.core.design.StarkCrimson
import dev.quintero.nexus.core.design.StarkGold
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.VaultVioletSoft
import dev.quintero.nexus.core.design.rememberArmorShape
import dev.quintero.nexus.core.util.BackupShareHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun SnippetCategory.accentColor(): Color = when (this) {
    SnippetCategory.GIT -> CardioOrangeSoft
    SnippetCategory.ADB -> DoomEmerald
    SnippetCategory.DOCKER -> ArcReactorCyan
    SnippetCategory.LINUX -> StarkGold
    SnippetCategory.SQL -> VaultVioletSoft
    SnippetCategory.REDES -> ElectricIndigoBright
    SnippetCategory.OTRO -> ExamLimeSoft
}

private fun copySnippetToClipboard(context: Context, title: String, commandText: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(title, commandText))
}

@Composable
fun SnippetsModuleScreen(
    viewModel: SnippetsViewModel,
    onBackToHub: () -> Unit
) {
    BackHandler(enabled = true) {
        onBackToHub()
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2400)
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
                        viewModel.showToast("Backup de Snippets guardado")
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

    Scaffold(
        containerColor = NightBgDeep,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            NexusModuleTopBar(
                title = "Snippets y comandos",
                subtitle = "Buscador offline · Copia en 1 toque",
                icon = NexusIcons.Snippets,
                accentColor = ArcReactorCyan,
                iconContainerColor = ArcReactorCyan.copy(alpha = 0.14f),
                onBackToHub = onBackToHub,
                backTestTag = "snippets_back_to_hub",
                actions = {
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
                                contentDescription = "Exportar o importar snippets JSON",
                                tint = TextStarlight,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = viewModel::openNewEditor,
                        shape = RoundedCornerShape(10.dp),
                        color = ArcReactorCyan.copy(alpha = 0.14f),
                        border = BorderStroke(0.9.dp, ArcReactorCyan.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("snippets_add_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = ArcReactorCyan,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Nuevo",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ArcReactorCyan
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
                item(key = "snippets_kpi_row") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        NexusKpiTile(
                            label = "SNIPPETS",
                            value = "${state.totalCount}",
                            subtitle = "${state.visibleSnippets.size} visibles",
                            accentColor = ArcReactorCyan,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "FAVORITOS",
                            value = "${state.favoritesCount}",
                            subtitle = "Acceso rápido",
                            accentColor = StarkGold,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "COPIAS",
                            value = "${state.totalCopiesCount}",
                            subtitle = "Uso 1-tap",
                            accentColor = DoomEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "snippets_search") {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = viewModel::onSearchChange,
                        placeholder = {
                            Text(
                                text = "Buscar comando, flag, git, adb, docker, sql...",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMutedSlate
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = ArcReactorCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar búsqueda",
                                        tint = TextMutedSlate,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = ObsidianGlass,
                            unfocusedContainerColor = ObsidianGlass,
                            focusedBorderColor = ArcReactorCyan.copy(alpha = 0.65f),
                            unfocusedBorderColor = MinimalHairline,
                            focusedTextColor = TextMoonlight,
                            unfocusedTextColor = TextMoonlight,
                            cursorColor = ArcReactorCyan
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("snippets_search_field")
                    )
                }

                item(key = "snippets_filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isAll = state.selectedCategory == null && !state.onlyFavorites
                        SnippetFilterChip(
                            label = "Todos",
                            selected = isAll,
                            accentColor = ArcReactorCyan,
                            onClick = { viewModel.selectCategory(null) }
                        )
                        SnippetFilterChip(
                            label = "Favoritos",
                            selected = state.onlyFavorites,
                            accentColor = StarkGold,
                            onClick = viewModel::toggleOnlyFavorites
                        )
                        SnippetCategory.entries.forEach { cat ->
                            val selected = !state.onlyFavorites && state.selectedCategory == cat
                            SnippetFilterChip(
                                label = cat.labelEs,
                                selected = selected,
                                accentColor = cat.accentColor(),
                                onClick = {
                                    viewModel.selectCategory(if (selected) null else cat)
                                }
                            )
                        }
                    }
                }

                if (state.visibleSnippets.isEmpty()) {
                    item(key = "snippets_empty") {
                        Surface(
                            shape = rememberArmorShape(12.dp),
                            color = NightCardSurface,
                            border = BorderStroke(0.85.dp, MinimalHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Sin comandos que coincidan",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextMoonlight
                                )
                                Text(
                                    text = "Prueba otra palabra clave o crea un snippet nuevo para tenerlo siempre a mano offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Button(
                                    onClick = viewModel::openNewEditor,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ArcReactorCyan,
                                        contentColor = Color(0xFF04141F)
                                    )
                                ) {
                                    Text("Crear snippet", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = state.visibleSnippets,
                        key = { it.id }
                    ) { snippet ->
                        SnippetCardItem(
                            snippet = snippet,
                            onCopy = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                copySnippetToClipboard(context, snippet.title, snippet.commandText)
                                viewModel.onSnippetCopied(snippet.id)
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(snippet) },
                            onEdit = { viewModel.openEditEditor(snippet) },
                            onDelete = { viewModel.deleteSnippet(snippet.id) }
                        )
                    }
                }

                item(key = "snippets_bottom_pad") {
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

    state.editorDraft?.let { draft ->
        SnippetEditorDialog(
            draft = draft,
            onDismiss = viewModel::dismissEditor,
            onUpdateDraft = viewModel::updateDraft,
            onSave = viewModel::saveDraft,
            onDelete = draft.editingId?.let { id -> { viewModel.deleteSnippet(id) } }
        )
    }

    if (state.showBackupDialog) {
        SnippetsBackupDialog(
            totalCount = state.totalCount,
            onDismiss = viewModel::dismissBackupDialog,
            onExportJson = { saveBackupLauncher.launch("nexus-snippets-backup.json") },
            onImportJson = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
        )
    }
}

@Composable
private fun SnippetFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) accentColor.copy(alpha = 0.16f) else ObsidianGlass,
        border = BorderStroke(
            0.85.dp,
            if (selected) accentColor.copy(alpha = 0.55f) else MinimalHairline
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp
            ),
            color = if (selected) accentColor else TextStarlight,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SnippetCardItem(
    snippet: CommandSnippetEntity,
    onCopy: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cat = SnippetCategory.fromName(snippet.category)
    val accent = cat.accentColor()

    Surface(
        shape = rememberArmorShape(12.dp),
        color = NightCardSurface,
        border = BorderStroke(
            width = 0.85.dp,
            color = if (snippet.isFavorite) accent.copy(alpha = 0.42f) else NightGlassHighlight.copy(alpha = 0.72f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent.copy(alpha = 0.13f),
                        border = BorderStroke(0.7.dp, accent.copy(alpha = 0.38f))
                    ) {
                        Text(
                            text = cat.labelEs.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }

                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (snippet.usageCount > 0) {
                        Text(
                            text = "${snippet.usageCount}x",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = TextMutedSlate,
                            modifier = Modifier.padding(end = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (snippet.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorito",
                            tint = if (snippet.isFavorite) StarkGold else TextMutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Editar",
                            tint = TextMutedSlate,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (snippet.description.isNotBlank()) {
                Text(
                    text = snippet.description,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = TextMutedSlate,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Monospace terminal command block with 1-tap Copy
            Surface(
                onClick = onCopy,
                shape = RoundedCornerShape(10.dp),
                color = NightBgDeep,
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 11.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = snippet.commandText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        ),
                        color = DoomEmerald.copy(alpha = 0.94f),
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = onCopy,
                        shape = RoundedCornerShape(8.dp),
                        color = ArcReactorCyan.copy(alpha = 0.14f),
                        border = BorderStroke(0.8.dp, ArcReactorCyan.copy(alpha = 0.42f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copiar snippet",
                                tint = ArcReactorCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Copiar",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.5.sp
                                ),
                                color = ArcReactorCyan
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnippetEditorDialog(
    draft: SnippetEditorDraft,
    onDismiss: () -> Unit,
    onUpdateDraft: ((SnippetEditorDraft) -> SnippetEditorDraft) -> Unit,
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
                text = if (draft.editingId == null) "Nuevo snippet / comando" else "Editar snippet",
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
                    text = "Categoría",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMutedSlate
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SnippetCategory.entries.forEach { cat ->
                        val selected = draft.category == cat
                        val accent = cat.accentColor()
                        FilterChip(
                            selected = selected,
                            onClick = { onUpdateDraft { it.copy(category = cat) } },
                            label = { Text(cat.labelEs, fontSize = 11.sp) },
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
                    label = { Text("Título corto") },
                    singleLine = true,
                    colors = snippetFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = draft.commandText,
                    onValueChange = { v -> onUpdateDraft { it.copy(commandText = v) } },
                    label = { Text("Comando o código") },
                    minLines = 2,
                    maxLines = 5,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    colors = snippetFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = draft.description,
                    onValueChange = { v -> onUpdateDraft { it.copy(description = v) } },
                    label = { Text("Descripción o notas (opcional)") },
                    maxLines = 3,
                    colors = snippetFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Fijar en Favoritos",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextStarlight
                    )
                    Switch(
                        checked = draft.isFavorite,
                        onCheckedChange = { checked -> onUpdateDraft { it.copy(isFavorite = checked) } },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = StarkGold,
                            checkedTrackColor = StarkGold.copy(alpha = 0.30f)
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = Color(0xFF04141F)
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
private fun SnippetsBackupDialog(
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
                text = "Backup Snippets",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exporta o restaura tus $totalCount comandos en un archivo JSON local para compartir entre dispositivos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                Button(
                    onClick = onExportJson,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcReactorCyan,
                        contentColor = Color(0xFF04141F)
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
private fun snippetFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcReactorCyan,
    unfocusedBorderColor = MinimalHairline,
    focusedTextColor = TextMoonlight,
    unfocusedTextColor = TextMoonlight,
    focusedLabelColor = ArcReactorCyan,
    unfocusedLabelColor = TextMutedSlate
)
