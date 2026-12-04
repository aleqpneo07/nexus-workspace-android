package dev.quintero.nexus.feature.nutrition

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.core.util.DateTimeHelper
import dev.quintero.nexus.sync.MisCosasCloudSyncManager
import dev.quintero.nexus.sync.SyncModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

enum class NutritionTab(val labelEs: String) {
    TODAY("Diario"),
    AI_PHOTO("Foto IA"),
    SCANNER("Escáner"),
    GOALS("Metas")
}

sealed interface ScannerUiState {
    data object Idle : ScannerUiState
    data class Loading(val statusMessage: String) : ScannerUiState
    data class ProductFound(val product: ScannedProductInfo) : ScannerUiState
    data class SearchResults(val query: String, val products: List<ScannedProductInfo>) : ScannerUiState
    data class Error(val message: String) : ScannerUiState
}

sealed interface PlateAiUiState {
    data object Idle : PlateAiUiState
    data class Analyzing(val bitmap: Bitmap?, val hint: String) : PlateAiUiState
    data class Analyzed(val bitmap: Bitmap?, val result: AiPlateAnalysisResult) : PlateAiUiState
    data class Error(val message: String, val bitmap: Bitmap? = null) : PlateAiUiState
}

data class NutritionUiState(
    val isLoading: Boolean = true,
    val activeTab: NutritionTab = NutritionTab.TODAY,
    val selectedDateIso: String = DateTimeHelper.todayIso(),
    val todayIso: String = DateTimeHelper.todayIso(),
    val defaultTargetMealType: MealType = MealType.LUNCH,
    val profile: NutritionProfileEntity = NutritionProfileEntity(),
    val todayMeals: List<NutritionMealLogEntity> = emptyList(),
    val todayMetric: NutritionDailyMetricEntity = NutritionDailyMetricEntity(dateIso = DateTimeHelper.todayIso()),
    val selectedDateMeals: List<NutritionMealLogEntity> = emptyList(),
    val selectedDateMetric: NutritionDailyMetricEntity = NutritionDailyMetricEntity(dateIso = DateTimeHelper.todayIso()),
    val recentMetrics: List<NutritionDailyMetricEntity> = emptyList(),
    val allMealLogs: List<NutritionMealLogEntity> = emptyList(),
    val allDailyMetrics: List<NutritionDailyMetricEntity> = emptyList(),
    val scannerState: ScannerUiState = ScannerUiState.Idle,
    val plateAiState: PlateAiUiState = PlateAiUiState.Idle,
    val geminiApiKey: String = "",
    val isApiKeyDialogOpen: Boolean = false,
    val isTestingApiKey: Boolean = false,
    val apiKeyTestMessage: String? = null,
    val apiKeyTestSuccess: Boolean? = null,
    val isBackupDialogOpen: Boolean = false,
    val manualEntryMealType: MealType? = null,
    val editingMealLog: NutritionMealLogEntity? = null,
    val toastMessage: String? = null,
    val toastPositive: Boolean = true
) {
    val todayConsumedKcal: Int
        get() = todayMeals.sumOf { it.calories }

    val todayConsumedProteinG: Int
        get() = todayMeals.sumOf { it.proteinG }

    val selectedConsumedKcal: Int
        get() = selectedDateMeals.sumOf { it.calories }

    val selectedConsumedProteinG: Int
        get() = selectedDateMeals.sumOf { it.proteinG }

    val selectedConsumedCarbsG: Int
        get() = selectedDateMeals.sumOf { it.carbsG }

    val selectedConsumedFatG: Int
        get() = selectedDateMeals.sumOf { it.fatG }

    val recentUniqueFoods: List<NutritionMealLogEntity>
        get() = NutritionDomainHelper.extractRecentUniqueFoods(allMealLogs, limit = 8)

    val recentAiPlates: List<NutritionMealLogEntity>
        get() = NutritionDomainHelper.extractRecentAiPlates(allMealLogs, limit = 5)

    val recentScannedFoods: List<NutritionMealLogEntity>
        get() = NutritionDomainHelper.extractRecentScannedBarcodes(allMealLogs, limit = 6)

    val previousDayMeals: List<NutritionMealLogEntity>
        get() {
            val prevIso = DateTimeHelper.addDaysToIso(selectedDateIso, -1)
            return allMealLogs.filter { it.dateIso == prevIso }
        }

    val previousLoggedWeightKg: Double?
        get() = allDailyMetrics.firstOrNull {
            it.dateIso < selectedDateIso && it.loggedWeightKg != null
        }?.loggedWeightKg
}

class NutritionViewModel(application: Application) : AndroidViewModel(application) {

    private val db = NexusDatabase.getInstance(application)
    private val repository = NutritionRepository(application, db.nutritionDao())
    private val syncManager = MisCosasCloudSyncManager.getInstance(application)
    private val openFoodFactsClient = OpenFoodFactsClient()
    private val plateAiAnalyzer = GeminiPlateAiAnalyzer()

    private val _uiState = MutableStateFlow(
        NutritionUiState(geminiApiKey = repository.getGeminiApiKey())
    )
    val uiState: StateFlow<NutritionUiState> = _uiState.asStateFlow()

    private val selectedDateFlow = MutableStateFlow(DateTimeHelper.todayIso())
    private val todayIsoFlow = MutableStateFlow(DateTimeHelper.todayIso())
    private var lastScannedRawCode: String? = null
    private var toastJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureSeededIfEmpty()
        }

        viewModelScope.launch {
            combine(
                repository.profileFlow,
                repository.allMealLogsFlow,
                repository.allDailyMetricsFlow,
                selectedDateFlow,
                todayIsoFlow
            ) { profileOrNull, mealLogs, dailyMetrics, selectedDate, todayDate ->
                val profile = profileOrNull ?: NutritionProfileEntity()
                val mealsForSelected = mealLogs.filter { it.dateIso == selectedDate }
                val mealsForToday = mealLogs.filter { it.dateIso == todayDate }
                val metricForSelected = dailyMetrics.firstOrNull { it.dateIso == selectedDate }
                    ?: NutritionDailyMetricEntity(
                        dateIso = selectedDate,
                        waterMl = 0,
                        loggedWeightKg = profile.weightKg
                    )
                val metricForToday = dailyMetrics.firstOrNull { it.dateIso == todayDate }
                    ?: NutritionDailyMetricEntity(
                        dateIso = todayDate,
                        waterMl = 0,
                        loggedWeightKg = profile.weightKg
                    )

                _uiState.value.copy(
                    isLoading = false,
                    selectedDateIso = selectedDate,
                    todayIso = todayDate,
                    profile = profile,
                    todayMeals = mealsForToday,
                    todayMetric = metricForToday,
                    selectedDateMeals = mealsForSelected,
                    selectedDateMetric = metricForSelected,
                    recentMetrics = dailyMetrics.take(14),
                    allMealLogs = mealLogs,
                    allDailyMetrics = dailyMetrics
                )
            }.collect { combinedState ->
                _uiState.value = combinedState
            }
        }
    }

    fun refreshTodayDateIfNeeded() {
        val current = DateTimeHelper.todayIso()
        if (todayIsoFlow.value != current) {
            val wasOnToday = selectedDateFlow.value == todayIsoFlow.value
            todayIsoFlow.value = current
            if (wasOnToday) {
                selectedDateFlow.value = current
            }
        }
    }

    fun selectTab(tab: NutritionTab, targetMeal: MealType? = null) {
        if (tab == NutritionTab.SCANNER) {
            lastScannedRawCode = null
        }
        _uiState.update {
            it.copy(
                activeTab = tab,
                defaultTargetMealType = targetMeal ?: it.defaultTargetMealType
            )
        }
    }

    fun shiftSelectedDate(daysDelta: Int) {
        val nextDate = DateTimeHelper.addDaysToIso(selectedDateFlow.value, daysDelta)
        selectedDateFlow.value = nextDate
    }

    fun selectToday() {
        val today = DateTimeHelper.todayIso()
        todayIsoFlow.value = today
        selectedDateFlow.value = today
    }

    fun openManualEntryDialog(mealType: MealType) {
        _uiState.update { it.copy(manualEntryMealType = mealType) }
    }

    fun dismissManualEntryDialog() {
        _uiState.update { it.copy(manualEntryMealType = null) }
    }

    fun openEditMealDialog(entry: NutritionMealLogEntity) {
        _uiState.update { it.copy(editingMealLog = entry) }
    }

    fun dismissEditMealDialog() {
        _uiState.update { it.copy(editingMealLog = null) }
    }

    fun openApiKeyDialog() {
        _uiState.update {
            it.copy(
                isApiKeyDialogOpen = true,
                geminiApiKey = repository.getGeminiApiKey(),
                isTestingApiKey = false,
                apiKeyTestMessage = null,
                apiKeyTestSuccess = null
            )
        }
    }

    fun dismissApiKeyDialog() {
        _uiState.update {
            it.copy(
                isApiKeyDialogOpen = false,
                isTestingApiKey = false,
                apiKeyTestMessage = null,
                apiKeyTestSuccess = null
            )
        }
    }

    fun testGeminiApiKey(candidateKey: String) {
        val cleaned = candidateKey.trim().removeSurrounding("\"").removeSurrounding("'").filterNot { it.isWhitespace() }
        if (cleaned.isEmpty()) {
            _uiState.update {
                it.copy(
                    isTestingApiKey = false,
                    apiKeyTestSuccess = false,
                    apiKeyTestMessage = "Pega tu API Key de Google AI Studio (AIza...) antes de probar."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isTestingApiKey = true,
                    apiKeyTestMessage = "Probando conexión con Gemini API...",
                    apiKeyTestSuccess = null
                )
            }
            val result = plateAiAnalyzer.testGeminiApiKey(cleaned)
            result.fold(
                onSuccess = { msg ->
                    _uiState.update {
                        it.copy(
                            isTestingApiKey = false,
                            apiKeyTestSuccess = true,
                            apiKeyTestMessage = msg
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isTestingApiKey = false,
                            apiKeyTestSuccess = false,
                            apiKeyTestMessage = err.localizedMessage ?: "No se pudo validar la API Key"
                        )
                    }
                }
            )
        }
    }

    fun saveGeminiApiKey(newKey: String) {
        val cleaned = newKey.trim().removeSurrounding("\"").removeSurrounding("'").filterNot { it.isWhitespace() }
        repository.saveGeminiApiKey(cleaned)
        _uiState.update {
            it.copy(
                geminiApiKey = cleaned,
                isApiKeyDialogOpen = false,
                isTestingApiKey = false,
                apiKeyTestMessage = null,
                apiKeyTestSuccess = null
            )
        }
        if (cleaned.isNotEmpty()) {
            showToast("API Key de Gemini guardada en este dispositivo")
        } else {
            showToast("Modo estimación inteligente local activado")
        }
    }

    fun openBackupDialog() {
        _uiState.update { it.copy(isBackupDialogOpen = true) }
    }

    fun dismissBackupDialog() {
        _uiState.update { it.copy(isBackupDialogOpen = false) }
    }

    fun buildExportJson(): String {
        val st = _uiState.value
        return repository.exportBackupJson(
            profile = st.profile,
            mealLogs = st.allMealLogs,
            dailyMetrics = st.allDailyMetrics
        )
    }

    fun importBackupJson(rawJson: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val res = repository.importBackupJson(rawJson)
            withContext(Dispatchers.Main) {
                res.onSuccess { count ->
                    syncManager.notifyLocalMutation(SyncModule.NUTRICION)
                    _uiState.update { it.copy(isBackupDialogOpen = false) }
                    showToast("Backup restaurado ($count registros)")
                }.onFailure { err ->
                    showToast(err.message ?: "Error al importar JSON", positive = false)
                }
            }
        }
    }

    fun logFoodItem(
        mealType: MealType,
        foodName: String,
        brandOrSource: String,
        servingGrams: Int,
        calories: Int,
        proteinG: Int,
        carbsG: Int,
        fatG: Int,
        barcode: String = "",
        ingredientsSummary: String = "",
        nutriScore: String = "",
        returnToTodayTab: Boolean = true
    ) {
        val dateIso = selectedDateFlow.value
        val entry = NutritionMealLogEntity(
            id = "meal-$dateIso-${UUID.randomUUID().toString().take(8)}",
            dateIso = dateIso,
            mealType = mealType.name,
            foodName = foodName.trim().ifEmpty { "Alimento" },
            brandOrSource = brandOrSource.trim().ifEmpty { "Manual" },
            servingGrams = servingGrams.coerceIn(1, 5000),
            calories = calories.coerceIn(0, 10000),
            proteinG = proteinG.coerceIn(0, 1000),
            carbsG = carbsG.coerceIn(0, 1000),
            fatG = fatG.coerceIn(0, 1000),
            barcode = barcode.trim(),
            ingredientsSummary = ingredientsSummary.trim(),
            nutriScore = nutriScore.trim(),
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveMealLog(entry)
            syncManager.notifyLocalMutation(SyncModule.NUTRICION)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        activeTab = if (returnToTodayTab) NutritionTab.TODAY else it.activeTab,
                        manualEntryMealType = null
                    )
                }
                showToast("Añadido a ${mealType.labelEs}: ${entry.foodName} (${entry.calories} kcal)")
            }
        }
    }

    fun deleteMealLog(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteMealLog(id)
            syncManager.markNutritionMealDeleted(id)
            withContext(Dispatchers.Main) {
                _uiState.update {
                    if (it.editingMealLog?.id == id) it.copy(editingMealLog = null) else it
                }
                showToast("Alimento eliminado")
            }
        }
    }

    fun updateMealLog(updated: NutritionMealLogEntity) {
        val sanitized = updated.copy(
            foodName = updated.foodName.trim().ifEmpty { "Alimento" },
            brandOrSource = updated.brandOrSource.trim().ifEmpty { "Manual" },
            servingGrams = updated.servingGrams.coerceIn(1, 5000),
            calories = updated.calories.coerceIn(0, 10000),
            proteinG = updated.proteinG.coerceIn(0, 1000),
            carbsG = updated.carbsG.coerceIn(0, 1000),
            fatG = updated.fatG.coerceIn(0, 1000),
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveMealLog(sanitized)
            syncManager.notifyLocalMutation(SyncModule.NUTRICION)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(editingMealLog = null) }
                showToast("Actualizado: ${sanitized.foodName} (${sanitized.servingGrams} g)")
            }
        }
    }

    fun duplicateMealLogToSelectedDate(
        source: NutritionMealLogEntity,
        targetMealType: MealType? = null,
        returnToTodayTab: Boolean = false
    ) {
        val resolvedMeal = targetMealType ?: MealType.fromName(source.mealType)
        _uiState.update { it.copy(editingMealLog = null) }
        logFoodItem(
            mealType = resolvedMeal,
            foodName = source.foodName,
            brandOrSource = source.brandOrSource,
            servingGrams = source.servingGrams,
            calories = source.calories,
            proteinG = source.proteinG,
            carbsG = source.carbsG,
            fatG = source.fatG,
            barcode = source.barcode,
            ingredientsSummary = source.ingredientsSummary,
            nutriScore = source.nutriScore,
            returnToTodayTab = returnToTodayTab
        )
    }

    fun repeatPreviousDayMeals() {
        val targetDate = selectedDateFlow.value
        val prevDate = DateTimeHelper.addDaysToIso(targetDate, -1)
        val prevMeals = _uiState.value.allMealLogs.filter { it.dateIso == prevDate }
        if (prevMeals.isEmpty()) {
            showToast("No hay comidas registradas el día anterior", positive = false)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val baseTime = System.currentTimeMillis()
            prevMeals.forEachIndexed { idx, src ->
                val cloned = src.copy(
                    id = "meal-$targetDate-${UUID.randomUUID().toString().take(8)}",
                    dateIso = targetDate,
                    updatedAtMillis = baseTime + idx
                )
                repository.saveMealLog(cloned)
            }
            syncManager.notifyLocalMutation(SyncModule.NUTRICION)
            withContext(Dispatchers.Main) {
                showToast("Copiadas ${prevMeals.size} comidas del día anterior")
            }
        }
    }

    fun addWaterMl(deltaMl: Int) {
        val st = _uiState.value
        val curr = st.selectedDateMetric
        val newWater = (curr.waterMl + deltaMl).coerceIn(0, 15000)
        val updated = curr.copy(
            waterMl = newWater,
            loggedWeightKg = curr.loggedWeightKg ?: st.profile.weightKg,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDailyMetric(updated)
            syncManager.notifyLocalMutation(SyncModule.NUTRICION)
        }
    }

    fun updateLoggedWeight(newWeightKg: Double) {
        val st = _uiState.value
        val clamped = newWeightKg.coerceIn(30.0, 260.0)
        val curr = st.selectedDateMetric
        val updatedMetric = curr.copy(
            loggedWeightKg = clamped,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveDailyMetric(updatedMetric)
            syncManager.notifyLocalMutation(SyncModule.NUTRICION)
            withContext(Dispatchers.Main) {
                showToast("Peso del día registrado: ${String.format(Locale.US, "%.1f", clamped).replace('.', ',')} kg")
            }
        }
    }

    fun recalculateAndSaveProfile(
        weightKg: Double,
        targetWeightKg: Double,
        heightCm: Int,
        ageYears: Int,
        activity: NutritionActivityLevel,
        goal: NutritionGoalType,
        customDailyCalories: Int? = null
    ) {
        val calculated = NutritionDomainHelper.calculateTargets(
            weightKg = weightKg,
            targetWeightKg = targetWeightKg,
            heightCm = heightCm,
            ageYears = ageYears,
            activity = activity,
            goal = goal,
            customDailyCalories = customDailyCalories
        )
        viewModelScope.launch(Dispatchers.IO) {
            repository.saveProfile(calculated)
            syncManager.notifyLocalMutation(SyncModule.NUTRICION)
            withContext(Dispatchers.Main) {
                showToast("Metas actualizadas: ${calculated.dailyCalorieGoal} kcal/día (${goal.shortBadgeEs})")
            }
        }
    }

    fun lookupBarcode(rawBarcode: String) {
        val cleaned = rawBarcode.trim()
        if (cleaned.isEmpty()) {
            _uiState.update { it.copy(scannerState = ScannerUiState.Error("Introduce o escanea un código EAN / QR.")) }
            return
        }
        val curr = _uiState.value.scannerState
        if (curr is ScannerUiState.Loading) return
        if (cleaned == lastScannedRawCode && curr is ScannerUiState.ProductFound) return
        lastScannedRawCode = cleaned

        viewModelScope.launch {
            _uiState.update {
                it.copy(scannerState = ScannerUiState.Loading("Consultando código $cleaned en Open Food Facts..."))
            }
            val result = openFoodFactsClient.fetchProductByBarcode(cleaned)
            result.fold(
                onSuccess = { product ->
                    _uiState.update { it.copy(scannerState = ScannerUiState.ProductFound(product)) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            scannerState = ScannerUiState.Error(
                                error.localizedMessage ?: "No se encontró el código $cleaned"
                            )
                        )
                    }
                }
            )
        }
    }

    fun searchOpenFoodFactsByName(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update {
                it.copy(scannerState = ScannerUiState.Error("Escribe al menos 2 letras para buscar alimentos."))
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(scannerState = ScannerUiState.Loading("Buscando \"$trimmed\" en Open Food Facts..."))
            }
            val result = openFoodFactsClient.searchProductsByName(trimmed)
            result.fold(
                onSuccess = { list ->
                    if (list.isEmpty()) {
                        _uiState.update {
                            it.copy(scannerState = ScannerUiState.Error("Sin resultados para \"$trimmed\"."))
                        }
                    } else {
                        _uiState.update {
                            it.copy(scannerState = ScannerUiState.SearchResults(trimmed, list))
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            scannerState = ScannerUiState.Error(
                                error.localizedMessage ?: "Error al buscar en Open Food Facts"
                            )
                        )
                    }
                }
            )
        }
    }

    fun selectProductFromSearch(product: ScannedProductInfo) {
        lastScannedRawCode = product.barcode
        _uiState.update { it.copy(scannerState = ScannerUiState.ProductFound(product)) }
    }

    fun resetScannerState() {
        lastScannedRawCode = null
        _uiState.update { it.copy(scannerState = ScannerUiState.Idle) }
    }

    fun searchOrLookupSmart(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            _uiState.update {
                it.copy(scannerState = ScannerUiState.Error("Escribe un código EAN/QR o el nombre de un alimento."))
            }
            return
        }
        if (NutritionDomainHelper.looksLikeBarcodeOrQrPayload(trimmed)) {
            lookupBarcode(trimmed)
        } else {
            searchOpenFoodFactsByName(trimmed)
        }
    }

    fun analyzePlatePhoto(bitmap: Bitmap?, userHint: String = "") {
        viewModelScope.launch {
            _uiState.update {
                it.copy(plateAiState = PlateAiUiState.Analyzing(bitmap, userHint))
            }
            val apiKey = repository.getGeminiApiKey()
            val result = plateAiAnalyzer.analyzePlatePhoto(
                bitmap = bitmap,
                userHint = userHint,
                apiKey = apiKey
            )
            result.fold(
                onSuccess = { analysis ->
                    _uiState.update {
                        it.copy(plateAiState = PlateAiUiState.Analyzed(bitmap, analysis))
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            plateAiState = PlateAiUiState.Error(
                                message = error.localizedMessage ?: "Error al analizar el plato con IA",
                                bitmap = bitmap
                            )
                        )
                    }
                }
            )
        }
    }

    fun resetPlateAiState() {
        _uiState.update { it.copy(plateAiState = PlateAiUiState.Idle) }
    }

    fun showToast(message: String, positive: Boolean = true) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message, toastPositive = positive) }
        toastJob = viewModelScope.launch {
            delay(2800L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }
}
