package com.eizaburo.intuneappproxywebviewsample202601.web.profile

import android.webkit.WebView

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