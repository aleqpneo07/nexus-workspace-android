package dev.quintero.nexus.feature.finance

import android.app.DatePickerDialog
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.PieChartOutline
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.quintero.nexus.core.design.ConflictWarningRed
import dev.quintero.nexus.core.design.ElectricIndigoBright
import dev.quintero.nexus.core.design.EnfoqueCoralSoft
import dev.quintero.nexus.core.design.ExamLimeSoft
import dev.quintero.nexus.core.design.FinanceEmeraldContainer
import dev.quintero.nexus.core.design.FinanceEmeraldSoft
import dev.quintero.nexus.core.design.JetBrainsMonoFontFamily
import dev.quintero.nexus.core.design.MinimalHairline
import dev.quintero.nexus.core.design.MoonlightCyan
import dev.quintero.nexus.core.design.NexusKpiTile
import dev.quintero.nexus.core.design.NexusIcons
import dev.quintero.nexus.core.design.NexusModuleTopBar
import dev.quintero.nexus.core.design.NightBgDeep
import dev.quintero.nexus.core.design.NightCardElevated
import dev.quintero.nexus.core.design.NightCardSurface
import dev.quintero.nexus.core.design.NightGlassHighlight
import dev.quintero.nexus.core.design.NightSubtleElevated
import dev.quintero.nexus.core.design.NocturnalAmber
import dev.quintero.nexus.core.design.SyncSuccessGreen
import dev.quintero.nexus.core.design.TextMoonlight
import dev.quintero.nexus.core.design.TextMutedSlate
import dev.quintero.nexus.core.design.TextStarlight
import dev.quintero.nexus.core.design.VaultVioletSoft
import dev.quintero.nexus.core.design.WorkoutTealSoft
import dev.quintero.nexus.core.util.BackupShareHelper
import dev.quintero.nexus.core.util.DateTimeHelper
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.util.Locale

fun FinanceCategory.iconVector(): ImageVector = when (this) {
    FinanceCategory.SUPERMERCADO -> Icons.Outlined.ShoppingCart
    FinanceCategory.UNIVERSIDAD -> Icons.Outlined.School
    FinanceCategory.DEPORTE -> Icons.Outlined.FitnessCenter
    FinanceCategory.SUSCRIPCIONES -> Icons.Outlined.Autorenew
    FinanceCategory.TRANSPORTE -> Icons.Outlined.DirectionsCar
    FinanceCategory.OCIO -> Icons.Outlined.LocalCafe
    FinanceCategory.OTROS -> Icons.Outlined.ReceiptLong
}

fun FinanceCategory.accentColor(): Color = when (this) {
    FinanceCategory.SUPERMERCADO -> FinanceEmeraldSoft
    FinanceCategory.UNIVERSIDAD -> ElectricIndigoBright
    FinanceCategory.DEPORTE -> WorkoutTealSoft
    FinanceCategory.SUSCRIPCIONES -> VaultVioletSoft
    FinanceCategory.TRANSPORTE -> MoonlightCyan
    FinanceCategory.OCIO -> NocturnalAmber
    FinanceCategory.OTROS -> EnfoqueCoralSoft
}

@Composable
fun FinanceModuleScreen(
    viewModel: FinanceViewModel,
    onBackToHub: () -> Unit
) {
    BackHandler(enabled = true) {
        onBackToHub()
    }

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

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
            val json = viewModel.exportBackupJson()
            BackupShareHelper.writeJsonToUri(context, uri, json)
                .onSuccess {
                    viewModel.dismissBackupDialog()
                    viewModel.showToast("Backup financiero descargado")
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
                title = "Gastos y suscripciones",
                subtitle = "Control mensual, cuotas fijas y presupuesto",
                icon = NexusIcons.Finance,
                accentColor = FinanceEmeraldSoft,
                iconContainerColor = FinanceEmeraldContainer,
                onBackToHub = onBackToHub,
                backTestTag = "finance_back_to_hub",
                actions = {
                    Surface(
                        onClick = viewModel::openBudgetDialog,
                        shape = CircleShape,
                        color = NightCardSurface,
                        border = BorderStroke(1.dp, MinimalHairline),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Ajustar presupuesto mensual",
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

                    Surface(
                        onClick = {
                            if (state.activeTab == FinanceTab.SUBSCRIPTIONS) {
                                viewModel.openNewSubscriptionEditor()
                            } else {
                                viewModel.openNewExpenseEditor()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        color = FinanceEmeraldSoft,
                        modifier = Modifier.testTag("finance_add_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = Color(0xFF06160D),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (state.activeTab == FinanceTab.SUBSCRIPTIONS) "Cuota" else "Gasto",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF06160D)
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Month Switcher & Hero Budget Card
                item(key = "finance_hero") {
                    FinanceHeroBudgetCard(
                        state = state,
                        onPrevMonth = { viewModel.shiftMonth(-1) },
                        onNextMonth = { viewModel.shiftMonth(1) },
                        onResetCurrentMonth = viewModel::resetToCurrentMonth,
                        onOpenBudgetEditor = viewModel::openBudgetDialog
                    )
                }

                // 3 KPI Bento Strip
                item(key = "finance_kpis") {
                    val currency = state.profile.currencySymbol
                    val availColor = when {
                        state.remainingBudgetEuros < 0 -> ConflictWarningRed
                        state.budgetUsedPercent >= 80 -> NocturnalAmber
                        else -> FinanceEmeraldSoft
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NexusKpiTile(
                            label = "Gastos mes",
                            value = FinanceDomainHelper.formatEuros(state.variableMonthSpentEuros, currency),
                            subtitle = "${state.monthExpenses.size} movimientos",
                            accentColor = MoonlightCyan,
                            icon = Icons.Outlined.ReceiptLong,
                            onClick = { viewModel.selectTab(FinanceTab.EXPENSES) },
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "Cuotas fijas",
                            value = FinanceDomainHelper.formatEuros(state.fixedSubscriptionsMonthlyEuros, currency),
                            subtitle = "${state.activeSubscriptionsCount} activas",
                            accentColor = VaultVioletSoft,
                            icon = Icons.Outlined.Autorenew,
                            onClick = { viewModel.selectTab(FinanceTab.SUBSCRIPTIONS) },
                            modifier = Modifier.weight(1f)
                        )
                        NexusKpiTile(
                            label = "Disponible",
                            value = FinanceDomainHelper.formatEuros(state.remainingBudgetEuros, currency),
                            subtitle = "Meta ${state.profile.monthlyBudgetEuros.toInt()} $currency",
                            accentColor = availColor,
                            icon = Icons.Outlined.AccountBalanceWallet,
                            onClick = viewModel::openBudgetDialog,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Segmented Sub-Tab Selector
                item(key = "finance_tabs") {
                    FinanceSegmentedTabs(
                        activeTab = state.activeTab,
                        expensesCount = state.monthExpenses.size,
                        subscriptionsCount = state.subscriptions.size,
                        onSelectTab = viewModel::selectTab
                    )
                }

                when (state.activeTab) {
                    FinanceTab.EXPENSES -> {
                        item(key = "finance_cat_filter") {
                            FinanceCategoryFilterRow(
                                selected = state.selectedCategoryFilter,
                                onSelect = viewModel::selectCategoryFilter
                            )
                        }

                        if (state.visibleMonthExpenses.isEmpty()) {
                            item(key = "finance_empty_expenses") {
                                FinanceEmptyCard(
                                    title = "Sin gastos registrados en este mes",
                                    subtitle = "Pulsa + Gasto arriba a la derecha para anotar supermercado, universidad, deporte u otros movimientos.",
                                    actionLabel = "Registrar primer gasto",
                                    onAction = viewModel::openNewExpenseEditor
                                )
                            }
                        } else {
                            items(state.visibleMonthExpenses, key = { it.id }) { expense ->
                                FinanceExpenseRowCard(
                                    expense = expense,
                                    currencySymbol = state.profile.currencySymbol,
                                    onClick = { viewModel.openEditExpenseEditor(expense) }
                                )
                            }
                        }
                    }

                    FinanceTab.SUBSCRIPTIONS -> {
                        if (state.subscriptions.isEmpty()) {
                            item(key = "finance_empty_subs") {
                                FinanceEmptyCard(
                                    title = "No tienes suscripciones configuradas",
                                    subtitle = "Añade tu cuota de gimnasio, almacenamiento cloud o servicios mensuales/anuales para calcular tu impacto fijo.",
                                    actionLabel = "Añadir suscripción",
                                    onAction = viewModel::openNewSubscriptionEditor
                                )
                            }
                        } else {
                            items(state.subscriptions, key = { it.id }) { sub ->
                                FinanceSubscriptionCard(
                                    subscription = sub,
                                    todayIso = state.todayIso,
                                    currencySymbol = state.profile.currencySymbol,
                                    onToggleActive = { viewModel.toggleSubscriptionActive(sub) },
                                    onEdit = { viewModel.openEditSubscriptionEditor(sub) }
                                )
                            }
                        }
                    }

                    FinanceTab.BREAKDOWN -> {
                        item(key = "finance_breakdown_card") {
                            FinanceCategoryBreakdownCard(
                                summaries = state.categoryBreakdown,
                                totalCommittedEuros = state.totalCommittedMonthEuros,
                                currencySymbol = state.profile.currencySymbol
                            )
                        }
                    }
                }
            }

            // Toast Notification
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
                        if (state.toastPositive) FinanceEmeraldSoft.copy(alpha = 0.45f) else ConflictWarningRed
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

    if (state.expenseDraft != null) {
        ExpenseEditorSheet(
            draft = state.expenseDraft!!,
            onUpdate = viewModel::updateExpenseDraft,
            onSave = viewModel::saveExpenseDraft,
            onDelete = viewModel::deleteExpense,
            onDismiss = viewModel::dismissExpenseEditor
        )
    }

    if (state.subscriptionDraft != null) {
        SubscriptionEditorSheet(
            draft = state.subscriptionDraft!!,
            onUpdate = viewModel::updateSubscriptionDraft,
            onSave = viewModel::saveSubscriptionDraft,
            onDelete = viewModel::deleteSubscription,
            onDismiss = viewModel::dismissSubscriptionEditor
        )
    }

    if (state.showBudgetDialog) {
        MonthlyBudgetDialog(
            profile = state.profile,
            onDismiss = viewModel::dismissBudgetDialog,
            onSave = viewModel::saveMonthlyBudget
        )
    }

    if (state.showBackupDialog) {
        FinanceBackupDialog(
            expensesCount = state.allExpenses.size,
            subscriptionsCount = state.subscriptions.size,
            onDismiss = viewModel::dismissBackupDialog,
            onSaveFile = {
                val fileName = "nexus_finance_${DateTimeHelper.todayIso()}.json"
                saveDocumentLauncher.launch(fileName)
            },
            onShareFile = {
                val fileName = "nexus_finance_${DateTimeHelper.todayIso()}.json"
                BackupShareHelper.shareJsonFile(
                    context = context,
                    fileName = fileName,
                    jsonContent = viewModel.exportBackupJson(),
                    chooserTitle = "Compartir backup financiero",
                    subject = "Backup Nexus Finanzas"
                )
                viewModel.dismissBackupDialog()
            },
            onImportFile = {
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }
}

@Composable
private fun FinanceHeroBudgetCard(
    state: FinanceUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetCurrentMonth: () -> Unit,
    onOpenBudgetEditor: () -> Unit
) {
    val currency = state.profile.currencySymbol
    val isCurrentMonth = state.selectedYearMonth == state.todayIso.take(7)
    val barColor = when {
        state.remainingBudgetEuros < 0 -> ConflictWarningRed
        state.budgetUsedPercent >= 80 -> NocturnalAmber
        else -> FinanceEmeraldSoft
    }
    val progressFraction = (state.budgetUsedPercent / 100f).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = NightCardSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(barColor.copy(alpha = 0.35f), NightGlassHighlight, MinimalHairline)
            )
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Month Navigator Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = onPrevMonth,
                        shape = CircleShape,
                        color = NightBgDeep,
                        border = BorderStroke(1.dp, MinimalHairline),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Mes anterior",
                                tint = TextStarlight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = state.selectedMonthLabelEs,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight
                    )

                    Surface(
                        onClick = onNextMonth,
                        shape = CircleShape,
                        color = NightBgDeep,
                        border = BorderStroke(1.dp, MinimalHairline),
                        modifier = Modifier.size(30.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = "Mes siguiente",
                                tint = TextStarlight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (!isCurrentMonth) {
                        Surface(
                            onClick = onResetCurrentMonth,
                            shape = RoundedCornerShape(50),
                            color = FinanceEmeraldSoft.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, FinanceEmeraldSoft.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Actual",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = FinanceEmeraldSoft,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onOpenBudgetEditor,
                    shape = RoundedCornerShape(50),
                    color = NightSubtleElevated,
                    border = BorderStroke(1.dp, MinimalHairline)
                ) {
                    Text(
                        text = "Tope ${state.profile.monthlyBudgetEuros.toInt()} $currency",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextStarlight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Main numbers row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "TOTAL COMPROMETIDO (GASTOS + FIJOS)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = TextMutedSlate
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FinanceDomainHelper.formatEuros(state.totalCommittedMonthEuros, currency),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = TextMoonlight
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = barColor.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, barColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "${state.budgetUsedPercent}% usado",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = barColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Progress Bar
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
                        .fillMaxWidth(progressFraction)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(barColor.copy(alpha = 0.8f), barColor)
                            )
                        )
                )
            }
        }
    }
}

@Composable
private fun FinanceSegmentedTabs(
    activeTab: FinanceTab,
    expensesCount: Int,
    subscriptionsCount: Int,
    onSelectTab: (FinanceTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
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
            FinanceTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val label = when (tab) {
                    FinanceTab.EXPENSES -> "Gastos ($expensesCount)"
                    FinanceTab.SUBSCRIPTIONS -> "Fijos ($subscriptionsCount)"
                    FinanceTab.BREAKDOWN -> "Desglose"
                }
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) FinanceEmeraldSoft.copy(alpha = 0.18f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, FinanceEmeraldSoft.copy(alpha = 0.45f)) else null,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) FinanceEmeraldSoft else TextMutedSlate,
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
private fun FinanceCategoryFilterRow(
    selected: FinanceCategory?,
    onSelect: (FinanceCategory?) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelect(null) },
            label = { Text("Todas") },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = FinanceEmeraldSoft.copy(alpha = 0.18f),
                selectedLabelColor = FinanceEmeraldSoft,
                containerColor = NightCardSurface,
                labelColor = TextStarlight
            )
        )
        FinanceCategory.entries.forEach { cat ->
            val active = selected == cat
            val accent = cat.accentColor()
            FilterChip(
                selected = active,
                onClick = { onSelect(cat) },
                leadingIcon = {
                    Icon(
                        imageVector = cat.iconVector(),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                },
                label = { Text(cat.shortEs) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = accent.copy(alpha = 0.18f),
                    selectedLabelColor = accent,
                    selectedLeadingIconColor = accent,
                    containerColor = NightCardSurface,
                    labelColor = TextStarlight
                )
            )
        }
    }
}

@Composable
private fun FinanceExpenseRowCard(
    expense: FinanceExpenseEntity,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val category = FinanceCategory.fromName(expense.category)
    val accent = category.accentColor()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = NightCardSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.25f), MinimalHairline))
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.iconVector(),
                    contentDescription = category.labelEs,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = expense.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = TextMoonlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = category.shortEs,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                    Text("·", color = TextMutedSlate, style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = DateTimeHelper.formatShortDayMonthEs(expense.dateIso),
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextMutedSlate
                    )
                    if (expense.paymentMethod.isNotBlank()) {
                        Text("·", color = TextMutedSlate, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = expense.paymentMethod,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMutedSlate
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Text(
                text = "-" + FinanceDomainHelper.formatEuros(expense.amountEuros, currencySymbol),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = TextMoonlight
            )
        }
    }
}

@Composable
private fun FinanceSubscriptionCard(
    subscription: FinanceSubscriptionEntity,
    todayIso: String,
    currencySymbol: String,
    onToggleActive: () -> Unit,
    onEdit: () -> Unit
) {
    val category = FinanceCategory.fromName(subscription.category)
    val cycle = SubscriptionBillingCycle.fromName(subscription.billingCycle)
    val accent = if (subscription.isActive) category.accentColor() else TextMutedSlate
    val daysLeft = FinanceDomainHelper.daysUntilNextRenewal(todayIso, subscription.billingDayOfMonth)
    val renewalLabel = when {
        !subscription.isActive -> "Pausada"
        daysLeft == 0 -> "Se cobra HOY (Día ${subscription.billingDayOfMonth})"
        daysLeft == 1 -> "Mañana (Día ${subscription.billingDayOfMonth})"
        else -> "En ${daysLeft}d (Día ${subscription.billingDayOfMonth})"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NightCardSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(listOf(accent.copy(alpha = 0.28f), MinimalHairline))
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = category.iconVector(),
                    contentDescription = category.labelEs,
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = subscription.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (subscription.isActive) TextMoonlight else TextMutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = renewalLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = if (subscription.isActive && daysLeft <= 3) NocturnalAmber else TextMutedSlate
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FinanceDomainHelper.formatEuros(subscription.amountEuros, currencySymbol) + cycle.shortSuffix,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (subscription.isActive) accent else TextMutedSlate
                )
                if (cycle == SubscriptionBillingCycle.ANUAL && subscription.isActive) {
                    Text(
                        text = "≈ ${FinanceDomainHelper.formatEuros(FinanceDomainHelper.monthlyEquivalent(subscription), currencySymbol)}/mes",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextMutedSlate
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = subscription.isActive,
                onCheckedChange = { onToggleActive() },
                colors = SwitchDefaults.colors(checkedThumbColor = FinanceEmeraldSoft)
            )
        }
    }
}

@Composable
private fun FinanceCategoryBreakdownCard(
    summaries: List<CategorySpendSummary>,
    totalCommittedEuros: Double,
    currencySymbol: String
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NightCardSurface,
        border = BorderStroke(1.dp, MinimalHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PieChartOutline,
                        contentDescription = null,
                        tint = FinanceEmeraldSoft,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Distribución por categoría",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextMoonlight
                    )
                }
                Text(
                    text = FinanceDomainHelper.formatEuros(totalCommittedEuros, currencySymbol),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = FinanceEmeraldSoft
                )
            }

            if (summaries.isEmpty()) {
                Text(
                    text = "Aún no hay gastos ni suscripciones activas para desglosar en este mes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
            } else {
                summaries.forEach { item ->
                    val accent = item.category.accentColor()
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = item.category.iconVector(),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = item.category.labelEs,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = TextMoonlight
                                )
                            }
                            Text(
                                text = "${FinanceDomainHelper.formatEuros(item.amountEuros, currencySymbol)} (${item.sharePercent}%)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accent
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(NightBgDeep)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth((item.sharePercent / 100f).coerceIn(0.03f, 1f))
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(50))
                                    .background(accent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceEmptyCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = NightCardSurface,
        border = BorderStroke(1.dp, MinimalHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AccountBalanceWallet,
                contentDescription = null,
                tint = FinanceEmeraldSoft,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = TextMoonlight
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMutedSlate
            )
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceEmeraldSoft,
                    contentColor = Color(0xFF06160D)
                )
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ExpenseEditorSheet(
    draft: ExpenseEditorDraft,
    onUpdate: ((ExpenseEditorDraft) -> ExpenseEditorDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (draft.editingId == null) "Registrar gasto" else "Editar gasto",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextMoonlight
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FinanceCategory.entries.forEach { cat ->
                    val selected = draft.category == cat
                    val accent = cat.accentColor()
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(category = cat) } },
                        leadingIcon = {
                            Icon(
                                imageVector = cat.iconVector(),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(cat.shortEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            selectedLabelColor = accent,
                            selectedLeadingIconColor = accent,
                            containerColor = NightBgDeep,
                            labelColor = TextStarlight
                        )
                    )
                }
            }

            OutlinedTextField(
                value = draft.title,
                onValueChange = { v -> onUpdate { it.copy(title = v) } },
                label = { Text("Concepto (ej. Compra Mercadona, Guiones...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft.amountInput,
                    onValueChange = { v -> onUpdate { it.copy(amountInput = v) } },
                    label = { Text("Importe (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    onClick = {
                        val parsed = runCatching { LocalDate.parse(draft.dateIso) }.getOrElse { LocalDate.now() }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                val iso = String.format(Locale.US, "%04d-%02d-%02d", y, m + 1, d)
                                onUpdate { it.copy(dateIso = iso) }
                            },
                            parsed.year,
                            parsed.monthValue - 1,
                            parsed.dayOfMonth
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = NightBgDeep,
                    border = BorderStroke(1.dp, MinimalHairline),
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .padding(top = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = FinanceEmeraldSoft,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = draft.dateIso,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = TextMoonlight
                        )
                    }
                }
            }

            // Payment method quick chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Tarjeta", "Bizum", "Efectivo", "Domiciliado").forEach { method ->
                    val selected = draft.paymentMethod.equals(method, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(paymentMethod = method) } },
                        label = { Text(method) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinanceEmeraldSoft.copy(alpha = 0.2f),
                            selectedLabelColor = FinanceEmeraldSoft,
                            containerColor = NightBgDeep,
                            labelColor = TextStarlight
                        )
                    )
                }
            }

            OutlinedTextField(
                value = draft.notes,
                onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                label = { Text("Notas (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (draft.editingId != null) {
                    OutlinedButton(
                        onClick = { onDelete(draft.editingId) },
                        border = BorderStroke(1.dp, ConflictWarningRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ConflictWarningRed)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Eliminar")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = TextMutedSlate)
                }
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceEmeraldSoft,
                        contentColor = Color(0xFF06160D)
                    )
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubscriptionEditorSheet(
    draft: SubscriptionEditorDraft,
    onUpdate: ((SubscriptionEditorDraft) -> SubscriptionEditorDraft) -> Unit,
    onSave: () -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (draft.editingId == null) "Nueva suscripción o gasto fijo" else "Editar suscripción",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = TextMoonlight
            )

            OutlinedTextField(
                value = draft.name,
                onValueChange = { v -> onUpdate { it.copy(name = v) } },
                label = { Text("Nombre (ej. Gimnasio, Spotify, Cloud...)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = draft.amountInput,
                    onValueChange = { v -> onUpdate { it.copy(amountInput = v) } },
                    label = { Text("Cuota (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = draft.billingDayInput,
                    onValueChange = { v -> onUpdate { it.copy(billingDayInput = v) } },
                    label = { Text("Día cobro (1-31)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SubscriptionBillingCycle.entries.forEach { cycle ->
                    val selected = draft.billingCycle == cycle
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(billingCycle = cycle) } },
                        label = { Text(cycle.labelEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = VaultVioletSoft.copy(alpha = 0.2f),
                            selectedLabelColor = VaultVioletSoft,
                            containerColor = NightBgDeep,
                            labelColor = TextStarlight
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
                FinanceCategory.entries.forEach { cat ->
                    val selected = draft.category == cat
                    val accent = cat.accentColor()
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate { it.copy(category = cat) } },
                        leadingIcon = {
                            Icon(cat.iconVector(), contentDescription = null, modifier = Modifier.size(14.dp))
                        },
                        label = { Text(cat.shortEs) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.2f),
                            selectedLabelColor = accent,
                            selectedLeadingIconColor = accent,
                            containerColor = NightBgDeep,
                            labelColor = TextStarlight
                        )
                    )
                }
            }

            OutlinedTextField(
                value = draft.notes,
                onValueChange = { v -> onUpdate { it.copy(notes = v) } },
                label = { Text("Notas (opcional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (draft.editingId != null) {
                    OutlinedButton(
                        onClick = { onDelete(draft.editingId) },
                        border = BorderStroke(1.dp, ConflictWarningRed.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ConflictWarningRed)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Eliminar")
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) {
                    Text("Cancelar", color = TextMutedSlate)
                }
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceEmeraldSoft,
                        contentColor = Color(0xFF06160D)
                    )
                ) {
                    Text("Guardar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun MonthlyBudgetDialog(
    profile: FinanceProfileEntity,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var budgetInput by remember(profile.monthlyBudgetEuros) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.monthlyBudgetEuros))
    }
    var savingsInput by remember(profile.savingsGoalEuros) {
        mutableStateOf(String.format(Locale.US, "%.0f", profile.savingsGoalEuros))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NightCardSurface,
        titleContentColor = TextMoonlight,
        textContentColor = TextStarlight,
        title = {
            Text(
                text = "Presupuesto mensual",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Define tu tope mensual de gasto (incluyendo gastos variables y cuotas fijas).",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = { budgetInput = it },
                    label = { Text("Presupuesto mensual (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = savingsInput,
                    onValueChange = { savingsInput = it },
                    label = { Text("Objetivo de ahorro mensual (€)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(budgetInput, savingsInput) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = FinanceEmeraldSoft,
                    contentColor = Color(0xFF06160D)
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
private fun FinanceBackupDialog(
    expensesCount: Int,
    subscriptionsCount: Int,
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
                text = "Backup JSON · Gastos y Suscripciones",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Exporta tus $expensesCount gastos y $subscriptionsCount suscripciones o restaura un backup JSON.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMutedSlate
                )
                Button(
                    onClick = onSaveFile,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FinanceEmeraldSoft,
                        contentColor = Color(0xFF06160D)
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
