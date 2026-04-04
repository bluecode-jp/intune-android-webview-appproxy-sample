package com.eizaburo.intuneappproxywebviewsample202601.web.bridge

import android.webkit.JavascriptInterface

/**
 * AuthBridge・ProxyBridge以外の
 * Bridge（WebViewのJavaScriptに公開するScan機能）のサンプル
 * - feature毎にBridgeを分けて作成するとわかりやすい
 */
class ScanBridge {
    companion object {
        /**
         * 公開名
         */
        const val NAME = "AndroidScanBridge"
    }

    /**
     * 例：scan関数
     */
    @JavascriptInterface
    fun scan(): String {
        return "Scan with Android"
    }
}