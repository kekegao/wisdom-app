package com.monkey.wisdom.core.storage

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * 登录会话过期总线（全局单例）。
 *
 * 触发来源：
 * - HTTP 401：AuthInterceptor 拦截后上报；
 * - 业务码 401（后端仍返回 HTTP 200）：safeApiCall 统一上报。
 *
 * 处理链路：清空本地会话 -> 广播事件 -> 组合根（WisdomApp）收到后回退到登录页。
 * 这样无需在每个页面分别处理过期，也避免同一波并发请求重复提示。
 */
object SessionExpiredBus {

    /** 后端以业务码表示会话过期时使用的值 */
    const val EXPIRED_CODE = "401"

    /** 默认提示文案 */
    const val DEFAULT_MESSAGE = "登录已过期，请重新登录"

    /** 合并同一波并发请求（可能同时返回 401），只提示一次 */
    private const val DEDUPE_WINDOW_MS = 1_000L

    private val _events = MutableSharedFlow<String>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    /** 会话过期事件流，UI 层订阅 */
    val events: SharedFlow<String> = _events.asSharedFlow()

    @Volatile
    private var lastNotifyAtMs = 0L

    /** 业务码是否为会话过期 */
    fun isExpiredCode(code: String?): Boolean = code == EXPIRED_CODE

    /**
     * 上报会话过期：清空本地登录态并广播事件。
     *
     * 可在任意线程调用（内部只做 SharedPreferences 写入与事件投递）。
     */
    fun notifyExpired(message: String? = null) {
        val now = System.currentTimeMillis()
        if (now - lastNotifyAtMs < DEDUPE_WINDOW_MS) return
        lastNotifyAtMs = now

        UserSession.clear()
        _events.tryEmit(message?.takeIf { it.isNotBlank() } ?: DEFAULT_MESSAGE)
    }
}
