package com.eizaburo.intuneappproxywebviewsample202601.web

import android.webkit.WebView

/**
 * WebViewユーティリティ
 */
object WebViewUtils {
    /**
     * JavaScriptアセットファイルを読み込む
     */
    fun loadJsAsset(
        assetPath: String,
        webView: WebView?,
        url: String?
    ) {
        if (webView != null && url != null && UrlUtils.isAppWebUrl(url)) {
            val script = TextAssetLoader.loadContent(webView.context, assetPath)
            if (script != null) {
                webView.evaluateJavascript(script, null)
            }
        }
    }
}