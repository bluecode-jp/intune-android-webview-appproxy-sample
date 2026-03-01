<!-- omit in toc -->
# Web機能を実装

- [概要](#概要)
  - [アクセストークンを全てのHTTPリクエストに付与する](#アクセストークンを全てのhttpリクエストに付与する)
  - [認証情報をWebサイトに伝達する](#認証情報をwebサイトに伝達する)
  - [関係するソースコード](#関係するソースコード)
- [ProxyJsBridge.kt](#proxyjsbridgekt)
- [proxy.js](#proxyjs)
  - [認証まわりの関数を作成](#認証まわりの関数を作成)
  - [XMLHttpRequestおよびFetch APIを改造](#xmlhttprequestおよびfetch-apiを改造)
- [TextAssetLoader.kt](#textassetloaderkt)
- [ProxyWebViewProfile.kt](#proxywebviewprofilekt)
  - [JsBridgeを追加](#jsbridgeを追加)
  - [proxy.jsを実行](#proxyjsを実行)
  - [HTTPリクエストにアクセストークンを付与](#httpリクエストにアクセストークンを付与)
- [注意事項](#注意事項)

## 概要

WebViewに以下の機能を実装します。

- アクセストークンを全てのHTTPリクエストに付与する
- 認証情報をWebサイトに伝達する

### アクセストークンを全てのHTTPリクエストに付与する

App Proxy経由でWebサイトへアクセスするため、App ProxyのアクセストークンをHTTPリクエストのAuthorizationヘッダーに付与します。

WebViewでトップページをロードする時のリクエストだけではなく、

- Webページに付随するCSSやJSファイルのリクエスト
- リンククリック時のページ遷移リクエスト
- フォーム送信のリクエスト
- JavaScriptを使った非同期通信のリクエスト
- その他

上記のあらゆるリクエスト**全て**に対して、アクセストークンを付与する必要があります。

なお本サンプルアプリでは、以下のリクエストパターンに対応しています。

**対応済み**
- **非同期通信**: XMLHttpRequest、Fetch APIによるリクエスト
  - 対応箇所：assets/proxy.js
- **ページロード時のリクエスト**: HTML、CSS、JavaScript、画像などのリソース取得
  - 対応箇所：web/proxy/ProxyWebViewProfile.kt

**未対応（別途実装が必要）**
- **フォーム送信**: POST形式のフォーム送信
- **ダウンロード**: ファイルダウンロードリクエスト
- **その他、上記以外のリクエスト**

### 認証情報をWebサイトに伝達する

ユーザー名の取得や、指定したscopeのアクセストークン取得を、Webサイト内でJavaScriptを使って実行可能にします。

これにより、WebViewで開いたWebサイト上で、ユーザー名の表示などができるようになります。ただし**Webサイト側の実装対応が別途必要**になります。

### 関係するソースコード

- web
  - WebViewProfile.kt
    - WebView構成のインターフェース
    - default
      - DefaultJsBridge.kt
        - App Proxy対応の使用有無に関わらず共通で使用するWebViewブリッジ実装のクラス
        - WebView内のJavaScriptから呼び出し可能なAndroidネイティブAPIを提供する
      - DefaultWebViewProfile.kt
        - App Proxy対応を使用しない場合のWebView構成のクラス
    - proxy
      - ProxyJsBridge.kt
        - App Proxy対応を使う場合のみ使用するWebViewブリッジ実装のクラス
        - WebView内のJavaScriptから呼び出し可能なAndroidネイティブAPIを提供する
      - ProxyWebViewProfile.kt
        - App Proxy対応を使用する場合のWebView構成のクラス
  - TextAssetLoader.kt
    - アセットファイル読込機能
- assets
  - proxy.js
    - App Proxy対応用のJavaScriptプログラム

本サンプルアプリは、App Proxy対応を使用する場合（例：Intune端末からインターネット経由でアクセス）と使用しない場合（例：HHT端末からイオンネット経由でアクセス）の両方に対応するよう、2種類のWebViewProfileクラスおよびJsBridgeクラスを作成しています。

> 常にApp Proxy対応を使用するアプリの場合は、DefaultWebViewProfileは不要です。

これから主な実装ポイントを説明します。詳細はソースコードをご覧ください。

## ProxyJsBridge.kt

認証機能をJavaScriptに提供します。

`@JavascriptInterface`を使って提供する関数はsuspend形式にできないため、内部でsuspend形式の関数を使うものは、コールバック形式の関数にしています。

## proxy.js

以下を実装します。

- 認証まわりの関数を作成
- XMLHttpRequestおよびFetch APIを改造

### 認証まわりの関数を作成

`window.AndroidProxy`オブジェクトに、認証まわりの関数をセットします。

これによりたとえば `window.AndroidProxy.getUsername`関数を使って、Webサイト側でユーザー名の表示が可能になります。

> Webサイト側で、`window.AndroidProxy.getUsername`関数を使ってユーザー名を取得・表示する処理の実装が別途必要になります。

認証まわりの関数は、ProxyJsBridgeと組み合わせてコールバックの仕組みを使い、Promise形式として作成します。

### XMLHttpRequestおよびFetch APIを改造

XMLHttpRequestおよびFetch APIを改造して、リクエスト時にApp Proxyのアクセストークンを毎回付与します。

## TextAssetLoader.kt

アセットファイル読込機能です。これを使ってassets/proxy.jsファイルの内容を読み込み、WebViewに反映させます。

高頻度で呼び出すため、キャッシュを作ってリソース効率をアップしています。


## ProxyWebViewProfile.kt

App Proxy対応を使用する場合のWebView構成のクラスです。
configure関数でWebViewの設定を行います。

### JsBridgeを追加

`addJavascriptInterface`関数を使って追加します。

App Proxy対応専用のJsBridge（ProxyJsBridge）に加え、共通のJsBridge（DefaultJsBridge）があればそれも追加します。

### proxy.jsを実行

WebViewClientのonPageFinished関数をオーバーライドし、ページ読み込みが完了するたびに、assets/proxy.jsファイルのプログラムを実行します。

### HTTPリクエストにアクセストークンを付与

WebViewClientのshouldInterceptRequest関数をオーバーライドし、HTTPリクエストにApp Proxyのアクセストークンを付与します。

ただし、アクセストークン付与対象のHTTPリクエストは以下の通りとします。

- GET、HEADメソッドのみ対応
- POST等のボディ付きリクエストは元リクエストのボディ取得が不可能なため非対応
- App ProxyのOriginのみ対応
- JavaScript側（assets/proxy.js）で既に処理済みのリクエストは除外

**shouldAddToken関数**

アクセストークン付与対象とするかを判定します。

**sendRequestWithToken**

対処のHTTPリクエストにアクセストークンを付与して送信します。

**showErrorPage**

予期せぬエラーが発生した場合に、エラーページを表示します。

## 注意事項

本サンプルアプリでは、以下のHTTPリクエストに対応していません。

- **フォーム送信**: POST形式のフォーム送信
- **ダウンロード**: ファイルダウンロードリクエスト
- **その他**

もしWebViewで表示するWebサイトにこれらのHTTPリクエストを送信する機能がある場合は、対応方法を別途調査していただく必要があります。
