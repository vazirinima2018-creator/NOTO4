package com.nimavaziri.noto.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProjectEntity::class,
        NoteEntity::class,
        NoteFtsEntity::class,
        TaskEntity::class,
        TaskFtsEntity::class,
        InterestItemEntity::class,
        FinanceTransactionEntity::class,
        PodcastFeedEntity::class,
        PodcastEpisodeEntity::class,
        ActivitySessionEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class NotoDatabase : RoomDatabase() {
    abstract fun notoDao(): NotoDao
    abstract fun activitySessionDao(): ActivitySessionDao

    companion object {
        @Volatile
        private var instance: NotoDatabase? = null

        /** Preserves all existing v1 user tasks/notes/projects when upgrading to v2 on-device. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `interest_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `metric_minutes` INTEGER NOT NULL,
                        `date_iso` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_interest_items_category` ON `interest_items` (`category`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_interest_items_updated_at` ON `interest_items` (`updated_at`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `finance_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amount_toman` INTEGER NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `date_iso` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_type` ON `finance_transactions` (`type`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_finance_transactions_date_iso` ON `finance_transactions` (`date_iso`)")
            }
        }

        /** Adds preview-parity fields without touching or deleting any existing user row. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `projects` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `is_pinned` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `notes` ADD COLUMN `tags` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `details` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `priority` TEXT NOT NULL DEFAULT 'MEDIUM'")
            }
        }

        /**
         * Repairs databases upgraded from v3: creates the tables and indexes that earlier
         * migrations never created. Uses IF NOT EXISTS, so existing tables and rows are never
         * dropped or changed.
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `podcast_feeds` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `feedUrl` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `lastFetchedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `podcast_episodes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `feed_id` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `audioUrl` TEXT NOT NULL,
                        `publishedText` TEXT NOT NULL,
                        `localFilePath` TEXT,
                        `localBytes` INTEGER NOT NULL,
                        FOREIGN KEY(`feed_id`) REFERENCES `podcast_feeds`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_podcast_episodes_feed_id` ON `podcast_episodes` (`feed_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_project_id` ON `notes` (`project_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_updated_at` ON `notes` (`updated_at`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_due_date_iso` ON `tasks` (`due_date_iso`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_project_id` ON `tasks` (`project_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_related_note_id` ON `tasks` (`related_note_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_is_completed` ON `tasks` (`is_completed`)")
                db.execSQL(
                    """
                    CREATE VIRTUAL TABLE IF NOT EXISTS `notes_fts` USING FTS4(
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `normalized_search` TEXT NOT NULL,
                        content=`notes`
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE VIRTUAL TABLE IF NOT EXISTS `tasks_fts` USING FTS4(
                        `title` TEXT NOT NULL,
                        `normalized_title` TEXT NOT NULL,
                        content=`tasks`
                    )
                    """.trimIndent()
                )
                db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES('rebuild')")
                db.execSQL("INSERT INTO `tasks_fts`(`tasks_fts`) VALUES('rebuild')")
            }
        }

        /**
         * Adds the activity_sessions table for the activity stopwatch.
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `activity_sessions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `activity_name` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `started_at_utc_millis` INTEGER NOT NULL,
                        `last_resumed_at_utc_millis` INTEGER NOT NULL,
                        `accumulated_ms` INTEGER NOT NULL,
                        `ended_at_utc_millis` INTEGER,
                        `time_zone_id` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Migration 5 to 6: Adds task difficulty column for Energy-based Smart Planning.
         * Existing tasks default to 'MEDIUM'.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `difficulty` TEXT NOT NULL DEFAULT 'MEDIUM'")
            }
        }

        fun getInstance(context: Context): NotoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NotoDatabase::class.java,
                    "noto_local.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
    }
}
