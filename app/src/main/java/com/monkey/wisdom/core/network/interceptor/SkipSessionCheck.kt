package com.monkey.wisdom.core.network.interceptor

/**
 * 请求标记：打上该 tag 的请求不参与会话过期判定。
 *
 * 使用场景：APK 下载等公开静态资源，返回 401 时不应把用户踢回登录页。
 *
 * 用法：
 * ```
 * Request.Builder().url(url).tag(SkipSessionCheck::class.java, SkipSessionCheck).build()
 * ```
 */
object SkipSessionCheck
