package com.monkey.wisdom.data.model.request

/**
 * 登录请求体（POST /app/login）
 */
data class LoginRequest(
    val mobile: String,
    val password: String,
)

/**
 * 短信验证码发送请求体（POST /smsLogin/sms/send）
 */
data class SmsSendRequest(
    val phone: String,
)

/**
 * 短信验证码登录请求体（POST /smsLogin/sms/login）
 */
data class SmsLoginRequest(
    val phone: String,
    val code: String,
    val deviceId: String,
)
