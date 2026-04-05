package com.eizaburo.intuneappproxywebviewsample202601.auth

import android.app.Activity
import androidx.annotation.WorkerThread

/**
 * 認証機能の利用窓口
 */
interface AuthService {
    /**
     * サインイン
     * - signInScopeには認証前でもアクセス可能なスコープを指定（AppProxyスコープは不可）
     */
    suspend fun signIn(
        signInScope: String,
        activity: Activity,
    ): SignInResult

    /**
     * サインアウト
     */
    suspend fun signOut()

    /**
     * アカウントを取得
     */
    suspend fun getAccount(): Account?

    /**
     * アクセストークンを取得（suspend）
     * - 取得失敗の場合はnullを戻す
     */
    suspend fun acquireToken(scope: String): String?

    /**
     * アクセストークンを取得（Blockingあり）
     * - acquireToken（suspend）がどうしても使えない場合に限りこちらを使うこと
     * - 取得失敗の場合はnullを戻す
     */
    @WorkerThread
    fun acquireTokenBlocking(scope: String): String?
}