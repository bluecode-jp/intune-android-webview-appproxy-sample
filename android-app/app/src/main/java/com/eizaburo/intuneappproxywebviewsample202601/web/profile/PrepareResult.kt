package com.eizaburo.intuneappproxywebviewsample202601.web.profile

import com.eizaburo.intuneappproxywebviewsample202601.auth.SignInResult

/**
 * Webサイトを開く前の準備処理の結果
 */
sealed class PrepareResult {
    /**
     * 成功
     */
    data object Success : PrepareResult()

    /**
     * 失敗
     */
    sealed class Failure : PrepareResult() {
        /**
         * サインインエラー
         */
        data class SignInFailed(val signInResult: SignInResult.Failure) : Failure()
    }
}