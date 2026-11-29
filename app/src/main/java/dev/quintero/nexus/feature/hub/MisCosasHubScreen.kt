package dev.quintero.nexus.feature.hub

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.DirectionsRun
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.quintero.nexus.R
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.CalendarImportedPurple
import dev.quintero.nexus.core.design.CardioOrangeContainer
import dev.quintero.nexus.core.design.CardioOrangeSoft
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.DoomEmeraldContainer
import dev.quintero.nexus.core.design.ElectricIndigo
import dev.quintero.nexus.core.design.ElectricIndigoBright
import dev.quintero.nexus.core.design.ElectricIndigoContainer
import dev.quintero.nexus.core.design.EnfoqueCoralContainer
import dev.quintero.nexus.core.design.EnfoqueCoralSoft
import dev.quintero.nexus.core.design.ExamLimeContainer
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.FinanceEmeraldContainer
import dev.quintero.nexus.core.design.FinanceEmeraldSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.MoonlightCyan
import dev.quintero.nexus.core.design.MoonlightCyanContainer
import dev.quintero.nexus.core.design.NexusHudBackdrop
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NexusSectionHeader
import dev.quintero.nexus.core.design.rememberArmorShape
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.NightGlassHighlight
import dev.quintero.nexus.core.design.NightSubtleElevated
import dev.quintero.nexus.core.design.NocturnalAmber
import dev.quintero.nexus.core.design.NocturnalAmberContainer
import dev.quintero.nexus.core.design.StarkCrimson
import dev.quintero.nexus.core.design.StarkGold
import dev.quintero.nexus.core.design.StarkGoldContainer
import dev.quintero.nexus.core.design.SyncSuccessGreen
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.VaultVioletContainer
import dev.quintero.nexus.core.design.VaultVioletSoft
import dev.quintero.nexus.core.design.WorkoutTealSoft
import dev.quintero.nexus.core.util.DateTimeHelper
import dev.quintero.nexus.feature.cardio.CardioTrackEngine
import dev.quintero.nexus.feature.cardio.CardioUiState
import dev.quintero.nexus.feature.cardio.LiveRecordingStatus
import dev.quintero.nexus.feature.exams.ExamUrgencyTier
import dev.quintero.nexus.feature.exams.ExamsUiState
import dev.quintero.nexus.feature.finance.FinanceDomainHelper
import dev.quintero.nexus.feature.finance.FinanceUiState
import dev.quintero.nexus.feature.focus.EnfoqueUiState
import dev.quintero.nexus.feature.nutrition.NutritionUiState
import dev.quintero.nexus.feature.planner.NightPlannerUiState
import dev.quintero.nexus.feature.progress.BodyProgressDomainHelper
import dev.quintero.nexus.feature.progress.BodyProgressUiState
import dev.quintero.nexus.feature.schedule.LiveStatusKind
import dev.quintero.nexus.feature.schedule.UniSubject
import dev.quintero.nexus.feature.schedule.UniversityScheduleRepository
import dev.quintero.nexus.feature.schedule.UniversityScheduleScreen
import dev.quintero.nexus.feature.usage.UsageDomainHelper
import dev.quintero.nexus.feature.usage.UsageUiState
import dev.quintero.nexus.feature.vault.VaultUiState
import dev.quintero.nexus.feature.workout.WorkoutUiState
import dev.quintero.nexus.sync.MisCosasSyncUiState
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class MisCosasModule {
    HUB,
    MI_HORARIO,
    ENTRENO,
    NIGHT_PLANNER,
    ENFOQUE,
    PROGRESO_FISICO,
    NUTRICION,
    FECHAS,
    BOVEDA,
    FINANZAS,
    USO,
    CARDIO
}

private data class HubModuleCardSpec(
    val code: String,
    val factionTag: String,
    val module: MisCosasModule,
    val title: String,
    val subtitle: String,
    val metaBadge: String?,
    val icon: ImageVector,
    val accentColor: Color,
    val bubbleColor: Color,
    val testTag: String
)

@Composable
private fun MinimalHubCloudPill(
    syncState: MisCosasSyncUiState,
    onOpenDialog: () -> Unit,
    onQuickSync: () -> Unit
) {
    val dotColor = when {
        syncState.lastError != null -> ConflictWarningRed
        syncState.isConnected -> SyncSuccessGreen
        else -> TextMutedSlate
    }
    val borderColor = when {
        syncState.lastError != null -> ConflictWarningRed.copy(alpha = 0.45f)
        syncState.isConnected -> SyncSuccessGreen.copy(alpha = 0.35f)
        else -> MinimalHairline
    }
    val label = when {
        syncState.isSyncing -> "Sincronizando"
        syncState.isConnected && syncState.accountIdentifier.isNotBlank() -> syncState.accountIdentifier
        else -> "Móvil ↔ Tablet"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            onClick = onOpenDialog,
            shape = RoundedCornerShape(50),
            color = NightCardSurface,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.testTag("hub_sync_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (syncState.isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(10.dp),
                        strokeWidth = 1.5.dp,
                        color = MoonlightCyan
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                Icon(
                    imageVector = if (syncState.isConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                    contentDescription = "Sincronización móvil y tablet",
                    tint = if (syncState.isConnected) SyncSuccessGreen else TextMutedSlate,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (syncState.isConnected) TextMoonlight else TextStarlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (syncState.isConnected && !syncState.isSyncing) {
            Surface(
                onClick = onQuickSync,
                shape = CircleShape,
                color = MoonlightCyan.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MoonlightCyan.copy(alpha = 0.35f)),
                modifier = Modifier
                    .size(26.dp)
                    .testTag("hub_quick_sync_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = "Sincronizar ahora",
                        tint = MoonlightCyan,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MisCosasHubScreen(
    nightUiState: NightPlannerUiState,
    workoutUiState: WorkoutUiState,
    enfoqueUiState: EnfoqueUiState,
    onOpenModule: (MisCosasModule) -> Unit,
    syncState: MisCosasSyncUiState = MisCosasSyncUiState(),
    onConnectCloud: (String, String, (Result<String>) -> Unit) -> Unit = { _, _, cb -> cb(Result.success("")) },
    onSyncNow: ((Result<String>) -> Unit) -> Unit = { cb -> cb(Result.success("")) },
    onDisconnectCloud: () -> Unit = {},
    bodyProgressUiState: BodyProgressUiState = BodyProgressUiState(),
    nutritionUiState: NutritionUiState = NutritionUiState(),
    examsUiState: ExamsUiState = ExamsUiState(),
    vaultUiState: VaultUiState = VaultUiState(),
    financeUiState: FinanceUiState = FinanceUiState(),
    usageUiState: UsageUiState = UsageUiState(),
    cardioUiState: CardioUiState = CardioUiState()
) {
    val todayHuman = DateTimeHelper.formatFullDayShortEs(DateTimeHelper.todayIso())
    val uniLive = remember { UniversityScheduleRepository.resolveLiveStatus() }
    var showCloudDialog by remember { mutableStateOf(false) }
    var cloudFeedback by remember { mutableStateOf<String?>(null) }

    val horarioSubtitle = when (uniLive.kind) {
        LiveStatusKind.ACTIVE_NOW -> "En clase · ${uniLive.mainText}"
        LiveStatusKind.NEXT_TODAY -> "Siguiente · ${uniLive.mainText}"
        LiveStatusKind.DAY_FINISHED -> uniLive.subText
        LiveStatusKind.WEEKEND -> uniLive.subText
    }

    val workoutSubtitle = if (workoutUiState.todayCompletedDays.isNotEmpty()) {
        "Hoy completado · Entreno al día"
    } else {
        "Rutina de hoy · ${workoutUiState.currentPlan.label}"
    }

    val nightSubtitle = buildString {
        append("${nightUiState.totalPendingCount} pendientes")
        if (nightUiState.totalOverlapCount > 0) {
            append(" · ${nightUiState.totalOverlapCount} alertas en agenda")
        } else if (nightUiState.oAuthSettings.isConnected) {
            append(" · Calendar conectado")
        } else {
            append(" · Tareas, Agenda y Calendar")
        }
    }

    val enfoqueSubtitle = "${enfoqueUiState.activeTasksCount} proyectos activos · ${enfoqueUiState.priorityTodayTasks.size} para hoy"

    val latestProgress = bodyProgressUiState.latestValidEntry
    val progressSubtitle = if (latestProgress?.weightKg != null) {
        val weightText = BodyProgressDomainHelper.formatEs2(latestProgress.weightKg)
        val musclePart = latestProgress.muscleKg?.let { m ->
            " · Músculo ${BodyProgressDomainHelper.formatEs1(m)} kg"
        }.orEmpty()
        "$weightText kg$musclePart"
    } else {
        "Seguimiento corporal y bioimpedancia"
    }

    val consumedKcal = nutritionUiState.todayConsumedKcal
    val goalKcal = nutritionUiState.profile.dailyCalorieGoal.coerceAtLeast(1000)
    val remainingKcal = goalKcal - consumedKcal
    val nutritionSubtitle = if (consumedKcal > 0) {
        "$consumedKcal / $goalKcal kcal · ${nutritionUiState.todayConsumedProteinG}g prot · ${nutritionUiState.todayMetric.waterMl} ml"
    } else {
        "Escáner QR/EAN · Visión IA · Meta $goalKcal kcal"
    }
    val nutritionBadge = if (remainingKcal >= 0) "$remainingKcal LIBRES" else "+${abs(remainingKcal)} KCAL"

    val nextExam = examsUiState.nextUpcomingExam
    val examsSubtitle = if (nextExam != null) {
        "Próximo: ${nextExam.entity.title} (${DateTimeHelper.formatShortDayMonthEs(nextExam.entity.dateIso)})"
    } else {
        "Exámenes, entregas y cuenta atrás"
    }
    val examsBadge = nextExam?.let {
        when {
            it.daysRemaining < 0 -> "PASADO"
            it.daysRemaining == 0 -> "HOY"
            it.daysRemaining == 1 -> "1 DÍA"
            else -> "${it.daysRemaining} DÍAS"
        }
    }

    val studyGroupCards = listOf(
        HubModuleCardSpec(
            code = "M-01",
            factionTag = "STARK ARC",
            module = MisCosasModule.MI_HORARIO,
            title = "Mi horario",
            subtitle = horarioSubtitle,
            metaBadge = if (uniLive.kind == LiveStatusKind.ACTIVE_NOW) "AHORA" else null,
            icon = Icons.Outlined.School,
            accentColor = ArcReactorCyan,
            bubbleColor = ArcReactorCyan.copy(alpha = 0.14f),
            testTag = "hub_card_horario"
        ),
        HubModuleCardSpec(
            code = "M-02",
            factionTag = "GAMMA",
            module = MisCosasModule.FECHAS,
            title = "Fechas",
            subtitle = examsSubtitle,
            metaBadge = examsBadge,
            icon = Icons.Outlined.Event,
            accentColor = ExamLimeSoft,
            bubbleColor = ExamLimeContainer,
            testTag = "hub_card_fechas"
        ),
        HubModuleCardSpec(
            code = "M-03",
            factionTag = "IRON MAN",
            module = MisCosasModule.NIGHT_PLANNER,
            title = "Night Planner",
            subtitle = nightSubtitle,
            metaBadge = if (nightUiState.totalPendingCount > 0) "${nightUiState.totalPendingCount}" else null,
            icon = Icons.Outlined.TaskAlt,
            accentColor = StarkGold,
            bubbleColor = StarkGoldContainer,
            testTag = "hub_card_night_planner"
        ),
        HubModuleCardSpec(
            code = "M-04",
            factionTag = "VIBRANIUM",
            module = MisCosasModule.ENFOQUE,
            title = "Enfoque",
            subtitle = enfoqueSubtitle,
            metaBadge = if (enfoqueUiState.priorityTodayTasks.isNotEmpty()) "${enfoqueUiState.priorityTodayTasks.size} HOY" else null,
            icon = Icons.Outlined.DonutLarge,
            accentColor = CalendarImportedPurple,
            bubbleColor = CalendarImportedPurple.copy(alpha = 0.14f),
            testTag = "hub_card_enfoque"
        )
    )

    val cardioSubtitle = when {
        cardioUiState.liveState.status != LiveRecordingStatus.IDLE ->
            "En vivo · ${CardioTrackEngine.formatDistanceKm(cardioUiState.liveState.distanceMeters)} · ${CardioTrackEngine.formatChrono(cardioUiState.liveState.movingDurationMs)}"
        cardioUiState.todaySteps.stepsCount > 0 ->
            "${CardioTrackEngine.formatSteps(cardioUiState.todaySteps.stepsCount)} pasos hoy · ${CardioTrackEngine.formatDistanceKm(cardioUiState.weekDistanceMeters)} sem."
        else -> "Rutas GPS estilo Strava, GPX y Xiaomi Watch 2"
    }
    val cardioBadge = when {
        cardioUiState.liveState.status != LiveRecordingStatus.IDLE -> "EN VIVO"
        cardioUiState.todaySteps.stepsCount > 0 -> "${cardioUiState.stepsGoalPercent}% PASOS"
        cardioUiState.allActivities.isNotEmpty() -> "${cardioUiState.allActivities.size} RUTAS"
        else -> "GPS / HC"
    }

    val healthGroupCards = listOf(
        HubModuleCardSpec(
            code = "M-11",
            factionTag = "STARK GPS / WATCH",
            module = MisCosasModule.CARDIO,
            title = "Cardio y rutas",
            subtitle = cardioSubtitle,
            metaBadge = cardioBadge,
            icon = Icons.AutoMirrored.Outlined.DirectionsRun,
            accentColor = CardioOrangeSoft,
            bubbleColor = CardioOrangeContainer,
            testTag = "hub_card_cardio"
        ),
        HubModuleCardSpec(
            code = "M-05",
            factionTag = "IRON POWER",
            module = MisCosasModule.ENTRENO,
            title = "Entreno",
            subtitle = workoutSubtitle,
            metaBadge = if (workoutUiState.todayCompletedDays.isNotEmpty()) "HECHO" else null,
            icon = Icons.Outlined.FitnessCenter,
            accentColor = StarkCrimson,
            bubbleColor = StarkCrimson.copy(alpha = 0.14f),
            testTag = "hub_card_entreno"
        ),
        HubModuleCardSpec(
            code = "M-06",
            factionTag = "ARC BIO",
            module = MisCosasModule.NUTRICION,
            title = "Nutrición",
            subtitle = nutritionSubtitle,
            metaBadge = nutritionBadge,
            icon = Icons.Outlined.Restaurant,
            accentColor = ArcReactorCyan,
            bubbleColor = ArcReactorCyan.copy(alpha = 0.14f),
            testTag = "hub_card_nutricion"
        ),
        HubModuleCardSpec(
            code = "M-07",
            factionTag = "SS-SERUM",
            module = MisCosasModule.PROGRESO_FISICO,
            title = "Progreso físico",
            subtitle = progressSubtitle,
            metaBadge = bodyProgressUiState.nextWeighIn?.let { "Próx. ${it.nextDisplayDate}" },
            icon = Icons.Outlined.MonitorWeight,
            accentColor = DoomEmerald,
            bubbleColor = DoomEmeraldContainer,
            testTag = "hub_card_progreso"
        )
    )

    val financeCurrency = financeUiState.profile.currencySymbol
    val financeCommittedText = FinanceDomainHelper.formatEuros(financeUiState.totalCommittedMonthEuros, financeCurrency)
    val financeAvailText = FinanceDomainHelper.formatEuros(financeUiState.remainingBudgetEuros, financeCurrency)
    val financeSubtitle = "$financeCommittedText comprometido · ${financeUiState.activeSubscriptionsCount} cuotas fijas"
    val financeBadge = if (financeUiState.remainingBudgetEuros >= 0) "$financeAvailText LIBRES" else "EXCEDIDO"

    val vaultSubtitle = if (vaultUiState.totalCount > 0) {
        "${vaultUiState.commandsCount} comandos/SSH · ${vaultUiState.secretsCount} secretos protegidos"
    } else {
        "Comandos SO/Lab, conexiones SSH, enlaces y tokens E2EE"
    }
    val vaultBadge = if (vaultUiState.pinnedCount > 0) "${vaultUiState.pinnedCount} FIJADOS" else "${vaultUiState.totalCount} ITEMS"

    val usageSubtitle = when {
        !usageUiState.hasPermission -> "Permiso de acceso al uso pendiente de activar"
        usageUiState.topApp != null -> "Hoy ${UsageDomainHelper.formatDuration(usageUiState.totalMinutes)} · Top: ${usageUiState.topApp.appLabel}"
        else -> "Telemetría de apps, límites diarios e historial"
    }
    val usageBadge = when {
        !usageUiState.hasPermission -> "ACTIVAR"
        usageUiState.exceededLimitsCount > 0 -> "${usageUiState.exceededLimitsCount} EXCEDIDO"
        else -> "${usageUiState.goalPercent}% META"
    }

    val utilityGroupCards = listOf(
        HubModuleCardSpec(
            code = "M-08",
            factionTag = "STARK VAULT",
            module = MisCosasModule.FINANZAS,
            title = "Gastos y suscripciones",
            subtitle = financeSubtitle,
            metaBadge = financeBadge,
            icon = Icons.Outlined.AccountBalanceWallet,
            accentColor = StarkGold,
            bubbleColor = StarkGoldContainer,
            testTag = "hub_card_finanzas"
        ),
        HubModuleCardSpec(
            code = "M-09",
            factionTag = "DOOM E2EE",
            module = MisCosasModule.BOVEDA,
            title = "Bóveda rápida",
            subtitle = vaultSubtitle,
            metaBadge = vaultBadge,
            icon = Icons.Outlined.Shield,
            accentColor = DoomEmerald,
            bubbleColor = DoomEmeraldContainer,
            testTag = "hub_card_boveda"
        ),
        HubModuleCardSpec(
            code = "M-10",
            factionTag = "STARK TELEMETRY",
            module = MisCosasModule.USO,
            title = "Tiempo de uso",
            subtitle = usageSubtitle,
            metaBadge = usageBadge,
            icon = Icons.Outlined.HourglassBottom,
            accentColor = ArcReactorCyan,
            bubbleColor = MoonlightCyanContainer,
            testTag = "hub_card_uso"
        )
    )

    Surface(
        color = NightBgDeep,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NexusHudBackdrop()
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 640.dp
            val use4ColSummary = maxWidth >= 680.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with Workspace Branding & Cloud Pill
                item(key = "hub_header") {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = todayHuman.replaceFirstChar { it.uppercaseChar() },
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            MinimalHubCloudPill(
                                syncState = syncState,
                                onOpenDialog = { showCloudDialog = true },
                                onQuickSync = {
                                    cloudFeedback = null
                                    onSyncNow { res ->
                                        cloudFeedback = res.fold(
                                            onSuccess = { it },
                                            onFailure = { it.message ?: "Error al sincronizar" }
                                        )
                                    }
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "NEXUS PRIME",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = (-0.5).sp
                                        ),
                                        color = TextMoonlight
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = DoomEmeraldContainer,
                                        border = BorderStroke(1.dp, DoomEmerald.copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = "v4.2",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = DoomEmerald,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Centro de mando · 11 módulos E2EE",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate
                                )
                                val syncNotice = syncState.lastError ?: cloudFeedback
                                if (!syncNotice.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = syncNotice,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (syncState.lastError != null) EnfoqueCoralSoft else DoomEmerald,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            NexusEmblemBadge(modifier = Modifier.size(54.dp))
                        }
                    }
                }

                // Swipeable Stark x Doom Tactical Telemetry Carousel (all 9 modules, 1 focused card at a time)
                item(key = "hub_tactical_pager") {
                    val classHero = when (uniLive.kind) {
                        LiveStatusKind.ACTIVE_NOW -> "EN CLASE"
                        LiveStatusKind.NEXT_TODAY -> uniLive.mainText.substringAfterLast("·").trim().ifBlank { "HOY" }
                        else -> "LIBRE"
                    }
                    val examHero = when {
                        nextExam == null -> "LIBRE"
                        nextExam.daysRemaining < 0 -> "${abs(nextExam.daysRemaining)}d"
                        nextExam.daysRemaining == 0 -> "HOY"
                        else -> "${nextExam.daysRemaining}"
                    }
                    val examUnit = when {
                        nextExam == null -> ""
                        nextExam.daysRemaining < 0 -> "PASADO"
                        nextExam.daysRemaining == 0 -> "DÍA CLAVE"
                        nextExam.daysRemaining == 1 -> "DÍA REST."
                        else -> "DÍAS REST."
                    }
                    val examColor = when (nextExam?.urgency) {
                        ExamUrgencyTier.URGENT, ExamUrgencyTier.OVERDUE -> StarkCrimson
                        ExamUrgencyTier.SOON -> StarkGold
                        ExamUrgencyTier.CALM -> DoomEmerald
                        else -> TextMutedSlate
                    }

                    val kcalFraction = (consumedKcal.toFloat() / goalKcal.toFloat()).coerceIn(0f, 1f)
                    val financeFraction = if (financeUiState.profile.monthlyBudgetEuros > 0.0) {
                        (financeUiState.totalCommittedMonthEuros / financeUiState.profile.monthlyBudgetEuros).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    val financeColor = when {
                        financeUiState.remainingBudgetEuros < 0 -> StarkCrimson
                        financeUiState.budgetUsedPercent >= 80 -> StarkGold
                        else -> DoomEmerald
                    }

                    val slides = listOf(
                        HubPagerSlide(
                            sectorLabel = "SECTOR // FECHAS",
                            moduleTitle = "Fechas y exámenes",
                            heroValue = examHero,
                            heroUnit = examUnit,
                            detailLine = nextExam?.entity?.title ?: "Sin convocatorias pendientes",
                            secondaryLine = nextExam?.let {
                                "${DateTimeHelper.formatShortDayMonthEs(it.entity.dateIso)} · ${it.entity.timeHHmm} · ${it.prepPercent}% preparado"
                            } ?: "Añade exámenes o entregas para iniciar cuenta atrás",
                            progressFraction = nextExam?.let { it.prepPercent / 100f },
                            accentColor = examColor,
                            icon = Icons.Outlined.Event,
                            module = MisCosasModule.FECHAS
                        ),
                        HubPagerSlide(
                            sectorLabel = "SECTOR // HORARIO",
                            moduleTitle = "Mi horario",
                            heroValue = classHero,
                            heroUnit = if (uniLive.kind == LiveStatusKind.ACTIVE_NOW) "ACTIVA" else "",
                            detailLine = uniLive.mainText,
                            secondaryLine = uniLive.subText,
                            progressFraction = null,
                            accentColor = StarkGold,
                            icon = Icons.Outlined.School,
                            module = MisCosasModule.MI_HORARIO
                        ),
                        HubPagerSlide(
                            sectorLabel = "MISIÓN // PLANNER",
                            moduleTitle = "Night Planner",
                            heroValue = "${nightUiState.todayPendingCount}",
                            heroUnit = "HOY",
                            detailLine = "${nightUiState.totalPendingCount} tareas pendientes en total",
                            secondaryLine = if (nightUiState.oAuthSettings.isConnected) "Google Calendar sincronizado" else "Agenda horaria y alertas activas",
                            progressFraction = null,
                            accentColor = ElectricIndigoBright,
                            icon = Icons.Outlined.TaskAlt,
                            module = MisCosasModule.NIGHT_PLANNER
                        ),
                        HubPagerSlide(
                            sectorLabel = "PROYECTOS // ENFOQUE",
                            moduleTitle = "Enfoque Kanban",
                            heroValue = "${enfoqueUiState.activeTasksCount}",
                            heroUnit = "ACTIVOS",
                            detailLine = "${enfoqueUiState.priorityTodayTasks.size} prioridades asignadas para hoy",
                            secondaryLine = "Tablero táctil · Desliza y organiza fases",
                            progressFraction = null,
                            accentColor = StarkCrimson,
                            icon = Icons.Outlined.DonutLarge,
                            module = MisCosasModule.ENFOQUE
                        ),
                        HubPagerSlide(
                            sectorLabel = "PROTOCOLO // ENTRENO",
                            moduleTitle = "Entreno",
                            heroValue = if (workoutUiState.todayCompletedDays.isNotEmpty()) "OK" else workoutUiState.currentPlan.label.take(6).uppercase(),
                            heroUnit = if (workoutUiState.todayCompletedDays.isNotEmpty()) "COMPLETADO" else "RUTINA",
                            detailLine = workoutUiState.currentPlan.label,
                            secondaryLine = "Progreso en vivo · = Ant · Auto descanso 2m",
                            progressFraction = null,
                            accentColor = WorkoutTealSoft,
                            icon = Icons.Outlined.FitnessCenter,
                            module = MisCosasModule.ENTRENO
                        ),
                        HubPagerSlide(
                            sectorLabel = "REACTOR // NUTRICIÓN",
                            moduleTitle = "Nutrición",
                            heroValue = "$consumedKcal",
                            heroUnit = "/ $goalKcal KCAL",
                            detailLine = "${nutritionUiState.todayConsumedProteinG}g proteína · ${nutritionUiState.todayMetric.waterMl} ml agua",
                            secondaryLine = if (remainingKcal >= 0) "$remainingKcal kcal restantes hoy" else "+${abs(remainingKcal)} kcal sobre objetivo",
                            progressFraction = kcalFraction,
                            accentColor = ArcReactorCyan,
                            icon = Icons.Outlined.Restaurant,
                            module = MisCosasModule.NUTRICION
                        ),
                        HubPagerSlide(
                            sectorLabel = "BIO // PROGRESO",
                            moduleTitle = "Progreso físico",
                            heroValue = latestProgress?.weightKg?.let { BodyProgressDomainHelper.formatEs2(it) } ?: "—",
                            heroUnit = "KG",
                            detailLine = latestProgress?.muscleKg?.let { "Músculo ${BodyProgressDomainHelper.formatEs1(it)} kg · Grasa ${latestProgress.bodyFatPct?.let { f -> BodyProgressDomainHelper.formatEs1(f) } ?: "—"}%" } ?: "Sin mediciones recientes",
                            secondaryLine = bodyProgressUiState.nextWeighIn?.let { "Próximo control: ${it.nextDisplayDate}" } ?: "Bioimpedancia quincenal",
                            progressFraction = null,
                            accentColor = SyncSuccessGreen,
                            icon = Icons.Outlined.MonitorWeight,
                            module = MisCosasModule.PROGRESO_FISICO
                        ),
                        HubPagerSlide(
                            sectorLabel = "TESORERÍA // FINANZAS",
                            moduleTitle = "Gastos y suscripciones",
                            heroValue = "${financeUiState.remainingBudgetEuros.toInt()} $financeCurrency",
                            heroUnit = "LIBRES",
                            detailLine = "$financeCommittedText comprometido (${financeUiState.budgetUsedPercent}% del mes)",
                            secondaryLine = "${financeUiState.activeSubscriptionsCount} suscripciones activas · ${financeUiState.monthExpenses.size} gastos",
                            progressFraction = financeFraction,
                            accentColor = financeColor,
                            icon = Icons.Outlined.AccountBalanceWallet,
                            module = MisCosasModule.FINANZAS
                        ),
                        HubPagerSlide(
                            sectorLabel = "CÁMARA // BÓVEDA E2EE",
                            moduleTitle = "Bóveda rápida",
                            heroValue = "${vaultUiState.totalCount}",
                            heroUnit = "ITEMS",
                            detailLine = "${vaultUiState.commandsCount} comandos/SSH · ${vaultUiState.secretsCount} secretos protegidos",
                            secondaryLine = "${vaultUiState.pinnedCount} fijados en acceso rápido · Copia en 1 toque",
                            progressFraction = null,
                            accentColor = VaultVioletSoft,
                            icon = Icons.Outlined.Shield,
                            module = MisCosasModule.BOVEDA
                        ),
                        HubPagerSlide(
                            sectorLabel = "SYS-10 // BIENESTAR DIGITAL",
                            moduleTitle = "Tiempo de uso",
                            heroValue = UsageDomainHelper.formatDuration(usageUiState.totalMinutes),
                            heroUnit = "/ ${UsageDomainHelper.formatDuration(usageUiState.dailyGoalMinutes)}",
                            detailLine = if (!usageUiState.hasPermission) {
                                "Permiso PACKAGE_USAGE_STATS pendiente de activar"
                            } else {
                                "${usageUiState.allApps.size} apps activas hoy · ${usageUiState.activeRulesCount} límites configurados"
                            },
                            secondaryLine = usageUiState.topApp?.let {
                                "Top hoy: ${it.appLabel} (${UsageDomainHelper.formatDuration(it.durationMinutes)})"
                            } ?: "Pulsa para ver desglose por aplicación",
                            progressFraction = (usageUiState.goalPercent / 100f).coerceIn(0f, 1f),
                            accentColor = ArcReactorCyan,
                            icon = Icons.Outlined.HourglassBottom,
                            module = MisCosasModule.USO
                        ),
                        HubPagerSlide(
                            sectorLabel = "GPS // CARDIO & RELOJ",
                            moduleTitle = "Cardio y rutas",
                            heroValue = if (cardioUiState.todaySteps.stepsCount > 0) {
                                CardioTrackEngine.formatSteps(cardioUiState.todaySteps.stepsCount)
                            } else {
                                CardioTrackEngine.formatDistanceKmValueOnly(cardioUiState.weekDistanceMeters)
                            },
                            heroUnit = if (cardioUiState.todaySteps.stepsCount > 0) "PASOS HOY" else "KM SEMANA",
                            detailLine = if (cardioUiState.hasHealthPermissions) {
                                "${cardioUiState.todaySteps.sourceLabel.ifBlank { "Xiaomi Watch 2" }} · ${CardioTrackEngine.formatDistanceKm(cardioUiState.todaySteps.distanceMeters)} hoy"
                            } else {
                                "Grabador GPS en vivo · Mapa oscuro · GPX + Xiaomi Watch 2"
                            },
                            secondaryLine = "${cardioUiState.allActivities.size} rutas registradas · ${CardioTrackEngine.formatDistanceKm(cardioUiState.weekDistanceMeters)} esta semana",
                            progressFraction = (cardioUiState.stepsGoalPercent / 100f).coerceIn(0f, 1f),
                            accentColor = CardioOrangeSoft,
                            icon = Icons.AutoMirrored.Outlined.DirectionsRun,
                            module = MisCosasModule.CARDIO
                        )
                    )

                    val pagerState = rememberPagerState(pageCount = { slides.size })
                    val coroutineScope = rememberCoroutineScope()

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HorizontalPager(
                            state = pagerState,
                            pageSpacing = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hub_tactical_pager")
                        ) { page ->
                            val slide = slides[page]
                            HubTacticalPagerCard(
                                slide = slide,
                                pageIndex = page + 1,
                                totalPages = slides.size,
                                onClick = { onOpenModule(slide.module) }
                            )
                        }

                        // Pager indicator dots + swipe hint
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                slides.forEachIndexed { idx, slide ->
                                    val isCurrent = pagerState.currentPage == idx
                                    val dotWidth by animateDpAsState(
                                        targetValue = if (isCurrent) 20.dp else 6.dp,
                                        label = "pager_dot_w"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .height(6.dp)
                                            .width(dotWidth)
                                            .clip(RoundedCornerShape(50))
                                            .background(
                                                if (isCurrent) slide.accentColor else NightGlassHighlight
                                            )
                                            .clickable {
                                                coroutineScope.launch {
                                                    pagerState.animateScrollToPage(idx)
                                                }
                                            }
                                    )
                                }
                            }

                            Text(
                                text = "← Desliza entre módulos →",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = TextMutedSlate.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                // Section 1: Organización y estudio
                item(key = "sec_study") {
                    NexusSectionHeader(
                        title = "Organización y estudio",
                        trailingText = "${studyGroupCards.size} módulos"
                    )
                }

                item(key = "grid_study") {
                    HubModuleGroupGrid(
                        cards = studyGroupCards,
                        twoColumns = isWide,
                        onOpenModule = onOpenModule
                    )
                }

                // Section 2: Salud y rendimiento
                item(key = "sec_health") {
                    NexusSectionHeader(
                        title = "Salud y rendimiento",
                        trailingText = "${healthGroupCards.size} módulos"
                    )
                }

                item(key = "grid_health") {
                    HubModuleGroupGrid(
                        cards = healthGroupCards,
                        twoColumns = isWide,
                        onOpenModule = onOpenModule
                    )
                }

                // Section 3: Control personal y utilidades E2EE
                item(key = "sec_utilities") {
                    NexusSectionHeader(
                        title = "Control personal y utilidades",
                        trailingText = "${utilityGroupCards.size} módulos"
                    )
                }

                item(key = "grid_utilities") {
                    HubModuleGroupGrid(
                        cards = utilityGroupCards,
                        twoColumns = isWide,
                        onOpenModule = onOpenModule
                    )
                }

                item(key = "hub_bottom_spacer") {
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }
        }
    }

    if (showCloudDialog) {
        MisCosasCloudSyncDialog(
            syncState = syncState,
            onDismiss = { showCloudDialog = false },
            onConnect = { id, pin ->
                cloudFeedback = null
                onConnectCloud(id, pin) { res ->
                    res.onSuccess { msg ->
                        cloudFeedback = msg
                        showCloudDialog = false
                    }.onFailure { err ->
                        cloudFeedback = err.message ?: "No se pudo conectar"
                    }
                }
            },
            onSyncNow = {
                onSyncNow { res ->
                    cloudFeedback = res.fold(
                        onSuccess = { it },
                        onFailure = { it.message ?: "Error al sincronizar" }
                    )
                }
            },
            onDisconnect = {
                onDisconnectCloud()
                cloudFeedback = "Sincronización desconectada en este dispositivo"
                showCloudDialog = false
            }
        )
    }
}

private data class HubPagerSlide(
    val sectorLabel: String,
    val moduleTitle: String,
    val heroValue: String,
    val heroUnit: String,
    val detailLine: String,
    val secondaryLine: String,
    val progressFraction: Float?,
    val accentColor: Color,
    val icon: ImageVector,
    val module: MisCosasModule
)

@Composable
private fun HubTacticalPagerCard(
    slide: HubPagerSlide,
    pageIndex: Int,
    totalPages: Int,
    onClick: () -> Unit
) {
    val armorShape = rememberArmorShape(14.dp)
    Surface(
        onClick = onClick,
        shape = armorShape,
        color = NightCardSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(
                    slide.accentColor.copy(alpha = 0.60f),
                    NightGlassHighlight,
                    DoomEmerald.copy(alpha = 0.28f)
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Outer-hugging 90-degree HUD corner reticles (kept well clear of inner text padding)
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokePx = 1.6.dp.toPx()
                val arm = 10.dp.toPx()
                val inset = 6.dp.toPx()
                val chamferInset = 15.dp.toPx()
                val cornerColor = slide.accentColor.copy(alpha = 0.50f)

                // Top-right corner bracket (clear of chamfer cut)
                drawLine(
                    color = cornerColor,
                    start = Offset(size.width - chamferInset - arm, inset),
                    end = Offset(size.width - chamferInset, inset),
                    strokeWidth = strokePx
                )
                drawLine(
                    color = cornerColor,
                    start = Offset(size.width - inset, chamferInset),
                    end = Offset(size.width - inset, chamferInset + arm),
                    strokeWidth = strokePx
                )
                // Bottom-left corner bracket (clear of chamfer cut)
                drawLine(
                    color = cornerColor,
                    start = Offset(inset, size.height - chamferInset - arm),
                    end = Offset(inset, size.height - chamferInset),
                    strokeWidth = strokePx
                )
                drawLine(
                    color = cornerColor,
                    start = Offset(chamferInset, size.height - inset),
                    end = Offset(chamferInset + arm, size.height - inset),
                    strokeWidth = strokePx
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                slide.accentColor.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(80f, 40f),
                            radius = 540f
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Sector + Index
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(slide.accentColor.copy(alpha = 0.16f))
                                .border(1.dp, slide.accentColor.copy(alpha = 0.35f), RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = slide.icon,
                                contentDescription = slide.moduleTitle,
                                tint = slide.accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = slide.sectorLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 1.0.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = slide.accentColor
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = NightBgDeep.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, MinimalHairline)
                    ) {
                        Text(
                            text = "%02d / %02d".format(pageIndex, totalPages),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextMutedSlate,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Hero Telemetry Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = slide.heroValue,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.5).sp
                            ),
                            color = slide.accentColor,
                            maxLines = 1
                        )
                        if (slide.heroUnit.isNotBlank()) {
                            Text(
                                text = slide.heroUnit,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 0.8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextMutedSlate
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = slide.detailLine,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = TextMoonlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = slide.secondaryLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextStarlight.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (slide.progressFraction != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(NightBgDeep)
                            .border(1.dp, MinimalHairline, RoundedCornerShape(50))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(slide.progressFraction.coerceIn(0.03f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(slide.accentColor)
                        )
                    }
                }

                // Footer action strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = slide.moduleTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = TextMutedSlate
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = slide.accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, slide.accentColor.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Abrir",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = slide.accentColor
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = slide.accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubModuleGroupGrid(
    cards: List<HubModuleCardSpec>,
    twoColumns: Boolean,
    onOpenModule: (MisCosasModule) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (twoColumns) {
            cards.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { card ->
                        MinimalHubModuleCard(
                            code = card.code,
                            factionTag = card.factionTag,
                            title = card.title,
                            subtitle = card.subtitle,
                            metaBadge = card.metaBadge,
                            icon = card.icon,
                            accentColor = card.accentColor,
                            bubbleColor = card.bubbleColor,
                            testTag = card.testTag,
                            onClick = { onOpenModule(card.module) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            cards.forEach { card ->
                MinimalHubModuleCard(
                    code = card.code,
                    factionTag = card.factionTag,
                    title = card.title,
                    subtitle = card.subtitle,
                    metaBadge = card.metaBadge,
                    icon = card.icon,
                    accentColor = card.accentColor,
                    bubbleColor = card.bubbleColor,
                    testTag = card.testTag,
                    onClick = { onOpenModule(card.module) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun MisCosasCloudSyncDialog(
    syncState: MisCosasSyncUiState,
    onDismiss: () -> Unit,
    onConnect: (String, String) -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit
) {
    var identifier by remember(syncState.accountIdentifier) {
        mutableStateOf(syncState.accountIdentifier)
    }
    var password by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Nube Móvil ↔ Tablet",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Introduce el mismo Usuario y PIN en tu móvil y en tu tablet para sincronizar Entreno, Night Planner, Enfoque, Progreso físico, Nutrición, Fechas, Bóveda y Gastos con cifrado de extremo a extremo (AES-256-GCM).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("Usuario o alias") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoonlightCyan,
                        unfocusedBorderColor = MinimalHairline,
                        focusedTextColor = TextMoonlight,
                        unfocusedTextColor = TextMoonlight,
                        focusedLabelColor = MoonlightCyan,
                        unfocusedLabelColor = TextMutedSlate
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(if (syncState.isConnected) "Nuevo PIN (opcional para cambiar)" else "PIN o contraseña") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MoonlightCyan,
                        unfocusedBorderColor = MinimalHairline,
                        focusedTextColor = TextMoonlight,
                        unfocusedTextColor = TextMoonlight,
                        focusedLabelColor = MoonlightCyan,
                        unfocusedLabelColor = TextMutedSlate
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (syncState.isConnected) {
                    Text(
                        text = "Estado: Conectado como ${syncState.accountIdentifier}" +
                            if (syncState.isLiveConnected) " · Escuchando en vivo" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = SyncSuccessGreen
                    )
                }
            }
        },
        confirmButton = {
            if (syncState.isConnected && password.isBlank()) {
                Button(
                    onClick = {
                        onSyncNow()
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoonlightCyan,
                        contentColor = Color(0xFF06131E)
                    )
                ) {
                    Text("Sincronizar ahora", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = { onConnect(identifier, password) },
                    enabled = identifier.isNotBlank() && password.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MoonlightCyan,
                        contentColor = Color(0xFF06131E)
                    )
                ) {
                    Text("Conectar y sincronizar", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (syncState.isConnected) {
                    TextButton(onClick = onDisconnect) {
                        Text("Desvincular", color = ConflictWarningRed)
                    }
                }
                OutlinedButton(onClick = onDismiss) {
                    Text("Cerrar", color = TextStarlight)
                }
            }
        }
    )
}

@Composable
private fun MinimalHubModuleCard(
    code: String,
    factionTag: String,
    title: String,
    subtitle: String,
    metaBadge: String?,
    icon: ImageVector,
    accentColor: Color,
    bubbleColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val armorShape = rememberArmorShape(11.dp)
    Surface(
        onClick = onClick,
        shape = armorShape,
        color = NightCardSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(accentColor.copy(alpha = 0.36f), NightGlassHighlight, MinimalHairline)
            )
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 15.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Luminous vertical armor bar
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.90f))
            )

            Spacer(modifier = Modifier.width(12.dp))

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(bubbleColor)
                    .border(1.dp, accentColor.copy(alpha = 0.36f), RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = TextMutedSlate
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (metaBadge != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = metaBadge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentColor,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = factionTag,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentColor.copy(alpha = 0.85f)
                    )
                    Text(text = "·", style = MaterialTheme.typography.labelSmall, color = TextMutedSlate)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(NightBgDeep.copy(alpha = 0.65f))
                    .border(1.dp, MinimalHairline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = TextMutedSlate,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
    }
}

@Composable
private fun NexusEmblemBadge(modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NightCardSurface,
        border = BorderStroke(
            width = 1.5.dp,
            brush = Brush.linearGradient(
                listOf(StarkGold.copy(alpha = 0.85f), DoomEmerald.copy(alpha = 0.85f))
            )
        ),
        modifier = modifier
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_nexus_emblem),
            contentDescription = "Icono Nexus Prime",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(15.dp))
        )
    }
}

@Composable
fun MiHorarioModuleWrapper(
    onBackToHub: () -> Unit,
    onCreateTaskFromClass: (UniSubject, Boolean) -> Unit
) {
    BackHandler(enabled = true) {
        onBackToHub()
    }

    val subjectsCount = UniversityScheduleRepository.subjects.size
    val subtitle = "$subjectsCount asignaturas · ${UniversityScheduleRepository.courseSubtitle}"

    Scaffold(
        containerColor = NightBgDeep,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            NexusModuleTopBar(
                title = "Mi horario",
                subtitle = subtitle,
                icon = Icons.Outlined.School,
                accentColor = NocturnalAmber,
                iconContainerColor = NocturnalAmberContainer,
                onBackToHub = onBackToHub,
                backTestTag = "horario_back_to_hub"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            UniversityScheduleScreen(onCreateTaskFromClass = onCreateTaskFromClass)
        }
    }
}
