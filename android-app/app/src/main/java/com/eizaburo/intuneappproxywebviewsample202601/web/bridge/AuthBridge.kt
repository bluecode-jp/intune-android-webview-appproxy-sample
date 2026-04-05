package com.eizaburo.intuneappproxywebviewsample202601.web.bridge

import android.app.Activity
import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.eizaburo.intuneappproxywebviewsample202601.auth.OldAuthService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * WebViewのJavaScriptに公開する認証機能
 */
class AuthBridge (
    private val webView: WebView,
    private val activity: Activity,
    private val coroutineScope: CoroutineScope,
    private val oldAuthService: OldAuthService,
) {
    companion object {
        /**
         * 公開名
         */
        const val NAME = "AndroidAuthBridge"

        /**
         * assetファイルのパス
         */
        const val ASSET_PATH = "auth.js"
    }

    /**
     * サインイン
     */
    @JavascriptInterface
    fun signIn(scope: String, callbackId: String) {
        coroutineScope.launch {
            oldAuthService.signIn(scope, activity)
            resolveCallback(callbackId, "undefined")
        }
    }

    /**
     * アクセストークンを取得（コールバック形式）
     */
    @JavascriptInterface
    fun acquireToken(scope: String, callbackId: String) {
        coroutineScope.launch {
            val token = oldAuthService.acquireToken(scope)
            resolveCallback(callbackId, token?.let { JSONObject.quote(it) } ?: "undefined")
        }
    }

    /**
     * アクセストークンを取得（Blockingあり）
     * - acquireToken（コールバック形式）がどうしても使えない場合に限りこちらを使うこと
     */
    @JavascriptInterface
    fun acquireTokenBlocking(scope: String): String? = oldAuthService.acquireTokenBlocking(scope)

    /**
     * ユーザー名を取得
     */
    @JavascriptInterface
    fun getUsername(callbackId: String) {
        coroutineScope.launch {
            val account = oldAuthService.getAccount()
            resolveCallback(callbackId, account?.let { JSONObject.quote(it.name) } ?: "undefined")
        }
    }

    /**
     * サインアウト
     */
    @JavascriptInterface
    fun signOut(callbackId: String) {
        coroutineScope.launch {
            oldAuthService.signOut()
            resolveCallback(callbackId, "undefined")
        }
    }

    /**
     * コールバックに戻り値を渡す
     */
    private suspend fun resolveCallback(callbackId: String, returnValue: String) {
        val js = """
              window.AndroidAuth.__resolveCallback(
                ${JSONObject.quote(callbackId)},
                $returnValue
              );
            """.trimIndent()

        withContext(Dispatchers.Main) {
            webView.evaluateJavascript(js, null)
        }
    }
}