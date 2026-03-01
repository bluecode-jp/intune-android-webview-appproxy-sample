package com.eizaburo.intuneappproxywebviewsample202601.web

import android.webkit.WebView

/**
 * WebView構成
 */
interface WebViewProfile {
    /**
     * 設定
     */
    fun configure(webView: WebView)

    /**
     * トップページを開く
     */
    fun load(webView: WebView)
}