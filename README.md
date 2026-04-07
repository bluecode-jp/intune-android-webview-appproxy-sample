<!-- omit in toc -->
# Intune Android WebView AppProxy Sample

- [概要](#概要)
- [App Proxyアクセストークン付与](#app-proxyアクセストークン付与)
- [認証プロセス](#認証プロセス)
- [技術的制約](#技術的制約)
  - [Authorizationヘッダーの専有](#authorizationヘッダーの専有)
  - [全てのリクエストに対応するため複数の異なる方法が必要](#全てのリクエストに対応するため複数の異なる方法が必要)
  - [リクエスト種別を網羅するテストが必要](#リクエスト種別を網羅するテストが必要)
- [サンプルアプリのセットアップ手順](#サンプルアプリのセットアップ手順)

## 概要

AppProxyの条件付きアクセスをクリアしてWebサイトにアクセスできるAndroid WebViewアプリのサンプルです。

開発ガイドは[こちら](./_docs/README.md)

## App Proxyアクセストークン付与

App Proxyで保護されたWebサイトにAndroid WebViewからアクセスするため、HTTPリクエストのAuthorizationヘッダーにApp Proxyアクセストークンを付与します。

最初のページを取得するリクエストだけでなく

- ページに付随するアセットファイル（CSS, JS, etc）を取得するリクエスト
- リンククリック時のページ遷移リクエスト
- フォーム送信のリクエスト
- JavaScriptを使った非同期通信のリクエスト
- その他あらゆるリクエスト

上記のリクエスト**全て**にアクセストークンを付与する必要があります。

これを実現するには `webView.loadUrl()` にてアクセストークンを渡す方法では不十分であり、それ以外の様々な方法を駆使して対応します。

## 認証プロセス

App Proxyアクセストークンを取得するために、以下の認証プロセスを行います。

- サインイン
- Intuneアプリ保護ポリシー適用
- App Proxy認証

## 技術的制約

全てのHTTPリクエストのAuthorizationヘッダーにApp Proxyアクセストークンを付与するという仕組み上、以下の制約と課題があります。

### Authorizationヘッダーの専有

AuthorizationヘッダーはApp Proxyアクセストークン付与に使うため、他の用途では利用できません。

### 全てのリクエストに対応するため複数の異なる方法が必要

単一の方法で全てのHTTPリクエストに対応することはできません。リクエスト種別ごとに異なる方法が必要です。

| リクエスト種別 | WebView側の方法 | JavaScript側の方法 | 備考 |
|---------------|-------------|----------------|------|
| ページ取得 | ✅ ShouldInterceptRequestを使う | ❌ 対応不可 | |
| フォーム送信 | ❌ 対応不可 | ✅ submitイベントに割り込む | 特殊ケースへの個別対応が必要 |
| 非同期通信（Ajax） | ❌ body付きは対応不可 | ✅ XMLHttpRequest/Fetch APIを改造する | |

**注意**: 上記のリクエスト種別は一部であり、Webサイトによっては他にも様々な種別のリクエストが発生します。全てのリクエスト種別を事前に把握することは困難なため、実際の開発では個別に対応方法の調査が必要になるケースがあります。

### リクエスト種別を網羅するテストが必要

全てのHTTPリクエスト種別を網羅できる程度のテストを、Androidアプリ上で実施する必要があります。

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
