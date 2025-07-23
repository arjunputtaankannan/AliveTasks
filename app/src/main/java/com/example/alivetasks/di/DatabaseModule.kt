package com.example.alivetasks.di

import android.content.Context
import androidx.room.Room
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao // Added import for PlanDao
import com.example.alivetasks.data.dao.TaskDao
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
        return Room.databaseBuilder(
            appContext,
            AppDatabase::class.java,
            "alive_tasks_database"
        ).build()
    }

    @Provides
    fun provideTaskDao(appDatabase: AppDatabase): TaskDao {
        return appDatabase.taskDao()
    }

    @Provides
    fun provideGoalDao(appDatabase: AppDatabase): GoalDao {
        return appDatabase.goalDao()
    }

    @Provides
    fun providePlanDao(appDatabase: AppDatabase): PlanDao { // Added provider for PlanDao
        return appDatabase.planDao() // Assumes planDao() method exists in AppDatabase
    }
}
