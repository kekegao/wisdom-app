package com.monkey.wisdom.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monkey.wisdom.ui.theme.BrandPrimary
import com.monkey.wisdom.ui.theme.BgBottomNav
import com.monkey.wisdom.ui.theme.TextSecondary

/**
 * 底部导航单个 tab 配置。
 */
data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * 首页底部导航栏（首页 / 去发单·找货源 / 我的）。
 *
 * 仅在一级 tab 页面展示，由 WisdomApp 根据当前路由与角色控制；
 * 选中态使用品牌蓝高亮，未选中为灰色。
 */
@Composable
fun BottomNavBar(
    tabs: List<BottomTab>,
    currentRoute: String?,
    onSelect: (BottomTab) -> Unit,
) {
    NavigationBar(
        containerColor = BgBottomNav,
        tonalElevation = 0.dp,
    ) {
        tabs.forEach { tab ->
            val selected = tab.route == currentRoute
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(tab) },
                icon = {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = BrandPrimary,
                    selectedTextColor = BrandPrimary,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = BrandPrimary.copy(alpha = 0.12f),
                ),
            )
        }
    }
}
