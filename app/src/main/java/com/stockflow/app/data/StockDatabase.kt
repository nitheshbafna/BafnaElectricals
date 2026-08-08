package com.stockflow.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Item::class, Movement::class], version = 1, exportSchema = false)
abstract class StockDatabase : RoomDatabase() {

    abstract fun itemDao(): ItemDao

    companion object {
        @Volatile
        private var instance: StockDatabase? = null

        fun get(context: Context): StockDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                StockDatabase::class.java,
                "stockflow.db"
            ).build().also { instance = it }
        }
    }
}
