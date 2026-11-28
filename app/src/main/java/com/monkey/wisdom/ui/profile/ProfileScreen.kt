package com.monkey.wisdom.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monkey.wisdom.BuildConfig
import com.monkey.wisdom.core.constants.UserType
import com.monkey.wisdom.core.storage.PrivacyConsent
import com.monkey.wisdom.data.model.UserInfo
import com.monkey.wisdom.ui.components.ConfirmDialog
import com.monkey.wisdom.ui.components.MessageDialog
import com.monkey.wisdom.ui.components.SectionCard
import com.monkey.wisdom.ui.components.showToast
import com.monkey.wisdom.ui.navigation.AppRoute
import com.monkey.wisdom.ui.privacy.PRIVACY_POLICY_URL
import com.monkey.wisdom.ui.privacy.USER_AGREEMENT_URL
import com.monkey.wisdom.ui.privacy.openAgreementUrl
import com.monkey.wisdom.ui.theme.BgPage
import com.monkey.wisdom.ui.theme.BrandDanger
import com.monkey.wisdom.ui.theme.TextMuted
import com.monkey.wisdom.ui.theme.TextPrimary
import com.monkey.wisdom.ui.theme.TextSecondary

/**
 * 「我的」页面（货主 / 司机共用，按角色展示不同入口）。
 *
 * 结构：用户信息卡 → 我的运单 → 资金与账户 → 更多服务 → 退出登录 → 版本信息。
 */
@Composable
fun ProfileScreen(
    user: UserInfo,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    onConsentRevoked: () -> Unit = {},
) {
    val context = LocalContext.current
    val isCarrier = user.userType == UserType.CARRIER
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showRevokeConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPage)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        // ==== 顶部角色卡：蓝色渐变，左端角色名，右端设置入口 ====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF3B82F6))))
                .padding(horizontal = 18.dp, vertical = 20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (isCarrier) "司机端" else "货主端",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "设置",
                    tint = Color.White,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable { onNavigate(AppRoute.SETTINGS) },
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ==== 我的运单 ====
        SectionCard {
            MenuRow(
                badge = "单",
                badgeBg = Color(0xFFDCFCE7),
                badgeFg = Color(0xFF16A34A),
                title = "我的运单",
                subtitle = if (isCarrier) "已摘运单 · 运输进度" else "发布记录 · 运输进度",
                onClick = {
                    onNavigate(
                        if (isCarrier) AppRoute.CARRIER_ORDER_LIST else AppRoute.PUBLISH_ORDER_LIST,
                    )
                },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ==== 资金与账户 ====
        GroupLabel(text = "资金与账户")
        SectionCard {
            MenuRow(
                badge = "宝",
                badgeBg = Color(0xFFE8F1FE),
                badgeFg = Color(0xFF3B82F6),
                title = "宝可运账户",
                subtitle = "充值提现 · 资金托管",
                onClick = { onNavigate(AppRoute.ACCOUNT) },
            )
            MenuRow(
                badge = "卡",
                badgeBg = Color(0xFFE0F2FE),
                badgeFg = Color(0xFF0284C7),
                title = "银行卡管理",
                subtitle = "绑卡 · 解绑",
                onClick = { onNavigate(AppRoute.BANK_LIST) },
            )
            MenuRow(
                badge = "收",
                badgeBg = Color(0xFFEDE9FE),
                badgeFg = Color(0xFF7C3AED),
                title = "收支明细",
                subtitle = "充值提现记录",
                onClick = { onNavigate(AppRoute.INCOME_EXPENSE_LIST) },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ==== 更多服务 ====
        GroupLabel(text = "更多服务")
        SectionCard {
            MenuRow(
                badge = "信",
                badgeBg = Color(0xFFFFF7ED),
                badgeFg = Color(0xFFEA580C),
                title = "我的消息",
                subtitle = "系统通知 · 交易提醒",
                onClick = { showToast(context, "功能建设中，敬请期待") },
            )
            MenuRow(
                badge = "新",
                badgeBg = Color(0xFFE0F2FE),
                badgeFg = Color(0xFF0369A1),
                title = "检查更新",
                subtitle = "当前版本 v${BuildConfig.VERSION_NAME}",
                onClick = { onNavigate(AppRoute.APP_UPDATE) },
            )
            MenuRow(
                badge = "协",
                badgeBg = Color(0xFFE8F1FE),
                badgeFg = Color(0xFF3B82F6),
                title = "用户协议",
                subtitle = "查看最新版本",
                onClick = { openAgreementUrl(context, USER_AGREEMENT_URL) },
            )
            MenuRow(
                badge = "隐",
                badgeBg = Color(0xFFE0F2FE),
                badgeFg = Color(0xFF0284C7),
                title = "隐私政策",
                subtitle = "查看最新版本 · 管理授权",
                onClick = { openAgreementUrl(context, PRIVACY_POLICY_URL) },
            )
            MenuRow(
                badge = "撤",
                badgeBg = Color(0xFFFEE2E2),
                badgeFg = BrandDanger,
                title = "撤回隐私同意",
                subtitle = "撤回后需重新同意才能使用",
                onClick = { showRevokeConfirm = true },
            )
            MenuRow(
                badge = "关",
                badgeBg = Color(0xFFF3F4F6),
                badgeFg = Color(0xFF6B7280),
                title = "关于宝可运",
                subtitle = "www.mybaokeyun.com",
                onClick = { showAbout = true },
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // ==== 退出登录 ====
        SectionCard(contentPadding = 0) {
            Text(
                text = "退出登录",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLogoutConfirm = true }
                    .padding(vertical = 15.dp),
                color = BrandDanger,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "宝可运 · 网络货运平台 v${BuildConfig.VERSION_NAME}",
            modifier = Modifier.fillMaxWidth(),
            color = TextMuted,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showLogoutConfirm) {
        ConfirmDialog(
            title = "退出登录",
            message = "确定要退出当前账号吗？",
            confirmText = "退出",
            confirmColor = BrandDanger,
            onConfirm = {
                showLogoutConfirm = false
                onLogout()
            },
            onDismiss = { showLogoutConfirm = false },
        )
    }

    if (showRevokeConfirm) {
        ConfirmDialog(
            title = "撤回隐私政策同意",
            message = "撤回后应用将返回协议确认页，重新同意后才能继续使用。" +
                "撤回不影响此前已完成的业务操作，但我们将停止基于该同意继续处理您的个人信息。",
            confirmText = "撤回同意",
            confirmColor = BrandDanger,
            onConfirm = {
                showRevokeConfirm = false
                PrivacyConsent.revoke(context)
                onConsentRevoked()
            },
            onDismiss = { showRevokeConfirm = false },
        )
    }

    if (showAbout) {
        MessageDialog(
            title = "关于宝可运",
            message = "宝可运是一款网络货运平台 App：货主在线发布货源、运费平台托管；" +
                "承运方一键摘单、车辆司机在线管理；运输全程可视，结算开票合规闭环。\n\n" +
                "官网：www.mybaokeyun.com",
            onDismiss = { showAbout = false },
        )
    }
}

/** 分组小标题 */
@Composable
private fun GroupLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        color = TextMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
    )
}

/** 带彩色文字角标的菜单行（与首页「我的服务」宫格风格一致） */
@Composable
private fun MenuRow(
    badge: String,
    badgeBg: Color,
    badgeFg: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(badgeBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = badge,
                color = badgeFg,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, color = TextPrimary, fontSize = 15.sp)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = TextSecondary, fontSize = 12.sp)
        }

        Text(text = "›", color = TextMuted, fontSize = 20.sp)
    }
}
