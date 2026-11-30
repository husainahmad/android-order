package com.harmoni.pos.order.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.harmoni.pos.order.R
import com.harmoni.pos.order.data.model.TableIdentity
import com.harmoni.pos.order.data.remote.ApiClient
import com.harmoni.pos.order.data.remote.SessionManager
import com.harmoni.pos.order.data.remote.TokenManager
import com.harmoni.pos.order.data.repository.MenuRepository
import com.harmoni.pos.order.ui.common.DeviceAddressDialogFragment
import com.harmoni.pos.order.ui.login.LoginRoute
import com.harmoni.pos.order.ui.login.LoginViewModel
import com.harmoni.pos.order.ui.login.UnsupportedDeviceModeScreen
import com.harmoni.pos.order.ui.orderfromtable.OrderFromTableRoute
import com.harmoni.pos.order.ui.orderpager.OrderPagerRoute
import com.harmoni.pos.order.ui.tablebill.TableBillRoute
import com.harmoni.pos.order.ui.tableselection.TableSelectionRoute
import com.harmoni.pos.order.util.findFragmentActivity

@Composable
fun AppNavHost(
    modifier: Modifier = Modifier,
    appViewModel: AppViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val activity = remember(context) { context.findFragmentActivity() }
    val showDeviceAddress: () -> Unit = remember(activity) {
        {
            val manager = activity?.supportFragmentManager
            if (manager != null) {
                DeviceAddressDialogFragment().show(manager, "device_address")
            }
        }
    }

    val logout = remember(appViewModel) {
        {
            TokenManager.clearTokens()
            MenuRepository.clearCache()
            appViewModel.navigateToLogin()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    LaunchedEffect(appViewModel, navController) {
        appViewModel.events.collect { event ->
            when (event) {
                AppEvent.NavigateToLogin -> {
                    SessionManager.onHandled()
                    navController.navigateToLogin()
                }
            }
        }
    }

    SessionExpiryEffect(navController = navController, currentRoute = currentRoute)

    var showExitDialog by remember { mutableStateOf(false) }
    LaunchedEffect(currentRoute) {
        showExitDialog = false
    }
    BackHandler(enabled = currentRoute == Routes.Login) { showExitDialog = true }
    BackHandler(enabled = currentRoute == Routes.OrderPager) { activity?.finish() }
    BackHandler(enabled = currentRoute == Routes.TableSelection) {
        appViewModel.navigateToLogin()
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.app_name)) },
            text = { Text(stringResource(R.string.exit_confirmation_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExitDialog = false
                        activity?.finish()
                    },
                ) {
                    Text(stringResource(R.string.close))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }

    NavHost(
        navController = navController,
        startDestination = Routes.Login,
        modifier = modifier,
    ) {
        composable(Routes.Login) {
            val loginViewModel: LoginViewModel = hiltViewModel()
            LoginRoute(
                viewModel = loginViewModel,
                onLoggedIn = {
                    navController.navigate(Routes.OrderPager) {
                        popUpTo(Routes.Login) { inclusive = true }
                    }
                },
                onTableOrderMode = {
                    navController.navigate(Routes.TableSelection) {
                        popUpTo(Routes.Login) { inclusive = true }
                    }
                },
                onUnsupportedMode = { mode ->
                    navController.navigate(Routes.unsupportedMode(mode))
                },
                onNeedsDeviceAddress = showDeviceAddress,
            )
        }

        composable(
            route = Routes.UnsupportedMode,
            arguments = listOf(
                navArgument(Routes.ModeArg) {
                    type = NavType.StringType
                    defaultValue = ""
                },
            ),
        ) { entry ->
            UnsupportedDeviceModeScreen(
                mode = entry.arguments?.getString(Routes.ModeArg).orEmpty(),
                onChangeDeviceAddress = showDeviceAddress,
                onBackToSignIn = { navController.popBackStack() },
            )
        }

        composable(Routes.TableSelection) {
            TableSelectionRoute(
                onBackToLogin = logout,
                onAddOrder = { tableId -> navController.navigate(Routes.tableOrder(tableId)) },
                onViewOrder = { tableId -> navController.navigate(Routes.tableBill(tableId)) },
            )
        }

        composable(
            route = Routes.TableOrder,
            arguments = listOf(
                navArgument(Routes.TableOrderArg) {
                    type = NavType.IntType
                    defaultValue = TableIdentity.INVALID_ID
                },
            ),
        ) { entry ->
            OrderFromTableRoute(
                tableId = entry.arguments?.getInt(Routes.TableOrderArg) ?: TableIdentity.INVALID_ID,
                onBack = { navController.popBackStack() },
                onLogout = logout,
                onOrderSent = { navController.popBackStack() },
            )
        }

        composable(
            route = Routes.TableBill,
            arguments = listOf(
                navArgument(Routes.TableOrderArg) {
                    type = NavType.IntType
                    defaultValue = TableIdentity.INVALID_ID
                },
            ),
        ) {
            TableBillRoute(
                onBack = { navController.popBackStack() },
                onLogout = logout,
                onBillPaid = { navController.popBackStack() },
            )
        }

        composable(Routes.OrderPager) {
            OrderPagerRoute(onLogout = logout)
        }
    }
}

@Composable
private fun SessionExpiryEffect(
    navController: NavHostController,
    currentRoute: String?,
) {
    val message by SessionManager.getSessionExpiredEvent().observeAsState()
    var dialogMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(message, currentRoute) {
        val value = message
        if (value.isNullOrEmpty()) return@LaunchedEffect
        if (currentRoute == Routes.Login) {
            SessionManager.onHandled()
        } else {
            dialogMessage = value
        }
    }

    dialogMessage?.let { value ->
        val forbidden = value.contains("403")
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    stringResource(
                        if (forbidden) R.string.session_forbidden_title
                        else R.string.session_expired_title,
                    ),
                )
            },
            text = {
                Text(
                    stringResource(
                        if (forbidden) R.string.session_forbidden_body
                        else R.string.session_expired_body,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        TokenManager.clearTokens()
                        ApiClient.reset()
                        SessionManager.onHandled()
                        dialogMessage = null
                        navController.navigateToLogin()
                    },
                ) {
                    Text(stringResource(R.string.login))
                }
            },
        )
    }
}

private fun NavHostController.navigateToLogin() {
    navigate(Routes.Login) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}

private object Routes {
    const val Login = "login"
    const val OrderPager = "order_pager"
    const val TableSelection = "table_selection"
    const val TableOrderArg = TableIdentity.ARG
    const val TableOrder = "table_order/{$TableOrderArg}"
    const val TableBill = "table_bill/{$TableOrderArg}"
    const val ModeArg = "mode"
    const val UnsupportedMode = "unsupported_mode/{$ModeArg}"

    fun unsupportedMode(mode: String): String = "unsupported_mode/${Uri.encode(mode)}"
    fun tableOrder(tableId: Int): String = "table_order/$tableId"
    fun tableBill(tableId: Int): String = "table_bill/$tableId"
}
