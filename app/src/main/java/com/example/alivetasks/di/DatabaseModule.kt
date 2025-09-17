package com.example.alivetasks.di

import android.content.Context
import androidx.room.Room // Keep this import if you ever need direct builder access for other things
import com.example.alivetasks.data.AppDatabase
import com.example.alivetasks.data.dao.GoalDao
import com.example.alivetasks.data.dao.PlanDao
import com.example.alivetasks.data.dao.TaskDao
import com.example.alivetasks.data.dao.HabitDao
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
        // Use the getDatabase method from AppDatabase which includes migrations
        return AppDatabase.getDatabase(appContext)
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
    fun providePlanDao(appDatabase: AppDatabase): PlanDao {
        return appDatabase.planDao()
    }

    @Provides
    fun provideHabitDao(appDatabase: AppDatabase): HabitDao {
        return appDatabase.habitDao()
    }
}
