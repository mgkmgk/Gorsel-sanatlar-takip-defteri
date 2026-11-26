package com.artteacher.sanatdefterim.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "artworks",
    foreignKeys = [
        ForeignKey(
            entity = StudentEntity::class,
            parentColumns = ["id"],
            childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["studentId"])]
)
data class ArtworkEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val studentId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val title: String = "",
    val techniqueTag: String = "Serbest",
    val imagePath: String? = null, // Fotoğraf ekleme zorunlu değil
    val evaluationNote: String = "",
    val semester: Int = 1
)
