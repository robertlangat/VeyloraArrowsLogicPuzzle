package com.mobitech.arrovexa.ui.gameplay

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.usecases.CompletionResult
import com.mobitech.arrovexa.game.rules.Economy
import com.mobitech.arrovexa.ui.achievements.AchievementStrings
import com.mobitech.arrovexa.ui.components.PrimaryButton
import com.mobitech.arrovexa.ui.components.SecondaryButton
import com.mobitech.arrovexa.ui.components.StarsRow
import com.mobitech.arrovexa.ui.theme.Brand

@Composable
private fun Scrim(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier, icon: Int? = null) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(vertical = 12.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(painterResource(icon), null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(4.dp))
                }
                Text(value, style = MaterialTheme.typography.titleLarge)
            }
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun LevelCompleteOverlay(
    mode: GameMode,
    title: String,
    result: CompletionResult,
    coinsDoubled: Boolean,
    canDouble: Boolean,
    reducedMotion: Boolean,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    onDouble: () -> Unit,
) {
    val pop = remember { Animatable(if (reducedMotion) 1f else 0.6f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow)) }
    val doubledBase = result.coins - result.chapterBonus - (if (result.monthlyTrophy) 500 else 0)
    val totalCoins = result.coins + if (coinsDoubled) doubledBase else 0
    var target by remember { mutableIntStateOf(0) }
    LaunchedEffect(totalCoins) { target = totalCoins }
    val shownCoins by animateIntAsState(target, tween(if (reducedMotion) 0 else 900), label = "coins")
    val headline = when (mode) {
        GameMode.DAILY -> R.string.complete_daily
        GameMode.ENDLESS -> R.string.complete_endless
        else -> when (result.stars) {
            3 -> R.string.complete_perfect
            2 -> R.string.complete_great
            else -> R.string.complete_good
        }
    }
    Scrim {
        Surface(
            Modifier
                .padding(24.dp)
                .widthIn(max = 440.dp)
                .scale(pop.value),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
        ) {
            Column(
                Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(headline), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(16.dp))
                if (mode != GameMode.RELAX) StarsRow(result.stars, size = 52.dp, animated = !reducedMotion)
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(stringResource(R.string.coins_earned), "+$shownCoins", Modifier.weight(1f), R.drawable.ic_coin)
                    StatTile(stringResource(R.string.accuracy), "${result.accuracy}%", Modifier.weight(1f))
                }
                if (!result.firstClear && mode == GameMode.CLASSIC) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.replay_no_coins), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                if (result.boosted) Bonus(stringResource(R.string.coin_boost_applied))
                if (result.chapterBonus > 0) Bonus(stringResource(R.string.chapter_bonus, result.chapterBonus))
                if (result.bonusHints > 0) Bonus(stringResource(R.string.bonus_hints, result.bonusHints))
                if (result.monthlyTrophy) Bonus(stringResource(R.string.monthly_trophy_earned))
                result.newAchievements.forEach { Bonus(stringResource(R.string.achievement_named, stringResource(AchievementStrings.title(it.id)))) }
                Spacer(Modifier.height(20.dp))
                val nextLabel = when (mode) {
                    GameMode.DAILY -> R.string.back_to_calendar
                    GameMode.CLASSIC -> R.string.next_level
                    else -> R.string.next_puzzle
                }
                PrimaryButton(stringResource(nextLabel), onNext, Modifier.fillMaxWidth(), leading = {
                    Icon(Icons.Filled.PlayArrow, null, tint = Color.White)
                })
                if (canDouble) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        stringResource(R.string.double_coins_ad),
                        onDouble,
                        Modifier.fillMaxWidth(),
                        icon = R.drawable.ic_coin,
                        container = Brand.HintGold.copy(alpha = 0.18f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton(stringResource(R.string.replay), onReplay, Modifier.weight(1f), vector = Icons.Filled.Refresh)
                    SecondaryButton(stringResource(R.string.home), onHome, Modifier.weight(1f), vector = Icons.Filled.Home)
                }
            }
        }
    }
}

@Composable
private fun Bonus(text: String) {
    Spacer(Modifier.height(8.dp))
    Surface(shape = RoundedCornerShape(12.dp), color = Brand.SuccessGreen.copy(alpha = 0.14f)) {
        Text(text, Modifier.padding(horizontal = 12.dp, vertical = 6.dp), color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

private val EncouragingMessages = listOf(
    R.string.fail_almost,
    R.string.fail_try_again,
    R.string.fail_every_puzzle,
    R.string.fail_think_ahead,
)

@Composable
fun LevelFailedOverlay(
    mode: GameMode,
    remaining: Int,
    extraLives: Int,
    coins: Int,
    rewardedReady: Boolean,
    onRetry: () -> Unit,
    onContinue: () -> Unit,
    onWatchAd: () -> Unit,
    onHome: () -> Unit,
) {
    val message = remember { EncouragingMessages.random() }
    Scrim {
        Surface(
            Modifier.padding(24.dp).widthIn(max = 440.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 16.dp,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(painterResource(R.drawable.ic_heart), null, tint = Brand.ErrorRed.copy(alpha = 0.85f), modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(8.dp))
                Text(stringResource(message), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.arrows_left, remaining), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (mode == GameMode.ENDLESS) {
                    Text(stringResource(R.string.endless_run_over), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(20.dp))
                PrimaryButton(
                    stringResource(if (mode == GameMode.ENDLESS) R.string.new_run else R.string.try_again),
                    onRetry,
                    Modifier.fillMaxWidth(),
                    leading = { Icon(Icons.Filled.Refresh, null, tint = Color.White) },
                )
                Spacer(Modifier.height(10.dp))
                val continueLabel = if (extraLives > 0) {
                    stringResource(R.string.continue_with_life_owned, extraLives)
                } else {
                    stringResource(R.string.continue_with_life_coins, Economy.PRICE_EXTRA_LIFE)
                }
                SecondaryButton(
                    continueLabel,
                    onContinue,
                    Modifier.fillMaxWidth(),
                    icon = R.drawable.ic_heart,
                    enabled = extraLives > 0 || coins >= Economy.PRICE_EXTRA_LIFE,
                )
                if (rewardedReady) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(stringResource(R.string.continue_with_ad), onWatchAd, Modifier.fillMaxWidth(), vector = Icons.Filled.PlayArrow)
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onHome) { Text(stringResource(R.string.return_home)) }
            }
        }
    }
}

@Composable
fun OutOfStockDialog(
    kind: OutOfStock,
    coins: Int,
    rewardedReady: Boolean,
    onBuy: () -> Unit,
    onWatchAd: () -> Unit,
    onShop: () -> Unit,
    onDismiss: () -> Unit,
) {
    val price = if (kind == OutOfStock.HINTS) Economy.PRICE_HINT else Economy.PRICE_UNDO
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(painterResource(if (kind == OutOfStock.HINTS) R.drawable.ic_hint else R.drawable.ic_undo), null) },
        title = { Text(stringResource(if (kind == OutOfStock.HINTS) R.string.out_of_hints else R.string.out_of_undos)) },
        text = {
            Column {
                Text(stringResource(R.string.out_of_stock_body))
                Spacer(Modifier.height(12.dp))
                SecondaryButton(
                    stringResource(R.string.buy_for_coins, price),
                    onBuy,
                    Modifier.fillMaxWidth(),
                    icon = R.drawable.ic_coin,
                    enabled = coins >= price,
                )
                if (kind == OutOfStock.HINTS && rewardedReady) {
                    Spacer(Modifier.height(8.dp))
                    SecondaryButton(stringResource(R.string.watch_ad_hints, Economy.AD_HINTS), onWatchAd, Modifier.fillMaxWidth(), vector = Icons.Filled.PlayArrow)
                }
            }
        },
        confirmButton = { TextButton(onClick = onShop) { Text(stringResource(R.string.open_shop)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
