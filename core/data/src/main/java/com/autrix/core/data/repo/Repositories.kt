package com.autrix.core.data.repo

import com.autrix.core.data.db.DestinationDao
import com.autrix.core.data.db.VehicleDao
import com.autrix.core.data.db.toEntity
import com.autrix.core.data.db.toModel
import com.autrix.core.model.SavedDestination
import com.autrix.core.model.VehicleProfile
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface VehicleRepository {
    fun observeAll(): Flow<List<VehicleProfile>>
    suspend fun save(profile: VehicleProfile): Result<Long>
    suspend fun delete(id: Long)
}

interface DestinationRepository {
    fun observeRecent(limit: Int = 10): Flow<List<SavedDestination>>
    fun observeFavorites(): Flow<List<SavedDestination>>
    suspend fun save(destination: SavedDestination): Result<Long>
    suspend fun delete(id: Long)
}

@Singleton
class RoomVehicleRepository @Inject constructor(private val dao: VehicleDao) : VehicleRepository {
    override fun observeAll() = dao.observeAll().map { list -> list.map { it.toModel() } }

    override suspend fun save(profile: VehicleProfile): Result<Long> {
        val errors = profile.validate()
        if (errors.isNotEmpty()) return Result.failure(IllegalArgumentException(errors.joinToString("; ")))
        return runCatching { dao.upsert(profile.toEntity(createdAt = System.currentTimeMillis())) }
    }

    override suspend fun delete(id: Long) = dao.delete(id)
}

@Singleton
class RoomDestinationRepository @Inject constructor(private val dao: DestinationDao) : DestinationRepository {
    override fun observeRecent(limit: Int) = dao.observeRecent(limit).map { list -> list.map { it.toModel() } }
    override fun observeFavorites() = dao.observeFavorites().map { list -> list.map { it.toModel() } }

    override suspend fun save(destination: SavedDestination): Result<Long> {
        val errors = destination.validate()
        if (errors.isNotEmpty()) return Result.failure(IllegalArgumentException(errors.joinToString("; ")))
        return runCatching { dao.upsert(destination.toEntity()) }
    }

    override suspend fun delete(id: Long) = dao.delete(id)
}
