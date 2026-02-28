package com.eizaburo.intuneappproxywebviewsample202601.log

import android.util.Log
import java.lang.Exception

class LogcatLogger (
    private val tag: String
) : AppLogger {
    override fun info(msg: String) {
        Log.d(tag, msg)
    }

    override fun error(msg: String, exception: Exception?) {
        Log.e(tag, msg, exception)
    }
}