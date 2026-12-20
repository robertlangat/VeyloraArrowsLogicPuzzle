package com.mobitech.arrovexa.ui.achievements

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.usecases.AchievementNotifier
import com.mobitech.arrovexa.game.rules.Achievements
import com.mobitech.arrovexa.game.rules.PlayerStats
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.MenuCard
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.theme.Brand
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AchievementsViewModel @Inject constructor(
    private val repo: GameRepository,
    private val notifier: AchievementNotifier,
) : ViewModel() {
    val unlocked: StateFlow<List<String>> = repo.unlockedAchievements.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    private val _stats = MutableStateFlow(PlayerStats())
    val stats: StateFlow<PlayerStats> = _stats.asStateFlow()

    fun refresh() = viewModelScope.launch {
        notifier.check()
        _stats.value = repo.playerStats()
    }
}

@Composable
fun AchievementsScreen(onBack: () -> Unit, vm: AchievementsViewModel = hiltViewModel()) {
    val unlocked by vm.unlocked.collectAsStateWithLifecycle()
    val stats by vm.stats.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { vm.refresh() }
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(R.string.achievements), onBack)
            Text(
                stringResource(R.string.achievements_progress, unlocked.size, Achievements.all.size),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val sorted = Achievements.all.sortedBy { if (it.id in unlocked) 0 else 1 }
                items(sorted, key = { it.id }) { a ->
                    val done = a.id in unlocked
                    MenuCard(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(if (done) Brand.HintGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(R.drawable.ic_trophy),
                                    null,
                                    tint = if (done) Brand.HintGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(26.dp).alpha(if (done) 1f else 0.5f),
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(AchievementStrings.title(a.id)), style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(AchievementStrings.description(a.id)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (!done) {
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { a.progressFraction(stats) },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                                        gapSize = 0.dp,
                                        drawStopIndicator = {},
                                    )
                                    Text(
                                        "${a.progress(stats).coerceAtMost(a.target)} / ${a.target}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
