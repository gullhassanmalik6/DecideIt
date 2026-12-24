package com.decideit.app.data.repository

import android.util.Log
import androidx.room.withTransaction
import com.decideit.app.data.local.dao.WheelDao
import com.decideit.app.data.local.database.DecideItDatabase
import com.decideit.app.data.local.entity.WheelEntity
import com.decideit.app.data.local.entity.WheelOptionEntity
import com.decideit.app.data.mapper.toDomain
import com.decideit.app.domain.model.DraftOption
import com.decideit.app.domain.model.Wheel
import com.decideit.app.domain.model.WheelDraft
import com.decideit.app.domain.repository.StorageException
import com.decideit.app.domain.repository.WheelNotFoundException
import com.decideit.app.domain.repository.WheelRepository
import com.decideit.app.domain.rules.WheelLimits
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class WheelRepositoryImpl @Inject constructor(
    private val database: DecideItDatabase,
    private val wheelDao: WheelDao,
    private val limits: WheelLimits,
) : WheelRepository {
    override fun observeWheels(): Flow<List<Wheel>> = wheelDao.observeWheels().map { rows ->
        rows.map { it.toDomain() }
    }

    override suspend fun getWheel(id: Long): Wheel? = guard {
        wheelDao.getWheel(id)?.toDomain()
    }

    override suspend fun save(draft: WheelDraft): Long = guard {
        database.withTransaction {
            val now = System.currentTimeMillis()
            val existing = draft.id?.let { wheelDao.getWheel(it) }
            if (draft.id != null && existing == null) throw WheelNotFoundException()
            val entity = WheelEntity(
                id = existing?.wheel?.id ?: 0,
                title = draft.title.trim(),
                createdAt = existing?.wheel?.createdAt ?: now,
                updatedAt = now,
                lastUsedAt = existing?.wheel?.lastUsedAt ?: now,
                paletteIndex = draft.paletteIndex.coerceAtLeast(0),
                isFavorite = existing?.wheel?.isFavorite ?: draft.isFavorite,
            )
            val wheelId = if (existing == null) {
                wheelDao.insertWheel(entity)
            } else {
                wheelDao.updateWheel(entity)
                wheelDao.deleteOptions(entity.id)
                entity.id
            }
            val options = draft.options.mapIndexed { index, option ->
                WheelOptionEntity(
                    wheelId = wheelId,
                    text = option.text.trim().take(limits.maxOptionLength),
                    orderIndex = index,
                    colorIndex = option.colorIndex,
                    weight = option.weight.coerceIn(1, 20),
                )
            }
            if (options.isNotEmpty()) wheelDao.insertOptions(options)
            wheelId
        }
    }

    override suspend fun rename(id: Long, title: String) = guard {
        val updated = wheelDao.rename(id, title.trim(), System.currentTimeMillis())
        if (updated == 0) throw WheelNotFoundException()
    }

    override suspend fun duplicate(id: Long, title: String): Long = guard {
        val source = wheelDao.getWheel(id) ?: throw WheelNotFoundException()
        val domain = source.toDomain()
        save(
            WheelDraft(
                id = null,
                title = title.trim().take(limits.maxTitleLength).ifBlank { domain.title },
                options = domain.options.map { DraftOption(it.text, it.colorIndex, it.weight) },
                paletteIndex = domain.paletteIndex,
            ),
        )
    }

    override suspend fun delete(id: Long) = guard {
        wheelDao.deleteWheel(id)
    }

    override suspend fun markUsed(id: Long) = guard {
        wheelDao.markUsed(id, System.currentTimeMillis())
    }

    override suspend fun setFavorite(id: Long, favorite: Boolean) = guard {
        val updated = wheelDao.setFavorite(id, favorite, System.currentTimeMillis())
        if (updated == 0) throw WheelNotFoundException()
    }

    private suspend fun <T> guard(block: suspend () -> T): T = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (notFound: WheelNotFoundException) {
        throw notFound
    } catch (error: Exception) {
        Log.e(TAG, "Wheel database operation failed", error)
        throw StorageException(error)
    }

    private companion object {
        const val TAG = "WheelRepository"
    }
}
