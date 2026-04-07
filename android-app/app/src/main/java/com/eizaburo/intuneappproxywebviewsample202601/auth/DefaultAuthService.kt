package com.eizaburo.intuneappproxywebviewsample202601.auth

import android.app.Activity
import android.content.Context
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.AuthCacheManager
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.MsAuthenticator
import com.eizaburo.intuneappproxywebviewsample202601.log.AppLogger

/**
 * 標準版（AppProxy非対応）の認証機能の利用窓口
 */
class DefaultAuthService private constructor(
    private val msAuthenticator: MsAuthenticator,
    private val authCacheManager: AuthCacheManager
) : AuthService {
    companion object {
        /**
         * 生成
         */
        suspend fun create(
            context: Context,
            logger: AppLogger
        ): DefaultAuthService {
            val msAuthenticator = MsAuthenticator.create(context, logger)
            val authCacheManager = AuthCacheManager.create(msAuthenticator, logger)

            return DefaultAuthService(
                msAuthenticator,
                authCacheManager
            )
        }
    }

    /**
     * サインイン
     */
    override suspend fun signIn(signInScope: String, activity: Activity): SignInResult {
        // MSサインイン
        val msSignInResult = msAuthenticator.signIn(signInScope, activity, true)

        return when (msSignInResult) {
            is AuthResult.Success -> SignInResult.Success
            is AuthResult.Failure -> SignInResult.Failure.MsSignInFailed(msSignInResult)
        }
    }

    /**
     * サインアウト
     */
    override suspend fun signOut() {
        // MSサインアウト
        msAuthenticator.signOut()
    }

    /**
     * アカウントを取得
     */
    override suspend fun getAccount(): Account? {
        return msAuthenticator.getAccount()
    }

    /**
     * アクセストークンを取得（suspend）
     * - 取得失敗の場合はnullを戻す
     */
    override suspend fun acquireToken(scope: String): String? {
        // キャッシュ管理機能から取得
        val authResult = authCacheManager.acquireAuth(scope)

        return when (authResult) {
            is AuthResult.Success -> authResult.info.accessToken
            else -> null
        }
    }

    /**
     * アクセストークンを取得（Blockingあり）
     * - acquireToken（suspend）がどうしても使えない場合に限りこちらを使うこと
     * - 取得失敗の場合はnullを戻す
     */
    override fun acquireTokenBlocking(scope: String): String? {
        // キャッシュ管理機能から取得
        val authResult = authCacheManager.acquireAuthBlocking(scope)

        return when (authResult) {
            is AuthResult.Success -> authResult.info.accessToken
            else -> null
        }
    }
}