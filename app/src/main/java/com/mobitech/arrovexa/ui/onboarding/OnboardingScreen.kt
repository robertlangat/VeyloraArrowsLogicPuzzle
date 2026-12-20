package com.mobitech.arrovexa.ui.onboarding

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.audio.AudioManager
import com.mobitech.arrovexa.audio.Haptic
import com.mobitech.arrovexa.audio.Sfx
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.domain.models.Settings
import com.mobitech.arrovexa.game.animation.BoardAnimator
import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.PuzzleSession
import com.mobitech.arrovexa.game.engine.SessionRules
import com.mobitech.arrovexa.game.engine.SessionStatus
import com.mobitech.arrovexa.game.engine.TapOutcome
import com.mobitech.arrovexa.game.levels.HandcraftedLevels
import com.mobitech.arrovexa.game.renderer.BoardView
import com.mobitech.arrovexa.game.renderer.BoardViewport
import com.mobitech.arrovexa.ui.components.LogoMark
import com.mobitech.arrovexa.ui.components.PrimaryButton
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.theme.LocalDarkTheme
import com.mobitech.arrovexa.ui.themes.ThemeCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.floor

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val prefs: PreferencesStore, val audio: AudioManager) : ViewModel() {
    val settings: StateFlow<Settings> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    fun finish(done: () -> Unit) = viewModelScope.launch {
        prefs.setTutorialDone(true)
        done()
    }
}

private val Steps = listOf(
    R.string.onboarding_1 to R.string.onboarding_1_body,
    R.string.onboarding_2 to R.string.onboarding_2_body,
    R.string.onboarding_3 to R.string.onboarding_3_body,
    R.string.onboarding_4 to R.string.onboarding_4_body,
    R.string.onboarding_5 to R.string.onboarding_5_body,
)

/**
 * Five short explanations followed by a real, tiny puzzle the player must clear.
 * The practice board uses the actual game engine, so blocked taps behave exactly like in play.
 */
@Composable
fun OnboardingScreen(onDone: () -> Unit, vm: OnboardingViewModel = hiltViewModel()) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    var step by rememberSaveable { mutableIntStateOf(0) }
    ScreenBackground {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (i in 0..Steps.size) {
                        Box(
                            Modifier
                                .size(width = if (i == step) 22.dp else 8.dp, height = 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (i <= step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        )
                    }
                }
                TextButton(onClick = { vm.finish(onDone) }) { Text(stringResource(R.string.skip)) }
            }
            AnimatedContent(step, label = "onboarding", modifier = Modifier.weight(1f)) { s ->
                if (s < Steps.size) {
                    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        LogoMark(Modifier.size(110.dp))
                        Spacer(Modifier.height(28.dp))
                        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) {
                            Text("${s + 1}", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(Steps[s].first), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            stringResource(Steps[s].second),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    PracticeBoard(settings, vm) { vm.finish(onDone) }
                }
            }
            if (step < Steps.size) {
                PrimaryButton(
                    stringResource(if (step == Steps.size - 1) R.string.try_it else R.string.next),
                    { vm.audio.play(Sfx.CLICK); step++ },
                    Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun PracticeBoard(settings: Settings, vm: OnboardingViewModel, onFinished: () -> Unit) {
    val scope = rememberCoroutineScope()
    val animator = remember { BoardAnimator(scope) }
    val viewport = remember { BoardViewport() }
    val puzzle = HandcraftedLevels.tutorial
    val session = remember { PuzzleSession(puzzle, SessionRules.RELAX) }
    var removed by remember { mutableStateOf(emptySet<Int>()) }
    var feedback by remember { mutableIntStateOf(R.string.tutorial_prompt) }
    var won by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animator.reset(settings.reducedMotion) }
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.tutorial_title), style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(feedback), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp)) {
            BoardView(
                puzzle = puzzle,
                removed = removed,
                animator = animator,
                palette = ThemeCatalog.palette(settings.selectedTheme, LocalDarkTheme.current),
                arrowOverride = settings.arrowColor.color,
                hintArrow = if (!won && feedback == R.string.tutorial_blocked) session.suggestHint() else null,
                guideLines = true,
                viewport = viewport,
                interactive = !won,
                onTap = { x, y ->
                    val id = session.arrowIdAt(Cell(floor(x).toInt(), floor(y).toInt())) ?: return@BoardView
                    when (val out = session.tap(id)) {
                        is TapOutcome.Escaped -> {
                            vm.audio.play(Sfx.ESCAPE)
                            vm.audio.vibrate(Haptic.LIGHT)
                            animator.escape(puzzle.arrows[id], puzzle.board, settings.reducedMotion)
                            removed = session.removed.toSet()
                            feedback = if (session.status == SessionStatus.WON) R.string.tutorial_done else R.string.tutorial_good
                            won = session.status == SessionStatus.WON
                            if (won) vm.audio.play(Sfx.LEVEL_COMPLETE)
                        }
                        is TapOutcome.Blocked -> {
                            vm.audio.play(Sfx.BLOCKED)
                            vm.audio.vibrate(Haptic.HEAVY)
                            animator.blocked(puzzle.arrows[id], out.freeSteps, out.blockerId, settings.reducedMotion)
                            feedback = R.string.tutorial_blocked
                        }
                        TapOutcome.Ignored -> Unit
                    }
                },
            )
        }
        if (won) {
            PrimaryButton(stringResource(R.string.start_playing), onFinished, Modifier.fillMaxWidth())
        } else {
            Spacer(Modifier.height(60.dp))
        }
        Spacer(Modifier.width(1.dp))
    }
}
