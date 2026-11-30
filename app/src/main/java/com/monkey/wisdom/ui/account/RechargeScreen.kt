package com.monkey.wisdom.ui.account

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.monkey.wisdom.core.util.Formatters
import com.monkey.wisdom.data.model.RechargeOrder
import com.monkey.wisdom.di.ServiceLocator
import com.monkey.wisdom.ui.components.AppScaffold
import com.monkey.wisdom.ui.components.ErrorDialog
import com.monkey.wisdom.ui.components.SectionCard
import com.monkey.wisdom.ui.theme.BgCard
import com.monkey.wisdom.ui.theme.BgPage
import com.monkey.wisdom.ui.theme.BorderLight
import com.monkey.wisdom.ui.theme.BrandDanger
import com.monkey.wisdom.ui.theme.TextMuted
import com.monkey.wisdom.ui.theme.TextPrimary
import com.monkey.wisdom.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * 充值页（宝可运账户）。
 *
 * 提交后展示微信支付二维码，自动轮询订单状态；
 * 只有回调入账成功（status=4）后才刷新余额并展示成功弹层。
 */
@Composable
fun RechargeScreen(
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: RechargeViewModel = viewModel {
        RechargeViewModel(ServiceLocator.accountRepository, ServiceLocator.localAccountStore)
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // 二维码弹层存在且订单未终态时，每 2 秒查询一次；弹层关闭/终态后 LaunchedEffect 自动取消。
    LaunchedEffect(state.paymentOrder?.rechargeNo) {
        while (viewModel.isPaymentPollingActive()) {
            delay(2_000)
            if (viewModel.isPaymentPollingActive()) {
                viewModel.refreshPaymentStatus()
            }
        }
    }

    ErrorDialog(
        message = state.submitError ?: state.statusError,
        title = "充值失败",
        onDismiss = {
            viewModel.consumeSubmitError()
            viewModel.consumeStatusError()
        },
    )

    AppScaffold(title = "充值", onBack = onBack) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // ==== 充值金额 ====
                SectionCard {
                    Text(
                        text = "充值金额",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    MoneyInput(
                        value = state.amountText,
                        onValueChange = viewModel::onAmountChanged,
                        modifier = Modifier.padding(top = 10.dp),
                        placeholder = "请输入充值金额",
                    )
                    QuickAmountRow(
                        amounts = RECHARGE_QUICK_AMOUNTS,
                        currentAmount = state.amount.toDouble(),
                        onSelect = viewModel::selectQuickAmount,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    Text(
                        text = "单笔充值 ¥0.01 ~ ¥${Formatters.money(RECHARGE_MAX_AMOUNT)}，请确认金额后再付款",
                        modifier = Modifier.padding(top = 10.dp),
                        color = TextMuted,
                        fontSize = 12.sp,
                    )
                    if (state.errorText.isNotEmpty()) {
                        Text(
                            text = state.errorText,
                            modifier = Modifier.padding(top = 6.dp),
                            color = BrandDanger,
                            fontSize = 12.sp,
                        )
                    }
                }

                // ==== 支付方式 ====
                SectionCard {
                    Text(
                        text = "支付方式",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    PAY_CHANNELS.forEach { channel ->
                        PayChannelRow(
                            channel = channel,
                            selected = state.channel == channel.id,
                            enabled = channel.enabled,
                            onClick = { viewModel.selectChannel(channel.id) },
                        )
                    }
                }

                // ==== 说明 ====
                Text(
                    text = "当前仅开放微信扫码充值。提交后请用微信扫描二维码完成支付，支付成功并收到微信回调后余额会自动到账。",
                    modifier = Modifier.padding(horizontal = 4.dp),
                    color = TextMuted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                )
            }

            // ==== 底部操作栏 ====
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgCard)
                    .padding(12.dp),
            ) {
                Button(
                    onClick = viewModel::submit,
                    enabled = state.canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(text = if (state.submitting) "下单中…" else "立即充值", fontSize = 16.sp)
                }
            }
        }
    }

    state.paymentOrder?.let { order ->
        WechatPayQrDialog(
            order = order,
            checking = state.refreshingStatus,
            onCheck = viewModel::checkPayment,
            onDismiss = viewModel::dismissPayment,
        )
    }

    state.successAmount?.let { amount ->
        AccountSuccessDialog(
            title = "充值成功",
            amount = amount,
            tip = "已到账宝可运账户可用余额",
            onDone = onDone,
        )
    }
}

/** 支付方式行 */
@Composable
private fun PayChannelRow(
    channel: PayChannel,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(BgPage),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = channelBadgeText(channel.id),
                color = channelAccent(channel.id),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = channel.name,
            color = if (enabled) TextPrimary else TextMuted,
            fontSize = 14.sp,
        )
        Text(text = channel.desc, color = TextMuted, fontSize = 12.sp)
        Spacer(modifier = Modifier.weight(1f))
        if (enabled) {
            RadioDot(selected = selected)
        }
    }
}

/** 单选圆点 */
@Composable
private fun RadioDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(20.dp)
            .clip(CircleShape)
            .border(
                width = 2.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else BorderLight,
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

/** 微信扫码支付弹层 */
@Composable
private fun WechatPayQrDialog(
    order: RechargeOrder,
    checking: Boolean,
    onCheck: () -> Unit,
    onDismiss: () -> Unit,
) {
    val qrImage = remember(order.codeUrl) { order.codeUrl?.let(::generateQrImage) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "微信扫码支付", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "请使用微信扫描二维码完成支付",
                    color = TextPrimary,
                    fontSize = 14.sp,
                )
                val amountText = order.amount?.let { Formatters.money(it) } ?: "--"
                Text(
                    text = "充值金额：¥$amountText",
                    color = BrandDanger,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                if (qrImage != null) {
                    Image(
                        bitmap = qrImage,
                        contentDescription = "微信支付二维码",
                        modifier = Modifier
                            .size(220.dp)
                            .background(Color.White)
                            .padding(8.dp),
                    )
                } else {
                    Text(
                        text = order.codeUrl.orEmpty(),
                        color = TextSecondary,
                        fontSize = 12.sp,
                    )
                }
                Text(
                    text = "充值单号：${order.rechargeNo}",
                    color = TextMuted,
                    fontSize = 12.sp,
                )
                Text(
                    text = "当前状态：${order.statusDesc ?: "待支付"}",
                    color = TextMuted,
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCheck, enabled = !checking) {
                Text(text = if (checking) "查询中…" else "我已完成支付")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "稍后支付")
            }
        },
    )
}

/** 用 ZXing 把微信 code_url 生成二维码位图 */
private fun generateQrImage(content: String): ImageBitmap? = runCatching {
    val size = 512
    val hints = mapOf<EncodeHintType, Any>(
        EncodeHintType.CHARACTER_SET to "UTF-8",
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
        EncodeHintType.MARGIN to 1,
    )
    val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(
                x,
                y,
                if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE,
            )
        }
    }
    bitmap.asImageBitmap()
}.getOrNull()

private fun channelBadgeText(channelId: String): String = when (channelId) {
    "wechat" -> "微"
    "alipay" -> "支"
    else -> "银"
}

private fun channelAccent(channelId: String): Color = when (channelId) {
    "wechat" -> Color(0xFF22C55E)
    "alipay" -> Color(0xFF2563EB)
    else -> Color(0xFFF59E0B)
}
