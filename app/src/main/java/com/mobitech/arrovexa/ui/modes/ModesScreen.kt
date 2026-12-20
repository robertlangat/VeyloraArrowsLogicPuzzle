package com.mobitech.arrovexa.ui.modes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.data.entities.ModeStatsEntity
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.GradientBadge
import com.mobitech.arrovexa.ui.components.MenuCard
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.gameplay.GameViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class ModesUi(
    val currentLevel: Int = 1,
    val stats: Map<String, ModeStatsEntity> = emptyMap(),
    val dailyDone: Int = 0,
)

@HiltViewModel
class ModesViewModel @Inject constructor(repo: GameRepository) : ViewModel() {
    val ui: StateFlow<ModesUi> = combine(repo.highestCompletedLevel, repo.modeStats, repo.dailyChallenges) { h, s, d ->
        ModesUi(h + 1, s.associateBy { it.mode }, d.size)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, ModesUi())
}

@Composable
fun ModesScreen(
    onBack: () -> Unit,
    onPlay: (GameMode, Long) -> Unit,
    onDaily: () -> Unit,
    vm: ModesViewModel = hiltViewModel(),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(R.string.game_modes), onBack)
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ModeCard(
                    title = stringResource(R.string.mode_classic),
                    body = stringResource(R.string.mode_classic_desc),
                    record = stringResource(R.string.level_n, ui.currentLevel),
                    colors = listOf(Color(0xFF4263EB), Color(0xFF5C7CFA)),
                    icon = R.drawable.ic_grid,
                ) { onPlay(GameMode.CLASSIC, ui.currentLevel.toLong()) }
                ModeCard(
                    title = stringResource(R.string.mode_daily),
                    body = stringResource(R.string.mode_daily_desc),
                    record = stringResource(R.string.daily_completed_count, ui.dailyDone),
                    colors = listOf(Color(0xFF7950F2), Color(0xFF9775FA)),
                    icon = R.drawable.ic_gift,
                ) { onDaily() }
                val relax = ui.stats[GameMode.RELAX.name]
                ModeCard(
                    title = stringResource(R.string.mode_relax),
                    body = stringResource(R.string.mode_relax_desc),
                    record = stringResource(R.string.puzzles_completed, relax?.completed ?: 0),
                    colors = listOf(Color(0xFF12B886), Color(0xFF38D9A9)),
                    icon = R.drawable.ic_infinity,
                ) { onPlay(GameMode.RELAX, -1) }
                val expert = ui.stats[GameMode.EXPERT.name]
                ModeCard(
                    title = stringResource(R.string.mode_expert),
                    body = stringResource(R.string.mode_expert_desc),
                    record = stringResource(R.string.puzzles_completed, expert?.completed ?: 0),
                    colors = listOf(Color(0xFFF76707), Color(0xFFFFA94D)),
                    icon = R.drawable.ic_trophy,
                ) { onPlay(GameMode.EXPERT, -1) }
                val endless = ui.stats[GameMode.ENDLESS.name]
                ModeCard(
                    title = stringResource(R.string.mode_endless),
                    body = stringResource(R.string.mode_endless_desc),
                    record = stringResource(R.string.endless_best, endless?.best ?: 0),
                    colors = listOf(Color(0xFFE03131), Color(0xFFFF6B6B)),
                    icon = R.drawable.ic_modes,
                    secondaryAction = if ((endless?.runSeed ?: 0L) != 0L && (endless?.currentRun ?: 0) > 0) {
                        stringResource(R.string.new_run) to { onPlay(GameMode.ENDLESS, GameViewModel.NEW_RUN) }
                    } else {
                        null
                    },
                ) { onPlay(GameMode.ENDLESS, GameViewModel.CONTINUE_RUN) }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun ModeCard(
    title: String,
    body: String,
    record: String,
    colors: List<Color>,
    icon: Int,
    secondaryAction: Pair<String, () -> Unit>? = null,
    onClick: () -> Unit,
) {
    MenuCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(colors)),
                contentAlignment = Alignment.Center,
            ) { Icon(painterResource(icon), null, tint = Color.White, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GradientBadge(record, color = colors.first())
                    if (secondaryAction != null) {
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = secondaryAction.second) { Text(secondaryAction.first) }
                    }
                }
            }
        }
    }
}
