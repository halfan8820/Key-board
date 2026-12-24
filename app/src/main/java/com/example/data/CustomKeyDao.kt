package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomKeyDao {

    @Query("SELECT * FROM custom_keys ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<CustomKeyEntity>>

    @Query("SELECT COUNT(*) FROM custom_keys")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM custom_keys")
    suspend fun maxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(key: CustomKeyEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(keys: List<CustomKeyEntity>)

    @Update
    suspend fun update(key: CustomKeyEntity)

    @Update
    suspend fun updateAll(keys: List<CustomKeyEntity>)

    @Delete
    suspend fun delete(key: CustomKeyEntity)

    @Query("UPDATE custom_keys SET pressCount = pressCount + 1 WHERE id = :id")
    suspend fun incrementPressCount(id: Long)
}
