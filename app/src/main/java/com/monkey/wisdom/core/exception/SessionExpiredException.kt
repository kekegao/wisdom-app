package com.monkey.wisdom.core.exception

import java.io.IOException

/**
 * 会话过期异常：接口返回 HTTP 401 时由鉴权拦截器抛出。
 *
 * 继承 [IOException]，OkHttp / Retrofit 会原样透传给调用方，
 * 由 ErrorMapper 转成"登录已过期"文案；此时 UI 已回退到登录页，不会展示技术性错误。
 */
class SessionExpiredException(
    message: String = "登录已过期，请重新登录",
) : IOException(message)
