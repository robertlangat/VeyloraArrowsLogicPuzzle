package com.mobitech.arrovexa.ui.shop

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.audio.AudioManager
import com.mobitech.arrovexa.audio.Sfx
import com.mobitech.arrovexa.data.preferences.MetaState
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.domain.models.Wallet
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.repositories.Reward
import com.mobitech.arrovexa.game.rules.Economy
import com.mobitech.arrovexa.monetization.admob.AdsManager
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.BalanceChip
import com.mobitech.arrovexa.ui.components.FloatingMessage
import com.mobitech.arrovexa.ui.components.MenuCard
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.components.SectionTitle
import com.mobitech.arrovexa.ui.theme.Brand
import com.mobitech.arrovexa.utils.TimeProvider
import com.mobitech.arrovexa.utils.findActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class ShopViewModel @Inject constructor(
    private val repo: GameRepository,
    private val prefs: PreferencesStore,
    private val audio: AudioManager,
    private val time: TimeProvider,
    val ads: AdsManager,
) : ViewModel() {
    val wallet: StateFlow<Wallet> = repo.wallet.stateIn(viewModelScope, SharingStarted.Eagerly, Wallet())
    val meta: StateFlow<MetaState> = prefs.meta.stateIn(viewModelScope, SharingStarted.Eagerly, MetaState())
    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message.asStateFlow()
    fun now() = time.now()

    fun buy(item: ShopItem) = viewModelScope.launch {
        val ok = repo.purchase("shop:${item.name.lowercase()}", item.price, hints = item.hints, undos = item.undos, lives = item.lives)
        if (ok) audio.play(Sfx.COIN)
        flash(if (ok) R.string.purchase_done else R.string.not_enough_coins)
    }

    fun watchAd(activity: android.app.Activity, placement: AdOffer) {
        val key = "ad:${placement.name.lowercase()}:${UUID.randomUUID()}"
        ads.showRewarded(activity, onReward = {
            viewModelScope.launch {
                when (placement) {
                    AdOffer.COINS -> repo.grant(Reward(key, "ad", coins = Economy.REWARDED_AD))
                    AdOffer.HINTS -> repo.grant(Reward(key, "ad", hints = Economy.AD_HINTS))
                    AdOffer.BOOST -> prefs.setCoinBoostUntil(time.now() + BOOST_MS)
                }
                audio.play(Sfx.COIN)
            }
        }) { earned -> if (!earned) viewModelScope.launch { flash(R.string.ad_unavailable) } }
    }

    private suspend fun flash(res: Int) {
        _message.value = res
        delay(2000)
        _message.value = null
    }

    companion object {
        const val BOOST_MS = 30 * 60 * 1000L
    }
}

enum class ShopItem(val title: Int, val price: Int, val hints: Int = 0, val undos: Int = 0, val lives: Int = 0, val icon: Int) {
    HINT(R.string.shop_hint, Economy.PRICE_HINT, hints = 1, icon = R.drawable.ic_hint),
    HINT_PACK(R.string.shop_hint_pack, Economy.PRICE_HINT_PACK_5, hints = 5, icon = R.drawable.ic_hint),
    UNDO(R.string.shop_undo, Economy.PRICE_UNDO, undos = 1, icon = R.drawable.ic_undo),
    EXTRA_LIFE(R.string.shop_extra_life, Economy.PRICE_EXTRA_LIFE, lives = 1, icon = R.drawable.ic_heart),
}

enum class AdOffer { COINS, HINTS, BOOST }

@Composable
fun ShopScreen(onBack: () -> Unit, onThemes: () -> Unit, vm: ShopViewModel = hiltViewModel()) {
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val meta by vm.meta.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    val rewardedReady by vm.ads.rewardedReady.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(R.string.shop), onBack) {
                BalanceChip(R.drawable.ic_coin, wallet.coins.toString(), Modifier.padding(end = 12.dp))
            }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BalanceChip(R.drawable.ic_hint, wallet.hints.toString(), tint = Brand.HintGold)
                    BalanceChip(R.drawable.ic_undo, wallet.undos.toString(), tint = MaterialTheme.colorScheme.primary)
                    BalanceChip(R.drawable.ic_heart, wallet.extraLives.toString(), tint = Brand.ErrorRed)
                }
                SectionTitle(stringResource(R.string.shop_items))
                ShopItem.entries.forEach { item ->
                    MenuCard(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val tint = when (item) {
                                ShopItem.EXTRA_LIFE -> Brand.ErrorRed
                                ShopItem.UNDO -> MaterialTheme.colorScheme.primary
                                else -> Brand.HintGold
                            }
                            Icon(painterResource(item.icon), null, tint = tint, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(14.dp))
                            Text(stringResource(item.title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Button(onClick = { vm.buy(item) }, enabled = wallet.coins >= item.price) {
                                Icon(painterResource(R.drawable.ic_coin), null, tint = Color.Unspecified, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("${item.price}")
                            }
                        }
                    }
                }
                MenuCard(Modifier.fillMaxWidth().padding(vertical = 5.dp), onClick = onThemes) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_palette), null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.themes), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(R.string.shop_themes_desc), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                SectionTitle(stringResource(R.string.free_rewards))
                val boostActive = meta.coinBoostUntil > vm.now()
                listOf(
                    Triple(AdOffer.COINS, stringResource(R.string.ad_free_coins, Economy.REWARDED_AD), R.drawable.ic_coin),
                    Triple(AdOffer.HINTS, stringResource(R.string.watch_ad_hints, Economy.AD_HINTS), R.drawable.ic_hint),
                    Triple(
                        AdOffer.BOOST,
                        stringResource(if (boostActive) R.string.ad_boost_active else R.string.ad_boost),
                        R.drawable.ic_gift,
                    ),
                ).forEach { (offer, label, icon) ->
                    MenuCard(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painterResource(icon),
                                null,
                                tint = if (icon == R.drawable.ic_coin) Color.Unspecified else Brand.HintGold,
                                modifier = Modifier.size(30.dp),
                            )
                            Spacer(Modifier.width(14.dp))
                            Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { activity?.let { vm.watchAd(it, offer) } },
                                enabled = rewardedReady && !(offer == AdOffer.BOOST && boostActive),
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.watch))
                            }
                        }
                    }
                }
                if (!rewardedReady) {
                    Text(
                        stringResource(R.string.ads_not_ready),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        FloatingMessage(message != null, message?.let { stringResource(it) } ?: "", Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp))
    }
}
