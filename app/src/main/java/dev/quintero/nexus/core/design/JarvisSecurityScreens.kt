package dev.quintero.nexus.core.design

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.quintero.nexus.core.crypto.NexusAppSecurityConfig
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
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
 * Full-screen Stark / J.A.R.V.I.S. 6-digit access gate placed outside the application.
 * Combines the Obsidian HUD palette with an animated Arc Reactor & AI voice-pulse core,
 * tactile 6-digit keypad (no fingerprint dependency), PBKDF2 lockout, and instant setup flow.
 */
@Composable
fun JarvisAccessGateScreen(
    mode: JarvisGateMode,
    allowSystemCredentialFallback: Boolean = true,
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
            statusMessage = "Credencial del dispositivo verificada · Acceso concedido"
            scope.launch {
                delay(240L)
                onUnlockSuccess()
            }
        } else {
            coreStatus = JarvisCoreStatus.DENIED
            statusMessage = "Verificación del dispositivo cancelada"
        }
    }

    val contextualGreeting = remember {
        val hour = runCatching { LocalTime.now().hour }.getOrDefault(12)
        when {
            hour in 6..13 -> "Buenos días. Núcleo en espera de autorización."
            hour in 14..20 -> "Buenas tardes. Sistemas listos para verificación."
            else -> "Protocolo nocturno activo. Identificación requerida."
        }
    }

    val headlineText = when {
        coreStatus == JarvisCoreStatus.GRANTED && mode == JarvisGateMode.UNLOCK ->
            "ACCESO CONCEDIDO"
        coreStatus == JarvisCoreStatus.GRANTED && mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN ->
            "CLAVE SELLADA"
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && setupStep == 1 ->
            "CREAR CLAVE DE 6 DÍGITOS"
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN ->
            "CONFIRMAR CLAVE DE 6 DÍGITOS"
        else ->
            "NEXUS PRIME · ACCESO"
    }

    val dialogueText = statusMessage ?: when {
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && setupStep == 1 ->
            "J.A.R.V.I.S.: Define un código de 6 dígitos para blindar toda la aplicación al abrir."
        mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN ->
            "J.A.R.V.I.S.: Introduce de nuevo los 6 dígitos para cifrar el hash en Android Keystore."
        else ->
            "J.A.R.V.I.S.: $contextualGreeting"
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
                    statusMessage = "Protocolo de 6 dígitos activado en Android Keystore"
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch {
                        delay(280L)
                        onPinConfigured(completedPin)
                    }
                } else {
                    coreStatus = JarvisCoreStatus.DENIED
                    statusMessage = "Los dígitos no coinciden. Vuelve a definir el código."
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
            return
        }
        coreStatus = JarvisCoreStatus.VERIFYING
        val ok = onVerifyPin(completedPin)
        if (ok) {
            failedAttempts = 0
            lockoutUntilMillis = 0L
            coreStatus = JarvisCoreStatus.GRANTED
            statusMessage = "Identidad confirmada · Cargando módulos E2EE..."
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                delay(240L)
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
                "5 intentos fallidos. Núcleo bloqueado 30 s por seguridad."
            } else {
                "Código incorrecto (${5 - nextFails} intentos restantes)."
            }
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

            // Subtle Arc Reactor radial atmosphere aligned with core
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = (size.minDimension * 0.58f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(coreAccent.copy(alpha = 0.085f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.24f),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(size.width * 0.5f, size.height * 0.24f)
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
                // Top J.A.R.V.I.S. telemetry bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ObsidianGlass,
                        border = BorderStroke(0.85.dp, coreAccent.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(coreAccent)
                            )
                            Text(
                                text = "J.A.R.V.I.S. // ACCESO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.9.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextStarlight
                            )
                        }
                    }

                    Text(
                        text = "AES-256 · PBKDF2",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp
                        ),
                        color = TextMutedSlate.copy(alpha = 0.85f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Animated J.A.R.V.I.S. Reactor Orb + AI Equalizer + Headlines
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    JarvisReactorOrb(
                        filledSegments = if (coreStatus == JarvisCoreStatus.GRANTED) 6 else pinBuffer.length,
                        accentColor = coreAccent,
                        isActivePulse = pinBuffer.isNotEmpty() || coreStatus != JarvisCoreStatus.STANDBY,
                        modifier = Modifier.size(126.dp)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = headlineText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = TextMoonlight,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = rememberArmorShape(9.dp),
                            color = NightCardSurface.copy(alpha = 0.88f),
                            border = BorderStroke(0.85.dp, coreAccent.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (remainingLockoutSecs > 0L) {
                                    "J.A.R.V.I.S.: Núcleo pausado. Reintenta en ${remainingLockoutSecs}s."
                                } else {
                                    dialogueText
                                },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    lineHeight = 17.sp
                                ),
                                color = when (coreStatus) {
                                    JarvisCoreStatus.DENIED -> StarkCrimson
                                    JarvisCoreStatus.GRANTED -> DoomEmerald
                                    else -> TextStarlight
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }

                    // 6-digit HUD hex/armor pin cells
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
                                    width = if (isCurrent) 1.2.dp else 0.9.dp,
                                    color = when {
                                        isFilled -> coreAccent
                                        isCurrent -> coreAccent.copy(alpha = 0.65f)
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

                // Ergonomic 3x4 Stark Obsidian Numeric Keypad
                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("CLR", "0", "DEL")
                )
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.width(276.dp)
                ) {
                    keypadRows.forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            row.forEach { key ->
                                val isAction = key == "DEL" || key == "CLR"
                                val enabled = remainingLockoutSecs == 0L && coreStatus != JarvisCoreStatus.GRANTED
                                Surface(
                                    onClick = {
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
                                    enabled = enabled,
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isAction) ObsidianGlass else NightCardSurface,
                                    border = BorderStroke(
                                        0.85.dp,
                                        if (isAction) MinimalHairline else NightGlassHighlight.copy(alpha = 0.85f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .testTag("jarvis_key_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when (key) {
                                            "DEL" -> Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.Backspace,
                                                contentDescription = "Borrar dígito",
                                                tint = TextStarlight,
                                                modifier = Modifier.size(19.dp)
                                            )
                                            "CLR" -> Text(
                                                text = if (mode == JarvisGateMode.SETUP_SIX_DIGIT_PIN && setupStep == 2) "Paso 1" else "Limpiar",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = TextMutedSlate
                                            )
                                            else -> Text(
                                                text = key,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = TextMoonlight
                                            )
                                        }
                                    }
                                }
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
                                    "J.A.R.V.I.S. · Nexus Prime",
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
 * Custom Stark Arc Reactor + J.A.R.V.I.S. AI equalizer waveform rendered cleanly on Canvas.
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

        // Outer rotating Stark segmented ring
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

        // 6 Energy Arc Segments (each lights up crisp as one digit of the 6-digit PIN is entered)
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

        // Inner counter-rotating subtle Arc hairline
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

        // Center Obsidian Disc + J.A.R.V.I.S. AI Equalizer Waveform Bars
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
    onDismiss: () -> Unit,
    onOpenPinSetup: () -> Unit,
    onSelectTimeoutSeconds: (Int) -> Unit,
    onToggleDeviceFallback: (Boolean) -> Unit,
    onToggleFlagSecureInVault: (Boolean) -> Unit,
    onToggleFlagSecureAppWide: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onDisablePin: () -> Unit
) {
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
                    text = "J.A.R.V.I.S. // Seguridad",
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
                        "PIN de 6 dígitos activo al abrir Nexus Prime (hash PBKDF2 en Android Keystore, sin usar lector de huellas)."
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
}
