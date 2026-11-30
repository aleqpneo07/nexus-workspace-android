package dev.quintero.nexus.feature.usage

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.CalendarImportedPurple
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.MoonlightCyanContainer
import dev.quintero.nexus.core.design.NexusAccentCard
import dev.quintero.nexus.core.design.NexusHudBackdrop
import dev.quintero.nexus.core.design.NexusKpiTile
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NexusSectionHeader
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardElevated
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.NightGlassHighlight
import dev.quintero.nexus.core.design.NightSubtleElevated
import dev.quintero.nexus.core.design.NocturnalAmber
import dev.quintero.nexus.core.design.StarkCrimson
import dev.quintero.nexus.core.design.StarkGold
import dev.quintero.nexus.core.design.SyncSuccessGreen
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.rememberArmorShape
import dev.quintero.nexus.core.util.BackupShareHelper
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private fun categoryAccent(category: String): Color = when (category) {
    "Social" -> StarkCrimson
    "Multimedia" -> StarkGold
    "Productividad" -> DoomEmerald
    "Navegación" -> ArcReactorCyan
    "Juegos" -> CalendarImportedPurple
    else -> ExamLimeSoft
}

@Composable
fun UsageModuleScreen(
    viewModel: UsageViewModel,
    onBackToHub: () -> Unit
) {
    BackHandler(enabled = true) {
        onBackToHub()
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshUsageStats()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
            scope.launch {
                val json = viewModel.exportBackupJsonAsync()
                BackupShareHelper.writeJsonToUri(context, uri, json)
                    .onSuccess {
                        viewModel.dismissBackupDialog()
                        viewModel.showToast("Backup de Tiempo de uso descargado")
                    }
                    .onFailure {
                        viewModel.showToast("No se pudo guardar el backup", positive = false)
                    }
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
                title = "Tiempo de uso",
                subtitle = "Bienestar digital, límites diarios y telemetría",
                icon = NexusIcons.Usage,
                accentColor = ArcReactorCyan,
                iconContainerColor = MoonlightCyanContainer,
                onBackToHub = onBackToHub,
                backTestTag = "usage_back_to_hub",
                actions = {
                    Surface(
                        onClick = viewModel::refreshUsageStats,
                        shape = CircleShape,
                        color = NightCardSurface,
                        border = BorderStroke(1.dp, MinimalHairline),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isRefreshing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = ArcReactorCyan
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Actualizar estadísticas",
                                    tint = ArcReactorCyan,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = viewModel::openGoalDialog,
                        shape = CircleShape,
                        color = NightCardSurface,
                        border = BorderStroke(1.dp, MinimalHairline),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Objetivo diario",
                                tint = TextStarlight,
                                modifier = Modifier.size(17.dp)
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
                if (!state.hasPermission) {
                    item(key = "usage_permission_banner") {
                        NexusAccentCard(
                            accentColor = StarkGold,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(StarkGold.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LockOpen,
                                            contentDescription = null,
                                            tint = StarkGold,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Permiso de acceso al uso requerido",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = TextMoonlight
                                        )
                                        Text(
                                            text = "Activa el permiso para que Nexus lea el tiempo real por aplicación en tu dispositivo.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMutedSlate
                                        )
                                    }
                                }
                                Button(
                                    onClick = viewModel::openSystemUsageSettings,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = StarkGold,
                                        contentColor = Color(0xFF141005)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Conceder acceso en Ajustes", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val appInfoIntent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", context.packageName, null)
                                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                                        runCatching { context.startActivity(appInfoIntent) }
                                    },
                                    border = BorderStroke(1.dp, StarkGold.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        "Info de la app (⋮ Permitir ajustes restringidos)",
                                        color = TextStarlight,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }

                // Hero Screen-Time Card
                item(key = "usage_hero") {
                    UsageHeroSummaryCard(
                        state = state,
                        onOpenGoal = viewModel::openGoalDialog
                    )
                }

                // 3 KPI Bento Strip
                item(key = "usage_kpis") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NexusKpiTile(
                            label = "Apps hoy",
                            value = "${state.allApps.size}",
                            subtitle = "Con actividad",
                            accentColor = ArcReactorCyan,
                            icon = Icons.Outlined.Apps,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "Top app",
                            value = state.topApp?.let { UsageDomainHelper.formatDuration(it.durationMinutes) } ?: "0m",
                            subtitle = state.topApp?.appLabel ?: "Sin datos",
                            accentColor = StarkGold,
                            icon = Icons.Outlined.HourglassBottom,
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "Límites",
                            value = "${state.activeRulesCount}",
                            subtitle = if (state.exceededLimitsCount > 0) "${state.exceededLimitsCount} superados" else "Bajo control",
                            accentColor = if (state.exceededLimitsCount > 0) StarkCrimson else DoomEmerald,
                            icon = Icons.Outlined.Timer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Recent History Strip (if snapshots exist)
                if (state.recentSnapshots.isNotEmpty()) {
                    item(key = "usage_history_strip") {
                        UsageRecentHistoryCard(
                            snapshots = state.recentSnapshots.take(7).reversed(),
                            dailyGoalMinutes = state.dailyGoalMinutes
                        )
                    }
                }

                // Search & Category Filters
                item(key = "usage_filters") {
                    UsageFilterBar(
                        state = state,
                        onQueryChange = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategory
                    )
                }

                item(key = "usage_list_header") {
                    NexusSectionHeader(
                        title = "Aplicaciones hoy",
                        trailingText = "${state.visibleApps.size} apps"
                    )
                }

                if (state.visibleApps.isEmpty()) {
                    item(key = "usage_empty") {
                        NexusAccentCard(
                            accentColor = ArcReactorCyan,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.HourglassBottom,
                                    contentDescription = null,
                                    tint = ArcReactorCyan,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = if (state.hasPermission) "Sin actividad registrada para este filtro" else "Esperando permiso de uso",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextMoonlight
                                )
                                Text(
                                    text = "Cuando concedas acceso de uso y uses tus aplicaciones, verás el desglose minuto a minuto y podrás fijar límites diarios.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = state.visibleApps,
                        key = { _, item -> item.packageName }
                    ) { index, app ->
                        UsageAppRowCard(
                            rank = index + 1,
                            app = app,
                            totalMinutes = state.totalMinutes.coerceAtLeast(1),
                            onEditRule = { viewModel.openRuleEditor(app) }
                        )
                    }
                }
            }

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
                        if (state.toastPositive) ArcReactorCyan.copy(alpha = 0.45f) else ConflictWarningRed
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

    if (state.editingRuleDraft != null) {
        UsageRuleEditorDialog(
            draft = state.editingRuleDraft!!,
            onUpdate = viewModel::updateRuleDraft,
            onSave = viewModel::saveRuleDraft,
            onDismiss = viewModel::dismissRuleEditor
        )
    }

    if (state.showGoalDialog) {
        UsageGoalDialog(
            currentGoalMinutes = state.dailyGoalMinutes,
            onSave = viewModel::saveDailyGoal,
            onDismiss = viewModel::dismissGoalDialog
        )
    }

    if (state.showBackupDialog) {
        UsageBackupDialog(
            rulesCount = state.activeRulesCount,
            snapshotsCount = state.recentSnapshots.size,
            onDismiss = viewModel::dismissBackupDialog,
            onSaveFile = {
                val fileName = "nexus_usage_${DateTimeHelper.todayIso()}.json"
                saveDocumentLauncher.launch(fileName)
            },
            onShareFile = {
                scope.launch {
                    val fileName = "nexus_usage_${DateTimeHelper.todayIso()}.json"
                    val json = viewModel.exportBackupJsonAsync()
                    BackupShareHelper.shareJsonFile(
                        context = context,
                        fileName = fileName,
                        jsonContent = json,
                        chooserTitle = "Compartir backup de Tiempo de uso",
                        subject = "Backup Nexus Tiempo de uso"
                    )
                    viewModel.dismissBackupDialog()
                }
            },
            onImportFile = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }
}

@Composable
private fun UsageHeroSummaryCard(
    state: UsageUiState,
    onOpenGoal: () -> Unit
) {
    val barColor = when {
        state.goalPercent >= 100 -> StarkCrimson
        state.goalPercent >= 80 -> StarkGold
        else -> ArcReactorCyan
    }
    val fraction = (state.goalPercent / 100f).coerceIn(0f, 1f)

    NexusAccentCard(
        accentColor = barColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "TIEMPO DE PANTALLA HOY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextMutedSlate
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = UsageDomainHelper.formatDuration(state.totalMinutes),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = TextMoonlight
                        )
                        Text(
                            text = "/ ${UsageDomainHelper.formatDuration(state.dailyGoalMinutes)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextMutedSlate,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenGoal,
                    shape = RoundedCornerShape(10.dp),
                    color = barColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, barColor.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "${state.goalPercent}% objetivo",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = barColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(NightBgDeep)
                    .border(1.dp, MinimalHairline, RoundedCornerShape(50))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(barColor.copy(alpha = 0.75f), barColor)))
                )
            }
        }
    }
}

@Composable
private fun UsageRecentHistoryCard(
    snapshots: List<UsageDailySnapshotEntity>,
    dailyGoalMinutes: Int
) {
    val maxMins = maxOf(dailyGoalMinutes, snapshots.maxOfOrNull { it.totalMinutes } ?: 60).coerceAtLeast(1)

    NexusAccentCard(
        accentColor = DoomEmerald,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "HISTORIAL RECIENTE",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                ),
                color = DoomEmerald
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                snapshots.forEach { snap ->
                    val ratio = (snap.totalMinutes.toFloat() / maxMins.toFloat()).coerceIn(0.08f, 1f)
                    val over = snap.totalMinutes > dailyGoalMinutes
                    val colColor = if (over) StarkCrimson else ArcReactorCyan
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = UsageDomainHelper.formatDuration(snap.totalMinutes),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp
                            ),
                            color = TextMutedSlate,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height((48 * ratio).dp)
                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                .background(colColor.copy(alpha = 0.85f))
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = DateTimeHelper.formatShortDayMonthEs(snap.dateIso),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp
                            ),
                            color = TextStarlight,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageFilterBar(
    state: UsageUiState,
    onQueryChange: (String) -> Unit,
    onSelectCategory: (String?) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    "Buscar aplicación o paquete...",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = ArcReactorCyan,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (state.searchQuery.isNotBlank()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Limpiar",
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
                focusedBorderColor = ArcReactorCyan.copy(alpha = 0.65f),
                unfocusedBorderColor = MinimalHairline,
                focusedTextColor = TextMoonlight,
                unfocusedTextColor = TextMoonlight
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (state.availableCategories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = state.selectedCategory == null,
                    onClick = { onSelectCategory(null) },
                    label = { Text("Todas (${state.allApps.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ArcReactorCyan.copy(alpha = 0.18f),
                        selectedLabelColor = ArcReactorCyan,
                        containerColor = NightCardSurface,
                        labelColor = TextStarlight
                    )
                )
                state.availableCategories.forEach { cat ->
                    val accent = categoryAccent(cat)
                    FilterChip(
                        selected = state.selectedCategory == cat,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.18f),
                            selectedLabelColor = accent,
                            containerColor = NightCardSurface,
                            labelColor = TextStarlight
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberAppIconBitmap(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            drawable.toBitmap(width = 96, height = 96).asImageBitmap()
        }.getOrNull()
    }
}

@Composable
private fun UsageAppRowCard(
    rank: Int,
    app: UsageAppStatItem,
    totalMinutes: Int,
    onEditRule: () -> Unit
) {
    val accent = categoryAccent(app.categoryTag)
    val exceeded = UsageDomainHelper.isLimitExceeded(app.durationMinutes, app.dailyLimitMinutes)
    val share = (app.durationMinutes.toFloat() / totalMinutes.toFloat()).coerceIn(0.03f, 1f)
    val cardColor = if (exceeded) StarkCrimson else accent
    val shape = rememberArmorShape(10.dp)

    Surface(
        shape = shape,
        color = NightCardSurface,
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(cardColor.copy(alpha = 0.35f), NightGlassHighlight))
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditRule)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val appIcon = rememberAppIconBitmap(app.packageName)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(cardColor.copy(alpha = 0.14f))
                        .border(1.dp, cardColor.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (appIcon != null) {
                        Image(
                            bitmap = appIcon,
                            contentDescription = app.appLabel,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = cardColor
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.appLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "#$rank",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = cardColor
                        )
                        Text("·", color = TextMutedSlate, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = app.categoryTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = accent
                        )
                        if (app.launchesCount > 0) {
                            Text("·", color = TextMutedSlate, style = MaterialTheme.typography.labelSmall)
                            Text(
                                text = "${app.launchesCount} aperturas",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedSlate
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = UsageDomainHelper.formatDuration(app.durationMinutes),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = cardColor
                    )
                    Text(
                        text = if (app.dailyLimitMinutes > 0) {
                            if (exceeded) "Límite ${app.dailyLimitMinutes}m superado"
                            else "Límite ${app.dailyLimitMinutes}m"
                        } else {
                            "Fijar límite"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (exceeded) StarkCrimson else TextMutedSlate
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(NightBgDeep)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(share)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(cardColor)
                )
            }
        }
    }
}

@Composable
private fun UsageRuleEditorDialog(
    draft: UsageRuleDraft,
    onUpdate: ((UsageRuleDraft) -> UsageRuleDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Límite diario · ${draft.appLabel}",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Define un máximo diario en minutos (deja 0 o vacío para quitar el límite).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                OutlinedTextField(
                    value = draft.limitMinutesInput,
                    onValueChange = { v -> onUpdate { it.copy(limitMinutesInput = v) } },
                    label = { Text("Límite diario (minutos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("30", "45", "60", "90").forEach { preset ->
                        Surface(
                            onClick = { onUpdate { it.copy(limitMinutesInput = preset) } },
                            shape = RoundedCornerShape(8.dp),
                            color = NightSubtleElevated,
                            border = BorderStroke(1.dp, MinimalHairline)
                        ) {
                            Text(
                                text = "${preset}m",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = ArcReactorCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = Color(0xFF06131E)
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextMutedSlate)
            }
        }
    )
}

@Composable
private fun UsageGoalDialog(
    currentGoalMinutes: Int,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var input by remember(currentGoalMinutes) { mutableStateOf(currentGoalMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Objetivo diario de pantalla",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Establece tu meta máxima diaria en minutos (ej. 180 = 3h, 240 = 4h).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Minutos diarios (30 - 960)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(input) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = Color(0xFF06131E)
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextMutedSlate)
            }
        }
    )
}

@Composable
private fun UsageBackupDialog(
    rulesCount: Int,
    snapshotsCount: Int,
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
                text = "Backup JSON · Tiempo de uso",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exporta tus $rulesCount límites por aplicación y $snapshotsCount resúmenes diarios.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                Button(
                    onClick = onSaveFile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcReactorCyan,
                        contentColor = Color(0xFF06131E)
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
