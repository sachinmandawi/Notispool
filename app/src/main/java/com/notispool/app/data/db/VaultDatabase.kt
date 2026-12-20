package com.notispool.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        NotificationEntity::class,
        AppRuleEntity::class,
        WatchKeywordEntity::class,
        ThreadRuleEntity::class,
        IgnoredWordEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {
    abstract fun dao(): NotificationDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN isMatched INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE notifications ADD COLUMN category TEXT NOT NULL DEFAULT 'system'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS watch_keywords (" +
                        "keyword TEXT NOT NULL PRIMARY KEY, " +
                        "createdAt INTEGER NOT NULL" +
                        ")"
                )
            }
        }

        // Switch existing auto-enabled rules to OFF so users explicitly opt in per app.
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("UPDATE app_rules SET saveEnabled = 0")
            }
        }

        // Track local read state so viewing inside Notispool clears Notispool unread badges only.
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN isRead INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Per-contact pin, mute, and exclude rules.
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS thread_rules (" +
                        "threadKey TEXT NOT NULL PRIMARY KEY, " +
                        "packageName TEXT NOT NULL, " +
                        "appLabel TEXT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "pinned INTEGER NOT NULL DEFAULT 0, " +
                        "muted INTEGER NOT NULL DEFAULT 0, " +
                        "excluded INTEGER NOT NULL DEFAULT 0, " +
                        "updatedAt INTEGER NOT NULL DEFAULT 0" +
                        ")"
                )
            }
        }

        // Words or phrases ignored so matching notifications are skipped before saving.
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS ignored_words (" +
                        "word TEXT NOT NULL PRIMARY KEY, " +
                        "createdAt INTEGER NOT NULL DEFAULT 0" +
                        ")"
                )
            }
        }

        // Soft-delete trash bin timestamp (7-day undo window), separate from sender-deleted isDeleted.
        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notifications ADD COLUMN trashedAt INTEGER DEFAULT NULL")
            }
        }

        @Volatile
        private var instance: VaultDatabase? = null

        fun get(context: Context): VaultDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    "notispool_vault.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
