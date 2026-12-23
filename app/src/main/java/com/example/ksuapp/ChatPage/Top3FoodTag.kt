package com.example.ksuapp.ChatPage

import android.content.Context
import com.example.ksuapp.AppLog
import com.example.ksuapp.Database.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Top 3 美食推薦標籤引擎
 * 負責 14 天歷史點擊紀錄之過期清理、偏好權重統計與 Top 3 推薦標籤生成
 */
object Top3FoodTag {
    private const val MODULE = "Top3FoodTag"

    /**
     * 載入 14 天內最常點擊與搜尋的標籤，計算出 Top 3 推薦標籤
     */
    suspend fun getRecommendedTags(context: Context): List<String> = withContext(Dispatchers.IO) {
        try {
            val db = GastroBotDatabase.getDatabase(context)
            val dao = db.foodTagDao()

            // 1. 清理 14 天前的舊資料
            val fourteenDaysAgo = System.currentTimeMillis() - (14L * 24 * 60 * 60 * 1000)
            dao.deleteOldInterests(fourteenDaysAgo)

            // 2. 取得前 10 名
            val topList = dao.getTopInterests(fourteenDaysAgo)
            AppLog.i("資料庫興趣標籤：共 ${topList.size} 筆", MODULE)

            val defaultTags = listOf("火鍋", "飲料", "麵類")
            val userTags = if (topList.size >= 3) {
                topList.shuffled().take(3).map { it.tagName }
            } else {
                topList.map { it.tagName }
            }

            // 🚀 優先使用使用者的歷史偏好標籤，若少於 3 個則自動用預設標籤補齊 (去重後取前 3 個)
            val result = (userTags + defaultTags).distinct().take(3)
            AppLog.i("Top3 推薦標籤：$result", MODULE)
            result
        } catch (e: Exception) {
            AppLog.e("計算 Top 3 推薦標籤失敗", e, MODULE)
            listOf("火鍋", "飲料", "麵類")
        }
    }

    /**
     * 紀錄興趣標籤 (直接使用後端處理好的乾淨標籤)
     */
    suspend fun recordInterests(context: Context, tags: List<String>) = withContext(Dispatchers.IO) {
        try {
            val db = GastroBotDatabase.getDatabase(context)
            val dao = db.foodTagDao()
            val now = System.currentTimeMillis()

            tags.forEach { tag ->
                val cleanTag = tag.trim()
                if (cleanTag.isNotEmpty()) {
                    val existing = dao.getInterest(cleanTag)
                    if (existing != null) {
                        dao.upsertInterest(existing.copy(score = existing.score + 1, lastUpdated = now))
                    } else {
                        dao.upsertInterest(FoodTag(tagName = cleanTag, score = 1, lastUpdated = now))
                    }
                }
            }
        } catch (e: Exception) {
            AppLog.e("紀錄興趣標籤失敗", e, MODULE)
        }
    }
}
