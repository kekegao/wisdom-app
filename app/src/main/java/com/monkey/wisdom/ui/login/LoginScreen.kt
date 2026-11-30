package com.monkey.wisdom.ui.login

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.monkey.wisdom.core.constants.UserType
import com.monkey.wisdom.data.model.UserInfo
import com.monkey.wisdom.ui.components.AppTextField
import com.monkey.wisdom.ui.privacy.PRIVACY_POLICY_URL
import com.monkey.wisdom.ui.privacy.USER_AGREEMENT_URL
import com.monkey.wisdom.ui.privacy.openAgreementUrl
import com.monkey.wisdom.ui.components.ErrorDialog
import com.monkey.wisdom.ui.components.FormErrorText
import com.monkey.wisdom.ui.components.MessageDialog
import com.monkey.wisdom.ui.components.PrimaryButton
import com.monkey.wisdom.ui.components.SuccessDialog
import com.monkey.wisdom.ui.components.UserTypeSelector
import com.monkey.wisdom.ui.theme.PageGradientEnd
import com.monkey.wisdom.ui.theme.PageGradientStart
import com.monkey.wisdom.ui.theme.TextPrimary
import com.monkey.wisdom.ui.theme.TextSecondary

/**
 * 登录 / 注册页（对齐 Web 端 `views/login.vue` 的交互与视觉）。
 *
 * @param onLoginSuccess 登录成功回调，由组合根负责页面切换
 * @param hintMessage    进入页面时的提示文案（如会话过期提示），展示后通过 [onHintShown] 回调消费
 * @param onHintShown    提示已展示，用于清空外部状态避免重复弹出
 */
@Composable
fun LoginScreen(
    onLoginSuccess: (UserInfo) -> Unit,
    modifier: Modifier = Modifier,
    hintMessage: String? = null,
    onHintShown: () -> Unit = {},
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.loggedInUser) {
        uiState.loggedInUser?.let { user ->
            viewModel.consumeLoggedInUser()
            onLoginSuccess(user)
        }
    }

    // 后端接口返回失败：弹窗提示（登录 / 注册失败原因必须让用户明确看到）
    ErrorDialog(
        message = uiState.serverError,
        title = if (uiState.mode == AuthMode.LOGIN) "登录失败" else "注册失败",
        onDismiss = viewModel::consumeServerError,
    )

    // 会话过期等外部提示：弹窗展示并回调消费，避免轻量提示被忽略
    if (!hintMessage.isNullOrBlank()) {
        MessageDialog(title = "提示", message = hintMessage, onDismiss = onHintShown)
    }

    // 后端接口返回成功（如注册成功）：弹窗提示，用户点「确定」后关闭
    SuccessDialog(message = uiState.successMessage, onDismiss = viewModel::consumeSuccessMessage)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(PageGradientStart, PageGradientEnd))),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                ) {
                    Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp)) {
                        Text(
                            text = uiState.title,
                            modifier = Modifier.fillMaxWidth(),
                            color = TextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.subtitle,
                            modifier = Modifier.fillMaxWidth(),
                            color = TextSecondary,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(24.dp))

                        when (uiState.mode) {
                            AuthMode.LOGIN -> {
                                LoginMethodSwitcher(
                                    selected = uiState.loginMethod,
                                    enabled = !uiState.loading,
                                    onSelect = viewModel::switchLoginMethod,
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                when (uiState.loginMethod) {
                                    LoginMethod.PASSWORD -> LoginFormSection(
                                        state = uiState,
                                        onMobileChange = viewModel::onLoginMobileChange,
                                        onPasswordChange = viewModel::onLoginPasswordChange,
                                    )

                                    LoginMethod.SMS -> SmsLoginFormSection(
                                        state = uiState,
                                        onMobileChange = viewModel::onSmsMobileChange,
                                        onCodeChange = viewModel::onSmsCodeChange,
                                        onSendCode = viewModel::sendSmsCode,
                                    )
                                }
                            }

                            AuthMode.REGISTER -> RegisterFormSection(
                                state = uiState,
                                onUserTypeSelect = viewModel::onUserTypeSelect,
                                onCustomerNameChange = viewModel::onRegisterCustomerNameChange,
                                onRealNameChange = viewModel::onRealNameChange,
                                onMobileChange = viewModel::onRegisterMobileChange,
                                onPlateNoChange = viewModel::onRegisterPlateNoChange,
                                onPasswordChange = viewModel::onRegisterPasswordChange,
                                onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
                                onAgreedChange = viewModel::onRegisterAgreedChange,
                            )
                        }

                        if (uiState.mode == AuthMode.LOGIN) {
                            Spacer(modifier = Modifier.height(16.dp))
                            LoginAgreementRow(
                                checked = uiState.loginAgreed,
                                enabled = !uiState.loading,
                                onCheckedChange = viewModel::onLoginAgreedChange,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        FormErrorText(message = uiState.errorMessage)
                        Spacer(modifier = Modifier.height(8.dp))

                        PrimaryButton(
                            text = uiState.submitText,
                            loading = uiState.loading,
                            enabled = uiState.mode == AuthMode.REGISTER || uiState.loginAgreed,
                            onClick = {
                                when (uiState.mode) {
                                    AuthMode.LOGIN -> when (uiState.loginMethod) {
                                        LoginMethod.PASSWORD -> viewModel.submitLogin()
                                        LoginMethod.SMS -> viewModel.submitSmsLogin()
                                    }

                                    AuthMode.REGISTER -> viewModel.submitRegister()
                                }
                            },
                        )

                        Spacer(modifier = Modifier.height(24.dp))
                        SwitchModeTip(
                            mode = uiState.mode,
                            enabled = !uiState.loading,
                            onSwitch = viewModel::switchMode,
                        )

                        // 登录页协议入口已改为上方勾选行，底部仅注册模式保留入口
                        if (uiState.mode == AuthMode.REGISTER) {
                            Spacer(modifier = Modifier.height(16.dp))
                            AgreementLinksRow(isLoginMode = false)
                        }
                    }
                }
            }
        }
    }
}

/** 登录表单：账号 + 密码 */
@Composable
private fun LoginFormSection(
    state: LoginUiState,
    onMobileChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
) {
    AppTextField(
        value = state.loginMobile,
        onValueChange = onMobileChange,
        label = "账号",
        placeholder = "请输入手机号 / 账号",
        keyboardType = KeyboardType.Phone,
        imeAction = ImeAction.Next,
        enabled = !state.loading,
        maxLength = MAX_MOBILE_LENGTH,
    )
    Spacer(modifier = Modifier.height(16.dp))
    AppTextField(
        value = state.loginPassword,
        onValueChange = onPasswordChange,
        label = "密码",
        placeholder = "请输入密码",
        isPassword = true,
        imeAction = ImeAction.Done,
        enabled = !state.loading,
    )
}

/** 登录方式切换：账号密码 / 手机验证码 */
@Composable
private fun LoginMethodSwitcher(
    selected: LoginMethod,
    enabled: Boolean,
    onSelect: (LoginMethod) -> Unit,
) {
    val options = listOf(
        LoginMethod.PASSWORD to "账号密码登录",
        LoginMethod.SMS to "验证码登录",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
            .padding(4.dp),
    ) {
        options.forEach { (method, label) ->
            val isSelected = method == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable(enabled = enabled) { onSelect(method) }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color.White else TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                )
            }
        }
    }
}

/** 短信验证码登录表单：手机号 + 验证码 + 获取验证码 */
@Composable
private fun SmsLoginFormSection(
    state: LoginUiState,
    onMobileChange: (String) -> Unit,
    onCodeChange: (String) -> Unit,
    onSendCode: () -> Unit,
) {
    AppTextField(
        value = state.smsMobile,
        onValueChange = onMobileChange,
        label = "手机号",
        placeholder = "请输入 11 位手机号",
        keyboardType = KeyboardType.Phone,
        imeAction = ImeAction.Next,
        enabled = !state.loading && !state.sendingSmsCode,
        maxLength = MAX_MOBILE_LENGTH,
    )
    Spacer(modifier = Modifier.height(16.dp))
    AppTextField(
        value = state.smsCode,
        onValueChange = onCodeChange,
        label = "验证码",
        placeholder = "请输入 6 位验证码",
        keyboardType = KeyboardType.Number,
        imeAction = ImeAction.Done,
        enabled = !state.loading,
        maxLength = SMS_CODE_LENGTH,
        trailingContent = {
            val canSend = !state.loading &&
                !state.sendingSmsCode &&
                state.smsCooldownSeconds == 0
            Text(
                text = state.sendSmsCodeText,
                color = if (canSend) MaterialTheme.colorScheme.primary else TextSecondary,
                fontSize = 13.sp,
                modifier = Modifier
                    .clickable(enabled = canSend) { onSendCode() }
                    .padding(horizontal = 12.dp, vertical = 4.dp),
            )
        },
    )
}

/** 注册表单：用户类型 + （货主）公司名称 + 姓名 + 手机号 + （司机）车牌号 + 密码 + 确认密码 + 协议勾选 */
@Composable
private fun RegisterFormSection(
    state: LoginUiState,
    onUserTypeSelect: (Int) -> Unit,
    onCustomerNameChange: (String) -> Unit,
    onRealNameChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onPlateNoChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onAgreedChange: (Boolean) -> Unit,
) {
    Text(text = "用户类型", color = TextPrimary, fontSize = 14.sp)
    Spacer(modifier = Modifier.height(8.dp))
    UserTypeSelector(
        options = UserType.registerOptions,
        selectedValue = state.registerUserType,
        onSelect = onUserTypeSelect,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(16.dp))
    // 仅货主注册时收集公司名称
    if (state.registerUserType == UserType.SHIPPER) {
        AppTextField(
            value = state.registerCustomerName,
            onValueChange = onCustomerNameChange,
            label = "公司名称",
            placeholder = "请输入公司名称",
            enabled = !state.loading,
            imeAction = ImeAction.Next,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
    AppTextField(
        value = state.registerRealName,
        onValueChange = onRealNameChange,
        label = "真实姓名",
        placeholder = "请输入真实姓名",
        enabled = !state.loading,
    )
    Spacer(modifier = Modifier.height(16.dp))
    AppTextField(
        value = state.registerMobile,
        onValueChange = onMobileChange,
        label = "手机号",
        placeholder = "请输入 11 位手机号",
        keyboardType = KeyboardType.Phone,
        enabled = !state.loading,
        maxLength = MAX_MOBILE_LENGTH,
    )
    Spacer(modifier = Modifier.height(16.dp))
    // 仅司机注册时收集车牌号；用户类型切换后清空由 ViewModel 保证
    if (state.registerUserType == UserType.CARRIER) {
        AppTextField(
            value = state.registerPlateNo,
            onValueChange = onPlateNoChange,
            label = "车牌号",
            placeholder = "如：京A12345",
            enabled = !state.loading,
            imeAction = ImeAction.Next,
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
    AppTextField(
        value = state.registerPassword,
        onValueChange = onPasswordChange,
        label = "密码",
        placeholder = "请输入密码（至少 6 位）",
        isPassword = true,
        enabled = !state.loading,
    )
    Spacer(modifier = Modifier.height(16.dp))
    AppTextField(
        value = state.registerConfirmPassword,
        onValueChange = onConfirmPasswordChange,
        label = "确认密码",
        placeholder = "请再次输入密码",
        isPassword = true,
        imeAction = ImeAction.Done,
        enabled = !state.loading,
    )
    Spacer(modifier = Modifier.height(8.dp))
    AgreementRow(
        checked = state.registerAgreed,
        enabled = !state.loading,
        onCheckedChange = onAgreedChange,
    )
}

/** 登录页协议勾选行：圆形勾选框 + 橙色协议链接，未勾选时登录按钮禁用 */
@Composable
private fun LoginAgreementRow(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .border(
                    width = 1.5.dp,
                    color = if (checked) AgreementLinkColor else Color(0xFFD1D5DB),
                    shape = CircleShape,
                )
                .background(if (checked) AgreementLinkColor else Color.Transparent)
                .clickable(enabled = enabled) { onCheckedChange(!checked) },
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Text(
                    text = "✓",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
        Text(text = "我已阅读并同意", color = TextSecondary, fontSize = 12.sp)
        Text(
            text = "《用户协议》",
            color = AgreementLinkColor,
            fontSize = 12.sp,
            modifier = Modifier.clickable { openAgreementUrl(context, USER_AGREEMENT_URL) },
        )
        Text(text = "、", color = TextSecondary, fontSize = 12.sp)
        Text(
            text = "《隐私政策》",
            color = AgreementLinkColor,
            fontSize = 12.sp,
            modifier = Modifier.clickable { openAgreementUrl(context, PRIVACY_POLICY_URL) },
        )
    }
}

/** 协议勾选行：我已阅读并同意《用户协议》和《隐私政策》（点击协议名用浏览器打开官网页面） */
@Composable
private fun AgreementRow(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.size(22.dp),
        )
        Text(text = "我已阅读并同意", color = TextSecondary, fontSize = 12.sp)
        Text(
            text = "《用户协议》",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            modifier = Modifier.clickable { openAgreementUrl(context, USER_AGREEMENT_URL) },
        )
        Text(text = "和", color = TextSecondary, fontSize = 12.sp)
        Text(
            text = "《隐私政策》",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            modifier = Modifier.clickable { openAgreementUrl(context, PRIVACY_POLICY_URL) },
        )
    }
}

/** 页面底部协议入口：登录 / 注册均展示，点击打开官网协议页面 */
@Composable
private fun AgreementLinksRow(isLoginMode: Boolean) {
    val context = LocalContext.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = if (isLoginMode) "登录即代表您已阅读并同意" else "注册即代表您已阅读并同意",
            color = TextSecondary,
            fontSize = 12.sp,
        )
        Text(
            text = "《用户协议》",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            modifier = Modifier.clickable { openAgreementUrl(context, USER_AGREEMENT_URL) },
        )
        Text(text = "和", color = TextSecondary, fontSize = 12.sp)
        Text(
            text = "《隐私协议》",
            color = MaterialTheme.colorScheme.primary,
            fontSize = 12.sp,
            modifier = Modifier.clickable { openAgreementUrl(context, PRIVACY_POLICY_URL) },
        )
    }
}

/** 底部模式切换提示 */
@Composable
private fun SwitchModeTip(
    mode: AuthMode,
    enabled: Boolean,
    onSwitch: (AuthMode) -> Unit,
) {
    val isLogin = mode == AuthMode.LOGIN
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (isLogin) "还没有账号？" else "已有账号？",
            color = TextSecondary,
            fontSize = 14.sp,
        )
        Text(
            text = if (isLogin) "立即注册" else "去登录",
            modifier = Modifier
                .clickable(enabled = enabled) {
                    onSwitch(if (isLogin) AuthMode.REGISTER else AuthMode.LOGIN)
                }
                .padding(start = 4.dp),
            color = MaterialTheme.colorScheme.primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

/** 登录页协议链接颜色：与参考图保持一致 */
private val AgreementLinkColor = Color(0xFFFF6A00)

/** 手机号固定 11 位 */
private const val MAX_MOBILE_LENGTH = 11

/** 短信验证码固定 6 位 */
private const val SMS_CODE_LENGTH = 6
