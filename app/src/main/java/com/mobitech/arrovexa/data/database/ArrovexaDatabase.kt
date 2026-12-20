package com.mobitech.arrovexa.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mobitech.arrovexa.data.dao.AchievementDao
import com.mobitech.arrovexa.data.dao.CounterDao
import com.mobitech.arrovexa.data.dao.DailyChallengeDao
import com.mobitech.arrovexa.data.dao.LevelProgressDao
import com.mobitech.arrovexa.data.dao.ModeStatsDao
import com.mobitech.arrovexa.data.dao.SavedGameDao
import com.mobitech.arrovexa.data.dao.ThemeDao
import com.mobitech.arrovexa.data.dao.WalletDao
import com.mobitech.arrovexa.data.entities.AchievementEntity
import com.mobitech.arrovexa.data.entities.CounterEntity
import com.mobitech.arrovexa.data.entities.DailyChallengeEntity
import com.mobitech.arrovexa.data.entities.LevelProgressEntity
import com.mobitech.arrovexa.data.entities.ModeStatsEntity
import com.mobitech.arrovexa.data.entities.RewardTransactionEntity
import com.mobitech.arrovexa.data.entities.SavedGameEntity
import com.mobitech.arrovexa.data.entities.UnlockedThemeEntity
import com.mobitech.arrovexa.data.entities.WalletEntity

@Database(
    entities = [
        LevelProgressEntity::class,
        DailyChallengeEntity::class,
        AchievementEntity::class,
        RewardTransactionEntity::class,
        WalletEntity::class,
        SavedGameEntity::class,
        UnlockedThemeEntity::class,
        ModeStatsEntity::class,
        CounterEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class ArrovexaDatabase : RoomDatabase() {
    abstract fun levelProgressDao(): LevelProgressDao
    abstract fun dailyChallengeDao(): DailyChallengeDao
    abstract fun achievementDao(): AchievementDao
    abstract fun walletDao(): WalletDao
    abstract fun savedGameDao(): SavedGameDao
    abstract fun themeDao(): ThemeDao
    abstract fun modeStatsDao(): ModeStatsDao
    abstract fun counterDao(): CounterDao

    companion object {
        const val NAME = "arrovexa.db"
    }
}
