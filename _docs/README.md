# 技術詳細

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
