package com.monkey.wisdom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.monkey.wisdom.core.storage.PrivacyConsent
import com.monkey.wisdom.ui.WisdomApp
import com.monkey.wisdom.ui.privacy.PrivacyAgreementDialog
import com.monkey.wisdom.ui.theme.WisdomTheme

/**
 * 应用唯一宿主 Activity（单 Activity + Compose 架构）。
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WisdomTheme {
                // 合规要求：首次启动先弹出隐私政策征求同意；
                // 用户同意前不进入业务页面、不初始化业务、不发起任何网络请求。
                var agreed by remember { mutableStateOf(PrivacyConsent.isAgreed(applicationContext)) }
                if (agreed) {
                    WisdomApp(
                        // 用户在个人页撤回同意后，立刻回到协议确认页；业务界面不再组合
                        onConsentRevoked = { agreed = false },
                    )
                } else {
                    PrivacyAgreementDialog(
                        onAgree = {
                            PrivacyConsent.agree(applicationContext)
                            agreed = true
                        },
                        onDisagree = { finishAffinity() },
                    )
                }
            }
        }
    }
}
