package com.eizaburo.intuneappproxywebviewsample202601.web

import com.eizaburo.intuneappproxywebviewsample202601.AppConfig
import java.net.URI

/**
 * URLユーティリティ
 */
object UrlUtils {
    /**
     * URLのOriginを取得
     */
    private fun getOrigin(url: String): String {
        val uri = URI(url)
        val scheme = uri.scheme
        val host = uri.host
        val port = uri.port

        return if (port == -1) {
            "$scheme://$host"
        } else {
            "$scheme://$host:$port"
        }
    }

    /**
     * アプリで開くWebサイトのOrigin
     */
    private val appWebOrigin by lazy {
        getOrigin(AppConfig.Web.Url)
    }

    /**
     * アプリで開くWebサイトに含まれるURLかどうかを判定
     */
    fun isAppWebUrl(url: String): Boolean {
        return getOrigin(url) == appWebOrigin
    }
}