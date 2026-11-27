package com.taskflow.app.di

import android.content.Context
import androidx.room.Room
import com.taskflow.app.data.local.TaskDao
import com.taskflow.app.data.local.TaskFlowDatabase
import com.taskflow.app.data.local.TaskHistoryDao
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
    fun provideDatabase(@ApplicationContext context: Context): TaskFlowDatabase {
        return Room.databaseBuilder(
            context,
            TaskFlowDatabase::class.java,
            TaskFlowDatabase.DATABASE_NAME
        )
            .addMigrations(
                TaskFlowDatabase.MIGRATION_1_2,
                TaskFlowDatabase.MIGRATION_2_3
            )
            .build()
    }

    @Provides
    fun provideTaskDao(database: TaskFlowDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideTaskHistoryDao(database: TaskFlowDatabase): TaskHistoryDao = database.taskHistoryDao()
}
