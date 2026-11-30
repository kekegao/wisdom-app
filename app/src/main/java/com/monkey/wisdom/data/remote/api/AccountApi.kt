package com.monkey.wisdom.data.remote.api

import com.monkey.wisdom.data.model.AccountInfo
import com.monkey.wisdom.data.model.ApiResult
import com.monkey.wisdom.data.model.FrozenDetailPage
import com.monkey.wisdom.data.model.IncomeExpensePage
import com.monkey.wisdom.data.model.RechargeOrder
import com.monkey.wisdom.data.model.WithdrawOrder
import com.monkey.wisdom.data.model.request.FrozenDetailQuery
import com.monkey.wisdom.data.model.request.IncomeExpenseQuery
import com.monkey.wisdom.data.model.request.RechargeRequest
import com.monkey.wisdom.data.model.request.WithdrawRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

/**
 * 智运宝账户相关接口。当前登录用户由后端从登录会话中解析，客户端只需携带 token。
 */
interface AccountApi {

    /** 账户余额（返回体 data 为账户对象） */
    @POST("account/balance")
    suspend fun queryBalance(@Body body: HashMap<String, Any?>): ApiResult<AccountInfo>

    /** 创建微信 Native 充值订单（返回二维码链接） */
    @POST("rechargeTrade/recharge")
    suspend fun recharge(@Body request: RechargeRequest): ApiResult<RechargeOrder>

    /** 查询当前用户充值单状态 */
    @GET("rechargeTrade/status")
    suspend fun queryRechargeStatus(@Query("rechargeNo") rechargeNo: String): ApiResult<RechargeOrder>

    /** 提交微信商家转账提现 */
    @POST("withdrawTrade/withdraw")
    suspend fun withdraw(@Body request: WithdrawRequest): ApiResult<WithdrawOrder>

    /** 查询当前用户提现单状态 */
    @GET("withdrawTrade/status")
    suspend fun queryWithdrawStatus(@Query("withdrawNo") withdrawNo: String): ApiResult<WithdrawOrder>

    /** 冻结明细列表（返回体 data 为分页对象，分页口径与收支流水一致） */
    @POST("frozenDetail/list")
    suspend fun queryFrozenDetails(@Body query: FrozenDetailQuery): ApiResult<FrozenDetailPage>

    /** 收支流水列表（返回体 data 为分页对象） */
    @POST("incomeExpense/list")
    suspend fun queryIncomeExpenseList(@Body query: IncomeExpenseQuery): ApiResult<IncomeExpensePage>
}
