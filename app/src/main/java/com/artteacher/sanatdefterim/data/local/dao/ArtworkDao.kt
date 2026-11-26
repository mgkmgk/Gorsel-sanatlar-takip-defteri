package com.artteacher.sanatdefterim.data.local.dao

import androidx.room.*
import com.artteacher.sanatdefterim.data.local.entity.ArtworkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ArtworkDao {
    @Query("SELECT * FROM artworks WHERE studentId = :studentId ORDER BY timestamp DESC")
    fun getArtworksByStudent(studentId: Long): Flow<List<ArtworkEntity>>

    @Query("SELECT * FROM artworks WHERE studentId = :studentId ORDER BY timestamp DESC LIMIT 1")
    fun getLatestArtworkForStudent(studentId: Long): Flow<ArtworkEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtwork(artwork: ArtworkEntity): Long

    @Update
    suspend fun updateArtwork(artwork: ArtworkEntity)

    @Delete
    suspend fun deleteArtwork(artwork: ArtworkEntity)
}
