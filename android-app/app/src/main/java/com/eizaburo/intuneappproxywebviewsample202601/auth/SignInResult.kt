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
        data class MsSignInFailed(val authResult: AuthResult.Failure) : Failure()

        /**
         * IntuneMam登録完了確認タイムアウト
         */
        data object MamCheckTimeout: Failure()

        /**
         * AppProxy認証エラー
         */
        data class ProxyAuthFailed(val authResult: AuthResult.Failure) : Failure()

    }
}