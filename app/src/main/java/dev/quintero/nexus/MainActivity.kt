package dev.quintero.nexus

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.ViewTimeline
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.ViewTimeline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.BuildConfig
import dev.quintero.nexus.core.audio.JarvisAudioCue
import dev.quintero.nexus.core.audio.JarvisVoiceEngine
import dev.quintero.nexus.core.crypto.NexusAppSecurityManager
import dev.quintero.nexus.core.design.ArcReactorIgnitionScreen
import dev.quintero.nexus.core.design.JarvisAccessGateScreen
import dev.quintero.nexus.core.design.JarvisGateMode
import dev.quintero.nexus.core.design.JarvisSecuritySettingsDialog
import dev.quintero.nexus.feature.focus.EnfoqueModuleScreen
import dev.quintero.nexus.feature.focus.EnfoqueViewModel
import dev.quintero.nexus.feature.hub.MiHorarioModuleWrapper
import dev.quintero.nexus.feature.hub.MisCosasHubScreen
import dev.quintero.nexus.feature.hub.MisCosasModule
import dev.quintero.nexus.sync.MisCosasCloudSyncManager
import dev.quintero.nexus.feature.planner.NightPlannerTab
import dev.quintero.nexus.feature.planner.NightPlannerUiState
import dev.quintero.nexus.feature.planner.NightPlannerViewModel
import dev.quintero.nexus.feature.planner.EditTaskBottomSheet
import dev.quintero.nexus.feature.planner.GoogleCalendarSetupScreen
import dev.quintero.nexus.feature.planner.TasksWorkspaceScreen
import dev.quintero.nexus.feature.planner.TimelineAndConflictsScreen
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.ElectricIndigo
import dev.quintero.nexus.core.design.ElectricIndigoBright
import dev.quintero.nexus.core.design.ElectricIndigoContainer
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NexusTheme
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightBgSurface
import dev.quintero.nexus.core.design.NightBorderSubtle
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.SyncSuccessGreen
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.feature.cardio.CardioModuleScreen
import dev.quintero.nexus.feature.cardio.CardioViewModel
import dev.quintero.nexus.feature.exams.ExamsModuleScreen
import dev.quintero.nexus.feature.exams.ExamsViewModel
import dev.quintero.nexus.feature.finance.FinanceModuleScreen
import dev.quintero.nexus.feature.finance.FinanceViewModel
import dev.quintero.nexus.feature.nutrition.NutritionModuleScreen
import dev.quintero.nexus.feature.nutrition.NutritionViewModel
import dev.quintero.nexus.feature.progress.BodyProgressModuleScreen
import dev.quintero.nexus.feature.progress.BodyProgressViewModel
import dev.quintero.nexus.feature.schedule.UniversityScheduleRepository
import dev.quintero.nexus.feature.hub.HubDashboardViewModel
import dev.quintero.nexus.feature.snippets.SnippetsModuleScreen
import dev.quintero.nexus.feature.snippets.SnippetsViewModel
import dev.quintero.nexus.feature.usage.UsageModuleScreen
import dev.quintero.nexus.feature.usage.UsageViewModel
import dev.quintero.nexus.feature.vault.VaultModuleScreen
import dev.quintero.nexus.feature.vault.VaultViewModel
import dev.quintero.nexus.feature.webhooks.WebhooksModuleScreen
import dev.quintero.nexus.feature.webhooks.WebhooksViewModel
import dev.quintero.nexus.feature.workout.WorkoutModuleScreen
import dev.quintero.nexus.feature.workout.WorkoutViewModel
import kotlinx.coroutines.flow.MutableStateFlow

private enum class AppLaunchStage {
    IGNITION,
    LOCKED,
    PIN_SETUP,
    CONTENT
}

class MainActivity : ComponentActivity() {

    private val viewModel: NightPlannerViewModel by viewModels()
    private val workoutViewModel: WorkoutViewModel by viewModels()
    private val enfoqueViewModel: EnfoqueViewModel by viewModels()
    private val bodyProgressViewModel: BodyProgressViewModel by viewModels()
    private val nutritionViewModel: NutritionViewModel by viewModels()
    private val examsViewModel: ExamsViewModel by viewModels()
    private val vaultViewModel: VaultViewModel by viewModels()
    private val financeViewModel: FinanceViewModel by viewModels()
    private val usageViewModel: UsageViewModel by viewModels()
    private val cardioViewModel: CardioViewModel by viewModels()
    private val hubDashboardViewModel: HubDashboardViewModel by viewModels()
    private val snippetsViewModel: SnippetsViewModel by viewModels()
    private val webhooksViewModel: WebhooksViewModel by viewModels()
    private val oAuthNavigationTick = MutableStateFlow(0)
    private val requestedModuleTick = MutableStateFlow<Pair<MisCosasModule, Int>?>(null)
    private val syncManager by lazy { MisCosasCloudSyncManager.getInstance(applicationContext) }
    private val appSecurityManager by lazy { NexusAppSecurityManager.getInstance(applicationContext) }
    private val jarvisVoiceEngine by lazy { JarvisVoiceEngine.getInstance(applicationContext) }
    private var showIgnitionSplashState by mutableStateOf(true)
    private var isAppLockedState by mutableStateOf(false)
    private var lastBackgroundedAtMillis: Long = 0L

    override fun onStart() {
        super.onStart()
        if (appSecurityManager.shouldRelockOnForeground(lastBackgroundedAtMillis)) {
            isAppLockedState = true
        }
        lastBackgroundedAtMillis = 0L
        syncManager.onAppForegroundStart()
        workoutViewModel.refreshTodayDateIfNeeded()
        bodyProgressViewModel.refreshTodayDateIfNeeded()
        nutritionViewModel.refreshTodayDateIfNeeded()
        examsViewModel.refreshTodayDateIfNeeded()
        financeViewModel.refreshTodayDateIfNeeded()
        usageViewModel.refreshUsageStats()
        cardioViewModel.onAppForeground()
        hubDashboardViewModel.refreshIfNeeded()
    }

    override fun onStop() {
        lastBackgroundedAtMillis = System.currentTimeMillis()
        jarvisVoiceEngine.stopAll()
        syncManager.onAppForegroundStop()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        UniversityScheduleRepository.initialize(this)
        super.onCreate(savedInstanceState)
        showIgnitionSplashState = savedInstanceState == null
        isAppLockedState = appSecurityManager.currentConfig.isPinEnabled
        enableEdgeToEdge()
        checkOAuthRedirectIntent(intent)

        setContent {
            NexusTheme {
                val nightState by viewModel.uiState.collectAsStateWithLifecycle()
                val workoutState by workoutViewModel.uiState.collectAsStateWithLifecycle()
                val enfoqueState by enfoqueViewModel.uiState.collectAsStateWithLifecycle()
                val bodyProgressState by bodyProgressViewModel.uiState.collectAsStateWithLifecycle()
                val nutritionState by nutritionViewModel.uiState.collectAsStateWithLifecycle()
                val examsState by examsViewModel.uiState.collectAsStateWithLifecycle()
                val vaultState by vaultViewModel.uiState.collectAsStateWithLifecycle()
                val financeState by financeViewModel.uiState.collectAsStateWithLifecycle()
                val usageState by usageViewModel.uiState.collectAsStateWithLifecycle()
                val cardioState by cardioViewModel.uiState.collectAsStateWithLifecycle()
                val hubDashboardState by hubDashboardViewModel.uiState.collectAsStateWithLifecycle()
                val snippetsState by snippetsViewModel.uiState.collectAsStateWithLifecycle()
                val webhooksState by webhooksViewModel.uiState.collectAsStateWithLifecycle()
                val cloudSyncState by syncManager.syncState.collectAsStateWithLifecycle()
                val securityConfig by appSecurityManager.configFlow.collectAsStateWithLifecycle()
                val isVoiceSpeaking by jarvisVoiceEngine.isSpeakingFlow.collectAsStateWithLifecycle()
                val customAudioOverrides by jarvisVoiceEngine.customOverridesFlow.collectAsStateWithLifecycle()
                val availableSpanishVoices by jarvisVoiceEngine.availableSpanishVoicesFlow.collectAsStateWithLifecycle()
                val activeTtsVoiceName by jarvisVoiceEngine.activeTtsVoiceNameFlow.collectAsStateWithLifecycle()
                val oAuthTick by oAuthNavigationTick.collectAsStateWithLifecycle()
                val moduleRequest by requestedModuleTick.collectAsStateWithLifecycle()

                var activeModule by rememberSaveable { mutableStateOf(MisCosasModule.HUB) }
                var showJarvisPinSetup by rememberSaveable { mutableStateOf(false) }
                var showSecuritySettingsDialog by rememberSaveable { mutableStateOf(false) }
                var pendingImportCue by rememberSaveable { mutableStateOf<String?>(null) }

                val importAudioLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    val cueKey = pendingImportCue
                    pendingImportCue = null
                    val cue = JarvisAudioCue.entries.firstOrNull { it.name == cueKey }
                    if (uri != null && cue != null) {
                        jarvisVoiceEngine.importCustomAudio(cue, uri)
                            .onSuccess {
                                Toast.makeText(this@MainActivity, "Audio importado para ${cue.labelEs}", Toast.LENGTH_SHORT).show()
                                jarvisVoiceEngine.playCue(cue, interrupt = true)
                            }
                            .onFailure { err ->
                                Toast.makeText(this@MainActivity, err.message ?: "Error al importar audio", Toast.LENGTH_SHORT).show()
                            }
                    }
                }

                val shouldSecureWindow = isAppLockedState ||
                    showJarvisPinSetup ||
                    securityConfig.flagSecureAppWide ||
                    (activeModule == MisCosasModule.BOVEDA && securityConfig.flagSecureInVault)

                DisposableEffect(shouldSecureWindow) {
                    if (shouldSecureWindow) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                    onDispose { }
                }

                LaunchedEffect(oAuthTick) {
                    if (oAuthTick > 0) {
                        activeModule = MisCosasModule.NIGHT_PLANNER
                    }
                }

                LaunchedEffect(moduleRequest) {
                    moduleRequest?.let { (target, _) ->
                        activeModule = target
                    }
                }

                val launchStage = when {
                    showIgnitionSplashState -> AppLaunchStage.IGNITION
                    isAppLockedState -> AppLaunchStage.LOCKED
                    showJarvisPinSetup -> AppLaunchStage.PIN_SETUP
                    else -> AppLaunchStage.CONTENT
                }

                Crossfade(
                    targetState = launchStage,
                    animationSpec = tween(durationMillis = 320),
                    label = "app_launch_stage"
                ) { stage ->
                    when (stage) {
                        AppLaunchStage.IGNITION -> {
                            ArcReactorIgnitionScreen(
                                onReactorIgnite = {
                                    jarvisVoiceEngine.playCue(JarvisAudioCue.WELCOME_INDUSTRIES, interrupt = true)
                                },
                                onIgnitionComplete = {
                                    showIgnitionSplashState = false
                                    if (!isAppLockedState) {
                                        jarvisVoiceEngine.playCue(JarvisAudioCue.GREETING_BOSS, interrupt = false)
                                    }
                                }
                            )
                        }

                        AppLaunchStage.LOCKED -> {
                            JarvisAccessGateScreen(
                                mode = JarvisGateMode.UNLOCK,
                                allowSystemCredentialFallback = securityConfig.allowSystemCredentialFallback,
                                isVoiceEnabled = securityConfig.jarvisVoiceEnabled,
                                isVoiceSpeaking = isVoiceSpeaking,
                                onToggleVoiceMute = {
                                    val next = !securityConfig.jarvisVoiceEnabled
                                    appSecurityManager.setJarvisVoiceEnabled(next)
                                    if (!next) jarvisVoiceEngine.stopAll()
                                },
                                onGateShown = {
                                    jarvisVoiceEngine.playCue(JarvisAudioCue.GREETING_BOSS, interrupt = false)
                                },
                                onKeyTick = jarvisVoiceEngine::playKeyTick,
                                onAccessGrantedAudio = {
                                    jarvisVoiceEngine.playCue(JarvisAudioCue.ACCESS_GRANTED, interrupt = true)
                                },
                                onAccessDeniedAudio = {
                                    jarvisVoiceEngine.playCue(JarvisAudioCue.ACCESS_DENIED, interrupt = true)
                                },
                                onVerifyPin = appSecurityManager::verifySixDigitPin,
                                onUnlockSuccess = { isAppLockedState = false }
                            )
                        }

                        AppLaunchStage.PIN_SETUP -> {
                            JarvisAccessGateScreen(
                                mode = JarvisGateMode.SETUP_SIX_DIGIT_PIN,
                                isVoiceEnabled = securityConfig.jarvisVoiceEnabled,
                                isVoiceSpeaking = isVoiceSpeaking,
                                onToggleVoiceMute = {
                                    val next = !securityConfig.jarvisVoiceEnabled
                                    appSecurityManager.setJarvisVoiceEnabled(next)
                                    if (!next) jarvisVoiceEngine.stopAll()
                                },
                                onKeyTick = jarvisVoiceEngine::playKeyTick,
                                onAccessDeniedAudio = {
                                    jarvisVoiceEngine.playCue(JarvisAudioCue.ACCESS_DENIED, interrupt = true)
                                },
                                onPinSealedAudio = {
                                    jarvisVoiceEngine.playCue(JarvisAudioCue.PIN_SEALED, interrupt = true)
                                },
                                onPinConfigured = { newPin ->
                                    appSecurityManager.configureSixDigitPin(newPin)
                                    showJarvisPinSetup = false
                                    isAppLockedState = false
                                },
                                onCancelSetup = { showJarvisPinSetup = false }
                            )
                        }

                        AppLaunchStage.CONTENT -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Crossfade(targetState = activeModule, label = "mis_cosas_nav") { module ->
                                    when (module) {
                                        MisCosasModule.HUB -> {
                                            MisCosasHubScreen(
                                                nightUiState = nightState,
                                                workoutUiState = workoutState,
                                                enfoqueUiState = enfoqueState,
                                                onOpenModule = { target -> activeModule = target },
                                                syncState = cloudSyncState,
                                                onConnectCloud = { id, pin, cb -> syncManager.connectAccount(id, pin, cb) },
                                                onSyncNow = { cb -> syncManager.syncAllNow(cb) },
                                                onDisconnectCloud = { syncManager.disconnectAccount() },
                                                bodyProgressUiState = bodyProgressState,
                                                nutritionUiState = nutritionState,
                                                examsUiState = examsState,
                                                vaultUiState = vaultState,
                                                financeUiState = financeState,
                                                usageUiState = usageState,
                                                cardioUiState = cardioState,
                                                isAppPinEnabled = securityConfig.isPinEnabled,
                                                showPinSetupBanner = !securityConfig.isPinEnabled && !securityConfig.setupPromptDismissed,
                                                onOpenSecuritySettings = {
                                                    jarvisVoiceEngine.prepareInAppVoiceList()
                                                    showSecuritySettingsDialog = true
                                                },
                                                onOpenPinSetup = { showJarvisPinSetup = true },
                                                onDismissPinSetupBanner = appSecurityManager::dismissSetupPrompt,
                                                hubDashboardUiState = hubDashboardState,
                                                onRefreshWeather = { hubDashboardViewModel.refreshIfNeeded(force = true) },
                                                onChangeWeatherCity = hubDashboardViewModel::updateCityByName,
                                                onToggleHabit = { habitId ->
                                                    val wasAllDone = hubDashboardState.habitsTotalCount > 0 &&
                                                        hubDashboardState.habitsCompletedCount >= hubDashboardState.habitsTotalCount
                                                    val targetWasDone = hubDashboardState.habits
                                                        .firstOrNull { it.id == habitId }
                                                        ?.isCompletedOn(hubDashboardState.todayIso) == true
                                                    hubDashboardViewModel.toggleHabit(habitId)
                                                    val nextCompleted = if (targetWasDone) {
                                                        hubDashboardState.habitsCompletedCount - 1
                                                    } else {
                                                        hubDashboardState.habitsCompletedCount + 1
                                                    }
                                                    if (!wasAllDone &&
                                                        hubDashboardState.habitsTotalCount > 0 &&
                                                        nextCompleted >= hubDashboardState.habitsTotalCount
                                                    ) {
                                                        jarvisVoiceEngine.playCue(JarvisAudioCue.HABITS_COMPLETE, interrupt = false)
                                                    }
                                                },
                                                onAddHabit = hubDashboardViewModel::addHabit,
                                                onDeleteHabit = hubDashboardViewModel::deleteHabit,
                                                snippetsUiState = snippetsState,
                                                webhooksUiState = webhooksState,
                                                isBriefingSpeaking = isVoiceSpeaking,
                                                onSpeakBriefing = jarvisVoiceEngine::toggleDailyBriefingSpeech
                                            )
                                        }

                                        MisCosasModule.MI_HORARIO -> {
                                            MiHorarioModuleWrapper(
                                                onBackToHub = { activeModule = MisCosasModule.HUB },
                                                onCreateTaskFromClass = { subject, isPractice ->
                                                    viewModel.prefillTaskFromUniClass(subject, isPractice)
                                                    activeModule = MisCosasModule.NIGHT_PLANNER
                                                }
                                            )
                                        }

                                        MisCosasModule.ENTRENO -> {
                                            WorkoutModuleScreen(
                                                viewModel = workoutViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.NIGHT_PLANNER -> {
                                            NightPlannerAppRoot(
                                                state = nightState,
                                                viewModel = viewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.ENFOQUE -> {
                                            EnfoqueModuleScreen(
                                                viewModel = enfoqueViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.PROGRESO_FISICO -> {
                                            BodyProgressModuleScreen(
                                                viewModel = bodyProgressViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.NUTRICION -> {
                                            NutritionModuleScreen(
                                                viewModel = nutritionViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.FECHAS -> {
                                            ExamsModuleScreen(
                                                viewModel = examsViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.BOVEDA -> {
                                            VaultModuleScreen(
                                                viewModel = vaultViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB },
                                                isAppPinEnabled = securityConfig.isPinEnabled,
                                                onOpenAppSecurity = { showSecuritySettingsDialog = true }
                                            )
                                        }

                                        MisCosasModule.FINANZAS -> {
                                            FinanceModuleScreen(
                                                viewModel = financeViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.USO -> {
                                            UsageModuleScreen(
                                                viewModel = usageViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.CARDIO -> {
                                            CardioModuleScreen(
                                                viewModel = cardioViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.SNIPPETS -> {
                                            SnippetsModuleScreen(
                                                viewModel = snippetsViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }

                                        MisCosasModule.WEBHOOKS -> {
                                            WebhooksModuleScreen(
                                                viewModel = webhooksViewModel,
                                                onBackToHub = { activeModule = MisCosasModule.HUB }
                                            )
                                        }
                                    }
                                }

                                if (showSecuritySettingsDialog) {
                                    JarvisSecuritySettingsDialog(
                                        config = securityConfig,
                                        customAudioOverrides = customAudioOverrides,
                                        onDismiss = { showSecuritySettingsDialog = false },
                                        onOpenPinSetup = {
                                            showSecuritySettingsDialog = false
                                            showJarvisPinSetup = true
                                        },
                                        onSelectTimeoutSeconds = appSecurityManager::setRelockTimeoutSeconds,
                                        onToggleDeviceFallback = appSecurityManager::setAllowSystemCredentialFallback,
                                        onToggleFlagSecureInVault = appSecurityManager::setFlagSecureInVault,
                                        onToggleFlagSecureAppWide = appSecurityManager::setFlagSecureAppWide,
                                        onToggleVoiceEnabled = { enabled ->
                                            appSecurityManager.setJarvisVoiceEnabled(enabled)
                                            if (!enabled) jarvisVoiceEngine.stopAll()
                                        },
                                        onToggleHudSfxEnabled = appSecurityManager::setJarvisHudSfxEnabled,
                                        onToggleRespectSilentMode = appSecurityManager::setJarvisRespectSilentMode,
                                        onTestVoice = {
                                            jarvisVoiceEngine.playCue(JarvisAudioCue.WELCOME_INDUSTRIES, interrupt = true)
                                            jarvisVoiceEngine.playCue(JarvisAudioCue.GREETING_BOSS, interrupt = false)
                                        },
                                        onPreviewCue = { cue ->
                                            jarvisVoiceEngine.playCue(cue, interrupt = true)
                                        },
                                        onImportCustomCue = { cue ->
                                            pendingImportCue = cue.name
                                            importAudioLauncher.launch(arrayOf("audio/*"))
                                        },
                                        onClearCustomCue = { cue ->
                                            jarvisVoiceEngine.clearCustomAudio(cue)
                                            Toast.makeText(this@MainActivity, "Audio de serie restaurado", Toast.LENGTH_SHORT).show()
                                        },
                                        activeInAppVoiceLabel = when {
                                            securityConfig.preferredTtsVoiceName.isNotBlank() ->
                                                "Manual · ${securityConfig.preferredTtsVoiceName}"
                                            activeTtsVoiceName.isNotBlank() ->
                                                "Auto · $activeTtsVoiceName"
                                            else ->
                                                "Auto · Castellano (es-ES)"
                                        },
                                        availableSpanishVoices = availableSpanishVoices,
                                        onCycleInAppVoice = {
                                            if (availableSpanishVoices.size > 1) {
                                                val currentPref = securityConfig.preferredTtsVoiceName
                                                val currentIdx = availableSpanishVoices.indexOf(currentPref)
                                                val nextName = if (currentPref.isBlank()) {
                                                    availableSpanishVoices.first()
                                                } else if (currentIdx >= 0 && currentIdx + 1 < availableSpanishVoices.size) {
                                                    availableSpanishVoices[currentIdx + 1]
                                                } else {
                                                    ""
                                                }
                                                jarvisVoiceEngine.cycleOrSelectInAppVoice(nextName)
                                                val label = nextName.ifBlank { "Auto · Castellano (es-ES)" }
                                                Toast.makeText(this@MainActivity, "Voz interna: $label", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onTestInAppVoice = jarvisVoiceEngine::testInAppVoice,
                                        onLockNow = {
                                            showSecuritySettingsDialog = false
                                            jarvisVoiceEngine.playCue(JarvisAudioCue.SYSTEM_LOCKED, interrupt = true)
                                            isAppLockedState = true
                                        },
                                        onDisablePin = {
                                            appSecurityManager.disablePinLock()
                                            showSecuritySettingsDialog = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        checkOAuthRedirectIntent(intent)
    }

    private fun checkOAuthRedirectIntent(intent: Intent?) {
        val openMod = intent?.getStringExtra("nexus_open_module")
        if (openMod == "CARDIO") {
            val prevCount = requestedModuleTick.value?.second ?: 0
            requestedModuleTick.value = MisCosasModule.CARDIO to (prevCount + 1)
        }
        val data = intent?.data ?: return
        val scheme = data.scheme.orEmpty()
        if (scheme == BuildConfig.APPLICATION_ID || scheme == "nexus") {
            viewModel.handleOAuthRedirect(data)
            oAuthNavigationTick.value += 1
        }
    }
}

private data class NavTabSpec(
    val tab: NightPlannerTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val badgeColor: Color = ElectricIndigo,
    val testTag: String
)

@Composable
fun NightPlannerAppRoot(
    state: NightPlannerUiState,
    viewModel: NightPlannerViewModel,
    onBackToHub: () -> Unit = {}
) {
    BackHandler {
        if (state.activeTab != NightPlannerTab.TASKS) {
            viewModel.selectTab(NightPlannerTab.TASKS)
        } else {
            onBackToHub()
        }
    }

    val navItems = listOf(
        NavTabSpec(
            tab = NightPlannerTab.TASKS,
            label = "Tareas",
            selectedIcon = Icons.Filled.TaskAlt,
            unselectedIcon = Icons.Outlined.TaskAlt,
            badgeCount = state.todayPendingCount,
            badgeColor = ElectricIndigo,
            testTag = "nav_tab_tasks"
        ),
        NavTabSpec(
            tab = NightPlannerTab.TIMELINE_CONFLICTS,
            label = "Agenda",
            selectedIcon = Icons.Filled.ViewTimeline,
            unselectedIcon = Icons.Outlined.ViewTimeline,
            badgeCount = state.totalOverlapCount,
            badgeColor = ConflictWarningRed,
            testTag = "nav_tab_timeline"
        ),
        NavTabSpec(
            tab = NightPlannerTab.GOOGLE_CALENDAR_GUIDE,
            label = "Calendar",
            selectedIcon = Icons.Filled.CalendarMonth,
            unselectedIcon = Icons.Outlined.CalendarMonth,
            badgeCount = 0,
            badgeColor = SyncSuccessGreen,
            testTag = "nav_tab_calendar"
        )
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(NightBgDeep)
    ) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = NightBgDeep,
            contentWindowInsets = WindowInsets(0.dp),
            topBar = {
                NightPlannerTopBar(
                    isCalendarConnected = state.oAuthSettings.isConnected,
                    onBackToHub = onBackToHub,
                    onNavigateToCalendar = { viewModel.selectTab(NightPlannerTab.GOOGLE_CALENDAR_GUIDE) }
                )
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = NightBgSurface,
                        tonalElevation = 8.dp
                    ) {
                        navItems.forEach { item ->
                            val isSelected = state.activeTab == item.tab
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(item.tab) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.badgeCount > 0) {
                                                Badge(
                                                    containerColor = item.badgeColor,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(item.badgeCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricIndigoBright,
                                    selectedTextColor = TextMoonlight,
                                    indicatorColor = ElectricIndigo.copy(alpha = 0.18f),
                                    unselectedIconColor = TextMutedSlate,
                                    unselectedTextColor = TextMutedSlate
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = NightBgSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        navItems.forEach { item ->
                            val isSelected = state.activeTab == item.tab
                            NavigationRailItem(
                                selected = isSelected,
                                onClick = { viewModel.selectTab(item.tab) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.badgeCount > 0) {
                                                Badge(
                                                    containerColor = item.badgeColor,
                                                    contentColor = Color.White
                                                ) {
                                                    Text(item.badgeCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 840.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AnimatedVisibility(
                        visible = !state.statusBannerMessage.isNullOrBlank(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        StatusNotificationBanner(
                            message = state.statusBannerMessage.orEmpty(),
                            isError = state.isStatusError,
                            onDismiss = { viewModel.clearStatusBanner() }
                        )
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        when (state.activeTab) {
                            NightPlannerTab.TASKS -> {
                                TasksWorkspaceScreen(
                                    state = state,
                                    onSelectDayFilter = viewModel::selectDayFilter,
                                    onSelectCategoryFilter = viewModel::setCategoryFilter,
                                    onAddTask = viewModel::addTaskForDate,
                                    onPrefillConsumed = viewModel::consumeComposerPrefill,
                                    onToggleComplete = viewModel::toggleTaskCompletion,
                                    onEditTask = viewModel::openEditTask,
                                    onDeleteTask = viewModel::deleteTask,
                                    onConfirmAndSyncActiveDate = viewModel::confirmAndSyncActiveDateTasks,
                                    onRefreshCalendarEvents = {
                                        viewModel.refreshGoogleCalendarEvents(silent = false)
                                    },
                                    onMigratePendingToTomorrow = viewModel::migratePendingTodayToTomorrow,
                                    onNavigateToOAuthSetup = {
                                        viewModel.selectTab(NightPlannerTab.GOOGLE_CALENDAR_GUIDE)
                                    }
                                )
                            }

                            NightPlannerTab.TIMELINE_CONFLICTS -> {
                                TimelineAndConflictsScreen(
                                    state = state,
                                    onSelectDayFilter = viewModel::selectDayFilter,
                                    onToggleIncludeUniClasses = viewModel::toggleIncludeUniInFreeSlots,
                                    onAssignTaskToFreeSlot = viewModel::assignTaskToTimeWindow,
                                    onRefreshCalendarEvents = {
                                        viewModel.refreshGoogleCalendarEvents(silent = false)
                                    }
                                )
                            }

                            NightPlannerTab.GOOGLE_CALENDAR_GUIDE -> {
                                GoogleCalendarSetupScreen(
                                    state = state,
                                    onGeneratePkceAuthUrl = viewModel::generatePkceAuthUrl,
                                    onSaveManualOAuthToken = viewModel::saveManualOAuthToken,
                                    onUpdateClientId = viewModel::updateOAuthClientId,
                                    onUpdateUnscheduledPolicy = viewModel::updateUnscheduledPolicy,
                                    onDisconnect = viewModel::disconnectGoogleCalendar
                                )
                            }
                        }
                    }
                }
            }
        }

        state.editingTask?.let { editing ->
            EditTaskBottomSheet(
                task = editing,
                onDismiss = viewModel::dismissEditTask,
                onSave = viewModel::saveEditedTask
            )
        }
    }
}

@Composable
private fun NightPlannerTopBar(
    isCalendarConnected: Boolean,
    onBackToHub: () -> Unit,
    onNavigateToCalendar: () -> Unit
) {
    NexusModuleTopBar(
        title = "Night Planner",
        subtitle = "Tareas · Agenda · Calendar",
        icon = NexusIcons.Planner,
        accentColor = ElectricIndigoBright,
        iconContainerColor = ElectricIndigoContainer,
        onBackToHub = onBackToHub,
        backTestTag = "planner_back_to_hub",
        actions = {
            Surface(
                onClick = onNavigateToCalendar,
                shape = RoundedCornerShape(50),
                color = if (isCalendarConnected) SyncSuccessGreen.copy(alpha = 0.12f) else NightCardSurface,
                border = BorderStroke(
                    1.dp,
                    if (isCalendarConnected) SyncSuccessGreen.copy(alpha = 0.35f) else MinimalHairline
                ),
                modifier = Modifier.testTag("top_calendar_status_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isCalendarConnected) SyncSuccessGreen else TextMutedSlate)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCalendarConnected) "Calendar Activo" else "Vincular Calendar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isCalendarConnected) SyncSuccessGreen else TextMutedSlate
                    )
                }
            }
        }
    )
}

@Composable
private fun StatusNotificationBanner(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val accent = if (isError) ConflictWarningRed else SyncSuccessGreen
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("status_notification_banner"),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = TextMoonlight
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Cerrar aviso",
                    tint = TextStarlight,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
