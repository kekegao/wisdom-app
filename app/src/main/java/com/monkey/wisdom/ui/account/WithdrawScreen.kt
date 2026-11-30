package com.monkey.wisdom.ui.account

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.monkey.wisdom.core.util.Formatters
import com.monkey.wisdom.di.ServiceLocator
import com.monkey.wisdom.ui.components.AppScaffold
import com.monkey.wisdom.ui.components.ErrorDialog
import com.monkey.wisdom.ui.components.SectionCard
import com.monkey.wisdom.ui.theme.BgCard
import com.monkey.wisdom.ui.theme.BgPage
import com.monkey.wisdom.ui.theme.BrandDanger
import com.monkey.wisdom.ui.theme.BrandSuccess
import com.monkey.wisdom.ui.theme.TextMuted
import com.monkey.wisdom.ui.theme.TextPrimary
import com.monkey.wisdom.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * 提现页（智运宝账户）。
 *
 * 已接入真实微信商家转账到零钱：可提现余额取账户可用余额，
 * 收款微信由服务端从已验签充值回调的绑定关系读取，客户端不传 openid。
 */
@Composable
fun WithdrawScreen(
    onBack: () -> Unit,
    onManageBank: () -> Unit,
    onDone: () -> Unit,
    viewModel: WithdrawViewModel = viewModel {
        WithdrawViewModel(
            accountRepository = ServiceLocator.accountRepository,
            localAccountStore = ServiceLocator.localAccountStore,
        )
    },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.refresh() }

    // 提现单处理中时轮询状态；成功后服务端会刷新账本与余额
    LaunchedEffect(state.withdrawOrder?.withdrawNo) {
        while (viewModel.isWithdrawPollingActive()) {
            delay(4_000)
            if (viewModel.isWithdrawPollingActive()) viewModel.refreshWithdrawStatus()
        }
    }

    ErrorDialog(message = state.balanceError, title = "余额同步失败", onDismiss = viewModel::consumeBalanceError)
    ErrorDialog(message = state.submitError, title = "提现提交失败", onDismiss = viewModel::consumeSubmitError)
    ErrorDialog(message = state.statusError, title = "提现状态", onDismiss = viewModel::consumeStatusError)

    AppScaffold(title = "提现", onBack = onBack) { padding ->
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
                // ==== 可提现余额 ====
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF22C55E), Color(0xFF15803D))))
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(text = "可提现余额（元）", color = Color(0xEBFFFFFF), fontSize = 13.sp)
                    Text(
                        text = Formatters.money(state.available),
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (state.loading) {
                        Text(text = "正在同步账户余额…", color = Color(0xB3FFFFFF), fontSize = 11.sp)
                    }
                }

                // ==== 提现金额 ====
                SectionCard {
                    MoneyInput(
                        value = state.amountText,
                        onValueChange = viewModel::onAmountChanged,
                        placeholder = "请输入提现金额",
                        trailing = {
                            Text(
                                text = "全部提现",
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = viewModel::fillAllAvailable)
                                    .background(BgPage)
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                color = TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        },
                    )
                    Text(
                        text = "单笔提现 ¥${WITHDRAW_MIN_AMOUNT.toPlainString()} ~ ¥${Formatters.money(WITHDRAW_MAX_AMOUNT)}",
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
                    if (state.showFeePreview) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(BgPage)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "到账金额（手续费 ¥${Formatters.money(WITHDRAW_FEE)}）",
                                color = TextSecondary,
                                fontSize = 13.sp,
                            )
                            Text(
                                text = "¥ ${Formatters.money(state.actualAmount)}",
                                color = TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // ==== 到账账户 ====
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "到账账户",
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "银行卡管理",
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onManageBank)
                                .background(BgPage)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            color = TextSecondary,
                            fontSize = 12.sp,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(BrandSuccess.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                        ) {
                            Text(text = "微", color = BrandSuccess, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "微信零钱",
                                color = TextPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "收款微信来自已绑定的微信充值账户",
                                color = TextMuted,
                                fontSize = 12.sp,
                            )
                        }
                        Text(
                            text = "微信支付",
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(BrandSuccess.copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            color = BrandSuccess,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Text(
                        text = "$WITHDRAW_ARRIVE_TEXT · 申请提交后资金将暂时冻结",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                        color = TextMuted,
                        fontSize = 12.sp,
                    )
                }

                // ==== 当前提现单 ====
                state.withdrawOrder?.let { order ->
                    SectionCard {
                        Text(
                            text = "提现单 ${order.withdrawNo}",
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = order.statusDesc ?: (if (state.refreshingStatus) "状态查询中…" else "处理中"),
                            modifier = Modifier.padding(top = 6.dp),
                            color = TextSecondary,
                            fontSize = 13.sp,
                        )
                        order.thirdPartyNo?.takeIf { it.isNotBlank() }?.let { no ->
                            Text(
                                text = "微信转账单号：$no",
                                modifier = Modifier.padding(top = 4.dp),
                                color = TextMuted,
                                fontSize = 11.sp,
                            )
                        }
                        Text(
                            text = if (state.refreshingStatus) "正在刷新状态…" else "点击刷新状态",
                            modifier = Modifier
                                .padding(top = 10.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = viewModel::checkWithdrawStatus)
                                .background(BgPage)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            color = BrandSuccess,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                // ==== 规则说明 ====
                Text(
                    text = "真实提现已接入微信商家转账：提交后资金先冻结，到账后自动扣减；失败或撤销会自动解冻退回可用余额。若尚未绑定微信收款账户，请先使用微信完成一笔充值。",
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
                    Text(text = if (state.submitting) "提交中…" else "确认提现", fontSize = 16.sp)
                }
            }
        }
    }

    state.successAmount?.let { amount ->
        AccountSuccessDialog(
            title = "提现成功",
            amount = amount,
            tip = "款项已通过微信商家转账发放至微信零钱，请留意微信到账通知",
            onDone = onDone,
        )
    }
}
