package com.mobitech.arrovexa.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.audio.AudioManager
import com.mobitech.arrovexa.audio.MusicTrack
import com.mobitech.arrovexa.audio.Sfx
import com.mobitech.arrovexa.data.entities.SavedGameEntity
import com.mobitech.arrovexa.domain.models.GameMode
import com.mobitech.arrovexa.domain.models.LoginRewardState
import com.mobitech.arrovexa.domain.models.Wallet
import com.mobitech.arrovexa.domain.models.labelRes
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.usecases.DailyLoginUseCase
import com.mobitech.arrovexa.game.levels.LevelCatalog
import com.mobitech.arrovexa.game.rules.DailyLoginRules
import com.mobitech.arrovexa.game.rules.LoginReward
import com.mobitech.arrovexa.monetization.admob.AdsManager
import com.mobitech.arrovexa.monetization.admob.BannerAd
import com.mobitech.arrovexa.ui.components.BalanceChip
import com.mobitech.arrovexa.ui.components.BrandGradient
import com.mobitech.arrovexa.ui.components.LogoMark
import com.mobitech.arrovexa.ui.components.MenuCard
import com.mobitech.arrovexa.ui.components.PrimaryButton
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.components.SecondaryButton
import com.mobitech.arrovexa.ui.theme.Brand
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    repo: GameRepository,
    private val login: DailyLoginUseCase,
    private val audio: AudioManager,
    val ads: AdsManager,
) : ViewModel() {
    val wallet: StateFlow<Wallet> = repo.wallet.stateIn(viewModelScope, SharingStarted.Eagerly, Wallet())
    val currentLevel: StateFlow<Int> = repo.highestCompletedLevel.map { it + 1 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 1)
    val savedClassic: StateFlow<SavedGameEntity?> = repo.observeSavedGame(GameMode.CLASSIC)
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val loginState: StateFlow<LoginRewardState> = login.state
        .stateIn(viewModelScope, SharingStarted.Eagerly, LoginRewardState(null, 0, 0))

    private val _claimed = MutableStateFlow<LoginReward?>(null)
    val claimed: StateFlow<LoginReward?> = _claimed.asStateFlow()

    init {
        audio.setTrack(MusicTrack.MAIN)
    }

    fun claimLogin() = viewModelScope.launch {
        val r = login.claim()
        if (r != null) {
            audio.play(Sfx.DAILY_REWARD)
            _claimed.value = r
        }
    }

    fun click() = audio.play(Sfx.CLICK)
}

@Composable
fun HomeScreen(
    onPlay: (level: Int) -> Unit,
    onDaily: () -> Unit,
    onModes: () -> Unit,
    onLevels: () -> Unit,
    onAchievements: () -> Unit,
    onThemes: () -> Unit,
    onShop: () -> Unit,
    onSettings: () -> Unit,
    vm: HomeViewModel = hiltViewModel(),
) {
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val level by vm.currentLevel.collectAsStateWithLifecycle()
    val saved by vm.savedClassic.collectAsStateWithLifecycle()
    val login by vm.loginState.collectAsStateWithLifecycle()
    val claimed by vm.claimed.collectAsStateWithLifecycle()
    var showLogin by rememberSaveable { mutableStateOf(false) }

    val pulse = rememberInfiniteTransition(label = "play")
    val playScale by pulse.animateFloat(1f, 1.035f, infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse), label = "playScale")

    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            // top bar: balances and settings
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                BalanceChip(R.drawable.ic_coin, wallet.coins.toString(), onClick = { vm.click(); onShop() })
                Spacer(Modifier.width(8.dp))
                BalanceChip(R.drawable.ic_hint, wallet.hints.toString(), tint = Brand.HintGold, onClick = { vm.click(); onShop() })
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { vm.click(); showLogin = true }) {
                    Box {
                        Icon(painterResource(R.drawable.ic_gift), stringResource(R.string.daily_reward), tint = MaterialTheme.colorScheme.primary)
                        if (login.claimableDay != null) {
                            Box(Modifier.align(Alignment.TopEnd).size(9.dp).clip(RoundedCornerShape(50)).background(Brand.ErrorRed))
                        }
                    }
                }
                IconButton(onClick = { vm.click(); onSettings() }) {
                    Icon(Icons.Filled.Settings, stringResource(R.string.settings))
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(8.dp))
                LogoMark(Modifier.size(96.dp))
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.app_short_name), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onBackground)
                Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Spacer(Modifier.height(22.dp))

                // current level card + big play button
                val difficulty = LevelCatalog.difficultyFor(level)
                Text(
                    stringResource(R.string.level_n, level) + " · " + stringResource(difficulty.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                val continueLevel = saved?.arg?.toInt()
                PrimaryButton(
                    text = stringResource(R.string.play),
                    onClick = { vm.click(); onPlay(level) },
                    modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).scale(playScale),
                    height = 76.dp,
                    leading = { Icon(Icons.Filled.PlayArrow, null, tint = Color.White, modifier = Modifier.size(34.dp)) },
                )
                if (continueLevel != null && continueLevel != level) {
                    Spacer(Modifier.height(10.dp))
                    SecondaryButton(
                        stringResource(R.string.continue_level, continueLevel),
                        { vm.click(); onPlay(continueLevel) },
                        Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    )
                } else if (continueLevel != null) {
                    Text(stringResource(R.string.progress_saved), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
                Spacer(Modifier.height(20.dp))

                // daily challenge highlight
                MenuCard(Modifier.fillMaxWidth().widthIn(max = 420.dp), onClick = { vm.click(); onDaily() }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(BrandGradient),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Filled.DateRange, null, tint = Color.White) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.mode_daily), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.daily_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // grid of destinations
                val tiles = listOf(
                    Tile(R.string.game_modes, R.drawable.ic_modes, null, onModes),
                    Tile(R.string.level_select, R.drawable.ic_grid, null, onLevels),
                    Tile(R.string.achievements, R.drawable.ic_trophy, null, onAchievements),
                    Tile(R.string.themes, R.drawable.ic_palette, null, onThemes),
                    Tile(R.string.shop, null, Icons.Filled.ShoppingCart, onShop),
                    Tile(R.string.settings, null, Icons.Filled.Settings, onSettings),
                )
                tiles.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().widthIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { t -> HomeTile(t, Modifier.weight(1f)) { vm.click(); t.onClick() } }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Spacer(Modifier.height(12.dp))
            }
            BannerAd(vm.ads)
        }
    }

    if (showLogin) {
        LoginRewardDialog(
            state = login,
            claimed = claimed,
            onClaim = vm::claimLogin,
            onDismiss = { showLogin = false },
        )
    }
}

private data class Tile(val label: Int, val icon: Int?, val vector: ImageVector?, val onClick: () -> Unit)

@Composable
private fun HomeTile(t: Tile, modifier: Modifier, onClick: () -> Unit) {
    MenuCard(modifier.aspectRatio(1f), onClick = onClick, contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            if (t.icon != null) Icon(painterResource(t.icon), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            if (t.vector != null) Icon(t.vector, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(6.dp))
            BasicText(
                stringResource(t.label),
                style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center),
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 14.sp),
            )
        }
    }
}

@Composable
fun LoginRewardDialog(state: LoginRewardState, claimed: LoginReward?, onClaim: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.daily_reward)) },
        text = {
            Column {
                Text(stringResource(R.string.daily_reward_body), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                val highlight = state.claimableDay ?: state.lastClaimedDay
                DailyLoginRules.schedule.chunked(4).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { r ->
                            val done = state.claimableDay == null && r.day <= state.lastClaimedDay ||
                                state.claimableDay != null && r.day < state.claimableDay
                            val isToday = r.day == highlight
                            Surface(
                                Modifier
                                    .weight(1f)
                                    .then(if (isToday) Modifier.border(2.dp, Brand.HintGold, RoundedCornerShape(12.dp)) else Modifier),
                                shape = RoundedCornerShape(12.dp),
                                color = if (done) Brand.SuccessGreen.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(stringResource(R.string.day_n, r.day), style = MaterialTheme.typography.labelSmall)
                                    Icon(
                                        painterResource(if (r.coins > 0) R.drawable.ic_coin else R.drawable.ic_hint),
                                        null,
                                        tint = if (r.coins > 0) Color.Unspecified else Brand.HintGold,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        if (r.coins > 0) "${r.coins}" else "×${r.hints}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 12.sp,
                                    )
                                    if (r.special) Text("★", color = Brand.HintGold, fontSize = 11.sp)
                                }
                            }
                        }
                        if (row.size < 4) repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                    Spacer(Modifier.height(6.dp))
                }
                if (claimed != null) {
                    Text(
                        stringResource(R.string.daily_reward_claimed, claimed.day),
                        color = Brand.SuccessGreen,
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                Text(stringResource(R.string.login_streak, state.streak), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = {
            if (state.claimableDay != null) {
                TextButton(onClick = onClaim) { Text(stringResource(R.string.claim)) }
            } else {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.done)) }
            }
        },
        dismissButton = { if (state.claimableDay != null) TextButton(onClick = onDismiss) { Text(stringResource(R.string.later)) } },
    )
}
