package com.eizaburo.intuneappproxywebviewsample202601.web.profile

import android.annotation.SuppressLint
import android.app.Activity
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.eizaburo.intuneappproxywebviewsample202601.AppConfig
import com.eizaburo.intuneappproxywebviewsample202601.auth.AuthService
import com.eizaburo.intuneappproxywebviewsample202601.auth.SignInResult
import com.eizaburo.intuneappproxywebviewsample202601.log.AppLogger
import com.eizaburo.intuneappproxywebviewsample202601.web.UrlUtils
import com.eizaburo.intuneappproxywebviewsample202601.web.WebViewUtils
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.AuthBridge
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.ProxyBridge
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.ScanBridge
import java.net.HttpURLConnection
import java.net.URL

/**
 * AppProxy対応版のWebView構成
 */
class ProxyWebViewProfile (
    private val proxyBridge: ProxyBridge,
    private val authBridge: AuthBridge,
    private val scanBridge: ScanBridge,
    private val authService: AuthService,
    private val logger: AppLogger,
) : WebViewProfile {
    /**
     * 設定
     */
    @SuppressLint("SetJavaScriptEnabled")
    override fun configure(webView: WebView) {
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true

        // Android機能をJavaScriptに公開
        webView.addJavascriptInterface(proxyBridge, ProxyBridge.NAME)
        webView.addJavascriptInterface(authBridge, AuthBridge.NAME)
        webView.addJavascriptInterface(scanBridge, ScanBridge.NAME)

        webView.webViewClient = object : WebViewClient() {
            /**
             * ページ読み込み完了時にassetを読み込む
             */
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)

                // assetを読み込む
                WebViewUtils.loadJsAsset(ProxyBridge.ASSET_PATH, view, url)
                WebViewUtils.loadJsAsset(AuthBridge.ASSET_PATH, view, url)
            }

            /**
             * HTTPリクエストに割り込んでアクセストークンを付与
             * - 対象外のリクエストはアクセストークンを付与せずにそのまま実行する
             */
            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                return try {
                    if (request != null && shouldAddToken(request)) {
                        sendRequestWithToken(request)
                    } else {
                        super.shouldInterceptRequest(view, request)
                    }
                } catch(exception: Exception) {
                    logger.error("shouldInterceptRequest", exception)
                    if (view != null && request != null) {
                        showErrorPage(view, request, exception)
                    }
                    WebResourceResponse(null, null, null)
                }
            }
        }
    }

    /**
     * Webサイトを開く前の準備
     */
    override suspend fun prepareToOpen(activity: Activity): PrepareResult {
        // サインイン
        val signInResult = authService.signIn(AppConfig.AuthScope.Graph, activity)

        return when (signInResult) {
            is SignInResult.Success -> PrepareResult.Success
            is SignInResult.Failure -> PrepareResult.Failure.SignInFailed(signInResult)
        }
    }

    /**
     * Webサイトを開く
     */
    override fun openWebsite(webView: WebView) {
        webView.loadUrl(AppConfig.Web.Url)
    }

    /**
     * shouldInterceptRequestにてアクセストークン付与の対象にするか判定
     * - GET, HEAD メソッドのみ（元リクエストのボディの取得がAndroidでは不可能なため）
     * - AppProxy内のURLのみ
     * - Javascriptでアクセストークン付与済みの場合は対象外
     */
    private fun shouldAddToken(request: WebResourceRequest): Boolean {
        if (!UrlUtils.isAppWebUrl(request.url.toString())) {
            return false
        }

        if (request.requestHeaders.keys.any {
                it.equals(ProxyBridge.TOKEN_ADDED_HEADER_KEY, true)
            }) {
            return false
        }

        if (request.method !in listOf("GET", "HEAD")) {
            throw Exception("${request.method} should be handled in proxy.js")
        }

        return true
    }

    /**
     * shouldInterceptRequestにてアクセストークンを付与したHTTPリクエストを送信する
     */
    private fun sendRequestWithToken(originalRequest: WebResourceRequest): WebResourceResponse {
        val token = authService.acquireTokenBlocking(AppConfig.AuthScope.Proxy)
        if (token == null) {
            throw Exception("acquire token failed")
        }

        val connection = URL(originalRequest.url.toString()).openConnection() as HttpURLConnection

        connection.requestMethod = originalRequest.method
        originalRequest.requestHeaders.forEach { (key, value) ->
            connection.setRequestProperty(key, value)
        }

        connection.setRequestProperty("Authorization", "Bearer $token")

        connection.connect()

        var mimeType = connection.contentType
        var encoding = connection.contentEncoding

        mimeType?.let { type ->
            if (type.contains(";")) {
                val parts = type.split(";")
                mimeType = parts[0].trim()
                for (i in 1 until parts.size) {
                    val part = parts[i].trim()
                    if (part.startsWith("charset=")) {
                        encoding = part.substring(8)
                    }
                }
            }
        }

        val responseHeaders = mutableMapOf<String, String>()
        connection.headerFields.forEach { (key, values) ->
            if (key != null && values.isNotEmpty()) {
                responseHeaders[key] = values[0]
            }
        }

        val statusCode = connection.responseCode
        val statusText = connection.responseMessage?.takeIf { it.isNotEmpty() }
            ?: getDefaultHttpStatusText(statusCode)

        val inputStream = if (statusCode >= 400) {
            connection.errorStream
        } else {
            connection.inputStream
        }

        logger.info("method=${originalRequest.method} url=${originalRequest.url} status=$statusCode")

        if (300 <= statusCode && statusCode < 400) {
            throw Exception("status code $statusCode not allowed")
        }

        return WebResourceResponse(
            mimeType,
            encoding,
            statusCode,
            statusText,
            responseHeaders,
            inputStream
        )
    }

    /**
     * レスポンスステータスコードに対応するデフォルトの文字列を取得
     * - WebResourceResponseでは必須項目だが、サーバーからのレスポンスで空になる場合があるため対応。
     */
    private fun getDefaultHttpStatusText(statusCode: Int): String {
        return when (statusCode) {
            200 -> "OK"
            201 -> "Created"
            204 -> "No Content"
            400 -> "Bad Request"
            401 -> "Unauthorized"
            403 -> "Forbidden"
            404 -> "Not Found"
            500 -> "Internal Server Error"
            else -> "Unknown"
        }
    }

    /**
     * shouldInterceptRequestで予期せぬ例外が発生した時にエラーページを表示する
     */
    private fun showErrorPage(
        view: WebView,
        request: WebResourceRequest,
        exception: Exception
    ) {
        view.post {
            val html = """
                    <html>
                        <head>
                            <meta charset='UTF-8'>
                            <title>Error</title>
                        </head>
                        <body style='font-family:sans-serif; padding:20px; background-color:#f8f8f8;'>
                            <h2>WebView.shouldInterceptRequestでエラーが発生しました</h2>
                            <p><strong>Method:</strong> ${request.method}</p>
                            <p><strong>URL:</strong> ${request.url}</p>
                            <p><strong>Message:</strong> ${exception.message ?: "Unknown error"}</p>
                        </body>
                    </html>
                """

            view.stopLoading()
            view.loadDataWithBaseURL(
                "about:blank",
                html,
                "text/html",
                "UTF-8",
                null
            )
        }
    }
}