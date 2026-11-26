package com.artteacher.sanatdefterim

import android.app.Application
import com.artteacher.sanatdefterim.data.local.AppDatabase
import com.artteacher.sanatdefterim.data.repository.StudentRepository
import com.artteacher.sanatdefterim.data.storage.ImageStorageManager

class SanatDefterimApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var imageStorageManager: ImageStorageManager
        private set

    lateinit var repository: StudentRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        imageStorageManager = ImageStorageManager(this)
        repository = StudentRepository(database, imageStorageManager)
    }
}
