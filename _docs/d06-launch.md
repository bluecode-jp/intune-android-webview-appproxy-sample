<!-- omit in toc -->
# 起動時の処理を実装

- [概要](#概要)
- [アプリ起動（handleCreate）](#アプリ起動handlecreate)
- [サービス初期化（initDefaultServices/initProxyServices）](#サービス初期化initdefaultservicesinitproxyservices)
- [Webサイトを読み込む（loadWebSite）](#webサイトを読み込むloadwebsite)
- [再試行クリック（handleRetry）](#再試行クリックhandleretry)
- [別アカウント利用クリック（handleSwitchAccount）](#別アカウント利用クリックhandleswitchaccount)

## 概要

アプリ起動からWebViewでWebサイトを開くまでの処理を実装します。

本サンプルアプリでは、MainActivityの中で以下の画面を作成し、処理の中で画面を切り替えます。

- 読込中画面
- 再試行画面
- Web画面

これから主な実装ポイントを説明します。詳細はMainActivityのソースコードをご覧ください。

## アプリ起動（handleCreate）

以下の処理を行います。

- AppProxy対応のON/OFFを設定
- 画面項目を初期化
- サービスを初期化
- WebView設定
- Webサイトを読み込む

※本サンプルアプリでは、KYOCERA端末の場合のみApp Proxy対応をONにしています。

サービス初期化について、AppProxy対応のON/OFFに応じて、初期化するサービスを切り替えます。

## サービス初期化（initDefaultServices/initProxyServices）

authServiceとwebViewProfile、およびそれらが依存するサービスを初期化します。

## Webサイトを読み込む（loadWebSite）

「読込中画面」を表示します。

Webサイトを開く前の準備処理を実行します。

- AppProxy対応がOFFの場合、準備処理では何も行いません。
- AppProxy対応がONの場合、準備処理でサインインを行います。

準備処理が成功した場合は、Webサイトを開き、「Web画面」を表示します。

準備処理がエラーになった場合は、エラーの種別に応じたエラーダイアログを表示し、「再試行画面」を表示します。

## 再試行クリック（handleRetry）

「再試行画面」にて「再試行」ボタンをクリックした時は、Webサイトを読み込む処理を実行します。

## 別アカウント利用クリック（handleSwitchAccount）

「再試行画面」にて「別アカウント利用」ボタンをクリックした時は、確認ダイアログを表示し、OKの場合は以下の処理を行います。

- サインアウト
- Webサイトを読み込む

ただしAppProxy対応がONのの場合、通常はIntuneセキュリティ保護機能により、サインアウトした時点でアプリが強制終了します。
