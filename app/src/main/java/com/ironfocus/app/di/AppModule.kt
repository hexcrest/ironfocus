package com.ironfocus.app.di

import android.content.Context
import androidx.room.Room
import com.ironfocus.app.data.local.IronFocusDatabase
import com.ironfocus.app.data.local.dao.FocusAnalyticsDao
import com.ironfocus.app.data.local.dao.GoalDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): IronFocusDatabase {
        return Room.databaseBuilder(
            context,
            IronFocusDatabase::class.java,
            "ironfocus.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideGoalDao(db: IronFocusDatabase): GoalDao = db.goalDao()

    @Provides
    fun provideFocusAnalyticsDao(db: IronFocusDatabase): FocusAnalyticsDao = db.focusAnalyticsDao()
}
