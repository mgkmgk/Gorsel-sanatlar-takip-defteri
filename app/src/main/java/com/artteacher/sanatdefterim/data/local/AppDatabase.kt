package com.artteacher.sanatdefterim.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.artteacher.sanatdefterim.data.local.dao.ArtworkDao
import com.artteacher.sanatdefterim.data.local.dao.ClassDao
import com.artteacher.sanatdefterim.data.local.dao.StudentDao
import com.artteacher.sanatdefterim.data.local.dao.StudentNoteDao
import com.artteacher.sanatdefterim.data.local.entity.ArtworkEntity
import com.artteacher.sanatdefterim.data.local.entity.ClassEntity
import com.artteacher.sanatdefterim.data.local.entity.StudentEntity
import com.artteacher.sanatdefterim.data.local.entity.StudentNoteEntity

@Database(
    entities = [
        ClassEntity::class,
        StudentEntity::class,
        ArtworkEntity::class,
        StudentNoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun classDao(): ClassDao
    abstract fun studentDao(): StudentDao
    abstract fun artworkDao(): ArtworkDao
    abstract fun studentNoteDao(): StudentNoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sanat_defterim.db"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
