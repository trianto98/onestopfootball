package com.example.onestopfootball.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [UserEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao

    companion object {

        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Existing version-1 users table is preserved.
         * New profile/session columns are added with nullable/default values.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN avatar_id TEXT DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN favorite_team_id INTEGER DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN favorite_team_name TEXT DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN favorite_team_logo TEXT DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN favorite_league_id INTEGER DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN favorite_league_name TEXT DEFAULT NULL"
                )
                db.execSQL(
                    "ALTER TABLE users ADD COLUMN is_active INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "one_stop_football.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}