package com.eizaburo.intuneappproxywebviewsample202601.web.default

import android.webkit.JavascriptInterface

/**
 * WebView内のJavaScriptから呼び出し可能なネイティブAPI
 * - AppProxy対応の使用有無に関わらず共通で使用するもの
 */
class DefaultJsBridge {

    /**
     * 本アプリでは例としてscan関数を提供
     */
    @JavascriptInterface
    fun scan(): String {
        return "Scan with Android"
    }
}