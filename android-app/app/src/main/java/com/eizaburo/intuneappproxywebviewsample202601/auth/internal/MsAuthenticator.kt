package com.eizaburo.intuneappproxywebviewsample202601.auth.internal

import android.app.Activity
import android.content.Context
import com.eizaburo.intuneappproxywebviewsample202601.R
import com.eizaburo.intuneappproxywebviewsample202601.auth.Account
import com.eizaburo.intuneappproxywebviewsample202601.auth.AuthResult
import com.eizaburo.intuneappproxywebviewsample202601.auth.toAccount
import com.eizaburo.intuneappproxywebviewsample202601.auth.toAuthInfo
import com.eizaburo.intuneappproxywebviewsample202601.log.AppLogger
import com.eizaburo.intuneappproxywebviewsample202601.log.toLogString
import com.microsoft.identity.client.AcquireTokenSilentParameters
import com.microsoft.identity.client.AuthenticationCallback
import com.microsoft.identity.client.IAccount
import com.microsoft.identity.client.IAuthenticationResult
import com.microsoft.identity.client.IPublicClientApplication.ISingleAccountApplicationCreatedListener
import com.microsoft.identity.client.ISingleAccountPublicClientApplication
import com.microsoft.identity.client.ISingleAccountPublicClientApplication.CurrentAccountCallback
import com.microsoft.identity.client.ISingleAccountPublicClientApplication.SignOutCallback
import com.microsoft.identity.client.Prompt
import com.microsoft.identity.client.PublicClientApplication
import com.microsoft.identity.client.SignInParameters
import com.microsoft.identity.client.SilentAuthenticationCallback
import com.microsoft.identity.client.exception.MsalException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * MSアカウント認証機能
 */
class MsAuthenticator private constructor(
    private val msalApp: ISingleAccountPublicClientApplication,
    private val logger: AppLogger
) {
    companion object {
        /**
         * 生成
         */
        suspend fun create(
            context: Context,
            logger: AppLogger
        ): MsAuthenticator {
            val msalApp = createMsalApp(context, logger)
            return MsAuthenticator(msalApp, logger)
        }

        /**
         * MSALアプリケーションを生成
         */
        private suspend fun createMsalApp(
            context: Context,
            logger: AppLogger
        ): ISingleAccountPublicClientApplication = suspendCancellableCoroutine { continuation ->
            PublicClientApplication.createSingleAccountPublicClientApplication(
                context,
                R.raw.msal_config,
                object: ISingleAccountApplicationCreatedListener {
                    override fun onCreated(application: ISingleAccountPublicClientApplication?) {
                        if (application != null) {
                            logger.info("createMsalApp: created")
                            continuation.resume(application)
                        } else {
                            logger.error("createMsalApp: null")
                            continuation.resumeWithException(Exception("msal app is null"))
                        }
                    }

                    override fun onError(exception: MsalException?) {
                        logger.error("createMsalApp", exception)
                        continuation.resumeWithException(exception ?: Exception("msal app is null"))
                    }
                }
            )
        }
    }

    /**
     * MSアカウントを取得
     * - onAccountChangedでは値を戻す処理は不要（onAccountLoadedも必ず呼ばれるため）
     */
    private suspend fun getMsAccount(): IAccount? {
        return suspendCancellableCoroutine { continuation ->
            msalApp.getCurrentAccountAsync(object : CurrentAccountCallback {
                override fun onAccountLoaded(activeAccount: IAccount?) {
                    logger.info("getMsAccount.onAccountLoaded: account is ${activeAccount?.username}")
                    continuation.resume(activeAccount)
                }

                override fun onAccountChanged(priorAccount: IAccount?, currentAccount: IAccount?) {
                    logger.info("getMsAccount.onAccountChanged: from ${priorAccount?.username} to ${currentAccount?.username}")
                }

                override fun onError(exception: MsalException) {
                    logger.error("getMsAccount.onError", exception)
                    continuation.resume(null)
                }
            })
        }
    }

    /**
     * アカウントを取得
     */
    suspend fun getAccount(): Account? {
        val msAccount = getMsAccount()
        return msAccount?.toAccount()
    }

    /**
     * 認証情報をサイレントに取得
     */
    suspend fun acquireAuthSilent(scope: String): AuthResult {
        val account = getMsAccount()
        if (account == null) {
            logger.error(  "acquireAuthSilent: account is null")
            return AuthResult.Failure.NoAccount
        }

        return suspendCancellableCoroutine { continuation ->
            msalApp.acquireTokenSilentAsync(
                AcquireTokenSilentParameters.Builder()
                    .forAccount(account)
                    .fromAuthority(account.authority)
                    .withScopes(listOf(scope))
                    .withCallback(object : SilentAuthenticationCallback {
                        override fun onSuccess(authenticationResult: IAuthenticationResult?) {
                            if (authenticationResult != null) {
                                logger.info("acquireAuthSilent: success${System.lineSeparator()}${authenticationResult.toLogString()}")
                                continuation.resume(AuthResult.Success(authenticationResult.toAuthInfo()))
                            } else {
                                logger.error("acquireAuthSilent: result is null")
                                continuation.resume(AuthResult.Failure.NoResult)
                            }
                        }

                        override fun onError(exception: MsalException?) {
                            logger.error("acquireAuthSilent", exception)
                            continuation.resume(AuthResult.Failure.Unknown(exception))
                        }
                    })
                    .build()
            )
        }
    }

    /**
     * 画面操作でサインイン
     */
    private suspend fun signInInteractive(scope: String, activity: Activity, forceLogin: Boolean): AuthResult {
        return suspendCancellableCoroutine { continuation ->
            msalApp.signIn(
                SignInParameters.builder()
                    .withActivity(activity)
                    .withScopes(listOf(scope))
                    .apply {
                        // forceLogin = true の場合は、パスワード入力を必須にする
                        if (forceLogin) {
                            withPrompt(Prompt.LOGIN)
                        }
                    }
                    .withCallback(object : AuthenticationCallback {
                        override fun onSuccess(authenticationResult: IAuthenticationResult?) {
                            if (authenticationResult != null) {
                                logger.info("signInInteractive: success${System.lineSeparator()}${authenticationResult.toLogString()}")
                                continuation.resume(AuthResult.Success(authenticationResult.toAuthInfo()))
                            } else {
                                logger.error("signInInteractive: result is null")
                                continuation.resume(AuthResult.Failure.NoResult)
                            }
                        }

                        override fun onError(exception: MsalException?) {
                            logger.error("signInInteractive", exception)
                            continuation.resume(AuthResult.Failure.Unknown(exception))
                        }

                        override fun onCancel() {
                            logger.error("signInInteractive: onCancel")
                            continuation.resume(AuthResult.Failure.Canceled)
                        }

                    })
                    .build()
            )
        }
    }

    /**
     * サインイン
     */
    suspend fun signIn(scope: String, activity: Activity, forceLogin: Boolean): AuthResult {
        val silentResult = acquireAuthSilent(scope)
        if (silentResult is AuthResult.Success) {
            return silentResult
        }

        return signInInteractive(scope, activity, forceLogin)
    }

    /**
     * サインアウト
     * - 戻り値：サインアウトしたアカウント or null (サインアウト済み or エラーの場合)
     */
    suspend fun signOut(): Account? {
        val account = getMsAccount()
        if (account == null) {
            logger.error("signOut: account is null")
            return null
        }

        return suspendCancellableCoroutine { continuation ->
            msalApp.signOut(object : SignOutCallback {
                override fun onSignOut() {
                    logger.info( "signOut: success")
                    continuation.resume(account.toAccount())
                }

                override fun onError(exception: MsalException) {
                    logger.error("signOut", exception)
                    continuation.resume(null)
                }
            })
        }
    }
}
