package com.eizaburo.intuneappproxywebviewsample202601

import android.content.DialogInterface.OnClickListener
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.widget.Button
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.eizaburo.intuneappproxywebviewsample202601.auth.AuthService
import com.eizaburo.intuneappproxywebviewsample202601.auth.DefaultAuthService
import com.eizaburo.intuneappproxywebviewsample202601.auth.ProxyAuthService
import com.eizaburo.intuneappproxywebviewsample202601.auth.SignInResult
import com.eizaburo.intuneappproxywebviewsample202601.log.LogcatLogger
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.AuthBridge
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.ProxyBridge
import com.eizaburo.intuneappproxywebviewsample202601.web.bridge.ScanBridge
import com.eizaburo.intuneappproxywebviewsample202601.web.profile.DefaultWebViewProfile
import com.eizaburo.intuneappproxywebviewsample202601.web.profile.PrepareResult
import com.eizaburo.intuneappproxywebviewsample202601.web.profile.ProxyWebViewProfile
import com.eizaburo.intuneappproxywebviewsample202601.web.profile.WebViewProfile
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val logger = LogcatLogger("Main")

    private lateinit var authService: AuthService
    private lateinit var webViewProfile: WebViewProfile

    private lateinit var loadingLayout: ConstraintLayout

    private lateinit var retryLayout: ConstraintLayout
    private lateinit var retryButton: Button
    private lateinit var switchAccountButton: Button
    private lateinit var switchAccountText: TextView

    private lateinit var webLayout: ConstraintLayout
    private lateinit var reloadButton: Button
    private lateinit var backButton: Button
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // アプリ起動時の処理を実行
        handleCreate()
    }

    /**
     * アプリ起動イベントハンドラ
     */
    private fun handleCreate() {
        lifecycleScope.launch { 
            try {
                // AppProxy対応のON/OFFを設定
                val useProxy = shouldUseProxy()

                // 画面項目を初期化
                initViews()

                // サービスを初期化
                if (useProxy) {
                    initProxyServices()
                } else {
                    initDefaultServices()
                }

                // WebView設定
                webViewProfile.configure(webView)

                // Webサイトを読み込む
                loadWebSite()
            } catch (exception: Exception) {
                logger.error("handleCreate", exception)
            }
        }
    }

    /**
     * 再試行イベントハンドラ
     */
    private fun handleRetry() {
        lifecycleScope.launch {
            try {
                // Webサイトを読み込む
                loadWebSite()
            } catch (exception: Exception) {
                logger.error("handleRetry", exception)
                showDialog(
                    "予期せぬエラー",
                    "予期せぬエラーが発生しました。アプリケーション管理者にお問い合わせください。"
                )
                showRetryLayout(true)
            }
        }
    }

    /**
     * 別アカウント利用イベントハンドラ
     */
    private fun handleSwitchAccount() {
        showConfirmDialog(
            "別アカウントを利用",
            "セキュリティ保護のためアプリが一度終了する場合があります。続行しますか？"
        ) { _, _ ->
            lifecycleScope.launch {
                try {
                    // サインアウト
                    authService.signOut()

                    /**
                     * AppProxy対応版の場合、通常はIntuneセキュリティ保護機能により、サインアウト時にアプリが強制終了する。
                     * 強制終了しない場合に限り、以下の処理へ進む。
                     */

                    // Webサイトを読み込む
                    loadWebSite()
                } catch (exception: Exception) {
                    logger.error("handleSwitchAccount", exception)
                    showDialog(
                        "予期せぬエラー",
                        "予期せぬエラーが発生しました。アプリケーション管理者にお問い合わせください。"
                    )
                    showRetryLayout(true)
                }
            }
        }
    }

    /**
     * AppProxy対応のON/OFFを設定
     */
    private fun shouldUseProxy(): Boolean {
        // 本サンプルアプリでは、KYOCERA端末のみONにしている
        return when (Build.BRAND) {
            "KYOCERA" -> true
            else -> false
        }
    }

    /**
     * 画面項目を初期化
     */
    private fun initViews() {
        loadingLayout = findViewById(R.id.loadingLayout)

        retryLayout = findViewById(R.id.retryLayout)
        retryButton = findViewById(R.id.retryButton)
        retryButton.setOnClickListener { handleRetry() }
        switchAccountButton = findViewById(R.id.switchAccountButton)
        switchAccountButton.setOnClickListener { handleSwitchAccount() }
        switchAccountText = findViewById(R.id.switchAccountText)

        webLayout = findViewById(R.id.webLayout)
        reloadButton = findViewById(R.id.reloadButton)
        reloadButton.setOnClickListener { webViewProfile.openWebsite(webView) }
        backButton = findViewById(R.id.backButton)
        backButton.setOnClickListener { showRetryLayout(true) }
        webView = findViewById(R.id.webView)

        showLoadingLayout()
    }

    /**
     * 標準版（AppProxy非対応）サービスを初期化
     */
    private suspend fun initDefaultServices() {
        // AuthService
        val authLogger = LogcatLogger("Auth")
        authService = DefaultAuthService.create(applicationContext, authLogger)

        // Bridge
        val authBridge = AuthBridge(webView, this, lifecycleScope, authService)
        val scanBridge = ScanBridge()

        // WebViewProfile
        webViewProfile = DefaultWebViewProfile(authBridge, scanBridge)
    }

    /**
     * AppProxy対応版サービスを初期化
     */
    private suspend fun initProxyServices() {
        // AuthService
        val authLogger = LogcatLogger("Auth")
        authService = ProxyAuthService.create(applicationContext, authLogger)

        // Bridge
        val proxyBridge = ProxyBridge(webView, lifecycleScope, authService)
        val authBridge = AuthBridge(webView, this, lifecycleScope, authService)
        val scanBridge = ScanBridge()

        // WebViewProfile
        val webLogger = LogcatLogger("Web")
        webViewProfile = ProxyWebViewProfile(proxyBridge, authBridge, scanBridge, authService, webLogger)
    }

    /**
     * Webサイトを読み込む
     */
    private suspend fun loadWebSite() {
        // 読込中画面を表示
        showLoadingLayout()

        // 準備
        val prepareResult = webViewProfile.prepareToOpen(this)

        // Webサイトを開いて表示
        if (prepareResult is PrepareResult.Success) {
            webViewProfile.openWebsite(webView)
            showWebLayout()
            return
        }

        // サインインエラーを表示
        if (prepareResult is PrepareResult.Failure.SignInFailed) {
            when (prepareResult.signInResult) {
                // MSサインインエラー
                is SignInResult.Failure.MsSignInFailed -> {
                    showDialog(
                        "サインインエラー",
                        "サインインに失敗しました。再度お試しください。"
                    )
                    showRetryLayout(false)
                }

                // IntuneMAM登録完了確認タイムアウト
                is SignInResult.Failure.MamCheckTimeout -> {
                    showDialog(
                        "アクセス権限確認エラー",
                        "アクセス権限の確認中にタイムアウトが発生しました。再度お試しください。"
                    )
                    showRetryLayout(true)
                }

                // AppProxy認証エラー
                is SignInResult.Failure.ProxyAuthFailed -> {
                    showDialog(
                        "アクセス権限確認エラー",
                        "アクセス権限がありません。アプリケーション管理者にお問い合わせいただくか、別のアカウントをご利用ください。"
                    )
                    showRetryLayout(true)
                }
            }
        }
    }

    /**
     * 読込中画面を表示
     */
    private fun showLoadingLayout() {
        loadingLayout.visibility = View.VISIBLE
        retryLayout.visibility = View.GONE
        webLayout.visibility = View.GONE
    }

    /**
     * 再試行画面を表示
     */
    private fun showRetryLayout(showsSwitchAccount: Boolean) {
        loadingLayout.visibility = View.GONE
        retryLayout.visibility = View.VISIBLE
        webLayout.visibility = View.GONE

        if (showsSwitchAccount) {
            switchAccountButton.visibility = View.VISIBLE
            switchAccountText.visibility = View.VISIBLE
        } else {
            switchAccountButton.visibility = View.GONE
            switchAccountText.visibility = View.GONE
        }
    }

    /**
     * Web画面を表示
     */
    private fun showWebLayout() {
        loadingLayout.visibility = View.GONE
        retryLayout.visibility = View.GONE
        webLayout.visibility = View.VISIBLE
    }

    /**
     * ダイアログ表示
     */
    private fun showDialog(title: String, message: String, onConfirm: OnClickListener? = null) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", onConfirm)
            .show()
    }

    /**
     * 確認ダイアログ表示
     */
    private fun showConfirmDialog(title: String, message: String, onConfirm: OnClickListener) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", onConfirm )
            .setNegativeButton("Cancel", null)
            .show()
    }
}