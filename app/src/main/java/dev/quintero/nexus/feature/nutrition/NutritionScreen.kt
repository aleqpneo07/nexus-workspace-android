package dev.quintero.nexus.feature.nutrition

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FreeBreakfast
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Restaurant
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import dev.quintero.nexus.core.design.ArcReactorCyan
import dev.quintero.nexus.core.design.DoomEmerald
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.NexusHudBackdrop
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardElevated
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.ObsidianGlass
import dev.quintero.nexus.core.design.StarkCrimson
import dev.quintero.nexus.core.design.StarkGold
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.TitaniumSilver
import dev.quintero.nexus.core.util.BackupShareHelper
import dev.quintero.nexus.core.util.DateTimeHelper
import java.util.EnumMap
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.roundToInt

private data class SampleBarcodePreset(val label: String, val ean: String)

private val sampleSpanishBarcodes = listOf(
    SampleBarcodePreset("Tortitas Eliges", "8480012029107"),
    SampleBarcodePreset("Almendras 0% Sal", "8480012015421"),
    SampleBarcodePreset("Yogur +Proteínas", "8480000105042"),
    SampleBarcodePreset("Copos de Avena", "4008713700626"),
    SampleBarcodePreset("Pavo 92%", "8480000591029"),
    SampleBarcodePreset("Atún al Natural", "8480000160126"),
    SampleBarcodePreset("Gazpacho Alvalle", "8410179100050"),
    SampleBarcodePreset("Crema Cacahuete", "8480000174826")
)

@Composable
fun NutritionModuleScreen(
    viewModel: NutritionViewModel,
    onBackToHub: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.refreshTodayDateIfNeeded()
    }

    var showWeightDialog by remember { mutableStateOf(false) }

    BackHandler {
        when {
            state.editingMealLog != null -> viewModel.dismissEditMealDialog()
            state.manualEntryMealType != null -> viewModel.dismissManualEntryDialog()
            state.isApiKeyDialogOpen -> viewModel.dismissApiKeyDialog()
            state.isBackupDialogOpen -> viewModel.dismissBackupDialog()
            showWeightDialog -> showWeightDialog = false
            state.activeTab != NutritionTab.TODAY -> viewModel.selectTab(NutritionTab.TODAY)
            else -> onBackToHub()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val json = viewModel.buildExportJson()
            BackupShareHelper.writeJsonToUri(context, uri, json)
                .onSuccess {
                    viewModel.dismissBackupDialog()
                    viewModel.showToast("Backup nutricional exportado")
                }
                .onFailure {
                    viewModel.showToast("No se pudo exportar el backup", positive = false)
                }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            BackupShareHelper.readTextFromUri(context, uri)
                .onSuccess { viewModel.importBackupJson(it) }
                .onFailure { viewModel.showToast("Error al leer el archivo JSON", positive = false) }
        }
    }

    Scaffold(
        containerColor = NightBgDeep,
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            NutritionTopBar(
                activeTab = state.activeTab,
                hasGeminiKey = state.geminiApiKey.isNotBlank(),
                onBackToHub = onBackToHub,
                onSelectTab = { viewModel.selectTab(it) },
                onOpenApiKeyDialog = viewModel::openApiKeyDialog,
                onOpenBackupDialog = viewModel::openBackupDialog
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NexusHudBackdrop()

            when (state.activeTab) {
                NutritionTab.TODAY -> {
                    NutritionDailyDashboardContent(
                        state = state,
                        onPreviousDay = { viewModel.shiftSelectedDate(-1) },
                        onNextDay = { viewModel.shiftSelectedDate(1) },
                        onTodayClick = viewModel::selectToday,
                        onOpenScanner = { meal -> viewModel.selectTab(NutritionTab.SCANNER, meal) },
                        onOpenAiPhoto = { meal -> viewModel.selectTab(NutritionTab.AI_PHOTO, meal) },
                        onOpenManualAdd = { meal -> viewModel.openManualEntryDialog(meal) },
                        onEditMealLog = viewModel::openEditMealDialog,
                        onQuickRepeatFood = { entry ->
                            viewModel.duplicateMealLogToSelectedDate(entry, returnToTodayTab = false)
                        },
                        onRepeatPreviousDay = viewModel::repeatPreviousDayMeals,
                        onAddWaterMl = viewModel::addWaterMl,
                        onEditWeightClick = { showWeightDialog = true }
                    )
                }

                NutritionTab.AI_PHOTO -> {
                    NutritionPlateAiContent(
                        plateAiState = state.plateAiState,
                        recentAiPlates = state.recentAiPlates,
                        defaultMealType = state.defaultTargetMealType,
                        hasGeminiKey = state.geminiApiKey.isNotBlank(),
                        onOpenApiKeyDialog = viewModel::openApiKeyDialog,
                        onAnalyzePhoto = viewModel::analyzePlatePhoto,
                        onResetAiState = viewModel::resetPlateAiState,
                        onQuickRepeatAiPlate = { entry ->
                            viewModel.duplicateMealLogToSelectedDate(entry, returnToTodayTab = true)
                        },
                        onLogAnalyzedPlate = { mealType, dishName, grams, kcal, pro, carb, fat, ingredients ->
                            viewModel.logFoodItem(
                                mealType = mealType,
                                foodName = dishName,
                                brandOrSource = "Gemini IA · Foto",
                                servingGrams = grams,
                                calories = kcal,
                                proteinG = pro,
                                carbsG = carb,
                                fatG = fat,
                                ingredientsSummary = ingredients,
                                returnToTodayTab = true
                            )
                        }
                    )
                }

                NutritionTab.SCANNER -> {
                    NutritionBarcodeScannerContent(
                        scannerState = state.scannerState,
                        recentScannedFoods = state.recentScannedFoods,
                        defaultMealType = state.defaultTargetMealType,
                        onLookupBarcode = viewModel::lookupBarcode,
                        onSmartSearch = viewModel::searchOrLookupSmart,
                        onSelectProduct = viewModel::selectProductFromSearch,
                        onResetScanner = viewModel::resetScannerState,
                        onShowError = { msg -> viewModel.showToast(msg, positive = false) },
                        onLogProduct = { mealType, product, grams, kcal, pro, carb, fat ->
                            viewModel.logFoodItem(
                                mealType = mealType,
                                foodName = product.name,
                                brandOrSource = "${product.brand} · EAN",
                                servingGrams = grams,
                                calories = kcal,
                                proteinG = pro,
                                carbsG = carb,
                                fatG = fat,
                                barcode = product.barcode,
                                nutriScore = product.nutriScore.orEmpty(),
                                returnToTodayTab = true
                            )
                        }
                    )
                }

                NutritionTab.GOALS -> {
                    NutritionGoalsAndHistoryContent(
                        profile = state.profile,
                        recentMetrics = state.recentMetrics,
                        onSaveGoals = viewModel::recalculateAndSaveProfile
                    )
                }
            }

            AnimatedVisibility(
                visible = state.toastMessage != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NightCardElevated,
                    border = BorderStroke(
                        0.85.dp,
                        if (state.toastPositive) DoomEmerald.copy(alpha = 0.55f)
                        else StarkCrimson.copy(alpha = 0.55f)
                    )
                ) {
                    Text(
                        text = state.toastMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (state.toastPositive) DoomEmerald else StarkCrimson,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }

    if (state.manualEntryMealType != null) {
        ManualFoodEntryDialog(
            initialMealType = state.manualEntryMealType!!,
            onDismiss = viewModel::dismissManualEntryDialog,
            onConfirm = { meal, name, grams, kcal, pro, carb, fat ->
                viewModel.logFoodItem(
                    mealType = meal,
                    foodName = name,
                    brandOrSource = "Manual",
                    servingGrams = grams,
                    calories = kcal,
                    proteinG = pro,
                    carbsG = carb,
                    fatG = fat,
                    returnToTodayTab = true
                )
            }
        )
    }

    if (state.editingMealLog != null) {
        EditMealLogDialog(
            entry = state.editingMealLog!!,
            onDismiss = viewModel::dismissEditMealDialog,
            onSave = viewModel::updateMealLog,
            onDuplicate = { targetMeal ->
                viewModel.duplicateMealLogToSelectedDate(
                    source = state.editingMealLog!!,
                    targetMealType = targetMeal,
                    returnToTodayTab = false
                )
            },
            onDelete = { viewModel.deleteMealLog(state.editingMealLog!!.id) }
        )
    }

    if (showWeightDialog) {
        WeightUpdateDialog(
            currentWeight = state.selectedDateMetric.loggedWeightKg ?: state.profile.weightKg,
            onDismiss = { showWeightDialog = false },
            onConfirm = { newWeight ->
                viewModel.updateLoggedWeight(newWeight)
                showWeightDialog = false
            }
        )
    }

    if (state.isApiKeyDialogOpen) {
        GeminiApiKeyDialog(
            currentKey = state.geminiApiKey,
            isTesting = state.isTestingApiKey,
            testMessage = state.apiKeyTestMessage,
            testSuccess = state.apiKeyTestSuccess,
            onTestKey = viewModel::testGeminiApiKey,
            onDismiss = viewModel::dismissApiKeyDialog,
            onSave = viewModel::saveGeminiApiKey
        )
    }

    if (state.isBackupDialogOpen) {
        NutritionBackupDialog(
            mealCount = state.allMealLogs.size,
            onDismiss = viewModel::dismissBackupDialog,
            onExportClick = {
                exportLauncher.launch("nexus_nutricion_${DateTimeHelper.todayIso()}.json")
            },
            onImportClick = {
                importLauncher.launch(arrayOf("application/json", "text/*"))
            }
        )
    }
}

@Composable
private fun NutritionTopBar(
    activeTab: NutritionTab,
    hasGeminiKey: Boolean,
    onBackToHub: () -> Unit,
    onSelectTab: (NutritionTab) -> Unit,
    onOpenApiKeyDialog: () -> Unit,
    onOpenBackupDialog: () -> Unit
) {
    NexusModuleTopBar(
        title = "Nutrición",
        subtitle = "Macros · Visión IA · Escáner",
        icon = NexusIcons.Nutrition,
        accentColor = ArcReactorCyan,
        iconContainerColor = ObsidianGlass,
        onBackToHub = onBackToHub,
        backTestTag = "nutrition_back_to_hub",
        actions = {
            Surface(
                onClick = onOpenApiKeyDialog,
                shape = CircleShape,
                color = ObsidianGlass,
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier
                    .size(34.dp)
                    .testTag("nutrition_api_key_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = "Configurar Gemini API Key",
                        tint = if (hasGeminiKey) TextMoonlight else StarkGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 5.dp, end = 5.dp)
                            .size(6.5.dp)
                            .clip(CircleShape)
                            .background(if (hasGeminiKey) DoomEmerald else StarkGold)
                    )
                }
            }

            Surface(
                onClick = onOpenBackupDialog,
                shape = CircleShape,
                color = ObsidianGlass,
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier
                    .size(34.dp)
                    .testTag("nutrition_backup_btn")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Backup,
                        contentDescription = "Backup JSON",
                        tint = TextStarlight,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        },
        bottomBar = {
            Surface(
                color = ObsidianGlass,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    NutritionTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) NightCardElevated else Color.Transparent,
                            border = if (selected) {
                                BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.36f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nutrition_tab_${tab.name.lowercase(Locale.ROOT)}")
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.labelEs,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (selected) ArcReactorCyan else TextMutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
private fun NutritionDailyDashboardContent(
    state: NutritionUiState,
    onPreviousDay: () -> Unit,
    onNextDay: () -> Unit,
    onTodayClick: () -> Unit,
    onOpenScanner: (MealType) -> Unit,
    onOpenAiPhoto: (MealType) -> Unit,
    onOpenManualAdd: (MealType) -> Unit,
    onEditMealLog: (NutritionMealLogEntity) -> Unit,
    onQuickRepeatFood: (NutritionMealLogEntity) -> Unit,
    onRepeatPreviousDay: () -> Unit,
    onAddWaterMl: (Int) -> Unit,
    onEditWeightClick: () -> Unit
) {
    val totalCalories = state.selectedConsumedKcal
    val totalProtein = state.selectedConsumedProteinG
    val totalCarbs = state.selectedConsumedCarbsG
    val totalFat = state.selectedConsumedFatG
    val goalCalories = state.profile.dailyCalorieGoal.coerceAtLeast(1000)
    val remainingCalories = goalCalories - totalCalories
    val isToday = state.selectedDateIso == state.todayIso
    val dateHumanLabel = if (isToday) {
        "Hoy · ${DateTimeHelper.formatShortDayMonthEs(state.selectedDateIso)}"
    } else {
        DateTimeHelper.formatFullDayShortEs(state.selectedDateIso)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Compact 1-line Date & Balance Pill
        item {
            Surface(
                color = ObsidianGlass,
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            onClick = onPreviousDay,
                            shape = RoundedCornerShape(8.dp),
                            color = NightCardSurface,
                            border = BorderStroke(0.85.dp, MinimalHairline),
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("nutrition_prev_day")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Día anterior",
                                    tint = TextStarlight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = dateHumanLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onTodayClick)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        )

                        Surface(
                            onClick = onNextDay,
                            shape = RoundedCornerShape(8.dp),
                            color = NightCardSurface,
                            border = BorderStroke(0.85.dp, MinimalHairline),
                            modifier = Modifier
                                .size(28.dp)
                                .testTag("nutrition_next_day")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Día siguiente",
                                    tint = TextStarlight,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    val balanceColor = when {
                        remainingCalories >= 0 -> DoomEmerald
                        abs(remainingCalories) <= 250 -> StarkGold
                        else -> StarkCrimson
                    }
                    val balanceText = if (remainingCalories >= 0) {
                        "$remainingCalories kcal libres"
                    } else {
                        "+${abs(remainingCalories)} kcal"
                    }
                    Surface(
                        color = balanceColor.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.85.dp, balanceColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = balanceText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = balanceColor,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Obsidian Calorie Ring & Macro Telemetry Hero Card
        item {
            val activeGoalType = NutritionGoalType.fromName(state.profile.goalType)
            val activeActivity = NutritionActivityLevel.fromName(state.profile.activityLevel)
            val maintenanceTdee = NutritionDomainHelper.estimateMaintenanceTdee(
                weightKg = state.profile.weightKg,
                heightCm = state.profile.heightCm,
                ageYears = state.profile.ageYears,
                activity = activeActivity
            )
            CalorieAndMacrosCard(
                consumedCalories = totalCalories,
                goalCalories = goalCalories,
                goalBadgeText = activeGoalType.shortBadgeEs,
                maintenanceTdee = maintenanceTdee,
                proteinG = totalProtein,
                proteinGoalG = state.profile.proteinGoalG,
                carbsG = totalCarbs,
                carbsGoalG = state.profile.carbsGoalG,
                fatG = totalFat,
                fatGoalG = state.profile.fatGoalG
            )
        }

        // Minimalist Quick-Action Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickAddHudPill(
                    label = "Foto IA",
                    icon = Icons.Default.CameraAlt,
                    accentColor = ArcReactorCyan,
                    testTag = "nutrition_quick_ai_btn",
                    onClick = { onOpenAiPhoto(MealType.LUNCH) },
                    modifier = Modifier.weight(1f)
                )
                QuickAddHudPill(
                    label = "Escáner",
                    icon = Icons.Default.QrCodeScanner,
                    accentColor = DoomEmerald,
                    testTag = "nutrition_quick_scan_btn",
                    onClick = { onOpenScanner(MealType.LUNCH) },
                    modifier = Modifier.weight(1f)
                )
                QuickAddHudPill(
                    label = "Manual",
                    icon = Icons.Default.Add,
                    accentColor = TitaniumSilver,
                    testTag = "nutrition_quick_manual_btn",
                    onClick = { onOpenManualAdd(MealType.LUNCH) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Compact Hydration & Weight Dual Tile
        item {
            HydrationAndWeightRow(
                waterMl = state.selectedDateMetric.waterMl,
                waterGoalMl = state.profile.waterGoalMl,
                loggedWeightKg = state.selectedDateMetric.loggedWeightKg ?: state.profile.weightKg,
                previousWeightKg = state.previousLoggedWeightKg,
                targetWeightKg = state.profile.targetWeightKg,
                onAddWaterMl = onAddWaterMl,
                onEditWeightClick = onEditWeightClick
            )
        }

        // QoL Strip: Recientes · 1 toque & Repetir ayer
        if (state.recentUniqueFoods.isNotEmpty() || state.previousDayMeals.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECIENTES · 1 TOQUE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            ),
                            color = TextMutedSlate
                        )
                        Text(
                            text = "Historial",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = TextMutedSlate
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (state.previousDayMeals.isNotEmpty()) {
                            val prevTotalKcal = state.previousDayMeals.sumOf { it.calories }
                            Surface(
                                onClick = onRepeatPreviousDay,
                                shape = RoundedCornerShape(50),
                                color = ObsidianGlass,
                                border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "Repetir ayer",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextMoonlight
                                    )
                                    Text(
                                        text = "+$prevTotalKcal",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = ArcReactorCyan
                                    )
                                }
                            }
                        }

                        state.recentUniqueFoods.forEach { recent ->
                            val shortName = if (recent.foodName.length > 22) {
                                recent.foodName.take(21) + "…"
                            } else {
                                recent.foodName
                            }
                            Surface(
                                onClick = { onQuickRepeatFood(recent) },
                                shape = RoundedCornerShape(50),
                                color = ObsidianGlass,
                                border = BorderStroke(0.85.dp, MinimalHairline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "$shortName ${recent.servingGrams}g",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextStarlight,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "+${recent.calories}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.SemiBold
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

        // Minimalist Meal Cards (Desayuno, Almuerzo, Cena, Snacks)
        items(MealType.entries.size) { idx ->
            val mealType = MealType.entries[idx]
            val logsForMeal = state.selectedDateMeals.filter {
                it.mealType.equals(mealType.name, ignoreCase = true)
            }
            MealSectionCard(
                mealType = mealType,
                logs = logsForMeal,
                onManualAddForMeal = { onOpenManualAdd(mealType) },
                onEditLog = onEditMealLog
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun QuickAddHudPill(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = ObsidianGlass,
        border = BorderStroke(0.85.dp, MinimalHairline),
        modifier = modifier
            .height(44.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = TextMoonlight,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CalorieAndMacrosCard(
    consumedCalories: Int,
    goalCalories: Int,
    goalBadgeText: String,
    maintenanceTdee: Int,
    proteinG: Int,
    proteinGoalG: Int,
    carbsG: Int,
    carbsGoalG: Int,
    fatG: Int,
    fatGoalG: Int
) {
    val progressTarget = (consumedCalories.toFloat() / goalCalories.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = spring(),
        label = "nexusCalorieRing"
    )
    val pctText = "${((consumedCalories * 100f) / goalCalories.coerceAtLeast(1)).roundToInt()}%"
    val overLimit = consumedCalories - goalCalories > 250

    Surface(
        color = NightCardSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.85.dp, MinimalHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(112.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    ) {
                        val strokeWidth = 9.dp.toPx()
                        drawArc(
                            color = NightCardElevated,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        val sweepBrush = if (overLimit) {
                            Brush.sweepGradient(listOf(StarkGold, StarkCrimson, StarkGold))
                        } else {
                            Brush.linearGradient(listOf(ArcReactorCyan, DoomEmerald))
                        }
                        drawArc(
                            brush = sweepBrush,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatEsThousands(consumedCalories),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TextMoonlight
                        )
                        Text(
                            text = "/ ${formatEsThousands(goalCalories)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.5.sp
                            ),
                            color = TextMutedSlate
                        )
                        Text(
                            text = pctText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (overLimit) StarkCrimson else ArcReactorCyan
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    MacroProgressRow(
                        label = "Proteína",
                        currentG = proteinG,
                        goalG = proteinGoalG,
                        color = DoomEmerald
                    )
                    MacroProgressRow(
                        label = "Carbos",
                        currentG = carbsG,
                        goalG = carbsGoalG,
                        color = ArcReactorCyan
                    )
                    MacroProgressRow(
                        label = "Grasas",
                        currentG = fatG,
                        goalG = fatGoalG,
                        color = StarkGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.75.dp)
                    .background(MinimalHairline)
            )
            Spacer(modifier = Modifier.height(7.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TDEE $maintenanceTdee kcal · $goalBadgeText",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp
                    ),
                    color = TextMutedSlate
                )
                Text(
                    text = "Meta $goalCalories kcal",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp
                    ),
                    color = TextStarlight
                )
            }
        }
    }
}

@Composable
private fun MacroProgressRow(
    label: String,
    currentG: Int,
    goalG: Int,
    color: Color
) {
    val safeGoal = goalG.coerceAtLeast(1)
    val ratio = (currentG.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    val remaining = safeGoal - currentG
    val remText = if (remaining > 0) "Faltan ${remaining}g" else "Meta ok"

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = TextStarlight
                )
            }
            Text(
                text = "$currentG/${safeGoal}g · $remText",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp
                ),
                color = if (remaining > 0) TextMoonlight else DoomEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(ObsidianGlass)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(ratio)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
private fun HydrationAndWeightRow(
    waterMl: Int,
    waterGoalMl: Int,
    loggedWeightKg: Double,
    previousWeightKg: Double?,
    targetWeightKg: Double,
    onAddWaterMl: (Int) -> Unit,
    onEditWeightClick: () -> Unit
) {
    val safeWaterGoal = waterGoalMl.coerceAtLeast(1)
    val waterRatio = (waterMl.toFloat() / safeWaterGoal.toFloat()).coerceIn(0f, 1f)
    val waterPct = "${(waterRatio * 100f).roundToInt()}%"

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Surface(
            color = NightCardSurface,
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(0.85.dp, MinimalHairline),
            modifier = Modifier.weight(1.18f)
        ) {
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "HIDRATACIÓN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = TextMutedSlate
                    )
                    Text(
                        text = waterPct,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ArcReactorCyan
                    )
                }

                Text(
                    text = "${formatEsThousands(waterMl)} / ${formatEsThousands(waterGoalMl)} ml",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextMoonlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(ObsidianGlass)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(waterRatio)
                            .clip(CircleShape)
                            .background(ArcReactorCyan)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    WaterStepButton(
                        label = "-250",
                        accent = TextStarlight,
                        borderColor = MinimalHairline,
                        testTag = "nutrition_water_minus",
                        onClick = { onAddWaterMl(-250) },
                        modifier = Modifier.weight(1f)
                    )
                    WaterStepButton(
                        label = "+250",
                        accent = ArcReactorCyan,
                        borderColor = ArcReactorCyan.copy(alpha = 0.36f),
                        testTag = "nutrition_water_plus",
                        onClick = { onAddWaterMl(250) },
                        modifier = Modifier.weight(1f)
                    )
                    WaterStepButton(
                        label = "+500",
                        accent = ArcReactorCyan,
                        borderColor = ArcReactorCyan.copy(alpha = 0.48f),
                        testTag = "nutrition_water_plus_500",
                        onClick = { onAddWaterMl(500) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Surface(
            onClick = onEditWeightClick,
            color = NightCardSurface,
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(0.85.dp, MinimalHairline),
            modifier = Modifier.weight(0.82f)
        ) {
            Column(
                modifier = Modifier.padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PESO HOY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            letterSpacing = 0.5.sp
                        ),
                        color = TextMutedSlate
                    )
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Editar peso",
                        tint = TextMutedSlate,
                        modifier = Modifier.size(13.dp)
                    )
                }

                Text(
                    text = "${formatKgEs(loggedWeightKg)} kg",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = TextMoonlight
                )

                val deltaInfo = previousWeightKg?.let { prev ->
                    val diff = loggedWeightKg - prev
                    val sign = if (diff >= 0.0) "+" else ""
                    val label = "$sign${String.format(Locale.US, "%.1f", diff).replace('.', ',')} kg vs ant."
                    val color = if (diff <= 0.05) DoomEmerald else StarkGold
                    label to color
                }
                if (deltaInfo != null) {
                    Text(
                        text = deltaInfo.first,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = deltaInfo.second,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = "Meta ${formatKgEs(targetWeightKg)} kg",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = TextMutedSlate
                    )
                }

                Text(
                    text = "Pulsa para anotar",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = ArcReactorCyan.copy(alpha = 0.85f)
                )
            }
        }
    }
}

@Composable
private fun WaterStepButton(
    label: String,
    accent: Color,
    borderColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = ObsidianGlass,
        border = BorderStroke(0.85.dp, borderColor),
        modifier = modifier
            .height(28.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = accent,
                maxLines = 1
            )
        }
    }
}

private fun mealTypeIcon(mealType: MealType): ImageVector = when (mealType) {
    MealType.BREAKFAST -> Icons.Outlined.FreeBreakfast
    MealType.LUNCH -> Icons.Outlined.Restaurant
    MealType.DINNER -> Icons.Outlined.Bedtime
    MealType.SNACK -> Icons.Outlined.Bolt
}

@Composable
private fun MealSectionCard(
    mealType: MealType,
    logs: List<NutritionMealLogEntity>,
    onManualAddForMeal: () -> Unit,
    onEditLog: (NutritionMealLogEntity) -> Unit
) {
    val mealKcal = logs.sumOf { it.calories }
    val mealPro = logs.sumOf { it.proteinG }
    val mealCarb = logs.sumOf { it.carbsG }
    val mealFat = logs.sumOf { it.fatG }
    val isEmpty = logs.isEmpty()

    Surface(
        color = NightCardSurface,
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(0.85.dp, MinimalHairline),
        modifier = Modifier
            .fillMaxWidth()
            .let { if (isEmpty) it.clickable(onClick = onManualAddForMeal) else it }
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianGlass)
                            .border(0.85.dp, MinimalHairline, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = mealTypeIcon(mealType),
                            contentDescription = null,
                            tint = ArcReactorCyan,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Column {
                        Text(
                            text = mealType.labelEs,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Text(
                            text = if (isEmpty) "Sin registros" else "${mealPro}P · ${mealCarb}C · ${mealFat}G",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = TextMutedSlate
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "$mealKcal kcal",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (mealKcal > 0) TextMoonlight else TextMutedSlate
                    )
                    Surface(
                        onClick = onManualAddForMeal,
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianGlass,
                        border = BorderStroke(0.85.dp, MinimalHairline),
                        modifier = Modifier
                            .size(26.dp)
                            .testTag("meal_manual_${mealType.name.lowercase(Locale.ROOT)}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Añadir a ${mealType.labelEs}",
                                tint = ArcReactorCyan,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            if (!isEmpty) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(0.75.dp)
                        .background(MinimalHairline.copy(alpha = 0.85f))
                )
                Spacer(modifier = Modifier.height(7.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    logs.forEach { log ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .background(ObsidianGlass)
                                .border(0.85.dp, MinimalHairline.copy(alpha = 0.7f), RoundedCornerShape(11.dp))
                                .clickable { onEditLog(log) }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = log.foodName,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = TextMoonlight,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (log.nutriScore.isNotBlank()) {
                                        NutriScoreBadge(grade = log.nutriScore)
                                    }
                                }
                                Text(
                                    text = "${log.servingGrams} g · ${log.proteinG}P · ${log.carbsG}C · ${log.fatG}G · ${log.brandOrSource}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = TextMutedSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (log.ingredientsSummary.isNotBlank()) {
                                    Text(
                                        text = log.ingredientsSummary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        color = TextStarlight.copy(alpha = 0.78f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${log.calories} kcal",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = TextStarlight
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Editar alimento",
                                    tint = TextMutedSlate,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionBarcodeScannerContent(
    scannerState: ScannerUiState,
    recentScannedFoods: List<NutritionMealLogEntity>,
    defaultMealType: MealType,
    onLookupBarcode: (String) -> Unit,
    onSmartSearch: (String) -> Unit,
    onSelectProduct: (ScannedProductInfo) -> Unit,
    onResetScanner: () -> Unit,
    onShowError: (String) -> Unit = {},
    onLogProduct: (
        mealType: MealType,
        product: ScannedProductInfo,
        grams: Int,
        kcal: Int,
        protein: Int,
        carbs: Int,
        fat: Int
    ) -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var isCameraActive by remember { mutableStateOf(hasCameraPermission) }
    var torchEnabled by remember { mutableStateOf(false) }
    var unifiedQuery by remember { mutableStateOf("") }
    var selectedMealType by remember(defaultMealType) { mutableStateOf(defaultMealType) }

    LaunchedEffect(scannerState) {
        if (scannerState is ScannerUiState.ProductFound) {
            isCameraActive = false
            torchEnabled = false
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        isCameraActive = granted
    }

    val galleryBarcodeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeUriToMutableBitmap(context, uri)
            if (bmp == null) {
                onShowError("No se pudo abrir la imagen seleccionada.")
            } else {
                val options = BarcodeScannerOptions.Builder()
                    .setBarcodeFormats(
                        Barcode.FORMAT_EAN_13,
                        Barcode.FORMAT_EAN_8,
                        Barcode.FORMAT_UPC_A,
                        Barcode.FORMAT_UPC_E,
                        Barcode.FORMAT_QR_CODE,
                        Barcode.FORMAT_CODE_128,
                        Barcode.FORMAT_DATA_MATRIX
                    )
                    .build()
                val scanner = BarcodeScanning.getClient(options)
                scanner.process(InputImage.fromBitmap(bmp, 0))
                    .addOnSuccessListener { barcodes ->
                        val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                        if (!match.isNullOrBlank()) {
                            unifiedQuery = match
                            isCameraActive = false
                            onLookupBarcode(match)
                        } else {
                            onShowError("No se detectó ningún código de barras o QR en la imagen.")
                        }
                    }
                    .addOnFailureListener {
                        onShowError("Error al leer el código desde la imagen.")
                    }
                    .addOnCompleteListener {
                        runCatching { scanner.close() }
                    }
            }
        }
    }

    val scanSweepTransition = rememberInfiniteTransition(label = "barcodeSweep")
    val sweepFraction by scanSweepTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "barcodeSweepFrac"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // HUD Barcode Viewfinder
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(196.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ObsidianGlass)
                    .border(0.85.dp, MinimalHairline, RoundedCornerShape(16.dp))
            ) {
                if (hasCameraPermission && isCameraActive) {
                    CameraBarcodePreview(
                        torchEnabled = torchEnabled,
                        onBarcodeDetected = { code ->
                            unifiedQuery = code
                            onLookupBarcode(code)
                        }
                    )
                    HudCornerReticles(
                        color = ArcReactorCyan.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 22.dp)
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val lineY = size.height * sweepFraction
                        drawLine(
                            brush = Brush.horizontalGradient(
                                listOf(Color.Transparent, ArcReactorCyan, Color.Transparent)
                            ),
                            start = Offset(28.dp.toPx(), lineY),
                            end = Offset(size.width - 28.dp.toPx(), lineY),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = ArcReactorCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (!hasCameraPermission) "Escaneo directo EAN / QR" else "Escáner en pausa",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextMoonlight
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            onClick = {
                                if (!hasCameraPermission) {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                } else {
                                    isCameraActive = true
                                }
                            },
                            shape = RoundedCornerShape(50),
                            color = ArcReactorCyan.copy(alpha = 0.16f),
                            border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.48f))
                        ) {
                            Text(
                                text = "Activar cámara",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = ArcReactorCyan,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Floating Top-Left Pill
                Surface(
                    color = Color(0xCC0A0C10),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(0.85.dp, MinimalHairline),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "EAN · GS1 · QR",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = TextStarlight,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                // Floating Top-Right Controls
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasCameraPermission && isCameraActive) {
                        ViewfinderCircleIconButton(
                            icon = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                            contentDescription = "Linterna",
                            active = torchEnabled,
                            activeColor = StarkGold,
                            onClick = { torchEnabled = !torchEnabled }
                        )
                    }
                    ViewfinderCircleIconButton(
                        icon = Icons.Default.PhotoLibrary,
                        contentDescription = "Imagen de galería",
                        active = false,
                        activeColor = ArcReactorCyan,
                        onClick = {
                            galleryBarcodeLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    if (hasCameraPermission) {
                        ViewfinderCircleIconButton(
                            icon = if (isCameraActive) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isCameraActive) "Pausar escáner" else "Activar escáner",
                            active = !isCameraActive,
                            activeColor = ArcReactorCyan,
                            onClick = {
                                isCameraActive = !isCameraActive
                                if (!isCameraActive) torchEnabled = false
                            }
                        )
                    }
                }

                if (hasCameraPermission && isCameraActive) {
                    Surface(
                        color = Color(0xCC0A0C10),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.85.dp, MinimalHairline),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = "Apunta al código · Lectura automática",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = TextStarlight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Unified Smart Search Card (EAN / QR or Food Name)
        item {
            Surface(
                color = NightCardSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = unifiedQuery,
                            onValueChange = { unifiedQuery = it },
                            placeholder = {
                                Text(
                                    "Código EAN, QR o nombre del producto…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate
                                )
                            },
                            singleLine = true,
                            colors = hudTextFieldColors(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Text,
                                imeAction = ImeAction.Search
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = { onSmartSearch(unifiedQuery) }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("nutrition_search_input")
                        )
                        Surface(
                            onClick = { onSmartSearch(unifiedQuery) },
                            shape = RoundedCornerShape(11.dp),
                            color = ArcReactorCyan.copy(alpha = 0.18f),
                            border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("nutrition_search_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = "Buscar",
                                    tint = ArcReactorCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (recentScannedFoods.isNotEmpty()) {
                            recentScannedFoods.forEach { item ->
                                val shortLabel = if (item.foodName.length > 20) item.foodName.take(19) + "…" else item.foodName
                                Surface(
                                    onClick = {
                                        unifiedQuery = item.barcode
                                        onLookupBarcode(item.barcode)
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianGlass,
                                    border = BorderStroke(0.85.dp, MinimalHairline)
                                ) {
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextStarlight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        } else {
                            sampleSpanishBarcodes.forEach { sample ->
                                Surface(
                                    onClick = {
                                        unifiedQuery = sample.ean
                                        onLookupBarcode(sample.ean)
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = ObsidianGlass,
                                    border = BorderStroke(0.85.dp, MinimalHairline)
                                ) {
                                    Text(
                                        text = sample.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextStarlight,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Result Card
        item {
            when (scannerState) {
                is ScannerUiState.Idle -> Unit

                is ScannerUiState.Loading -> {
                    Surface(
                        color = NightCardSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.85.dp, MinimalHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = ArcReactorCyan,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = scannerState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMoonlight
                            )
                        }
                    }
                }

                is ScannerUiState.Error -> {
                    Surface(
                        color = StarkCrimson.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.85.dp, StarkCrimson.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = scannerState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StarkCrimson
                            )
                            OutlinedButton(
                                onClick = onResetScanner,
                                border = BorderStroke(0.85.dp, MinimalHairline)
                            ) {
                                Text("Limpiar", color = TextStarlight)
                            }
                        }
                    }
                }

                is ScannerUiState.SearchResults -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "RESULTADOS (${scannerState.products.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 0.8.sp
                            ),
                            color = ArcReactorCyan
                        )
                        scannerState.products.forEach { item ->
                            Surface(
                                color = NightCardSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectProduct(item) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = TextMoonlight
                                        )
                                        Text(
                                            text = "${item.brand} · ${item.caloriesPer100g} kcal/100g · P ${item.proteinPer100g}g · C ${item.carbsPer100g}g · G ${item.fatPer100g}g",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp
                                            ),
                                            color = TextMutedSlate
                                        )
                                    }
                                    if (item.nutriScore != null) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        NutriScoreBadge(grade = item.nutriScore)
                                    }
                                }
                            }
                        }
                    }
                }

                is ScannerUiState.ProductFound -> {
                    val product = scannerState.product
                    val defaultG = product.servingGramsDefault.coerceIn(1, 5000)
                    var gramsText by remember(product.barcode) { mutableStateOf(defaultG.toString()) }
                    val calcGrams = gramsText.toIntOrNull()?.coerceIn(1, 5000) ?: defaultG
                    val (calcKcal, calcProtein, calcCarbs, calcFat) =
                        NutritionDomainHelper.scaleProductForGrams(product, calcGrams)

                    Surface(
                        color = NightCardSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = product.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextMoonlight
                                    )
                                    Text(
                                        text = "${product.brand} · EAN ${product.barcode}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.5.sp
                                        ),
                                        color = TextMutedSlate
                                    )
                                }
                                if (product.nutriScore != null) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    NutriScoreBadge(grade = product.nutriScore)
                                }
                            }

                            MacroTelemetryStrip(
                                kcal = calcKcal,
                                proteinG = calcProtein,
                                carbsG = calcCarbs,
                                fatG = calcFat
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                OutlinedTextField(
                                    value = gramsText,
                                    onValueChange = { raw -> gramsText = raw.filter { it.isDigit() }.take(4) },
                                    label = { Text("Gramos") },
                                    singleLine = true,
                                    colors = hudTextFieldColors(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(96.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        30 to "30g",
                                        100 to "100g",
                                        defaultG to "1 envase"
                                    ).distinctBy { it.first }.forEach { (preset, label) ->
                                        val selected = calcGrams == preset
                                        HudSelectableChip(
                                            label = label,
                                            selected = selected,
                                            onClick = { gramsText = preset.toString() }
                                        )
                                    }
                                }
                            }

                            Slider(
                                value = calcGrams.toFloat().coerceIn(10f, 500f),
                                onValueChange = { gramsText = it.roundToInt().coerceAtLeast(1).toString() },
                                valueRange = 10f..500f,
                                colors = SliderDefaults.colors(
                                    thumbColor = ArcReactorCyan,
                                    activeTrackColor = ArcReactorCyan,
                                    inactiveTrackColor = ObsidianGlass
                                )
                            )

                            MealTypeSelectorRow(
                                selectedMeal = selectedMealType,
                                onSelect = { selectedMealType = it }
                            )

                            Button(
                                onClick = {
                                    onLogProduct(
                                        selectedMealType,
                                        product,
                                        calcGrams,
                                        calcKcal,
                                        calcProtein,
                                        calcCarbs,
                                        calcFat
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ArcReactorCyan,
                                    contentColor = NightBgDeep
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("confirm_log_scanned_product")
                            ) {
                                Text(
                                    text = "Añadir a ${selectedMealType.labelEs} · $calcKcal kcal",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    unifiedQuery = ""
                                    onResetScanner()
                                    if (hasCameraPermission) isCameraActive = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Escanear otro producto", color = TextStarlight)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NutritionPlateAiContent(
    plateAiState: PlateAiUiState,
    recentAiPlates: List<NutritionMealLogEntity>,
    defaultMealType: MealType,
    hasGeminiKey: Boolean,
    onOpenApiKeyDialog: () -> Unit,
    onAnalyzePhoto: (Bitmap?, String) -> Unit,
    onResetAiState: () -> Unit,
    onQuickRepeatAiPlate: (NutritionMealLogEntity) -> Unit,
    onLogAnalyzedPlate: (
        mealType: MealType,
        dishName: String,
        grams: Int,
        kcal: Int,
        protein: Int,
        carbs: Int,
        fat: Int,
        ingredientsSummary: String
    ) -> Unit
) {
    val context = LocalContext.current
    var userHint by remember { mutableStateOf("") }
    var showNoteInput by remember { mutableStateOf(false) }
    var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedMealType by remember(defaultMealType) { mutableStateOf(defaultMealType) }
    var isCameraPaused by remember { mutableStateOf(false) }
    var torchEnabled by remember { mutableStateOf(false) }
    var isCapturingPhoto by remember { mutableStateOf(false) }
    var liveImageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var livePreviewRef by remember { mutableStateOf<PreviewView?>(null) }

    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            captureExecutor.shutdown()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) isCameraPaused = false
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedBitmap = bitmap
            val effectiveHint = if (showNoteInput) userHint else ""
            onAnalyzePhoto(bitmap, effectiveHint)
        }
    }

    val pickMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val bmp = decodeUriToMutableBitmap(context, uri)
            if (bmp != null) {
                capturedBitmap = bmp
                val effectiveHint = if (showNoteInput) userHint else ""
                onAnalyzePhoto(bmp, effectiveHint)
            }
        }
    }

    val showAnalyzedResult = plateAiState is PlateAiUiState.Analyzed

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        if (!showAnalyzedResult) {
            // Camera-First HUD Viewfinder
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(296.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ObsidianGlass)
                        .border(0.85.dp, MinimalHairline, RoundedCornerShape(18.dp))
                ) {
                    if (hasCameraPermission && !isCameraPaused) {
                        CameraAiPlatePreview(
                            torchEnabled = torchEnabled,
                            onCameraReady = { capture, previewView ->
                                liveImageCapture = capture
                                livePreviewRef = previewView
                            }
                        )
                        HudCornerReticles(
                            color = ArcReactorCyan.copy(alpha = 0.8f),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 26.dp, end = 26.dp, top = 46.dp, bottom = 72.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = ArcReactorCyan,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (!hasCameraPermission) {
                                    "Activa la cámara para analizar platos o etiquetas"
                                } else {
                                    "Cámara en pausa"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextStarlight
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                onClick = {
                                    if (!hasCameraPermission) {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    } else {
                                        isCameraPaused = false
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                color = ArcReactorCyan.copy(alpha = 0.16f),
                                border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = if (!hasCameraPermission) "Activar cámara HD" else "Reanudar cámara",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = ArcReactorCyan,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Top HUD bar: Gemini Status Pill + Torch/Pause
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenApiKeyDialog,
                            shape = RoundedCornerShape(50),
                            color = Color(0xCC0A0C10),
                            border = BorderStroke(
                                0.85.dp,
                                if (hasGeminiKey) DoomEmerald.copy(alpha = 0.4f) else StarkGold.copy(alpha = 0.45f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(if (hasGeminiKey) DoomEmerald else StarkGold)
                                )
                                Text(
                                    text = if (hasGeminiKey) "Gemini Vision · Activo" else "OCR Local · Configurar API",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = TextMoonlight
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (hasCameraPermission && !isCameraPaused) {
                                ViewfinderCircleIconButton(
                                    icon = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                    contentDescription = "Linterna",
                                    active = torchEnabled,
                                    activeColor = StarkGold,
                                    onClick = { torchEnabled = !torchEnabled }
                                )
                            }
                            if (hasCameraPermission) {
                                ViewfinderCircleIconButton(
                                    icon = if (isCameraPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (isCameraPaused) "Reanudar cámara" else "Pausar cámara",
                                    active = isCameraPaused,
                                    activeColor = ArcReactorCyan,
                                    onClick = {
                                        isCameraPaused = !isCameraPaused
                                        if (isCameraPaused) torchEnabled = false
                                    }
                                )
                            }
                        }
                    }

                    // Bottom Pro Camera Dock (ONE shutter button)
                    Surface(
                        color = Color(0xCC0A0C10),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.85.dp, MinimalHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    pickMediaLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(50),
                                color = ObsidianGlass,
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier.testTag("pick_gallery_photo_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = TextStarlight,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Galería",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = TextStarlight
                                    )
                                }
                            }

                            // Single Double-Ring Circular HUD Shutter
                            val shutterEnabled = !isCapturingPhoto && plateAiState !is PlateAiUiState.Analyzing
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .border(
                                        2.dp,
                                        if (shutterEnabled) ArcReactorCyan else TextMutedSlate,
                                        CircleShape
                                    )
                                    .clickable(enabled = shutterEnabled) {
                                        val effectiveHint = if (showNoteInput) userHint else ""
                                        if (hasCameraPermission && !isCameraPaused) {
                                            isCapturingPhoto = true
                                            captureSharpPlateBitmap(
                                                context = context,
                                                imageCapture = liveImageCapture,
                                                previewView = livePreviewRef,
                                                executor = captureExecutor
                                            ) { bmp ->
                                                isCapturingPhoto = false
                                                if (bmp != null) {
                                                    capturedBitmap = bmp
                                                    onAnalyzePhoto(bmp, effectiveHint)
                                                } else {
                                                    takePictureLauncher.launch(null)
                                                }
                                            }
                                        } else {
                                            takePictureLauncher.launch(null)
                                        }
                                    }
                                    .padding(4.dp)
                                    .testTag("capture_live_ai_photo_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(
                                            if (shutterEnabled) {
                                                Brush.linearGradient(listOf(TextMoonlight, ArcReactorCyan.copy(alpha = 0.72f)))
                                            } else {
                                                Brush.linearGradient(listOf(TextMutedSlate, TextMutedSlate))
                                            }
                                        )
                                )
                            }

                            Surface(
                                onClick = { showNoteInput = !showNoteInput },
                                shape = RoundedCornerShape(50),
                                color = if (showNoteInput) ArcReactorCyan.copy(alpha = 0.14f) else ObsidianGlass,
                                border = BorderStroke(
                                    0.85.dp,
                                    if (showNoteInput) ArcReactorCyan.copy(alpha = 0.55f) else MinimalHairline
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        tint = if (showNoteInput) ArcReactorCyan else TextStarlight,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Nota IA",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (showNoteInput) ArcReactorCyan else TextStarlight
                                    )
                                }
                            }
                        }
                    }

                    // Analyzing Scrim Overlay
                    if (isCapturingPhoto || plateAiState is PlateAiUiState.Analyzing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xD80A0C10)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = ArcReactorCyan,
                                    modifier = Modifier.size(30.dp),
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = if (isCapturingPhoto) "Capturando imagen HD…" else "Analizando plato con Gemini Vision…",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp
                                    ),
                                    color = ArcReactorCyan
                                )
                            }
                        }
                    }
                }
            }

            // Collapsible 1-line Nota IA Drawer
            item {
                AnimatedVisibility(visible = showNoteInput) {
                    Surface(
                        color = NightCardSurface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = userHint,
                                onValueChange = { userHint = it },
                                placeholder = {
                                    Text(
                                        "Ej: hecho en airfryer sin aceite, 2 filetes…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMutedSlate
                                    )
                                },
                                singleLine = true,
                                colors = hudTextFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_plate_hint_input")
                            )
                            if (capturedBitmap != null && userHint.isNotBlank()) {
                                Surface(
                                    onClick = { onAnalyzePhoto(capturedBitmap, userHint) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = ArcReactorCyan.copy(alpha = 0.16f),
                                    border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.5f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = "Recalcular con nota",
                                        tint = ArcReactorCyan,
                                        modifier = Modifier.padding(12.dp).size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (plateAiState is PlateAiUiState.Error) {
                item {
                    Surface(
                        color = StarkCrimson.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(0.85.dp, StarkCrimson.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = plateAiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = StarkCrimson
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        onAnalyzePhoto(
                                            plateAiState.bitmap,
                                            if (showNoteInput) userHint else ""
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ArcReactorCyan,
                                        contentColor = NightBgDeep
                                    )
                                ) {
                                    Text("Reintentar", fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = onResetAiState,
                                    border = BorderStroke(0.85.dp, MinimalHairline)
                                ) {
                                    Text("Limpiar", color = TextStarlight)
                                }
                            }
                        }
                    }
                }
            }

            // Recent Real AI Plates (1-Tap Re-log)
            if (plateAiState !is PlateAiUiState.Analyzing) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ÚLTIMOS PLATOS IA",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = TextMutedSlate
                            )
                            Text(
                                text = "1 toque",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp
                                ),
                                color = ArcReactorCyan
                            )
                        }

                        if (recentAiPlates.isEmpty()) {
                            Surface(
                                color = NightCardSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Enfoca tu plato o la tabla nutricional y pulsa el disparador circular para analizar al instante.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMutedSlate,
                                    modifier = Modifier.padding(14.dp)
                                )
                            }
                        } else {
                            Surface(
                                color = NightCardSurface,
                                shape = RoundedCornerShape(15.dp),
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    recentAiPlates.forEach { plate ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(ObsidianGlass)
                                                .border(0.85.dp, MinimalHairline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                                .clickable { onQuickRepeatAiPlate(plate) }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = plate.foodName,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                                    color = TextMoonlight,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${plate.servingGrams} g · ${plate.proteinG}P · ${plate.carbsG}C · ${plate.fatG}G",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontSize = 10.sp
                                                    ),
                                                    color = TextMutedSlate
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "+${plate.calories} kcal",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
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
            }
        } else {
            // Minimalist AI Result Card
            val result = plateAiState.result
            item {
                val baseGrams = result.estimatedTotalGrams.coerceAtLeast(1)
                var dishNameInput by remember(result) { mutableStateOf(result.dishName) }
                var gramsInput by remember(result) { mutableStateOf(result.estimatedTotalGrams.toString()) }
                var kcalInput by remember(result) { mutableStateOf(result.totalCalories.toString()) }
                var proteinInput by remember(result) { mutableStateOf(result.proteinGrams.toString()) }
                var carbsInput by remember(result) { mutableStateOf(result.carbsGrams.toString()) }
                var fatInput by remember(result) { mutableStateOf(result.fatGrams.toString()) }
                var manualEditorExpanded by remember(result) { mutableStateOf(false) }

                fun applyGramsScale(newGramsText: String) {
                    val cleaned = newGramsText.filter { it.isDigit() }
                    gramsInput = cleaned
                    val g = cleaned.toIntOrNull()
                    if (g != null && g > 0) {
                        val ratio = g.toDouble() / baseGrams.toDouble()
                        kcalInput = (result.totalCalories * ratio).roundToInt().toString()
                        proteinInput = (result.proteinGrams * ratio).roundToInt().toString()
                        carbsInput = (result.carbsGrams * ratio).roundToInt().toString()
                        fatInput = (result.fatGrams * ratio).roundToInt().toString()
                    }
                }

                Surface(
                    color = NightCardSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Photo Header with Floating Confidence Pill & Nueva Foto Action
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(ObsidianGlass)
                                .border(0.85.dp, MinimalHairline, RoundedCornerShape(13.dp))
                        ) {
                            if (plateAiState.bitmap != null) {
                                Image(
                                    bitmap = plateAiState.bitmap.asImageBitmap(),
                                    contentDescription = "Foto analizada",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            val modelShort = if (result.usedLiveGeminiApi) {
                                result.modelUsed.ifBlank { "gemini-vision" }
                            } else {
                                "OCR local"
                            }
                            val confPrefix = if (result.confidencePercent > 0) "${result.confidencePercent}% · " else ""
                            Surface(
                                color = Color(0xCC0A0C10),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.85.dp, DoomEmerald.copy(alpha = 0.42f)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "$confPrefix$modelShort",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp
                                    ),
                                    color = DoomEmerald,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            Surface(
                                onClick = onResetAiState,
                                color = Color(0xCC0A0C10),
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                            ) {
                                Text(
                                    text = "Nueva foto",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextStarlight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = dishNameInput.ifBlank { "Plato analizado" },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = TextMoonlight
                            )
                            Text(
                                text = "Ración estimada: ${gramsInput.ifBlank { "0" }} g",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.5.sp
                                ),
                                color = TextMutedSlate
                            )
                        }

                        if (result.visualDescription.isNotBlank()) {
                            Surface(
                                color = ObsidianGlass,
                                shape = RoundedCornerShape(11.dp),
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "QUÉ VE LA IA",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.7.sp
                                        ),
                                        color = ArcReactorCyan
                                    )
                                    Text(
                                        text = result.visualDescription,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextStarlight
                                    )
                                }
                            }
                        }

                        if (result.itemizedFoods.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                result.itemizedFoods.forEach { item ->
                                    Surface(
                                        color = ObsidianGlass,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(0.85.dp, MinimalHairline.copy(alpha = 0.7f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (item.quantityLabel.isNotBlank()) {
                                                    "${item.quantityLabel} · ${item.name}"
                                                } else {
                                                    item.name
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                                color = TextMoonlight,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "${item.estimatedGrams} g · ${item.calories} kcal",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontSize = 10.sp
                                                ),
                                                color = TextMutedSlate
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (result.detectedIngredients.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                result.detectedIngredients.forEach { item ->
                                    Surface(
                                        color = ObsidianGlass,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.85.dp, MinimalHairline)
                                    ) {
                                        Text(
                                            text = item,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextStarlight,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        MacroTelemetryStrip(
                            kcal = kcalInput.toIntOrNull() ?: result.totalCalories,
                            proteinG = proteinInput.toIntOrNull() ?: result.proteinGrams,
                            carbsG = carbsInput.toIntOrNull() ?: result.carbsGrams,
                            fatG = fatInput.toIntOrNull() ?: result.fatGrams
                        )

                        // Clean 1-row Portion Multiplier Pills
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "AJUSTAR RACIÓN",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.7.sp
                                ),
                                color = TextMutedSlate
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    0.5 to "0.5×",
                                    0.75 to "0.75×",
                                    1.0 to "1×",
                                    1.25 to "1.25×",
                                    1.5 to "1.5×"
                                ).forEach { (mult, label) ->
                                    val targetG = (baseGrams * mult).roundToInt().coerceAtLeast(1)
                                    HudSelectableChip(
                                        label = label,
                                        selected = gramsInput == targetG.toString(),
                                        onClick = { applyGramsScale(targetG.toString()) }
                                    )
                                }
                            }
                        }

                        // Collapsible Manual Macro Fine-Tuning Accordion
                        Surface(
                            onClick = { manualEditorExpanded = !manualEditorExpanded },
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianGlass,
                            border = BorderStroke(0.85.dp, MinimalHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ajustar macros manualmente",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextStarlight
                                )
                                Icon(
                                    imageVector = if (manualEditorExpanded) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                                    contentDescription = null,
                                    tint = TextMutedSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        AnimatedVisibility(visible = manualEditorExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = dishNameInput,
                                    onValueChange = { dishNameInput = it },
                                    label = { Text("Plato / Alimento") },
                                    singleLine = true,
                                    colors = hudTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = gramsInput,
                                        onValueChange = { applyGramsScale(it) },
                                        label = { Text("Gramos") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = hudTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = kcalInput,
                                        onValueChange = { kcalInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Kcal") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = hudTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = proteinInput,
                                        onValueChange = { proteinInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Prot (g)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = hudTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = carbsInput,
                                        onValueChange = { carbsInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Carbos (g)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = hudTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = fatInput,
                                        onValueChange = { fatInput = it.filter { ch -> ch.isDigit() } },
                                        label = { Text("Grasa (g)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        colors = hudTextFieldColors(),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        MealTypeSelectorRow(
                            selectedMeal = selectedMealType,
                            onSelect = { selectedMealType = it }
                        )

                        Button(
                            onClick = {
                                val savedDescription = buildString {
                                    if (result.visualDescription.isNotBlank()) {
                                        append(result.visualDescription.trim())
                                    }
                                    val breakdown = if (result.itemizedFoods.isNotEmpty()) {
                                        result.itemizedFoods.joinToString("; ") { item ->
                                            val qty = if (item.quantityLabel.isNotBlank()) "${item.quantityLabel} " else ""
                                            "$qty${item.name} (~${item.estimatedGrams}g, ${item.calories} kcal)"
                                        }
                                    } else {
                                        result.detectedIngredients.joinToString(", ")
                                    }
                                    if (breakdown.isNotBlank()) {
                                        if (isNotEmpty()) append(" · ")
                                        append(breakdown)
                                    }
                                }
                                onLogAnalyzedPlate(
                                    selectedMealType,
                                    dishNameInput.ifBlank { "Plato IA" },
                                    gramsInput.toIntOrNull() ?: result.estimatedTotalGrams,
                                    kcalInput.toIntOrNull() ?: result.totalCalories,
                                    proteinInput.toIntOrNull() ?: result.proteinGrams,
                                    carbsInput.toIntOrNull() ?: result.carbsGrams,
                                    fatInput.toIntOrNull() ?: result.fatGrams,
                                    savedDescription
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcReactorCyan,
                                contentColor = NightBgDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("confirm_log_ai_plate")
                        ) {
                            Text(
                                text = "Guardar en ${selectedMealType.labelEs} · ${kcalInput.ifBlank { "0" }} kcal",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NutritionGoalsAndHistoryContent(
    profile: NutritionProfileEntity,
    recentMetrics: List<NutritionDailyMetricEntity>,
    onSaveGoals: (
        weightKg: Double,
        targetWeightKg: Double,
        heightCm: Int,
        ageYears: Int,
        activity: NutritionActivityLevel,
        goal: NutritionGoalType,
        customDailyCalories: Int?
    ) -> Unit
) {
    var weightText by remember(profile.weightKg) {
        mutableStateOf(String.format(Locale.US, "%.1f", profile.weightKg))
    }
    var targetWeightText by remember(profile.targetWeightKg) {
        mutableStateOf(String.format(Locale.US, "%.1f", profile.targetWeightKg))
    }
    var heightText by remember(profile.heightCm) {
        mutableStateOf(profile.heightCm.toString())
    }
    var ageText by remember(profile.ageYears) {
        mutableStateOf(profile.ageYears.toString())
    }
    var selectedActivity by remember(profile.activityLevel) {
        mutableStateOf(NutritionActivityLevel.fromName(profile.activityLevel))
    }
    var selectedGoal by remember(profile.goalType) {
        mutableStateOf(NutritionGoalType.fromName(profile.goalType))
    }
    var customKcalText by remember(profile.dailyCalorieGoal) {
        mutableStateOf(profile.dailyCalorieGoal.toString())
    }

    val currentWeightVal = weightText.replace(',', '.').toDoubleOrNull() ?: profile.weightKg
    val currentHeightVal = heightText.toIntOrNull() ?: profile.heightCm
    val currentAgeVal = ageText.toIntOrNull() ?: profile.ageYears
    val maintenanceTdee = remember(currentWeightVal, currentHeightVal, currentAgeVal, selectedActivity) {
        NutritionDomainHelper.estimateMaintenanceTdee(
            weightKg = currentWeightVal,
            heightCm = currentHeightVal,
            ageYears = currentAgeVal,
            activity = selectedActivity
        )
    }

    val previewProfile = remember(
        weightText,
        targetWeightText,
        heightText,
        ageText,
        selectedActivity,
        selectedGoal,
        customKcalText
    ) {
        val customParsed = customKcalText.trim().toIntOrNull()?.takeIf { it in 1200..6500 }
        NutritionDomainHelper.calculateTargets(
            weightKg = currentWeightVal,
            targetWeightKg = targetWeightText.replace(',', '.').toDoubleOrNull() ?: profile.targetWeightKg,
            heightCm = currentHeightVal,
            ageYears = currentAgeVal,
            activity = selectedActivity,
            goal = selectedGoal,
            customDailyCalories = customParsed
        )
    }

    val activeDelta = previewProfile.dailyCalorieGoal - maintenanceTdee
    val (pPct, cPct, fPct) = NutritionDomainHelper.computeMacroCalorieSplitPercent(
        proteinG = previewProfile.proteinGoalG,
        carbsG = previewProfile.carbsGoalG,
        fatG = previewProfile.fatGoalG
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        // Hero Target & Proportional Stacked Macro Bar
        item {
            Surface(
                color = NightCardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(
                                text = "OBJETIVO DIARIO",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    letterSpacing = 0.8.sp
                                ),
                                color = TextMutedSlate
                            )
                            Text(
                                text = "${formatEsThousands(previewProfile.dailyCalorieGoal)} kcal",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = TextMoonlight
                            )
                        }
                        Surface(
                            color = ArcReactorCyan.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.38f))
                        ) {
                            Text(
                                text = selectedGoal.shortBadgeEs,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = ArcReactorCyan,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(ObsidianGlass),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(pPct.coerceAtLeast(1).toFloat())
                                .background(DoomEmerald)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(cPct.coerceAtLeast(1).toFloat())
                                .background(ArcReactorCyan)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(fPct.coerceAtLeast(1).toFloat())
                                .background(StarkGold)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "$pPct% P · ${previewProfile.proteinGoalG}g",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = DoomEmerald
                        )
                        Text(
                            text = "$cPct% C · ${previewProfile.carbsGoalG}g",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = ArcReactorCyan
                        )
                        Text(
                            text = "$fPct% G · ${previewProfile.fatGoalG}g",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = StarkGold
                        )
                    }

                    val deltaLabel = if (activeDelta >= 0) "+$activeDelta kcal" else "$activeDelta kcal"
                    Text(
                        text = "TDEE $maintenanceTdee kcal · Ajuste $deltaLabel · Agua ${previewProfile.waterGoalMl} ml",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp
                        ),
                        color = TextMutedSlate
                    )
                }
            }
        }

        // Biometrics & Phase Form Card
        item {
            Surface(
                color = NightCardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            label = { Text("Peso actual (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = hudTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetWeightText,
                            onValueChange = { targetWeightText = it },
                            label = { Text("Peso meta (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            colors = hudTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Altura (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = hudTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Edad (años)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = hudTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "NIVEL DE ACTIVIDAD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = TextMutedSlate
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NutritionActivityLevel.entries.forEach { level ->
                                HudSelectableChip(
                                    label = level.labelEs,
                                    selected = selectedActivity == level,
                                    onClick = {
                                        selectedActivity = level
                                        val newTdee = NutritionDomainHelper.estimateMaintenanceTdee(
                                            weightKg = currentWeightVal,
                                            heightCm = currentHeightVal,
                                            ageYears = currentAgeVal,
                                            activity = level
                                        )
                                        customKcalText = (newTdee + selectedGoal.calorieDelta).toString()
                                    }
                                )
                            }
                        }
                        Text(
                            text = selectedActivity.descriptionEs,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "FASE NUTRICIONAL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = TextMutedSlate
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NutritionGoalType.entries.forEach { goal ->
                                HudSelectableChip(
                                    label = goal.shortBadgeEs,
                                    selected = selectedGoal == goal,
                                    onClick = {
                                        selectedGoal = goal
                                        customKcalText = (maintenanceTdee + goal.calorieDelta).toString()
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = customKcalText,
                        onValueChange = { customKcalText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Calorías diarias objetivo (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_calorie_goal_input")
                    )

                    Button(
                        onClick = {
                            onSaveGoals(
                                currentWeightVal,
                                targetWeightText.replace(',', '.').toDoubleOrNull() ?: profile.targetWeightKg,
                                currentHeightVal,
                                currentAgeVal,
                                selectedActivity,
                                selectedGoal,
                                customKcalText.trim().toIntOrNull()?.takeIf { it in 1200..6500 }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ArcReactorCyan,
                            contentColor = NightBgDeep
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("save_nutrition_goals_btn")
                    ) {
                        Text("Guardar objetivos en Nexus", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 7-Day Minimalist Hydration & Weight Visual Card
        item {
            val chartMetrics = remember(recentMetrics) { recentMetrics.take(7).reversed() }
            val loggedWeights = chartMetrics.mapNotNull { it.loggedWeightKg }

            Surface(
                color = NightCardSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.85.dp, MinimalHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TENDENCIA 7 DÍAS · AGUA & PESO",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp,
                                letterSpacing = 0.7.sp
                            ),
                            color = TextMutedSlate
                        )
                        if (loggedWeights.size >= 2) {
                            val diff = loggedWeights.last() - loggedWeights.first()
                            val sign = if (diff >= 0.0) "+" else ""
                            Text(
                                text = "$sign${String.format(Locale.US, "%.1f", diff).replace('.', ',')} kg",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (diff <= 0.05) DoomEmerald else StarkGold
                            )
                        }
                    }

                    if (chartMetrics.isEmpty()) {
                        Text(
                            text = "Registra agua o peso en Diario para ver tu evolución semanal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMutedSlate
                        )
                    } else {
                        val maxWater = maxOf(
                            profile.waterGoalMl.coerceAtLeast(1500),
                            chartMetrics.maxOfOrNull { it.waterMl } ?: 2500
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            chartMetrics.forEachIndexed { idx, metric ->
                                val barFrac = (metric.waterMl.toFloat() / maxWater.toFloat()).coerceIn(0.08f, 1f)
                                val isLatest = idx == chartMetrics.lastIndex
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height((62f * barFrac).dp)
                                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                            .background(
                                                if (isLatest) DoomEmerald else ArcReactorCyan.copy(alpha = 0.75f)
                                            )
                                    )
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(
                                        text = DateTimeHelper.formatShortDayMonthEs(metric.dateIso),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 8.5.sp
                                        ),
                                        color = if (isLatest) TextMoonlight else TextMutedSlate,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (loggedWeights.isNotEmpty()) {
                            Surface(
                                color = ObsidianGlass,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(0.85.dp, MinimalHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Peso en ventana",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextStarlight
                                    )
                                    val summary = if (loggedWeights.size >= 2) {
                                        "${formatKgEs(loggedWeights.first())} → ${formatKgEs(loggedWeights.last())} kg"
                                    } else {
                                        "${formatKgEs(loggedWeights.first())} kg"
                                    }
                                    Text(
                                        text = summary,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = TextMoonlight
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            recentMetrics.take(7).forEach { metric ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(ObsidianGlass)
                                        .border(0.85.dp, MinimalHairline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 11.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateTimeHelper.formatFullDayShortEs(metric.dateIso),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                        color = TextMoonlight
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        if (metric.loggedWeightKg != null) {
                                            Text(
                                                text = "${formatKgEs(metric.loggedWeightKg)} kg",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = DoomEmerald
                                            )
                                        }
                                        Text(
                                            text = "${metric.waterMl} ml",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = JetBrainsMonoFontFamily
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
        }
    }
}

@Composable
private fun HudCornerReticles(
    color: Color,
    strokeDp: Dp = 1.75.dp,
    legDp: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val strokePx = strokeDp.toPx()
        val leg = legDp.toPx()
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(0f, leg); lineTo(0f, 0f); lineTo(leg, 0f)
            moveTo(w - leg, 0f); lineTo(w, 0f); lineTo(w, leg)
            moveTo(0f, h - leg); lineTo(0f, h); lineTo(leg, h)
            moveTo(w - leg, h); lineTo(w, h); lineTo(w, h - leg)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun ViewfinderCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.18f) else Color(0xCC0A0C10),
        border = BorderStroke(0.85.dp, if (active) activeColor else MinimalHairline),
        modifier = Modifier.size(32.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) activeColor else TextStarlight,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MacroTelemetryStrip(
    kcal: Int,
    proteinG: Int,
    carbsG: Int,
    fatG: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianGlass)
            .border(0.85.dp, MinimalHairline, RoundedCornerShape(12.dp))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        MacroStatPill("KCAL", "$kcal", TextMoonlight)
        MacroStatPill("PROT", "${proteinG}g", DoomEmerald)
        MacroStatPill("CARBOS", "${carbsG}g", ArcReactorCyan)
        MacroStatPill("GRASAS", "${fatG}g", StarkGold)
    }
}

@Composable
private fun HudSelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) ArcReactorCyan.copy(alpha = 0.16f) else ObsidianGlass,
        border = BorderStroke(
            0.85.dp,
            if (selected) ArcReactorCyan.copy(alpha = 0.55f) else MinimalHairline
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) ArcReactorCyan else TextStarlight,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun MealTypeSelectorRow(
    selectedMeal: MealType,
    onSelect: (MealType) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        MealType.entries.forEach { meal ->
            HudSelectableChip(
                label = meal.labelEs,
                selected = selectedMeal == meal,
                onClick = { onSelect(meal) }
            )
        }
    }
}

@Composable
private fun hudTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ArcReactorCyan,
    unfocusedBorderColor = MinimalHairline,
    focusedTextColor = TextMoonlight,
    unfocusedTextColor = TextMoonlight,
    focusedLabelColor = ArcReactorCyan,
    unfocusedLabelColor = TextMutedSlate,
    cursorColor = ArcReactorCyan,
    focusedContainerColor = ObsidianGlass,
    unfocusedContainerColor = ObsidianGlass
)

@Composable
fun NutriScoreBadge(grade: String) {
    val bgColor = when (grade.uppercase(Locale.ROOT)) {
        "A" -> Color(0xFF038141)
        "B" -> Color(0xFF85BB2F)
        "C" -> Color(0xFFFECB02)
        "D" -> Color(0xFFEE8100)
        else -> Color(0xFFE63E11)
    }
    val textColor = if (grade.uppercase(Locale.ROOT) == "C") Color.Black else Color.White
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = "Nutri-Score ${grade.uppercase(Locale.ROOT)}",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
            color = textColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun MacroStatPill(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp
            ),
            color = TextMutedSlate
        )
    }
}

@Composable
private fun EditMealLogDialog(
    entry: NutritionMealLogEntity,
    onDismiss: () -> Unit,
    onSave: (NutritionMealLogEntity) -> Unit,
    onDuplicate: (MealType) -> Unit,
    onDelete: () -> Unit
) {
    var selectedMeal by remember(entry.id) { mutableStateOf(MealType.fromName(entry.mealType)) }
    var foodName by remember(entry.id) { mutableStateOf(entry.foodName) }
    var grams by remember(entry.id) { mutableStateOf(entry.servingGrams.toString()) }
    var calories by remember(entry.id) { mutableStateOf(entry.calories.toString()) }
    var protein by remember(entry.id) { mutableStateOf(entry.proteinG.toString()) }
    var carbs by remember(entry.id) { mutableStateOf(entry.carbsG.toString()) }
    var fat by remember(entry.id) { mutableStateOf(entry.fatG.toString()) }

    fun applyAutoRescale(rawGramsText: String) {
        val cleaned = rawGramsText.filter { it.isDigit() }.take(4)
        grams = cleaned
        val newG = cleaned.toIntOrNull() ?: return
        val scaled = NutritionDomainHelper.rescaleMealLogForGrams(entry, newG)
        calories = scaled.calories.toString()
        protein = scaled.proteinG.toString()
        carbs = scaled.carbsG.toString()
        fat = scaled.fatG.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Editar alimento",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                MealTypeSelectorRow(
                    selectedMeal = selectedMeal,
                    onSelect = { selectedMeal = it }
                )
                OutlinedTextField(
                    value = foodName,
                    onValueChange = { foodName = it },
                    label = { Text("Alimento") },
                    singleLine = true,
                    colors = hudTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.5 to "0.5×", 1.0 to "1×", 1.5 to "1.5×", 2.0 to "2×").forEach { (mult, label) ->
                        val targetG = (entry.servingGrams * mult).roundToInt().coerceAtLeast(1)
                        HudSelectableChip(
                            label = label,
                            selected = grams == targetG.toString(),
                            onClick = { applyAutoRescale(targetG.toString()) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { applyAutoRescale(it) },
                        label = { Text("Gramos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Prot (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Carbos (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Grasa (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDuplicate(selectedMeal) },
                        border = BorderStroke(0.85.dp, MinimalHairline),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = ArcReactorCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Duplicar", style = MaterialTheme.typography.labelSmall, color = TextStarlight)
                    }
                    OutlinedButton(
                        onClick = onDelete,
                        border = BorderStroke(0.85.dp, StarkCrimson.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            tint = StarkCrimson,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Eliminar", style = MaterialTheme.typography.labelSmall, color = StarkCrimson)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        entry.copy(
                            mealType = selectedMeal.name,
                            foodName = foodName.ifBlank { entry.foodName },
                            servingGrams = grams.toIntOrNull() ?: entry.servingGrams,
                            calories = calories.toIntOrNull() ?: entry.calories,
                            proteinG = protein.toIntOrNull() ?: entry.proteinG,
                            carbsG = carbs.toIntOrNull() ?: entry.carbsG,
                            fatG = fat.toIntOrNull() ?: entry.fatG
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = NightBgDeep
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
private fun ManualFoodEntryDialog(
    initialMealType: MealType,
    onDismiss: () -> Unit,
    onConfirm: (MealType, String, Int, Int, Int, Int, Int) -> Unit
) {
    var selectedMeal by remember { mutableStateOf(initialMealType) }
    var foodName by remember { mutableStateOf("") }
    var grams by remember { mutableStateOf("150") }
    var calories by remember { mutableStateOf("250") }
    var protein by remember { mutableStateOf("20") }
    var carbs by remember { mutableStateOf("25") }
    var fat by remember { mutableStateOf("8") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = { Text("Añadir alimento manual", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MealTypeSelectorRow(
                    selectedMeal = selectedMeal,
                    onSelect = { selectedMeal = it }
                )
                OutlinedTextField(
                    value = foodName,
                    onValueChange = { foodName = it },
                    label = { Text("Alimento (ej: Tortilla francesa)") },
                    singleLine = true,
                    colors = hudTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Gramos") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Prot (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Carbos (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Grasa (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = hudTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        selectedMeal,
                        foodName.ifBlank { "Alimento manual" },
                        grams.toIntOrNull() ?: 100,
                        calories.toIntOrNull() ?: 0,
                        protein.toIntOrNull() ?: 0,
                        carbs.toIntOrNull() ?: 0,
                        fat.toIntOrNull() ?: 0
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = NightBgDeep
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
private fun WeightUpdateDialog(
    currentWeight: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var weightInput by remember {
        mutableStateOf(String.format(Locale.US, "%.1f", currentWeight))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = { Text("Registrar peso del día", fontWeight = FontWeight.Bold) },
        text = {
            OutlinedTextField(
                value = weightInput,
                onValueChange = { weightInput = it },
                label = { Text("Peso corporal (kg)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                colors = hudTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = weightInput.replace(',', '.').toDoubleOrNull()
                    if (parsed != null && parsed > 25.0) {
                        onConfirm(parsed)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = NightBgDeep
                )
            ) {
                Text("Actualizar", fontWeight = FontWeight.Bold)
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
private fun GeminiApiKeyDialog(
    currentKey: String,
    isTesting: Boolean,
    testMessage: String?,
    testSuccess: Boolean?,
    onTestKey: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var keyInput by remember(currentKey) { mutableStateOf(currentKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = { Text("Google AI Studio (Gemini API Key)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Introduce tu API Key de Google AI Studio (aistudio.google.com). Nexus usa Gemini 3.5 Flash-Lite / 4 Hydrogen y detecta automáticamente los modelos activos en tu clave. Se guarda cifrada solo en tu dispositivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("Gemini API Key (AIza...)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = hudTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = { onTestKey(keyInput) },
                    enabled = !isTesting && keyInput.isNotBlank(),
                    border = BorderStroke(0.85.dp, ArcReactorCyan.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = ArcReactorCyan
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Probando conexión…", color = ArcReactorCyan)
                    } else {
                        Text("Probar conexión con Gemini", color = ArcReactorCyan, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (!testMessage.isNullOrBlank()) {
                    val bannerColor = when (testSuccess) {
                        true -> DoomEmerald
                        false -> StarkCrimson
                        null -> ArcReactorCyan
                    }
                    Surface(
                        color = bannerColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.85.dp, bannerColor.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = testMessage,
                            style = MaterialTheme.typography.labelSmall,
                            color = bannerColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(keyInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcReactorCyan,
                    contentColor = NightBgDeep
                )
            ) {
                Text("Guardar clave", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextStarlight)
            }
        }
    )
}

@Composable
private fun NutritionBackupDialog(
    mealCount: Int,
    onDismiss: () -> Unit,
    onExportClick: () -> Unit,
    onImportClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = { Text("Backup JSON de Nutrición", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exporta o restaura tus registros de comidas ($mealCount guardados), métricas de agua y perfil de macros en formato JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                Button(
                    onClick = onExportClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcReactorCyan,
                        contentColor = NightBgDeep
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Exportar JSON", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onImportClick,
                    border = BorderStroke(0.85.dp, MinimalHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Importar JSON", color = TextStarlight)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = TextStarlight)
            }
        }
    )
}

@Composable
private fun CameraAiPlatePreview(
    torchEnabled: Boolean,
    onCameraReady: (ImageCapture, PreviewView) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(torchEnabled, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProviderRef?.unbindAll() }
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val provider = cameraProviderFuture.get()
                    cameraProviderRef = provider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageCapture = ImageCapture.Builder()
                        .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                        .build()
                    provider.unbindAll()
                    boundCamera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture
                    )
                    onCameraReady(imageCapture, previewView)
                } catch (e: Exception) {
                    Log.e("NutritionAiCam", "CameraX bind failed", e)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

private fun captureSharpPlateBitmap(
    context: Context,
    imageCapture: ImageCapture?,
    previewView: PreviewView?,
    executor: Executor,
    onResult: (Bitmap?) -> Unit
) {
    val mainExecutor = ContextCompat.getMainExecutor(context)
    if (imageCapture == null) {
        onResult(previewView?.bitmap?.let { normalizeCapturedBitmap(it, 0) })
        return
    }
    try {
        imageCapture.takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    val processed = try {
                        val raw = image.toBitmap()
                        normalizeCapturedBitmap(raw, image.imageInfo.rotationDegrees)
                    } catch (_: Exception) {
                        null
                    } finally {
                        image.close()
                    }
                    mainExecutor.execute {
                        onResult(processed ?: previewView?.bitmap)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    mainExecutor.execute {
                        onResult(previewView?.bitmap?.let { normalizeCapturedBitmap(it, 0) })
                    }
                }
            }
        )
    } catch (_: Exception) {
        mainExecutor.execute {
            onResult(previewView?.bitmap?.let { normalizeCapturedBitmap(it, 0) })
        }
    }
}

private fun normalizeCapturedBitmap(raw: Bitmap, rotationDegrees: Int): Bitmap {
    val rotated = if (rotationDegrees != 0) {
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    } else {
        raw
    }
    val maxDim = maxOf(rotated.width, rotated.height)
    if (maxDim <= 1600) return rotated
    val scale = 1600f / maxDim.toFloat()
    val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
    val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
}

private fun formatKgEs(value: Double): String =
    String.format(Locale.US, "%.1f", value).replace('.', ',')

private fun formatEsThousands(value: Int): String =
    String.format(Locale.forLanguageTag("es-ES"), "%,d", value)

private fun decodeUriToMutableBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = true
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
    } catch (_: Exception) {
        null
    }
}

@Composable
private fun CameraBarcodePreview(
    torchEnabled: Boolean,
    onBarcodeDetected: (String) -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var cameraProviderRef by remember { mutableStateOf<ProcessCameraProvider?>(null) }

    LaunchedEffect(torchEnabled, boundCamera) {
        val cam = boundCamera ?: return@LaunchedEffect
        if (cam.cameraInfo.hasFlashUnit()) {
            runCatching { cam.cameraControl.enableTorch(torchEnabled) }
        }
    }

    val mlKitScanner = remember {
        val options = BarcodeScannerOptions.Builder()
            .setBarcodeFormats(
                Barcode.FORMAT_EAN_13,
                Barcode.FORMAT_EAN_8,
                Barcode.FORMAT_UPC_A,
                Barcode.FORMAT_UPC_E,
                Barcode.FORMAT_QR_CODE,
                Barcode.FORMAT_CODE_128,
                Barcode.FORMAT_DATA_MATRIX
            )
            .build()
        BarcodeScanning.getClient(options)
    }

    val zxingReader = remember {
        MultiFormatReader().apply {
            val hints = EnumMap<DecodeHintType, Any>(DecodeHintType::class.java)
            hints[DecodeHintType.POSSIBLE_FORMATS] = listOf(
                BarcodeFormat.EAN_13,
                BarcodeFormat.EAN_8,
                BarcodeFormat.UPC_A,
                BarcodeFormat.UPC_E,
                BarcodeFormat.QR_CODE,
                BarcodeFormat.CODE_128
            )
            hints[DecodeHintType.TRY_HARDER] = java.lang.Boolean.TRUE
            setHints(hints)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { boundCamera?.cameraControl?.enableTorch(false) }
            runCatching { cameraProviderRef?.unbindAll() }
            runCatching { mlKitScanner.close() }
            cameraExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                try {
                    val cameraProvider = cameraProviderFuture.get()
                    cameraProviderRef = cameraProvider
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                        .also { analysis ->
                            analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                                decodeBarcodeFromImageProxy(
                                    imageProxy = imageProxy,
                                    mlKitScanner = mlKitScanner,
                                    zxingReader = zxingReader
                                ) { detectedCode ->
                                    previewView.post {
                                        onBarcodeDetected(detectedCode)
                                    }
                                }
                            }
                        }

                    cameraProvider.unbindAll()
                    boundCamera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                } catch (e: Exception) {
                    Log.e("NutritionScanner", "Camera bind failed", e)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@androidx.annotation.OptIn(ExperimentalGetImage::class)
private fun decodeBarcodeFromImageProxy(
    imageProxy: ImageProxy,
    mlKitScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    zxingReader: MultiFormatReader,
    onFound: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage != null) {
        try {
            val inputImage = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees
            )
            mlKitScanner.process(inputImage)
                .addOnSuccessListener { barcodes ->
                    val match = barcodes.firstOrNull { !it.rawValue.isNullOrBlank() }?.rawValue
                    if (!match.isNullOrBlank()) {
                        onFound(match)
                    } else {
                        tryZxingFallback(imageProxy, zxingReader, onFound)
                    }
                }
                .addOnFailureListener {
                    tryZxingFallback(imageProxy, zxingReader, onFound)
                }
                .addOnCompleteListener {
                    imageProxy.close()
                }
            return
        } catch (_: Exception) {
            // Fall through to ZXing fallback
        }
    }

    try {
        tryZxingFallback(imageProxy, zxingReader, onFound)
    } finally {
        imageProxy.close()
    }
}

private fun tryZxingFallback(
    imageProxy: ImageProxy,
    reader: MultiFormatReader,
    onFound: (String) -> Unit
) {
    try {
        val plane = imageProxy.planes.firstOrNull() ?: return
        val buffer = plane.buffer
        buffer.rewind()
        val rowStride = plane.rowStride
        val width = imageProxy.width
        val height = imageProxy.height
        val raw = ByteArray(buffer.remaining())
        buffer.get(raw)

        val yData = ByteArray(width * height)
        for (row in 0 until height) {
            val srcOffset = row * rowStride
            if (srcOffset + width <= raw.size) {
                System.arraycopy(raw, srcOffset, yData, row * width, width)
            }
        }

        val source1 = PlanarYUVLuminanceSource(yData, width, height, 0, 0, width, height, false)
        val text1 = runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(source1))).text }.getOrNull()
        reader.reset()
        if (!text1.isNullOrBlank()) {
            onFound(text1)
            return
        }

        val rotated = ByteArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                rotated[x * height + (height - y - 1)] = yData[y * width + x]
            }
        }
        val source2 = PlanarYUVLuminanceSource(rotated, height, width, 0, 0, height, width, false)
        val text2 = runCatching { reader.decodeWithState(BinaryBitmap(HybridBinarizer(source2))).text }.getOrNull()
        reader.reset()
        if (!text2.isNullOrBlank()) {
            onFound(text2)
        }
    } catch (_: Exception) {
        // Ignorar frame sin código
    } finally {
        reader.reset()
    }
}
