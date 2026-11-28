package com.monkey.wisdom.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monkey.wisdom.BuildConfig
import com.monkey.wisdom.ui.components.AppScaffold
import com.monkey.wisdom.ui.components.ClickableRow
import com.monkey.wisdom.ui.components.SectionCard
import com.monkey.wisdom.ui.navigation.AppRoute
import com.monkey.wisdom.ui.theme.BorderLight
import com.monkey.wisdom.ui.theme.BrandDanger
import com.monkey.wisdom.ui.theme.TextMuted

/**
 * 设置页：仅保留检查更新、帮助与客服，并在底部提供退出登录。
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
) {
    AppScaffold(
        title = "设置",
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            SectionCard {
                ClickableRow(
                    title = "检查更新",
                    onClick = { onNavigate(AppRoute.APP_UPDATE) },
                    trailing = { TrailingText(text = "v${BuildConfig.VERSION_NAME}") },
                )
                HorizontalDivider(color = BorderLight)
                ClickableRow(
                    title = "帮助与客服",
                    onClick = { onNavigate(AppRoute.HELP_SUPPORT) },
                    trailing = { Chevron() },
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            SectionCard(contentPadding = 0) {
                Text(
                    text = "退出登录",
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onLogout() }
                        .padding(vertical = 16.dp),
                    color = BrandDanger,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Chevron() {
    Text(text = "›", color = TextMuted, fontSize = 20.sp)
}

@Composable
private fun TrailingText(text: String) {
    Text(text = text, color = TextMuted, fontSize = 12.sp)
}
