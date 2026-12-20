package com.mobitech.arrovexa.ui.levels

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.domain.models.color
import com.mobitech.arrovexa.domain.models.labelRes
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.monetization.admob.AdsManager
import com.mobitech.arrovexa.monetization.admob.BannerAd
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.BrandGradient
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.components.StarsRow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LevelSelectViewModel @Inject constructor(repo: GameRepository, val ads: AdsManager) : ViewModel() {
    /** level -> stars for every completed level. */
    val stars: StateFlow<Map<Int, Int>> = repo.levelProgress.map { list -> list.associate { it.level to it.stars } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val current: StateFlow<Int> = repo.highestCompletedLevel.map { it + 1 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1)
}

/** Grid position of a level, counting one header row per chapter. */
private fun gridIndexOf(level: Int): Int {
    val chapter = LevelCatalog.chapterOf(level)
    return (chapter - 1) * (LevelCatalog.LEVELS_PER_CHAPTER + 1) + 1 + (level - 1) % LevelCatalog.LEVELS_PER_CHAPTER
}

@Composable
fun LevelSelectScreen(onBack: () -> Unit, onPlay: (Int) -> Unit, vm: LevelSelectViewModel = hiltViewModel()) {
    val stars by vm.stars.collectAsStateWithLifecycle()
    val current by vm.current.collectAsStateWithLifecycle()
    val gridState = rememberLazyGridState()
    val chipsState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val totalLevels = maxOf(LevelCatalog.INITIAL_LEVELS, ((current - 1) / LevelCatalog.LEVELS_PER_CHAPTER + 1) * LevelCatalog.LEVELS_PER_CHAPTER)
    val chapters = totalLevels / LevelCatalog.LEVELS_PER_CHAPTER
    var selectedChapter by remember { mutableIntStateOf(LevelCatalog.chapterOf(current)) }

    LaunchedEffect(Unit) {
        val target = current.coerceAtMost(totalLevels)
        gridState.scrollToItem((gridIndexOf(target) - 6).coerceAtLeast(0))
        chipsState.scrollToItem((LevelCatalog.chapterOf(target) - 2).coerceAtLeast(0))
    }

    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(R.string.level_select), onBack)
            LazyRow(
                state = chipsState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items((1..chapters).toList()) { c ->
                    FilterChip(
                        selected = c == selectedChapter,
                        onClick = {
                            selectedChapter = c
                            scope.launch { gridState.animateScrollToItem((c - 1) * (LevelCatalog.LEVELS_PER_CHAPTER + 1)) }
                        },
                        label = { Text(stringResource(R.string.chapter_n, c)) },
                    )
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(64.dp),
                state = gridState,
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (c in 1..chapters) {
                    val range = LevelCatalog.chapterRange(c)
                    item(key = "h$c", span = { GridItemSpan(maxLineSpan) }) {
                        val diff = LevelCatalog.difficultyFor(range.first)
                        val done = range.count { it in stars }
                        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.chapter_n, c), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(8.dp))
                            Box(Modifier.size(8.dp).clip(RoundedCornerShape(50)).background(diff.color()))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(diff.labelRes()), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.weight(1f))
                            Text("$done/${range.count()}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    items(range.count(), key = { range.first + it }) { i ->
                        val level = range.first + i
                        LevelCell(level, stars[level], unlocked = level <= current, isCurrent = level == current) { onPlay(level) }
                    }
                }
            }
            BannerAd(vm.ads)
        }
    }
}

@Composable
private fun LevelCell(level: Int, stars: Int?, unlocked: Boolean, isCurrent: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val desc = when {
        !unlocked -> stringResource(R.string.level_locked, level)
        stars != null -> stringResource(R.string.level_stars, level, stars)
        else -> stringResource(R.string.level_n, level)
    }
    Column(
        Modifier
            .aspectRatio(0.82f)
            .clip(shape)
            .then(
                when {
                    isCurrent -> Modifier.background(BrandGradient)
                    stars != null -> Modifier.background(MaterialTheme.colorScheme.surface)
                    else -> Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
                },
            )
            .then(if (isCurrent) Modifier else Modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), shape))
            .clickable(enabled = unlocked, onClick = onClick)
            .semantics { contentDescription = desc }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!unlocked) {
            Icon(Icons.Filled.Lock, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
            Text("$level", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        } else {
            Text(
                "$level",
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            StarsRow(stars ?: 0, size = 12.dp)
        }
    }
}
