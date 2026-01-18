package com.eizaburo.intuneappproxywebviewsample202601.log

import com.microsoft.identity.client.IAuthenticationResult
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * 文字列をログ出力用に短縮
 */
fun String.truncateForLog() = "${this.take(10)}...${this.takeLast(10)}"

/**
 * MS認証情報をログ出力文字列に変換
 */
fun IAuthenticationResult.toLogString() = arrayOf(
    "- scope = ${this.scope.joinToString(" ")}",
    "- scheme = ${this.authenticationScheme}",
    "- accessToken = ${this.accessToken.truncateForLog()}",
    "- expiresOn = ${SimpleDateFormat("yyyy/MM/dd HH:mm:ss", Locale.getDefault()).format(this.expiresOn)}",
).joinToString(System.lineSeparator())
