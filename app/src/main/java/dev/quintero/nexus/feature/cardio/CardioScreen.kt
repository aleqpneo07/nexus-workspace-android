package dev.quintero.nexus.feature.cardio

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.Landscape
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.CardioOrangeContainer
import dev.quintero.nexus.core.design.CardioOrangeSoft
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.ElectricIndigoBright
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.MoonlightCyan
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
import dev.quintero.nexus.core.design.StarkCrimson
import dev.quintero.nexus.core.design.StarkGold
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.VaultVioletSoft
import dev.quintero.nexus.core.design.rememberArmorShape
import dev.quintero.nexus.core.util.BackupShareHelper
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun CardioSportType.iconVector(): ImageVector = when (this) {
    CardioSportType.RUNNING -> Icons.AutoMirrored.Outlined.DirectionsRun
    CardioSportType.WALKING -> Icons.AutoMirrored.Outlined.DirectionsWalk
    CardioSportType.CYCLING -> Icons.AutoMirrored.Outlined.DirectionsBike
    CardioSportType.HIKING -> Icons.Outlined.Landscape
}

fun CardioSportType.accentColor(): Color = when (this) {
    CardioSportType.RUNNING -> CardioOrangeSoft
    CardioSportType.WALKING -> DoomEmerald
    CardioSportType.CYCLING -> ArcReactorCyan
    CardioSportType.HIKING -> StarkGold
}

@Composable
fun CardioModuleScreen(
    viewModel: CardioViewModel,
    onBackToHub: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    BackHandler(enabled = true) {
        if (state.inspectedActivity != null) {
            viewModel.dismissInspectedActivity()
        } else {
            onBackToHub()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onAppForeground()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2700)
            viewModel.clearToast()
        }
    }

    val hcPermissionsLauncher = rememberLauncherForActivityResult(
        contract = HealthConnectBridge.createPermissionsContract()
    ) { granted ->
        viewModel.onHealthPermissionsResult(granted)
    }

    val locationPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val locOk = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionResult(locOk)
        if (locOk) {
            viewModel.startLiveRecording()
        }
    }

    val importGpxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            BackupShareHelper.readTextFromUri(context, uri)
                .onSuccess { viewModel.importGpxContent(it) }
                .onFailure { viewModel.showToast("No se pudo leer el archivo GPX", positive = false) }
        }
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJsonAsync()
                BackupShareHelper.writeJsonToUri(context, uri, json)
                    .onSuccess {
                        viewModel.dismissBackupDialog()
                        viewModel.showToast("Backup de Cardio guardado")
                    }
                    .onFailure {
                        viewModel.showToast("Error al guardar el backup", positive = false)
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
                .onFailure { viewModel.showToast("Error al leer el archivo JSON", positive = false) }
        }
    }

    var pendingExportGpxContent by remember { mutableStateOf<String?>(null) }
    val saveGpxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        val xml = pendingExportGpxContent
        if (uri != null && xml != null) {
            BackupShareHelper.writeJsonToUri(context, uri, xml)
                .onSuccess { viewModel.showToast("Ruta GPX exportada correctamente") }
                .onFailure { viewModel.showToast("No se pudo guardar el GPX", positive = false) }
        }
        pendingExportGpxContent = null
    }

    fun triggerHealthConnectRequest() {
        if (state.hcStatus != HealthConnectStatus.AVAILABLE) {
            HealthConnectBridge.openHealthConnectSettingsOrStore(context)
        } else {
            val launched = runCatching {
                hcPermissionsLauncher.launch(HealthConnectBridge.requiredPermissions)
            }.isSuccess
            if (!launched) {
                HealthConnectBridge.openHealthConnectSettingsOrStore(context)
            }
        }
    }

    fun triggerStartGpsRun() {
        if (CardioTrackingService.hasLocationPermission(context)) {
            viewModel.startLiveRecording()
        } else {
            val req = buildList {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            locationPermissionsLauncher.launch(req)
        }
    }

    Scaffold(
        containerColor = NightBgDeep,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            NexusModuleTopBar(
                title = "Cardio y Rutas",
                subtitle = "GPS estilo Strava · Xiaomi Watch 2 · GPX",
                icon = NexusIcons.Cardio,
                accentColor = CardioOrangeSoft,
                iconContainerColor = CardioOrangeContainer,
                onBackToHub = onBackToHub,
                backTestTag = "cardio_back_to_hub",
                actions = {
                    Surface(
                        onClick = { viewModel.refreshPermissionsAndHealthSync(silent = false) },
                        shape = CircleShape,
                        color = NightCardSurface,
                        border = BorderStroke(1.dp, MinimalHairline),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("cardio_sync_watch_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.isSyncingHealth) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = CardioOrangeSoft
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Sincronizar reloj",
                                    tint = TextStarlight,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = {
                            importGpxLauncher.launch(arrayOf("application/gpx+xml", "application/xml", "text/xml", "*/*"))
                        },
                        shape = CircleShape,
                        color = NightCardSurface,
                        border = BorderStroke(1.dp, MinimalHairline),
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("cardio_import_gpx_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.FileUpload,
                                contentDescription = "Importar GPX",
                                tint = ArcReactorCyan,
                                modifier = Modifier.size(17.dp)
                            )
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
                                contentDescription = "Objetivos",
                                tint = StarkGold,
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
                item(key = "cardio_tabs") {
                    CardioTabSwitcher(
                        activeTab = state.activeTab,
                        isRecordingLive = state.liveState.status != LiveRecordingStatus.IDLE,
                        activitiesCount = state.allActivities.size,
                        onSelectTab = viewModel::selectTab
                    )
                }

                when (state.activeTab) {
                    CardioTab.LIVE_WATCH -> {
                        item(key = "cardio_live_cockpit") {
                            CardioLiveRecorderCockpit(
                                live = state.liveState,
                                weightKg = state.profile.athleteWeightKg,
                                onSelectSport = viewModel::selectLiveSport,
                                onToggleAutoPause = viewModel::toggleAutoPause,
                                onToggleVoiceCues = viewModel::toggleVoiceCues,
                                onStartClick = ::triggerStartGpsRun,
                                onPauseClick = viewModel::pauseLiveRecording,
                                onResumeClick = viewModel::resumeLiveRecording,
                                onFinishClick = viewModel::requestFinishLiveRecording
                            )
                        }

                        item(key = "cardio_watch_steps_card") {
                            XiaomiWatchStepsHeroCard(
                                state = state,
                                onConnectHealthConnect = ::triggerHealthConnectRequest,
                                onToggleXiaomiOnly = viewModel::togglePreferXiaomiOnly,
                                onOpenMiFitness = {
                                    val opened = HealthConnectBridge.openMiFitnessIfInstalled(context)
                                    if (!opened) {
                                        HealthConnectBridge.openHealthConnectSettingsOrStore(context)
                                    }
                                },
                                onOpenHealthSettings = {
                                    HealthConnectBridge.openHealthConnectSettingsOrStore(context)
                                }
                            )
                        }
                    }

                    CardioTab.ACTIVITIES -> {
                        item(key = "cardio_feed_filters") {
                            CardioActivitiesToolbar(
                                totalCount = state.filteredActivities.size,
                                selectedSport = state.selectedSportFilter,
                                onlyWatch = state.onlyWatchFilter,
                                searchQuery = state.searchQuery,
                                onSelectSport = viewModel::selectSportFilter,
                                onToggleWatch = viewModel::toggleOnlyWatchFilter,
                                onSearchChange = viewModel::updateSearchQuery
                            )
                        }

                        if (state.filteredActivities.isEmpty()) {
                            item(key = "cardio_empty_feed") {
                                CardioEmptyFeedCard(
                                    hasAnyActivities = state.allActivities.isNotEmpty(),
                                    onGoRecord = { viewModel.selectTab(CardioTab.LIVE_WATCH) },
                                    onImportGpx = {
                                        importGpxLauncher.launch(arrayOf("application/gpx+xml", "application/xml", "*/*"))
                                    }
                                )
                            }
                        } else {
                            items(
                                items = state.filteredActivities,
                                key = { it.entity.id }
                            ) { item ->
                                StravaStyleActivityCard(
                                    item = item,
                                    onClick = { viewModel.inspectActivity(item.entity.id) }
                                )
                            }
                        }
                    }

                    CardioTab.STATS -> {
                        item(key = "cardio_weekly_volume") {
                            CardioVolumeSummaryCard(state = state)
                        }

                        item(key = "cardio_prs_header") {
                            NexusSectionHeader(
                                title = "Récords Personales (PRs)",
                                trailingText = "${state.allActivities.size} sesiones"
                            )
                        }

                        item(key = "cardio_prs_grid") {
                            CardioPersonalRecordsGrid(prs = state.personalRecords)
                        }
                    }
                }

                item(key = "cardio_bottom_space") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp, start = 20.dp, end = 20.dp)
            ) {
                val pos = state.toastPositive
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (pos) NightCardElevated else ConflictWarningRed.copy(alpha = 0.22f),
                    border = BorderStroke(
                        1.dp,
                        if (pos) CardioOrangeSoft.copy(alpha = 0.55f) else ConflictWarningRed.copy(alpha = 0.65f)
                    )
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (pos) TextMoonlight else ConflictWarningRed,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    state.inspectedActivity?.let { detail ->
        CardioActivityDetailSheet(
            detail = detail,
            onDismiss = viewModel::dismissInspectedActivity,
            onEdit = { viewModel.openEditActivity(detail.entity) },
            onDelete = { viewModel.deleteActivity(detail.entity.id) },
            onSaveGpx = {
                val gpx = CardioTrackEngine.exportToGpx11(detail.entity, detail.points)
                pendingExportGpxContent = gpx
                val cleanName = detail.entity.title
                    .lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .ifBlank { "ruta" }
                saveGpxLauncher.launch("nexus_${cleanName}_${detail.entity.dateIso}.gpx")
            },
            onShareGpx = {
                val gpx = CardioTrackEngine.exportToGpx11(detail.entity, detail.points)
                BackupShareHelper.shareGpxFile(
                    context = context,
                    fileName = "nexus_ruta_${detail.entity.dateIso}.gpx",
                    gpxContent = gpx,
                    chooserTitle = "Compartir ruta GPX",
                    subject = detail.entity.title
                ).onFailure {
                    viewModel.showToast("No se pudo compartir el archivo GPX", positive = false)
                }
            }
        )
    }

    state.editingDraft?.let { draft ->
        CardioEditActivityDialog(
            draft = draft,
            onDismiss = viewModel::dismissEditActivity,
            onSave = { title, sport, notes ->
                viewModel.saveEditedActivity(draft.id, title, sport, notes)
            }
        )
    }

    if (state.showFinishConfirmDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissFinishConfirmDialog,
            containerColor = NightCardSurface,
            titleContentColor = TextMoonlight,
            textContentColor = TextStarlight,
            title = {
                Text(
                    "Finalizar actividad",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Text(
                    "Distancia actual: ${CardioTrackEngine.formatDistanceKm(state.liveState.distanceMeters)} · " +
                        "Tiempo en movimiento: ${CardioTrackEngine.formatChrono(state.liveState.movingDurationMs)}. ¿Quieres guardar la ruta o descartarla?"
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmSaveLiveRecording,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardioOrangeSoft,
                        contentColor = Color(0xFF1A0904)
                    )
                ) {
                    Text("Guardar ruta", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = viewModel::discardLiveRecording) {
                        Text("Descartar", color = ConflictWarningRed)
                    }
                    TextButton(onClick = viewModel::dismissFinishConfirmDialog) {
                        Text("Seguir", color = TextStarlight)
                    }
                }
            }
        )
    }

    if (state.showGoalDialog) {
        CardioGoalDialog(
            profile = state.profile,
            onDismiss = viewModel::dismissGoalDialog,
            onSave = viewModel::saveGoals
        )
    }

    if (state.showBackupDialog) {
        CardioBackupDialog(
            activitiesCount = state.allActivities.size,
            onDismiss = viewModel::dismissBackupDialog,
            onSaveJson = {
                saveBackupLauncher.launch("nexus_cardio_${DateTimeHelper.todayIso()}.json")
            },
            onShareJson = {
                scope.launch {
                    val json = viewModel.exportBackupJsonAsync()
                    BackupShareHelper.shareJsonFile(
                        context = context,
                        fileName = "nexus_cardio_${DateTimeHelper.todayIso()}.json",
                        jsonContent = json,
                        chooserTitle = "Compartir backup de Cardio y Pasos",
                        subject = "Backup Nexus Cardio"
                    )
                    viewModel.dismissBackupDialog()
                }
            },
            onImportJson = {
                importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }
}

@Composable
private fun CardioTabSwitcher(
    activeTab: CardioTab,
    isRecordingLive: Boolean,
    activitiesCount: Int,
    onSelectTab: (CardioTab) -> Unit
) {
    Surface(
        shape = rememberArmorShape(10.dp),
        color = NightCardSurface,
        border = BorderStroke(1.dp, MinimalHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CardioTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val label = when (tab) {
                    CardioTab.LIVE_WATCH -> if (isRecordingLive) "● EN VIVO" else tab.labelEs
                    CardioTab.ACTIVITIES -> if (activitiesCount > 0) "Rutas ($activitiesCount)" else "Rutas"
                    CardioTab.STATS -> "Récords"
                }
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) CardioOrangeSoft.copy(alpha = 0.18f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, CardioOrangeSoft.copy(alpha = 0.55f)) else null,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) CardioOrangeSoft else TextMutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardioLiveRecorderCockpit(
    live: CardioLiveState,
    weightKg: Double,
    onSelectSport: (CardioSportType) -> Unit,
    onToggleAutoPause: () -> Unit,
    onToggleVoiceCues: () -> Unit,
    onStartClick: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onFinishClick: () -> Unit
) {
    val isIdle = live.status == LiveRecordingStatus.IDLE
    val sportAccent = live.sportType.accentColor()
    var followUserOnMap by remember { mutableStateOf(true) }

    val liveKcal = remember(live.sportType, live.movingDurationMs, live.distanceMeters, weightKg) {
        CardioTrackEngine.estimateCaloriesKcal(
            sport = live.sportType,
            movingDurationMs = live.movingDurationMs,
            distanceMeters = live.distanceMeters,
            weightKg = weightKg
        )
    }

    val gpsStatusPair = when {
        live.gpsAccuracyMeters == null -> "GPS En espera" to TextMutedSlate
        live.gpsAccuracyMeters <= 10f -> "GPS Óptimo · ±${live.gpsAccuracyMeters.roundToInt()}m" to DoomEmerald
        live.gpsAccuracyMeters <= 25f -> "GPS Bueno · ±${live.gpsAccuracyMeters.roundToInt()}m" to StarkGold
        else -> "Señal débil · ±${live.gpsAccuracyMeters.roundToInt()}m" to ConflictWarningRed
    }

    NexusAccentCard(
        accentColor = if (isIdle) sportAccent else CardioOrangeSoft,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sport Selector + GPS Accuracy Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GpsFixed,
                        contentDescription = null,
                        tint = gpsStatusPair.second,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = gpsStatusPair.first,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = gpsStatusPair.second
                    )
                }

                if (!isIdle) {
                    val statusBadge = when (live.status) {
                        LiveRecordingStatus.RECORDING -> "GRABANDO" to DoomEmerald
                        LiveRecordingStatus.AUTO_PAUSED -> "AUTO-PAUSA" to StarkGold
                        LiveRecordingStatus.MANUAL_PAUSED -> "PAUSADO" to StarkCrimson
                        LiveRecordingStatus.IDLE -> "" to TextMutedSlate
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusBadge.second.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, statusBadge.second.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = statusBadge.first,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = statusBadge.second,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            if (isIdle) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CardioSportType.entries.forEach { sp ->
                        val selected = sp == live.sportType
                        val col = sp.accentColor()
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectSport(sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = sp.iconVector(),
                                    contentDescription = null,
                                    tint = if (selected) col else TextMutedSlate,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = sp.labelEs,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = col.copy(alpha = 0.18f),
                                selectedLabelColor = col,
                                containerColor = NightSubtleElevated,
                                labelColor = TextStarlight
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MinimalHairline,
                                selectedBorderColor = col.copy(alpha = 0.55f)
                            )
                        )
                    }
                }
            }

            // Live Dark OpenStreetMap Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(225.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, NightGlassHighlight, RoundedCornerShape(16.dp))
            ) {
                CardioDarkOsmMap(
                    points = live.points,
                    currentLat = live.currentLat,
                    currentLon = live.currentLon,
                    followCurrentLocation = followUserOnMap,
                    fitRouteBounds = false,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    onClick = { followUserOnMap = !followUserOnMap },
                    shape = CircleShape,
                    color = NightCardSurface.copy(alpha = 0.88f),
                    border = BorderStroke(
                        1.dp,
                        if (followUserOnMap) ArcReactorCyan.copy(alpha = 0.6f) else MinimalHairline
                    ),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = "Centrar mapa",
                            tint = if (followUserOnMap) ArcReactorCyan else TextMutedSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Giant Strava Telemetry HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "DISTANCIA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = TextMutedSlate
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = CardioTrackEngine.formatDistanceKmValueOnly(live.distanceMeters),
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 34.sp
                            ),
                            color = TextMoonlight
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "km",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = sportAccent,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "TIEMPO EN MOV.",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = TextMutedSlate
                    )
                    Text(
                        text = CardioTrackEngine.formatChrono(live.movingDurationMs),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextMoonlight
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val livePaceLabel = if (live.sportType.prefersSpeedKmh) {
                    CardioTrackEngine.formatSpeedKmh(live.movingDurationMs, live.distanceMeters)
                } else if (live.rollingSpeedMps >= 0.4) {
                    CardioTrackEngine.formatPaceFromSpeedMps(live.rollingSpeedMps)
                } else {
                    CardioTrackEngine.formatPaceMinPerKm(live.movingDurationMs, live.distanceMeters)
                }

                LiveMiniMetricTile(
                    label = if (live.sportType.prefersSpeedKmh) "Velocidad" else "Ritmo",
                    value = livePaceLabel,
                    accent = CardioOrangeSoft,
                    modifier = Modifier.weight(1f)
                )
                LiveMiniMetricTile(
                    label = "Desnivel +",
                    value = "+${live.elevationGainMeters.roundToInt()} m",
                    accent = ArcReactorCyan,
                    modifier = Modifier.weight(1f)
                )
                LiveMiniMetricTile(
                    label = "Energía",
                    value = "$liveKcal kcal",
                    accent = StarkGold,
                    modifier = Modifier.weight(1f)
                )
            }

            live.latestCompletedSplit?.let { split ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DoomEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, DoomEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Último parcial · Km ${split.kmIndex}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = DoomEmerald
                        )
                        Text(
                            text = CardioTrackEngine.formatPaceMinPerKm(split.durationMs, split.distanceMeters),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextMoonlight
                        )
                    }
                }
            }

            // QoL Toggles: Auto-Pause & Voice Km Cues
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TacticalOptionTogglePill(
                    icon = Icons.Outlined.PauseCircle,
                    label = "Auto-pausa",
                    active = live.autoPauseEnabled,
                    onClick = onToggleAutoPause,
                    modifier = Modifier.weight(1f)
                )
                TacticalOptionTogglePill(
                    icon = Icons.Outlined.VolumeUp,
                    label = "Voz cada km",
                    active = live.voiceCuesEnabled,
                    onClick = onToggleVoiceCues,
                    modifier = Modifier.weight(1f)
                )
            }

            // Action Controls
            if (isIdle) {
                Button(
                    onClick = onStartClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardioOrangeSoft,
                        contentColor = Color(0xFF1A0802)
                    ),
                    shape = rememberArmorShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("cardio_start_btn")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "INICIAR ${live.sportType.labelEs.uppercase()}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        )
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (live.status == LiveRecordingStatus.MANUAL_PAUSED) {
                        Button(
                            onClick = onResumeClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DoomEmerald,
                                contentColor = Color(0xFF061A0E)
                            ),
                            shape = rememberArmorShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("REANUDAR", fontWeight = FontWeight.ExtraBold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPauseClick,
                            border = BorderStroke(1.dp, StarkGold.copy(alpha = 0.65f)),
                            shape = rememberArmorShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = null, tint = StarkGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("PAUSAR", color = StarkGold, fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = onFinishClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StarkCrimson,
                            contentColor = Color.White
                        ),
                        shape = rememberArmorShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("FINALIZAR", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveMiniMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = NightSubtleElevated,
        border = BorderStroke(1.dp, MinimalHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.6.sp
                ),
                color = TextMutedSlate,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TacticalOptionTogglePill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(11.dp),
        color = if (active) ArcReactorCyan.copy(alpha = 0.13f) else NightSubtleElevated,
        border = BorderStroke(
            1.dp,
            if (active) ArcReactorCyan.copy(alpha = 0.45f) else MinimalHairline
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) ArcReactorCyan else TextMutedSlate,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$label: ${if (active) "ON" else "OFF"}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                color = if (active) TextMoonlight else TextMutedSlate,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun XiaomiWatchStepsHeroCard(
    state: CardioUiState,
    onConnectHealthConnect: () -> Unit,
    onToggleXiaomiOnly: () -> Unit,
    onOpenMiFitness: () -> Unit,
    onOpenHealthSettings: () -> Unit
) {
    val steps = state.todaySteps.stepsCount
    val goal = state.profile.dailyStepsGoal.coerceAtLeast(1_000)
    val sweep by animateFloatAsState(
        targetValue = (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f) * 270f,
        animationSpec = tween(650),
        label = "steps_sweep"
    )
    val ringColor = if (steps >= goal) DoomEmerald else ArcReactorCyan

    NexusAccentCard(
        accentColor = ringColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Watch,
                        contentDescription = null,
                        tint = ringColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "XIAOMI WATCH 2 · PASOS Y BIOMETRÍA",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.7.sp
                            ),
                            color = ringColor,
                            maxLines = 1
                        )
                        Text(
                            text = if (state.hasHealthPermissions) {
                                state.todaySteps.sourceLabel.ifBlank { "Health Connect conectado" }
                            } else {
                                "Sincronización vía Mi Fitness → Health Connect"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate,
                            maxLines = 1
                        )
                    }
                }

                if (state.hasHealthPermissions) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            onClick = onToggleXiaomiOnly,
                            shape = RoundedCornerShape(50),
                            color = if (state.preferXiaomiOnly) DoomEmerald.copy(alpha = 0.16f) else NightSubtleElevated,
                            border = BorderStroke(
                                1.dp,
                                if (state.preferXiaomiOnly) DoomEmerald.copy(alpha = 0.45f) else MinimalHairline
                            )
                        ) {
                            Text(
                                text = if (state.preferXiaomiOnly) "Solo Reloj" else "Todas HC",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (state.preferXiaomiOnly) DoomEmerald else TextMutedSlate,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            onClick = onOpenMiFitness,
                            shape = RoundedCornerShape(50),
                            color = NightSubtleElevated,
                            border = BorderStroke(1.dp, MinimalHairline)
                        ) {
                            Text(
                                text = "Mi Fitness",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextStarlight,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (!state.hasHealthPermissions) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, ArcReactorCyan.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when (state.hcStatus) {
                                HealthConnectStatus.AVAILABLE ->
                                    "Conecta Health Connect en 1 toque para importar automáticamente los pasos, frecuencia cardíaca, calorías y entrenamientos de tu Xiaomi Watch 2."
                                HealthConnectStatus.UPDATE_REQUIRED ->
                                    "Actualiza la app Health Connect de Google Play para sincronizar tu Xiaomi Watch 2."
                                HealthConnectStatus.UNAVAILABLE ->
                                    "Health Connect no está instalado o activo todavía en el sistema."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextStarlight
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onConnectHealthConnect,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ArcReactorCyan,
                                    contentColor = Color(0xFF04141F)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Conectar reloj (HC)", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onOpenHealthSettings,
                                border = BorderStroke(1.dp, MinimalHairline)
                            ) {
                                Text("Ajustes HC", color = TextStarlight)
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 10.dp.toPx()
                        val pad = sw / 2f
                        val arcSz = Size(size.width - sw, size.height - sw)
                        drawArc(
                            color = NightGlassHighlight,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = Offset(pad, pad),
                            size = arcSz,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                        if (sweep > 0.5f) {
                            drawArc(
                                brush = Brush.sweepGradient(listOf(ArcReactorCyan, ringColor, DoomEmerald)),
                                startAngle = 135f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSz,
                                style = Stroke(width = sw, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = CardioTrackEngine.formatSteps(steps),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = TextMoonlight
                        )
                        Text(
                            text = "/ ${CardioTrackEngine.formatSteps(goal)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.5.sp
                            ),
                            color = TextMutedSlate
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WatchMetricRow(
                        icon = Icons.Outlined.Route,
                        label = "Distancia hoy",
                        value = CardioTrackEngine.formatDistanceKm(state.todaySteps.distanceMeters),
                        color = ArcReactorCyan
                    )
                    WatchMetricRow(
                        icon = Icons.Outlined.LocalFireDepartment,
                        label = "Calorías activas",
                        value = "${state.todaySteps.activeKcal} kcal",
                        color = CardioOrangeSoft
                    )
                    val hrDisplay = when {
                        state.todaySteps.latestHeartRateBpm > 0 && state.todaySteps.maxHeartRateBpm > state.todaySteps.latestHeartRateBpm ->
                            "${state.todaySteps.latestHeartRateBpm} bpm (máx ${state.todaySteps.maxHeartRateBpm})"
                        state.todaySteps.latestHeartRateBpm > 0 ->
                            "${state.todaySteps.latestHeartRateBpm} bpm"
                        state.todaySteps.avgHeartRateBpm > 0 ->
                            "Media ${state.todaySteps.avgHeartRateBpm} bpm"
                        else -> "Sin pulso en HC"
                    }
                    WatchMetricRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        label = "Pulso reloj",
                        value = hrDisplay,
                        color = StarkCrimson
                    )
                }
            }

            // 7-day steps mini bar chart
            if (state.last7DaysSteps.any { it.steps > 0 }) {
                val maxSteps = maxOf(state.last7DaysSteps.maxOf { it.steps }, goal).coerceAtLeast(1_000)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    state.last7DaysSteps.forEach { pt ->
                        val frac = if (pt.steps > 0) (pt.steps.toFloat() / maxSteps.toFloat()).coerceIn(0.08f, 1f) else 0.04f
                        val c = when {
                            pt.steps == 0 -> NightGlassHighlight
                            pt.goalReached -> DoomEmerald
                            else -> ArcReactorCyan.copy(alpha = 0.8f)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.62f)
                                        .fillMaxHeight(frac)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(c)
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = pt.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                color = if (pt.shortLabel == "Hoy") TextMoonlight else TextMutedSlate
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WatchMetricRow(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(NightSubtleElevated)
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = TextMoonlight
        )
    }
}

@Composable
private fun CardioActivitiesToolbar(
    totalCount: Int,
    selectedSport: CardioSportType?,
    onlyWatch: Boolean,
    searchQuery: String,
    onSelectSport: (CardioSportType?) -> Unit,
    onToggleWatch: () -> Unit,
    onSearchChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NexusSectionHeader(
            title = "Historial de Actividades",
            trailingText = "$totalCount sesiones"
        )

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("Buscar carrera, caminata o nota...", color = TextMutedSlate) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextMutedSlate) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Limpiar", tint = TextMutedSlate)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = NightCardSurface,
                unfocusedContainerColor = NightCardSurface,
                focusedBorderColor = CardioOrangeSoft.copy(alpha = 0.65f),
                unfocusedBorderColor = MinimalHairline,
                focusedTextColor = TextMoonlight,
                unfocusedTextColor = TextMoonlight
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = selectedSport == null && !onlyWatch,
                onClick = { onSelectSport(null) },
                label = { Text("Todas", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = CardioOrangeSoft.copy(alpha = 0.2f),
                    selectedLabelColor = CardioOrangeSoft,
                    containerColor = NightCardSurface,
                    labelColor = TextMutedSlate
                )
            )
            CardioSportType.entries.forEach { sp ->
                val sel = selectedSport == sp
                val col = sp.accentColor()
                FilterChip(
                    selected = sel,
                    onClick = { onSelectSport(sp) },
                    label = { Text(sp.labelEs, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = col.copy(alpha = 0.2f),
                        selectedLabelColor = col,
                        containerColor = NightCardSurface,
                        labelColor = TextMutedSlate
                    )
                )
            }
            FilterChip(
                selected = onlyWatch,
                onClick = onToggleWatch,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Watch,
                        contentDescription = null,
                        tint = if (onlyWatch) ArcReactorCyan else TextMutedSlate,
                        modifier = Modifier.size(14.dp)
                    )
                },
                label = { Text("Reloj / HC", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ArcReactorCyan.copy(alpha = 0.2f),
                    selectedLabelColor = ArcReactorCyan,
                    containerColor = NightCardSurface,
                    labelColor = TextMutedSlate
                )
            )
        }
    }
}

@Composable
private fun StravaStyleActivityCard(
    item: CardioActivityDisplayItem,
    onClick: () -> Unit
) {
    val accent = item.sport.accentColor()
    val timeText = remember(item.entity.startTimeMillis) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.entity.startTimeMillis))
    }

    NexusAccentCard(
        accentColor = accent,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.sport.iconVector(),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entity.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${DateTimeHelper.formatHumanDateEs(item.entity.dateIso)} · $timeText",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMutedSlate
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline)
                ) {
                    Text(
                        text = item.source.badgeEs,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextStarlight,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    ActivityStatColumn(
                        label = "Distancia",
                        value = CardioTrackEngine.formatDistanceKm(item.entity.distanceMeters),
                        valueColor = TextMoonlight
                    )
                    ActivityStatColumn(
                        label = if (item.sport.prefersSpeedKmh) "Velocidad" else "Ritmo",
                        value = item.paceOrSpeedLabel,
                        valueColor = accent
                    )
                    ActivityStatColumn(
                        label = "Tiempo",
                        value = CardioTrackEngine.formatChrono(item.entity.movingDurationMs),
                        valueColor = TextStarlight
                    )
                }

                if (item.hasRouteMap) {
                    Box(
                        modifier = Modifier
                            .size(width = 78.dp, height = 56.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NightBgDeep)
                            .border(1.dp, NightGlassHighlight, RoundedCornerShape(10.dp))
                    ) {
                        CardioMiniRouteThumbnail(
                            points = item.previewPoints,
                            accentColor = accent,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            if (item.entity.avgHeartRateBpm > 0 || item.entity.elevationGainMeters >= 5.0 || item.entity.caloriesKcal > 0) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.entity.caloriesKcal > 0) {
                        Text(
                            text = "🔥 ${item.entity.caloriesKcal} kcal",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextMutedSlate
                        )
                    }
                    if (item.entity.elevationGainMeters >= 3.0) {
                        Text(
                            text = "⛰ +${item.entity.elevationGainMeters.roundToInt()} m",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextMutedSlate
                        )
                    }
                    if (item.entity.avgHeartRateBpm > 0) {
                        Text(
                            text = "♥ ${item.entity.avgHeartRateBpm} bpm",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = StarkCrimson
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityStatColumn(
    label: String,
    value: String,
    valueColor: Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = TextMutedSlate
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = valueColor
        )
    }
}

@Composable
private fun CardioEmptyFeedCard(
    hasAnyActivities: Boolean,
    onGoRecord: () -> Unit,
    onImportGpx: () -> Unit
) {
    Surface(
        shape = rememberArmorShape(12.dp),
        color = NightCardSurface,
        border = BorderStroke(1.dp, MinimalHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Map,
                contentDescription = null,
                tint = CardioOrangeSoft,
                modifier = Modifier.size(32.dp)
            )
            Text(
                text = if (hasAnyActivities) "Ninguna actividad coincide con el filtro" else "Aún no tienes rutas registradas",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextMoonlight,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Sal a correr o caminar con el GPS en vivo, sincroniza entrenos de tu Xiaomi Watch 2 o importa cualquier archivo .GPX.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedSlate,
                textAlign = TextAlign.Center
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onGoRecord,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardioOrangeSoft,
                        contentColor = Color(0xFF1A0802)
                    )
                ) {
                    Text("Grabar ruta", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onImportGpx,
                    border = BorderStroke(1.dp, ArcReactorCyan.copy(alpha = 0.5f))
                ) {
                    Text("Importar .GPX", color = ArcReactorCyan)
                }
            }
        }
    }
}

@Composable
private fun CardioVolumeSummaryCard(state: CardioUiState) {
    val goalKm = state.profile.weeklyDistanceGoalKm
    val frac = (state.weekGoalPercent / 100f).coerceIn(0f, 1f)

    NexusAccentCard(accentColor = CardioOrangeSoft) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "VOLUMEN ESTA SEMANA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = CardioOrangeSoft
                    )
                    Text(
                        text = CardioTrackEngine.formatDistanceKm(state.weekDistanceMeters),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = TextMoonlight
                    )
                }
                Text(
                    text = "Meta ${String.format(Locale.forLanguageTag("es-ES"), "%.1f km", goalKm)} (${state.weekGoalPercent}%)",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = TextStarlight
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(NightGlassHighlight)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(CardioOrangeSoft, StarkGold)))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexusKpiTile(
                    label = "Sesiones 7d",
                    value = "${state.weekActivitiesCount}",
                    subtitle = CardioTrackEngine.formatChrono(state.weekMovingDurationMs),
                    accentColor = CardioOrangeSoft,
                    modifier = Modifier.weight(1f)
                )
                NexusKpiTile(
                    label = "Desnivel 7d",
                    value = "+${state.weekElevationGainMeters.roundToInt()} m",
                    subtitle = "Acumulado",
                    accentColor = ArcReactorCyan,
                    modifier = Modifier.weight(1f)
                )
                NexusKpiTile(
                    label = "Total mes",
                    value = CardioTrackEngine.formatDistanceKm(state.monthDistanceMeters),
                    subtitle = "Mes actual",
                    accentColor = DoomEmerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CardioPersonalRecordsGrid(prs: CardioPersonalRecords) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NexusKpiTile(
                label = "Mejor 1 km",
                value = prs.fastest1KmSec?.let { CardioTrackEngine.formatPaceSecondsOnly(it) } ?: "—",
                subtitle = prs.fastest1KmTitle.ifBlank { "Sin parcial aún" },
                accentColor = StarkGold,
                icon = Icons.Outlined.EmojiEvents,
                modifier = Modifier.weight(1f)
            )
            NexusKpiTile(
                label = "Mejor 5K",
                value = prs.fastest5KmMs?.let { CardioTrackEngine.formatChrono(it) } ?: "—",
                subtitle = prs.fastest5KmTitle.ifBlank { "Completa 5 km" },
                accentColor = CardioOrangeSoft,
                icon = Icons.Outlined.Timer,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NexusKpiTile(
                label = "Mejor 10K",
                value = prs.fastest10KmMs?.let { CardioTrackEngine.formatChrono(it) } ?: "—",
                subtitle = prs.fastest10KmTitle.ifBlank { "Completa 10 km" },
                accentColor = ElectricIndigoBright,
                icon = Icons.Outlined.Speed,
                modifier = Modifier.weight(1f)
            )
            NexusKpiTile(
                label = "Tirada más larga",
                value = if (prs.longestDistanceMeters > 0.0) CardioTrackEngine.formatDistanceKm(prs.longestDistanceMeters) else "—",
                subtitle = prs.longestDistanceTitle.ifBlank { "Sin rutas" },
                accentColor = DoomEmerald,
                icon = Icons.Outlined.Route,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NexusKpiTile(
                label = "Mayor desnivel",
                value = if (prs.maxElevationGainMeters > 0.0) "+${prs.maxElevationGainMeters.roundToInt()} m" else "—",
                subtitle = prs.maxElevationTitle.ifBlank { "Sin ascensos" },
                accentColor = ArcReactorCyan,
                icon = Icons.Outlined.Landscape,
                modifier = Modifier.weight(1f)
            )
            NexusKpiTile(
                label = "Récord pasos",
                value = if (prs.bestDailySteps > 0) CardioTrackEngine.formatSteps(prs.bestDailySteps) else "—",
                subtitle = prs.bestDailyStepsDateIso.ifBlank { "Xiaomi Watch 2" },
                accentColor = VaultVioletSoft,
                icon = Icons.Outlined.Watch,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardioActivityDetailSheet(
    detail: CardioInspectedActivity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSaveGpx: () -> Unit,
    onShareGpx: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val accent = detail.sport.accentColor()
    val act = detail.entity
    var confirmDelete by remember { mutableStateOf(false) }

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
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = act.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight
                    )
                    Text(
                        text = "${detail.sport.labelEs} · ${DateTimeHelper.formatHumanDateEs(act.dateIso)} · ${detail.source.badgeEs}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMutedSlate
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar", tint = TextStarlight)
                    }
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Eliminar", tint = ConflictWarningRed)
                    }
                }
            }

            if (detail.points.size >= 2) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                ) {
                    CardioDarkOsmMap(
                        points = detail.points,
                        currentLat = null,
                        currentLon = null,
                        followCurrentLocation = false,
                        fitRouteBounds = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // 6 KPI Bento Analysis Grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexusKpiTile(
                    label = "Distancia",
                    value = CardioTrackEngine.formatDistanceKm(act.distanceMeters),
                    subtitle = "${act.stepsCount} pasos est.",
                    accentColor = accent,
                    modifier = Modifier.weight(1f)
                )
                NexusKpiTile(
                    label = if (detail.sport.prefersSpeedKmh) "Vel. media" else "Ritmo medio",
                    value = if (detail.sport.prefersSpeedKmh) {
                        CardioTrackEngine.formatSpeedKmh(act.movingDurationMs, act.distanceMeters)
                    } else {
                        CardioTrackEngine.formatPaceMinPerKm(act.movingDurationMs, act.distanceMeters)
                    },
                    subtitle = "Máx ${String.format(Locale.forLanguageTag("es-ES"), "%.1f km/h", act.maxSpeedMps * 3.6)}",
                    accentColor = CardioOrangeSoft,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexusKpiTile(
                    label = "Tiempo mov.",
                    value = CardioTrackEngine.formatChrono(act.movingDurationMs),
                    subtitle = "Total ${CardioTrackEngine.formatChrono(act.elapsedDurationMs)}",
                    accentColor = ArcReactorCyan,
                    modifier = Modifier.weight(1f)
                )
                NexusKpiTile(
                    label = "Desnivel / Energía",
                    value = "+${act.elevationGainMeters.roundToInt()} m",
                    subtitle = "${act.caloriesKcal} kcal · ${if (act.avgHeartRateBpm > 0) "${act.avgHeartRateBpm} bpm" else "—"}",
                    accentColor = StarkGold,
                    modifier = Modifier.weight(1f)
                )
            }

            // Elevation profile if altitude points exist
            if (detail.points.count { it.ele != null } >= 4) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Perfil de altitud",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextMoonlight
                            )
                            Text(
                                text = "+${act.elevationGainMeters.roundToInt()} m / -${act.elevationLossMeters.roundToInt()} m",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = ArcReactorCyan
                            )
                        }
                        CardioElevationProfileChart(
                            points = detail.points,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(72.dp)
                        )
                    }
                }
            }

            // Strava-style Splits Table
            if (detail.splits.isNotEmpty()) {
                val pacesSec = detail.splits.map { sp ->
                    ((sp.durationMs / 1000.0) / (sp.distanceMeters / 1000.0).coerceAtLeast(0.05)).roundToInt()
                }
                val fastestSec = pacesSec.minOrNull() ?: 1
                val slowestSec = (pacesSec.maxOrNull() ?: 1).coerceAtLeast(fastestSec + 1)

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Parciales por kilómetro (Splits)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TextMoonlight
                        )

                        detail.splits.forEachIndexed { idx, sp ->
                            val secPerKm = pacesSec[idx]
                            val isFastest = secPerKm == fastestSec && detail.splits.size > 1
                            // Faster pace = wider visual bar (Strava convention)
                            val speedRatio = (fastestSec.toFloat() / secPerKm.toFloat().coerceAtLeast(1f)).coerceIn(0.35f, 1f)
                            val kmLabel = if (sp.distanceMeters >= 980.0) {
                                "${sp.kmIndex}"
                            } else {
                                String.format(Locale.forLanguageTag("es-ES"), "%.2f", sp.distanceMeters / 1000.0)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = kmLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextMutedSlate,
                                    modifier = Modifier.width(32.dp)
                                )
                                Text(
                                    text = CardioTrackEngine.formatPaceSecondsOnly(secPerKm),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = if (isFastest) DoomEmerald else TextMoonlight,
                                    modifier = Modifier.width(74.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(9.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(NightGlassHighlight)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(speedRatio)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(50))
                                            .background(if (isFastest) DoomEmerald else CardioOrangeSoft)
                                    )
                                }
                                val eleSign = if (sp.elevationDeltaMeters >= 0) "+" else ""
                                Text(
                                    text = "$eleSign${sp.elevationDeltaMeters.roundToInt()}m",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = TextMutedSlate,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(38.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (act.notes.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = act.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextStarlight,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (detail.points.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSaveGpx,
                        border = BorderStroke(1.dp, CardioOrangeSoft.copy(alpha = 0.55f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, tint = CardioOrangeSoft, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Guardar .GPX", color = TextMoonlight)
                    }
                    Button(
                        onClick = onShareGpx,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CardioOrangeSoft,
                            contentColor = Color(0xFF1A0802)
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compartir GPX", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = NightCardSurface,
            titleContentColor = TextMoonlight,
            textContentColor = TextStarlight,
            title = { Text("Eliminar actividad") },
            text = { Text("¿Seguro que quieres borrar «${act.title}» de tu historial?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete()
                    }
                ) {
                    Text("Eliminar", color = ConflictWarningRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Cancelar", color = TextStarlight)
                }
            }
        )
    }
}

@Composable
private fun CardioEditActivityDialog(
    draft: CardioEditDraft,
    onDismiss: () -> Unit,
    onSave: (String, CardioSportType, String) -> Unit
) {
    var title by remember(draft.id) { mutableStateOf(draft.title) }
    var sport by remember(draft.id) { mutableStateOf(draft.sportType) }
    var notes by remember(draft.id) { mutableStateOf(draft.notes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = { Text("Editar actividad", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CardioSportType.entries.forEach { sp ->
                        FilterChip(
                            selected = sport == sp,
                            onClick = { sport = sp },
                            label = { Text(sp.labelEs) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Sensaciones o notas") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, sport, notes) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardioOrangeSoft,
                    contentColor = Color(0xFF1A0802)
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextStarlight)
            }
        }
    )
}

@Composable
private fun CardioGoalDialog(
    profile: CardioGoalProfileEntity,
    onDismiss: () -> Unit,
    onSave: (dailyStepsGoal: Int, weeklyDistanceGoalKm: Double, weightKg: Double) -> Unit
) {
    var stepsText by remember(profile) { mutableStateOf(profile.dailyStepsGoal.toString()) }
    var kmText by remember(profile) { mutableStateOf(profile.weeklyDistanceGoalKm.toInt().toString()) }
    var weightText by remember(profile) { mutableStateOf(profile.athleteWeightKg.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = { Text("Objetivos de Cardio y Reloj", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stepsText,
                    onValueChange = { stepsText = it.filter { c -> c.isDigit() } },
                    label = { Text("Meta diaria de pasos (Xiaomi Watch 2)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = kmText,
                    onValueChange = { kmText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Meta semanal de distancia (km)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' || c == ',' } },
                    label = { Text("Peso corporal para cálculo de kcal (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val steps = stepsText.toIntOrNull() ?: profile.dailyStepsGoal
                    val km = kmText.replace(',', '.').toDoubleOrNull() ?: profile.weeklyDistanceGoalKm
                    val w = weightText.replace(',', '.').toDoubleOrNull() ?: profile.athleteWeightKg
                    onSave(steps, km, w)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardioOrangeSoft,
                    contentColor = Color(0xFF1A0802)
                )
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = TextStarlight)
            }
        }
    )
}

@Composable
private fun CardioBackupDialog(
    activitiesCount: Int,
    onDismiss: () -> Unit,
    onSaveJson: () -> Unit,
    onShareJson: () -> Unit,
    onImportJson: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = { Text("Backup JSON de Cardio y Pasos", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tienes $activitiesCount actividades guardadas en Room. Puedes exportar o restaurar todas tus rutas y pasos en JSON.",
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    onClick = onSaveJson,
                    shape = RoundedCornerShape(12.dp),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Save, contentDescription = null, tint = CardioOrangeSoft)
                        Text("Guardar archivo JSON", color = TextMoonlight)
                    }
                }
                Surface(
                    onClick = onShareJson,
                    shape = RoundedCornerShape(12.dp),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = MoonlightCyan)
                        Text("Compartir JSON", color = TextMoonlight)
                    }
                }
                Surface(
                    onClick = onImportJson,
                    shape = RoundedCornerShape(12.dp),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = ExamLimeSoft)
                        Text("Restaurar desde JSON", color = TextMoonlight)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = CardioOrangeSoft)
            }
        }
    )
}
