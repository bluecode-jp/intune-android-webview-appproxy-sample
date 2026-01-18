package com.eizaburo.intuneappproxywebviewsample202601.auth

/**
 * 認証結果
 */
sealed class AuthResult {
    /**
     * 成功
     */
    data class Success(
        val info: AuthInfo
    ) : AuthResult()

    /**
     * 失敗
     */
    sealed class Failure : AuthResult() {
        /**
         * アカウントなし
         */
        data object NoAccount: Failure()

        /**
         * 認証結果なし
         */
        data object NoResult: Failure()

        /**
         * キャンセル
         */
        data object Canceled: Failure()

        /**
         * 予期せぬエラー
         */
        data class Unknown(val exception: Exception?) : Failure()
    }
}