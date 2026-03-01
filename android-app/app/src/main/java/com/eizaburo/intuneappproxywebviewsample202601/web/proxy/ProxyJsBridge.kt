package com.eizaburo.intuneappproxywebviewsample202601.web.proxy

import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.eizaburo.intuneappproxywebviewsample202601.AppConfig
import com.eizaburo.intuneappproxywebviewsample202601.auth.AuthService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * WebView内のJavaScriptから呼び出し可能なネイティブAPI
 * - AppProxy対応を使う場合のみ使用するもの
 */
class ProxyJsBridge (
    private val webView: WebView,
    private val coroutineScope: CoroutineScope,
    private val authService: AuthService
) {
    /**
     * AppProxyのORIGINを取得
     */
    @JavascriptInterface
    fun getProxyOrigin() = AppConfig.Proxy.Origin

    /**
     * AppProxyのscopeを取得
     */
    @JavascriptInterface
    fun getProxyScope() = AppConfig.AuthScope.Graph

    /**
     * アクセストークンを取得（コールバック形式）
     */
    @JavascriptInterface
    fun acquireToken(scope: String, callbackId: String) {
        coroutineScope.launch {
            val token = authService.acquireToken(scope)
            resolveCallback(callbackId, token?.let { JSONObject.quote(it) } ?: "undefined")
        }
    }

    /**
     * アクセストークンを取得（Blockingあり）
     * - acquireToken（コールバック形式）がどうしても使えない場合に限りこちらを使うこと
     */
    @JavascriptInterface
    fun acquireTokenBlocking(scope: String): String? = authService.acquireTokenBlocking(scope)

    /**
     * ユーザー名を取得
     */
    @JavascriptInterface
    fun getUsername(callbackId: String) {
        coroutineScope.launch {
            val account = authService.getAccount()
            resolveCallback(callbackId, account?.let { JSONObject.quote(it.name) } ?: "undefined")
        }
    }

    /**
     * サインアウト
     */
    @JavascriptInterface
    fun signOut(callbackId: String) {
        coroutineScope.launch {
            val result = authService.signOut()
            resolveCallback(callbackId, if (result) "true" else "false")
        }
    }

    /**
     * コールバックに戻り値を渡す
     */
    private suspend fun resolveCallback(callbackId: String, returnValue: String) {
        val js = """
              window.AndroidProxy.__resolveCallback(
                ${JSONObject.quote(callbackId)},
                $returnValue
              );
            """.trimIndent()

        withContext(Dispatchers.Main) {
            webView.evaluateJavascript(js, null)
        }
    }
}