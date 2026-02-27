package com.eizaburo.intuneappproxywebviewsample202601.auth

import com.microsoft.identity.client.IAccount

/**
 * アカウント情報（アプリ用）
 * - MSアカウント情報をアプリ用の形式に変換したもの
 */
data class Account(
    val id: String,
    val username: String,
    val name: String,
    val tenantId: String,
    val authority: String
)

/**
 * MSアカウント情報をアプリ用の形式に変換
 */
fun IAccount.toAccount(): Account = Account(
    id,
    username,
    claims?.get("name") as? String ?: username,
    tenantId,
    authority
)


