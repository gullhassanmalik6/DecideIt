package com.decideit.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.decideit.app.data.local.entity.SpinResultEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpinHistoryDao {
    @Query("DELETE FROM spin_results WHERE id = :id")
    suspend fun deleteRecord(id: Long)

    @Query("""
        SELECT * FROM spin_results
        WHERE spunAt >= :from AND spunAt < :until AND (:query = '' OR instr(lower(wheelTitleSnapshot), lower(:query)) > 0
            OR instr(lower(selectedOptionText), lower(:query)) > 0)
        ORDER BY spunAt DESC, id DESC LIMIT :limit
    """)
    fun observeHistory(query: String = "", limit: Int = Int.MAX_VALUE, from: Long = Long.MIN_VALUE, until: Long = Long.MAX_VALUE): Flow<List<SpinResultEntity>>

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
