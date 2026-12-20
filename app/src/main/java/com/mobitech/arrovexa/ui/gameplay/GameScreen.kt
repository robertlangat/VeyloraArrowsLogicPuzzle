package com.mobitech.arrovexa.ui.gameplay

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.models.color
import com.mobitech.arrovexa.domain.models.labelRes
import com.mobitech.arrovexa.domain.models.shapeLabelRes
import com.mobitech.arrovexa.game.animation.BoardAnimator
import com.mobitech.arrovexa.game.animation.BoardEvent
import com.mobitech.arrovexa.game.engine.SessionStatus
import com.mobitech.arrovexa.game.renderer.BoardView
import com.mobitech.arrovexa.game.renderer.BoardViewport
import com.mobitech.arrovexa.ui.components.ConfettiOverlay
import com.mobitech.arrovexa.ui.components.FloatingMessage
import com.mobitech.arrovexa.ui.components.GradientBadge
import com.mobitech.arrovexa.ui.components.HeartsRow
import com.mobitech.arrovexa.ui.components.ToolButton
import com.mobitech.arrovexa.ui.settings.SettingToggle
import com.mobitech.arrovexa.ui.theme.LocalDarkTheme
import com.mobitech.arrovexa.ui.themes.ThemeCatalog
import com.mobitech.arrovexa.utils.Dates
import com.mobitech.arrovexa.utils.findActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun gameTitle(mode: GameMode, arg: Long): String = when (mode) {
    GameMode.CLASSIC -> stringResource(R.string.level_n, arg.toInt())
    GameMode.DAILY -> Dates.date(arg).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    GameMode.RELAX -> stringResource(R.string.relax_n, arg.toInt())
    GameMode.EXPERT -> stringResource(R.string.expert_n, arg.toInt())
    GameMode.ENDLESS -> stringResource(R.string.endless_n, arg.toInt() + 1)
}

@Composable
fun GameScreen(
    onBack: () -> Unit,
    onNavigateNext: (mode: GameMode, arg: Long) -> Unit,
    onHome: () -> Unit,
    onShop: () -> Unit,
    vm: GameViewModel = hiltViewModel(),
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val rewardedReady by vm.ads.rewardedReady.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val animator = remember { BoardAnimator(scope) }
    val viewport = remember { BoardViewport() }
    val context = LocalContext.current
    val activity = context.findActivity()
    var showQuickSettings by rememberSaveable { mutableStateOf(false) }
    val currentState by rememberUpdatedState(state)
    val reducedMotion by rememberUpdatedState(settings.reducedMotion)

    LaunchedEffect(vm) {
        vm.events.collect { e ->
            val puzzle = currentState.puzzle ?: return@collect
            when (e) {
                is BoardEvent.Escaped -> animator.escape(puzzle.arrows[e.arrowId], puzzle.board, reducedMotion)
                is BoardEvent.Blocked -> animator.blocked(puzzle.arrows[e.arrowId], e.freeSteps, e.blockerId, reducedMotion)
                is BoardEvent.Restored -> animator.restore(e.arrowId)
                BoardEvent.Reset -> animator.reset(reducedMotion)
            }
        }
    }
    // The board animates in whenever a new puzzle is shown (independent of event timing).
    LaunchedEffect(state.puzzle?.key) {
        if (state.puzzle != null) animator.reset(reducedMotion)
    }
    LaunchedEffect(state.messageRes) {
        if (state.messageRes != null) {
            delay(2200)
            vm.dismissMessage()
        }
    }

    BackHandler(onBack = onBack)

    val palette = ThemeCatalog.palette(settings.selectedTheme, LocalDarkTheme.current)
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.backgroundAccent, palette.background, palette.background))),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // ---- top section ----
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back), tint = boardText(palette.isDark))
                }
                Column(Modifier.weight(1f)) {
                    Text(gameTitle(state.mode, state.arg), style = MaterialTheme.typography.titleLarge, color = boardText(palette.isDark), maxLines = 1)
                    val puzzle = state.puzzle
                    if (puzzle != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            GradientBadge(stringResource(puzzle.difficulty.labelRes()), color = puzzle.difficulty.color())
                            shapeLabelRes(puzzle.shape)?.let {
                                Spacer(Modifier.width(6.dp))
                                GradientBadge(stringResource(it), color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
                HeartsRow(state.lives, state.maxLives, state.unlimitedLives)
                IconButton(onClick = { showQuickSettings = true }) {
                    Icon(Icons.Filled.Settings, stringResource(R.string.settings), tint = boardText(palette.isDark))
                }
            }
            val progress by animateFloatAsState(state.progress, tween(400), label = "progress")
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = palette.dot.copy(alpha = 0.5f),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            if (state.mode == GameMode.ENDLESS) {
                Text(
                    stringResource(R.string.endless_best, state.bestRun),
                    style = MaterialTheme.typography.labelMedium,
                    color = boardText(palette.isDark).copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    textAlign = TextAlign.Center,
                )
            }

            // ---- centre: the board ----
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val puzzle = state.puzzle
                if (puzzle != null) {
                    BoardView(
                        puzzle = puzzle,
                        removed = state.removed,
                        animator = animator,
                        palette = palette,
                        arrowOverride = settings.arrowColor.color,
                        hintArrow = state.hintArrow,
                        guideLines = settings.guideLines,
                        viewport = viewport,
                        onTap = vm::onTap,
                        interactive = state.completion == null && !state.showFailed,
                        contentDescription = stringResource(R.string.board_description, state.remaining),
                    )
                }
                if (state.loading) CircularProgressIndicator()
                if (state.error) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(R.string.load_error), color = boardText(palette.isDark))
                        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                    }
                }
            }

            // ---- bottom section ----
            Text(
                stringResource(R.string.arrows_left, state.remaining),
                style = MaterialTheme.typography.labelLarge,
                color = boardText(palette.isDark).copy(alpha = 0.75f),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                val relax = state.mode == GameMode.RELAX
                ToolButton(
                    label = stringResource(R.string.hint),
                    icon = R.drawable.ic_hint,
                    badge = if (relax) "∞" else wallet.hints.toString(),
                    onClick = vm::onHint,
                    enabled = state.status == SessionStatus.PLAYING && state.hintArrow == null &&
                        (state.hintsLeftThisPuzzle == null || state.hintsLeftThisPuzzle!! > 0),
                    highlight = MaterialTheme.colorScheme.tertiary.takeIf { state.hintArrow != null },
                )
                ToolButton(
                    label = stringResource(R.string.undo),
                    icon = R.drawable.ic_undo,
                    badge = if (relax) "∞" else wallet.undos.toString(),
                    onClick = vm::onUndo,
                    enabled = state.canUndo,
                )
                ToolButton(label = stringResource(R.string.restart), vector = Icons.Filled.Refresh, onClick = vm::onRestart)
                ZoomResetButton(viewport) { scope.launch { viewport.reset() } }
            }
        }

        FloatingMessage(
            visible = state.messageRes != null,
            text = state.messageRes?.let { stringResource(it) } ?: "",
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 140.dp),
        )

        // ---- overlays ----
        val completion = state.completion
        AnimatedVisibility(completion != null, enter = fadeIn(tween(300)), exit = fadeOut()) {
            if (completion != null) {
                Box(Modifier.fillMaxSize()) {
                    LevelCompleteOverlay(
                        mode = state.mode,
                        title = gameTitle(state.mode, state.arg),
                        result = completion,
                        coinsDoubled = state.coinsDoubled,
                        canDouble = rewardedReady && !state.coinsDoubled &&
                            completion.coins - completion.chapterBonus - (if (completion.monthlyTrophy) 500 else 0) > 0,
                        reducedMotion = settings.reducedMotion,
                        onNext = {
                            vm.clickSound()
                            vm.leaveCompletion(activity) {
                                when (state.mode) {
                                    GameMode.ENDLESS -> vm.nextEndless()
                                    GameMode.DAILY -> onBack()
                                    else -> completion.nextArg?.let { onNavigateNext(state.mode, it) } ?: onBack()
                                }
                            }
                        },
                        onReplay = { vm.clickSound(); vm.leaveCompletion(activity) { vm.onRestart() } },
                        onHome = { vm.clickSound(); vm.leaveCompletion(activity) { onHome() } },
                        onDouble = { activity?.let { vm.watchAdToDoubleCoins(it) } },
                    )
                    ConfettiOverlay(trigger = completion, reducedMotion = settings.reducedMotion)
                }
            }
        }
        AnimatedVisibility(state.showFailed, enter = fadeIn(tween(250)), exit = fadeOut()) {
            LevelFailedOverlay(
                mode = state.mode,
                remaining = state.remaining,
                extraLives = wallet.extraLives,
                coins = wallet.coins,
                rewardedReady = rewardedReady,
                onRetry = vm::onRestart,
                onContinue = vm::continueWithLife,
                onWatchAd = { activity?.let { vm.watchAdForLife(it) } },
                onHome = onHome,
            )
        }

        state.outOfStock?.let { kind ->
            OutOfStockDialog(
                kind = kind,
                coins = wallet.coins,
                rewardedReady = rewardedReady,
                onBuy = { vm.buyAndUse(kind) },
                onWatchAd = { activity?.let { vm.watchAdForHints(it) } },
                onShop = { vm.dismissOutOfStock(); onShop() },
                onDismiss = vm::dismissOutOfStock,
            )
        }

        if (showQuickSettings) {
            AlertDialog(
                onDismissRequest = { showQuickSettings = false },
                confirmButton = { TextButton(onClick = { showQuickSettings = false }) { Text(stringResource(R.string.done)) } },
                title = { Text(stringResource(R.string.settings)) },
                text = {
                    Column {
                        SettingToggle(stringResource(R.string.settings_sound), settings.sound) { vm.setSound(it) }
                        SettingToggle(stringResource(R.string.settings_music), settings.music) { vm.setMusic(it) }
                        SettingToggle(stringResource(R.string.settings_vibration), settings.vibration) { vm.setVibration(it) }
                        SettingToggle(stringResource(R.string.settings_guide_lines), settings.guideLines) { vm.setGuideLines(it) }
                    }
                },
            )
        }
    }
}

private fun boardText(dark: Boolean) = if (dark) Color(0xFFF2F4F7) else Color(0xFF212529)

/** Reads the zoom level in its own scope so pinch gestures don't recompose the whole screen. */
@Composable
private fun ZoomResetButton(viewport: BoardViewport, onClick: () -> Unit) {
    ToolButton(
        label = stringResource(R.string.zoom_reset),
        icon = R.drawable.ic_zoom_reset,
        onClick = onClick,
        enabled = viewport.zoom > 1.01f,
    )
}
