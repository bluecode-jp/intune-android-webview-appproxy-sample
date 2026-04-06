<!-- omit in toc -->
# Web機能を実装

- [概要](#概要)
- [認証機能をJavaScriptに公開する](#認証機能をjavascriptに公開する)
- [全てのHTTPにAppProxyアクセストークンを付与する](#全てのhttpにappproxyアクセストークンを付与する)
  - [XMLHttpRequest/Fetch APIを改造する](#xmlhttprequestfetch-apiを改造する)
  - [shouldInterceptRequestでHTTPリクエストに割り込む](#shouldinterceptrequestでhttpリクエストに割り込む)
- [事前にサインインする](#事前にサインインする)
- [注意事項](#注意事項)

## 概要

WebViewを構成する機能として、標準版（AppProxy非対応）とAppProxy対応版の2種類を作成します。

ソースコードは以下の通りです。

- assets
  - auth.js
    - Android認証機能のラッパー
  - proxy.js
    - App Proxy対応処理
- web
  - bridge
    - AuthBridge.kt
      - WebViewのJavaScriptに公開する認証機能
    - ProxyBridge.kt
      - WebViewのJavaScriptに公開するAppProxy対応機能
    - ScanBridge.kt
      - 上記以外のBridgeのサンプル
  - profile
    - WebViewProfile.kt
      - WebView構成（インターフェース）
    - DefaultWebViewProfile.kt
      - 標準版（AppProxy非対応）のWebView構成
    - ProxyWebViewProfile.kt
      - AppProxy対応版のWebView構成
    - PrepareResult.kt
      - Webサイトを開く前の準備処理の結果
  - UrlUtils.kt
    - URLユーティリティ
  - TextAssetLoader.kt
    - assets配下のテキストファイルを読み込む機能
  - WebViewUtils.kt
    - WebViewユーティリティ

これから主な実装ポイントを説明します。詳細はソースコードをご覧ください。

## 認証機能をJavaScriptに公開する

- web/bridge/AuthBridge.kt
- assets/auth.js

上記2つのソースコードを組み合わせて、JavaScriptに以下の関数を作成します。

```ts
window.AndroidAuth.signIn
window.AndroidAuth.acquireToken
window.AndroidAuth.getUsername
window.AndroidAuth.signOut
```

これにより、Webサイト側で上記の関数を使って認証機能を実装できるようになります。

**コールバックの利用について**

`@JavascriptInterface`で公開する関数は、suspend形式にできず、非同期的に戻り値を返せません。

この制約を回避するため、Bridgeの内部で非同期処理を行う（suspend形式の関数を使う）場合は、コールバックベースで戻り値を橋渡しします。その上でJavaScript側の関数は、Promise形式の非同期関数として作成します。

**WebViewへの適用について**

Bridgeおよびjsは、WebViewProfileクラスにて、以下の方法でWebViewに適用します。

- Bridge
  - webView.addJavascriptInterfaceを利用
- js
  - webViewClientのonPageFinishedをoverrideして読み込む

## 全てのHTTPにAppProxyアクセストークンを付与する

App Proxyで保護されたWebサイトにアクセスするため、全てのHTTPリクエストにAppProxyアクセストークンを付与します。

本サンプルアプリでは、以下のリクエスト種別に対応しています。

**対応済み**
- **非同期通信**: XMLHttpRequest、Fetch APIによるリクエスト
  - 対応箇所：assets/proxy.js
- **ページロード時のリクエスト**: HTML、CSS、JavaScript、画像などのリソース取得
  - 対応箇所：web/profile/ProxyWebViewProfile.kt

**未対応（実装方法の調査が別途必要）**
- **フォーム送信**: POST形式のフォーム送信
- **ダウンロード**: ファイルダウンロードリクエスト
- **その他、上記以外のリクエスト**

### XMLHttpRequest/Fetch APIを改造する

- web/bridge/ProxyBridge.kt
- assets/proxy.js

上記2つのソースコードを組み合わせて、JavaScriptのXMLHttpRequestおよびFetch APIを改造し、リクエスト送信時にAppProxyアクセストークンを付与します。

shouldInterceptRequest側との二重実行を回避するため、アクセストークン付与済みのリクエストをヘッダーにマークします。

### shouldInterceptRequestでHTTPリクエストに割り込む

- web/profile/ProxyWebViewProfile.kt

webViewClientのshouldInterceptRequesをoverrideしてHTTPリクエストに割り込み、AppProxyアクセストークンを付与します。

ただし、アクセストークン付与対象のHTTPリクエストは以下の通りとします。

- GET、HEADメソッドのみ対応
  - POST等のbody付きリクエストは対応不可（元リクエストのbodyを取得できないため）
- App Proxy内のURLのみ対応
- JavaScript側（assets/proxy.js）で既に処理済みのリクエストは除外

**shouldAddToken関数**

アクセストークン付与対象とするかを判定します。

**sendRequestWithToken**

対象のHTTPリクエストにアクセストークンを付与して送信します。

**showErrorPage**

予期せぬエラーが発生した場合に、エラーページを表示します。

## 事前にサインインする

- web/profile/ProxyWebViewProfile.kt

AppProxy対応版は、Webサイトを開く前に、prepareToOpen関数で事前にサインインします。

サインイン結果がわかる戻り値を返すことで、ProxyWebViewProfileを使う側（MainActivity）は、成功した場合のみWebサイトを開く、失敗した場合は失敗理由に応じたエラーメッセージを表示する、といった処理が可能になります。

## 注意事項

本サンプルアプリは、以下のHTTPリクエストに対応していません。

- **フォーム送信**: POST形式のフォーム送信
- **ダウンロード**: ファイルダウンロードリクエスト
- **その他**: 非同期通信およびページロード以外のリクエスト

もしWebViewで表示するWebサイトでこれらのHTTPリクエストが発生する場合は、対応方法を別途調査していただく必要があります。
