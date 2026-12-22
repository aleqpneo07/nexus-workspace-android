package dev.quintero.nexus.core.design

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.quintero.nexus.R
import dev.quintero.nexus.core.audio.JarvisAudioCue
import dev.quintero.nexus.core.crypto.NexusAppSecurityConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

enum class JarvisGateMode {
    UNLOCK,
    SETUP_SIX_DIGIT_PIN
}

private enum class JarvisCoreStatus {
    STANDBY,
    VERIFYING,
    GRANTED,
    DENIED
}

/**
 * Cold-launch Iron Man / Stark Arc Reactor ignition choreography.
 * Starts with the dark OFF Nano Banana reactor (`arc_reactor_off`), executes an authentic
 * electrical flicker & expanding shockwave pulse as it ignites into `arc_reactor_on`,
 * reveals "INDUSTRIAS ALEJANDRO", and transitions smoothly into J.A.R.V.I.S. / Hub.
 */
@Composable
fun ArcReactorIgnitionScreen(
    onReactorIgnite: () -> Unit = {},
    onIgnitionComplete: () -> Unit
) {
    val entryAlpha = remember { Animatable(0f) }
    val reactorScale = remember { Animatable(0.92f) }
    val ignitionAlpha = remember { Animatable(0f) }
    val shockwaveProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val exitAlpha = remember { Animatable(1f) }
    var completed by remember { mutableStateOf(false) }

    fun finishOnce() {
        if (!completed) {
            completed = true
            onIgnitionComplete()
        }
    }

    val ringTransition = rememberInfiniteTransition(label = "ignition_hud_rot")
    val ringRotation by ringTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ign_ring_angle"
    )

    LaunchedEffect(Unit) {
        // Phase 1: OFF reactor materializes
        launch { entryAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
        reactorScale.animateTo(0.97f, tween(280, easing = FastOutSlowInEasing))

        // Phase 2: Power-up electrical flicker + shockwave pulse + welcome voice
        onReactorIgnite()
        launch { shockwaveProgress.animateTo(1f, tween(760, easing = FastOutSlowInEasing)) }
        ignitionAlpha.animateTo(0.55f, tween(80))
        ignitionAlpha.animateTo(0.22f, tween(70))
        ignitionAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))

        // Phase 3: Full stabilization + Industrias Alejandro wordmark
        launch { titleAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        reactorScale.animateTo(1.04f, tween(220, easing = FastOutSlowInEasing))
        reactorScale.animateTo(1f, tween(220, easing = FastOutSlowInEasing))

        delay(420L)

        // Phase 4: Clean crossfade exit into PIN Gate / Hub
        exitAlpha.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        finishOnce()
    }

    val tapInteraction = remember { MutableInteractionSource() }

    Surface(
        color = NightBgDeep,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = tapInteraction,
                indication = null,
                onClick = { finishOnce() }
            )
            .testTag("arc_reactor_ignition_screen")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(exitAlpha.value),
            contentAlignment = Alignment.Center
        ) {
            NexusHudBackdrop()

            // Volumetric Arc cyan bloom + expanding ignition shockwave ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.46f)
                val bloomRadius = (size.minDimension * 0.56f).coerceAtLeast(1f)
                val glowAlpha = (0.03f + ignitionAlpha.value * 0.24f) * entryAlpha.value
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ArcReactorCyan.copy(alpha = glowAlpha),
                            ArcReactorCyan.copy(alpha = glowAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = bloomRadius
                    ),
                    radius = bloomRadius,
                    center = center
                )

                val p = shockwaveProgress.value
                if (p > 0f && p < 1f) {
                    val shockRadius = size.minDimension * (0.18f + p * 0.44f)
                    val ringFade = (1f - p) * 0.65f
                    drawCircle(
                        color = ArcReactorCyan.copy(alpha = ringFade),
                        radius = shockRadius,
                        center = center,
                        style = Stroke(width = (3.dp.toPx() * (1f - p * 0.55f)).coerceAtLeast(0.8f))
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(276.dp)
                        .alpha(entryAlpha.value)
                ) {
                    // Subtle outer Stark orbital arcs illuminating as reactor powers up
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val arcAlpha = 0.08f + ignitionAlpha.value * 0.34f
                        val pad = 8.dp.toPx()
                        val arcSz = Size(size.width - pad * 2f, size.height - pad * 2f)
                        val center = Offset(size.width / 2f, size.height / 2f)
                        rotate(degrees = ringRotation, pivot = center) {
                            listOf(0f, 120f, 240f).forEach { start ->
                                drawArc(
                                    color = ArcReactorCyan.copy(alpha = arcAlpha),
                                    startAngle = start,
                                    sweepAngle = 74f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSz,
                                    style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }

                    // Pixel-aligned OFF base + flickered ON overlay
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(228.dp)
                            .scale(reactorScale.value)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.arc_reactor_off),
                            contentDescription = "Reactor Arc apagado",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Image(
                            painter = painterResource(id = R.drawable.arc_reactor_on),
                            contentDescription = "Reactor Arc encendido",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(ignitionAlpha.value)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.alpha(titleAlpha.value)
                ) {
                    Text(
                        text = "INDUSTRIAS ALEJANDRO",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.4.sp
                        ),
                        color = TextMoonlight,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(9.dp))
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color.Transparent,
                                        ArcReactorCyan,
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Stark / J.A.R.V.I.S. 6-digit access gate placed outside the application.
 * Displays the real triangular Arc Reactor core, "INDUSTRIAS ALEJANDRO" branding,
 * J.A.R.V.I.S. equalizer prompt ("Buenos días, jefe. ¿Qué hacemos hoy?"),
 * and futuristic holographic chamfered keys with PBKDF2 hardware protection.
 */
@Composable
fun JarvisAccessGateScreen(
    mode: JarvisGateMode,
    allowSystemCredentialFallback: Boolean = true,
    isVoiceEnabled: Boolean = true,
    isVoiceSpeaking: Boolean = false,
    onToggleVoiceMute: () -> Unit = {},
    onGateShown: () -> Unit = {},
    onKeyTick: () -> Unit = {},
    onAccessGrantedAudio: () -> Unit = {},
    onAccessDeniedAudio: () -> Unit = {},
    onPinSealedAudio: () -> Unit = {},
    onVerifyPin: (String) -> Boolean = { false },
    onPinConfigured: (String) -> Unit = {},
    onUnlockSuccess: () -> Unit = {},
    onCancelSetup: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val keyguardManager = remember(context) {
        context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    }
    val isDeviceSecure = keyguardManager?.isDeviceSecure == true

    var pinBuffer by remember(mode) { mutableStateOf("") }
    var setupStep by remember(mode) { mutableIntStateOf(1) }
    var firstSetupPin by remember(mode) { mutableStateOf("") }
    var coreStatus by remember(mode) { mutableStateOf(JarvisCoreStatus.STANDBY) }
    var statusMessage by remember(mode) { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutUntilMillis by remember { mutableStateOf(0L) }
    var remainingLockoutSecs by remember { mutableStateOf(0L) }

    if (mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && onCancelSetup != null) {
        BackHandler { onCancelSetup() }
    } else if (mode == JarvisGateMode.UNLOCK) {
        BackHandler(enabled = true) { /* Keep app locked */ }
    }

    LaunchedEffect(mode) {
        if (mode == JarvisGateMode.UNLOCK) {
            onGateShown()
        }
    }

    LaunchedEffect(lockoutUntilMillis) {
        while (lockoutUntilMillis > System.currentTimeMillis()) {
            remainingLockoutSecs = ((lockoutUntilMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(1L)
            delay(400L)
        }
        remainingLockoutSecs = 0L
        if (coreStatus == JarvisCoreStatus.DENIED) {
            coreStatus = JarvisCoreStatus.STANDBY
        }
    }

    val deviceAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            coreStatus = JarvisCoreStatus.GRANTED
            statusMessage = "Accediendo al sistema..."
            onAccessGrantedAudio()
            scope.launch {
                delay(460L)
                onUnlockSuccess()
            }
        } else {
            coreStatus = JarvisCoreStatus.DENIED
            statusMessage = "Acceso denegado. Verificación cancelada, jefe."
            onAccessDeniedAudio()
        }
    }

    val headlineText = when {
        coreStatus == JarvisCoreStatus.GRANTED && mode == JarvisGateMode.UNLOCK ->
            "ACCESO CONCEDIDO"
        coreStatus == JarvisCoreStatus.GRANTED && mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN ->
            "CLAVE SELLADA"
        else ->
            "INDUSTRIAS ALEJANDRO"
    }

    val subStepLabel: String? = when {
        coreStatus == JarvisCoreStatus.GRANTED -> null
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && setupStep == 1 ->
            "PASO 1/2 · CREAR CLAVE DE 6 DÍGITOS"
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN ->
            "PASO 2/2 · CONFIRMAR CLAVE DE 6 DÍGITOS"
        else -> null
    }

    val dialogueText = statusMessage ?: when {
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && setupStep == 1 ->
            "Define tu clave de 6 dígitos para sellar Industrias Alejandro."
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN ->
            "Repite los 6 dígitos para grabar la clave en el reactor."
        else ->
            "Buenos días, jefe. ¿Qué hacemos hoy?"
    }

    fun submitSixDigits(completedPin: String) {
        if (completedPin.length != 6) return
        if (mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN) {
            if (setupStep == 1) {
                firstSetupPin = completedPin
                setupStep = 2
                pinBuffer = ""
                statusMessage = null
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            } else {
                if (completedPin == firstSetupPin) {
                    coreStatus = JarvisCoreStatus.GRANTED
                    statusMessage = "Protocolo activado, jefe. Clave sellada."
                    onPinSealedAudio()
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch {
                        delay(420L)
                        onPinConfigured(completedPin)
                    }
                } else {
                    coreStatus = JarvisCoreStatus.DENIED
                    statusMessage = "Acceso denegado. Los dígitos no coinciden."
                    onAccessDeniedAudio()
                    firstSetupPin = ""
                    setupStep = 1
                    pinBuffer = ""
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
            return
        }

        // UNLOCK mode
        val now = System.currentTimeMillis()
        if (lockoutUntilMillis > now) {
            coreStatus = JarvisCoreStatus.DENIED
            pinBuffer = ""
            onAccessDeniedAudio()
            return
        }
        coreStatus = JarvisCoreStatus.VERIFYING
        val ok = onVerifyPin(completedPin)
        if (ok) {
            failedAttempts = 0
            lockoutUntilMillis = 0L
            coreStatus = JarvisCoreStatus.GRANTED
            statusMessage = "Accediendo al sistema..."
            onAccessGrantedAudio()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                delay(460L)
                onUnlockSuccess()
            }
        } else {
            val nextFails = failedAttempts + 1
            val lockUntil = if (nextFails >= 5) now + 30_000L else 0L
            failedAttempts = if (lockUntil > 0L) 0 else nextFails
            lockoutUntilMillis = lockUntil
            coreStatus = JarvisCoreStatus.DENIED
            pinBuffer = ""
            statusMessage = if (lockUntil > 0L) {
                "Acceso denegado. Pausa de seguridad de 30 s."
            } else {
                "Acceso denegado. Código incorrecto, jefe (${5 - nextFails} intentos restantes)."
            }
            onAccessDeniedAudio()
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    fun handleDigitTap(digit: String) {
        if (remainingLockoutSecs > 0L || coreStatus == JarvisCoreStatus.GRANTED) return
        if (coreStatus == JarvisCoreStatus.DENIED) {
            coreStatus = JarvisCoreStatus.STANDBY
            statusMessage = null
        }
        if (pinBuffer.length < 6) {
            val updated = pinBuffer + digit
            pinBuffer = updated
            if (updated.length == 6) {
                submitSixDigits(updated)
            }
        }
    }

    val coreAccent by animateColorAsState(
        targetValue = when (coreStatus) {
            JarvisCoreStatus.GRANTED -> DoomEmerald
            JarvisCoreStatus.DENIED -> StarkCrimson
            JarvisCoreStatus.VERIFYING -> StarkGold
            JarvisCoreStatus.STANDBY -> ArcReactorCyan
        },
        animationSpec = tween(250),
        label = "jarvis_core_accent"
    )

    Surface(
        color = NightBgDeep,
        modifier = Modifier
            .fillMaxSize()
            .testTag("jarvis_access_gate")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NexusHudBackdrop()

            // Subtle Arc Reactor radial atmosphere aligned with reactor hero
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = (size.minDimension * 0.60f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(coreAccent.copy(alpha = 0.095f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.22f),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(size.width * 0.5f, size.height * 0.22f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(6.dp))

                // Real Nano Banana Arc Reactor Core + INDUSTRIAS ALEJANDRO + J.A.R.V.I.S. Strip
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    JarvisReactorCoreHero(
                        filledSegments = if (coreStatus == JarvisCoreStatus.GRANTED) 6 else pinBuffer.length,
                        accentColor = coreAccent,
                        isDenied = coreStatus == JarvisCoreStatus.DENIED,
                        isGranted = coreStatus == JarvisCoreStatus.GRANTED,
                        modifier = Modifier.size(142.dp)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = headlineText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.2.sp
                            ),
                            color = TextMoonlight,
                            textAlign = TextAlign.Center
                        )

                        // Precision Stark metallic divider hairline
                        Box(
                            modifier = Modifier
                                .width(76.dp)
                                .height(1.5.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            coreAccent,
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        if (subStepLabel != null) {
                            Text(
                                text = subStepLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    letterSpacing = 1.0.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = coreAccent,
                                textAlign = TextAlign.Center
                            )
                        }

                        // J.A.R.V.I.S. AI Holographic Voice Prompt with Live 5-Bar Equalizer
                        Surface(
                            shape = rememberArmorShape(9.dp),
                            color = NightCardSurface.copy(alpha = 0.86f),
                            border = BorderStroke(0.85.dp, coreAccent.copy(alpha = 0.34f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                JarvisVoiceBarsIcon(
                                    accentColor = coreAccent,
                                    active = isVoiceSpeaking || pinBuffer.isNotEmpty() || coreStatus != JarvisCoreStatus.STANDBY,
                                    modifier = Modifier.size(width = 24.dp, height = 18.dp)
                                )
                                Text(
                                    text = if (remainingLockoutSecs > 0L) {
                                        "Núcleo en pausa de seguridad. Reintenta en ${remainingLockoutSecs}s."
                                    } else {
                                        dialogueText
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = FontWeight.Medium,
                                        lineHeight = 17.sp
                                    ),
                                    color = when (coreStatus) {
                                        JarvisCoreStatus.DENIED -> StarkCrimson
                                        JarvisCoreStatus.GRANTED -> DoomEmerald
                                        else -> TextMoonlight
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    onClick = onToggleVoiceMute,
                                    shape = CircleShape,
                                    color = ObsidianGlass,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isVoiceEnabled) coreAccent.copy(alpha = 0.45f) else MinimalHairline
                                    ),
                                    modifier = Modifier
                                        .size(28.dp)
                                        .testTag("jarvis_gate_mute_btn")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isVoiceEnabled) {
                                                Icons.AutoMirrored.Outlined.VolumeUp
                                            } else {
                                                Icons.AutoMirrored.Outlined.VolumeOff
                                            },
                                            contentDescription = if (isVoiceEnabled) "Silenciar J.A.R.V.I.S." else "Activar voz J.A.R.V.I.S.",
                                            tint = if (isVoiceEnabled) coreAccent else TextMutedSlate,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 6-digit chamfered holographic PIN slots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        val slotShape = rememberArmorShape(6.dp)
                        repeat(6) { idx ->
                            val isFilled = idx < pinBuffer.length || coreStatus == JarvisCoreStatus.GRANTED
                            val isCurrent = idx == pinBuffer.length && coreStatus != JarvisCoreStatus.GRANTED
                            Surface(
                                shape = slotShape,
                                color = if (isFilled) coreAccent.copy(alpha = 0.16f) else ObsidianGlass,
                                border = BorderStroke(
                                    width = if (isCurrent) 1.25.dp else 0.9.dp,
                                    color = when {
                                        isFilled -> coreAccent
                                        isCurrent -> coreAccent.copy(alpha = 0.72f)
                                        else -> MinimalHairline
                                    }
                                ),
                                modifier = Modifier.size(width = 38.dp, height = 42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isFilled) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(coreAccent)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .width(10.dp)
                                                .height(1.5.dp)
                                                .background(TextMutedSlate.copy(alpha = 0.45f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Futuristic J.A.R.V.I.S. AI Holographic 3x4 Keypad
                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.width(280.dp)
                ) {
                    keypadRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            row.forEach { key ->
                                val isAction = key == "DEL" || key == "CLR"
                                val enabled = remainingLockoutSecs == 0L && coreStatus != JarvisCoreStatus.GRANTED
                                val subCode = when (key) {
                                    "1" -> "01"
                                    "2" -> "02"
                                    "3" -> "03"
                                    "4" -> "04"
                                    "5" -> "05"
                                    "6" -> "06"
                                    "7" -> "07"
                                    "8" -> "08"
                                    "9" -> "09"
                                    "0" -> "00"
                                    else -> null
                                }
                                JarvisHolographicKey(
                                    keyLabel = key,
                                    telemetrySubCode = subCode,
                                    isAction = isAction,
                                    isSetupStepTwo = mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && setupStep == 2,
                                    enabled = enabled,
                                    accentColor = coreAccent,
                                    onClick = {
                                        onKeyTick()
                                        when (key) {
                                            "DEL" -> if (pinBuffer.isNotEmpty()) pinBuffer = pinBuffer.dropLast(1)
                                            "CLR" -> {
                                                pinBuffer = ""
                                                if (mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && setupStep == 2) {
                                                    setupStep = 1
                                                    firstSetupPin = ""
                                                    statusMessage = null
                                                }
                                            }
                                            else -> handleDigitTap(key)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .testTag("jarvis_key_$key")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Footer action: System fallback (PIN/Pattern without fingerprint) OR Cancel setup
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (mode == JarvisGateMode.UNLOCK && allowSystemCredentialFallback && isDeviceSecure) {
                        OutlinedButton(
                            onClick = {
                                @Suppress("DEPRECATION")
                                val confirmIntent = keyguardManager?.createConfirmDeviceCredentialIntent(
                                    "Industrias Alejandro",
                                    "Desbloquea con el PIN o patrón de tu móvil"
                                )
                                if (confirmIntent != null) {
                                    deviceAuthLauncher.launch(confirmIntent)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.85.dp, coreAccent.copy(alpha = 0.40f)),
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = coreAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Usar PIN o patrón del móvil",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = TextMoonlight
                            )
                        }
                    } else if (mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && onCancelSetup != null) {
                        TextButton(onClick = onCancelSetup) {
                            Text(
                                text = "Cancelar configuración",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMutedSlate
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hero Arc Reactor centerpiece inside the J.A.R.V.I.S. PIN screen:
 * Renders the Nano Banana triangular chest reactor framed by rotating HUD telemetry arcs
 * and 6 energy charge segments (`1..6`) that brighten as digits lock in.
 */
@Composable
private fun JarvisReactorCoreHero(
    filledSegments: Int,
    accentColor: Color,
    isDenied: Boolean,
    isGranted: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "jarvis_hero_orb")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_outer_rot"
    )
    val chargeAlpha by animateFloatAsState(
        targetValue = when {
            isGranted -> 1f
            isDenied -> 0.45f
            else -> 0.68f + (filledSegments.coerceIn(0, 6) / 6f) * 0.32f
        },
        animationSpec = tween(220),
        label = "reactor_charge_alpha"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = size.minDimension
            val center = Offset(size.width / 2f, size.height / 2f)

            // Rotating thin titanium HUD outer bracket ring
            val outerPad = 3.dp.toPx()
            val outerSize = Size(diameter - outerPad * 2f, diameter - outerPad * 2f)
            val outerTopLeft = Offset(center.x - outerSize.width / 2f, center.y - outerSize.height / 2f)
            rotate(degrees = outerAngle, pivot = center) {
                listOf(0f, 120f, 240f).forEach { start ->
                    drawArc(
                        color = TitaniumSilver.copy(alpha = 0.28f),
                        startAngle = start,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = outerTopLeft,
                        size = outerSize,
                        style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // 6 energy arcs charging as each of the 6 PIN digits is entered
            val segPad = 9.dp.toPx()
            val segSize = Size(diameter - segPad * 2f, diameter - segPad * 2f)
            val segTopLeft = Offset(center.x - segSize.width / 2f, center.y - segSize.height / 2f)
            for (idx in 0 until 6) {
                val active = idx < filledSegments
                val startDeg = -90f + idx * 60f + 5f
                drawArc(
                    color = if (active) accentColor else MinimalHairline.copy(alpha = 0.75f),
                    startAngle = startDeg,
                    sweepAngle = 50f,
                    useCenter = false,
                    topLeft = segTopLeft,
                    size = segSize,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // Physical Nano Banana triangular Arc Reactor (OFF base + energized ON layer)
        val tintOverlay = when {
            isGranted -> ColorFilter.tint(DoomEmerald.copy(alpha = 0.25f))
            isDenied -> ColorFilter.tint(StarkCrimson.copy(alpha = 0.35f))
            else -> null
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.arc_reactor_off),
                contentDescription = "Reactor Arc",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
            Image(
                painter = painterResource(id = R.drawable.arc_reactor_on),
                contentDescription = "Reactor Arc encendido",
                contentScale = ContentScale.Fit,
                colorFilter = tintOverlay,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(chargeAlpha)
            )
        }
    }
}

/**
 * Compact animated 5-bar AI voice equalizer indicator embedded inside J.A.R.V.I.S. prompt strip.
 */
@Composable
private fun JarvisVoiceBarsIcon(
    accentColor: Color,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "jarvis_voice_bars")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "voice_phase"
    )

    Canvas(modifier = modifier) {
        val barCount = 5
        val barWidth = 2.4.dp.toPx()
        val gap = (size.width - barCount * barWidth) / (barCount - 1)
        val maxH = size.height
        val ampScale = if (active) 1f else 0.72f

        for (i in 0 until barCount) {
            val weight = when (i) {
                0, 4 -> 0.55f
                1, 3 -> 0.80f
                else -> 1.0f
            }
            val osc = (sin(wavePhase + i * 0.95f) + 1f) / 2f
            val h = (3.dp.toPx() + maxH * weight * (0.30f + 0.70f * osc) * ampScale).coerceAtMost(maxH)
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = accentColor.copy(alpha = 0.92f),
                topLeft = Offset(x, (size.height - h) / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Futuristic J.A.R.V.I.S. holographic keypad tile: chamfered bevel corners, press-reactive scale
 * and radial cyan glow, micro HUD corner brackets, and telemetry index sub-label.
 */
@Composable
private fun JarvisHolographicKey(
    keyLabel: String,
    telemetrySubCode: String?,
    isAction: Boolean,
    isSetupStepTwo: Boolean,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = tween(90),
        label = "holo_key_scale"
    )
    val chamferShape = remember {
        CutCornerShape(
            topStart = 10.dp,
            topEnd = 3.dp,
            bottomEnd = 10.dp,
            bottomStart = 3.dp
        )
    }

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = chamferShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isPressed) 1.25.dp else 0.85.dp,
            color = when {
                isPressed && enabled -> accentColor
                isAction -> MinimalHairline
                else -> accentColor.copy(alpha = 0.24f)
            }
        ),
        modifier = modifier.scale(scale)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = if (isAction) {
                            listOf(ObsidianGlass, NightBgDeep)
                        } else {
                            listOf(Color(0xFF0E1420), Color(0xFF141D2E))
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Subtle HUD micro-brackets + press glow flare
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (isPressed && enabled) {
                    val r = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.26f), Color.Transparent),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                }

                if (!isAction) {
                    val bracketColor = accentColor.copy(alpha = if (isPressed) 0.78f else 0.32f)
                    val sw = 1.dp.toPx()
                    val arm = 5.5.dp.toPx()
                    val pad = 4.dp.toPx()
                    // Top-right micro L-bracket
                    drawLine(
                        color = bracketColor,
                        start = Offset(size.width - pad - arm, pad),
                        end = Offset(size.width - pad, pad),
                        strokeWidth = sw
                    )
                    drawLine(
                        color = bracketColor,
                        start = Offset(size.width - pad, pad),
                        end = Offset(size.width - pad, pad + arm),
                        strokeWidth = sw
                    )
                    // Bottom-left micro L-bracket
                    drawLine(
                        color = bracketColor,
                        start = Offset(pad, size.height - pad - arm),
                        end = Offset(pad, size.height - pad),
                        strokeWidth = sw
                    )
                    drawLine(
                        color = bracketColor,
                        start = Offset(pad, size.height - pad),
                        end = Offset(pad + arm, size.height - pad),
                        strokeWidth = sw
                    )
                }
            }

            when (keyLabel) {
                "DEL" -> Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Borrar dígito",
                    tint = TextStarlight,
                    modifier = Modifier.size(19.dp)
                )
                "CLR" -> Text(
                    text = if (isSetupStepTwo) "PASO 1" else "LIMPIAR",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.7.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextMutedSlate
                )
                else -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = keyLabel,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = SpaceGroteskFontFamily,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (isPressed) accentColor else TextMoonlight
                    )
                    if (telemetrySubCode != null) {
                        Text(
                            text = telemetrySubCode,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 7.5.sp,
                                lineHeight = 8.sp,
                                letterSpacing = 0.6.sp
                            ),
                            color = accentColor.copy(alpha = if (isPressed) 0.90f else 0.52f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Custom Stark Arc Reactor + J.A.R.V.I.S. AI equalizer waveform rendered cleanly on Canvas
 * (kept for compact Hub onboarding banner).
 */
@Composable
fun JarvisReactorOrb(
    filledSegments: Int,
    accentColor: Color,
    isActivePulse: Boolean,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "jarvis_orb")
    val outerAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rot"
    )
    val innerAngle by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rot"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val targetPower by animateFloatAsState(
        targetValue = (filledSegments.coerceIn(0, 6) / 6f),
        animationSpec = tween(220),
        label = "pin_charge"
    )

    Canvas(modifier = modifier) {
        val diameter = size.minDimension
        val center = Offset(size.width / 2f, size.height / 2f)

        val outerStroke = 1.6.dp.toPx()
        val outerPad = 4.dp.toPx()
        val outerSize = Size(diameter - outerPad * 2f, diameter - outerPad * 2f)
        val outerTopLeft = Offset(center.x - outerSize.width / 2f, center.y - outerSize.height / 2f)
        rotate(degrees = outerAngle, pivot = center) {
            listOf(0f, 120f, 240f).forEach { start ->
                drawArc(
                    color = TitaniumSilver.copy(alpha = 0.28f),
                    startAngle = start,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = outerTopLeft,
                    size = outerSize,
                    style = Stroke(width = outerStroke, cap = StrokeCap.Round)
                )
            }
        }

        val segStroke = 3.2.dp.toPx()
        val segPad = 12.dp.toPx()
        val segSize = Size(diameter - segPad * 2f, diameter - segPad * 2f)
        val segTopLeft = Offset(center.x - segSize.width / 2f, center.y - segSize.height / 2f)
        for (idx in 0 until 6) {
            val active = idx < filledSegments
            val startDeg = -90f + idx * 60f + 5f
            drawArc(
                color = if (active) accentColor else MinimalHairline,
                startAngle = startDeg,
                sweepAngle = 50f,
                useCenter = false,
                topLeft = segTopLeft,
                size = segSize,
                style = Stroke(width = segStroke, cap = StrokeCap.Round)
            )
        }

        val innerPad = 21.dp.toPx()
        val innerSize = Size(diameter - innerPad * 2f, diameter - innerPad * 2f)
        val innerTopLeft = Offset(center.x - innerSize.width / 2f, center.y - innerSize.height / 2f)
        rotate(degrees = innerAngle, pivot = center) {
            listOf(0f, 180f).forEach { start ->
                drawArc(
                    color = accentColor.copy(alpha = 0.35f + targetPower * 0.45f),
                    startAngle = start,
                    sweepAngle = 115f,
                    useCenter = false,
                    topLeft = innerTopLeft,
                    size = innerSize,
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        val coreRadius = (diameter * 0.24f)
        drawCircle(
            color = ObsidianGlass,
            radius = coreRadius,
            center = center
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.40f + targetPower * 0.45f),
            radius = coreRadius,
            center = center,
            style = Stroke(width = 1.dp.toPx())
        )

        val barCount = 5
        val barWidth = 2.6.dp.toPx()
        val barGap = 3.6.dp.toPx()
        val totalBarsW = barCount * barWidth + (barCount - 1) * barGap
        val startX = center.x - totalBarsW / 2f
        val baseAmp = if (isActivePulse) 1.0f else 0.58f
        val maxBarH = coreRadius * 1.15f

        for (i in 0 until barCount) {
            val weight = when (i) {
                0, 4 -> 0.52f
                1, 3 -> 0.78f
                else -> 1.0f
            }
            val osc = (sin(wavePhase + i * 0.9f) + 1f) / 2f
            val h = (4.dp.toPx() + maxBarH * weight * (0.35f + 0.65f * osc) * baseAmp)
                .coerceAtMost(maxBarH)
            val x = startX + i * (barWidth + barGap)
            drawRoundRect(
                color = accentColor.copy(alpha = 0.92f),
                topLeft = Offset(x, center.y - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Unified App Security Dialog accessible from both Hub ("J.A.R.V.I.S." pill) and Bóveda rápida (🔒).
 */
@Composable
fun JarvisSecuritySettingsDialog(
    config: NexusAppSecurityConfig,
    customAudioOverrides: Set<JarvisAudioCue> = emptySet(),
    onDismiss: () -> Unit,
    onOpenPinSetup: () -> Unit,
    onSelectTimeoutSeconds: (Int) -> Unit,
    onToggleDeviceFallback: (Boolean) -> Unit,
    onToggleFlagSecureInVault: (Boolean) -> Unit,
    onToggleFlagSecureAppWide: (Boolean) -> Unit,
    onToggleVoiceEnabled: (Boolean) -> Unit = {},
    onToggleHudSfxEnabled: (Boolean) -> Unit = {},
    onToggleRespectSilentMode: (Boolean) -> Unit = {},
    onTestVoice: () -> Unit = {},
    onPreviewCue: (JarvisAudioCue) -> Unit = {},
    onImportCustomCue: (JarvisAudioCue) -> Unit = {},
    onClearCustomCue: (JarvisAudioCue) -> Unit = {},
    activeInAppVoiceLabel: String = "Auto · Castellano (es-ES)",
    availableSpanishVoices: List<String> = emptyList(),
    onCycleInAppVoice: () -> Unit = {},
    onTestInAppVoice: () -> Unit = {},
    onLockNow: () -> Unit,
    onDisablePin: () -> Unit
) {
    var showCustomAudioDialog by remember { mutableStateOf(false) }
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
                    tint = if (config.isPinEnabled) DoomEmerald else ArcReactorCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Industrias Alejandro · Seguridad",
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
                    text = if (config.isPinEnabled) {
                        "PIN de 6 dígitos activo al abrir la app (hash PBKDF2 en Android Keystore, sin usar lector de huellas)."
                    } else {
                        "Activa un PIN J.A.R.V.I.S. de 6 dígitos en la entrada de la app para proteger todos tus módulos sin depender de la huella."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )

                Button(
                    onClick = onOpenPinSetup,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcReactorCyan,
                        contentColor = Color(0xFF04141F)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (config.isPinEnabled) "Cambiar PIN de 6 dígitos" else "Establecer PIN de 6 dígitos",
                        fontWeight = FontWeight.Bold
                    )
                }

                if (config.isPinEnabled) {
                    Text(
                        text = "Rebloqueo automático tras salir de la app:",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = TextStarlight
                    )
                    val options = listOf(
                        -1 to "Al abrir",
                        0 to "Inmediato",
                        30 to "30 seg",
                        120 to "2 min"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        options.forEach { (sec, label) ->
                            FilterChip(
                                selected = config.relockTimeoutSeconds == sec,
                                onClick = { onSelectTimeoutSeconds(sec) },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArcReactorCyan.copy(alpha = 0.22f),
                                    selectedLabelColor = ArcReactorCyan
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Respaldo PIN/patrón del móvil",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextMoonlight
                            )
                            Text(
                                text = "Botón alternativo en pantalla J.A.R.V.I.S.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedSlate
                            )
                        }
                        Switch(
                            checked = config.allowSystemCredentialFallback,
                            onCheckedChange = onToggleDeviceFallback,
                            colors = SwitchDefaults.colors(checkedThumbColor = ArcReactorCyan)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anti-capturas en Bóveda",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = "FLAG_SECURE y multitarea oculta en Bóveda",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }
                    Switch(
                        checked = config.flagSecureInVault,
                        onCheckedChange = onToggleFlagSecureInVault,
                        colors = SwitchDefaults.colors(checkedThumbColor = DoomEmerald)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anti-capturas en toda la app",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = "Bloquea capturas también en Hub y módulos",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }
                    Switch(
                        checked = config.flagSecureAppWide,
                        onCheckedChange = onToggleFlagSecureAppWide,
                        colors = SwitchDefaults.colors(checkedThumbColor = StarkGold)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MinimalHairline)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = null,
                        tint = ArcReactorCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Voz y Audio J.A.R.V.I.S.",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp
                        ),
                        color = ArcReactorCyan
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Voz de J.A.R.V.I.S.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = "Saludo al abrir, acceso concedido y denegado",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }
                    Switch(
                        checked = config.jarvisVoiceEnabled,
                        onCheckedChange = onToggleVoiceEnabled,
                        colors = SwitchDefaults.colors(checkedThumbColor = ArcReactorCyan)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Efectos táctiles HUD",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = "Clic holográfico al pulsar teclas del PIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }
                    Switch(
                        checked = config.jarvisHudSfxEnabled,
                        onCheckedChange = onToggleHudSfxEnabled,
                        colors = SwitchDefaults.colors(checkedThumbColor = DoomEmerald)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Respetar silencio / vibración",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = "No reproduce voz si el móvil está en silencio",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }
                    Switch(
                        checked = config.jarvisRespectSilentMode,
                        onCheckedChange = onToggleRespectSilentMode,
                        colors = SwitchDefaults.colors(checkedThumbColor = StarkGold)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestVoice,
                        border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.50f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Probar voz", color = ArcReactorCyan, fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = { showCustomAudioDialog = true },
                        border = BorderStroke(0.85.dp, MinimalHairline),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (customAudioOverrides.isNotEmpty()) "Propios (${customAudioOverrides.size})" else "Audios propios",
                            color = TextMoonlight,
                            fontSize = 11.5.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianGlass,
                    border = BorderStroke(0.85.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Voz interna en la app (Briefing y Cardio)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = activeInAppVoiceLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = ArcReactorCyan
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onTestInAppVoice,
                                border = BorderStroke(0.85.dp, DoomEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Probar interna", color = DoomEmerald, fontSize = 11.sp)
                            }
                            if (availableSpanishVoices.size > 1) {
                                OutlinedButton(
                                    onClick = onCycleInAppVoice,
                                    border = BorderStroke(0.85.dp, MinimalHairline),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Cambiar voz", color = TextMoonlight, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                if (config.isPinEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onLockNow,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Bloquear ahora", color = StarkGold)
                        }
                        TextButton(
                            onClick = onDisablePin,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Quitar PIN", color = ConflictWarningRed)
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

    if (showCustomAudioDialog) {
        JarvisCustomAudioDialog(
            customAudioOverrides = customAudioOverrides,
            onDismiss = { showCustomAudioDialog = false },
            onPreviewCue = onPreviewCue,
            onImportCustomCue = onImportCustomCue,
            onClearCustomCue = onClearCustomCue
        )
    }
}

@Composable
private fun JarvisCustomAudioDialog(
    customAudioOverrides: Set<JarvisAudioCue>,
    onDismiss: () -> Unit,
    onPreviewCue: (JarvisAudioCue) -> Unit,
    onImportCustomCue: (JarvisAudioCue) -> Unit,
    onClearCustomCue: (JarvisAudioCue) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Audios propios J.A.R.V.I.S.",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Incluye clips neuronales integrados en la app. Si prefieres usar tu propio .mp3, .wav u .ogg en cualquier evento, puedes importarlo aquí.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                JarvisAudioCue.entries.forEach { cue ->
                    val isCustom = cue in customAudioOverrides
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ObsidianGlass,
                        border = BorderStroke(
                            0.85.dp,
                            if (isCustom) DoomEmerald.copy(alpha = 0.45f) else MinimalHairline
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = cue.labelEs,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextMoonlight,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (isCustom) "PROPIO" else "SERIE",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isCustom) DoomEmerald else ArcReactorCyan
                                )
                            }
                            Text(
                                text = "\"${cue.spokenText}\"",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMutedSlate
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                TextButton(onClick = { onPreviewCue(cue) }) {
                                    Text("Oír", color = ArcReactorCyan, fontSize = 11.sp)
                                }
                                TextButton(onClick = { onImportCustomCue(cue) }) {
                                    Text("Importar", color = StarkGold, fontSize = 11.sp)
                                }
                                if (isCustom) {
                                    TextButton(onClick = { onClearCustomCue(cue) }) {
                                        Text("Restablecer", color = ConflictWarningRed, fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Listo", color = TextStarlight)
            }
        }
    )
}
