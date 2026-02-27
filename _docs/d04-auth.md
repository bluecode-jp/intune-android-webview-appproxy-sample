<!-- omit in toc -->
# 認証機能を実装

- [概要](#概要)
- [Account.kt](#accountkt)
- [AuthInfo.kt](#authinfokt)
- [AuthResult.kt](#authresultkt)
- [CheckPermissionResult.kt](#checkpermissionresultkt)
- [MsAuthenticator.kt](#msauthenticatorkt)
- [AuthCacheManager.kt](#authcachemanagerkt)
- [IntuneAppProtection.kt](#intuneappprotectionkt)
- [AuthService.kt](#authservicekt)

## 概要

App Proxyにアクセスするための認証機能を実装します。

認証機能を構成するソースコードは以下の通りです。

- auth
  - Account.kt
    - アカウント情報のクラス
  - AuthInfo.kt
    - 認証情報のクラス
  - AuthResult.kt
    - 認証結果のクラス
  - CheckPermissionResult.kt
    - アクセス権限確認結果のクラス
  - internal
    - MsAuthenticator.kt
      - MSアカウント認証機能のクラス
    - AuthCacheManager.kt
      - 認証情報キャッシュ管理機能のクラス
    - IntuneAppProtection.kt
      - Intuneアプリ保護ポリシー適用機能のクラス
  - AuthService.kt
    - 統合認証サービスのクラス

これから各ソースコードの実装ポイントを説明します。詳細はソースコードをご覧ください。

## Account.kt

アカウント情報のクラスです。

MSALのIAccountを直接使わずに独自のAccountクラスに変換することで、MSALに依存する箇所を限定しています。

## AuthInfo.kt

認証情報のクラスです。

MSALのIAuthenticationResultを直接使わずに独自のAuthInfoクラスに変換することで、MSALに依存する箇所を限定しています。

## AuthResult.kt

認証結果のクラスです。

成功、失敗という種別に分け、失敗はさらに複数の種別に分けています。

## CheckPermissionResult.kt

アクセス権限確認結果のクラスです。

成功、失敗という種別に分け、失敗はさらに複数の種別に分けています。

## MsAuthenticator.kt

MSアカウント認証機能のクラスです。

MSALの関数はコールバック形式で使いにくいため、suspend形式の関数に変換しています。

**参考資料**
- [MSAL for Android 公式リポジトリ](https://github.com/AzureAD/microsoft-authentication-library-for-android)

## AuthCacheManager.kt

認証情報キャッシュ管理機能のクラスです。

本アプリでは同じscopeのアクセストークンを頻繁に取得する必要があります。そのため毎回MSALを使うのではなく、キャッシュ機能を作って取得済みの認証情報（アクセストークンが含まれる）を使い回すことで、パフォーマンスを向上させます。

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

## IntuneAppProtection.kt

Intuneアプリ保護ポリシー適用機能のクラスです。

App Proxyへアクセスするには、Intune App SDKを使って、Intuneアプリ保護ポリシーをAndroidアプリに適用させる必要あります。

`registerMam`関数でポリシー適用を開始します。適用完了までにタイムラグがあるため、`isEnrolled`関数を使って適用完了したか確認します。（適用完了が確認できたのち、App Proxyへのアクセスを別途行います。）

**参考資料**

- [Microsoft Learn - Intune App SDK for Android (Phase 4)](https://learn.microsoft.com/ja-jp/intune/intune-service/developer/app-sdk-android-phase4)

## AuthService.kt

`auth/internal`にある各クラスの機能を統合した認証サービスです。
他のコンポーネントが認証機能を使用する際は、この統合認証サービスを参照します。

**checkPermission関数について**

Intuneアプリ保護ポリシーの適用が完了するまで、whileループを使って繰り返し確認します。

完了しない場合にアプリが動かない状態になるのを避けるため、タイムアウトを作っています。

**アクセストークン取得関数について**

以下の2種類を作成しています。

- acquireToken
  - suspend形式
- acquireTokenBlocking
  - blocking形式

できるだけsuspend形式の関数を使い、やむを得ずsuspend形式が使えない箇所に限りblocking形式の関数を使います。
