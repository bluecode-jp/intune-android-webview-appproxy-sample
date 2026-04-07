<!-- omit in toc -->
# 開発ガイド

- [連携する情報](#連携する情報)
- [Azure管理者の手順](#azure管理者の手順)
- [開発者の手順](#開発者の手順)
- [AppProxy対応のON/OFFについて](#appproxy対応のonoffについて)

## 連携する情報

**開発者 → Azure管理者**

- アプリケーションID
- 署名ハッシュ

**Azure管理者 → 開発者**

- Entra ID アプリケーション
  - テナントID
  - クライアントID
- App Proxy
  - user_impersonationのスコープ

## Azure管理者の手順

- [Entra ID アプリケーション設定](./a01-entra-id-app.md)
- [Intuneアプリ保護ポリシーの適用](./a02-intune-app-protection-policy.md)
- [AppProxy条件付きアクセス許可設定](./a03-proxy-ca-grant.md)

## 開発者の手順

- [ローカル設定値を読み込む機能を実装](./d00-local-env.md)
- [MSALインストール](./d01-msal.md)
- [Intune App SDKインストール](./d02-intune-app-sdk.md)
- [ログ機能を実装](./d03-log.md)
- [認証機能を実装](./d04-auth.md)
- [Web機能を実装](./d05-web.md)
- [起動時の処理を実装](./d06-launch.md)

## AppProxy対応のON/OFFについて

本サンプルアプリは、端末に応じて「インターネット（AppProxy経由）」or「イオンネット（AppProxyなし）」を切り替える仕組みになっています。

（例）

- Intune Android端末の場合は、インターネットでAppProxyを経由してWebサイトにアクセスする。
- HHT端末の場合は、イオンネットでAppProxyは経由せずにWebサイトにアクセスする。

この仕組みを作るため、認証機能やWebView構成機能について、AppProxy対応版と標準版（AppProxy非対応）の2種類を作成しています。

- AppProxy対応版
  - ProxyAuthService
  - ProxyWebViewProfile
- 標準版
  - DefaultAuthService
  - DefaultWebViewProfile

※「イオンネット（AppProxyなし）」での利用を想定していないアプリを開発する場合は、標準版の機能の作成は不要になります。
