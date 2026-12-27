package com.decideit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.decideit.app.data.local.entity.SpinResultEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpinHistoryDao {
    @Query("SELECT * FROM spin_results ORDER BY spunAt DESC")
    fun observeHistory(): Flow<List<SpinResultEntity>>

    @Insert
    suspend fun insert(result: SpinResultEntity): Long

    @Query("DELETE FROM spin_results")
    suspend fun clear()

    @Query(
        """
        UPDATE spin_results SET wheelId = :wheelId
        WHERE id = :recordId AND wheelId IS NULL
        """,
    )
    suspend fun attachWheel(wheelId: Long, recordId: Long)
}
