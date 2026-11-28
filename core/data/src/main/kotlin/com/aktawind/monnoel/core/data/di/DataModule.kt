package com.aktawind.monnoel.core.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import com.aktawind.monnoel.core.common.ApplicationScope
import com.aktawind.monnoel.core.common.IdGenerator
import com.aktawind.monnoel.core.common.IoDispatcher
import com.aktawind.monnoel.core.common.SystemTimeProvider
import com.aktawind.monnoel.core.common.TimeProvider
import com.aktawind.monnoel.core.common.UuidGenerator
import com.aktawind.monnoel.core.data.repository.DataStoreUserPreferences
import com.aktawind.monnoel.core.data.repository.HttpLinkPreviewRepository
import com.aktawind.monnoel.core.data.repository.RoomAdventRepository
import com.aktawind.monnoel.core.data.repository.RoomCookingRepository
import com.aktawind.monnoel.core.data.repository.RoomCraftRepository
import com.aktawind.monnoel.core.data.repository.RoomEditionRepository
import com.aktawind.monnoel.core.data.repository.RoomExpenseRepository
import com.aktawind.monnoel.core.data.repository.RoomGiftCategoryRepository
import com.aktawind.monnoel.core.data.repository.RoomGiftIdeaRepository
import com.aktawind.monnoel.core.data.repository.RoomIdeaRequestRepository
import com.aktawind.monnoel.core.data.repository.RoomJournalRepository
import com.aktawind.monnoel.core.data.repository.RoomMealRepository
import com.aktawind.monnoel.core.data.repository.RoomPersonRepository
import com.aktawind.monnoel.core.data.repository.RoomPlannedGiftRepository
import com.aktawind.monnoel.core.data.repository.RoomSpecialDateRepository
import com.aktawind.monnoel.core.data.repository.RoomTaskRepository
import com.aktawind.monnoel.core.data.repository.RoomTraditionRepository
import com.aktawind.monnoel.core.data.repository.RoomWhisperRepository
import com.aktawind.monnoel.core.domain.advent.AdventRepository
import com.aktawind.monnoel.core.domain.budget.ExpenseRepository
import com.aktawind.monnoel.core.domain.cooking.CookingRepository
import com.aktawind.monnoel.core.domain.countdown.SpecialDateRepository
import com.aktawind.monnoel.core.domain.gifts.IdeaRequestRepository
import com.aktawind.monnoel.core.domain.gifts.WhisperRepository
import com.aktawind.monnoel.core.domain.journal.JournalRepository
import com.aktawind.monnoel.core.domain.meals.MealRepository
import com.aktawind.monnoel.core.domain.repository.EditionRepository
import com.aktawind.monnoel.core.domain.repository.GiftCategoryRepository
import com.aktawind.monnoel.core.domain.repository.GiftIdeaRepository
import com.aktawind.monnoel.core.domain.repository.LinkPreviewRepository
import com.aktawind.monnoel.core.domain.repository.PersonRepository
import com.aktawind.monnoel.core.domain.repository.PlannedGiftRepository
import com.aktawind.monnoel.core.domain.repository.UserPreferencesRepository
import com.aktawind.monnoel.core.domain.tasks.TaskRepository
import com.aktawind.monnoel.core.domain.traditions.CraftRepository
import com.aktawind.monnoel.core.domain.traditions.TraditionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
abstract class DataBindsModule {
    @Binds
    abstract fun bindEditionRepository(impl: RoomEditionRepository): EditionRepository

    @Binds
    @Singleton
    abstract fun bindPreferences(impl: DataStoreUserPreferences): UserPreferencesRepository

    @Binds
    abstract fun bindPersons(impl: RoomPersonRepository): PersonRepository

    @Binds
    abstract fun bindCategories(impl: RoomGiftCategoryRepository): GiftCategoryRepository

    @Binds
    abstract fun bindIdeas(impl: RoomGiftIdeaRepository): GiftIdeaRepository

    @Binds
    abstract fun bindGifts(impl: RoomPlannedGiftRepository): PlannedGiftRepository

    @Binds
    abstract fun bindLinkPreviews(impl: HttpLinkPreviewRepository): LinkPreviewRepository

    @Binds
    abstract fun bindAdvent(impl: RoomAdventRepository): AdventRepository

    @Binds
    abstract fun bindCooking(impl: RoomCookingRepository): CookingRepository

    @Binds
    abstract fun bindMeals(impl: RoomMealRepository): MealRepository

    @Binds
    abstract fun bindExpenses(impl: RoomExpenseRepository): ExpenseRepository

    @Binds
    abstract fun bindWhispers(impl: RoomWhisperRepository): WhisperRepository

    @Binds
    abstract fun bindIdeaRequests(impl: RoomIdeaRequestRepository): IdeaRequestRepository

    @Binds
    abstract fun bindTraditions(impl: RoomTraditionRepository): TraditionRepository

    @Binds
    abstract fun bindSpecialDates(impl: RoomSpecialDateRepository): SpecialDateRepository

    @Binds
    abstract fun bindCrafts(impl: RoomCraftRepository): CraftRepository

    @Binds
    abstract fun bindJournal(impl: RoomJournalRepository): JournalRepository

    @Binds
    abstract fun bindTasks(impl: RoomTaskRepository): TaskRepository

    @Binds
    abstract fun bindTime(impl: SystemTimeProvider): TimeProvider

    @Binds
    abstract fun bindIds(impl: UuidGenerator): IdGenerator
}

@Module
@InstallIn(SingletonComponent::class)
object DataProvidesModule {
    @Provides
    @Singleton
    fun providePreferencesStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create { context.preferencesDataStoreFile("user_preferences") }

    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
