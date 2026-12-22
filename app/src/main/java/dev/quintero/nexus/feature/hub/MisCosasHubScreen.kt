package dev.quintero.nexus.feature.hub

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.quintero.nexus.BuildConfig
import dev.quintero.nexus.R
import dev.quintero.nexus.core.audio.JarvisVoiceEngine
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.JarvisReactorOrb
import dev.quintero.nexus.core.design.CalendarImportedPurple
import dev.quintero.nexus.core.design.CardioOrangeSoft
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.ElectricIndigoBright
import dev.quintero.nexus.core.design.EnfoqueCoralSoft
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.MoonlightCyan
import dev.quintero.nexus.core.design.NexusHudBackdrop
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusMinimalIconBadge
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NexusSectionHeader
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.NightGlassHighlight
import dev.quintero.nexus.core.design.NocturnalAmber
import dev.quintero.nexus.core.design.NocturnalAmberContainer
import dev.quintero.nexus.core.design.ObsidianGlass
import dev.quintero.nexus.core.design.StarkCrimson
import dev.quintero.nexus.core.design.StarkGold
import dev.quintero.nexus.core.design.StarkGoldMuted
import dev.quintero.nexus.core.design.SyncSuccessGreen
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.TitaniumSilver
import dev.quintero.nexus.core.design.VaultVioletSoft
import dev.quintero.nexus.core.design.WorkoutTealSoft
import dev.quintero.nexus.core.design.rememberArmorShape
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
import dev.quintero.nexus.feature.snippets.SnippetsUiState
import dev.quintero.nexus.feature.usage.UsageDomainHelper
import dev.quintero.nexus.feature.usage.UsageUiState
import dev.quintero.nexus.feature.vault.VaultUiState
import dev.quintero.nexus.feature.webhooks.WebhooksUiState
import dev.quintero.nexus.feature.workout.WorkoutUiState
import dev.quintero.nexus.sync.MisCosasSyncUiState
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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
    CARDIO,
    SNIPPETS,
    WEBHOOKS
}

private enum class HubCategoryFilter(val label: String) {
    ALL("Todos"),
    STUDY("Estudio"),
    HEALTH("Salud"),
    CONTROL("Control")
}

private data class HubModuleCardSpec(
    val module: MisCosasModule,
    val title: String,
    val subtitle: String,
    val metaBadge: String?,
    val icon: ImageVector,
    val accentColor: Color,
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
        syncState.isConnected -> DoomEmerald
        else -> TextMutedSlate
    }
    val borderColor = when {
        syncState.lastError != null -> ConflictWarningRed.copy(alpha = 0.40f)
        syncState.isConnected -> DoomEmerald.copy(alpha = 0.30f)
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
            color = ObsidianGlass,
            border = BorderStroke(0.85.dp, borderColor),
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
                        color = ArcReactorCyan
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
                Icon(
                    imageVector = if (syncState.isConnected) Icons.Outlined.CloudDone else Icons.Outlined.CloudOff,
                    contentDescription = "Sincronización móvil y tablet",
                    tint = if (syncState.isConnected) DoomEmerald else TextMutedSlate,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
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
                color = ObsidianGlass,
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier
                    .size(26.dp)
                    .testTag("hub_quick_sync_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = "Sincronizar ahora",
                        tint = ArcReactorCyan,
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
    cardioUiState: CardioUiState = CardioUiState(),
    isAppPinEnabled: Boolean = false,
    showPinSetupBanner: Boolean = false,
    onOpenSecuritySettings: () -> Unit = {},
    onOpenPinSetup: () -> Unit = {},
    onDismissPinSetupBanner: () -> Unit = {},
    hubDashboardUiState: HubDashboardUiState = HubDashboardUiState(),
    onRefreshWeather: () -> Unit = {},
    onChangeWeatherCity: (String) -> Unit = {},
    onToggleHabit: (String) -> Unit = {},
    onAddHabit: (String) -> Unit = {},
    onDeleteHabit: (String) -> Unit = {},
    snippetsUiState: SnippetsUiState = SnippetsUiState(),
    webhooksUiState: WebhooksUiState = WebhooksUiState(),
    isBriefingSpeaking: Boolean = false,
    onSpeakBriefing: (String) -> Unit = {}
) {
    val todayHuman = DateTimeHelper.formatFullDayShortEs(DateTimeHelper.todayIso())
    val uniLive = remember { UniversityScheduleRepository.resolveLiveStatus() }
    var showCloudDialog by remember { mutableStateOf(false) }
    var showWeatherDialog by remember { mutableStateOf(false) }
    var showHabitsDialog by remember { mutableStateOf(false) }
    var cloudFeedback by remember { mutableStateOf<String?>(null) }
    var selectedFilter by remember { mutableStateOf(HubCategoryFilter.ALL) }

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
            module = MisCosasModule.MI_HORARIO,
            title = "Mi horario",
            subtitle = horarioSubtitle,
            metaBadge = if (uniLive.kind == LiveStatusKind.ACTIVE_NOW) "AHORA" else null,
            icon = NexusIcons.Schedule,
            accentColor = ArcReactorCyan,
            testTag = "hub_card_horario"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.FECHAS,
            title = "Fechas",
            subtitle = examsSubtitle,
            metaBadge = examsBadge,
            icon = NexusIcons.Exams,
            accentColor = ExamLimeSoft,
            testTag = "hub_card_fechas"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.NIGHT_PLANNER,
            title = "Night Planner",
            subtitle = nightSubtitle,
            metaBadge = if (nightUiState.totalPendingCount > 0) "${nightUiState.totalPendingCount}" else null,
            icon = NexusIcons.Planner,
            accentColor = StarkGold,
            testTag = "hub_card_night_planner"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.ENFOQUE,
            title = "Enfoque",
            subtitle = enfoqueSubtitle,
            metaBadge = if (enfoqueUiState.priorityTodayTasks.isNotEmpty()) "${enfoqueUiState.priorityTodayTasks.size} HOY" else null,
            icon = NexusIcons.Focus,
            accentColor = CalendarImportedPurple,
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
        else -> "GPS"
    }

    val healthGroupCards = listOf(
        HubModuleCardSpec(
            module = MisCosasModule.CARDIO,
            title = "Cardio y rutas",
            subtitle = cardioSubtitle,
            metaBadge = cardioBadge,
            icon = NexusIcons.Cardio,
            accentColor = CardioOrangeSoft,
            testTag = "hub_card_cardio"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.ENTRENO,
            title = "Entreno",
            subtitle = workoutSubtitle,
            metaBadge = if (workoutUiState.todayCompletedDays.isNotEmpty()) "HECHO" else null,
            icon = NexusIcons.Workout,
            accentColor = StarkCrimson,
            testTag = "hub_card_entreno"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.NUTRICION,
            title = "Nutrición",
            subtitle = nutritionSubtitle,
            metaBadge = nutritionBadge,
            icon = NexusIcons.Nutrition,
            accentColor = ArcReactorCyan,
            testTag = "hub_card_nutricion"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.PROGRESO_FISICO,
            title = "Progreso físico",
            subtitle = progressSubtitle,
            metaBadge = bodyProgressUiState.nextWeighIn?.let { "Próx. ${it.nextDisplayDate}" },
            icon = NexusIcons.BodyProgress,
            accentColor = DoomEmerald,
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

    val snippetsSubtitle = if (snippetsUiState.totalCount > 0) {
        "${snippetsUiState.totalCount} comandos · ${snippetsUiState.favoritesCount} favoritos · Offline"
    } else {
        "Comandos de terminal, atajos y fragmentos offline"
    }
    val snippetsBadge = "${snippetsUiState.totalCount} CMD"

    val webhooksSubtitle = if (webhooksUiState.totalHostsCount > 0) {
        "${webhooksUiState.onlineHostsCount}/${webhooksUiState.totalHostsCount} equipos · ${webhooksUiState.webhookItems.size} hooks · ${webhooksUiState.linkItems.size} enlaces"
    } else {
        "Monitor LAN, webhooks HTTP y enlaces directos"
    }
    val webhooksBadge = if (webhooksUiState.totalHostsCount > 0) {
        "${webhooksUiState.onlineHostsCount}/${webhooksUiState.totalHostsCount} ON"
    } else {
        "${webhooksUiState.totalItemsCount} ITEMS"
    }

    val utilityGroupCards = listOf(
        HubModuleCardSpec(
            module = MisCosasModule.SNIPPETS,
            title = "Snippets y comandos",
            subtitle = snippetsSubtitle,
            metaBadge = snippetsBadge,
            icon = NexusIcons.Snippets,
            accentColor = ArcReactorCyan,
            testTag = "hub_card_snippets"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.WEBHOOKS,
            title = "Accesos y webhooks",
            subtitle = webhooksSubtitle,
            metaBadge = webhooksBadge,
            icon = NexusIcons.Webhooks,
            accentColor = DoomEmerald,
            testTag = "hub_card_webhooks"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.FINANZAS,
            title = "Gastos y suscripciones",
            subtitle = financeSubtitle,
            metaBadge = financeBadge,
            icon = NexusIcons.Finance,
            accentColor = StarkGold,
            testTag = "hub_card_finanzas"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.BOVEDA,
            title = "Bóveda rápida",
            subtitle = vaultSubtitle,
            metaBadge = vaultBadge,
            icon = NexusIcons.Vault,
            accentColor = DoomEmerald,
            testTag = "hub_card_boveda"
        ),
        HubModuleCardSpec(
            module = MisCosasModule.USO,
            title = "Tiempo de uso",
            subtitle = usageSubtitle,
            metaBadge = usageBadge,
            icon = NexusIcons.Usage,
            accentColor = ArcReactorCyan,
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

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header with Stark Obsidian Branding & Cloud Pill
                    item(key = "hub_header") {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = todayHuman.replaceFirstChar { it.uppercaseChar() },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        letterSpacing = 0.3.sp
                                    ),
                                    color = TextMutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    onClick = onOpenSecuritySettings,
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianGlass,
                                    border = BorderStroke(
                                        0.85.dp,
                                        if (isAppPinEnabled) DoomEmerald.copy(alpha = 0.34f) else ArcReactorCyan.copy(alpha = 0.34f)
                                    ),
                                    modifier = Modifier.testTag("hub_jarvis_security_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isAppPinEnabled) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                            contentDescription = "Seguridad J.A.R.V.I.S.",
                                            tint = if (isAppPinEnabled) DoomEmerald else ArcReactorCyan,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (isAppPinEnabled) "J.A.R.V.I.S." else "PIN 6d",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = TextMoonlight,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(6.dp))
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

                            Spacer(modifier = Modifier.height(14.dp))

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
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.6.sp
                                            ),
                                            color = TextMoonlight
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ObsidianGlass,
                                            border = BorderStroke(0.85.dp, MinimalHairline)
                                        ) {
                                            Text(
                                                text = "v${BuildConfig.VERSION_NAME}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                ),
                                                color = TitaniumSilver.copy(alpha = 0.85f),
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.5.dp)
                                                .clip(CircleShape)
                                                .background(ArcReactorCyan.copy(alpha = 0.85f))
                                        )
                                        Text(
                                            text = "Centro de mando · 13 módulos E2EE",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMutedSlate
                                        )
                                    }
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
                                NexusEmblemBadge(modifier = Modifier.size(52.dp))
                            }
                        }
                    }

                    if (showPinSetupBanner && !isAppPinEnabled) {
                        item(key = "hub_jarvis_pin_banner") {
                            Surface(
                                shape = rememberArmorShape(12.dp),
                                color = NightCardSurface,
                                border = BorderStroke(0.9.dp, ArcReactorCyan.copy(alpha = 0.42f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    JarvisReactorOrb(
                                        filledSegments = 0,
                                        accentColor = ArcReactorCyan,
                                        isActivePulse = true,
                                        modifier = Modifier.size(46.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Text(
                                            text = "J.A.R.V.I.S. // ACCESO EXTERNO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 9.5.sp,
                                                letterSpacing = 0.9.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = ArcReactorCyan
                                        )
                                        Text(
                                            text = "Establece tu PIN de 6 dígitos al abrir la app (sin huella).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMoonlight
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(top = 4.dp)
                                        ) {
                                            Surface(
                                                onClick = onOpenPinSetup,
                                                shape = RoundedCornerShape(9.dp),
                                                color = ArcReactorCyan
                                            ) {
                                                Text(
                                                    text = "Crear PIN 6 dígitos",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color(0xFF04141F),
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                                )
                                            }
                                            Text(
                                                text = "Más tarde",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMutedSlate,
                                                modifier = Modifier
                                                    .clickable(onClick = onDismissPinSetupBanner)
                                                    .padding(horizontal = 6.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Swipeable Minimalist Stark HUD Telemetry Carousel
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
                                sectorLabel = "FECHAS",
                                moduleTitle = "Fechas y exámenes",
                                heroValue = examHero,
                                heroUnit = examUnit,
                                detailLine = nextExam?.entity?.title ?: "Sin convocatorias pendientes",
                                secondaryLine = nextExam?.let {
                                    "${DateTimeHelper.formatShortDayMonthEs(it.entity.dateIso)} · ${it.entity.timeHHmm} · ${it.prepPercent}% preparado"
                                } ?: "Añade exámenes o entregas para iniciar cuenta atrás",
                                progressFraction = nextExam?.let { it.prepPercent / 100f },
                                accentColor = examColor,
                                icon = NexusIcons.Exams,
                                module = MisCosasModule.FECHAS
                            ),
                            HubPagerSlide(
                                sectorLabel = "CARDIO & WATCH",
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
                                    "Grabador GPS · Mapa oscuro · GPX + Xiaomi Watch 2"
                                },
                                secondaryLine = "${cardioUiState.allActivities.size} rutas registradas · ${CardioTrackEngine.formatDistanceKm(cardioUiState.weekDistanceMeters)} esta semana",
                                progressFraction = (cardioUiState.stepsGoalPercent / 100f).coerceIn(0f, 1f),
                                accentColor = CardioOrangeSoft,
                                icon = NexusIcons.Cardio,
                                module = MisCosasModule.CARDIO
                            ),
                            HubPagerSlide(
                                sectorLabel = "HORARIO",
                                moduleTitle = "Mi horario",
                                heroValue = classHero,
                                heroUnit = if (uniLive.kind == LiveStatusKind.ACTIVE_NOW) "ACTIVA" else "",
                                detailLine = uniLive.mainText,
                                secondaryLine = uniLive.subText,
                                progressFraction = null,
                                accentColor = ArcReactorCyan,
                                icon = NexusIcons.Schedule,
                                module = MisCosasModule.MI_HORARIO
                            ),
                            HubPagerSlide(
                                sectorLabel = "PLANNER",
                                moduleTitle = "Night Planner",
                                heroValue = "${nightUiState.todayPendingCount}",
                                heroUnit = "HOY",
                                detailLine = "${nightUiState.totalPendingCount} tareas pendientes en total",
                                secondaryLine = if (nightUiState.oAuthSettings.isConnected) "Google Calendar sincronizado" else "Agenda horaria y alertas activas",
                                progressFraction = null,
                                accentColor = StarkGold,
                                icon = NexusIcons.Planner,
                                module = MisCosasModule.NIGHT_PLANNER
                            ),
                            HubPagerSlide(
                                sectorLabel = "ENFOQUE",
                                moduleTitle = "Enfoque Kanban",
                                heroValue = "${enfoqueUiState.activeTasksCount}",
                                heroUnit = "ACTIVOS",
                                detailLine = "${enfoqueUiState.priorityTodayTasks.size} prioridades asignadas para hoy",
                                secondaryLine = "Tablero táctil · Desliza y organiza fases",
                                progressFraction = null,
                                accentColor = CalendarImportedPurple,
                                icon = NexusIcons.Focus,
                                module = MisCosasModule.ENFOQUE
                            ),
                            HubPagerSlide(
                                sectorLabel = "ENTRENO",
                                moduleTitle = "Entreno",
                                heroValue = if (workoutUiState.todayCompletedDays.isNotEmpty()) "OK" else workoutUiState.currentPlan.label.take(6).uppercase(),
                                heroUnit = if (workoutUiState.todayCompletedDays.isNotEmpty()) "COMPLETADO" else "RUTINA",
                                detailLine = workoutUiState.currentPlan.label,
                                secondaryLine = "Progreso en vivo · = Ant · Auto descanso 2m",
                                progressFraction = null,
                                accentColor = WorkoutTealSoft,
                                icon = NexusIcons.Workout,
                                module = MisCosasModule.ENTRENO
                            ),
                            HubPagerSlide(
                                sectorLabel = "NUTRICIÓN",
                                moduleTitle = "Nutrición",
                                heroValue = "$consumedKcal",
                                heroUnit = "/ $goalKcal KCAL",
                                detailLine = "${nutritionUiState.todayConsumedProteinG}g proteína · ${nutritionUiState.todayMetric.waterMl} ml agua",
                                secondaryLine = if (remainingKcal >= 0) "$remainingKcal kcal restantes hoy" else "+${abs(remainingKcal)} kcal sobre objetivo",
                                progressFraction = kcalFraction,
                                accentColor = ArcReactorCyan,
                                icon = NexusIcons.Nutrition,
                                module = MisCosasModule.NUTRICION
                            ),
                            HubPagerSlide(
                                sectorLabel = "PROGRESO",
                                moduleTitle = "Progreso físico",
                                heroValue = latestProgress?.weightKg?.let { BodyProgressDomainHelper.formatEs2(it) } ?: "—",
                                heroUnit = "KG",
                                detailLine = latestProgress?.muscleKg?.let { "Músculo ${BodyProgressDomainHelper.formatEs1(it)} kg · Grasa ${latestProgress.bodyFatPct?.let { f -> BodyProgressDomainHelper.formatEs1(f) } ?: "—"}%" } ?: "Sin mediciones recientes",
                                secondaryLine = bodyProgressUiState.nextWeighIn?.let { "Próximo control: ${it.nextDisplayDate}" } ?: "Bioimpedancia quincenal",
                                progressFraction = null,
                                accentColor = DoomEmerald,
                                icon = NexusIcons.BodyProgress,
                                module = MisCosasModule.PROGRESO_FISICO
                            ),
                            HubPagerSlide(
                                sectorLabel = "FINANZAS",
                                moduleTitle = "Gastos y suscripciones",
                                heroValue = "${financeUiState.remainingBudgetEuros.toInt()} $financeCurrency",
                                heroUnit = "LIBRES",
                                detailLine = "$financeCommittedText comprometido (${financeUiState.budgetUsedPercent}% del mes)",
                                secondaryLine = "${financeUiState.activeSubscriptionsCount} suscripciones activas · ${financeUiState.monthExpenses.size} gastos",
                                progressFraction = financeFraction,
                                accentColor = financeColor,
                                icon = NexusIcons.Finance,
                                module = MisCosasModule.FINANZAS
                            ),
                            HubPagerSlide(
                                sectorLabel = "BÓVEDA E2EE",
                                moduleTitle = "Bóveda rápida",
                                heroValue = "${vaultUiState.totalCount}",
                                heroUnit = "ITEMS",
                                detailLine = "${vaultUiState.commandsCount} comandos/SSH · ${vaultUiState.secretsCount} secretos protegidos",
                                secondaryLine = "${vaultUiState.pinnedCount} fijados en acceso rápido · Copia en 1 toque",
                                progressFraction = null,
                                accentColor = VaultVioletSoft,
                                icon = NexusIcons.Vault,
                                module = MisCosasModule.BOVEDA
                            ),
                            HubPagerSlide(
                                sectorLabel = "TIEMPO DE USO",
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
                                accentColor = ElectricIndigoBright,
                                icon = NexusIcons.Usage,
                                module = MisCosasModule.USO
                            ),
                            HubPagerSlide(
                                sectorLabel = "SNIPPETS",
                                moduleTitle = "Snippets y comandos",
                                heroValue = "${snippetsUiState.totalCount}",
                                heroUnit = "CMD",
                                detailLine = "${snippetsUiState.favoritesCount} favoritos · ${snippetsUiState.totalCopiesCount} copias en 1 toque",
                                secondaryLine = "Git · ADB · Docker · Linux · SQL · Redes offline",
                                progressFraction = null,
                                accentColor = ArcReactorCyan,
                                icon = NexusIcons.Snippets,
                                module = MisCosasModule.SNIPPETS
                            ),
                            HubPagerSlide(
                                sectorLabel = "RED & WEBHOOKS",
                                moduleTitle = "Accesos y webhooks",
                                heroValue = if (webhooksUiState.totalHostsCount > 0) {
                                    "${webhooksUiState.onlineHostsCount}/${webhooksUiState.totalHostsCount}"
                                } else {
                                    "${webhooksUiState.totalItemsCount}"
                                },
                                heroUnit = if (webhooksUiState.totalHostsCount > 0) "HOSTS ON" else "ACCESOS",
                                detailLine = "${webhooksUiState.webhookItems.size} webhooks · ${webhooksUiState.linkItems.size} accesos directos",
                                secondaryLine = "Estado LAN TCP/HTTPS · Lanzador de webhooks",
                                progressFraction = if (webhooksUiState.totalHostsCount > 0) {
                                    (webhooksUiState.onlineHostsCount.toFloat() / webhooksUiState.totalHostsCount.toFloat()).coerceIn(0f, 1f)
                                } else null,
                                accentColor = DoomEmerald,
                                icon = NexusIcons.Webhooks,
                                module = MisCosasModule.WEBHOOKS
                            )
                        )

                        val totalPages = 1 + slides.size
                        val pagerState = rememberPagerState(initialPage = 0, pageCount = { totalPages })
                        val coroutineScope = rememberCoroutineScope()

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            HorizontalPager(
                                state = pagerState,
                                pageSpacing = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hub_tactical_pager")
                            ) { page ->
                                if (page == 0) {
                                    HubBriefingPagerCard(
                                        dashboardState = hubDashboardUiState,
                                        uniLive = uniLive,
                                        nightUiState = nightUiState,
                                        workoutUiState = workoutUiState,
                                        consumedKcal = consumedKcal,
                                        goalKcal = goalKcal,
                                        proteinG = nutritionUiState.todayConsumedProteinG,
                                        waterMl = nutritionUiState.todayMetric.waterMl,
                                        cardioUiState = cardioUiState,
                                        totalPages = totalPages,
                                        onOpenModule = onOpenModule,
                                        onOpenWeatherDialog = { showWeatherDialog = true },
                                        onRefreshWeather = onRefreshWeather,
                                        onToggleHabit = onToggleHabit,
                                        onOpenHabitsDialog = { showHabitsDialog = true },
                                        isBriefingSpeaking = isBriefingSpeaking,
                                        onSpeakBriefing = onSpeakBriefing
                                    )
                                } else {
                                    val slide = slides[page - 1]
                                    HubTacticalPagerCard(
                                        slide = slide,
                                        pageIndex = page + 1,
                                        totalPages = totalPages,
                                        onClick = { onOpenModule(slide.module) }
                                    )
                                }
                            }

                            // Clean centered pager indicators
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    for (idx in 0 until totalPages) {
                                        val isCurrent = pagerState.currentPage == idx
                                        val indicatorColor = if (idx == 0) ArcReactorCyan else slides[idx - 1].accentColor
                                        val dotWidth by animateDpAsState(
                                            targetValue = if (isCurrent) 18.dp else 5.dp,
                                            label = "pager_dot_w"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .height(4.dp)
                                                .width(dotWidth)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (isCurrent) indicatorColor.copy(alpha = 0.90f)
                                                    else NightGlassHighlight
                                                )
                                                .clickable {
                                                    coroutineScope.launch {
                                                        pagerState.animateScrollToPage(idx)
                                                    }
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Minimalist category filter strip
                    item(key = "hub_filter_strip") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HubCategoryFilter.entries.forEach { filter ->
                                val selected = selectedFilter == filter
                                val count = when (filter) {
                                    HubCategoryFilter.ALL -> studyGroupCards.size + healthGroupCards.size + utilityGroupCards.size
                                    HubCategoryFilter.STUDY -> studyGroupCards.size
                                    HubCategoryFilter.HEALTH -> healthGroupCards.size
                                    HubCategoryFilter.CONTROL -> utilityGroupCards.size
                                }
                                Surface(
                                    onClick = { selectedFilter = filter },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) TitaniumSilver.copy(alpha = 0.12f) else ObsidianGlass,
                                    border = BorderStroke(
                                        0.85.dp,
                                        if (selected) TitaniumSilver.copy(alpha = 0.42f) else MinimalHairline
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = filter.label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 11.5.sp
                                            ),
                                            color = if (selected) TextMoonlight else TextMutedSlate
                                        )
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp
                                            ),
                                            color = if (selected) ArcReactorCyan else TextMutedSlate.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Section 1: Organización y estudio
                    if (selectedFilter == HubCategoryFilter.ALL || selectedFilter == HubCategoryFilter.STUDY) {
                        item(key = "sec_study") {
                            NexusSectionHeader(
                                title = "Organización y estudio",
                                trailingText = "${studyGroupCards.size}",
                                accentColor = ArcReactorCyan.copy(alpha = 0.75f)
                            )
                        }

                        item(key = "grid_study") {
                            HubModuleGroupGrid(
                                cards = studyGroupCards,
                                twoColumns = isWide,
                                onOpenModule = onOpenModule
                            )
                        }
                    }

                    // Section 2: Salud y rendimiento
                    if (selectedFilter == HubCategoryFilter.ALL || selectedFilter == HubCategoryFilter.HEALTH) {
                        item(key = "sec_health") {
                            NexusSectionHeader(
                                title = "Salud y rendimiento",
                                trailingText = "${healthGroupCards.size}",
                                accentColor = DoomEmerald.copy(alpha = 0.75f)
                            )
                        }

                        item(key = "grid_health") {
                            HubModuleGroupGrid(
                                cards = healthGroupCards,
                                twoColumns = isWide,
                                onOpenModule = onOpenModule
                            )
                        }
                    }

                    // Section 3: Control personal y utilidades
                    if (selectedFilter == HubCategoryFilter.ALL || selectedFilter == HubCategoryFilter.CONTROL) {
                        item(key = "sec_utilities") {
                            NexusSectionHeader(
                                title = "Control personal y utilidades",
                                trailingText = "${utilityGroupCards.size}",
                                accentColor = StarkGoldMuted.copy(alpha = 0.80f)
                            )
                        }

                        item(key = "grid_utilities") {
                            HubModuleGroupGrid(
                                cards = utilityGroupCards,
                                twoColumns = isWide,
                                onOpenModule = onOpenModule
                            )
                        }
                    }

                    item(key = "hub_bottom_spacer") {
                        Spacer(modifier = Modifier.height(12.dp))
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

    if (showWeatherDialog) {
        HubWeatherCityDialog(
            dashboardState = hubDashboardUiState,
            onDismiss = { showWeatherDialog = false },
            onRefresh = onRefreshWeather,
            onChangeCity = onChangeWeatherCity
        )
    }

    if (showHabitsDialog) {
        HubHabitsManagerDialog(
            dashboardState = hubDashboardUiState,
            onDismiss = { showHabitsDialog = false },
            onToggleHabit = onToggleHabit,
            onAddHabit = onAddHabit,
            onDeleteHabit = onDeleteHabit
        )
    }
}

@Composable
private fun HubBriefingPagerCard(
    dashboardState: HubDashboardUiState,
    uniLive: dev.quintero.nexus.feature.schedule.UniLiveStatus,
    nightUiState: NightPlannerUiState,
    workoutUiState: WorkoutUiState,
    consumedKcal: Int,
    goalKcal: Int,
    proteinG: Int,
    waterMl: Int,
    cardioUiState: CardioUiState,
    totalPages: Int,
    onOpenModule: (MisCosasModule) -> Unit,
    onOpenWeatherDialog: () -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleHabit: (String) -> Unit,
    onOpenHabitsDialog: () -> Unit,
    isBriefingSpeaking: Boolean = false,
    onSpeakBriefing: (String) -> Unit = {}
) {
    val armorShape = rememberArmorShape(12.dp)
    val weather = dashboardState.weather
    val tempLabel = weather.temperatureC?.let { "${it.roundToInt()}°C" } ?: "--°"
    val weatherLabel = if (dashboardState.isLoadingWeather) {
        "${weather.cityName} · Cargando..."
    } else if (weather.temperatureC != null) {
        "${weather.cityName} · $tempLabel · ${weather.conditionLabel}"
    } else {
        "${weather.cityName} · Ver clima"
    }

    val hasLiveClass = uniLive.kind == LiveStatusKind.ACTIVE_NOW || uniLive.kind == LiveStatusKind.NEXT_TODAY
    val classTileTitle = if (hasLiveClass) "CLASE HOY" else "TAREAS HOY"
    val classTileValue = if (hasLiveClass) {
        uniLive.mainText
    } else {
        "${nightUiState.todayPendingCount} para hoy"
    }
    val classTileSub = if (hasLiveClass) {
        "${nightUiState.totalPendingCount} tareas pend."
    } else {
        "${nightUiState.totalPendingCount} total pend."
    }
    val classTargetModule = if (hasLiveClass) MisCosasModule.MI_HORARIO else MisCosasModule.NIGHT_PLANNER

    val workoutValue = if (workoutUiState.todayCompletedDays.isNotEmpty()) {
        "Completado ✓"
    } else {
        workoutUiState.currentPlan.label
    }
    val workoutSub = if (workoutUiState.todayCompletedDays.isNotEmpty()) {
        "Entreno al día"
    } else {
        "Sesión planificada"
    }

    val macrosValue = "$consumedKcal / $goalKcal"
    val macrosSub = "${proteinG}g prot · ${waterMl}ml"

    val stepsValue = if (cardioUiState.todaySteps.stepsCount > 0) {
        "${CardioTrackEngine.formatSteps(cardioUiState.todaySteps.stepsCount)} p."
    } else {
        CardioTrackEngine.formatDistanceKm(cardioUiState.weekDistanceMeters)
    }
    val stepsSub = if (cardioUiState.todaySteps.stepsCount > 0) {
        "${cardioUiState.stepsGoalPercent}% meta Watch"
    } else {
        "${cardioUiState.allActivities.size} rutas GPS"
    }

    val animatedHabitsProgress by animateFloatAsState(
        targetValue = dashboardState.habitsProgressFraction.coerceIn(0f, 1f),
        label = "briefing_habits_progress"
    )

    Surface(
        shape = armorShape,
        color = NightCardSurface,
        border = BorderStroke(
            width = 0.9.dp,
            brush = Brush.linearGradient(
                listOf(
                    ArcReactorCyan.copy(alpha = 0.45f),
                    NightGlassHighlight.copy(alpha = 0.78f),
                    MinimalHairline
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hub_briefing_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokePx = 1.1.dp.toPx()
                val arm = 8.dp.toPx()
                val inset = 6.dp.toPx()
                val chamferInset = 14.dp.toPx()
                val cornerColor = ArcReactorCyan.copy(alpha = 0.36f)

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
                            colors = listOf(ArcReactorCyan.copy(alpha = 0.08f), Color.Transparent),
                            center = Offset(70f, 36f),
                            radius = 520f
                        )
                    )
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Header: BRIEFING HOY + Weather pill + page index
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(DoomEmerald)
                        )
                        Text(
                            text = "BRIEFING HOY",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 1.1.sp,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = ArcReactorCyan
                        )
                        Text(
                            text = "01/%02d".format(totalPages),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.5.sp
                            ),
                            color = TextMutedSlate.copy(alpha = 0.72f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            onClick = onOpenWeatherDialog,
                            shape = RoundedCornerShape(50),
                            color = ObsidianGlass,
                            border = BorderStroke(0.8.dp, MinimalHairline),
                            modifier = Modifier.testTag("briefing_weather_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WbSunny,
                                    contentDescription = "Clima local",
                                    tint = StarkGold,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = weatherLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = TextStarlight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            onClick = onRefreshWeather,
                            shape = CircleShape,
                            color = ObsidianGlass,
                            border = BorderStroke(0.8.dp, MinimalHairline),
                            modifier = Modifier.size(24.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Actualizar clima",
                                    tint = ArcReactorCyan,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Surface(
                            onClick = {
                                val speech = JarvisVoiceEngine.buildDailyBriefingSpeech(
                                    cityName = weather.cityName,
                                    tempC = weather.temperatureC,
                                    conditionLabel = weather.conditionLabel,
                                    classOrTasksSummary = if (hasLiveClass) {
                                        "Próxima clase: ${uniLive.mainText}"
                                    } else {
                                        "Tienes ${nightUiState.todayPendingCount} tareas pendientes hoy"
                                    },
                                    workoutSummary = if (workoutUiState.todayCompletedDays.isNotEmpty()) {
                                        "Entreno de hoy completado"
                                    } else {
                                        "Entreno planificado: ${workoutUiState.currentPlan.label}"
                                    },
                                    habitsDone = dashboardState.habitsCompletedCount,
                                    habitsTotal = dashboardState.habitsTotalCount
                                )
                                onSpeakBriefing(speech)
                            },
                            shape = CircleShape,
                            color = if (isBriefingSpeaking) DoomEmerald.copy(alpha = 0.16f) else ObsidianGlass,
                            border = BorderStroke(
                                0.8.dp,
                                if (isBriefingSpeaking) DoomEmerald.copy(alpha = 0.55f) else MinimalHairline
                            ),
                            modifier = Modifier
                                .size(24.dp)
                                .testTag("briefing_speak_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isBriefingSpeaking) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.VolumeUp,
                                    contentDescription = if (isBriefingSpeaking) "Detener resumen hablado" else "Escuchar resumen del día",
                                    tint = if (isBriefingSpeaking) DoomEmerald else ArcReactorCyan,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }

                // 2x2 Summary Bento Grid
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BriefingMiniTile(
                            label = classTileTitle,
                            value = classTileValue,
                            subtitle = classTileSub,
                            accentColor = ArcReactorCyan,
                            onClick = { onOpenModule(classTargetModule) },
                            modifier = Modifier.weight(1f)
                        )
                        BriefingMiniTile(
                            label = "ENTRENO",
                            value = workoutValue,
                            subtitle = workoutSub,
                            accentColor = StarkCrimson,
                            onClick = { onOpenModule(MisCosasModule.ENTRENO) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BriefingMiniTile(
                            label = "MACROS",
                            value = macrosValue,
                            subtitle = macrosSub,
                            accentColor = StarkGold,
                            onClick = { onOpenModule(MisCosasModule.NUTRICION) },
                            modifier = Modifier.weight(1f)
                        )
                        BriefingMiniTile(
                            label = "ACTIVIDAD",
                            value = stepsValue,
                            subtitle = stepsSub,
                            accentColor = CardioOrangeSoft,
                            onClick = { onOpenModule(MisCosasModule.CARDIO) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Daily Habits Progress Bar + Interactive Toggle Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "HÁBITOS HOY · ${dashboardState.habitsCompletedCount}/${dashboardState.habitsTotalCount} (${(dashboardState.habitsProgressFraction * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = TextStarlight
                        )
                        Surface(
                            onClick = onOpenHabitsDialog,
                            shape = RoundedCornerShape(50),
                            color = ObsidianGlass,
                            border = BorderStroke(0.75.dp, MinimalHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Gestionar hábitos",
                                    tint = DoomEmerald,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = "Editar",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = TextMutedSlate
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(NightBgDeep)
                    ) {
                        if (animatedHabitsProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(animatedHabitsProgress.coerceIn(0.03f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(DoomEmerald.copy(alpha = 0.72f), DoomEmerald)
                                        )
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        dashboardState.habits.forEach { habit ->
                            val done = habit.isCompletedOn(dashboardState.todayIso)
                            Surface(
                                onClick = { onToggleHabit(habit.id) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (done) DoomEmerald.copy(alpha = 0.16f) else ObsidianGlass,
                                border = BorderStroke(
                                    0.75.dp,
                                    if (done) DoomEmerald.copy(alpha = 0.55f) else MinimalHairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (done) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = DoomEmerald,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                    Text(
                                        text = habit.title,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (done) DoomEmerald else TextStarlight,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BriefingMiniTile(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianGlass,
        border = BorderStroke(0.75.dp, accentColor.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(4.5.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextMutedSlate,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = TextMoonlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = TextMutedSlate,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HubWeatherCityDialog(
    dashboardState: HubDashboardUiState,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onChangeCity: (String) -> Unit
) {
    val weather = dashboardState.weather
    var cityInput by remember(weather.cityName) { mutableStateOf(weather.cityName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Clima local · Open-Meteo",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val tempSummary = weather.temperatureC?.let {
                    "${it.roundToInt()}°C · ${weather.conditionLabel}"
                } ?: "Sin datos descargados todavía"
                val rangeSummary = if (weather.tempMinC != null && weather.tempMaxC != null) {
                    "Mín ${weather.tempMinC.roundToInt()}° / Máx ${weather.tempMaxC.roundToInt()}°" +
                        (weather.rainProbabilityPct?.let { " · Lluvia $it%" } ?: "")
                } else {
                    "Sin API Key · Caché offline automática"
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianGlass,
                    border = BorderStroke(0.8.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = weather.cityName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = ArcReactorCyan
                        )
                        Text(
                            text = tempSummary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMoonlight
                        )
                        Text(
                            text = rangeSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedSlate
                        )
                    }
                }

                OutlinedTextField(
                    value = cityInput,
                    onValueChange = { cityInput = it },
                    label = { Text("Cambiar ciudad (ej. Huelva, Sevilla, Madrid)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ArcReactorCyan,
                        unfocusedBorderColor = MinimalHairline,
                        focusedTextColor = TextMoonlight,
                        unfocusedTextColor = TextMoonlight,
                        focusedLabelColor = ArcReactorCyan,
                        unfocusedLabelColor = TextMutedSlate
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!dashboardState.cityFeedback.isNullOrBlank()) {
                    Text(
                        text = dashboardState.cityFeedback,
                        style = MaterialTheme.typography.labelSmall,
                        color = StarkGold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onChangeCity(cityInput) },
                enabled = cityInput.isNotBlank() && !dashboardState.isLoadingWeather,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = Color(0xFF04141F)
                )
            ) {
                Text(if (dashboardState.isLoadingWeather) "Cargando..." else "Actualizar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onRefresh) {
                    Text("Refrescar", color = DoomEmerald)
                }
                OutlinedButton(onClick = onDismiss) {
                    Text("Cerrar", color = TextStarlight)
                }
            }
        }
    )
}

@Composable
private fun HubHabitsManagerDialog(
    dashboardState: HubDashboardUiState,
    onDismiss: () -> Unit,
    onToggleHabit: (String) -> Unit,
    onAddHabit: (String) -> Unit,
    onDeleteHabit: (String) -> Unit
) {
    var newHabitTitle by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Hábitos diarios",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Se reinician automáticamente cada día para medir tu constancia en el Briefing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                dashboardState.habits.forEach { habit ->
                    val done = habit.isCompletedOn(dashboardState.todayIso)
                    Surface(
                        onClick = { onToggleHabit(habit.id) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (done) DoomEmerald.copy(alpha = 0.14f) else ObsidianGlass,
                        border = BorderStroke(
                            0.8.dp,
                            if (done) DoomEmerald.copy(alpha = 0.45f) else MinimalHairline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = if (done) DoomEmerald else TextMutedSlate.copy(alpha = 0.4f),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (done) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (done) DoomEmerald else TextMoonlight
                                )
                            }
                            IconButton(
                                onClick = { onDeleteHabit(habit.id) },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Eliminar hábito",
                                    tint = StarkCrimson,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newHabitTitle,
                        onValueChange = { newHabitTitle = it },
                        label = { Text("Nuevo hábito") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DoomEmerald,
                            unfocusedBorderColor = MinimalHairline,
                            focusedTextColor = TextMoonlight,
                            unfocusedTextColor = TextMoonlight,
                            focusedLabelColor = DoomEmerald,
                            unfocusedLabelColor = TextMutedSlate
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (newHabitTitle.isNotBlank()) {
                                onAddHabit(newHabitTitle)
                                newHabitTitle = ""
                            }
                        },
                        enabled = newHabitTitle.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DoomEmerald,
                            contentColor = Color(0xFF041910)
                        )
                    ) {
                        Text("Añadir", fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Listo", color = TextStarlight)
            }
        }
    )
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
    val armorShape = rememberArmorShape(12.dp)
    Surface(
        onClick = onClick,
        shape = armorShape,
        color = NightCardSurface,
        border = BorderStroke(
            width = 0.9.dp,
            brush = Brush.linearGradient(
                listOf(
                    slide.accentColor.copy(alpha = 0.42f),
                    NightGlassHighlight.copy(alpha = 0.75f),
                    MinimalHairline
                )
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle precision HUD corner reticles (restrained Stark aesthetic)
            Canvas(modifier = Modifier.matchParentSize()) {
                val strokePx = 1.1.dp.toPx()
                val arm = 8.dp.toPx()
                val inset = 6.dp.toPx()
                val chamferInset = 14.dp.toPx()
                val cornerColor = slide.accentColor.copy(alpha = 0.34f)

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
                                slide.accentColor.copy(alpha = 0.09f),
                                Color.Transparent
                            ),
                            center = Offset(70f, 36f),
                            radius = 480f
                        )
                    )
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Minimal icon + clean label + index
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        NexusMinimalIconBadge(
                            icon = slide.icon,
                            accentColor = slide.accentColor,
                            containerSize = 28.dp,
                            iconSize = 15.dp,
                            cornerRadius = 8.dp,
                            contentDescription = slide.moduleTitle
                        )
                        Text(
                            text = slide.sectorLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 1.2.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp
                            ),
                            color = TextStarlight.copy(alpha = 0.86f)
                        )
                    }

                    Text(
                        text = "%02d / %02d".format(pageIndex, totalPages),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = TextMutedSlate.copy(alpha = 0.78f)
                    )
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
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.6).sp
                            ),
                            color = TextMoonlight,
                            maxLines = 1
                        )
                        if (slide.heroUnit.isNotBlank()) {
                            Text(
                                text = slide.heroUnit,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    letterSpacing = 0.9.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = slide.accentColor.copy(alpha = 0.90f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = slide.detailLine,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = slide.secondaryLine,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedSlate,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (slide.progressFraction != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(NightBgDeep)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(slide.progressFraction.coerceIn(0.03f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            slide.accentColor.copy(alpha = 0.72f),
                                            slide.accentColor
                                        )
                                    )
                                )
                        )
                    }
                }

                // Minimalist footer row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = slide.moduleTitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = TextMutedSlate
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Abrir",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = slide.accentColor.copy(alpha = 0.92f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = slide.accentColor.copy(alpha = 0.92f),
                            modifier = Modifier.size(15.dp)
                        )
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
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        if (twoColumns) {
            cards.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { card ->
                        MinimalHubModuleCard(
                            title = card.title,
                            subtitle = card.subtitle,
                            metaBadge = card.metaBadge,
                            icon = card.icon,
                            accentColor = card.accentColor,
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
                    title = card.title,
                    subtitle = card.subtitle,
                    metaBadge = card.metaBadge,
                    icon = card.icon,
                    accentColor = card.accentColor,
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

/**
 * Clean minimalist Obsidian module row: fine custom glyph, full-width readable subtitle,
 * restrained micro-dot status pill, and subtle chevron (no loud faction tags or thick color bars).
 */
@Composable
private fun MinimalHubModuleCard(
    title: String,
    subtitle: String,
    metaBadge: String?,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        shape = cardShape,
        color = NightCardSurface,
        border = BorderStroke(
            width = 0.85.dp,
            brush = Brush.linearGradient(
                listOf(
                    NightGlassHighlight.copy(alpha = 0.85f),
                    MinimalHairline.copy(alpha = 0.80f),
                    MinimalHairline.copy(alpha = 0.45f)
                )
            )
        ),
        modifier = modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NexusMinimalIconBadge(
                icon = icon,
                accentColor = accentColor,
                containerSize = 40.dp,
                iconSize = 19.dp,
                cornerRadius = 11.dp,
                contentDescription = title
            )

            Spacer(modifier = Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = (-0.1).sp
                    ),
                    color = TextMoonlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = TextMutedSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (metaBadge != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NightBgDeep.copy(alpha = 0.85f),
                    border = BorderStroke(0.85.dp, MinimalHairline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.90f))
                        )
                        Text(
                            text = metaBadge,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = TextStarlight,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = TextMutedSlate.copy(alpha = 0.50f),
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Refined Marvel Stark Arc-ring emblem frame: concentric thin metallic arcs around the Nexus crest.
 */
@Composable
private fun NexusEmblemBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val outerStroke = 1.2.dp.toPx()
            val pad = outerStroke
            val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
            val topLeft = Offset(pad, pad)

            // Segmented Arc reactor precision ring (subtle Marvel nod)
            drawArc(
                color = ArcReactorCyan.copy(alpha = 0.45f),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = TitaniumSilver.copy(alpha = 0.30f),
                startAngle = 72f,
                sweepAngle = 92f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = StarkGoldMuted.copy(alpha = 0.40f),
                startAngle = 182f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = outerStroke, cap = StrokeCap.Round)
            )
        }
        Surface(
            shape = CircleShape,
            color = ObsidianGlass,
            border = BorderStroke(0.85.dp, MinimalHairline),
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_nexus_emblem),
                contentDescription = "Icono Nexus Prime",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        }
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
                icon = NexusIcons.Schedule,
                accentColor = ArcReactorCyan,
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
