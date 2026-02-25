<!-- omit in toc -->
# ローカル設定値を読み込む機能を実装

- [概要](#概要)
- [ローカル設定値をセット](#ローカル設定値をセット)
- [設定値を読み込む](#設定値を読み込む)
  - [resolveConfigValue関数について](#resolveconfigvalue関数について)
- [読み込んだ設定値を利用](#読み込んだ設定値を利用)
  - [アプリケーション設定](#アプリケーション設定)
  - [コーディング](#コーディング)

## 概要

機密情報などをGit管理対象外とし、ローカル開発時に設定するための機能を実装します。

関係するファイルは以下のとおりです。

- `local.properties`
  - ローカル設定値をセット
  - Git管理対象外
- `app/build.gradle.kts`
  - 環境変数もしくは`local.properties`ファイルから設定値を取得
- `AppConfig.kt`（ソースコード）
  - コーディングで使う設定値をまとめて定義

## ローカル設定値をセット

プロジェクトルートの `local.properties` ファイルに以下の設定を追加します。

```properties:local.properties
# App
application.id=[アプリケーションID]
version.code=[バージョンコード]
version.name=[バージョン名]

# Web
web.url=[WebサイトのURL]

# App Proxy
proxy.origin=[App Proxyのオリジン]
proxy.scope=[App Proxy user_impersonationのスコープ]
```

**設定例:**
```properties:local.properties
application.id=com.eizaburo.intuneappproxywebviewsample202601
version.code=1
version.name=0.0.1

web.url=https://sample.eizaburo.com

proxy.origin=https://sample.eizaburo.com
proxy.scope=https://sample.eizaburo.com/user_impersonation
```

## 設定値を読み込む

`app/build.gradle.kts` に以下のコードを追加します。

```kotlin:app/build.gradle.kts
/**
 * local.propertiesファイルを読み込む
 */
val localProperties = Properties()
val localPropertiesFile = rootProject.file("local.properties")
if (localPropertiesFile.exists()) {
    localProperties.load(FileInputStream(localPropertiesFile))
}

/**
 * 設定値を取得（優先順位は下記）
 * - 環境変数
 * - local.propertiesファイル
 * - Gradleプロジェクトプロパティ
 * - defaultValue
 */
fun resolveConfigValue(key: String, defaultValue: String = ""): String {
    System.getenv(key.uppercase().replace(".", "_"))?.let { return it }
    localProperties.getProperty(key)?.let { return it }
    project.findProperty(key)?.toString()?.let { return it }
    return defaultValue
}

/**
 * 設定値
 */
// App
val configApplicationId = resolveConfigValue("application.id", "com.eizaburo.intuneappproxywebviewsample202601")
val configVersionCode = resolveConfigValue("version.code", "1").toInt()
val configVersionName = resolveConfigValue("version.name", "0.0.1")

// Web
val configWebUrl = resolveConfigValue("web.url")

// App Proxy
val configProxyOrigin = resolveConfigValue("proxy.origin")
val configProxyScope = resolveConfigValue("proxy.scope")
```

### resolveConfigValue関数について

`local.properties`ファイルだけでなく、環境変数からも設定値を取得できる仕様になっています。
そのためCI/CDなどては、`local.properties`ファイルを作らなくても、環境変数を使って設定値をセットできます。

ただし設定値のキーが以下のとおり異なります。

- `local.properties`ファイル
  - 英小文字 + ピリオド
  - 例：`application.id`
- 環境変数
  - 英大文字 + アンダーバー
  - 例：`APPLICATION_ID`

## 読み込んだ設定値を利用

### アプリケーション設定

`app/build.gradle.kts` の `android.defaultConfig` ブロックを改変して、アプリケーション設定値をセットします。

```kotlin:app/build.gradle.kts
android {
    // ...

    defaultConfig {
        applicationId = configApplicationId
        // ...
        versionCode = configVersionCode
        versionName = configVersionName

        // ...
    }

    // ...
}
```

### コーディング

コーディングで使う設定値は、BuildCondigにセットします。

`app/build.gradle.kts` を編集します。

- BuildConfigに設定値をセット
- BuildConfig機能を有効化


```kotlin:app/build.gradle.kts
android {
    // ...

    defaultConfig {
        // ...

        /**
         * 定数をセット
         */
        buildConfigField("String", "WEB_URL", "\"${configWebUrl}\"")
        buildConfigField("String", "PROXY_ORIGIN", "\"${configProxyOrigin}\"")
        buildConfigField("String", "PROXY_SCOPE", "\"${configProxyScope}\"")
    }

    buildFeatures {
        buildConfig = true
    }

    // ...
}
```

`AppConfig.kt`を作成し、BuildCondigにセットした設定値をまとめて定義します。

```kotlin:AppConfig.kt
object AppConfig {
    object AuthScope {
        val Graph = "User.Read"
        val Proxy = BuildConfig.PROXY_SCOPE
    }

    object Proxy {
        val Origin = BuildConfig.PROXY_ORIGIN
    }

    object Web {
        val Url = BuildConfig.WEB_URL
    }
}
```
