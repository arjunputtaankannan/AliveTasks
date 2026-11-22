package com.example.alivetasks.di

import android.content.Context
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.dao.HabitDao
import com.example.alivetasks.data.dao.NoteDao
import com.example.alivetasks.data.dao.ProjectDao
import com.example.alivetasks.data.dao.ProjectAttachmentDao
import com.example.alivetasks.data.dao.ProjectMilestoneDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.repository.AppRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext appContext: Context): AppDatabase {
        return AppDatabase.getDatabase(appContext)
    }

    @Provides
    fun provideProjectDao(appDatabase: AppDatabase): ProjectDao {
        return appDatabase.projectDao()
    }

    @Provides
    fun provideProjectMilestoneDao(appDatabase: AppDatabase): ProjectMilestoneDao {
        return appDatabase.projectMilestoneDao()
    }

    @Provides
    fun provideProjectAttachmentDao(appDatabase: AppDatabase): ProjectAttachmentDao {
        return appDatabase.projectAttachmentDao()
    }

    @Provides
    fun provideTaskDao(appDatabase: AppDatabase): TaskDao {
        return appDatabase.taskDao()
    }

    @Provides
    fun provideNoteDao(appDatabase: AppDatabase): NoteDao {
        return appDatabase.noteDao()
    }

    @Provides
    fun provideHabitDao(appDatabase: AppDatabase): HabitDao {
        return appDatabase.habitDao()
    }

    @Provides
    @Singleton
    fun provideAppRepository(
        @ApplicationContext context: Context,
        appDatabase: AppDatabase,
        projectDao: ProjectDao,
        projectMilestoneDao: ProjectMilestoneDao,
        projectAttachmentDao: ProjectAttachmentDao,
        taskDao: TaskDao,
        noteDao: NoteDao,
        habitDao: HabitDao
    ): AppRepository {
        return AppRepository(context, appDatabase, projectDao, projectMilestoneDao, projectAttachmentDao, taskDao, noteDao, habitDao)
    }
}
