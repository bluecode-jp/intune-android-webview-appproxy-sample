package com.eizaburo.intuneappproxywebviewsample202601

object AppConfig {
    object AuthScope {
        val Graph = "User.Read"
        val Proxy = BuildConfig.PROXY_SCOPE
    }

    object Proxy {
        val Origin = BuildConfig.PROXY_ORIGIN
    }

    object Web {
        val Url = BuildConfig.WEB_URL
    }
}