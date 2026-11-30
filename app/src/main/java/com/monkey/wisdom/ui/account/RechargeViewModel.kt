package com.monkey.wisdom.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monkey.wisdom.core.common.AppResult
import com.monkey.wisdom.core.util.Formatters
import com.monkey.wisdom.data.model.RechargeOrder
import com.monkey.wisdom.data.repository.AccountRepository
import com.monkey.wisdom.data.repository.LocalAccountStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

/** 支付渠道：当前仅微信支付可用，其余保留展示位 */
data class PayChannel(
    val id: String,
    val name: String,
    val desc: String,
    val enabled: Boolean = true,
)

/** 可选的支付渠道，与 Web 端 `recharge.vue` 的 payChannels 展示保持一致 */
val PAY_CHANNELS: List<PayChannel> = listOf(
    PayChannel("wechat", "微信支付", "微信安全支付"),
    PayChannel("alipay", "支付宝", "暂未开放", enabled = false),
    PayChannel("bank", "银行卡", "暂未开放", enabled = false),
)

/** 快捷充值金额档位 */
val RECHARGE_QUICK_AMOUNTS: List<Int> = listOf(100, 200, 500, 1000, 2000)

/** 单笔充值上限（元） */
val RECHARGE_MAX_AMOUNT: BigDecimal = BigDecimal("50000")

/**
 * 充值页状态。
 *
 * 校验规则与 Web 端 `recharge.vue` 一致：金额 > 0 且不超过单笔上限。
 */
data class RechargeUiState(
    /** 充值金额（字符串便于输入控制） */
    val amountText: String = "",
    /** 当前选中的支付渠道 */
    val channel: String = PAY_CHANNELS.first().id,
    val submitting: Boolean = false,
    /** 微信 Native 下单成功后展示二维码 */
    val paymentOrder: RechargeOrder? = null,
    /** 状态轮询中 */
    val refreshingStatus: Boolean = false,
    /** 充值成功金额，非空时展示成功弹层 */
    val successAmount: BigDecimal? = null,
    /** 下单失败提示 */
    val submitError: String? = null,
    /** 支付状态查询失败提示 */
    val statusError: String? = null,
) {

    /** 解析后的充值金额（两位小数） */
    val amount: BigDecimal get() = parseAmountInput(amountText)

    /** 输入校验提示 */
    val errorText: String
        get() = when {
            amountText.isEmpty() -> ""
            amount <= BigDecimal.ZERO -> "请输入大于 0 的充值金额"
            amount > RECHARGE_MAX_AMOUNT -> "单笔充值金额不能超过 ¥${Formatters.money(RECHARGE_MAX_AMOUNT)}"
            channel != PAY_CHANNELS.first().id -> "当前仅支持微信支付"
            else -> ""
        }

    /** 错误区文案：优先展示输入校验，其次展示接口失败提示 */
    val errorTextOrSubmitError: String
        get() = errorText.ifEmpty { (submitError ?: statusError).orEmpty() }

    /** 是否命中快捷金额 */
    fun isQuick(quick: Int): Boolean = amount.compareTo(BigDecimal(quick)) == 0

    val canSubmit: Boolean
        get() = !submitting && !refreshingStatus && successAmount == null && paymentOrder == null &&
            errorText.isEmpty() && amount > BigDecimal.ZERO
}

/**
 * 充值 ViewModel。
 *
 * 1. 调用 POST rechargeTrade/recharge 创建微信 Native 订单，拿到 code_url；
 * 2. 页面展示二维码并轮询 GET rechargeTrade/status；
 * 3. 状态变为 4 充值成功后，刷新账户余额快照并展示成功弹层。
 */
class RechargeViewModel(
    private val accountRepository: AccountRepository,
    private val localAccountStore: LocalAccountStore,
) : ViewModel() {

    private val _state = MutableStateFlow(RechargeUiState())
    val state: StateFlow<RechargeUiState> = _state.asStateFlow()

    fun onAmountChanged(text: String) = _state.update {
        it.copy(amountText = text, submitError = null, statusError = null)
    }

    /** 点击快捷金额 */
    fun selectQuickAmount(amount: Int) = _state.update {
        it.copy(amountText = amount.toString(), submitError = null, statusError = null)
    }

    fun selectChannel(channelId: String) {
        if (PAY_CHANNELS.firstOrNull { it.id == channelId }?.enabled != true) return
        _state.update { it.copy(channel = channelId) }
    }

    /** 关闭充值下单失败弹窗 */
    fun consumeSubmitError() = _state.update { it.copy(submitError = null) }

    /** 关闭状态查询失败弹窗 */
    fun consumeStatusError() = _state.update { it.copy(statusError = null) }

    /** 用户主动关闭二维码弹层，后续可重新下单 */
    fun dismissPayment() = _state.update {
        it.copy(paymentOrder = null, refreshingStatus = false, statusError = null)
    }

    /** 供页面轮询判断是否还需要继续查询 */
    fun isPaymentPollingActive(): Boolean {
        val order = _state.value.paymentOrder ?: return false
        return order.isPending
    }

    /** 用户点击「我已完成支付」 */
    fun checkPayment() {
        viewModelScope.launch { refreshPaymentStatus() }
    }

    /** 提交充值：创建微信订单，不直接加余额 */
    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, submitError = null, statusError = null) }
            when (val result = accountRepository.recharge(current.amount.toDouble())) {
                is AppResult.Success -> {
                    val order = result.data
                    if (order.codeUrl.isNullOrBlank()) {
                        _state.update {
                            it.copy(submitting = false, submitError = "微信支付二维码为空，请稍后重试")
                        }
                        return@launch
                    }
                    _state.update {
                        it.copy(
                            submitting = false,
                            paymentOrder = order,
                            submitError = null,
                            statusError = null,
                        )
                    }
                    if (!order.isPending) {
                        applyFinalOutcome(order)
                    }
                }

                is AppResult.Failure -> _state.update {
                    it.copy(submitting = false, submitError = result.message)
                }
            }
        }
    }

    /** 查询充值单状态；失败时保留二维码，允许用户重试 */
    suspend fun refreshPaymentStatus() {
        val current = _state.value.paymentOrder ?: return
        if (!current.isPending || _state.value.refreshingStatus) return

        _state.update { it.copy(refreshingStatus = true, statusError = null) }
        when (val result = accountRepository.queryRechargeStatus(current.rechargeNo)) {
            is AppResult.Success -> {
                val order = result.data
                _state.update { it.copy(paymentOrder = order, refreshingStatus = false) }
                applyFinalOutcome(order)
            }

            is AppResult.Failure -> _state.update {
                it.copy(refreshingStatus = false, statusError = result.message)
            }
        }
    }

    /** 终态处理：成功后刷新余额，失败后关闭二维码并提示重新发起 */
    private suspend fun applyFinalOutcome(order: RechargeOrder) {
        when (order.status) {
            RechargeOrder.STATUS_SUCCESS -> {
                refreshBalanceSnapshot()
                _state.update {
                    it.copy(
                        successAmount = order.amount?.takeIf { amount -> amount > BigDecimal.ZERO }
                            ?: it.amount,
                        paymentOrder = null,
                        refreshingStatus = false,
                        statusError = null,
                    )
                }
            }

            RechargeOrder.STATUS_FAILED,
            RechargeOrder.STATUS_CLOSED,
            RechargeOrder.STATUS_REVERSED,
            -> _state.update {
                it.copy(
                    paymentOrder = null,
                    refreshingStatus = false,
                    statusError = order.statusDesc ?: "充值未完成，请重新发起",
                )
            }
        }
    }

    /** 入账成功后从服务端刷新账户快照，失败不影响成功提示，账户页下次进入会再查 */
    private suspend fun refreshBalanceSnapshot() {
        when (val result = accountRepository.queryBalance()) {
            is AppResult.Success -> localAccountStore.saveBalanceSnapshot(result.data)
            is AppResult.Failure -> Unit
        }
    }
}
