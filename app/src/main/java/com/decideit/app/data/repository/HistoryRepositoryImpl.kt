package com.decideit.app.data.repository

import android.util.Log
import com.decideit.app.data.local.dao.SpinHistoryDao
import com.decideit.app.data.local.entity.SpinResultEntity
import com.decideit.app.data.mapper.toDomain
import com.decideit.app.domain.model.SpinRecord
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.StorageException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class HistoryRepositoryImpl @Inject constructor(
    private val historyDao: SpinHistoryDao,
) : HistoryRepository {
    override fun observeHistory(): Flow<List<SpinRecord>> = historyDao.observeHistory().map { rows ->
        rows.map { it.toDomain() }
    }

    override suspend fun record(wheelId: Long?, wheelTitle: String, selectedOption: String) {
        guard {
            historyDao.insert(
                SpinResultEntity(
                    wheelId = wheelId,
                    wheelTitleSnapshot = wheelTitle,
                    selectedOptionText = selectedOption,
                    spunAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun attachWheel(wheelId: Long, wheelTitle: String, selectedOption: String) {
        guard { historyDao.attachWheel(wheelId, wheelTitle, selectedOption) }
    }

    override suspend fun clear() {
        guard { historyDao.clear() }
    }

    private suspend fun <T> guard(block: suspend () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Log.e(TAG, "History database operation failed", error)
        throw StorageException(error)
    }

    private companion object {
        const val TAG = "HistoryRepository"
    }
}
