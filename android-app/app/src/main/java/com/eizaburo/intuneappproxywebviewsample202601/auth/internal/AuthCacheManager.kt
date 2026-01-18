package com.eizaburo.intuneappproxywebviewsample202601.auth.internal

import androidx.annotation.WorkerThread
import com.eizaburo.intuneappproxywebviewsample202601.auth.AuthInfo
import com.eizaburo.intuneappproxywebviewsample202601.auth.AuthResult
import com.eizaburo.intuneappproxywebviewsample202601.log.AppLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap

/**
 * 認証情報キャッシュ管理機能
 */
class AuthCacheManager private constructor(
    private val msAuthenticator: MsAuthenticator,
    private val logger: AppLogger
) {
    companion object {
        private const val EXPIRED_MINUTES = 2
        private const val SHOULD_REFRESH_MINUTES = 30

        /**
         * 生成
         */
        fun create(
            msAuthenticator: MsAuthenticator,
            logger: AppLogger
        ): AuthCacheManager {
            return AuthCacheManager(msAuthenticator, logger)
        }
    }

    /**
     * scopeごとにキャッシュを保持
     */
    private val cacheMap = ConcurrentHashMap<String, AuthInfo>()

    /**
     * scopeごとにロック機構を保持
     */
    private val mutexMap = ConcurrentHashMap<String, Mutex>()

    /**
     * 有効期限間近のキャッシュを更新するバックグラウンドスコープ
     */
    private val backgroundScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * 有効期限切れか判定
     */
    private fun isExpired(
        authInfo: AuthInfo,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        return (authInfo.expiresOn.time - EXPIRED_MINUTES * 60 * 1000) <= nowMillis
    }

    /**
     * 更新対象か判定
     */
    private fun shouldRefresh(
        authInfo: AuthInfo,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        return (authInfo.expiresOn.time - SHOULD_REFRESH_MINUTES * 60 * 1000) <= nowMillis
    }

    /**
     * 認証情報を新たに取得してキャッシュする
     * - Mutexを使って重複実行を回避
     */
    private suspend fun fetchAndCacheNewAuth(scope: String): AuthResult {
        val mutex = mutexMap.computeIfAbsent(scope) { Mutex() }

        return mutex.withLock {
            // 重複実行で取得済みのものがあれば返す
            val cache = cacheMap[scope]
            if (cache != null && !shouldRefresh(cache)) {
                return@withLock AuthResult.Success(cache)
            }

            // 新たに取得
            logger.info("fetchAndCacheNewAuth: call msAuthenticator")
            val result = msAuthenticator.acquireAuthSilent(scope)

            // キャッシュに保存
            if (result is AuthResult.Success) {
                cacheMap[scope] = result.info
            }

            result
        }
    }

    /**
     * キャッシュに有効な認証情報があれば取得する
     */
    private fun acquireAuthIfExists(scope: String): AuthResult? {
        val cache = cacheMap[scope]

        // 有効なキャッシュがあれば返す
        if (cache != null && !isExpired(cache)) {

            // 更新対象であればバックグラウンドでキャッシュを更新
            if (shouldRefresh(cache)) {
                backgroundScope.launch {
                    fetchAndCacheNewAuth(scope)
                }
            }

            return AuthResult.Success(cache)
        }

        return null
    }

    /**
     * 認証情報を取得（suspend）
     */
    suspend fun acquireAuth(scope: String): AuthResult {
        val result = acquireAuthIfExists(scope)
        if (result != null) {
            return  result
        }

        return fetchAndCacheNewAuth(scope)
    }

    /**
     * 認証情報を取得（Blockingあり）
     */
    @WorkerThread
    fun acquireAuthBlocking(scope: String): AuthResult {
        val result = acquireAuthIfExists(scope)
        if (result != null) {
            return  result
        }

        logger.info("acquireAuthBlocking: runBlocking")
        return runBlocking(Dispatchers.IO) {
            fetchAndCacheNewAuth(scope)
        }
    }

    /**
     * キャッシュデータをクリア
     */
    fun clear() {
        cacheMap.clear()
        mutexMap.clear()
    }
}