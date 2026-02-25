import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.microsoft.intune.mam")
}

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

// Web
val configWebUrl = resolveConfigValue("web.url")

// App Proxy
val configProxyOrigin = resolveConfigValue("proxy.origin")
val configProxyScope = resolveConfigValue("proxy.scope")

// Debug Key Store
val configDebugStoreFile = resolveConfigValue("debug.store.file")
val configDebugStorePassword = resolveConfigValue("debug.store.password")
val configDebugKeyAlias = resolveConfigValue("debug.key.alias")
val configDebugKeyPassword = resolveConfigValue("debug.key.password")

android {
    namespace = "com.eizaburo.intuneappproxywebviewsample202601"
    compileSdk = 35

    defaultConfig {
        applicationId = configApplicationId
        minSdk = 26
        targetSdk = 35
        versionCode = configVersionCode
        versionName = configVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        /**
         * AndroidManifest.xmlに設定値をセット
         */
        manifestPlaceholders["msAuthHost"] = configApplicationId
        manifestPlaceholders["msAuthPath"] = configMsalRedirectPath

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

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }

    /**
     * デバッグビルド時のAPK署名に使うキーストア情報
     */
    signingConfigs {
        getByName("debug") {
            storeFile = file(configDebugStoreFile)
            storePassword = configDebugStorePassword
            keyAlias = configDebugKeyAlias
            keyPassword = configDebugKeyPassword
        }
    }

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
}

dependencies {
    implementation("com.microsoft.identity.client:msal:8.2.0")
    implementation(files("libs/Microsoft.Intune.MAM.SDK.aar"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}