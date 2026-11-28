package com.monkey.wisdom.data.remote.api

import com.google.gson.JsonElement
import com.monkey.wisdom.data.model.ApiResult
import com.monkey.wisdom.data.model.request.LoginRequest
import com.monkey.wisdom.data.model.request.RegisterRequest
import com.monkey.wisdom.data.model.request.SmsLoginRequest
import com.monkey.wisdom.data.model.request.SmsSendRequest
import com.monkey.wisdom.data.model.response.LoginResponse
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * 认证相关接口。
 *
 * baseUrl 由 BuildConfig 注入，与 Web 端经代理转发后的地址一致。
 */
interface AuthApi {

    /** 账号密码登录 */
    @POST("app/login")
    suspend fun login(@Body request: LoginRequest): ApiResult<LoginResponse>

    /** 注册（返回体只关心业务码与提示，故用 JsonElement 承接） */
    @POST("app/register")
    suspend fun register(@Body request: RegisterRequest): ApiResult<JsonElement>

    /** 发送短信验证码 */
    @POST("smsLogin/sms/send")
    suspend fun sendSmsCode(@Body request: SmsSendRequest): ApiResult<JsonElement>

    /** 短信验证码登录 */
    @POST("smsLogin/sms/login")
    suspend fun smsLogin(@Body request: SmsLoginRequest): ApiResult<LoginResponse>
}
