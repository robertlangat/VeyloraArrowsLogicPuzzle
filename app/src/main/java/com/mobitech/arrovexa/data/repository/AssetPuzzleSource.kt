package com.mobitech.arrovexa.data.repository

import android.content.Context
import android.util.LruCache
import com.mobitech.arrovexa.domain.repositories.PuzzleSource
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.game.generator.PuzzleGenerator
import com.mobitech.arrovexa.game.levels.HandcraftedLevels
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.game.levels.LevelCodec
import com.mobitech.arrovexa.game.levels.ModePuzzles
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Classic levels 1..1000 come from the pre-generated, solver-validated pack shipped in assets.
 * Later levels and all other modes are generated deterministically from their seeds on a
 * background dispatcher. Decoded puzzles are cached.
 */
@Singleton
class AssetPuzzleSource @Inject constructor(@ApplicationContext private val context: Context) : PuzzleSource {
    private val generator = PuzzleGenerator()
    private val cache = LruCache<String, Puzzle>(24)
    private val packLock = Mutex()
    @Volatile private var packLines: List<String>? = null

    private suspend fun pack(): List<String> = packLines ?: packLock.withLock {
        packLines ?: withContext(Dispatchers.IO) {
            context.assets.open(PACK_PATH).bufferedReader().useLines { seq ->
                seq.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toList()
            }
        }.also { packLines = it }
    }

    private suspend fun cached(key: String, build: suspend () -> Puzzle): Puzzle {
        cache.get(key)?.let { return it }
        val p = build()
        cache.put(key, p)
        return p
    }

    override suspend fun classic(level: Int): Puzzle = cached(LevelCatalog.key(level)) {
        val lines = pack()
        if (level in 1..lines.size) {
            withContext(Dispatchers.Default) { LevelCodec.decode(lines[level - 1]) }
        } else {
            withContext(Dispatchers.Default) { LevelCatalog.generate(level, generator) }
        }
    }

    override suspend fun daily(epochDay: Long): Puzzle = cached("daily:$epochDay") {
        withContext(Dispatchers.Default) { ModePuzzles.daily(epochDay, generator) }
    }

    override suspend fun relax(index: Int): Puzzle = cached("relax:$index") {
        withContext(Dispatchers.Default) { ModePuzzles.relax(index, generator) }
    }

    override suspend fun expert(index: Int): Puzzle = cached("expert:$index") {
        withContext(Dispatchers.Default) { ModePuzzles.expert(index, generator) }
    }

    override suspend fun endless(runSeed: Long, step: Int): Puzzle = cached("endless:$runSeed:$step") {
        withContext(Dispatchers.Default) { ModePuzzles.endless(runSeed, step, generator) }
    }

    override suspend fun tutorial(): Puzzle = HandcraftedLevels.tutorial

    companion object {
        const val PACK_PATH = "levels/classic_v1.txt"
    }
}
