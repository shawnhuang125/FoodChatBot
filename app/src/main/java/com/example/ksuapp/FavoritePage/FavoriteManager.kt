package com.example.ksuapp.FavoritePage

import android.content.Context
import com.example.ksuapp.AppLog
import com.example.ksuapp.Database.*

object FavoriteManager {

    private fun getDao(context: Context) = GastroBotDatabase.getDatabase(context).favoriteDao()

    suspend fun addFavorite(context: Context, pid: String, name: String) {
        val dao = getDao(context)
        val allFolders = dao.getFolderByName("未分類")
        val targetFolderId = allFolders?.id ?: dao.insertFolder(FavoriteFolder(name = "未分類")).toInt()
        
        dao.insertStore(FavoriteStore(pid = pid, name = name, folderId = targetFolderId))
        AppLog.i("資料庫：新增收藏店家 ($name)", "FavoritePage")
    }

    suspend fun removeFavorite(context: Context, pid: String) {
        getDao(context).deleteStoreByPid(pid)
        AppLog.i("資料庫：刪除收藏店家 ($pid)", "FavoritePage")
    }

    suspend fun createFolder(context: Context, name: String, iconName: String, colorHex: String) {
        getDao(context).insertFolder(FavoriteFolder(name = name, iconName = iconName, colorHex = colorHex))
        AppLog.i("資料庫：建立資料夾 ($name)", "FavoritePage")
    }
}
