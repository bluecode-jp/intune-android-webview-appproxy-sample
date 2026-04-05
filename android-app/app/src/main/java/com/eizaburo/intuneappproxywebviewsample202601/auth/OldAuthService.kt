package com.eizaburo.intuneappproxywebviewsample202601.auth

import android.app.Activity
import android.content.Context
import androidx.annotation.WorkerThread
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.AuthCacheManager
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.IntuneAppProtection
import com.eizaburo.intuneappproxywebviewsample202601.auth.internal.MsAuthenticator
import com.eizaburo.intuneappproxywebviewsample202601.log.AppLogger
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout

/**
 * 認証機能を統合したサービス
 * - auth以外からはこのサービスのみを使うこと。internalは直接使わない。
 */
class OldAuthService private constructor(
    private val msAuthenticator: MsAuthenticator,
    private val authCacheManager: AuthCacheManager,
    private val intuneAppProtection: IntuneAppProtection
) {
    companion object {
        /**
         * 生成
         */
        suspend fun create(
            context: Context,
            logger: AppLogger
        ): OldAuthService {
            val msAuthenticator = MsAuthenticator.create(context, logger)
            val authCacheManager = AuthCacheManager.create(msAuthenticator, logger)
            val intuneAppProtection = IntuneAppProtection.create(authCacheManager, logger)

            return OldAuthService(msAuthenticator, authCacheManager, intuneAppProtection)
        }
    }

    /**
     * サインイン
     * - MSサインインとIntuneMam登録を行う
     * - signInScopeには認証前でもアクセス可能なスコープを指定（AppProxyは不可）
     */
    suspend fun signIn(
        signInScope: String,
        activity: Activity
    ): AuthResult {
        // MSサインイン
        val result = msAuthenticator.signIn(signInScope, activity)

        // IntuneMam登録
        if (result is AuthResult.Success) {
            intuneAppProtection.registerMam(result.info.account)
        }

        return result
    }

    /**
     * AppProxyアクセス権限確認
     */
    suspend fun checkPermission(
        proxyScope: String,
        timeoutMillis: Long,
        intervalMillis: Long
    ): CheckPermissionResult {
        // アカウント取得
        val account = msAuthenticator.getAccount()

        if (account == null) {
            return CheckPermissionResult.Failure.AuthFailed(
                AuthResult.Failure.NoAccount
            )
        }

        // IntuneMam登録完了を確認
        try {
            withTimeout(timeoutMillis) {
                while (!intuneAppProtection.isEnrolled(account)) {
                    delay(intervalMillis)
                }
            }
        } catch (exception: TimeoutCancellationException) {
            return CheckPermissionResult.Failure.Timeout
        }

        // AppProxyの認証情報を取得
        val appProxyAuthResult = authCacheManager.acquireAuth(proxyScope)

        return when (appProxyAuthResult) {
            is AuthResult.Failure -> {
                CheckPermissionResult.Failure.AuthFailed(appProxyAuthResult)
            }
            else -> {
                CheckPermissionResult.Success
            }
        }
    }

    /**
     * サインアウト
     * - MSサインアウト
     * - IntuneMam登録解除
     * - AuthCacheManagerキャッシュクリア
     */
    suspend fun signOut(): Boolean {
        val account = msAuthenticator.signOut()
        if (account == null) {
            return false
        }

        authCacheManager.clear()
        intuneAppProtection.unregisterMam(account)

        return true
    }

    /**
     * アカウントを取得
     */
    suspend fun getAccount(): Account? = msAuthenticator.getAccount()

    /**
     * アクセストークンを取得（suspend）
     * - 取得失敗の場合はnullを戻す
     */
    suspend fun acquireToken(scope: String): String? {
        val authResult = authCacheManager.acquireAuth(scope)
        return if (authResult is AuthResult.Success) {
            authResult.info.accessToken
        } else {
            null
        }
    }

    /**
     * アクセストークンを取得（Blockingあり）
     * - acquireToken（suspend）がどうしても使えない場合に限りこちらを使うこと
     * - 取得失敗の場合はnullを戻す
     */
    @WorkerThread
    fun acquireTokenBlocking(scope: String): String? {
        val authResult = authCacheManager.acquireAuthBlocking(scope)
        return if (authResult is AuthResult.Success) {
            authResult.info.accessToken
        } else {
            null
        }
    }
}