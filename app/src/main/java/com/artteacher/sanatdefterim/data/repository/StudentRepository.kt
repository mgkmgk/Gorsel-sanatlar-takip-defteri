package com.artteacher.sanatdefterim.data.repository

import android.net.Uri
import com.artteacher.sanatdefterim.data.local.AppDatabase
import com.artteacher.sanatdefterim.data.local.entity.ArtworkEntity
import com.artteacher.sanatdefterim.data.local.entity.ClassEntity
import com.artteacher.sanatdefterim.data.local.entity.StudentEntity
import com.artteacher.sanatdefterim.data.local.entity.StudentNoteEntity
import com.artteacher.sanatdefterim.data.storage.ImageStorageManager
import com.artteacher.sanatdefterim.util.ParsedStudent
import kotlinx.coroutines.flow.Flow

class StudentRepository(
    private val database: AppDatabase,
    private val imageStorageManager: ImageStorageManager
) {
    private val classDao = database.classDao()
    private val studentDao = database.studentDao()
    private val artworkDao = database.artworkDao()
    private val studentNoteDao = database.studentNoteDao()

    // --- Sınıf İşlemleri ---
    fun getAllClasses(): Flow<List<ClassEntity>> = classDao.getAllClasses()

    fun getClassById(classId: Long): Flow<ClassEntity?> = classDao.getClassById(classId)

    suspend fun createClass(name: String, academicYear: String): Long {
        return classDao.insertClass(ClassEntity(name = name, academicYear = academicYear))
    }

    suspend fun deleteClass(classEntity: ClassEntity) {
        classDao.deleteClass(classEntity)
    }

    // --- Öğrenci İşlemleri ---
    fun getStudentsByClass(classId: Long): Flow<List<StudentEntity>> =
        studentDao.getStudentsByClass(classId)

    fun getStudentById(studentId: Long): Flow<StudentEntity?> =
        studentDao.getStudentById(studentId)

    suspend fun addStudent(
        classId: Long,
        studentNumber: String,
        fullName: String
    ): Long {
        return studentDao.insertStudent(
            StudentEntity(
                classId = classId,
                studentNumber = studentNumber,
                fullName = fullName,
                isSelected = true
            )
        )
    }

    suspend fun importStudentsFromOcr(
        classId: Long,
        students: List<ParsedStudent>
    ) {
        val entities = students
            .filter { it.isSelected }
            .map {
                StudentEntity(
                    classId = classId,
                    studentNumber = it.studentNumber,
                    fullName = it.fullName,
                    isSelected = true
                )
            }
        studentDao.insertStudents(entities)
    }

    suspend fun updateStudentAvatar(student: StudentEntity, imageUri: Uri): Boolean {
        val savedPath = imageStorageManager.saveOptimizedAvatarImage(imageUri, student.id)
        if (savedPath != null) {
            // Eski avatarı sil
            imageStorageManager.deleteFile(student.avatarUri)
            studentDao.updateStudent(student.copy(avatarUri = savedPath))
            return true
        }
        return false
    }

    suspend fun updateStudentInfo(student: StudentEntity, newNumber: String, newFullName: String) {
        studentDao.updateStudent(
            student.copy(
                studentNumber = newNumber.trim(),
                fullName = newFullName.trim()
            )
        )
    }

    suspend fun deleteStudent(student: StudentEntity) {
        imageStorageManager.deleteFile(student.avatarUri)
        studentDao.deleteStudent(student)
    }

    // --- Çalışma / Portfolyo İşlemleri ---
    fun getArtworksByStudent(studentId: Long): Flow<List<ArtworkEntity>> =
        artworkDao.getArtworksByStudent(studentId)

    fun getLatestArtwork(studentId: Long): Flow<ArtworkEntity?> =
        artworkDao.getLatestArtworkForStudent(studentId)

    suspend fun addArtwork(
        studentId: Long,
        sourceUri: Uri?,
        title: String,
        techniqueTag: String,
        evaluationNote: String,
        semester: Int
    ): Boolean {
        val savedPath = if (sourceUri != null) {
            imageStorageManager.saveOptimizedArtworkImage(sourceUri, studentId)
        } else {
            null
        }

        // Fotoğraf zorunlu değil: ya başarıyla kaydedildi ya da fotoğrafsız kayıt yapılıyor
        if (sourceUri == null || savedPath != null) {
            artworkDao.insertArtwork(
                ArtworkEntity(
                    studentId = studentId,
                    title = title,
                    techniqueTag = techniqueTag,
                    imagePath = savedPath,
                    evaluationNote = evaluationNote,
                    semester = semester
                )
            )
            return true
        }
        return false
    }

    suspend fun updateArtwork(
        artwork: ArtworkEntity,
        newTitle: String,
        newTechniqueTag: String,
        newEvaluationNote: String,
        newImageUri: Uri?,
        removePhoto: Boolean = false
    ): Boolean {
        var finalImagePath = artwork.imagePath

        if (removePhoto) {
            if (artwork.imagePath != null) {
                imageStorageManager.deleteFile(artwork.imagePath)
            }
            finalImagePath = null
        } else if (newImageUri != null) {
            // Eski görseli sil ve yenisini optimize ederek kaydet
            if (artwork.imagePath != null) {
                imageStorageManager.deleteFile(artwork.imagePath)
            }
            finalImagePath = imageStorageManager.saveOptimizedArtworkImage(newImageUri, artwork.studentId)
        }

        artworkDao.updateArtwork(
            artwork.copy(
                title = newTitle.trim(),
                techniqueTag = newTechniqueTag.trim(),
                evaluationNote = newEvaluationNote.trim(),
                imagePath = finalImagePath
            )
        )
        return true
    }

    suspend fun deleteArtwork(artwork: ArtworkEntity) {
        if (artwork.imagePath != null) {
            imageStorageManager.deleteFile(artwork.imagePath)
        }
        artworkDao.deleteArtwork(artwork)
    }

    suspend fun removeStudentAvatar(student: StudentEntity) {
        imageStorageManager.deleteFile(student.avatarUri)
        studentDao.updateStudent(student.copy(avatarUri = null))
    }

    // --- Öğretmen Notları İşlemleri ---
    fun getNotesByStudent(studentId: Long): Flow<List<StudentNoteEntity>> =
        studentNoteDao.getNotesByStudent(studentId)

    suspend fun addStudentNote(
        studentId: Long,
        noteText: String,
        tag: String = "Genel"
    ): Long {
        return studentNoteDao.insertNote(
            StudentNoteEntity(
                studentId = studentId,
                noteText = noteText,
                tag = tag
            )
        )
    }

    suspend fun updateStudentNote(
        note: StudentNoteEntity,
        newText: String,
        newTag: String
    ) {
        studentNoteDao.updateNote(
            note.copy(
                noteText = newText.trim(),
                tag = newTag.trim()
            )
        )
    }

    suspend fun deleteNote(note: StudentNoteEntity) {
        studentNoteDao.deleteNote(note)
    }
}
