package com.monkey.wisdom.ui.settings

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monkey.wisdom.ui.components.AppScaffold
import com.monkey.wisdom.ui.components.SectionCard
import com.monkey.wisdom.ui.theme.BrandPrimary
import com.monkey.wisdom.ui.theme.TextSecondary

/** 客服电话 */
const val CUSTOMER_SERVICE_PHONE = "18762671772"

/**
 * 帮助与客服页。
 *
 * 当前只展示客服电话，点击号码或按钮拉起系统拨号盘；后续可在此扩展帮助说明、在线客服等。
 */
@Composable
fun HelpSupportScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    fun dialCustomerService() {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$CUSTOMER_SERVICE_PHONE"))
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, "未找到拨号应用", Toast.LENGTH_SHORT).show()
        }
    }

    AppScaffold(
        title = "帮助与客服",
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            SectionCard {
                Text(
                    text = "客服电话",
                    modifier = Modifier.fillMaxWidth(),
                    color = TextSecondary,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = CUSTOMER_SERVICE_PHONE,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { dialCustomerService() }
                        .padding(vertical = 8.dp),
                    color = BrandPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "点击号码或下方按钮即可拨打",
                    modifier = Modifier.fillMaxWidth(),
                    color = TextSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { dialCustomerService() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                Text(text = "拨打客服电话", fontSize = 16.sp)
            }
        }
    }
}
