package com.mobitech.arrovexa

import android.content.Context
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mobitech.arrovexa.audio.AudioManager
import com.mobitech.arrovexa.data.database.ArrovexaDatabase
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.data.repository.RoomGameRepository
import com.mobitech.arrovexa.domain.usecases.AchievementNotifier
import com.mobitech.arrovexa.domain.usecases.CompletePuzzleUseCase
import com.mobitech.arrovexa.domain.usecases.DailyLoginUseCase
import com.mobitech.arrovexa.utils.TimeProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import java.io.File

class FakeTime(var nowMs: Long = 1_750_000_000_000L, var day: Long = 20_300L) : TimeProvider {
    override fun now(): Long = nowMs
    override fun today(): Long = day
}

/** Real repositories over an in-memory database and a temporary DataStore file. */
class TestEnv {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    val context: Context = ApplicationProvider.getApplicationContext()
    val db: ArrovexaDatabase = Room.inMemoryDatabaseBuilder(context, ArrovexaDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val file = File.createTempFile("prefs", ".preferences_pb").also { it.delete() }
    val prefs = PreferencesStore(PreferenceDataStoreFactory.create(scope = scope) { file })
    val time = FakeTime()
    val repo = RoomGameRepository(db, prefs, time)
    val audio = AudioManager(context)
    val achievements = AchievementNotifier(repo, audio)
    val complete = CompletePuzzleUseCase(repo, prefs, achievements, time)
    val login = DailyLoginUseCase(prefs, repo, achievements, time)

    fun close() {
        db.close()
        scope.cancel()
        file.delete()
    }
}
