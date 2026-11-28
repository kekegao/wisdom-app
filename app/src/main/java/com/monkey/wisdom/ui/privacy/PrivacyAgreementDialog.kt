package com.monkey.wisdom.ui.privacy

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.monkey.wisdom.ui.theme.BrandDanger
import com.monkey.wisdom.ui.theme.BrandPrimary
import com.monkey.wisdom.ui.theme.BgCard
import com.monkey.wisdom.ui.theme.TextPrimary
import com.monkey.wisdom.ui.theme.TextSecondary

/** 官网用户协议地址 */
const val USER_AGREEMENT_URL = "https://www.mybaokeyun.com/user-agreement.html"

/** 官网隐私政策地址 */
const val PRIVACY_POLICY_URL = "https://www.mybaokeyun.com/privacy.html"

/** 用系统浏览器打开协议链接；与 AndroidManifest 的 <queries> 声明配套使用 */
fun openAgreementUrl(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "未找到可打开链接的浏览器", Toast.LENGTH_SHORT).show()
    }
}

/**
 * 首次启动隐私政策弹窗（合规硬要求：用户同意前不展示业务内容、不采集数据）。
 *
 * 交互规则：
 * - 点击「同意并进入」→ 记录同意状态并进入应用；
 * - 首次点击「退出」→ 弹窗内提示必须同意后才能使用；
 * - 再次点击「仍要退出」→ 退出应用；
 * - 自定义居中卡片样式，不可点空白处/返回键关闭，必须做出选择。
 */
@Composable
fun PrivacyAgreementDialog(
    onAgree: () -> Unit,
    onDisagree: () -> Unit,
) {
    val context = LocalContext.current
    var refuseTipShown by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { },
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .heightIn(max = 620.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(BgCard)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
        ) {
            Text(
                text = "温馨提示",
                modifier = Modifier.fillMaxWidth(),
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "欢迎您使用宝可运 APP！我们非常重视您的个人信息和隐私保护，我们将通过《隐私政策》帮助您了解我们收集、使用、存储、共享和保护个人信息的情况，以及您所享有的相关权利。\n" +
                    "1、为了更好地向您提供注册认证、发布货源、摘单接单、运单管理、资金结算等相关服务功能，我们会收集、使用必要的信息；\n" +
                    "2、基于您的授权，我们可能会获取您的位置等信息，您有权拒绝或取消授权；",
                color = TextPrimary,
                fontSize = 15.sp,
                lineHeight = 24.sp,
                textAlign = TextAlign.Start,
            )

            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Start,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(text = "请您阅读 ", color = TextPrimary, fontSize = 15.sp)
                Text(
                    text = "《用户协议》",
                    color = BrandPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier.clickable { openAgreementUrl(context, USER_AGREEMENT_URL) },
                )
                Text(text = " 和 ", color = TextPrimary, fontSize = 15.sp)
                Text(
                    text = "《隐私政策》",
                    color = BrandPrimary,
                    fontSize = 15.sp,
                    modifier = Modifier.clickable { openAgreementUrl(context, PRIVACY_POLICY_URL) },
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF22D3EE), BrandPrimary)))
                    .clickable(onClick = onAgree),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "同意并进入",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (refuseTipShown) "仍要退出" else "退出",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!refuseTipShown) {
                            refuseTipShown = true
                        } else {
                            onDisagree()
                        }
                    }
                    .padding(vertical = 10.dp),
                color = TextSecondary,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
            )

            if (refuseTipShown) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "您需要同意服务协议与隐私政策后才能使用宝可运；如仍不同意，请点击“仍要退出”。",
                    color = BrandDanger,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
