<!-- omit in toc -->
# Entra ID アプリケーション設定

- [開発者から必要な情報を収集](#開発者から必要な情報を収集)
- [Entra ID アプリケーション作成](#entra-id-アプリケーション作成)
- [リダイレクトURIの追加](#リダイレクトuriの追加)
- [APIのアクセス許可の追加](#apiのアクセス許可の追加)
  - [Microsoft Mobile Application Managementの検索](#microsoft-mobile-application-managementの検索)
  - [AppProxyのuser\_impersonationについて](#appproxyのuser_impersonationについて)
  - [AppProxyの検索方法](#appproxyの検索方法)
- [開発者への情報提供](#開発者への情報提供)

## 開発者から必要な情報を収集

Androidアプリの設定に必要な以下の情報を開発者にご確認ください：

- **アプリケーションID**
- **署名ハッシュ**

## Entra ID アプリケーション作成

Androidアプリに対応するEntra ID アプリケーションを作成します。

## リダイレクトURIの追加

提供いただいたアプリケーションIDと署名ハッシュを入力して、AndroidアプリのリダイレクトURIを登録します。

![リダイレクトURIの追加](./_images/entra-id-app-redirect-uri.png)

## APIのアクセス許可の追加

以下のアクセス許可を追加します：

- **Microsoft Mobile Application Management** の全て
- **AppProxy** の user_impersonation

### Microsoft Mobile Application Managementの検索
「Microsoft Mobile Application Management」と検索してください。

![MAMスコープ追加](./_images/entra-id-app-mam-scope-add.png)

### AppProxyのuser_impersonationについて
AppProxyの新規作成時にデフォルトで公開されています。

![Proxyスコープ定義](./_images/entra-id-app-proxy-scope-def.png)

### AppProxyの検索方法
AppProxyはクライアントIDまたは名前で検索できます。

![Proxyスコープ定義](./_images/entra-id-app-proxy-scope-add.png)


## 開発者への情報提供

設定完了後、以下の情報を開発者の方にお伝えください：

**Entra ID アプリケーション**
- クライアントID
- テナントID

![概要情報](./_images/entra-id-app-info.png)

**AppProxy**
- user_impersonationのスコープ

![Proxyスコープ情報](./_images/entra-id-app-proxy-scope-info.png)
