package com.example.deuktemsiru_seller

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.deuktemsiru.common.ui.DeuktemsiruTheme
import com.deuktemsiru.common.ui.FloatingNavItem
import com.deuktemsiru.common.ui.SiruFloatingNavBar
import com.example.deuktemsiru_seller.data.remote.Push
import com.example.deuktemsiru_seller.data.remote.RetrofitClient
import com.example.deuktemsiru_seller.data.repository.SessionManager
import com.example.deuktemsiru_seller.domain.model.OrderStatus
import com.example.deuktemsiru_seller.presentation.navigation.SellerRoute
import com.example.deuktemsiru_seller.presentation.view.auth.LoginScreen
import com.example.deuktemsiru_seller.presentation.view.home.HomeScreen
import com.example.deuktemsiru_seller.presentation.view.mypage.AccountInfoScreen
import com.example.deuktemsiru_seller.presentation.view.mypage.MyPageScreen
import com.example.deuktemsiru_seller.presentation.view.mypage.NotificationSettingsScreen
import com.example.deuktemsiru_seller.presentation.view.mypage.SettlementScreen
import com.example.deuktemsiru_seller.presentation.view.notification.NotificationScreen
import com.example.deuktemsiru_seller.presentation.view.order.OrderScreen
import com.example.deuktemsiru_seller.presentation.view.order.PickupVerifyScreen
import com.example.deuktemsiru_seller.presentation.view.product.ProductListingScreen
import com.example.deuktemsiru_seller.presentation.view.product.ProductScreen
import com.example.deuktemsiru_seller.presentation.view.registration.MenuRegistrationScreen
import com.example.deuktemsiru_seller.presentation.view.sales.SalesScreen
import com.example.deuktemsiru_seller.presentation.view.store.StoreScreen
import com.example.deuktemsiru_seller.presentation.viewmodel.AppViewModel
import com.example.deuktemsiru_seller.presentation.viewmodel.SalesViewModel
import com.example.deuktemsiru_seller.util.LocalNotificationHelper
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        LocalNotificationHelper.createChannel(this)

        val session = (application as DeuktemsiruSellerApp).session
        val appModel = AppGraph.model(this)
        val salesModel = AppGraph.sales(this)

        if (session.isLoggedIn()) enablePush()

        setContent {
            // Seller palette stays light-mode consistent with docs/features/design.md.
            DeuktemsiruTheme(darkTheme = false) {
                SellerAppRoot(
                    session = session,
                    appModel = appModel,
                    salesModel = salesModel,
                    onEnablePush = ::enablePush,
                )
            }
        }
    }

    private fun enablePush() {
        Push.registerCurrentToken()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun SellerAppRoot(
    session: SessionManager,
    appModel: AppViewModel,
    salesModel: SalesViewModel,
    onEnablePush: () -> Unit,
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var orderBadgeCount by remember { mutableIntStateOf(0) }
    var pendingOrderTab by remember { mutableIntStateOf(0) }

    val startDestination = remember {
        if (session.isLoggedIn()) SellerRoute.HOME else SellerRoute.LOGIN
    }

    fun navigateToLoginClearingStack() {
        orderBadgeCount = 0
        navController.navigate(SellerRoute.LOGIN) {
            popUpTo(0) { inclusive = true }
        }
    }

    fun navigateTab(route: String) {
        if (route == SellerRoute.ORDER) orderBadgeCount = 0
        if (route != currentRoute) {
            navController.navigate(route) {
                popUpTo(SellerRoute.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    DisposableEffect(navController) {
        RetrofitClient.onSessionExpired = {
            navController.context.mainExecutor.execute {
                session.clear()
                navigateToLoginClearingStack()
            }
        }
        onDispose { RetrofitClient.onSessionExpired = null }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute in SellerRoute.bottomNavRoutes && session.isLoggedIn()) {
            runCatching {
                val orders = appModel.getOrders(RetrofitClient.memberId).data.orEmpty()
                orderBadgeCount = orders.count { it.orderStatus == OrderStatus.Pending }
            }
        }
    }

    val navItems = remember(orderBadgeCount) {
        listOf(
            FloatingNavItem(SellerRoute.HOME, "홈", Icons.Default.Home),
            FloatingNavItem(SellerRoute.ORDER, "주문", Icons.AutoMirrored.Filled.ReceiptLong, badgeCount = orderBadgeCount),
            FloatingNavItem(SellerRoute.SALES, "매출", Icons.Default.BarChart),
            FloatingNavItem(SellerRoute.PRODUCT, "상품관리", Icons.Default.Inventory2),
            FloatingNavItem(SellerRoute.MYPAGE, "마이", Icons.Default.Person),
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(SellerRoute.LOGIN) {
                LoginScreen(
                    appModel = appModel,
                    onLoginSuccess = {
                        onEnablePush()
                        navController.navigate(SellerRoute.HOME) {
                            popUpTo(SellerRoute.LOGIN) { inclusive = true }
                        }
                    },
                )
            }
            composable(SellerRoute.HOME) {
                HomeScreen(
                    appModel = appModel,
                    onNavigateOrderTab = { tab ->
                        pendingOrderTab = tab
                        navigateTab(SellerRoute.ORDER)
                    },
                    onNavigateSales = { navigateTab(SellerRoute.SALES) },
                    onNavigateProduct = { navigateTab(SellerRoute.PRODUCT) },
                    onNavigateNotification = { navController.navigate(SellerRoute.NOTIFICATION) },
                    onNavigateProductListing = { navController.navigate(SellerRoute.PRODUCT_LISTING) },
                    onNavigatePickupVerify = { navController.navigate(SellerRoute.PICKUP_VERIFY) },
                )
            }
            composable(SellerRoute.ORDER) {
                OrderScreen(
                    appModel = appModel,
                    initialTab = pendingOrderTab,
                    onConsumeInitialTab = { pendingOrderTab = 0 },
                    onOpenPickupVerify = { navController.navigate(SellerRoute.PICKUP_VERIFY) },
                    onBadgeUpdated = { orderBadgeCount = it },
                    onAuthFailure = ::navigateToLoginClearingStack,
                )
            }
            composable(SellerRoute.SALES) {
                SalesScreen(
                    model = salesModel,
                    onAuthFailure = ::navigateToLoginClearingStack,
                )
            }
            composable(SellerRoute.PRODUCT) {
                ProductScreen(
                    appModel = appModel,
                    onAddProduct = { navController.navigate(SellerRoute.PRODUCT_LISTING) },
                    onAuthFailure = ::navigateToLoginClearingStack,
                )
            }
            composable(SellerRoute.MYPAGE) {
                MyPageScreen(
                    onOpenStoreInfo = { navController.navigate(SellerRoute.STORE) },
                    onOpenAccountInfo = { navController.navigate(SellerRoute.ACCOUNT_INFO) },
                    onOpenNotificationSettings = { navController.navigate(SellerRoute.NOTIFICATION_SETTINGS) },
                    onOpenSettlement = { navController.navigate(SellerRoute.SETTLEMENT) },
                    onLogout = {
                        scope.launch {
                            runCatching { appModel.logout(RetrofitClient.memberId) }
                            session.clear()
                            navigateToLoginClearingStack()
                        }
                    },
                )
            }
            composable(SellerRoute.NOTIFICATION) {
                NotificationScreen(
                    appModel = appModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SellerRoute.STORE) {
                StoreScreen(
                    appModel = appModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SellerRoute.PRODUCT_LISTING) {
                ProductListingScreen(
                    appModel = appModel,
                    onBack = { navController.popBackStack() },
                    onCreateNewMenu = { navController.navigate(SellerRoute.menuRegistration(menuOnly = true)) },
                    onRegistered = {
                        navController.navigate(SellerRoute.PRODUCT) {
                            popUpTo(SellerRoute.HOME) { saveState = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
            composable(
                route = SellerRoute.MENU_REGISTRATION_PATTERN,
                arguments = listOf(navArgument("menuOnly") { type = NavType.BoolType; defaultValue = false }),
            ) { entry ->
                MenuRegistrationScreen(
                    menuOnlyMode = entry.arguments?.getBoolean("menuOnly") ?: false,
                    appModel = appModel,
                    onBack = { navController.popBackStack() },
                    onDone = { navController.popBackStack() },
                )
            }
            composable(SellerRoute.PICKUP_VERIFY) {
                PickupVerifyScreen(
                    appModel = appModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SellerRoute.ACCOUNT_INFO) {
                AccountInfoScreen(
                    appModel = appModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SellerRoute.SETTLEMENT) {
                SettlementScreen(
                    appModel = appModel,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(SellerRoute.NOTIFICATION_SETTINGS) {
                NotificationSettingsScreen(onBack = { navController.popBackStack() })
            }
        }

        if (currentRoute in SellerRoute.bottomNavRoutes) {
            SiruFloatingNavBar(
                items = navItems,
                selectedRoute = currentRoute,
                onSelect = { item -> navigateTab(item.route) },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
