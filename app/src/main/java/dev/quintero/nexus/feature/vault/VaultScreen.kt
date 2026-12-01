package dev.quintero.nexus.feature.vault

import android.app.Activity
import android.app.KeyguardManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.ElectricIndigoBright
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.MoonlightCyan
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusKpiTile
import dev.quintero.nexus.core.design.NexusMinimalIconBadge
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardElevated
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.NightGlassHighlight
import dev.quintero.nexus.core.design.NightSubtleElevated
import dev.quintero.nexus.core.design.NocturnalAmber
import dev.quintero.nexus.core.design.ObsidianGlass
import dev.quintero.nexus.core.design.SyncSuccessGreen
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.VaultVioletContainer
import dev.quintero.nexus.core.design.VaultVioletSoft
import dev.quintero.nexus.core.design.WorkoutTealSoft
import dev.quintero.nexus.core.util.BackupShareHelper
import dev.quintero.nexus.core.util.DateTimeHelper
import dev.quintero.nexus.feature.schedule.UniversityScheduleRepository
import kotlinx.coroutines.delay

fun VaultCategory.iconVector(): ImageVector = when (this) {
    VaultCategory.COMMAND -> Icons.Outlined.Code
    VaultCategory.SSH_LAB -> Icons.Outlined.Terminal
    VaultCategory.CREDENTIAL -> Icons.Outlined.Key
    VaultCategory.LINK -> Icons.Outlined.Link
    VaultCategory.NOTE -> Icons.Outlined.Lock
}

fun VaultCategory.accentColor(): Color = when (this) {
    VaultCategory.COMMAND -> MoonlightCyan
    VaultCategory.SSH_LAB -> WorkoutTealSoft
    VaultCategory.CREDENTIAL -> NocturnalAmber
    VaultCategory.LINK -> ElectricIndigoBright
    VaultCategory.NOTE -> VaultVioletSoft
}

private fun copyToClipboard(context: Context, label: String, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun VaultModuleScreen(
    viewModel: VaultViewModel,
    onBackToHub: () -> Unit,
    isAppPinEnabled: Boolean = false,
    onOpenAppSecurity: (() -> Unit)? = null
) {
    BackHandler(enabled = true) {
        onBackToHub()
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val keyguardManager = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val isDeviceSecure = keyguardManager?.isDeviceSecure == true

    // Auto-lock Vault cleanly if optional per-Vault lock is enabled
    DisposableEffect(viewModel) {
        onDispose {
            viewModel.onVaultScreenLeft()
        }
    }

    val deviceAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.unlockWithSystemCredential()
        } else {
            viewModel.showToast("Autenticación cancelada", positive = false)
        }
    }

    val launchDeviceCredential: () -> Unit = {
        @Suppress("DEPRECATION")
        val confirmIntent = keyguardManager?.createConfirmDeviceCredentialIntent(
            "Bóveda rápida · Nexus Prime",
            "Confirma con el PIN o patrón de tu dispositivo"
        )
        if (confirmIntent != null) {
            deviceAuthLauncher.launch(confirmIntent)
        } else {
            viewModel.showToast("Configura un PIN/patrón en los ajustes de Android", positive = false)
        }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2600)
            viewModel.clearToast()
        }
    }

    val saveDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val json = viewModel.exportBackupJson()
            BackupShareHelper.writeJsonToUri(context, uri, json)
                .onSuccess {
                    viewModel.dismissBackupDialog()
                    viewModel.showToast("Backup de Bóveda descargado")
                }
                .onFailure {
                    viewModel.showToast("No se pudo guardar el backup", positive = false)
                }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            BackupShareHelper.readTextFromUri(context, uri)
                .onSuccess { viewModel.importBackupJson(it) }
                .onFailure { viewModel.showToast("Error al leer el archivo", positive = false) }
        }
    }

    Scaffold(
        containerColor = NightBgDeep,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            NexusModuleTopBar(
                title = "Bóveda rápida",
                subtitle = "Comandos, SSH Lab, enlaces y credenciales E2EE",
                icon = NexusIcons.Vault,
                accentColor = VaultVioletSoft,
                iconContainerColor = VaultVioletContainer,
                onBackToHub = onBackToHub,
                backTestTag = "vault_back_to_hub",
                actions = {
                    if (!state.isVaultLocked) {
                        if (state.revealedIds.isNotEmpty()) {
                            Surface(
                                onClick = viewModel::lockAllSecrets,
                                shape = CircleShape,
                                color = NocturnalAmber.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, NocturnalAmber.copy(alpha = 0.4f)),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.VisibilityOff,
                                        contentDescription = "Ocultar secretos visibles",
                                        tint = NocturnalAmber,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = {
                                if (onOpenAppSecurity != null && !state.securityConfig.lockEnabled) {
                                    onOpenAppSecurity()
                                } else {
                                    viewModel.openSecurityDialog()
                                }
                            },
                            shape = CircleShape,
                            color = if (isAppPinEnabled || state.securityConfig.lockEnabled) {
                                DoomEmerald.copy(alpha = 0.14f)
                            } else {
                                ObsidianGlass
                            },
                            border = BorderStroke(
                                0.85.dp,
                                if (isAppPinEnabled || state.securityConfig.lockEnabled) {
                                    DoomEmerald.copy(alpha = 0.45f)
                                } else {
                                    MinimalHairline
                                }
                            ),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("vault_security_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = "Seguridad",
                                    tint = if (isAppPinEnabled || state.securityConfig.lockEnabled) {
                                        DoomEmerald
                                    } else {
                                        TextStarlight
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = viewModel::openBackupDialog,
                            shape = CircleShape,
                            color = NightCardSurface,
                            border = BorderStroke(1.dp, MinimalHairline),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Backup,
                                    contentDescription = "Backup JSON",
                                    tint = TextStarlight,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = { viewModel.openNewEntryEditor() },
                            shape = RoundedCornerShape(50),
                            color = VaultVioletSoft,
                            modifier = Modifier.testTag("vault_add_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = Color(0xFF0E091A),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Nuevo",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0E091A)
                                )
                            }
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
            if (state.isVaultLocked) {
                VaultLockScreen(
                    securityConfig = state.securityConfig,
                    isDeviceSecure = isDeviceSecure,
                    pinErrorMessage = state.pinErrorMessage,
                    lockoutUntilMillis = state.pinLockoutUntilMillis,
                    onSubmitPin = viewModel::unlockWithCustomPin,
                    onRequestDeviceCredential = launchDeviceCredential
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                item(key = "vault_kpis") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NexusKpiTile(
                            label = "Comandos / Lab",
                            value = "${state.commandsCount}",
                            subtitle = "Listos para copiar",
                            accentColor = MoonlightCyan,
                            icon = Icons.Outlined.Terminal,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "Fijados",
                            value = "${state.pinnedCount}",
                            subtitle = if (state.onlyPinned) "Filtro activo" else "Acceso rápido",
                            accentColor = VaultVioletSoft,
                            icon = Icons.Outlined.PushPin,
                            onClick = viewModel::toggleOnlyPinned,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "Secretos E2EE",
                            value = "${state.secretsCount}",
                            subtitle = if (state.revealedIds.isEmpty()) "Enmascarados" else "${state.revealedIds.size} visibles",
                            accentColor = NocturnalAmber,
                            icon = Icons.Outlined.Key,
                            onClick = if (state.revealedIds.isNotEmpty()) viewModel::lockAllSecrets else null,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item(key = "vault_search_and_filters") {
                    VaultSearchAndFilterBar(
                        state = state,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectSubject = viewModel::selectSubjectTag,
                        onTogglePinned = viewModel::toggleOnlyPinned
                    )
                }

                if (state.visibleEntries.isEmpty()) {
                    item(key = "vault_empty") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = NightCardSurface,
                            border = BorderStroke(1.dp, MinimalHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Shield,
                                    contentDescription = null,
                                    tint = VaultVioletSoft,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = "No hay elementos que coincidan con el filtro",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextMoonlight
                                )
                                Text(
                                    text = "Guarda comandos de terminal, conexiones SSH de laboratorio, enlaces o tokens protegidos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate
                                )
                            }
                        }
                    }
                } else {
                    items(state.visibleEntries, key = { it.id }) { entry ->
                        val isRevealed = !entry.isSecret || (entry.id in state.revealedIds)
                        VaultEntryCard(
                            entry = entry,
                            isRevealed = isRevealed,
                            onCopyPrimary = {
                                copyToClipboard(context, entry.title, entry.payload)
                                viewModel.showToast("Copiado: ${entry.title}")
                            },
                            onCopySecondary = {
                                if (entry.secondaryValue.isNotBlank()) {
                                    copyToClipboard(context, "${entry.title} (ref)", entry.secondaryValue)
                                    viewModel.showToast("Referencia copiada al portapapeles")
                                }
                            },
                            onOpenUrl = {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(entry.payload.trim()))
                                    context.startActivity(intent)
                                }.onFailure {
                                    viewModel.showToast("No se pudo abrir el enlace", positive = false)
                                }
                            },
                            onToggleReveal = { viewModel.toggleRevealEntry(entry.id) },
                            onTogglePin = { viewModel.togglePin(entry) },
                            onEdit = { viewModel.openEditEntryEditor(entry) }
                        )
                    }
                }
            }
            }

            // Toast Notification
            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp, start = 16.dp, end = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (state.toastPositive) NightCardElevated else ConflictWarningRed.copy(alpha = 0.92f),
                    border = BorderStroke(
                        1.dp,
                        if (state.toastPositive) VaultVioletSoft.copy(alpha = 0.45f) else ConflictWarningRed
                    )
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextMoonlight,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (!state.isVaultLocked && state.editorDraft != null) {
        VaultEntryEditorSheet(
            draft = state.editorDraft!!,
            onUpdate = viewModel::updateEditorDraft,
            onSave = viewModel::saveEditorDraft,
            onDelete = { id -> viewModel.deleteEntry(id) },
            onDismiss = viewModel::dismissEditor
        )
    }

    if (!state.isVaultLocked && state.showBackupDialog) {
        VaultBackupDialog(
            entriesCount = state.totalCount,
            onDismiss = viewModel::dismissBackupDialog,
            onSaveFile = {
                val fileName = "nexus_vault_${DateTimeHelper.todayIso()}.json"
                saveDocumentLauncher.launch(fileName)
            },
            onShareFile = {
                val fileName = "nexus_vault_${DateTimeHelper.todayIso()}.json"
                BackupShareHelper.shareJsonFile(
                    context = context,
                    fileName = fileName,
                    jsonContent = viewModel.exportBackupJson(),
                    chooserTitle = "Compartir backup de Bóveda",
                    subject = "Backup Nexus Bóveda"
                )
                viewModel.dismissBackupDialog()
            },
            onImportFile = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }

    if (!state.isVaultLocked && state.showSecurityDialog) {
        VaultSecuritySettingsDialog(
            config = state.securityConfig,
            isDeviceSecure = isDeviceSecure,
            onDismiss = viewModel::dismissSecurityDialog,
            onSavePin = viewModel::configureCustomPinLock,
            onEnableSystemOnlyLock = viewModel::enableSystemCredentialLock,
            onToggleAllowSystemFallback = viewModel::setAllowSystemCredentialFallback,
            onToggleFlagSecure = viewModel::toggleFlagSecure,
            onLockNow = viewModel::lockVaultNow,
            onDisableLock = viewModel::disableVaultLock
        )
    }
}

@Composable
private fun VaultLockScreen(
    securityConfig: VaultSecurityConfig,
    isDeviceSecure: Boolean,
    pinErrorMessage: String?,
    lockoutUntilMillis: Long,
    onSubmitPin: (String) -> Unit,
    onRequestDeviceCredential: () -> Unit
) {
    var pinBuffer by remember { mutableStateOf("") }
    var remainingSecs by remember(lockoutUntilMillis) { mutableStateOf(0L) }

    LaunchedEffect(lockoutUntilMillis) {
        while (lockoutUntilMillis > System.currentTimeMillis()) {
            remainingSecs = ((lockoutUntilMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(1L)
            delay(500L)
        }
        remainingSecs = 0L
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))
        NexusMinimalIconBadge(
            icon = NexusIcons.Vault,
            accentColor = VaultVioletSoft,
            containerSize = 60.dp,
            iconSize = 28.dp,
            cornerRadius = 18.dp
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Bóveda protegida",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = TextMoonlight
            )
            Text(
                text = if (securityConfig.hasCustomPin) {
                    "Introduce tu PIN táctil (sin usar lector de huellas)"
                } else {
                    "Desbloquea con el PIN o patrón de tu dispositivo"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedSlate,
                textAlign = TextAlign.Center
            )
        }

        if (securityConfig.hasCustomPin) {
            // Visual PIN indicator dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                val totalDots = pinBuffer.length.coerceAtLeast(4).coerceAtMost(8)
                repeat(totalDots) { idx ->
                    val filled = idx < pinBuffer.length
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(
                                if (filled) VaultVioletSoft else ObsidianGlass
                            )
                            .border(
                                1.dp,
                                if (filled) VaultVioletSoft else MinimalHairline,
                                CircleShape
                            )
                    )
                }
            }

            if (!pinErrorMessage.isNullOrBlank()) {
                Text(
                    text = if (remainingSecs > 0L) "Espera ${remainingSecs}s antes de reintentar" else pinErrorMessage,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ConflictWarningRed,
                    textAlign = TextAlign.Center
                )
            }

            // Ergonomic 3x4 Stark Obsidian numeric keypad
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("DEL", "0", "OK")
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.width(264.dp)
            ) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        row.forEach { key ->
                            val isAction = key == "OK" || key == "DEL"
                            val enabled = remainingSecs == 0L && (key != "OK" || pinBuffer.length >= 4)
                            Surface(
                                onClick = {
                                    when (key) {
                                        "DEL" -> if (pinBuffer.isNotEmpty()) pinBuffer = pinBuffer.dropLast(1)
                                        "OK" -> {
                                            if (pinBuffer.length >= 4) {
                                                val attempt = pinBuffer
                                                pinBuffer = ""
                                                onSubmitPin(attempt)
                                            }
                                        }
                                        else -> if (pinBuffer.length < 8) pinBuffer += key
                                    }
                                },
                                enabled = enabled,
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    key == "OK" && enabled -> VaultVioletSoft
                                    isAction -> ObsidianGlass
                                    else -> NightCardSurface
                                },
                                border = BorderStroke(
                                    0.85.dp,
                                    if (key == "OK" && enabled) VaultVioletSoft else MinimalHairline
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (key == "DEL") {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                            contentDescription = "Borrar dígito",
                                            tint = TextStarlight,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (key == "OK" && enabled) Color(0xFF0E091A) else TextMoonlight
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if ((securityConfig.allowSystemCredential || !securityConfig.hasCustomPin) && isDeviceSecure) {
            OutlinedButton(
                onClick = onRequestDeviceCredential,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.85.dp, VaultVioletSoft.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(0.85f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Key,
                    contentDescription = null,
                    tint = VaultVioletSoft,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Usar PIN o patrón del móvil",
                    color = TextMoonlight,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VaultSecuritySettingsDialog(
    config: VaultSecurityConfig,
    isDeviceSecure: Boolean,
    onDismiss: () -> Unit,
    onSavePin: (String, String) -> Unit,
    onEnableSystemOnlyLock: () -> Unit,
    onToggleAllowSystemFallback: (Boolean) -> Unit,
    onToggleFlagSecure: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onDisableLock: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var confirmPinInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = VaultVioletSoft,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Seguridad · Bóveda rápida",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (config.lockEnabled) {
                        "Bloqueo activo al entrar. Optimizado para cristal antiespía (sin depender del lector de huellas)."
                    } else {
                        "Configura un PIN táctil rápido (cifrado PBKDF2 + Android Keystore) o usa el PIN/patrón de tu móvil al entrar."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )

                // Anti-screenshot FLAG_SECURE toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anti-capturas y multitarea oculta",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = "Activa FLAG_SECURE solo dentro de la Bóveda",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }
                    Switch(
                        checked = config.flagSecureEnabled,
                        onCheckedChange = onToggleFlagSecure,
                        colors = SwitchDefaults.colors(checkedThumbColor = DoomEmerald)
                    )
                }

                if (config.hasCustomPin && isDeviceSecure) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Permitir PIN/patrón del móvil",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextMoonlight
                            )
                            Text(
                                text = "Botón alternativo en la pantalla de bloqueo",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedSlate
                            )
                        }
                        Switch(
                            checked = config.allowSystemCredential,
                            onCheckedChange = onToggleAllowSystemFallback,
                            colors = SwitchDefaults.colors(checkedThumbColor = VaultVioletSoft)
                        )
                    }
                }

                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { v -> pinInput = v.filter { it.isDigit() }.take(8) },
                    label = { Text(if (config.hasCustomPin) "Nuevo PIN táctil (4–8 dígitos)" else "Crear PIN táctil (4–8 dígitos)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPinInput,
                    onValueChange = { v -> confirmPinInput = v.filter { it.isDigit() }.take(8) },
                    label = { Text("Repetir PIN táctil") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSavePin(pinInput, confirmPinInput) },
                    enabled = pinInput.length >= 4 && pinInput == confirmPinInput,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultVioletSoft,
                        contentColor = Color(0xFF0E091A)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (config.hasCustomPin) "Actualizar PIN de Bóveda" else "Activar bloqueo con PIN",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (isDeviceSecure && !config.lockEnabled) {
                    OutlinedButton(
                        onClick = onEnableSystemOnlyLock,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bloquear solo con PIN/patrón del móvil", color = TextMoonlight)
                    }
                }

                if (config.lockEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLockNow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bloquear ahora", color = NocturnalAmber)
                        }
                        TextButton(
                            onClick = onDisableLock,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Desactivar bloqueo", color = ConflictWarningRed)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextStarlight)
            }
        }
    )
}

@Composable
private fun VaultSearchAndFilterBar(
    state: VaultUiState,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (VaultCategory?) -> Unit,
    onSelectSubject: (String?) -> Unit,
    onTogglePinned: () -> Unit
) {
    val scheduleAbbrs = remember {
        UniversityScheduleRepository.subjects.map { it.abbr.trim().uppercase() }.filter { it.isNotBlank() }
    }
    val allTags = remember(state.availableSubjectTags, scheduleAbbrs) {
        (scheduleAbbrs + state.availableSubjectTags + listOf("SO", "LAB", "GIT", "API"))
            .distinct()
            .take(10)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    "Buscar comando, asignatura, IP, SSH o etiqueta...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = VaultVioletSoft,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Limpiar búsqueda",
                            tint = TextMutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NightCardSurface,
                unfocusedContainerColor = NightCardSurface,
                focusedBorderColor = VaultVioletSoft.copy(alpha = 0.65f),
                unfocusedBorderColor = MinimalHairline,
                focusedTextColor = TextMoonlight,
                unfocusedTextColor = TextMoonlight
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("vault_search_input")
        )

        // Category pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = state.selectedCategory == null && !state.onlyPinned,
                onClick = {
                    onSelectCategory(null)
                    if (state.onlyPinned) onTogglePinned()
                },
                label = { Text("Todos (${state.totalCount})") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VaultVioletSoft.copy(alpha = 0.18f),
                    selectedLabelColor = VaultVioletSoft,
                    containerColor = NightCardSurface,
                    labelColor = TextStarlight
                )
            )

            FilterChip(
                selected = state.onlyPinned,
                onClick = onTogglePinned,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                label = { Text("Fijados") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ExamLimeSoft.copy(alpha = 0.18f),
                    selectedLabelColor = ExamLimeSoft,
                    selectedLeadingIconColor = ExamLimeSoft,
                    containerColor = NightCardSurface,
                    labelColor = TextStarlight
                )
            )

            VaultCategory.entries.forEach { cat ->
                val active = state.selectedCategory == cat
                val accent = cat.accentColor()
                FilterChip(
                    selected = active,
                    onClick = { onSelectCategory(cat) },
                    leadingIcon = {
                        Icon(
                            imageVector = cat.iconVector(),
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    label = { Text(cat.pluralLabelEs) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.18f),
                        selectedLabelColor = accent,
                        selectedLeadingIconColor = accent,
                        containerColor = NightCardSurface,
                        labelColor = TextStarlight
                    )
                )
            }
        }

        // Subject / tag quick filter row
        if (allTags.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                allTags.forEach { tag ->
                    val selected = state.selectedSubjectTag.equals(tag, ignoreCase = true)
                    Surface(
                        onClick = { onSelectSubject(tag) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) VaultVioletSoft.copy(alpha = 0.20f) else NightSubtleElevated,
                        border = BorderStroke(
                            1.dp,
                            if (selected) VaultVioletSoft.copy(alpha = 0.55f) else MinimalHairline
                        )
                    ) {
                        Text(
                            text = "#$tag",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) VaultVioletSoft else TextMutedSlate,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultEntryCard(
    entry: VaultEntryEntity,
    isRevealed: Boolean,
    onCopyPrimary: () -> Unit,
    onCopySecondary: () -> Unit,
    onOpenUrl: () -> Unit,
    onToggleReveal: () -> Unit,
    onTogglePin: () -> Unit,
    onEdit: () -> Unit
) {
    val category = VaultCategory.fromName(entry.category)
    val accent = category.accentColor()
    val displayPayload = if (isRevealed) entry.payload else VaultDomainHelper.maskPayload(entry.payload)
    val isUrl = VaultDomainHelper.isLikelyWebUrl(entry.payload)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NightCardSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    accent.copy(alpha = if (entry.isPinned) 0.45f else 0.25f),
                    NightGlassHighlight,
                    MinimalHairline
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Header: Icon, Badges, Title, Pin & Edit actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(accent.copy(alpha = 0.14f))
                            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = category.iconVector(),
                            contentDescription = category.labelEs,
                            tint = accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = accent.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = entry.subjectTag.ifBlank { "GENERAL" },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = category.labelEs,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedSlate
                            )
                            if (entry.isSecret) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = NocturnalAmber.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "PROTEGIDO",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = NocturnalAmber,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextMoonlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Fijar arriba",
                            tint = if (entry.isPinned) VaultVioletSoft else TextMutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Editar",
                            tint = TextMutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Code / Command / Credential Monospace Box with 1-tap copy & reveal
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = NightBgDeep,
                border = BorderStroke(1.dp, MinimalHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = displayPayload,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            lineHeight = 18.sp
                        ),
                        color = if (isRevealed) TextMoonlight else NocturnalAmber,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (entry.isSecret) {
                            Surface(
                                onClick = onToggleReveal,
                                shape = RoundedCornerShape(8.dp),
                                color = NightCardSurface,
                                border = BorderStroke(1.dp, MinimalHairline),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isRevealed) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (isRevealed) "Ocultar" else "Mostrar",
                                        tint = TextStarlight,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        if (isUrl) {
                            Surface(
                                onClick = onOpenUrl,
                                shape = RoundedCornerShape(8.dp),
                                color = ElectricIndigoBright.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, ElectricIndigoBright.copy(alpha = 0.35f)),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInNew,
                                        contentDescription = "Abrir enlace",
                                        tint = ElectricIndigoBright,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onCopyPrimary,
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copiar",
                                    tint = accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Copiar",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = accent
                                )
                            }
                        }
                    }
                }
            }

            // Secondary metadata & notes row
            if (entry.secondaryValue.isNotBlank() || entry.notes.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (entry.notes.isNotBlank()) {
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    if (entry.secondaryValue.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onCopySecondary,
                            shape = RoundedCornerShape(8.dp),
                            color = NightSubtleElevated,
                            border = BorderStroke(1.dp, MinimalHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = entry.secondaryValue,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = TextStarlight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    tint = TextMutedSlate,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultEntryEditorSheet(
    draft: VaultEditorDraft,
    onUpdate: ((VaultEditorDraft) -> VaultEditorDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val subjectSuggestions = remember {
        (UniversityScheduleRepository.subjects.map { it.abbr.trim().uppercase() } +
            listOf("SO", "LAB", "GIT", "API", "REDES", "UNI"))
            .filter { it.isNotBlank() }
            .distinct()
            .take(8)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NightCardSurface,
        contentColor = TextMoonlight
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (draft.editingId == null) "Nuevo elemento en Bóveda" else "Editar elemento",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextMoonlight
            )

            // Category picker
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VaultCategory.entries.forEach { cat ->
                    val selected = draft.category == cat
                    val accent = cat.accentColor()
                    FilterChip(
                        selected = selected,
                        onClick = {
                            onUpdate {
                                it.copy(
                                    category = cat,
                                    isSecret = if (cat == VaultCategory.CREDENTIAL) true else it.isSecret
                                )
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.iconVector(),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(cat.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            selectedLabelColor = accent,
                            selectedLeadingIconColor = accent,
                            containerColor = NightBgDeep,
                            labelColor = TextStarlight
                        )
                    )
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { v -> onUpdate { it.copy(title = v) } },
                label = { Text("Título descriptivo") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Subject / context tag
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = draft.subjectTag,
                    onValueChange = { v -> onUpdate { it.copy(subjectTag = v.uppercase()) } },
                    label = { Text("Etiqueta / Asignatura (ej. SO, LAB, GIT)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjectSuggestions.forEach { tag ->
                        Surface(
                            onClick = { onUpdate { it.copy(subjectTag = tag) } },
                            shape = RoundedCornerShape(8.dp),
                            color = if (draft.subjectTag == tag) VaultVioletSoft.copy(alpha = 0.22f) else NightBgDeep,
                            border = BorderStroke(
                                1.dp,
                                if (draft.subjectTag == tag) VaultVioletSoft else MinimalHairline
                            )
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = if (draft.subjectTag == tag) VaultVioletSoft else TextMutedSlate,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = draft.payload,
                onValueChange = { v -> onUpdate { it.copy(payload = v) } },
                label = { Text(draft.category.primaryHintEs) },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.secondaryValue,
                onValueChange = { v -> onUpdate { it.copy(secondaryValue = v) } },
                label = { Text(draft.category.secondaryHintEs) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = draft.notes,
                onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                label = { Text("Notas o instrucciones (opcional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Switches: Secret masking & Pinning
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ocultar valor como secreto (••••)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextMoonlight
                    )
                    Text(
                        text = "Requiere pulsar el icono del ojo para revelar en pantalla",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMutedSlate
                    )
                }
                Switch(
                    checked = draft.isSecret,
                    onCheckedChange = { checked -> onUpdate { it.copy(isSecret = checked) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = NocturnalAmber)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Fijar en acceso rápido superior",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextMoonlight
                )
                Switch(
                    checked = draft.isPinned,
                    onCheckedChange = { checked -> onUpdate { it.copy(isPinned = checked) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = VaultVioletSoft)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (draft.editingId != null) {
                    OutlinedButton(
                        onClick = { onDelete(draft.editingId) },
                        border = BorderStroke(1.dp, ConflictWarningRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ConflictWarningRed)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Eliminar")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = TextMutedSlate)
                }
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultVioletSoft,
                        contentColor = Color(0xFF0E091A)
                    )
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun VaultBackupDialog(
    entriesCount: Int,
    onDismiss: () -> Unit,
    onSaveFile: () -> Unit,
    onShareFile: () -> Unit,
    onImportFile: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Backup JSON · Bóveda rápida",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exporta tus $entriesCount elementos (comandos, SSH, enlaces y credenciales) o restaura un archivo JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                Button(
                    onClick = onSaveFile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultVioletSoft,
                        contentColor = Color(0xFF0E091A)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Guardar JSON en dispositivo", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onShareFile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartir backup", color = TextMoonlight)
                }
                OutlinedButton(
                    onClick = onImportFile,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Importar desde archivo JSON", color = SyncSuccessGreen)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextStarlight)
            }
        }
    )
}
