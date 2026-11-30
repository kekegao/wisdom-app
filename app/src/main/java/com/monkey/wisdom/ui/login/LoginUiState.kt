package com.monkey.wisdom.ui.login

import com.monkey.wisdom.core.constants.UserType
import com.monkey.wisdom.data.model.UserInfo

/** 页面模式 */
enum class AuthMode {
    /** 登录 */
    LOGIN,

    /** 注册 */
    REGISTER,
}

/** 登录方式：账号密码 / 手机验证码 */
enum class LoginMethod {
    PASSWORD,
    SMS,
}

/**
 * 登录 / 注册页 UI 状态（单一数据源，由 ViewModel 持有并单向驱动 UI）。
 */
data class LoginUiState(
    val mode: AuthMode = AuthMode.LOGIN,
    val loading: Boolean = false,
    /** 表单错误提示 */
    val errorMessage: String? = null,
    /** 后端接口返回失败提示（弹窗展示，避免一行小字被忽略） */
    val serverError: String? = null,
    /** 一次性成功提示（如注册成功），弹窗展示后由 UI 消费 */
    val successMessage: String? = null,
    /** 登录成功事件，由 UI 消费后跳转 */
    val loggedInUser: UserInfo? = null,

    // ==== 登录表单 ====
    val loginMethod: LoginMethod = LoginMethod.PASSWORD,
    val loginMobile: String = "",
    val loginPassword: String = "",
    val smsMobile: String = "",
    val smsCode: String = "",
    val sendingSmsCode: Boolean = false,
    val smsCooldownSeconds: Int = 0,
    /** 是否已勾选同意《用户协议》与《隐私政策》（登录 / 验证码登录均需勾选） */
    val loginAgreed: Boolean = false,

    // ==== 注册表单 ====
    /** 用户类型：1 货主，2 司机 */
    val registerUserType: Int = UserType.SHIPPER,
    /** 货主注册时必填：公司名称 */
    val registerCustomerName: String = "",
    val registerRealName: String = "",
    val registerMobile: String = "",
    /** 司机注册时必填：车牌号 */
    val registerPlateNo: String = "",
    val registerPassword: String = "",
    val registerConfirmPassword: String = "",
    /** 是否已勾选同意《用户协议》与《隐私政策》 */
    val registerAgreed: Boolean = false,
) {

    val title: String
        get() = if (mode == AuthMode.LOGIN) "欢迎登录" else "注册账号"

    val subtitle: String
        get() = when {
            mode == AuthMode.REGISTER -> "请填写以下信息完成注册"
            loginMethod == LoginMethod.SMS -> "请输入手机号和验证码登录系统"
            else -> "请输入账号和密码登录系统"
        }

    val submitText: String
        get() = when {
            loading && mode == AuthMode.LOGIN -> "登录中..."
            loading -> "注册中..."
            mode == AuthMode.LOGIN -> "登 录"
            else -> "注 册"
        }

    val sendSmsCodeText: String
        get() = when {
            sendingSmsCode -> "发送中"
            smsCooldownSeconds > 0 -> "${smsCooldownSeconds}s后重发"
            else -> "获取验证码"
        }
}
