package com.eizaburo.intuneappproxywebviewsample202601.web.default

import android.annotation.SuppressLint
import android.webkit.WebView
import com.eizaburo.intuneappproxywebviewsample202601.AppConfig
import com.eizaburo.intuneappproxywebviewsample202601.web.WebViewProfile

/**
 * AppProxy対応を使用しない場合のWebView構成
 */
class DefaultWebViewProfile (
    private val defaultJsBridge: DefaultJsBridge,
) : WebViewProfile {

    /**
     * 設定
     */
    @SuppressLint("SetJavaScriptEnabled")
    override fun configure(webView: WebView) {
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        webView.addJavascriptInterface(defaultJsBridge, "Android")
    }

    /**
     * トップページを開く
     */
    override fun load(webView: WebView) {
        webView.loadUrl(AppConfig.Web.Url)
    }
}