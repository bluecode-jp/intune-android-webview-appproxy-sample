package com.eizaburo.intuneappproxywebviewsample202601.web.bridge

import android.webkit.JavascriptInterface
import android.webkit.WebView
import com.eizaburo.intuneappproxywebviewsample202601.AppConfig
import com.eizaburo.intuneappproxywebviewsample202601.auth.OldAuthService
import com.eizaburo.intuneappproxywebviewsample202601.web.UrlUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * WebViewのJavaScriptに公開するAppProxy対応機能
 */
class ProxyBridge (
    private val webView: WebView,
    private val coroutineScope: CoroutineScope,
    private val oldAuthService: OldAuthService
) {
    companion object {
        /**
         * 公開名
         */
        const val NAME = "AndroidProxyBridge"

        /**
         * assetファイルのパス
         */
        const val ASSET_PATH = "proxy.js"

        /**
         * トークン付与済みマークのヘッダー名
         */
        const val TOKEN_ADDED_HEADER_KEY = "x-proxy-token-added"
    }

    /**
     * トークン付与済みマークのヘッダー名を取得
     */
    @JavascriptInterface
    fun getTokenAddedHeaderKey(): String = TOKEN_ADDED_HEADER_KEY

    /**
     * AppProxyのURLかどうかを判定
     */
    @JavascriptInterface
    fun isProxyUrl(url: String): Boolean {
        return UrlUtils.isAppWebUrl(url)
    }

    /**
     * AppProxyのアクセストークンを取得（コールバック形式）
     */
    @JavascriptInterface
    fun acquireProxyToken(callbackId: String) {
        coroutineScope.launch {
            val token = oldAuthService.acquireToken(AppConfig.AuthScope.Proxy)
            resolveCallback(callbackId, token?.let { JSONObject.quote(it) } ?: "undefined")
        }
    }

    /**
     * AppProxyのアクセストークンを取得（Blockingあり）
     * - acquireToken（コールバック形式）がどうしても使えない場合に限りこちらを使うこと
     */
    @JavascriptInterface
    fun acquireProxyTokenBlocking(): String? = oldAuthService.acquireTokenBlocking(AppConfig.AuthScope.Proxy)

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