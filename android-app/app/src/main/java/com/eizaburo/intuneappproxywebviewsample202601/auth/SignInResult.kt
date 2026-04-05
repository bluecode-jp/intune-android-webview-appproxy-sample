package com.eizaburo.intuneappproxywebviewsample202601.auth

/**
 * サインイン結果
 */
sealed class SignInResult {
    /**
     * 成功
     */
    data object Success : SignInResult()

    /**
     * 失敗
     */
    sealed class Failure : SignInResult() {
        /**
         * MSサインインエラー
         */
        data class MsSignInAuthFailed(val authResult: AuthResult.Failure) : Failure()

        /**
         * AppProxy権限確認タイムアウト
         */
        data object ProxyCheckTimeout: Failure()

        /**
         * AppProxy権限確認エラー
         */
        data class ProxyCheckFailed(val authResult: AuthResult.Failure) : Failure()

    }
}