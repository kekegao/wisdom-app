package com.monkey.wisdom.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.monkey.wisdom.core.common.AppResult
import com.monkey.wisdom.core.constants.UserType
import com.monkey.wisdom.core.storage.UserSession
import com.monkey.wisdom.core.util.Validators
import com.monkey.wisdom.data.model.UserInfo
import com.monkey.wisdom.data.model.request.RegisterRequest
import com.monkey.wisdom.data.repository.AuthRepository
import com.monkey.wisdom.di.ServiceLocator
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 登录 / 注册页 ViewModel：承载表单状态、校验、请求编排与一次性事件。
 */
class LoginViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private var smsCountdownJob: Job? = null

    // ==== 表单输入 ====

    fun onLoginMobileChange(value: String) = updateForm { it.copy(loginMobile = value) }

    fun onLoginPasswordChange(value: String) = updateForm { it.copy(loginPassword = value) }

    fun onSmsMobileChange(value: String) {
        val phoneChanged = value.trim() != _uiState.value.smsMobile.trim()
        if (phoneChanged) smsCountdownJob?.cancel()
        _uiState.update {
            it.copy(
                smsMobile = value,
                smsCode = if (phoneChanged) "" else it.smsCode,
                smsCooldownSeconds = if (phoneChanged) 0 else it.smsCooldownSeconds,
                errorMessage = null,
            )
        }
    }

    fun onSmsCodeChange(value: String) = updateForm { it.copy(smsCode = value) }

    /** 登录页协议勾选状态变更 */
    fun onLoginAgreedChange(value: Boolean) = updateForm { it.copy(loginAgreed = value) }

    fun onUserTypeSelect(userType: Int) = _uiState.update {
        it.copy(
            registerUserType = userType,
            // 切回货主时清空车牌号；切回司机时清空公司名称，避免无意义残留
            registerPlateNo = if (userType == UserType.SHIPPER) "" else it.registerPlateNo,
            registerCustomerName = if (userType == UserType.CARRIER) "" else it.registerCustomerName,
            errorMessage = null,
        )
    }

    fun onRegisterCustomerNameChange(value: String) = updateForm { it.copy(registerCustomerName = value) }

    fun onRealNameChange(value: String) = updateForm { it.copy(registerRealName = value) }

    fun onRegisterMobileChange(value: String) = updateForm { it.copy(registerMobile = value) }

    fun onRegisterPlateNoChange(value: String) = updateForm { it.copy(registerPlateNo = value) }

    fun onRegisterPasswordChange(value: String) = updateForm { it.copy(registerPassword = value) }

    fun onConfirmPasswordChange(value: String) = updateForm { it.copy(registerConfirmPassword = value) }

    fun onRegisterAgreedChange(value: Boolean) = updateForm { it.copy(registerAgreed = value) }

    /** 切换登录方式：账号密码 / 手机验证码 */
    fun switchLoginMethod(method: LoginMethod) = _uiState.update {
        if (it.loginMethod == method) {
            it
        } else {
            it.copy(loginMethod = method, errorMessage = null, serverError = null, smsCode = "")
        }
    }

    /** 切换登录 / 注册模式，并清空历史提示与专属字段（避免残留） */
    fun switchMode(mode: AuthMode) = _uiState.update {
        it.copy(
            mode = mode,
            errorMessage = null,
            serverError = null,
            successMessage = null,
            registerPlateNo = "",
            registerCustomerName = "",
            smsCode = "",
        )
    }

    // ==== 提交动作 ====

    /** 提交账号密码登录 */
    fun submitLogin() {
        val state = _uiState.value
        if (state.loading) return

        if (!state.loginAgreed) {
            _uiState.update { it.copy(errorMessage = "请阅读并勾选同意《用户协议》和《隐私政策》") }
            return
        }

        Validators.validateLogin(state.loginMobile.trim(), state.loginPassword)?.let { message ->
            _uiState.update { it.copy(errorMessage = message) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            when (val result = authRepository.login(state.loginMobile.trim(), state.loginPassword)) {
                is AppResult.Success -> completeLogin(result.data)

                is AppResult.Failure -> _uiState.update {
                    it.copy(loading = false, serverError = result.message)
                }
            }
        }
    }

    /** 发送短信验证码 */
    fun sendSmsCode() {
        val state = _uiState.value
        if (state.loading || state.sendingSmsCode || state.smsCooldownSeconds > 0) return

        if (!state.loginAgreed) {
            _uiState.update { it.copy(errorMessage = "请阅读并勾选同意《用户协议》和《隐私政策》") }
            return
        }

        val phone = state.smsMobile.trim()
        Validators.validateSmsMobile(phone)?.let { message ->
            _uiState.update { it.copy(errorMessage = message) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(sendingSmsCode = true, errorMessage = null) }
            when (val result = authRepository.sendSmsCode(phone)) {
                is AppResult.Success -> {
                    // 请求期间若手机号被改动，不把成功提示和冷却时间错误地套到新号码上
                    val phoneUnchanged = _uiState.value.smsMobile.trim() == phone
                    _uiState.update {
                        it.copy(
                            sendingSmsCode = false,
                            smsCooldownSeconds = if (phoneUnchanged) SMS_COOLDOWN_SECONDS else it.smsCooldownSeconds,
                            successMessage = if (phoneUnchanged) "验证码已发送，请查收短信" else it.successMessage,
                        )
                    }
                    if (phoneUnchanged) startSmsCountdown()
                }

                is AppResult.Failure -> _uiState.update {
                    it.copy(sendingSmsCode = false, serverError = result.message)
                }
            }
        }
    }

    /** 提交短信验证码登录 */
    fun submitSmsLogin() {
        val state = _uiState.value
        if (state.loading) return

        if (!state.loginAgreed) {
            _uiState.update { it.copy(errorMessage = "请阅读并勾选同意《用户协议》和《隐私政策》") }
            return
        }

        val phone = state.smsMobile.trim()
        val code = state.smsCode.trim()
        Validators.validateSmsMobile(phone)?.let { message ->
            _uiState.update { it.copy(errorMessage = message) }
            return
        }
        Validators.validateSmsCode(code)?.let { message ->
            _uiState.update { it.copy(errorMessage = message) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            when (val result = authRepository.loginBySms(phone, code)) {
                is AppResult.Success -> completeLogin(result.data)

                is AppResult.Failure -> _uiState.update {
                    it.copy(loading = false, serverError = result.message)
                }
            }
        }
    }

    /** 提交注册 */
    fun submitRegister() {
        val state = _uiState.value
        if (state.loading) return

        // 合规要求：必须先同意用户协议与隐私政策才能注册
        if (!state.registerAgreed) {
            _uiState.update { it.copy(errorMessage = "请阅读并勾选同意《用户协议》和《隐私政策》") }
            return
        }

        Validators.validateRegister(
            userType = state.registerUserType,
            customerName = state.registerCustomerName.trim(),
            realName = state.registerRealName.trim(),
            mobile = state.registerMobile.trim(),
            plateNo = state.registerPlateNo.trim(),
            password = state.registerPassword,
            confirmPassword = state.registerConfirmPassword,
        )?.let { message ->
            _uiState.update { it.copy(errorMessage = message) }
            return
        }

        val request = RegisterRequest(
            userType = state.registerUserType,
            customerName = state.registerCustomerName.trim().takeIf { it.isNotEmpty() },
            realName = state.registerRealName.trim(),
            mobile = state.registerMobile.trim(),
            plateNo = state.registerPlateNo.trim().takeIf { it.isNotEmpty() },
            password = state.registerPassword,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            when (val result = authRepository.register(request)) {
                is AppResult.Success -> _uiState.update {
                    // 注册成功：切回登录表单并回填手机号（与 Web 端交互保持一致）
                    it.copy(
                        loading = false,
                        mode = AuthMode.LOGIN,
                        loginMobile = request.mobile,
                        smsMobile = request.mobile,
                        loginPassword = "",
                        successMessage = "注册成功，请登录",
                    )
                }

                is AppResult.Failure -> _uiState.update {
                    it.copy(loading = false, serverError = result.message)
                }
            }
        }
    }

    /** 输入变更时清空错误提示，避免旧错误残留 */
    private fun updateForm(transform: (LoginUiState) -> LoginUiState) =
        _uiState.update { transform(it).copy(errorMessage = null) }

    /** 登录成功：会话落本地并通知页面跳转 */
    private fun completeLogin(user: UserInfo) {
        UserSession.save(user)
        _uiState.update { it.copy(loading = false, loggedInUser = user) }
    }

    /** 短信验证码重发倒计时 */
    private fun startSmsCountdown() {
        smsCountdownJob?.cancel()
        smsCountdownJob = viewModelScope.launch {
            while (_uiState.value.smsCooldownSeconds > 0) {
                delay(1_000)
                _uiState.update {
                    it.copy(smsCooldownSeconds = (it.smsCooldownSeconds - 1).coerceAtLeast(0))
                }
            }
        }
    }

    /** 登录成功事件已消费 */
    fun consumeLoggedInUser() = _uiState.update { it.copy(loggedInUser = null) }

    /** 一次性提示已消费 */
    fun consumeSuccessMessage() = _uiState.update { it.copy(successMessage = null) }

    /** 关闭后端失败弹窗 */
    fun consumeServerError() = _uiState.update { it.copy(serverError = null) }

    override fun onCleared() {
        smsCountdownJob?.cancel()
        super.onCleared()
    }

    companion object {
        /** 短信验证码重发间隔（秒），与后端发送冷却保持一致 */
        private const val SMS_COOLDOWN_SECONDS = 60

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { LoginViewModel(ServiceLocator.authRepository) }
        }
    }
}
