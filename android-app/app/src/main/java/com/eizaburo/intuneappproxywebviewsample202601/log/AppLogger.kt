package com.eizaburo.intuneappproxywebviewsample202601.log

import java.lang.Exception

/**
 * アプリケーションログ機能
 */
interface AppLogger {
    /**
     * 通常ログ出力
     */
    fun info(msg: String)

    /**
     * エラーログ出力
     */
    fun error(msg: String, exception: Exception? = null)
}