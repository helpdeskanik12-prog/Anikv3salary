package com.anik.grade3.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.anik.grade3.data.dao.DailyAttendanceDao
import com.anik.grade3.data.dao.MonthSnapshotDao
import com.anik.grade3.data.db.Grade3Database
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.appDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "grade3_preferences"
)

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): Grade3Database =
        Room.databaseBuilder(
            context,
            Grade3Database::class.java,
            Grade3Database.DATABASE_NAME
        )
            .addMigrations(
                Grade3Database.MIGRATION_1_2,
                Grade3Database.MIGRATION_2_3,
                Grade3Database.MIGRATION_3_4,
                Grade3Database.MIGRATION_4_5
            )
            .build()

    @Provides
    fun provideMonthSnapshotDao(db: Grade3Database): MonthSnapshotDao =
        db.monthSnapshotDao()

    @Provides
    fun provideDailyAttendanceDao(db: Grade3Database): DailyAttendanceDao =
        db.dailyAttendanceDao()

    @Provides
    fun provideIdentityProfileDao(db: Grade3Database): com.anik.grade3.data.dao.IdentityProfileDao =
        db.identityProfileDao()

    @Provides
    fun providePunchRecordDao(db: Grade3Database): com.anik.grade3.data.dao.PunchRecordDao =
        db.punchRecordDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.appDataStore
}
