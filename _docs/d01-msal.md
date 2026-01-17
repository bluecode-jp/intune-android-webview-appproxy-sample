<!-- omit in toc -->
# MSALインストール

- [依存関係を追加](#依存関係を追加)
- [署名ハッシュの取得](#署名ハッシュの取得)
- [ローカル設定値の管理](#ローカル設定値の管理)
  - [Azure管理者と連携する情報](#azure管理者と連携する情報)
  - [local.properties の設定](#localproperties-の設定)
  - [設定値の読み込み](#設定値の読み込み)
- [アプリケーション設定](#アプリケーション設定)
- [MSAL設定ファイルの生成](#msal設定ファイルの生成)
  - [設定テンプレートファイルの作成](#設定テンプレートファイルの作成)
  - [ビルド時設定ファイル生成の実装](#ビルド時設定ファイル生成の実装)
  - [.gitignore の設定](#gitignore-の設定)
- [AndroidManifest.xml の設定](#androidmanifestxml-の設定)
  - [パーミッションの追加](#パーミッションの追加)
  - [BrowserTabActivity の追加](#browsertabactivity-の追加)
  - [ローカル設定値反映の実装](#ローカル設定値反映の実装)
- [参考資料](#参考資料)

## 依存関係を追加

`app/build.gradle.kts` に MSAL の依存関係を追加します。

```kotlin:app/build.gradle.kts
dependencies {
    implementation("com.microsoft.identity.client:msal:x.x.x") // 最新バージョンを確認してください
}
```

`settings.gradle.kts` に Microsoft のリポジトリを追加します。

```kotlin:settings.gradle.kts
dependencyResolutionManagement {
    repositories {
        // ...
        maven("https://pkgs.dev.azure.com/MicrosoftDeviceSDK/DuoSDK-Public/_packaging/Duo-SDK-Feed/maven/v1")
    }
}
```

## 署名ハッシュの取得

MSALの設定では、APK署名に使用するキーストアの署名ハッシュが必要です。デバッグビルドとリリースビルドで異なるキーストアを使用する場合は、それぞれの署名ハッシュを取得してください。

以下のコマンドでキーストアから署名ハッシュを取得します。

```bash
keytool -exportcert -alias [署名エイリアス] -keystore [キーストアファイルのパス] | openssl sha1 -binary | openssl base64
```

**例（デバッグキーストアの場合）:**
```bash
keytool -exportcert -alias androiddebugkey -keystore ~/.android/debug.keystore -storepass android -keypass android | openssl sha1 -binary | openssl base64
```

上記で取得した署名ハッシュをURLエンコードします。

```bash
# Node.jsを使用した例（他の方法もあります）
# 署名ハッシュが「WWKsWNmxHAoZi6dIqRlv0EEY+8s=」の場合
node -p 'encodeURIComponent("WWKsWNmxHAoZi6dIqRlv0EEY+8s=")'
```

**出力例:** `WWKsWNmxHAoZi6dIqRlv0EEY%2B8s%3D`

## ローカル設定値の管理

機密情報（Entra ID アプリケーションの テナントID、クライアントIDなど）はGitリポジトリに含めないよう、ローカル設定として管理します。

アプリケーション情報（アプリケーションIDなど）もローカル設定として管理すると、検証用にアプリケーションIDを変えたアプリを作成しやすくなります。

### Azure管理者と連携する情報

以下の情報をAzure管理者に提供します。

- アプリケーションID
- 署名ハッシュ

以下の情報をAzure管理者から取得します。

- Entra ID アプリケーション
  - テナントID
  - クライアントID

### local.properties の設定

プロジェクトルートの `local.properties` ファイルに以下の設定を追加します。

```properties:local.properties
# アプリケーション設定
application.id=[アプリケーションID]
version.code=[バージョンコード]
version.name=[バージョン名]

# MSAL設定（Git管理対象外）
msal.tenant.id=[EntraIDアプリケーションのテナントID]
msal.client.id=[EntraIDアプリケーションのクライアントID]
msal.redirect.uri=msauth://[アプリケーションID]/[署名ハッシュ（URLエンコード形式）]
msal.redirect.path=/[署名ハッシュ]
```

**設定例:**
```properties:local.properties
application.id=com.eizaburo.intuneappproxywebviewsample202601
version.code=1
version.name=0.0.1

msal.tenant.id=12345678-1234-1234-1234-123456789012
msal.client.id=87654321-4321-4321-4321-210987654321
msal.redirect.uri=msauth://com.example.myapp/WWKsWNmxHAoZi6dIqRlv0EEY%2B8s%3D
msal.redirect.path=/WWKsWNmxHAoZi6dIqRlv0EEY+8s=
```

### 設定値の読み込み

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

// MSAL
val configMsalTenantId = resolveConfigValue("msal.tenant.id")
val configMsalClientId = resolveConfigValue("msal.client.id")
val configMsalRedirectUri = resolveConfigValue("msal.redirect.uri")
val configMsalRedirectPath = resolveConfigValue("msal.redirect.path")
```

## アプリケーション設定

`app/build.gradle.kts` の `android.defaultConfig` ブロックを改変して、ローカル設定値をセットします。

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

## MSAL設定ファイルの生成

ビルド時にテンプレートファイル`msal_config_template.json`からローカル設定値を使って`msal_config.json`を生成します。

### 設定テンプレートファイルの作成

`app/src/main/res/raw/msal_config_template.json` を作成します。

```json:app/src/main/res/raw/msal_config_template.json
{
  "client_id" : "{{CLIENT_ID}}",
  "authorization_user_agent" : "DEFAULT",
  "redirect_uri" : "{{REDIRECT_URI}}",
  "authorities" : [
    {
      "type": "AAD",
      "audience": {
        "type": "AzureADMyOrg",
        "tenant_id": "{{TENANT_ID}}"
      }
    }
  ],
  "account_mode": "SINGLE",
  "broker_redirect_uri_registered": true
}
```

### ビルド時設定ファイル生成の実装

`app/build.gradle.kts` の `android` ブロック内に以下を追加します。

```kotlin:app/build.gradle.kts
android {
    // ...

    project.afterEvaluate {
        /**
         * ビルド時にmsal_config.jsonを生成
         */
        val generateMsalConfig by tasks.registering {
            doLast {
                val templateFile = File("$projectDir/src/main/res/raw/msal_config_template.json")
                val outputFile = File("$projectDir/src/main/res/raw/msal_config.json")

                if (templateFile.exists()) {
                    val content = templateFile.readText()
                        .replace("{{TENANT_ID}}", configMsalTenantId)
                        .replace("{{CLIENT_ID}}", configMsalClientId)
                        .replace("{{REDIRECT_URI}}", configMsalRedirectUri)

                    outputFile.writeText(content)
                    println("✅ Generated msal_config.json from template")
                } else {
                    throw GradleException("❌ Template file missing: msal_config_template.json")
                }
            }
        }

        tasks.matching { it.name.startsWith("preBuild") }.configureEach {
            dependsOn(generateMsalConfig)
        }
    }

    // ...
}
```

### .gitignore の設定

`app/.gitignore` を編集して、生成される設定ファイル `msal_config.json` をGit管理対象外にします。

```gitignore:app/.gitignore
src/main/res/raw/msal_config.json
```

## AndroidManifest.xml の設定

### パーミッションの追加

`app/src/main/AndroidManifest.xml` にネットワークアクセス用のパーミッションを追加します。

```xml:app/src/main/AndroidManifest.xml
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

### BrowserTabActivity の追加

`application` タグ内にMSAL用のActivityを追加します。

```xml:app/src/main/AndroidManifest.xml
<activity
    android:name="com.microsoft.identity.client.BrowserTabActivity"
    android:exported="true">
    <intent-filter>
        <action android:name="android.intent.action.VIEW" />
        <category android:name="android.intent.category.DEFAULT" />
        <category android:name="android.intent.category.BROWSABLE" />
        <data
            android:scheme="msauth"
            android:host="${msAuthHost}"
            android:path="${msAuthPath}" />
    </intent-filter>
</activity>
```

### ローカル設定値反映の実装

`app/build.gradle.kts` の `android.defaultConfig` ブロック内に以下を追加します。

```kotlin:app/build.gradle.kts
android {
    defaultConfig {
        // ...

        /**
         * AndroidManifest.xmlに設定値をセット
         */
        manifestPlaceholders["msAuthHost"] = configApplicationId
        manifestPlaceholders["msAuthPath"] = configMsalRedirectPath
    }

    // ...
}
```

## 参考資料

- [MSAL for Android 公式リポジトリ](https://github.com/AzureAD/microsoft-authentication-library-for-android)
