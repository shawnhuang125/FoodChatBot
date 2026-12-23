package com.example.ksuapp.Database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "favorite_folders")
data class FavoriteFolder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val iconName: String = "Folder",
    val colorHex: String = "#66BB6A"
)

@Entity(
    tableName = "favorite_stores",
    foreignKeys = [
        ForeignKey(
            entity = FavoriteFolder::class,
            parentColumns = ["id"],
            childColumns = ["folderId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["folderId"])]
)
data class FavoriteStore(
    @PrimaryKey val pid: String,
    val name: String,
    val folderId: Int
)

@Entity(tableName = "foodtag")
data class FoodTag(
    @PrimaryKey val tagName: String,
    val score: Int,
    val lastUpdated: Long
)
