<!-- omit in toc -->
# 起動時の処理を実装

- [概要](#概要)
- [アプリ起動（handleCreate）](#アプリ起動handlecreate)
- [サービス初期化（initServices）](#サービス初期化initservices)
- [App Proxy認証ののちWebサイトを開く（loadWebAfterAuth）](#app-proxy認証ののちwebサイトを開くloadwebafterauth)
- [再試行クリック（handleRetry）](#再試行クリックhandleretry)
- [別アカウント利用クリック（handleSwitchAccount）](#別アカウント利用クリックhandleswitchaccount)

## 概要

アプリ起動からWebViewでApp ProxyのWebサイトを開くまでの処理を実装します。

本サンプルアプリでは、MainActivityの中で以下の画面を作成し、処理の中で画面を切り替えます。

- 読込中画面
- 再試行画面
- Web画面

これから主な実装ポイントを説明します。詳細はMainActivityのソースコードをご覧ください。

## アプリ起動（handleCreate）

App Proxy対応のON/OFFを設定します。画面項目とサービスを初期化したのち、AppProxy対応がONの場合は認証処理を行ったのちWebサイトを開き、OFFの場合は認証処理無しでWebサイトを開きます。

- 常にApp Proxy対応を使用するアプリの場合は、ON/OFF設定および条件分岐は不要です。
- 本サンプルアプリでは、`shouldUseProxy`関数の中で、KYOCERA端末の場合のみApp Proxy対応をONにしています。

## サービス初期化（initServices）

AuthServiceおよびWebViewProfileを初期化したのち、WebViewProfileを使ってWebViewに対する設定処理を実行します。

App Proxy対応のON/OFFに応じて、初期化するWebViewProfileを切り替えます。

## App Proxy認証ののちWebサイトを開く（loadWebAfterAuth）

「読込中画面」を表示します。

サインインを実行します。エラーの場合は「再試行画面」を表示して終了します。

アクセス権限確認を実行します。エラーの場合は「再試行画面」を表示して終了します。OKの場合は「Web画面」を表示してWebサイトを開きます。

## 再試行クリック（handleRetry）

「再試行画面」にて、「再試行」ボタンをクリックした時の処理です。

App Proxy認証ののちWebサイトを開く処理（loadWebAfterAuth）を実行します。

## 別アカウント利用クリック（handleSwitchAccount）

「再試行画面」にて、「別アカウント利用」ボタンをクリックした時の処理です。

確認ダイアログでOKを押下した場合、以下の処理を行います。

- サインアウト
- App Proxy認証ののちWebサイトを開く処理（loadWebAfterAuth）

ただし通常は、Intuneセキュリティ保護機能により、サインアウトした時点でアプリが強制終了します。
