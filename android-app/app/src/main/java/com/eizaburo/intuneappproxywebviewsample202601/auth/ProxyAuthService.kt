package com.eizaburo.intuneappproxywebviewsample202601.auth

import android.app.Activity
import android.content.Context
import com.eizaburo.intuneappproxywebviewsample202601.AppConfig
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.AuthCacheManager
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.IntuneAppProtection
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.MsAuthenticator
import com.eizaburo.intuneappproxywebviewsample202601.log.AppLogger
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

/**
 * AppProxy対応版の認証機能の利用窓口
 */
class ProxyAuthService private constructor(
    private val msAuthenticator: MsAuthenticator,
    private val authCacheManager: AuthCacheManager,
    private val intuneAppProtection: IntuneAppProtection
) : AuthService {
    companion object {
        /**
         * 生成
         */
        suspend fun create(
            context: Context,
            logger: AppLogger
        ): ProxyAuthService {
            val msAuthenticator = MsAuthenticator.create(context, logger)
            val authCacheManager = AuthCacheManager.create(msAuthenticator, logger)
            val intuneAppProtection = IntuneAppProtection.create(authCacheManager, logger)

            return ProxyAuthService(
                msAuthenticator,
                authCacheManager,
                intuneAppProtection
            )
        }

        /**
         * IntuneMam登録完了確認のタイムアウト（ミリ秒）
         */
        private const val MAM_CHECK_TIMEOUT_MILLIS = 5000L

        /**
         * IntuneMam登録完了確認のインターバル（ミリ秒）
         */
        private const val MAM_CHECK_INTERVAL_MILLIS = 500L
    }

    /**
     * サインイン
     * - signInScopeには認証前でもアクセス可能なスコープを指定（AppProxyスコープは不可）
     */
    override suspend fun signIn(signInScope: String, activity: Activity): SignInResult {
        // MSサインイン
        val msSignInResult = msAuthenticator.signIn(signInScope, activity, false)

        if (msSignInResult is AuthResult.Failure) {
            return SignInResult.Failure.MsSignInFailed(msSignInResult)
        }

        // アカウント取得
        val account = (msSignInResult as AuthResult.Success).info.account

        // IntuneMam登録を要求
        intuneAppProtection.registerMam(account)

        // IntuneMAM登録完了確認
        try {
            withTimeout(MAM_CHECK_TIMEOUT_MILLIS) {
                while (!intuneAppProtection.isEnrolled(account)) {
                    delay(MAM_CHECK_INTERVAL_MILLIS)
                }
            }
        } catch (exception: TimeoutCancellationException) {
            return SignInResult.Failure.MamCheckTimeout
        }

        // AppProxy認証
        val proxyAuthResult = authCacheManager.acquireAuth(AppConfig.AuthScope.Proxy)

        if (proxyAuthResult is AuthResult.Failure) {
            return SignInResult.Failure.ProxyAuthFailed(proxyAuthResult)
        }

        return SignInResult.Success
    }

    /**
     * サインアウト
     */
    override suspend fun signOut() {
        // MSサインアウト
        val account = msAuthenticator.signOut()

        // 認証キャッシュクリア
        authCacheManager.clear()

        // IntuneMAM登録解除
        if (account != null) {
            intuneAppProtection.unregisterMam(account)
        }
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