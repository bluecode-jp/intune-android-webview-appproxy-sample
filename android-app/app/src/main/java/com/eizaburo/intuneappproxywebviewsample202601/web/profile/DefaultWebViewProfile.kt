package com.eizaburo.intuneappproxywebviewsample202601.web.profile

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import com.eizaburo.intuneappproxywebviewsample202601.AppConfig
import com.eizaburo.intuneappproxywebviewsample202601.web.WebViewUtils
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.AuthBridge
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.ScanBridge

/**
 * 標準版（AppProxy非対応）のWebView構成
 */
class DefaultWebViewProfile (
    private val authBridge: AuthBridge,
    private val scanBridge: ScanBridge,
) : WebViewProfile {
    /**
     * 設定
     */
    @SuppressLint("SetJavaScriptEnabled")
    override fun configure(webView: WebView) {
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        // Android機能をJavaScriptに公開
        webView.addJavascriptInterface(authBridge, AuthBridge.NAME)
        webView.addJavascriptInterface(scanBridge, ScanBridge.NAME)

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)

                // assetを読み込む
                WebViewUtils.loadJsAsset(AuthBridge.ASSET_PATH, view, url)
            }
        }
    }

    /**
     * トップページを開く
     */
    override fun load(webView: WebView) {
        webView.loadUrl(AppConfig.Web.Url)
    }
}