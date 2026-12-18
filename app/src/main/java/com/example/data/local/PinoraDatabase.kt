package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import com.example.data.model.PhotoRecord
import com.example.data.model.PlaceCollection
import kotlinx.coroutines.flow.Flow

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos WHERE isDeleted = 0 ORDER BY capturedAtMillis DESC")
    fun observeActivePhotos(): Flow<List<PhotoRecord>>

    @Query("SELECT * FROM photos WHERE isDeleted = 1 ORDER BY deletedAtMillis DESC")
    fun observeDeletedPhotos(): Flow<List<PhotoRecord>>

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    fun observePhotoById(id: Long): Flow<PhotoRecord?>

    @Query("SELECT * FROM photos WHERE id = :id LIMIT 1")
    suspend fun getPhotoById(id: Long): PhotoRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPhoto(photo: PhotoRecord): Long

    @Update
    suspend fun updatePhoto(photo: PhotoRecord)

    @Query("UPDATE photos SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE photos SET isDeleted = 1, deletedAtMillis = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE photos SET isDeleted = 0, deletedAtMillis = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM photos WHERE id = :id")
    suspend fun hardDelete(id: Long)

    @Query("UPDATE photos SET collectionId = :collectionId WHERE id = :photoId")
    suspend fun assignCollection(photoId: Long, collectionId: Long?)

    @Query("UPDATE photos SET collectionId = NULL WHERE collectionId = :collectionId")
    suspend fun clearCollection(collectionId: Long)
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections ORDER BY name ASC")
    fun observeCollections(): Flow<List<PlaceCollection>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCollection(collection: PlaceCollection): Long

    @Update
    suspend fun updateCollection(collection: PlaceCollection)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteCollectionById(id: Long)
}

@Database(
    entities = [PhotoRecord::class, PlaceCollection::class],
    version = 1,
    exportSchema = false
)
abstract class PinoraDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
    abstract fun collectionDao(): CollectionDao

    companion object {
        @Volatile
        private var instance: PinoraDatabase? = null

        fun getInstance(context: Context): PinoraDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PinoraDatabase::class.java,
                    "pinora_local.db"
                ).build().also { instance = it }
            }
        }
    }
}
