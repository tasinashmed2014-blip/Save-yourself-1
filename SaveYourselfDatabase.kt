package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DomainRuleEntity::class,
        VerificationLogEntity::class,
        FocusSessionEntity::class,
        AppEventEntity::class,
        StreakPeriodEntity::class,
        StreakCheckInEntity::class,
        MotivaConversationEntity::class,
        MotivaMessageEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class SaveYourselfDatabase : RoomDatabase() {
    abstract fun domainRuleDao(): DomainRuleDao
    abstract fun verificationLogDao(): VerificationLogDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun appEventDao(): AppEventDao
    abstract fun streakDao(): StreakDao
    abstract fun motivaDao(): MotivaDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `streak_periods` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `startEpochDay` INTEGER NOT NULL,
                        `endEpochDay` INTEGER NOT NULL,
                        `goalDays` INTEGER NOT NULL,
                        `completedDays` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        `recordedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `streak_check_ins` (
                        `epochDay` INTEGER NOT NULL,
                        `checkedInAtMs` INTEGER NOT NULL,
                        PRIMARY KEY(`epochDay`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `motiva_conversations` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `coachingMode` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `motiva_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `conversationId` INTEGER NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `coachingMode` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: SaveYourselfDatabase? = null

        fun getInstance(context: Context): SaveYourselfDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SaveYourselfDatabase::class.java,
                    "save_yourself.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
