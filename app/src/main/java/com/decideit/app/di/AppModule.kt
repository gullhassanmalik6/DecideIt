package com.decideit.app.di

import android.content.Context
import androidx.room.Room
import com.decideit.app.data.local.dao.SpinHistoryDao
import com.decideit.app.data.local.dao.WheelDao
import com.decideit.app.data.local.database.DecideItDatabase
import com.decideit.app.data.repository.HistoryRepositoryImpl
import com.decideit.app.data.repository.PreferencesRepositoryImpl
import com.decideit.app.data.repository.TemplateRepositoryImpl
import com.decideit.app.data.repository.WheelRepositoryImpl
import com.decideit.app.domain.repository.HistoryRepository
import com.decideit.app.domain.repository.PreferencesRepository
import com.decideit.app.domain.repository.TemplateRepository
import com.decideit.app.domain.repository.WheelRepository
import com.decideit.app.domain.rules.WheelLimits
import com.decideit.app.domain.rules.WheelValidator
import com.decideit.app.domain.spin.IntRandom
import com.decideit.app.domain.spin.SpinPlanner
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlin.random.Random

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): DecideItDatabase =
        Room.databaseBuilder(context, DecideItDatabase::class.java, "decideit.db")
            .addMigrations(DecideItDatabase.MIGRATION_1_2, DecideItDatabase.MIGRATION_2_3)
            .build()

    @Provides
    fun wheelDao(database: DecideItDatabase): WheelDao = database.wheelDao()

    @Provides
    fun historyDao(database: DecideItDatabase): SpinHistoryDao = database.spinHistoryDao()
}

@Module
@InstallIn(SingletonComponent::class)
object DomainModule {
    @Provides
    @Singleton
    fun wheelLimits(): WheelLimits = WheelLimits()

    @Provides
    @Singleton
    fun intRandom(): IntRandom = IntRandom { untilExclusive -> Random.nextInt(untilExclusive) }

    @Provides
    @Singleton
    fun spinPlanner(random: IntRandom, limits: WheelLimits): SpinPlanner = SpinPlanner(random, limits)

    @Provides
    @Singleton
    fun wheelValidator(limits: WheelLimits): WheelValidator = WheelValidator(limits)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun wheels(impl: WheelRepositoryImpl): WheelRepository

    @Binds
    @Singleton
    abstract fun history(impl: HistoryRepositoryImpl): HistoryRepository

    @Binds
    @Singleton
    abstract fun preferences(impl: PreferencesRepositoryImpl): PreferencesRepository

    @Binds
    @Singleton
    abstract fun templates(impl: TemplateRepositoryImpl): TemplateRepository
}
