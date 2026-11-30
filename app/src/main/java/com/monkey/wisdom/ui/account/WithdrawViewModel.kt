package com.monkey.wisdom.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.monkey.wisdom.core.common.AppResult
import com.monkey.wisdom.core.util.Formatters
import com.monkey.wisdom.data.model.WithdrawOrder
import com.monkey.wisdom.data.repository.AccountRepository
import com.monkey.wisdom.data.repository.LocalAccountStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

/** 单笔提现下限（元） */
val WITHDRAW_MIN_AMOUNT: BigDecimal = BigDecimal.ONE

/** 单笔提现上限（元） */
val WITHDRAW_MAX_AMOUNT: BigDecimal = BigDecimal("20000")

/** 手续费（元，当前免费） */
val WITHDRAW_FEE: BigDecimal = BigDecimal.ZERO

/** 到账时效文案 */
const val WITHDRAW_ARRIVE_TEXT = "请在微信中确认收款，通常即时到账"

/**
 * 提现页状态。
 *
 * 校验规则：金额 ≥ 1 元、不超过单笔上限、不超过可提现余额。
 */
data class WithdrawUiState(
    /** 余额加载中 */
    val loading: Boolean = false,
    /** 可提现余额（元）：优先服务端可用余额，失败时回落本地快照 */
    val available: BigDecimal = BigDecimal.ZERO,
    /** 提现金额（字符串便于输入控制） */
    val amountText: String = "",
    val submitting: Boolean = false,
    /** 已提交的提现单，非空时页面展示进度并轮询 */
    val withdrawOrder: WithdrawOrder? = null,
    /** 提现状态轮询中 */
    val refreshingStatus: Boolean = false,
    /** 提现成功金额，非空时展示成功弹层 */
    val successAmount: BigDecimal? = null,
    /** 余额同步失败提示 */
    val balanceError: String? = null,
    /** 提现提交失败提示 */
    val submitError: String? = null,
    /** 提现状态查询失败提示（终态失败也显示在这里） */
    val statusError: String? = null,
) {

    /** 解析后的提现金额 */
    val amount: BigDecimal get() = parseAmountInput(amountText)

    /** 实际到账金额（扣除手续费） */
    val actualAmount: BigDecimal get() = (amount - WITHDRAW_FEE).max(BigDecimal.ZERO)

    /** 输入校验提示 */
    val errorText: String
        get() = when {
            amountText.isEmpty() -> ""
            amount < WITHDRAW_MIN_AMOUNT -> "提现金额不能低于 ¥${WITHDRAW_MIN_AMOUNT.toPlainString()}"
            amount > WITHDRAW_MAX_AMOUNT -> "单笔提现金额不能超过 ¥${Formatters.money(WITHDRAW_MAX_AMOUNT)}"
            amount > available -> "提现金额超出可提现余额"
            else -> ""
        }

    /** 是否展示到账金额预览 */
    val showFeePreview: Boolean get() = amountText.isNotEmpty() && amount >= WITHDRAW_MIN_AMOUNT && errorText.isEmpty()

    /** 是否可提交：金额合法且未在提交/轮询中 */
    val canSubmit: Boolean
        get() = !submitting && !refreshingStatus && successAmount == null && withdrawOrder == null &&
            errorText.isEmpty() && amount >= WITHDRAW_MIN_AMOUNT
}

/**
 * 提现 ViewModel。
 *
 * 1. POST withdrawTrade/withdraw 创建微信商家转账单，服务端先冻结可用余额；
 * 2. 页面轮询 GET withdrawTrade/status，服务端通过回调/主动查单确认终态；
 * 3. 成功后刷新账户余额快照，失败/撤销后服务端自动解冻。
 */
class WithdrawViewModel(
    private val accountRepository: AccountRepository,
    private val localAccountStore: LocalAccountStore,
) : ViewModel() {

    private val _state = MutableStateFlow(WithdrawUiState())
    val state: StateFlow<WithdrawUiState> = _state.asStateFlow()

    /** 进入页面：本地快照兜底 + 服务端余额覆盖 */
    fun refresh() {
        _state.update {
            it.copy(available = Formatters.toAmount(localAccountStore.loadBalanceSnapshot().availableAmount))
        }
        syncBalanceFromServer()
    }

    /** 查询服务端最新可用余额，失败时保留本地兜底数据 */
    fun syncBalanceFromServer() {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, balanceError = null) }
            when (val result = accountRepository.queryBalance()) {
                is AppResult.Success -> {
                    val account = result.data
                    localAccountStore.saveBalanceSnapshot(account)
                    _state.update {
                        it.copy(
                            loading = false,
                            balanceError = null,
                            available = Formatters.toAmount(account.availableAmount),
                        )
                    }
                }

                is AppResult.Failure -> _state.update {
                    it.copy(loading = false, balanceError = result.message)
                }
            }
        }
    }

    fun consumeBalanceError() = _state.update { it.copy(balanceError = null) }
    fun consumeSubmitError() = _state.update { it.copy(submitError = null) }
    fun consumeStatusError() = _state.update { it.copy(statusError = null) }

    fun onAmountChanged(text: String) {
        _state.update { it.copy(amountText = text, submitError = null) }
    }

    /** 一键填入全部可用余额 */
    fun fillAllAvailable() {
        _state.update { it.copy(amountText = it.available.toInputText()) }
    }

    /** 提交提现申请：调用真实后端接口，不再本地模拟 */
    fun submit() {
        val current = _state.value
        if (!current.canSubmit) return
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, submitError = null, statusError = null) }
            when (val result = accountRepository.withdraw(current.amount.toDouble())) {
                is AppResult.Success -> {
                    val order = result.data
                    _state.update {
                        it.copy(
                            submitting = false,
                            withdrawOrder = order,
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

    /** 供页面轮询判断是否还需要继续查询 */
    fun isWithdrawPollingActive(): Boolean {
        val order = _state.value.withdrawOrder ?: return false
        return order.isPending
    }

    /** 用户主动点击「刷新状态」 */
    fun checkWithdrawStatus() {
        viewModelScope.launch { refreshWithdrawStatus() }
    }

    /** 查询提现单状态；失败时保留订单，允许用户稍后重试 */
    suspend fun refreshWithdrawStatus() {
        val current = _state.value.withdrawOrder ?: return
        if (!current.isPending || _state.value.refreshingStatus) return

        _state.update { it.copy(refreshingStatus = true, statusError = null) }
        when (val result = accountRepository.queryWithdrawStatus(current.withdrawNo)) {
            is AppResult.Success -> {
                val order = result.data
                _state.update { it.copy(withdrawOrder = order, refreshingStatus = false) }
                applyFinalOutcome(order)
            }

            is AppResult.Failure -> _state.update {
                it.copy(refreshingStatus = false, statusError = result.message)
            }
        }
    }

    /** 终态处理：成功/失败都刷新余额快照，并展示明确结果 */
    private suspend fun applyFinalOutcome(order: WithdrawOrder) {
        refreshBalanceSnapshot()
        when (order.status) {
            WithdrawOrder.STATUS_SUCCESS -> _state.update {
                it.copy(
                    successAmount = order.actualAmount?.takeIf { amount -> amount > BigDecimal.ZERO }
                        ?: it.amount,
                    withdrawOrder = null,
                    refreshingStatus = false,
                    statusError = null,
                )
            }

            WithdrawOrder.STATUS_FAILED,
            WithdrawOrder.STATUS_REJECTED,
            WithdrawOrder.STATUS_CANCELLED,
            WithdrawOrder.STATUS_REVERSED,
            -> _state.update {
                it.copy(
                    withdrawOrder = null,
                    refreshingStatus = false,
                    statusError = order.failReason ?: order.statusDesc ?: "提现未完成，资金已退回可用余额",
                )
            }
        }
    }

    /** 余额刷新失败不影响提现结果展示，账户页下次进入会再查 */
    private suspend fun refreshBalanceSnapshot() {
        when (val result = accountRepository.queryBalance()) {
            is AppResult.Success -> localAccountStore.saveBalanceSnapshot(result.data)
            is AppResult.Failure -> Unit
        }
    }
}
