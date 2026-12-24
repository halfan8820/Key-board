package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CustomKeyEntity::class], version = 1, exportSchema = false)
abstract class KeyDeckDatabase : RoomDatabase() {
    abstract fun customKeyDao(): CustomKeyDao

    companion object {
        @Volatile
        private var instance: KeyDeckDatabase? = null

        fun getInstance(context: Context): KeyDeckDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KeyDeckDatabase::class.java,
                    "keydeck.db"
                ).build().also { instance = it }
            }
        }
    }
}
