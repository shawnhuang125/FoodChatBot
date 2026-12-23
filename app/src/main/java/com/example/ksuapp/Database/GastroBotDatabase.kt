package com.example.ksuapp.Database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [FavoriteFolder::class, FavoriteStore::class, FoodTag::class], version = 4, exportSchema = false)
abstract class GastroBotDatabase : RoomDatabase() {
    
    abstract fun favoriteDao(): FavoriteDao
    abstract fun foodTagDao(): FoodTagDao

    companion object {
        @Volatile
        private var INSTANCE: GastroBotDatabase? = null

        fun getDatabase(context: Context): GastroBotDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    GastroBotDatabase::class.java,
                    "gastrobot_database"
                )
                .fallbackToDestructiveMigration() // 簡易版本升級策略
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
