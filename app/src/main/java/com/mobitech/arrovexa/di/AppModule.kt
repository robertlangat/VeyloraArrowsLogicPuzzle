package com.mobitech.arrovexa.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mobitech.arrovexa.data.database.ArrovexaDatabase
import com.mobitech.arrovexa.data.preferences.arrovexaDataStore
import com.mobitech.arrovexa.data.repository.AssetPuzzleSource
import com.mobitech.arrovexa.data.repository.RoomGameRepository
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.repositories.PuzzleSource
import com.mobitech.arrovexa.game.rules.Economy
import com.mobitech.arrovexa.utils.SystemTimeProvider
import com.mobitech.arrovexa.utils.TimeProvider
import dagger.Binds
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
    fun database(@ApplicationContext context: Context): ArrovexaDatabase =
        Room.databaseBuilder(context, ArrovexaDatabase::class.java, ArrovexaDatabase.NAME)
            .addCallback(object : RoomDatabase.Callback() {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        "INSERT OR IGNORE INTO wallet (id, coins, hints, undos, extraLives, lifetimeCoins) " +
                            "VALUES (0, ${Economy.STARTING_COINS}, ${Economy.STARTING_HINTS}, ${Economy.STARTING_UNDOS}, 0, 0)",
                    )
                }
            })
            .build()
}

@Module
@InstallIn(SingletonComponent::class)
object PreferencesModule {
    @Provides
    @Singleton
    fun dataStore(@ApplicationContext context: Context): DataStore<Preferences> = context.arrovexaDataStore
}

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds
    @Singleton
    abstract fun gameRepository(impl: RoomGameRepository): GameRepository

    @Binds
    @Singleton
    abstract fun puzzleSource(impl: AssetPuzzleSource): PuzzleSource

    @Binds
    @Singleton
    abstract fun timeProvider(impl: SystemTimeProvider): TimeProvider
}
