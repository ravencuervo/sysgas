package com.sysgas.app.presentation.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sysgas.app.core.network.SupabaseClientProvider
import com.sysgas.app.domain.model.GasCapacity
import com.sysgas.app.presentation.auth.LoginScreen
import com.sysgas.app.presentation.history.OrderHistoryScreen
import com.sysgas.app.presentation.home.HomeScreen
import com.sysgas.app.presentation.order.CheckoutScreen
import com.sysgas.app.presentation.order.CheckoutViewModel
import com.sysgas.app.presentation.profile.ProfileScreen
import com.sysgas.app.presentation.scanner.PassportScannerScreen
import com.sysgas.app.presentation.tracking.OrderTrackingScreen
import com.sysgas.app.presentation.weight.CustomerWeightScreen
import com.sysgas.app.presentation.weight.WeightViewModel
import com.sysgas.app.ui.theme.InkMuted
import com.sysgas.app.ui.theme.JadeDark
import com.sysgas.app.ui.theme.JadeMint
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.status.SessionStatus

private enum class Tab(val route: String, val title: String, val icon: ImageVector) {
    HOME(SysgasScreen.Home.route, "Inicio", Icons.Outlined.Home),
    TRACKING(SysgasScreen.Tracking.route, "Mi pedido", Icons.Outlined.LocalShipping),
    SCANNER(SysgasScreen.Scanner.route, "Pasaporte", Icons.Outlined.QrCodeScanner),
    PROFILE(SysgasScreen.Profile.route, "Cuenta", Icons.Outlined.Person),
}

/**
 * Navegación de la app. La sesión de Supabase decide dónde se está:
 * sin sesión → Login; con sesión → Inicio. Cerrar sesión o que expire vuelve solo al Login.
 */
@Composable
fun SysgasNavigation(
    openTrackingRequested: Boolean,
    onTrackingRequestHandled: () -> Unit,
) {
    val auth = SupabaseClientProvider.client.auth
    val session by auth.sessionStatus.collectAsStateWithLifecycle()
    // Mientras se recupera la sesión, el splash sigue visible (ver MainActivity).
    if (session is SessionStatus.Initializing) return

    // Sin internet y con el token vencido llega RefreshFailure: la sesión sigue guardada y se
    // reintentará sola, así que se trata como sesión abierta (se ven los pedidos guardados).
    val loggedIn = session is SessionStatus.Authenticated || session is SessionStatus.RefreshFailure

    val navController = rememberNavController()
    val startRoute = remember { if (loggedIn) SysgasScreen.Home.route else SysgasScreen.Login.route }
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route

    LaunchedEffect(loggedIn) {
        val onLogin = navController.currentDestination?.route == SysgasScreen.Login.route
        if (loggedIn && onLogin) {
            navController.navigate(SysgasScreen.Home.route) { popUpTo(0) { inclusive = true } }
        } else if (!loggedIn && !onLogin && session is SessionStatus.NotAuthenticated) {
            navController.navigate(SysgasScreen.Login.route) { popUpTo(0) { inclusive = true } }
        }
    }

    LaunchedEffect(openTrackingRequested, loggedIn) {
        if (openTrackingRequested && loggedIn) {
            navController.navigateToTab(SysgasScreen.Tracking.route)
            onTrackingRequestHandled()
        }
    }

    val showBottomBar = currentRoute in Tab.entries.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    Tab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navController.navigateToTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = null) },
                            label = { Text(tab.title, style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = JadeMint,
                                selectedIconColor = JadeDark,
                                selectedTextColor = JadeDark,
                                unselectedIconColor = InkMuted,
                                unselectedTextColor = InkMuted,
                            ),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(Modifier.fillMaxSize().padding(innerPadding)) {
            NavHost(navController = navController, startDestination = startRoute) {
                composable(SysgasScreen.Login.route) { LoginScreen() }

                composable(SysgasScreen.Home.route) {
                    HomeScreen(
                        onNavigateToCheckout = { navController.navigate(SysgasScreen.Checkout.createRoute(it)) },
                        onNavigateToTracking = { navController.navigateToTab(SysgasScreen.Tracking.route) },
                        onNavigateToScanner = { navController.navigateToTab(SysgasScreen.Scanner.route) },
                        onNavigateToHistory = { navController.navigate(SysgasScreen.History.route) },
                        onNavigateToProfile = { navController.navigateToTab(SysgasScreen.Profile.route) },
                    )
                }

                composable(
                    route = SysgasScreen.Checkout.route,
                    arguments = listOf(
                        navArgument(CheckoutViewModel.ARG_CAPACITY) {
                            type = NavType.StringType
                            defaultValue = GasCapacity.Default.dbValue
                        },
                    ),
                ) {
                    CheckoutScreen(
                        onOrderPlaced = {
                            navController.navigate(SysgasScreen.Tracking.route) {
                                popUpTo(SysgasScreen.Home.route)
                                launchSingleTop = true
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(SysgasScreen.Tracking.route) {
                    OrderTrackingScreen(
                        onNavigateToWeight = { cap -> navController.navigate(SysgasScreen.Weight.createRoute(cap)) },
                        onOrderNow = { navController.navigate(SysgasScreen.Checkout.createRoute(GasCapacity.Default)) },
                    )
                }

                composable(
                    route = SysgasScreen.Weight.route,
                    arguments = listOf(
                        navArgument(WeightViewModel.ARG_CAPACITY) {
                            type = NavType.StringType
                            defaultValue = GasCapacity.Default.dbValue
                        },
                        navArgument(WeightViewModel.ARG_TARE) {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
                ) {
                    CustomerWeightScreen(onNavigateBack = { navController.popBackStack() })
                }

                composable(SysgasScreen.Scanner.route) {
                    PassportScannerScreen(
                        onVerifyWeight = { cap, tare -> navController.navigate(SysgasScreen.Weight.createRoute(cap, tare)) },
                    )
                }

                composable(SysgasScreen.History.route) {
                    OrderHistoryScreen(
                        onReorder = { navController.navigate(SysgasScreen.Checkout.createRoute(it)) },
                    )
                }

                composable(SysgasScreen.Profile.route) {
                    ProfileScreen(
                        onBack = { navController.popBackStack() },
                        onOpenHistory = { navController.navigate(SysgasScreen.History.route) },
                    )
                }
            }
        }
    }
}

/**
 * Cambia de pestaña conservando el estado de cada una. La raíz es Inicio (no el inicio del grafo:
 * si se entró por Login, ese destino ya no está en la pila).
 */
private fun NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(SysgasScreen.Home.route) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
