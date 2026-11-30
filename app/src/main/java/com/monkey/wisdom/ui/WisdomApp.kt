package com.monkey.wisdom.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.monkey.wisdom.core.constants.UserType
import com.monkey.wisdom.core.storage.SessionExpiredBus
import com.monkey.wisdom.core.storage.UserSession
import com.monkey.wisdom.data.model.UserInfo
import com.monkey.wisdom.ui.account.AccountScreen
import com.monkey.wisdom.ui.account.BankListScreen
import com.monkey.wisdom.ui.account.IncomeExpenseScreen
import com.monkey.wisdom.ui.account.RechargeScreen
import com.monkey.wisdom.ui.account.WithdrawScreen
import com.monkey.wisdom.ui.components.BottomNavBar
import com.monkey.wisdom.ui.components.BottomTab
import com.monkey.wisdom.ui.home.CarrierHomeScreen
import com.monkey.wisdom.ui.home.ShipperHomeScreen
import com.monkey.wisdom.ui.login.LoginScreen
import com.monkey.wisdom.ui.navigation.AppRoute
import com.monkey.wisdom.ui.order.CarrierAcceptOrderScreen
import com.monkey.wisdom.ui.order.CarrierOrderListScreen
import com.monkey.wisdom.ui.order.PublishOrderListScreen
import com.monkey.wisdom.ui.order.PublishOrderScreen
import com.monkey.wisdom.ui.profile.ProfileScreen
import com.monkey.wisdom.ui.settings.HelpSupportScreen
import com.monkey.wisdom.ui.settings.SettingsScreen
import com.monkey.wisdom.ui.theme.BgPage
import com.monkey.wisdom.ui.update.AppUpdateHost
import com.monkey.wisdom.ui.update.AppUpdateScreen

/**
 * 应用组合根。
 *
 * 未登录展示登录页；登录后按 userType 进入货主端 / 承运方端首页，
 * 并通过 Navigation Compose 管理业务流程内跳转。
 */
@Composable
fun WisdomApp(
    onConsentRevoked: () -> Unit = {},
) {
    var currentUser by remember { mutableStateOf(UserSession.currentUser) }
    var expiredMessage by remember { mutableStateOf<String?>(null) }
    val user = currentUser

    // 会话过期（HTTP 401 / 业务码 401）：清空登录态并回退到登录页，登录页顶部提示原因
    LaunchedEffect(Unit) {
        SessionExpiredBus.events.collect { message ->
            expiredMessage = message
            currentUser = null
        }
    }

    // 未登录展示登录页；协议勾选默认未选中，由用户主动勾选
    if (user == null) {
        LoginScreen(
            onLoginSuccess = { loggedInUser -> currentUser = loggedInUser },
            hintMessage = expiredMessage,
            onHintShown = { expiredMessage = null },
        )
    } else {
        MainNavHost(
            user = user,
            onLogout = {
                UserSession.clear()
                currentUser = null
            },
            onConsentRevoked = onConsentRevoked,
        )
    }
}

@Composable
private fun MainNavHost(
    user: UserInfo,
    onLogout: () -> Unit,
    onConsentRevoked: () -> Unit,
) {
    val navController = rememberNavController()
    val startRoute = if (user.userType == UserType.CARRIER) AppRoute.CARRIER_HOME else AppRoute.SHIPPER_HOME
    val navigate: (String) -> Unit = { route -> navController.navigate(route) }
    val back: () -> Unit = { navController.popBackStack() }

    // ==== 底部导航：货主[首页/去发单/我的]，司机[首页/找货源/我的] ====
    val isCarrier = user.userType == UserType.CARRIER
    val tabs = listOf(
        BottomTab(
            route = startRoute,
            label = "首页",
            icon = Icons.Filled.Home,
        ),
        BottomTab(
            route = if (isCarrier) AppRoute.CARRIER_ACCEPT_ORDER else AppRoute.PUBLISH_ORDER,
            label = if (isCarrier) "找货源" else "去发单",
            icon = if (isCarrier) Icons.Filled.Search else Icons.Filled.AddCircle,
        ),
        BottomTab(route = AppRoute.PROFILE, label = "我的", icon = Icons.Filled.Person),
    )
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in tabs.map { it.route }
    val selectTab: (BottomTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            // 切换 tab 时回到起点并复用页面状态，避免返回栈随切换无限堆叠
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    // 启动后静默检查更新：有新版本才弹窗，无新版本不打扰
    AppUpdateHost()

    Scaffold(
        containerColor = BgPage,
        // 不消费系统 insets，交给各页面自身的 Scaffold 处理；
        // 仅在底部导航栏存在时把其高度补给 NavHost，避免内容被遮挡
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                BottomNavBar(tabs = tabs, currentRoute = currentRoute, onSelect = selectTab)
            }
        },
    ) { innerPadding ->
    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
    ) {
        composable(AppRoute.SHIPPER_HOME) {
            ShipperHomeScreen(user = user, onNavigate = navigate, onLogout = onLogout)
        }
        composable(AppRoute.CARRIER_HOME) {
            CarrierHomeScreen(user = user, onNavigate = navigate, onLogout = onLogout)
        }
        composable(AppRoute.PROFILE) {
            ProfileScreen(
                user = user,
                onNavigate = navigate,
                onLogout = onLogout,
                onConsentRevoked = onConsentRevoked,
            )
        }

        // ==== 运单 ====
        composable(AppRoute.PUBLISH_ORDER) {
            PublishOrderScreen(
                onBack = back,
                // 发布成功后直接回到订单列表：弹出发布页，避免回退又停在已提交的表单
                onViewOrders = {
                    navController.navigate(AppRoute.PUBLISH_ORDER_LIST) {
                        popUpTo(AppRoute.PUBLISH_ORDER) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
        composable(AppRoute.PUBLISH_ORDER_LIST) {
            PublishOrderListScreen(
                onBack = back,
                onPublish = { navigate(AppRoute.PUBLISH_ORDER) },
            )
        }
        composable(AppRoute.CARRIER_ACCEPT_ORDER) {
            CarrierAcceptOrderScreen(
                onBack = back,
                onViewOrders = { navigate(AppRoute.CARRIER_ORDER_LIST) },
            )
        }
        composable(AppRoute.CARRIER_ORDER_LIST) {
            CarrierOrderListScreen(
                onBack = back,
                onFindSource = { navigate(AppRoute.CARRIER_ACCEPT_ORDER) },
            )
        }

        // ==== 账户 ====
        composable(AppRoute.ACCOUNT) {
            AccountScreen(
                onBack = back,
                onRecharge = { navigate(AppRoute.RECHARGE) },
                onWithdraw = { navigate(AppRoute.WITHDRAW) },
                onBankList = { navigate(AppRoute.BANK_LIST) },
                // 我的运单：按角色进入对应运单列表（货主看发布单，承运方看接单）
                onMyOrder = {
                    navigate(
                        if (user.userType == UserType.CARRIER) {
                            AppRoute.CARRIER_ORDER_LIST
                        } else {
                            AppRoute.PUBLISH_ORDER_LIST
                        },
                    )
                },
            )
        }
        composable(AppRoute.RECHARGE) {
            RechargeScreen(onBack = back, onDone = back)
        }
        composable(AppRoute.WITHDRAW) {
            WithdrawScreen(
                onBack = back,
                onManageBank = { navigate(AppRoute.BANK_LIST) },
                onDone = back,
            )
        }
        composable(AppRoute.BANK_LIST) {
            BankListScreen(onBack = back)
        }
        composable(AppRoute.INCOME_EXPENSE_LIST) {
            IncomeExpenseScreen(onBack = back)
        }

        // ==== 其他 ====
        composable(AppRoute.APP_UPDATE) {
            AppUpdateScreen(onBack = back)
        }
        composable(AppRoute.SETTINGS) {
            SettingsScreen(
                onBack = back,
                onNavigate = navigate,
                onLogout = onLogout,
            )
        }
        composable(AppRoute.HELP_SUPPORT) {
            HelpSupportScreen(onBack = back)
        }
    }
    }
}
