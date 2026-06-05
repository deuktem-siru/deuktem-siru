package com.example.deuktemsiru_buyer

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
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
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.deuktemsiru_buyer.data.remote.Push
import com.example.deuktemsiru_buyer.data.remote.RetrofitClient
import com.example.deuktemsiru_buyer.presentation.navigation.BuyerRoute
import com.example.deuktemsiru_buyer.presentation.view.cart.CartScreen
import com.example.deuktemsiru_buyer.presentation.view.detail.StoreDetailScreen
import com.example.deuktemsiru_buyer.presentation.view.home.HomeScreen
import com.example.deuktemsiru_buyer.presentation.view.map.MapScreen
import com.example.deuktemsiru_buyer.presentation.view.mypage.MyPageScreen
import com.example.deuktemsiru_buyer.presentation.view.onboarding.OnboardingScreen
import com.example.deuktemsiru_buyer.presentation.view.onboarding.SiruLinkScreen
import com.example.deuktemsiru_buyer.presentation.view.onboarding.TermsScreen
import com.example.deuktemsiru_buyer.presentation.view.orders.OrdersScreen
import com.example.deuktemsiru_buyer.presentation.view.payment.PaymentScreen
import com.example.deuktemsiru_buyer.presentation.view.pickup.PickupScreen
import com.example.deuktemsiru_buyer.presentation.view.route.RouteMapScreen
import com.example.deuktemsiru_buyer.presentation.view.wishlist.WishlistScreen
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { }

    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(Locale.KOREAN)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val session = (application as DeuktemsiruBuyerApp).session
        if (session.isLoggedIn()) enablePush()

        val appModel = AppGraph.model(this)
        val homeModel = AppGraph.homeModel(this)
        val storeViewModel = AppGraph.stores(this)
        val cartViewModel = AppGraph.cart(this, session)
        val paymentViewModel = AppGraph.payment(this, session)

        setContent {
            DeuktemsiruTheme {
                BuyerAppRoot(
                    appModel = appModel,
                    homeModel = homeModel,
                    storeViewModel = storeViewModel,
                    cartViewModel = cartViewModel,
                    paymentViewModel = paymentViewModel,
                    onEnablePush = ::enablePush,
                    onClearSession = session::clear,
                )
            }
        }
    }

    fun enablePush() {
        Push.registerCurrentToken()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}

@Composable
private fun BuyerAppRoot(
    appModel: com.example.deuktemsiru_buyer.presentation.viewmodel.AppViewModel,
    homeModel: com.example.deuktemsiru_buyer.presentation.viewmodel.HomeViewModel,
    storeViewModel: com.example.deuktemsiru_buyer.presentation.viewmodel.StoreViewModel,
    cartViewModel: com.example.deuktemsiru_buyer.presentation.viewmodel.CartViewModel,
    paymentViewModel: com.example.deuktemsiru_buyer.presentation.viewmodel.PaymentViewModel,
    onEnablePush: () -> Unit,
    onClearSession: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    DisposableEffect(navController) {
        RetrofitClient.onSessionExpired = {
            navController.context.mainExecutor.execute {
                onClearSession()
                navController.navigate(BuyerRoute.ONBOARDING) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
        onDispose { RetrofitClient.onSessionExpired = null }
    }

    val navItems = remember {
        listOf(
            FloatingNavItem(BuyerRoute.HOME, "홈", Icons.Default.Home),
            FloatingNavItem(BuyerRoute.MAP, "지도", Icons.Default.Map),
            FloatingNavItem(BuyerRoute.WISHLIST, "찜", Icons.Default.Favorite),
            FloatingNavItem(BuyerRoute.ORDERS, "주문내역", Icons.AutoMirrored.Filled.ReceiptLong),
            FloatingNavItem(BuyerRoute.MYPAGE, "마이", Icons.Default.Person),
        )
    }

    fun navigateToOnboardingClearingStack() {
        navController.navigate(BuyerRoute.ONBOARDING) {
            popUpTo(0) { inclusive = true }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = BuyerRoute.ONBOARDING,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(BuyerRoute.ONBOARDING) {
                OnboardingScreen(
                    appModel = appModel,
                    onLoginSuccess = onEnablePush,
                    onNavigateHome = {
                        navController.navigate(BuyerRoute.HOME) {
                            popUpTo(BuyerRoute.ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }
            composable(BuyerRoute.TERMS) {
                TermsScreen(
                    onBack = { navController.popBackStack() },
                    onContinue = { navController.navigate(BuyerRoute.siruLink()) },
                )
            }
            composable(
                route = BuyerRoute.SIRU_LINK_PATTERN,
                arguments = listOf(
                    navArgument("returnToPayment") { type = NavType.BoolType; defaultValue = false },
                    navArgument("storeId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("menuId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("totalPrice") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("fromCart") { type = NavType.BoolType; defaultValue = false },
                    navArgument("pickupTime") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { entry ->
                val args = entry.arguments
                val returnToPayment = args?.getBoolean("returnToPayment") ?: false
                SiruLinkScreen(
                    appModel = appModel,
                    returnToPayment = returnToPayment,
                    onLinked = {
                        if (returnToPayment) {
                            navController.navigate(
                                BuyerRoute.payment(
                                    storeId = args?.getLong("storeId") ?: 0L,
                                    menuId = args?.getLong("menuId") ?: 0L,
                                    totalPrice = args?.getInt("totalPrice") ?: 0,
                                    fromCart = args?.getBoolean("fromCart") ?: false,
                                    pickupTime = args?.getString("pickupTime"),
                                    autoPayAfterLink = true,
                                ),
                            ) {
                                popUpTo(BuyerRoute.SIRU_LINK_PATTERN) { inclusive = true }
                            }
                        } else {
                            navController.navigate(BuyerRoute.HOME) {
                                popUpTo(BuyerRoute.ONBOARDING) { inclusive = true }
                            }
                        }
                    },
                    onSkip = {
                        if (returnToPayment) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(BuyerRoute.HOME) {
                                popUpTo(BuyerRoute.ONBOARDING) { inclusive = true }
                            }
                        }
                    },
                )
            }
            composable(BuyerRoute.HOME) {
                HomeScreen(
                    model = homeModel,
                    onStoreClick = { storeId -> navController.navigate(BuyerRoute.storeDetail(storeId)) },
                    onCartClick = { navController.navigate(BuyerRoute.CART) },
                    onAuthExpired = ::navigateToOnboardingClearingStack,
                )
            }
            composable(BuyerRoute.MAP) {
                MapScreen(
                    storeViewModel = storeViewModel,
                    onStoreClick = { storeId -> navController.navigate(BuyerRoute.storeDetail(storeId)) },
                )
            }
            composable(BuyerRoute.WISHLIST) {
                WishlistScreen(
                    storeViewModel = storeViewModel,
                    onStoreClick = { storeId -> navController.navigate(BuyerRoute.storeDetail(storeId)) },
                    onBrowseStores = { navController.navigate(BuyerRoute.HOME) },
                    onRequireLogin = ::navigateToOnboardingClearingStack,
                )
            }
            composable(BuyerRoute.ORDERS) {
                OrdersScreen(
                    appModel = appModel,
                    onBrowseStores = { navController.navigate(BuyerRoute.HOME) },
                )
            }
            composable(BuyerRoute.MYPAGE) {
                MyPageScreen(
                    appModel = appModel,
                    onNavigateWishlist = { navController.navigate(BuyerRoute.WISHLIST) },
                    onLoggedOut = ::navigateToOnboardingClearingStack,
                )
            }
            composable(
                route = BuyerRoute.STORE_DETAIL_PATTERN,
                arguments = listOf(navArgument("storeId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                StoreDetailScreen(
                    storeId = entry.arguments?.getLong("storeId") ?: 0L,
                    storeViewModel = storeViewModel,
                    cartViewModel = cartViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToCart = { navController.navigate(BuyerRoute.CART) },
                    onNavigateToPayment = { sId, mId, total ->
                        navController.navigate(BuyerRoute.payment(storeId = sId, menuId = mId, totalPrice = total))
                    },
                )
            }
            composable(BuyerRoute.CART) {
                CartScreen(
                    cartViewModel = cartViewModel,
                    onBack = { navController.popBackStack() },
                    onAddMore = { sId -> navController.navigate(BuyerRoute.storeDetail(sId)) },
                    onCheckout = { sId, total ->
                        navController.navigate(
                            BuyerRoute.payment(storeId = sId, totalPrice = total, fromCart = true),
                        )
                    },
                )
            }
            composable(
                route = BuyerRoute.PAYMENT_PATTERN,
                arguments = listOf(
                    navArgument("storeId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("menuId") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("totalPrice") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("fromCart") { type = NavType.BoolType; defaultValue = false },
                    navArgument("pickupTime") { type = NavType.StringType; defaultValue = "" },
                    navArgument("autoPayAfterLink") { type = NavType.BoolType; defaultValue = false },
                ),
            ) { entry ->
                val args = entry.arguments
                PaymentScreen(
                    storeId = args?.getLong("storeId") ?: 0L,
                    menuId = args?.getLong("menuId") ?: 0L,
                    totalPrice = args?.getInt("totalPrice") ?: 0,
                    fromCart = args?.getBoolean("fromCart") ?: false,
                    initialPickupTime = args?.getString("pickupTime"),
                    autoPayAfterLink = args?.getBoolean("autoPayAfterLink") ?: false,
                    appModel = appModel,
                    storeViewModel = storeViewModel,
                    paymentModel = paymentViewModel,
                    onBack = { navController.popBackStack() },
                    onNavigateToSiruLink = { draft, pickupTime ->
                        navController.navigate(
                            BuyerRoute.siruLink(
                                returnToPayment = true,
                                storeId = draft.storeId,
                                menuId = draft.menuId,
                                totalPrice = draft.discountedTotal,
                                fromCart = draft.fromCart,
                                pickupTime = pickupTime,
                            ),
                        )
                    },
                    onPaymentSuccess = { sId ->
                        navController.navigate(BuyerRoute.pickup(sId)) {
                            popUpTo(BuyerRoute.HOME)
                        }
                    },
                )
            }
            composable(
                route = BuyerRoute.PICKUP_PATTERN,
                arguments = listOf(navArgument("storeId") { type = NavType.LongType; defaultValue = 0L }),
            ) { entry ->
                PickupScreen(
                    storeId = entry.arguments?.getLong("storeId") ?: 0L,
                    appModel = appModel,
                    storeViewModel = storeViewModel,
                    onBack = { navController.popBackStack() },
                    onDirections = { lat, lng, name ->
                        navController.navigate(BuyerRoute.routeMap(lat, lng, name))
                    },
                )
            }
            composable(
                route = BuyerRoute.ROUTE_MAP_PATTERN,
                arguments = listOf(
                    navArgument("destLat") { type = NavType.StringType; defaultValue = "0.0" },
                    navArgument("destLng") { type = NavType.StringType; defaultValue = "0.0" },
                    navArgument("destName") { type = NavType.StringType; defaultValue = "도착지" },
                ),
            ) { entry ->
                val args = entry.arguments
                RouteMapScreen(
                    destLat = args?.getString("destLat")?.toDoubleOrNull() ?: 0.0,
                    destLng = args?.getString("destLng")?.toDoubleOrNull() ?: 0.0,
                    destName = args?.getString("destName") ?: "도착지",
                    onBack = { navController.popBackStack() },
                )
            }
        }

        if (currentRoute in BuyerRoute.bottomNavRoutes) {
            SiruFloatingNavBar(
                items = navItems,
                selectedRoute = currentRoute,
                onSelect = { item ->
                    if (item.route != currentRoute) {
                        navController.navigate(item.route) {
                            popUpTo(BuyerRoute.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
