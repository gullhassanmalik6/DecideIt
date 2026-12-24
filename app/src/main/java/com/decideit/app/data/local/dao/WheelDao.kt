package com.decideit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.decideit.app.data.local.entity.WheelEntity
import com.decideit.app.data.local.entity.WheelOptionEntity
import com.decideit.app.data.local.entity.WheelWithOptions
import kotlinx.coroutines.flow.Flow

@Dao
interface WheelDao {
    @Transaction
    @Query("SELECT * FROM wheels ORDER BY lastUsedAt DESC")
    fun observeWheels(): Flow<List<WheelWithOptions>>

    @Transaction
    @Query("SELECT * FROM wheels WHERE id = :id")
    suspend fun getWheel(id: Long): WheelWithOptions?

    @Insert
    suspend fun insertWheel(wheel: WheelEntity): Long

    @Update
    suspend fun updateWheel(wheel: WheelEntity)

    @Insert
    suspend fun insertOptions(options: List<WheelOptionEntity>)

    @Query("DELETE FROM wheel_options WHERE wheelId = :wheelId")
    suspend fun deleteOptions(wheelId: Long)

    @Query("DELETE FROM wheels WHERE id = :id")
    suspend fun deleteWheel(id: Long)

    @Query("UPDATE wheels SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun rename(id: Long, title: String, updatedAt: Long): Int

    @Query("UPDATE wheels SET lastUsedAt = :usedAt WHERE id = :id")
    suspend fun markUsed(id: Long, usedAt: Long)

    @Query("UPDATE wheels SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long): Int
}
