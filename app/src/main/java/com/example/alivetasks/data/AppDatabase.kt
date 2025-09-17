package com.example.alivetasks.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.model.Goal
import com.example.alivetasks.data.model.Plan
import com.example.alivetasks.data.model.Task
import com.example.alivetasks.data.model.Habit

@Database(entities = [Goal::class, Plan::class, Task::class, Habit::class], version = 4, exportSchema = true) // Incremented version to 4
abstract class AppDatabase : RoomDatabase() {

    abstract fun goalDao(): GoalDao
    abstract fun planDao(): PlanDao
    abstract fun taskDao(): TaskDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        // Migration from version 2 to 3: Add streak and maximumStreak to habits table
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN streak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE habits ADD COLUMN maximumStreak INTEGER NOT NULL DEFAULT 0")
            }
        }

        // Migration from version 3 to 4: Add lastCompletionDate to habits table
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN lastCompletionDate TEXT DEFAULT NULL")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "alive_tasks_database"
                )
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4) // Add the new migration
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
