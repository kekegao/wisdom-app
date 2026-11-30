package com.monkey.wisdom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.monkey.wisdom.core.storage.PrivacyConsent
import com.monkey.wisdom.core.storage.UserSession
import com.monkey.wisdom.ui.WisdomApp
import com.monkey.wisdom.ui.privacy.PrivacyAgreementDialog
import com.monkey.wisdom.ui.theme.BgPage
import com.monkey.wisdom.ui.theme.WisdomTheme

/**
 * 应用唯一宿主 Activity（单 Activity + Compose 架构）。
 *
 * 合规门禁：首次启动/政策更新/撤回同意后，只展示隐私政策弹窗；
 * 用户明确点击「同意」前，不创建登录页、不进入任何业务页面、不发起网络请求。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WisdomTheme {
                var consentAgreed by remember { mutableStateOf(PrivacyConsent.isAgreed(applicationContext)) }

                if (!consentAgreed) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(BgPage),
                    )
                    PrivacyAgreementDialog(
                        onAgree = {
                            PrivacyConsent.agree(applicationContext)
                            consentAgreed = true
                        },
                        onDisagree = { finish() },
                    )
                } else {
                    WisdomApp(
                        // 用户撤回同意后立即清除本地会话并回到隐私弹窗，不再处理用户信息
                        onConsentRevoked = {
                            UserSession.clear()
                            consentAgreed = false
                        },
                    )
                }
            }
        }
    }
}
