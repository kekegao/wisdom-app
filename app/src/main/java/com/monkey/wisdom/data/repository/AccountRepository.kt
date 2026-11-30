package com.monkey.wisdom.data.repository

import com.monkey.wisdom.core.common.AppResult
import com.monkey.wisdom.data.model.AccountInfo
import com.monkey.wisdom.data.model.FrozenDetailPage
import com.monkey.wisdom.data.model.IncomeExpensePage
import com.monkey.wisdom.data.model.RechargeOrder
import com.monkey.wisdom.data.model.WithdrawOrder

/**
 * 智运宝账户数据仓库。
 */
interface AccountRepository {

    /** 查询账户余额 */
    suspend fun queryBalance(): AppResult<AccountInfo>

    /** 创建微信扫码充值订单，返回二维码链接和充值单号 */
    suspend fun recharge(amount: Double): AppResult<RechargeOrder>

    /** 查询充值单状态 */
    suspend fun queryRechargeStatus(rechargeNo: String): AppResult<RechargeOrder>

    /** 提交微信商家转账提现，返回提现单 */
    suspend fun withdraw(amount: Double): AppResult<WithdrawOrder>

    /** 查询提现单状态 */
    suspend fun queryWithdrawStatus(withdrawNo: String): AppResult<WithdrawOrder>

    /** 分页查询当前登录用户的冻结明细 */
    suspend fun queryFrozenDetails(pageNum: Int, pageSize: Int): AppResult<FrozenDetailPage>

    /** 分页查询当前登录用户的收支流水 */
    suspend fun queryIncomeExpenseList(pageNum: Int, pageSize: Int): AppResult<IncomeExpensePage>
}
