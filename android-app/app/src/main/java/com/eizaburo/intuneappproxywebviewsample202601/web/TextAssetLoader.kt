package com.eizaburo.intuneappproxywebviewsample202601.web

import android.content.Context

/**
 * assets配下のテキストファイルを読み込む機能
 */
object TextAssetLoader {
    /**
     * 読み込んだアセットの内容を保持するキャッシュ
     * - key:パス
     * - value:内容
     */
    private val cache = mutableMapOf<String, String>()

    /**
     * 指定されたアセットファイルの内容を取得する
     * - 取得した内容はキャッシュする
     */
    fun loadContent(context: Context, assetPath: String): String? {
        if (cache.containsKey(assetPath)) {
            return cache[assetPath]
        }

        val content = readAssetContent(context, assetPath)

        if (content != null) {
            cache[assetPath] = content
        }

        return content
    }

    /**
     * 指定されたアセットファイルの内容を読み込む
     */
    private fun readAssetContent(context: Context, assetPath: String): String? {
        return try {
            context.assets.open(assetPath).bufferedReader().use { reader ->
                val content = reader.readText()
                content
            }
        } catch (exception: Exception) {
            null
        }
    }
}