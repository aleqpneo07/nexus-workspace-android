package dev.quintero.nexus.feature.exams

import android.app.TimePickerDialog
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.ExamLimeContainer
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.MoonlightCyan
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightBgSurface
import dev.quintero.nexus.core.design.NightBorderSubtle
import dev.quintero.nexus.core.design.NightCardElevated
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.NocturnalAmber
import dev.quintero.nexus.core.design.SyncSuccessGreen
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.util.BackupShareHelper
import dev.quintero.nexus.core.util.DateTimeHelper
import dev.quintero.nexus.feature.schedule.UniversityScheduleRepository
import dev.quintero.nexus.feature.workout.showAndroidDatePicker

private val ExamPhasesMeta = listOf(
    Triple(1, "01 // Comprensión y esquema", MoonlightCyan),
    Triple(2, "02 // Práctica activa", NocturnalAmber),
    Triple(3, "03 // Simulacro / Revisión", ExamLimeSoft)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamsModuleScreen(
    viewModel: ExamsViewModel,
    onBackToHub: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.refreshTodayDateIfNeeded()
    }

    BackHandler {
        when {
            state.deleteConfirmExam != null -> viewModel.dismissDeleteExam()
            state.gradePromptExam != null -> viewModel.dismissGradePrompt()
            state.editor.isOpen -> viewModel.dismissEditor()
            state.isBackupDialogOpen -> viewModel.dismissBackupDialog()
            else -> onBackToHub()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            BackupShareHelper.writeJsonToUri(context, uri, viewModel.buildExportJson())
                .onSuccess {
                    viewModel.dismissBackupDialog()
                    viewModel.showToast("Backup descargado")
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
                title = "Fechas",
                subtitle = "Exámenes, entregas y cuenta atrás",
                icon = NexusIcons.Exams,
                accentColor = ExamLimeSoft,
                iconContainerColor = ExamLimeContainer,
                onBackToHub = onBackToHub,
                backTestTag = "exams_back_to_hub",
                actions = {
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
                        onClick = { viewModel.openNewExamEditor() },
                        shape = RoundedCornerShape(50),
                        color = ExamLimeSoft,
                        modifier = Modifier.testTag("exams_add_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color(0xFF0B1104),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Añadir",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF0B1104)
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
            val activeItems = when (state.activeTab) {
                ExamsTab.UPCOMING -> state.upcomingItems
                ExamsTab.COMPLETED -> state.completedItems
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top KPI Bento Strip
                item(key = "exams_kpis") {
                    ExamsSummaryStrip(state = state)
                }

                // Reference Date Simulator ("Mirar cuenta atrás desde día X")
                item(key = "exams_ref_date") {
                    ReferenceDateSimulatorCard(
                        todayIso = state.todayIso,
                        referenceDateIso = state.referenceDateIso,
                        isCustomDate = state.isCustomReferenceDate,
                        onPickReferenceDate = {
                            showAndroidDatePicker(context, state.referenceDateIso) { picked ->
                                viewModel.setReferenceDate(picked)
                            }
                        },
                        onResetToday = viewModel::resetReferenceDateToToday
                    )
                }

                // Tabs & Category Filter Row
                item(key = "exams_filters") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val upSelected = state.activeTab == ExamsTab.UPCOMING
                            val doneSelected = state.activeTab == ExamsTab.COMPLETED
                            ExamTabPill(
                                label = "Próximas (${state.upcomingItems.size})",
                                selected = upSelected,
                                onClick = { viewModel.selectTab(ExamsTab.UPCOMING) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("exams_tab_upcoming")
                            )
                            ExamTabPill(
                                label = "Superadas (${state.completedItems.size})",
                                selected = doneSelected,
                                onClick = { viewModel.selectTab(ExamsTab.COMPLETED) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("exams_tab_completed")
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = state.selectedCategory == null,
                                onClick = { viewModel.selectCategoryFilter(null) },
                                label = { Text("Todas") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ExamLimeSoft.copy(alpha = 0.16f),
                                    selectedLabelColor = ExamLimeSoft
                                )
                            )
                            ExamCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = state.selectedCategory == cat,
                                    onClick = { viewModel.selectCategoryFilter(cat) },
                                    label = { Text(cat.pluralLabelEs) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ExamLimeSoft.copy(alpha = 0.16f),
                                        selectedLabelColor = ExamLimeSoft
                                    )
                                )
                            }
                        }
                    }
                }

                if (activeItems.isEmpty()) {
                    item(key = "exams_empty") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = NightCardSurface,
                            border = BorderStroke(1.dp, MinimalHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 34.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Event,
                                    contentDescription = null,
                                    tint = ExamLimeSoft.copy(alpha = 0.7f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = if (state.activeTab == ExamsTab.UPCOMING) {
                                        "Sin fechas pendientes"
                                    } else {
                                        "Sin fechas superadas todavía"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextMoonlight
                                )
                                Text(
                                    text = if (state.activeTab == ExamsTab.UPCOMING) {
                                        "Pulsa + Añadir para guardar un examen, entrega o fecha importante y ver cuántos días quedan."
                                    } else {
                                        "Cuando completes o apruebes una convocatoria aparecerá aquí con su nota."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate
                                )
                            }
                        }
                    }
                } else {
                    items(activeItems, key = { it.entity.id }) { card ->
                        ExamCountdownCard(
                            card = card,
                            isExpanded = card.entity.id in state.expandedExamIds,
                            onToggleExpand = { viewModel.toggleExpanded(card.entity.id) },
                            onToggleStep = { stepId -> viewModel.toggleStudyStep(card.entity.id, stepId) },
                            onMarkDone = { viewModel.requestMarkDonePrompt(card.entity) },
                            onReopen = { viewModel.reopenExam(card.entity) },
                            onEdit = { viewModel.openEditExamEditor(card) },
                            onDelete = { viewModel.requestDeleteExam(card.entity) }
                        )
                    }
                }

                item(key = "exams_bottom_spacer") {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }

            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 18.dp, start = 20.dp, end = 20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (state.toastPositive) ExamLimeSoft else ConflictWarningRed,
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color(0xFF0A1204),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (state.editor.isOpen) {
        ExamEditorBottomSheet(
            editor = state.editor,
            onUpdateEditor = viewModel::updateEditor,
            onPickDate = {
                showAndroidDatePicker(context, state.editor.dateIso) { picked ->
                    viewModel.updateEditor { it.copy(dateIso = picked) }
                }
            },
            onPickTime = {
                val parts = state.editor.timeHHmm.split(":")
                val initH = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
                val initM = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                TimePickerDialog(
                    context,
                    { _, h, m ->
                        viewModel.updateEditor { it.copy(timeHHmm = "%02d:%02d".format(h, m)) }
                    },
                    initH,
                    initM,
                    true
                ).show()
            },
            onSelectSubjectChip = viewModel::applySubjectChipToEditor,
            onSave = viewModel::saveEditorExam,
            onDismiss = viewModel::dismissEditor
        )
    }

    state.gradePromptExam?.let { exam ->
        MarkExamDoneDialog(
            exam = exam,
            onDismiss = viewModel::dismissGradePrompt,
            onConfirm = { grade -> viewModel.confirmMarkDone(exam, grade) }
        )
    }

    state.deleteConfirmExam?.let { exam ->
        AlertDialog(
            onDismissRequest = viewModel::dismissDeleteExam,
            containerColor = NightCardSurface,
            title = { Text("Eliminar fecha", color = TextMoonlight) },
            text = {
                Text(
                    "¿Eliminar \"${exam.title}\" de tu cuenta atrás?",
                    color = TextStarlight
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmDeleteExam(exam) },
                    colors = ButtonDefaults.buttonColors(containerColor = ConflictWarningRed)
                ) {
                    Text("Eliminar", color = TextMoonlight, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDeleteExam) {
                    Text("Cancelar", color = TextMutedSlate)
                }
            }
        )
    }

    if (state.isBackupDialogOpen) {
        ExamsBackupDialog(
            count = state.allEntriesRaw.size,
            onDismiss = viewModel::dismissBackupDialog,
            onDownloadJson = {
                exportLauncher.launch("fechas-examenes-${DateTimeHelper.todayIso()}.json")
            },
            onShareJson = {
                BackupShareHelper.shareJsonFile(
                    context = context,
                    fileName = "fechas-examenes-${DateTimeHelper.todayIso()}.json",
                    jsonContent = viewModel.buildExportJson(),
                    chooserTitle = "Compartir Fechas (JSON)",
                    subject = "Backup Fechas y Exámenes · Nexus"
                ).onSuccess {
                    viewModel.dismissBackupDialog()
                }.onFailure {
                    viewModel.showToast("No se pudo compartir", positive = false)
                }
            },
            onImportJson = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }
}

@Composable
private fun ExamsSummaryStrip(state: ExamsUiState) {
    val nextText = state.nextUpcomingExam?.let { next ->
        when {
            next.daysRemaining < 0 -> "Pasado"
            next.daysRemaining == 0 -> "HOY"
            else -> "${next.daysRemaining}d"
        }
    } ?: "—"

    val nextAccent = when (state.nextUpcomingExam?.urgency) {
        ExamUrgencyTier.URGENT, ExamUrgencyTier.OVERDUE -> ConflictWarningRed
        ExamUrgencyTier.SOON -> NocturnalAmber
        ExamUrgencyTier.CALM -> ExamLimeSoft
        else -> TextMutedSlate
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ExamKpiCard(
            label = "PRÓXIMA",
            value = nextText,
            sub = state.nextUpcomingExam?.entity?.subjectAbbr?.ifBlank { null }
                ?: state.nextUpcomingExam?.category?.labelEs
                ?: "Libre",
            accent = nextAccent,
            modifier = Modifier.weight(1f)
        )
        ExamKpiCard(
            label = "PENDIENTES",
            value = state.pendingCount.toString(),
            sub = "${state.completedItems.size} superadas",
            accent = MoonlightCyan,
            modifier = Modifier.weight(1f)
        )
        ExamKpiCard(
            label = "PREPARACIÓN",
            value = if (state.pendingCount > 0) "${state.averagePrepPct}%" else "—",
            sub = "Media roadmap",
            accent = ExamLimeSoft,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ExamKpiCard(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NightCardSurface,
        border = BorderStroke(1.dp, MinimalHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = TextMutedSlate,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = TextMutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ReferenceDateSimulatorCard(
    todayIso: String,
    referenceDateIso: String,
    isCustomDate: Boolean,
    onPickReferenceDate: () -> Unit,
    onResetToday: () -> Unit
) {
    val borderColor = if (isCustomDate) NocturnalAmber.copy(alpha = 0.55f) else MinimalHairline
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCustomDate) NocturnalAmber.copy(alpha = 0.08f) else NightCardSurface,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPickReferenceDate)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = (if (isCustomDate) NocturnalAmber else ExamLimeSoft).copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = if (isCustomDate) NocturnalAmber else ExamLimeSoft,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = if (isCustomDate) {
                            "Mirando desde el ${DateTimeHelper.formatShortDayMonthEs(referenceDateIso)}"
                        } else {
                            "Calculado desde hoy · ${DateTimeHelper.formatShortDayMonthEs(todayIso)}"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isCustomDate) NocturnalAmber else TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isCustomDate) {
                            "Modo día X activo · Toca para cambiar fecha"
                        } else {
                            "Toca aquí si quieres simular cuántos días quedan desde otro día X"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (isCustomDate) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = onResetToday,
                    shape = RoundedCornerShape(50),
                    color = NightBgSurface,
                    border = BorderStroke(1.dp, NocturnalAmber.copy(alpha = 0.45f)),
                    modifier = Modifier.testTag("exams_reset_today_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Volver a Hoy",
                            tint = NocturnalAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Hoy",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = NocturnalAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExamTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) ExamLimeSoft.copy(alpha = 0.16f) else NightCardSurface,
        border = BorderStroke(
            1.dp,
            if (selected) ExamLimeSoft.copy(alpha = 0.55f) else MinimalHairline
        ),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.padding(vertical = 9.dp, horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) ExamLimeSoft else TextStarlight,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExamCountdownCard(
    card: ExamCardUi,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleStep: (String) -> Unit,
    onMarkDone: () -> Unit,
    onReopen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val entity = card.entity
    val urgencyColor = when (card.urgency) {
        ExamUrgencyTier.DONE -> MoonlightCyan
        ExamUrgencyTier.OVERDUE, ExamUrgencyTier.URGENT -> ConflictWarningRed
        ExamUrgencyTier.SOON -> NocturnalAmber
        ExamUrgencyTier.CALM -> ExamLimeSoft
    }
    val cardBorderColor = when (card.urgency) {
        ExamUrgencyTier.URGENT, ExamUrgencyTier.OVERDUE -> ConflictWarningRed.copy(alpha = 0.48f)
        ExamUrgencyTier.SOON -> NocturnalAmber.copy(alpha = 0.42f)
        else -> MinimalHairline
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NightCardSurface,
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (entity.isDone) 0.72f else 1f)
            .testTag("exam_card_${entity.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Main clickable header: giant mono countdown column + info column
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clickable(onClick = onToggleExpand),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .width(92.dp)
                        .fillMaxHeight()
                        .background(NightBgSurface)
                        .padding(horizontal = 6.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = card.countdownNumber,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = if (card.countdownNumber.length >= 4) 22.sp else 32.sp,
                            letterSpacing = (-1).sp
                        ),
                        color = urgencyColor,
                        maxLines = 1
                    )
                    Text(
                        text = card.countdownUnit,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextMutedSlate,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = entity.timeHHmm,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = TextMutedSlate
                    )
                }

                VerticalDivider(color = MinimalHairline, thickness = 1.dp)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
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
                            if (entity.subjectAbbr.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = urgencyColor.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = entity.subjectAbbr,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        ),
                                        color = urgencyColor,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = card.category.labelEs.uppercase(),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = TextMutedSlate
                            )
                        }
                        Icon(
                            imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = TextMutedSlate,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = entity.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = DateTimeHelper.formatFullDayShortEs(entity.dateIso),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextStarlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entity.location.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = null,
                                    tint = TextMutedSlate,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = entity.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (entity.examType.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = NightBgSurface,
                            border = BorderStroke(1.dp, MinimalHairline)
                        ) {
                            Text(
                                text = entity.examType,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = TextStarlight,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Segmented study progress strip (when roadmap steps exist)
            if (card.steps.isNotEmpty()) {
                HorizontalDivider(color = MinimalHairline, thickness = 1.dp)
                val totalBlocks = 12
                val filledBlocks = ((card.prepPercent / 100.0) * totalBlocks).toInt().coerceIn(0, totalBlocks)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NightBgSurface.copy(alpha = 0.65f))
                        .clickable(onClick = onToggleExpand)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        repeat(totalBlocks) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (idx < filledBlocks) ExamLimeSoft else NightCardElevated
                                    )
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${card.prepPercent}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ExamLimeSoft
                    )
                }
            }

            // Expanded detail: roadmap phases, notes, and actions
            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MinimalHairline, thickness = 1.dp)

                    if (entity.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = NightBgSurface,
                            border = BorderStroke(1.dp, MinimalHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = entity.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextStarlight,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    ExamPhasesMeta.forEach { (phaseNum, phaseTitle, phaseColor) ->
                        val phaseSteps = card.steps.filter { it.phase == phaseNum }
                        if (phaseSteps.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = phaseTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = phaseColor
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 4.dp)
                                ) {
                                    phaseSteps.forEach { step ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onToggleStep(step.id) }
                                                .padding(vertical = 6.dp, horizontal = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(if (step.done) ExamLimeSoft else Color.Transparent)
                                                    .border(
                                                        1.5.dp,
                                                        if (step.done) ExamLimeSoft else TextMutedSlate,
                                                        CircleShape
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (step.done) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Check,
                                                        contentDescription = null,
                                                        tint = Color(0xFF0A1204),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = step.text,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    textDecoration = if (step.done) TextDecoration.LineThrough else null
                                                ),
                                                color = if (step.done) TextMutedSlate else TextStarlight
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!entity.isDone) {
                            OutlinedButton(
                                onClick = onMarkDone,
                                border = BorderStroke(1.dp, ExamLimeSoft.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Superado", color = ExamLimeSoft, fontSize = 12.sp)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onReopen,
                                border = BorderStroke(1.dp, MoonlightCyan.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Reabrir", color = MoonlightCyan, fontSize = 12.sp)
                            }
                        }

                        OutlinedButton(
                            onClick = onEdit,
                            border = BorderStroke(1.dp, MinimalHairline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, tint = TextStarlight, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Editar", color = TextStarlight, fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onDelete,
                            border = BorderStroke(1.dp, ConflictWarningRed.copy(alpha = 0.45f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Eliminar",
                                tint = ConflictWarningRed,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExamEditorBottomSheet(
    editor: ExamEditorState,
    onUpdateEditor: ((ExamEditorState) -> ExamEditorState) -> Unit,
    onPickDate: () -> Unit,
    onPickTime: () -> Unit,
    onSelectSubjectChip: (dev.quintero.nexus.feature.schedule.UniSubject) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val subjects = remember { UniversityScheduleRepository.subjects }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NightBgSurface,
        contentColor = TextMoonlight
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (editor.editingId == null) "Nueva fecha clave" else "Editar fecha",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = TextMoonlight
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = TextMutedSlate)
                }
            }

            // Quick subject chips from schedule
            if (subjects.isNotEmpty()) {
                Text(
                    text = "Asignatura rápida de tu horario:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMutedSlate
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjects.forEach { subject ->
                        FilterChip(
                            selected = editor.subjectAbbr.equals(subject.abbr, ignoreCase = true),
                            onClick = { onSelectSubjectChip(subject) },
                            label = { Text(subject.abbr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ExamLimeSoft.copy(alpha = 0.16f),
                                selectedLabelColor = ExamLimeSoft
                            )
                        )
                    }
                }
            }

            // Category chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExamCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = editor.category == cat,
                        onClick = { onUpdateEditor { it.copy(category = cat) } },
                        label = { Text(cat.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ExamLimeSoft.copy(alpha = 0.16f),
                            selectedLabelColor = ExamLimeSoft
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExamField(
                    label = "Título o asignatura *",
                    value = editor.title,
                    onValueChange = { v -> onUpdateEditor { it.copy(title = v) } },
                    placeholder = "Ej. Examen de Bases de Datos",
                    modifier = Modifier
                        .weight(2f)
                        .testTag("exam_title_input")
                )
                ExamField(
                    label = "Siglas",
                    value = editor.subjectAbbr,
                    onValueChange = { v -> onUpdateEditor { it.copy(subjectAbbr = v) } },
                    placeholder = "BD",
                    modifier = Modifier.weight(0.9f)
                )
            }

            // Native Date + Time selectors
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onPickDate,
                    shape = RoundedCornerShape(12.dp),
                    color = NightCardSurface,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.weight(1.4f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = ExamLimeSoft,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text("Fecha", style = MaterialTheme.typography.labelSmall, color = TextMutedSlate)
                            Text(
                                text = DateTimeHelper.formatShortDayMonthEs(editor.dateIso),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextMoonlight
                            )
                        }
                    }
                }

                Surface(
                    onClick = onPickTime,
                    shape = RoundedCornerShape(12.dp),
                    color = NightCardSurface,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = MoonlightCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Column {
                            Text("Hora", style = MaterialTheme.typography.labelSmall, color = TextMutedSlate)
                            Text(
                                text = editor.timeHHmm,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = TextMoonlight
                            )
                        }
                    }
                }
            }

            ExamField(
                label = "Aula o lugar",
                value = editor.location,
                onValueChange = { v -> onUpdateEditor { it.copy(location = v) } },
                placeholder = "Ej. Aula A1.2 / Campus Virtual"
            )

            // Quick type presets
            Text("Modalidad / tipo:", style = MaterialTheme.typography.labelSmall, color = TextMutedSlate)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Teórico / Práctico", "Práctico Código", "Teórico / Test", "Mixto", "Entrega", "Recordatorio").forEach { preset ->
                    FilterChip(
                        selected = editor.examType == preset,
                        onClick = { onUpdateEditor { it.copy(examType = preset) } },
                        label = { Text(preset) }
                    )
                }
            }

            ExamField(
                label = "Notas adicionales (opcional)",
                value = editor.notes,
                onValueChange = { v -> onUpdateEditor { it.copy(notes = v) } },
                singleLine = false
            )

            ExamField(
                label = if (editor.editingId == null) {
                    "Temas para generar checklist de estudio (separados por coma, opcional)"
                } else {
                    "Regenerar temas del checklist (deja vacío para conservar el actual)"
                },
                value = editor.topicsCsv,
                onValueChange = { v -> onUpdateEditor { it.copy(topicsCsv = v) } },
                placeholder = "Ej. Tema 1, Consultas SQL, Normalización",
                singleLine = false
            )

            if (editor.errorMessage != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ConflictWarningRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ConflictWarningRed.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = ConflictWarningRed, modifier = Modifier.size(16.dp))
                        Text(editor.errorMessage, style = MaterialTheme.typography.bodySmall, color = ConflictWarningRed)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancelar", color = TextStarlight)
                }

                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamLimeSoft),
                    modifier = Modifier
                        .weight(1.5f)
                        .testTag("exam_save_btn")
                ) {
                    Text(
                        text = if (editor.editingId == null) "Guardar fecha" else "Guardar cambios",
                        color = Color(0xFF0A1204),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ExamField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        placeholder = if (placeholder.isNotBlank()) {
            { Text(placeholder, style = MaterialTheme.typography.bodySmall, color = TextMutedSlate.copy(alpha = 0.7f)) }
        } else null,
        singleLine = singleLine,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = ExamLimeSoft,
            unfocusedBorderColor = NightBorderSubtle,
            focusedLabelColor = ExamLimeSoft,
            unfocusedLabelColor = TextMutedSlate,
            focusedTextColor = TextMoonlight,
            unfocusedTextColor = TextMoonlight,
            focusedContainerColor = NightCardSurface,
            unfocusedContainerColor = NightCardSurface
        ),
        modifier = modifier.fillMaxWidth()
    )
}

@Composable
private fun MarkExamDoneDialog(
    exam: ExamDateEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var grade by remember(exam.id) { mutableStateOf(exam.grade) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightBgSurface,
        title = {
            Text(
                text = "Marcar como superado",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextMoonlight
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = exam.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextStarlight
                )
                ExamField(
                    label = "Nota final (opcional)",
                    value = grade,
                    onValueChange = { grade = it },
                    placeholder = "Ej. 8,5 / Apto / MH"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(grade) },
                colors = ButtonDefaults.buttonColors(containerColor = ExamLimeSoft)
            ) {
                Text("Confirmar", color = Color(0xFF0A1204), fontWeight = FontWeight.Bold)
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
private fun ExamsBackupDialog(
    count: Int,
    onDismiss: () -> Unit,
    onDownloadJson: () -> Unit,
    onShareJson: () -> Unit,
    onImportJson: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightBgSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.Backup, contentDescription = null, tint = ExamLimeSoft)
                Text("Backup · Fechas", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = TextMoonlight)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tienes $count fecha(s) registradas. Exporta, comparte o importa tu historial en JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextStarlight
                )
                Button(
                    onClick = onDownloadJson,
                    colors = ButtonDefaults.buttonColors(containerColor = ExamLimeSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Save, contentDescription = null, tint = Color(0xFF0A1204), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Descargar JSON", color = Color(0xFF0A1204), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onShareJson,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = MoonlightCyan, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Compartir archivo JSON", color = TextMoonlight)
                }
                OutlinedButton(
                    onClick = onImportJson,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = NocturnalAmber, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Importar / fusionar JSON", color = TextMoonlight)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextMutedSlate)
            }
        }
    )
}
