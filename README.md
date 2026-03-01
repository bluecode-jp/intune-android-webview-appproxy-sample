<!-- omit in toc -->
# Intune Android WebView AppProxy Sample

- [概要](#概要)
- [App Proxyアクセストークン付与](#app-proxyアクセストークン付与)
- [認証プロセス](#認証プロセス)
- [技術的制約](#技術的制約)
  - [Authorizationヘッダーの専用利用](#authorizationヘッダーの専用利用)
  - [複数のHTTPリクエスト捕捉方法の組み合わせが必須](#複数のhttpリクエスト捕捉方法の組み合わせが必須)
  - [包括的なテストが必須](#包括的なテストが必須)
- [サンプルアプリのセットアップ手順](#サンプルアプリのセットアップ手順)

## 概要

AppProxyの条件付きアクセスをクリアしてWebサイトにアクセスできるAndroid WebViewアプリのサンプルです。

技術詳細は[こちら](./_docs/)

## App Proxyアクセストークン付与

App Proxyで保護されたWebサイトにAndroid WebViewからアクセスするには、App Proxyアクセストークンを取得して、HTTPリクエストのAuthorizationヘッダーに付与する必要があります。

これはトップページを開く時（`webView.loadUrl()`）だけではなく、

- Webページに付随するCSSやJSファイルのリクエスト
- リンククリック時のページ遷移リクエスト
- フォーム送信のリクエスト
- JavaScriptを使った非同期通信のリクエスト
- その他

Webサイトを操作して発生する上記のあらゆるリクエスト**全て**に対して、アクセストークンを付与する必要があります。

## 認証プロセス

App Proxyアクセストークンを取得するために、以下の認証プロセスを行います。

- サインイン
- Intuneアプリ保護ポリシー適用
- App Proxyアクセス権限確認

## 技術的制約

WebViewで開いたWebサイトを操作して発生する全てのHTTPリクエストのAuthorizationヘッダーにApp Proxyアクセストークンを付与するという仕組み上、以下の制約と課題があります。

### Authorizationヘッダーの専用利用

全てのHTTPリクエストのAuthorizationヘッダーをApp Proxyアクセストークンの付与に使用するため、他の用途でAuthorizationヘッダーを利用できません。

### 複数のHTTPリクエスト捕捉方法の組み合わせが必須

Webサイトで発生する全てのHTTPリクエストに対応する必要がありますが、単一の方法ですべてを網羅することはできません。リクエスト種類別に異なるアプローチを組み合わせる必要があります。

| リクエスト種類 | WebView API | JavaScript API | 備考 |
|---------------|-------------|----------------|------|
| ページロード時 | ✅ ShouldInterceptRequest | ❌ 対応不可 | |
| フォーム送信 | ❌ 対応不可 | ✅ submitイベント捕捉 | 特殊ケースへの個別対応が必要 |
| 非同期通信（Ajax） | ❌ ボディ付きは対応不可 | ✅ XMLHttpRequest/Fetch API改造 | |

**注意**: 上記は代表的なパターンの例であり、Webサイトによっては他にも様々なHTTPリクエストパターンが存在する可能性があります。すべてのパターンを事前に把握することは困難なため、実際の開発では個別対応が必要になる場合があります。

### 包括的なテストが必須

Webサイトで発生する全てのHTTPリクエストパターンを網羅できる程度のテストを、Androidアプリ上で実施する必要があります。

Webサイトの全機能をテストする必要はありませんが、HTTPリクエストの種類や発生パターンが十分網羅される範囲でテストを行う必要があります。全てのHTTPリクエストが適切に捕捉され、App Proxyアクセストークンが付与されていることを確認する必要があります。

## サンプルアプリのセットアップ手順

Git Cloneしたのち、Android Studioで`android-app`ディレクトリのプロジェクトを開きます。

`android-app`ディレクトリ直下にある`local.properties`ファイルに以下のローカル設定値を追加します。（値はサンプルです。）

```properties:local.properties
# Androidアプリのパッケージ名（アプリストアでの識別子）
application.id=com.example.myapp
# Androidアプリのバージョンコード
version.code=1
# Androidアプリのバージョン名
version.name=0.0.1

# EntraIDアプリケーションのテナントID
msal.tenant.id=12345678-1234-1234-1234-123456789012
# EntraIDアプリケーションのクライアントID
msal.client.id=87654321-4321-4321-4321-210987654321
# MSALのリダイレクトURL
msal.redirect.uri=msauth://com.example.myapp/WWKsWNmxHAoZi6dIqRlv0EEY%2B8s%3D
# MSALのリダイレクトパス
msal.redirect.path=/WWKsWNmxHAoZi6dIqRlv0EEY+8s=

# WebサイトURL
web.url=https://sample.website.com

# App ProxyのORIGIN
proxy.origin=https://sample.website.com
# App Proxyアクセストークンのスコープ
proxy.scope=https://sample.website.com/user_impersonation

# デバッグ用キーストアファイルのパス
debug.store.file=/path/to/your/keystore.jks
# キーストアのパスワード
debug.store.password=your-keystore-password
# キーのエイリアス
debug.key.alias=your-key-alias
# キーのパスワード
debug.key.password=your-key-password
```

追加完了後、アプリをビルドします。

**注意事項**: Android Studioで初回プロジェクトを開いた際、一部ファイルが未生成のため警告が表示されますが、ビルドを実行すると必要なファイルが自動生成され、警告も解消されてビルドが成功します。
