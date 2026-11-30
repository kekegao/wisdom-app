package com.monkey.wisdom.core.storage

import android.content.Context

/**
 * 隐私政策同意状态本地存储。
 *
 * 合规要求（工信部 164 号文等）：
 * - 首次启动必须先弹窗征求用户同意，用户同意前不得初始化业务、不得采集任何个人信息、不得发起网络请求；
 * - 同意状态需持久化，之后启动不再重复弹出；
 * - 政策内容更新时必须提升 [CURRENT_POLICY_VERSION]，用户需重新同意后才能继续使用；
 * - 用户可随时撤回同意，撤回后回到协议确认页。
 *
 * 注意：修改 apk-site/privacy.html 或 apk-site/user-agreement.html 的实质内容时，
 * 必须同步提升 [CURRENT_POLICY_VERSION]，否则已同意用户不会被重新征求同意。
 */
object PrivacyConsent {

    private const val PREF_NAME = "privacy_consent"
    private const val KEY_AGREED_VERSION = "agreed_version"

    /** 当前隐私政策版本；与 HTML 的更新日期保持一致 */
    const val CURRENT_POLICY_VERSION = "2026-11-30"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    /** 用户是否已同意当前版本；旧版本或未同意均返回 false，从而重新弹窗 */
    fun isAgreed(context: Context): Boolean =
        prefs(context).getString(KEY_AGREED_VERSION, null) == CURRENT_POLICY_VERSION

    /** 用户此前同意过的版本，未同意过返回 null */
    fun agreedVersion(context: Context): String? =
        prefs(context).getString(KEY_AGREED_VERSION, null)

    /** 记录用户已同意当前版本；同步落盘，避免立即跳转时丢失同意记录 */
    fun agree(context: Context) {
        prefs(context).edit()
            .putString(KEY_AGREED_VERSION, CURRENT_POLICY_VERSION)
            .commit()
    }

    /** 撤回同意，下次进入应用会回到协议确认页 */
    fun revoke(context: Context) {
        prefs(context).edit()
            .remove(KEY_AGREED_VERSION)
            .commit()
    }
}
