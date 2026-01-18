package com.eizaburo.intuneappproxywebviewsample202601.auth

import com.microsoft.identity.client.IAuthenticationResult
import java.util.Date

/**
 * 認証情報（アプリ用）
 * - MS認証情報をアプリ用の形式に変換したもの
 */
data class AuthInfo(
    val account: Account,
    val accessToken: String,
    val expiresOn: Date
)

/**
 * MS認証情報をアプリ用の形式に変換
 */
fun IAuthenticationResult.toAuthInfo(): AuthInfo = AuthInfo(
    account.toAccount(),
    accessToken,
    expiresOn
)