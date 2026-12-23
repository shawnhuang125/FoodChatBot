package com.example.ksuapp.Database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {

    // 取得所有資料夾及其內部的店家
    @Transaction
    @Query("SELECT * FROM favorite_folders")
    fun getAllFoldersWithStores(): Flow<List<FolderWithStores>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FavoriteFolder): Long

    @Delete
    suspend fun deleteFolder(folder: FavoriteFolder)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStore(store: FavoriteStore)

    @Delete
    suspend fun deleteStore(store: FavoriteStore)

    @Query("DELETE FROM favorite_stores WHERE pid = :pid")
    suspend fun deleteStoreByPid(pid: String)
    
    @Query("UPDATE favorite_stores SET folderId = :newFolderId WHERE pid = :pid")
    suspend fun moveStore(pid: String, newFolderId: Int)

    @Query("SELECT * FROM favorite_folders WHERE name = :name LIMIT 1")
    suspend fun getFolderByName(name: String): FavoriteFolder?

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_stores WHERE pid = :pid)")
    fun isStoreFavorited(pid: String): Flow<Boolean>
}

@Dao
interface FoodTagDao {
    @Query("SELECT * FROM foodtag WHERE tagName = :name LIMIT 1")
    suspend fun getInterest(name: String): FoodTag?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInterest(interest: FoodTag)

    @Query("SELECT * FROM foodtag WHERE lastUpdated >= :since ORDER BY score DESC LIMIT 10")
    suspend fun getTopInterests(since: Long): List<FoodTag>

    @Query("DELETE FROM foodtag WHERE lastUpdated < :before")
    suspend fun deleteOldInterests(before: Long)
}

// 輔助資料類別：用來承接關聯查詢結果
data class FolderWithStores(
    @Embedded val folder: FavoriteFolder,
    @Relation(
        parentColumn = "id",
        entityColumn = "folderId"
    )
    val stores: List<FavoriteStore>
)
