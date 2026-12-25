package com.melendez.caelum.data

import android.content.Context
import android.util.Log
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.melendez.caelum.data.dao.AiSummaryDao
import com.melendez.caelum.data.dao.ChatDao
import com.melendez.caelum.data.dao.ExamDao
import com.melendez.caelum.data.dao.LlmProviderDao
import com.melendez.caelum.data.dao.SettingsDao
import com.melendez.caelum.data.entity.AiSummary
import com.melendez.caelum.data.entity.ChatMessage
import com.melendez.caelum.data.entity.ChatSession
import com.melendez.caelum.data.entity.Exam
import com.melendez.caelum.data.entity.ExamScore
import com.melendez.caelum.data.entity.LlmProvider
import com.melendez.caelum.data.entity.Settings
import java.io.File

@Database(
    entities = [
        Settings::class,
        Exam::class,
        ExamScore::class,
        ChatSession::class,
        ChatMessage::class,
        LlmProvider::class,
        AiSummary::class
    ],
    // Bumped when the chat session unread flag was added, then again for the crash reporting switch;
    // existing databases are upgraded in place
    version = 3
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun settingsDao(): SettingsDao

    abstract fun examDao(): ExamDao

    abstract fun chatDao(): ChatDao

    abstract fun llmProviderDao(): LlmProviderDao

    abstract fun aiSummaryDao(): AiSummaryDao

    companion object {
        private const val TAG = "AppDatabase"
        private const val DATABASE_NAME = "app_database"

        /** Adds the unread flag that the assistant navigation bar counts. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE chat_sessions ADD COLUMN hasUnread INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** Adds the privacy switch that allows uncaught crashes to be reported. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE settings ADD COLUMN crashReportingEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = buildDatabase(context)
                INSTANCE = instance
                instance
            }
        }

        private fun buildDatabase(context: Context): AppDatabase {
            return try {
                Log.d(TAG, "Building database instance")

                // Ensure database directory exists
                val dbDir = File(context.filesDir, "databases")
                if (!dbDir.exists()) {
                    val created = dbDir.mkdirs()
                    Log.d(TAG, "Database directory created: $created")
                }

                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(
                        object : Callback() {
                            override fun onCreate(db: SupportSQLiteDatabase) {
                                super.onCreate(db)
                                Log.d(TAG, "Database created successfully")
                            }

                            override fun onOpen(db: SupportSQLiteDatabase) {
                                super.onOpen(db)
                                Log.d(TAG, "Database opened successfully")
                            }
                        }
                    )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build().also {
                        Log.d(TAG, "Database instance built successfully")
                    }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to build database: ${e.message}", e)
                throw e
            }
        }
    }
} 
