package com.myvault.personal

import android.app.Application
import com.myvault.personal.data.local.database.VaultDatabase
import com.myvault.personal.data.repository.CategoryRepositoryImpl
import com.myvault.personal.data.repository.DocumentRepositoryImpl
import com.myvault.personal.data.repository.NoteRepositoryImpl
import com.myvault.personal.data.storage.VaultStorageManager
import com.myvault.personal.domain.repository.CategoryRepository
import com.myvault.personal.domain.repository.DocumentRepository
import com.myvault.personal.domain.repository.NoteRepository
import com.myvault.personal.security.biometric.BiometricAuthManager
import com.myvault.personal.security.encryption.KeystoreHelper
import com.myvault.personal.security.vault.SecurityPreferences
import com.myvault.personal.security.vault.SessionManager

class MyVaultApp : Application() {

    lateinit var database: VaultDatabase
        private set

    lateinit var storageManager: VaultStorageManager
        private set

    lateinit var securityPreferences: SecurityPreferences
        private set

    lateinit var sessionManager: SessionManager
        private set

    lateinit var biometricAuthManager: BiometricAuthManager
        private set

    lateinit var documentRepository: DocumentRepository
        private set

    lateinit var categoryRepository: CategoryRepository
        private set

    lateinit var noteRepository: NoteRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            android.util.Log.e("MyVault_FATAL", "FATAL CRASH on thread ${thread.name}: ${throwable.message}", throwable)
            try {
                val crashFile = java.io.File(filesDir, "crash_log.txt")
                crashFile.writeText(android.util.Log.getStackTraceString(throwable))
            } catch (_: Exception) {}
            defaultHandler?.uncaughtException(thread, throwable)
        }

        // 1. Initialize Android Keystore master key
        KeystoreHelper.ensureMasterKeyExists()

        // 2. Security & Session
        securityPreferences = SecurityPreferences(this)
        sessionManager = SessionManager(securityPreferences)
        biometricAuthManager = BiometricAuthManager(this)

        // 3. Local Database & Storage
        database = VaultDatabase.getInstance(this)
        storageManager = VaultStorageManager(this)

        // Encrypt any thumbnails saved as plain files by older versions
        Thread { storageManager.encryptLegacyThumbnails() }.start()

        // Clear sensitive temporary decrypted cache when vault locks
        sessionManager.onLockCallback = {
            storageManager.clearAllDecryptedCache()
        }

        // 4. Repositories
        categoryRepository = CategoryRepositoryImpl(
            categoryDao = database.categoryDao(),
            documentDao = database.documentDao()
        )

        documentRepository = DocumentRepositoryImpl(
            context = this,
            documentDao = database.documentDao(),
            categoryDao = database.categoryDao(),
            storageManager = storageManager,
            noteDao = database.noteDao()
        )

        noteRepository = NoteRepositoryImpl(
            noteDao = database.noteDao()
        )
    }

    companion object {
        lateinit var instance: MyVaultApp
            private set
    }
}
