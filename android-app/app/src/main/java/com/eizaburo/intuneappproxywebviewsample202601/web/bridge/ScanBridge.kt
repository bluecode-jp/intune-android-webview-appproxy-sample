package com.eizaburo.intuneappproxywebviewsample202601.web.bridge

import android.webkit.JavascriptInterface

/**
 * Bridgeのサンプル
 * - AuthBridge,ProxyBridge以外でJavaScriptに機能を公開する場合は、このように別途Bridgeを作成する
 * - 機能ごとにBridgeを分割して作成するとわかりやすい
 */
class ScanBridge {
    companion object {
        /**
         * 公開名
         */
        const val NAME = "AndroidScanBridge"
    }

    /**
     * 公開する関数の例
     */
    @JavascriptInterface
    fun scan(): String {
        return "Scan with Android"
    }
}