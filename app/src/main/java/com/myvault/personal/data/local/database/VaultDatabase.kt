package com.myvault.personal.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration
import com.myvault.personal.data.local.dao.CategoryDao
import com.myvault.personal.data.local.dao.DocumentDao
import com.myvault.personal.data.local.dao.NoteDao
import com.myvault.personal.data.local.entities.CategoryEntity
import com.myvault.personal.data.local.entities.DocumentEntity
import com.myvault.personal.data.local.entities.NoteEntity
import com.myvault.personal.domain.model.Category
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        DocumentEntity::class,
        CategoryEntity::class,
        NoteEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {

    abstract fun documentDao(): DocumentDao
    abstract fun categoryDao(): CategoryDao
    abstract fun noteDao(): NoteDao

    companion object {
        const val DATABASE_NAME = "myvault_database.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `notes` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
            }
        }

        @Volatile
        private var INSTANCE: VaultDatabase? = null

        fun getInstance(context: Context): VaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                populateDefaultCategories(context)
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                try {
                                    // Seamless migration: replace legacy Work category with Other
                                    db.execSQL("UPDATE categories SET id = 'cat_other', name = 'Other', iconName = 'folder' WHERE id = 'cat_work'")
                                    db.execSQL("UPDATE documents SET categoryId = 'cat_other' WHERE categoryId = 'cat_work'")
                                    populateDefaultCategories(context)
                                } catch (_: Exception) {}
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        private suspend fun populateDefaultCategories(context: Context) {
            try {
                val categoryDao = getInstance(context).categoryDao()
                val defaultEntities = Category.DEFAULT_CATEGORIES.map {
                    CategoryEntity(
                        id = it.id,
                        name = it.name,
                        iconName = it.iconName,
                        isDefault = it.isDefault,
                        orderIndex = it.orderIndex
                    )
                }
                categoryDao.insertCategories(defaultEntities)
            } catch (_: Exception) {}
        }

        fun closeDatabase() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
