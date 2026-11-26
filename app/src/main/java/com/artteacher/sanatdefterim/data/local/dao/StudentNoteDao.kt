package com.artteacher.sanatdefterim.data.local.dao

import androidx.room.*
import com.artteacher.sanatdefterim.data.local.entity.StudentNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentNoteDao {
    @Query("SELECT * FROM student_notes WHERE studentId = :studentId ORDER BY timestamp DESC")
    fun getNotesByStudent(studentId: Long): Flow<List<StudentNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: StudentNoteEntity): Long

    @Update
    suspend fun updateNote(note: StudentNoteEntity)

    @Delete
    suspend fun deleteNote(note: StudentNoteEntity)
}
