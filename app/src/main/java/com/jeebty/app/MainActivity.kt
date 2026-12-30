package com.jeebty.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import com.jeebty.app.ui.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jeebty.app.icons.JibtiIcons
import com.jeebty.app.theme.IbmPlexFont
import com.jeebty.app.theme.JeebtyTheme
import com.jeebty.app.theme.LocalJeebtyPalette
import com.jeebty.app.ui.*
import com.jeebty.app.viewmodel.ExpenseSuggestion
import com.jeebty.app.viewmodel.JeebtyUiState
import com.jeebty.app.viewmodel.JeebtyViewModel
import com.jeebty.app.viewmodel.LedgerUtils
import com.jeebty.app.viewmodel.ModalKind
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: JeebtyViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            remember { com.jeebty.app.ui.Tr.init(applicationContext); 0 }
            LaunchedEffect(Unit) {
                // اختبار فقط (نسخة debug): adb shell am start ... --es voice_text "دفعت 100 ليرة سعر خبز"
                if ((applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
                    intent?.getStringExtra("voice_text")?.let { vm.handleVoiceText(it) }
                }
            }
            val isDark = state.prefs.theme != "light"

            CompositionLocalProvider(LocalLayoutDirection provides (if (com.jeebty.app.ui.Tr.isEn) LayoutDirection.Ltr else LayoutDirection.Rtl)) {
                JeebtyTheme(darkTheme = isDark) {
                    val palette = LocalJeebtyPalette.current
                    val view = LocalView.current
                    SideEffect {
                        window.statusBarColor = palette.background.toArgb()
                        window.navigationBarColor = palette.card.toArgb()
                        val ctrl = WindowCompat.getInsetsController(window, view)
                        ctrl.isAppearanceLightStatusBars = !isDark
                        ctrl.isAppearanceLightNavigationBars = !isDark
                    }
                    JeebtyRoot(vm = vm, state = state)
                }
            }
        }
    }
}

@Composable
private fun JeebtyRoot(
    vm: JeebtyViewModel,
    state: JeebtyUiState
) {
    val p = LocalJeebtyPalette.current
    val ctx = LocalContext.current
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val route = backStack?.destination?.route ?: "home"
    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    var showQuickAdd by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { vm.queueReceiptFromUri(it) }
    }
    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val f = pendingPhotoFile
        pendingPhotoFile = null
        if (success && f != null && f.exists()) {
            vm.queueReceiptFromFile(f)
        }
    }
    val excelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.importExcel(it) }
    }
    val audioPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) vm.toggleVoiceRecording() else vm.showToast("اسمح بالميكروفون للتسجيل الصوتي", true)
    }
    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        vm.showToast(if (granted) "تم السماح بالتنبيهات أثناء فتح التطبيق" else "ما تم السماح بالتنبيهات")
    }

    val currentMonthAr = remember(Tr.lang) { LedgerUtils.formatArabicMonthYear(LedgerUtils.currentMonthKey()) }
    val openDebtsCount = remember(state.debts) { state.debts.count { !it.paid } }

    val (title, subtitle) = when (route) {
        "home" -> "الرئيسية" to currentMonthAr
        "income" -> "مصادر الدخل" to currentMonthAr
        "report" -> "التقرير الشهري" to LedgerUtils.formatArabicMonthYear(state.reportMonth)
        "debts" -> "دفتر الديون" to "$openDebtsCount ديون مفتوحة"
        "settings" -> "الإعدادات" to "جيبتك، على كيفك"
        "scan" -> "فاتورة جديدة" to "صوّر، راجع، وأكّد"
        "shared" -> "الظرف المشترك" to "إنت والعيلة، على ميزانية وحدة"
        else -> "الرئيسية" to currentMonthAr
    }

    fun navigateTo(target: String) {
        navController.navigate(target) {
            popUpTo("home") { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun triggerMic() {
        val hasPerm = ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) vm.toggleVoiceRecording() else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Box(modifier = Modifier.fillMaxSize().background(p.background)) {
        Scaffold(
            containerColor = p.background,
            bottomBar = {
                JeebtyBottomDock(
                    currentRoute = route,
                    isRecording = state.isRecording,
                    onFabClick = {
                        if (state.isRecording) triggerMic() else showQuickAdd = true
                    },
                    onNavigate = { navigateTo(it) }
                )
            }
        ) { innerPadding ->
            Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                JeebtyHeader(
                    title = title,
                    subtitle = subtitle,
                    isHome = route == "home",
                    fxMarket = state.prefs.fxMarket,
                    fxLoading = state.fxLoading,
                    displayCurrency = state.displayCurrency,
                    isSettings = route == "settings",
                    onBrandClick = { navigateTo("home") },
                    onFxClick = vm::openFxModal,
                    onCurrencyChange = vm::toggleDisplayCurrency,
                    onSettingsClick = { navigateTo(if (route == "settings") "home" else "settings") }
                )
                if (!state.online) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = p.secondary,
                        border = BorderStroke(1.dp, p.teal)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(JibtiIcons.CloudOff, contentDescription = null, tint = p.teal, modifier = Modifier.size(16.dp))
                            Text("بدون نت · عملياتك بتنحفظ على الجهاز", fontFamily = IbmPlexFont, fontSize = 12.sp, color = p.foreground)
                        }
                    }
                }
                NavHost(navController = navController, startDestination = "home", modifier = Modifier.weight(1f)) {
                    composable("home") {
                        HomeScreen(
                            state = state,
                            onCurrencyChange = vm::toggleDisplayCurrency,
                            onOpenModal = { vm.openModal(it) },
                            onAddExpenseForEnvelope = { envName ->
                                vm.openModal(
                                    ModalKind.EXPENSE,
                                    suggestion = ExpenseSuggestion(envelope = envName, currency = state.displayCurrency)
                                )
                            },
                            onNavigate = { navigateTo(it) },
                            onOpenFxModal = vm::openFxModal,
                            onDeleteEnvelopes = vm::deleteEnvelopes,
                            onEditTx = vm::editTransaction,
                            onDeleteTx = vm::deleteTransaction
                        )
                    }
                    composable("income") {
                        IncomeScreen(state = state, onOpenModal = { vm.openModal(it) }, onToggleRule = vm::toggleRule, onEditTx = vm::editTransaction, onDeleteTx = vm::deleteTransaction)
                    }
                    composable("report") {
                        ReportScreen(state = state, onCurrencyChange = vm::toggleDisplayCurrency, onSelectMonth = vm::setReportMonth, onExportExcel = vm::exportExcel)
                    }
                    composable("debts") {
                        DebtsScreen(
                            state = state,
                            onMarkPaid = vm::markDebtPaid,
                            onEditDebt = vm::editDebt,
                            onDeleteDebt = vm::deleteDebt
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            state = state,
                            onToggleDarkMode = vm::setDarkMode,
                            onToggleRateAlerts = vm::setRateAlerts,
                            onThresholdChange = vm::setAlertThreshold,
                            onNavigateShared = { navigateTo("shared") },
                            onExportExcel = vm::exportExcel,
                            onPickExcelImport = {
                                excelPicker.launch(arrayOf("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "*/*"))
                            },
                            onRequestNotifications = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    vm.showToast("تم السماح بالتنبيهات أثناء فتح التطبيق")
                                }
                            },
                            onGoogleAccountClick = vm::openSignInModal,
                            onUpdateAccountName = vm::updateAccountName,
                            onSyncNow = vm::syncNow,
                            onMergeGuest = vm::mergeGuestData,
                            onSignOut = vm::signOutAccount,
                            onOpenFxModal = vm::openFxModal
                        )
                    }
                    composable("scan") {
                        ScanScreen(
                            state = state,
                            onPickImage = vm::openScanSourceDialog,
                            onDeleteJob = vm::deleteJob,
                            onRetryJob = vm::retryJob,
                            onTogglePlayVoice = vm::togglePlayVoice,
                            onReviewJob = { sug, jobId ->
                                vm.openModal(ModalKind.EXPENSE, suggestion = sug, jobToClearId = jobId)
                            },
                            onOpenSignIn = vm::openSignInModal,
                            onAddItems = vm::addReceiptItems,
                            onOpenAiSettings = { navigateTo("settings") }
                        )
                    }
                    composable("shared") {
                        SharedScreen(
                            state = state,
                            onToggleShared = vm::toggleSharedEnabled,
                            onCreateShared = vm::createLocalSharedEnvelope,
                            onJoinShared = vm::joinSharedByCode,
                            onUpdateBudget = vm::updateSharedBudget,
                            onAddSharedExpense = vm::addSharedExpense,
                            onCopiedToast = { vm.showToast("اننسخ رمز الدعوة") }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            state.toastMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (state.toastIsError) p.burgundy else p.primary,
                    border = BorderStroke(1.dp, p.gold),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(msg, fontFamily = IbmPlexFont, fontSize = 13.sp, color = p.heroForeground, modifier = Modifier.weight(1f, fill = false))
                        if (state.undoTxId != null) {
                            Text(
                                "تراجع", fontFamily = IbmPlexFont, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 13.sp, color = p.gold,
                                modifier = Modifier.clickable { vm.undoLast() }
                            )
                        }
                    }
                }
            }
        }

        if (showQuickAdd) {
            QuickAddSheet(
                currentRoute = route,
                onDismiss = { showQuickAdd = false },
                onOpenModal = { vm.openModal(it) },
                onScanClick = { navigateTo("scan") },
                onMicClick = { triggerMic() }
            )
        }
        state.activeModal?.let { kind ->
            TransactionModal(kind = kind, state = state, onDismiss = vm::closeModal, onSave = vm::saveTransactionModal)
        }
        if (state.showSignInModal) {
            SignInAccountModal(initialName = state.prefs.name, onDismiss = vm::closeSignInModal, onSubmit = { n, e, p, up -> vm.signInAccount(n, e, p, up) })
        }
        if (state.showFxModal) {
            FxRateModal(
                currentMarket = state.prefs.fxMarket,
                currentOfficial = state.prefs.fxOfficial,
                loading = state.fxLoading,
                onDismiss = vm::closeFxModal,
                onRefreshLive = vm::refreshFx,
                onSaveManual = vm::saveManualFx
            )
        }
        if (state.showScanSourceDialog) {
            ScanSourceDialog(
                onDismiss = vm::closeScanSourceDialog,
                onTakePhoto = {
                    try {
                        val dir = File(ctx.filesDir, "media").apply { mkdirs() }
                        val f = File(dir, "receipt_${System.currentTimeMillis()}.jpg")
                        pendingPhotoFile = f
                        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
                        takePictureLauncher.launch(uri)
                    } catch (_: Exception) {
                        vm.showToast("تعذّر فتح الكاميرا", true)
                    }
                },
                onPickGallery = { imagePicker.launch("image/*") }
            )
        }
    }
}
