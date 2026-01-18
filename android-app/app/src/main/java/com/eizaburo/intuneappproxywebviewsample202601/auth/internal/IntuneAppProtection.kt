package com.eizaburo.intuneappproxywebviewsample202601.auth.internal

import com.eizaburo.intuneappproxywebviewsample202601.auth.Account
import com.eizaburo.intuneappproxywebviewsample202601.auth.AuthResult
import com.eizaburo.intuneappproxywebviewsample202601.log.AppLogger
import com.microsoft.intune.mam.client.app.MAMComponents
import com.microsoft.intune.mam.policy.MAMEnrollmentManager
import com.microsoft.intune.mam.policy.MAMServiceAuthenticationCallback

/**
 * Intuneアプリ保護ポリシー適用機能
 */
class IntuneAppProtection private constructor(
    private val mamEnrollmentManager: MAMEnrollmentManager,
    private val logger: AppLogger
) {
    companion object {
        /**
         * 生成
         */
        fun create(
            authCacheManager: AuthCacheManager,
            logger: AppLogger
        ): IntuneAppProtection {
            val mamEnrollmentManager = createMamEnrollmentManager(authCacheManager, logger)
            return IntuneAppProtection(mamEnrollmentManager, logger)
        }

        /**
         * MAMEnrollmentManagerを生成
         */
        private fun createMamEnrollmentManager(
            authCacheManager: AuthCacheManager,
            logger: AppLogger
        ): MAMEnrollmentManager {
            val manager = MAMComponents.get(MAMEnrollmentManager::class.java)
            if (manager == null) {
                logger.error("createMamEnrollmentManager: MAMEnrollmentManager is null")
                throw Exception("MAMEnrollmentManager is null")
            }

            manager.registerAuthenticationCallback(object : MAMServiceAuthenticationCallback {
                override fun acquireToken(upn: String, aadId: String, resourceId: String): String? {
                    logger.info("MAM.acquireToken: upn = $upn, aadId = $aadId, resourceId = $resourceId")
                    val authResult = authCacheManager.acquireAuthBlocking("$resourceId/.default")
                    return if (authResult is AuthResult.Success) {
                        authResult.info.accessToken
                    } else {
                        null
                    }
                }
            })

            logger.info("createMamEnrollManager: created")
            return manager
        }
    }

    /**
     * MAM登録を要求
     * - 登録完了にはタイムラグあり
     */
    fun registerMam(account: Account) {
        mamEnrollmentManager.registerAccountForMAM(
            account.username,
            account.id,
            account.tenantId,
            account.authority
        )
    }

    /**
     * MAM登録解除
     */
    fun unregisterMam(account: Account) {
        mamEnrollmentManager.unregisterAccountForMAM(
            account.username,
            account.id
        )
    }

    /**
     * MAM登録が完了しているか取得
     */
    fun isEnrolled(account: Account): Boolean {
        val status = mamEnrollmentManager.getRegisteredAccountStatus(
            account.username,
            account.id
        )
        logger.info("isEnrolled: status = ${status?.name}")

        return status == MAMEnrollmentManager.Result.ENROLLMENT_SUCCEEDED
    }
}