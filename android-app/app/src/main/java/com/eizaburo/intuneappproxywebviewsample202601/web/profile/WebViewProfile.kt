package com.eizaburo.intuneappproxywebviewsample202601.web.profile

import android.app.Activity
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
     * Webサイトを開く前の準備
     */
    suspend fun prepareToOpen(activity: Activity): PrepareResult

    /**
     * Webサイトを開く
     */
    fun openWebsite(webView: WebView)
}