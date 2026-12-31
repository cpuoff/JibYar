package com.jibyar.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.jibyar.app.data.Prefs
import com.jibyar.app.ui.screens.TransactionDetailSheet
import com.jibyar.app.ui.screens.AddTransactionScreen
import com.jibyar.app.ui.screens.BackupScreen
import com.jibyar.app.ui.screens.BudgetGoalsScreen
import com.jibyar.app.ui.screens.DebtsScreen
import com.jibyar.app.ui.screens.GuideScreen
import com.jibyar.app.ui.screens.HomeScreen
import com.jibyar.app.ui.screens.InstallmentsScreen
import com.jibyar.app.ui.screens.LockGate
import com.jibyar.app.ui.screens.LockScreen
import com.jibyar.app.ui.screens.MoreScreen
import com.jibyar.app.ui.screens.ReportsScreen
import com.jibyar.app.ui.screens.SmsBlockEditorScreen
import com.jibyar.app.ui.screens.SmsBlocksScreen
import com.jibyar.app.ui.theme.JibColors

@Composable
fun AppRoot(
    initialTxId: Long = -1L,
    onInitialTxHandled: () -> Unit = {}
) {
    val context = LocalContext.current
    val vm: MainViewModel = viewModel()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val baseRoute = currentRoute?.substringBefore("?") ?: "home"

    val prefs = remember { Prefs(context) }
    var locked by remember { mutableStateOf(prefs.isPinEnabled()) }

    // قفل خودکار وقتی برنامه به پس‌زمینه می‌رود
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP && prefs.isPinEnabled()) {
                locked = true
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // درخواست یک‌باره‌ی اجازه‌ی اعلان در اندروید ۱۳+
    val notifyLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                try {
                    notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (e: Exception) {
                    // نادیده گرفتن
                }
            }
        }
    }

    // پنجره‌ی جزئیات/ویرایش تراکنش
    var detailTxId by rememberSaveable { mutableStateOf(-1L) }
    LaunchedEffect(initialTxId) {
        if (initialTxId > 0L) {
            detailTxId = initialTxId
            onInitialTxHandled()
        }
    }
    val transactions by vm.transactions.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()

    if (locked) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            LockGate(prefs = prefs, onUnlock = { locked = false })
        }
        return
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        val showBottomBar = baseRoute in listOf("home", "add", "reports", "more")

        Scaffold(
            containerColor = JibColors.Background,
            bottomBar = {
                if (showBottomBar) {
                    JibBottomBar(
                        currentRoute = baseRoute,
                        onSelect = { route ->
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                composable("home") {
                    HomeScreen(
                        vm = vm,
                        onOpenTx = { detailTxId = it.id },
                        onGoAdd = { categoryId ->
                            navController.navigate("add?categoryId=${categoryId ?: -1L}") {
                                launchSingleTop = true
                            }
                        },
                        onGoBudget = { navController.navigate("budget") },
                        onGoSmsBlocks = { navController.navigate("sms_blocks") }
                    )
                }

                composable(
                    route = "add?txId={txId}&categoryId={categoryId}",
                    arguments = listOf(
                        navArgument("txId") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("categoryId") { type = NavType.LongType; defaultValue = -1L }
                    )
                ) { entry ->
                    val txId = entry.arguments?.getLong("txId") ?: -1L
                    val categoryId = entry.arguments?.getLong("categoryId") ?: -1L
                    AddTransactionScreen(
                        vm = vm,
                        txId = txId,
                        categoryArg = categoryId,
                        onEditDone = { navController.popBackStack() },
                        onSaved = {
                            val popped = navController.popBackStack("home", inclusive = false)
                            if (!popped) {
                                navController.navigate("home") { launchSingleTop = true }
                            }
                        }
                    )
                }

                composable("reports") {
                    ReportsScreen(vm = vm, onOpenTx = { detailTxId = it.id })
                }

                composable("more") {
                    MoreScreen(onNavigate = { route -> navController.navigate(route) })
                }

                composable("sms_blocks") {
                    SmsBlocksScreen(
                        vm = vm,
                        onBack = { navController.popBackStack() },
                        onEditBlock = { blockId -> navController.navigate("sms_block_edit/$blockId") }
                    )
                }

                composable(
                    route = "sms_block_edit/{blockId}",
                    arguments = listOf(navArgument("blockId") { type = NavType.LongType })
                ) { entry ->
                    val blockId = entry.arguments?.getLong("blockId") ?: -1L
                    SmsBlockEditorScreen(
                        vm = vm,
                        blockId = blockId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable("installments") {
                    InstallmentsScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable("budget") {
                    BudgetGoalsScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable("debts") {
                    DebtsScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable("backup") {
                    BackupScreen(vm = vm, onBack = { navController.popBackStack() })
                }

                composable("lock") {
                    LockScreen(onBack = { navController.popBackStack() })
                }

                composable("guide") {
                    GuideScreen(onBack = { navController.popBackStack() })
                }
            }
        }

        // پنجره‌ی جزئیات/ویرایش تراکنش (اینجا داخل RTL)
        val detailTx = transactions.firstOrNull { it.id == detailTxId }
        if (detailTx != null) {
            TransactionDetailSheet(
                tx = detailTx,
                categories = categories,
                onDismiss = { detailTxId = -1L },
                onEdit = {
                    detailTxId = -1L
                    navController.navigate("add?txId=${detailTx.id}") { launchSingleTop = true }
                },
                onSetCategory = { categoryId -> vm.categorizeTransaction(detailTx, categoryId) },
                onDelete = {
                    vm.deleteTransaction(detailTx)
                    detailTxId = -1L
                }
            )
        }
    }
}

@Composable
private fun JibBottomBar(currentRoute: String, onSelect: (String) -> Unit) {
    Surface(color = JibColors.Surface, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf(
                "home" to "خانه",
                "add" to "+ ثبت",
                "reports" to "گزارش",
                "more" to "بیشتر"
            )
            tabs.forEach { (route, label) ->
                val selected = currentRoute == route
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else JibColors.TextSecondary,
                        fontSize = 13.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) JibColors.Accent else Color.Transparent)
                            .clickable { onSelect(route) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
