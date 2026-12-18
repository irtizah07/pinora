package com.example.data.repository

import com.example.data.local.CollectionDao
import com.example.data.local.PhotoDao
import com.example.data.media.PhotoStorageManager
import com.example.data.model.PhotoRecord
import com.example.data.model.PlaceCollection
import com.example.data.model.PlaceGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class PhotoRepository(
    private val photoDao: PhotoDao,
    private val collectionDao: CollectionDao,
    private val storageManager: PhotoStorageManager
) {
    val activePhotos: Flow<List<PhotoRecord>> = photoDao.observeActivePhotos()
    val deletedPhotos: Flow<List<PhotoRecord>> = photoDao.observeDeletedPhotos()
    val collections: Flow<List<PlaceCollection>> = collectionDao.observeCollections()

    val placeGroups: Flow<List<PlaceGroup>> = combine(activePhotos, collections) { photos, cols ->
        val manualGroups = cols.map { col ->
            val members = photos.filter { it.collectionId == col.id }
            PlaceGroup(
                key = "col_${col.id}",
                title = col.name,
                subtitle = if (col.description.isNotBlank()) col.description else "Custom collection",
                photoCount = members.size,
                latestMillis = members.maxOfOrNull { it.capturedAtMillis } ?: col.createdAtMillis,
                coverPath = members.firstOrNull()?.originalPath.orEmpty(),
                photos = members,
                isManualCollection = true,
                collectionId = col.id
            )
        }

        val autoGroups = photos
            .filter { it.placeGroupKey.isNotBlank() }
            .groupBy { it.placeGroupKey }
            .map { (placeName, members) ->
                val latest = members.maxByOrNull { it.capturedAtMillis } ?: members.first()
                val subtitle = listOfNotNull(latest.state, latest.country)
                    .distinct()
                    .joinToString(", ")
                    .ifBlank { "Saved location" }
                PlaceGroup(
                    key = "auto_$placeName",
                    title = placeName,
                    subtitle = subtitle,
                    photoCount = members.size,
                    latestMillis = latest.capturedAtMillis,
                    coverPath = latest.originalPath,
                    photos = members.sortedByDescending { it.capturedAtMillis },
                    isManualCollection = false
                )
            }
            .sortedByDescending { it.latestMillis }

        manualGroups + autoGroups
    }

    fun observePhoto(id: Long): Flow<PhotoRecord?> = photoDao.observePhotoById(id)

    suspend fun getPhoto(id: Long): PhotoRecord? = photoDao.getPhotoById(id)

    suspend fun savePhoto(record: PhotoRecord): Long = photoDao.insertPhoto(record)

    suspend fun updatePhoto(record: PhotoRecord) = photoDao.updatePhoto(record)

    suspend fun setFavorite(id: Long, favorite: Boolean) = photoDao.setFavorite(id, favorite)

    suspend fun softDeletePhoto(id: Long) = photoDao.softDelete(id)

    suspend fun restorePhoto(id: Long) = photoDao.restore(id)

    suspend fun permanentlyDeletePhoto(record: PhotoRecord) {
        photoDao.hardDelete(record.id)
        storageManager.deleteFilesForPhoto(record)
    }

    suspend fun createCollection(name: String, description: String = ""): Long {
        return collectionDao.insertCollection(
            PlaceCollection(name = name.trim(), description = description.trim())
        )
    }

    suspend fun renameCollection(collection: PlaceCollection, newName: String) {
        collectionDao.updateCollection(collection.copy(name = newName.trim()))
    }

    suspend fun deleteCollection(collectionId: Long) {
        photoDao.clearCollection(collectionId)
        collectionDao.deleteCollectionById(collectionId)
    }

    suspend fun assignPhotoToCollection(photoId: Long, collectionId: Long?) {
        photoDao.assignCollection(photoId, collectionId)
    }
}
