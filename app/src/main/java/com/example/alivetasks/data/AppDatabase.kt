package com.example.alivetasks.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.upgradedProjectPriorities
import com.example.alivetasks.data.dao.ProjectAttachmentDao
import com.example.alivetasks.data.dao.ProjectMilestoneDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.model.Habit
import com.example.alivetasks.data.model.Note
import com.example.alivetasks.data.model.Project
import com.example.alivetasks.data.model.ProjectAttachment
import com.example.alivetasks.data.model.ProjectMilestone
import com.example.alivetasks.data.model.Task

@Database(
    entities = [Project::class, Task::class, Note::class, Habit::class, ProjectMilestone::class, ProjectAttachment::class],
    version = 33,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun projectDao(): ProjectDao
    abstract fun projectMilestoneDao(): ProjectMilestoneDao
    abstract fun projectAttachmentDao(): ProjectAttachmentDao
    abstract fun taskDao(): TaskDao
    abstract fun noteDao(): NoteDao
    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN subtasksJson TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderTimeMillis INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN isMockCall INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE notes ADD COLUMN reminderTimeMillis INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE notes ADD COLUMN isMockCall INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderMode TEXT NOT NULL DEFAULT 'NOTIFICATION'")
                db.execSQL("ALTER TABLE notes ADD COLUMN reminderMode TEXT NOT NULL DEFAULT 'NOTIFICATION'")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN startTime TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE tasks ADD COLUMN endTime TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN isEncrypted INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN rescheduleCount INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN iconName TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN startDate TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE projects ADD COLUMN endDate TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE projects ADD COLUMN startTime TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE projects ADD COLUMN endTime TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceRule TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN deletedAt INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE notes ADD COLUMN deletedAt INTEGER DEFAULT NULL")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_deletedAt ON tasks(deletedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_notes_deletedAt ON notes(deletedAt)")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN priority TEXT DEFAULT 'MEDIUM'")
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN status TEXT NOT NULL DEFAULT 'IN_PROGRESS'")
            }
        }

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN taskIdsJson TEXT DEFAULT NULL")
                db.execSQL("UPDATE notes SET taskIdsJson = '[\"' || taskId || '\"]' WHERE taskId IS NOT NULL")
            }
        }

        val MIGRATION_19_20 = object : Migration(19, 20) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE projects ADD COLUMN archivedAt INTEGER")
                db.execSQL("ALTER TABLE projects ADD COLUMN deletedAt INTEGER")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS project_milestones (
                        id TEXT NOT NULL,
                        projectId TEXT NOT NULL,
                        title TEXT NOT NULL,
                        plannedAt TEXT,
                        completedAt INTEGER,
                        linkedTaskIdsJson TEXT,
                        autoCompleted INTEGER NOT NULL DEFAULT 0,
                        position INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(id),
                        FOREIGN KEY(projectId) REFERENCES projects(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_project_milestones_projectId ON project_milestones(projectId)")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS project_attachments (
                        id TEXT NOT NULL,
                        projectId TEXT NOT NULL,
                        kind TEXT NOT NULL,
                        uriOrUrl TEXT NOT NULL,
                        name TEXT NOT NULL,
                        sizeBytes INTEGER,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(id),
                        FOREIGN KEY(projectId) REFERENCES projects(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_project_attachments_projectId ON project_attachments(projectId)")
            }
        }

        val MIGRATION_20_21 = object : Migration(20, 21) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN completedAt INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_21_22 = object : Migration(21, 22) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN archivedAt INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_22_23 = object : Migration(22, 23) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN emoji TEXT")
            }
        }

        val MIGRATION_23_24 = object : Migration(23, 24) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN emoji TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN emoji TEXT")
                db.execSQL("ALTER TABLE notes ADD COLUMN emoji TEXT")
            }
        }

        val MIGRATION_24_25 = object : Migration(24, 25) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val priorities = mutableListOf<Pair<String, String>>()
                var lastEssentialEnd = ""
                db.query("""
                    SELECT id, priority, dueStartDate, dueEndDate, deletedAt FROM tasks
                    ORDER BY dueStartDate, createdTime, id
                """.trimIndent()).use { rows ->
                    while (rows.moveToNext()) {
                        val original = com.example.alivetasks.data.model.TaskPriority.from(rows.getString(1))
                        val start = rows.getString(2).orEmpty()
                        var priority = original
                        if (original == com.example.alivetasks.data.model.TaskPriority.Essential &&
                            start.isNotBlank() && rows.isNull(4)) {
                            if (start <= lastEssentialEnd) priority = com.example.alivetasks.data.model.TaskPriority.ShouldDo
                            else lastEssentialEnd = rows.getString(3).orEmpty().ifBlank { start }
                        }
                        if (rows.getString(1) != priority.label) priorities += rows.getString(0) to priority.label
                    }
                }
                priorities.forEach { (id, label) ->
                    db.execSQL("UPDATE tasks SET priority = ? WHERE id = ?", arrayOf(label, id))
                }
            }
        }

        val MIGRATION_25_26 = object : Migration(25, 26) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceNextGenerated INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_26_27 = object : Migration(26, 27) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    UPDATE tasks SET priority = 'Essential'
                    WHERE lower(trim(priority)) IN ('high', 'must do', 'today’s essential', 'today''s essential')
                """.trimIndent())
            }
        }

        val MIGRATION_27_28 = object : Migration(27, 28) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN reminderTimeMillis INTEGER")
            }
        }

        val MIGRATION_28_29 = object : Migration(28, 29) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN reminderMode TEXT NOT NULL DEFAULT 'NOTIFICATION'")
            }
        }

        val MIGRATION_29_30 = object : Migration(29, 30) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN reminderRulesJson TEXT")
                db.execSQL("ALTER TABLE projects ADD COLUMN reminderRulesJson TEXT")
            }
        }

        val MIGRATION_31_32 = object : Migration(31, 32) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE projects ADD COLUMN templateName TEXT")
            }
        }

        val MIGRATION_30_31 = object : Migration(30, 31) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN typeName TEXT")
            }
        }

        private fun migrateEssentialProject(context: Context) = object : Migration(32, 33) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val focusId = context.getSharedPreferences("alive_tasks_settings", Context.MODE_PRIVATE)
                    .getString("home_focus_project_id", null)
                val priorities = db.query("""
                    SELECT id, priority FROM projects WHERE archivedAt IS NULL AND deletedAt IS NULL
                    ORDER BY lastEditedTime DESC, id
                """).use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) add(cursor.getString(0) to cursor.getString(1))
                    }
                }
                upgradedProjectPriorities(priorities, focusId).forEach { (id, priority) ->
                    db.execSQL("UPDATE projects SET priority = ? WHERE id = ?", arrayOf(priority, id))
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "alive_tasks_database"
                )
                    .addMigrations(
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19,
                        MIGRATION_19_20,
                        MIGRATION_20_21,
                        MIGRATION_21_22,
                        MIGRATION_22_23,
                        MIGRATION_23_24,
                        MIGRATION_24_25,
                        MIGRATION_25_26,
                        MIGRATION_26_27,
                        MIGRATION_27_28,
                        MIGRATION_28_29,
                        MIGRATION_29_30,
                        MIGRATION_30_31,
                        MIGRATION_31_32,
                        migrateEssentialProject(context.applicationContext)
                    )
                    .fallbackToDestructiveMigration(false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}


