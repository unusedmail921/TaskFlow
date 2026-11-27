package com.taskflow.app.di

import com.taskflow.app.data.repository.TaskRepositoryImpl
import com.taskflow.app.domain.repository.TaskRepository
import com.taskflow.app.domain.scheduler.ReminderScheduler
import com.taskflow.app.domain.widget.WidgetUpdater
import com.taskflow.app.notifications.AlarmReminderScheduler
import com.taskflow.app.widget.GlanceWidgetUpdater
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindTaskRepository(impl: TaskRepositoryImpl): TaskRepository

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: AlarmReminderScheduler): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindWidgetUpdater(impl: GlanceWidgetUpdater): WidgetUpdater
}
