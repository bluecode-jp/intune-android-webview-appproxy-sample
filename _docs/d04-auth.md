<!-- omit in toc -->
# 認証機能を実装

- [概要](#概要)
- [MSアカウント認証機能を実装](#msアカウント認証機能を実装)
- [認証情報キャッシュ管理機能を実装](#認証情報キャッシュ管理機能を実装)
- [Intuneアプリ保護ポリシー適用機能を実装](#intuneアプリ保護ポリシー適用機能を実装)
- [認証機能の利用窓口を実装](#認証機能の利用窓口を実装)
  - [AppProxy対応版のサインイン関数について](#appproxy対応版のサインイン関数について)
  - [アクセストークン取得関数について](#アクセストークン取得関数について)

## 概要

認証機能を構成するソースコードは以下の通りです。

- auth
  - Account.kt
    - アカウント情報の独自クラス（MSALのIAccountをラップ）
  - AuthInfo.kt
    - 認証情報の独自クラス（MSALのIAuthenticationResultをラップ）
  - AuthResult.kt
    - 認証結果のクラス
  - internal
    - MsAuthenticator.kt
      - MSアカウント認証機能のクラス
    - AuthCacheManager.kt
      - 認証情報キャッシュ管理機能のクラス
    - IntuneAppProtection.kt
      - Intuneアプリ保護ポリシー適用機能のクラス
  - SignInResult.kt
    - サインイン結果のクラス
  - AuthService.kt
    - 認証機能の利用窓口のインターフェース
  - DefaultAuthService.kt
    - 標準版（AppProxy非対応）の認証機能の利用窓口となるクラス
  - ProxyAuthService.kt
    - AppProxy対応版の認証機能の利用窓口となるクラス

これから主な実装ポイントを説明します。詳細はソースコードをご覧ください。

## MSアカウント認証機能を実装

- auth/internal/MsAuthenticator.kt

MSALの関数はコールバック形式で使いにくいため、suspend形式の関数に変換しています。

**参考資料**
- [MSAL for Android 公式リポジトリ](https://github.com/AzureAD/microsoft-authentication-library-for-android)

## 認証情報キャッシュ管理機能を実装

- auth/internal/AuthCacheManager.kt

本アプリでは同じscopeのアクセストークンを頻繁に取得する機会が発生します。
毎回MSALを使うとパフォーマンスが低下するため、キャッシュ機能を作って取得済みの認証情報（アクセストークンが含まれる）を再利用します。

キャッシュの有効期限として、以下の2種類を作っています。（アクセストークンの期限はおよそ60分）

- EXPIRED_MINUTES
  - アクセストークン期限切れまで2分を切っている場合（既に期限切れの場合も含む）
  - キャッシュは使わず、すぐにMSALを使って新しい認証情報を取得して返します。
    - 新しい認証情報はキャッシュに上書き保存します。
- SHOULD_REFRESH_MINUTES
  - アクセストークン期限切れまで30分を切っている場合
  - キャッシュは一旦そのまま返しますが、バックグラウンドでMSALを使い新しい認証情報を取得します。
    - 新しい認証情報はキャッシュに上書き保存します。

取得関数として以下の2種類を作成しています。

- acquireAuth
  - suspend形式
- acquireAuthBlocking
  - blocking形式

できるだけsuspend形式の関数を使い、やむを得ずsuspend形式が使えない箇所に限りblocking形式の関数を使います。

## Intuneアプリ保護ポリシー適用機能を実装

- auth/internal/IntuneAppProtection.kt

App Proxyへアクセスするには、Intune App SDKを使ってIntuneアプリ保護ポリシーを適用させる必要あります。

`registerMam`関数でポリシー適用を開始します。適用完了までにタイムラグがあるため、`isEnrolled`関数を使って適用完了したか確認します。（適用完了が確認できたのち、App Proxyへのアクセスを別途行います。）

**参考資料**

- [Microsoft Learn - Intune App SDK for Android (Phase 4)](https://learn.microsoft.com/ja-jp/intune/intune-service/developer/app-sdk-android-phase4)

## 認証機能の利用窓口を実装

- auth/AuthService.kt
- auth/DefaultAuthService.kt
- auth/ProxyAuthService.kt

インターフェース（AuthService）およびその実装クラスとして標準版（DefaultAuthService）とAppProxy対応版（ProxyAuthService）を作成します。

> 外部のコンポーネントが認証機能を利用する際は、`auth/internal`にあるクラスは直接使わずに、上記の利用窓口クラスを使います。

### AppProxy対応版のサインイン関数について

以下の処理を行います。

- MSサインイン
- IntuneMAM登録（Intuneアプリ保護ポリシー適用）を要求
- IntuneMAM登録の完了を確認
- AppProxy認証

「IntuneMAM登録の完了を確認」は、whileループを使って繰り返し確認します。
完了しない場合にアプリが動かない状態になるのを避けるため、タイムアウトを作っています。

「AppProxy認証」は、AppProxyのアクセストークンを取得できるかどうかを確認します。

### アクセストークン取得関数について

以下の2種類を作成しています。

- acquireToken
  - suspend形式
- acquireTokenBlocking
  - blocking形式

できるだけsuspend形式の関数を使い、やむを得ずsuspend形式が使えない箇所に限りblocking形式の関数を使います。
