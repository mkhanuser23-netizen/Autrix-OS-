package com.autrix.core.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import com.autrix.core.model.SavedDestination
import com.autrix.core.model.VehicleProfile
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "vehicle_profiles")
data class VehicleProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val make: String,
    val model: String,
    val nickname: String?,
    val year: Int?,
    val createdAt: Long,
)

@Entity(tableName = "saved_destinations")
data class SavedDestinationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val label: String,
    val address: String,
    val latitude: Double?,
    val longitude: Double?,
    val isFavorite: Boolean,
    val lastUsedAt: Long,
)

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicle_profiles ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<VehicleProfileEntity>>

    @Upsert
    suspend fun upsert(entity: VehicleProfileEntity): Long

    @Query("DELETE FROM vehicle_profiles WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface DestinationDao {
    @Query("SELECT * FROM saved_destinations ORDER BY lastUsedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<SavedDestinationEntity>>

    @Query("SELECT * FROM saved_destinations WHERE isFavorite = 1 ORDER BY label COLLATE NOCASE")
    fun observeFavorites(): Flow<List<SavedDestinationEntity>>

    @Upsert
    suspend fun upsert(entity: SavedDestinationEntity): Long

    @Query("DELETE FROM saved_destinations WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [VehicleProfileEntity::class, SavedDestinationEntity::class], version = 1, exportSchema = true)
abstract class AutrixDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun destinationDao(): DestinationDao
}

fun VehicleProfileEntity.toModel() = VehicleProfile(id, name, make, model, nickname, year)
fun VehicleProfile.toEntity(createdAt: Long) = VehicleProfileEntity(id, name.trim(), make.trim(), model.trim(), nickname?.trim()?.ifEmpty { null }, year, createdAt)
fun SavedDestinationEntity.toModel() = SavedDestination(id, label, address, latitude, longitude, isFavorite, lastUsedAt)
fun SavedDestination.toEntity() = SavedDestinationEntity(id, label.trim(), address.trim(), latitude, longitude, isFavorite, lastUsedAt)
