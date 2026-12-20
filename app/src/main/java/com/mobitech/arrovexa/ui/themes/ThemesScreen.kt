package com.mobitech.arrovexa.ui.themes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.mobitech.arrovexa.data.preferences.PreferencesStore
import com.mobitech.arrovexa.domain.models.Settings
import com.mobitech.arrovexa.domain.models.Wallet
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.domain.usecases.AchievementNotifier
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.BalanceChip
import com.mobitech.arrovexa.ui.components.FloatingMessage
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.theme.Brand
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemesViewModel @Inject constructor(
    private val repo: GameRepository,
    private val prefs: PreferencesStore,
    private val notifier: AchievementNotifier,
    private val audio: AudioManager,
) : ViewModel() {
    val unlocked: StateFlow<List<String>> = repo.unlockedThemes.stateIn(viewModelScope, SharingStarted.Eagerly, listOf("classic", "midnight"))
    val settings: StateFlow<Settings> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val wallet: StateFlow<Wallet> = repo.wallet.stateIn(viewModelScope, SharingStarted.Eagerly, Wallet())
    private val _message = MutableStateFlow<Int?>(null)
    val message: StateFlow<Int?> = _message.asStateFlow()

    fun select(theme: GameTheme) = viewModelScope.launch {
        prefs.setSelectedTheme(theme.id)
        audio.play(Sfx.CLICK)
    }

    fun unlock(theme: GameTheme) = viewModelScope.launch {
        if (repo.unlockTheme(theme.id, theme.tier.price)) {
            prefs.setSelectedTheme(theme.id)
            audio.play(Sfx.COIN)
            notifier.check()
            flash(R.string.theme_unlocked)
        } else {
            flash(R.string.not_enough_coins)
        }
    }

    private suspend fun flash(res: Int) {
        _message.value = res
        delay(2000)
        _message.value = null
    }
}

@Composable
fun ThemesScreen(onBack: () -> Unit, vm: ThemesViewModel = hiltViewModel()) {
    val unlocked by vm.unlocked.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val wallet by vm.wallet.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<GameTheme?>(null) }

    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(R.string.themes), onBack) {
                BalanceChip(R.drawable.ic_coin, wallet.coins.toString(), Modifier.padding(end = 12.dp))
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(150.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(ThemeCatalog.all, key = { it.id }) { theme ->
                    val owned = theme.id in unlocked
                    val selected = settings.selectedTheme == theme.id
                    Surface(
                        onClick = { if (owned) vm.select(theme) else confirm = theme },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 3.dp,
                        modifier = Modifier.then(
                            if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp)) else Modifier,
                        ),
                    ) {
                        Column(Modifier.padding(10.dp)) {
                            ThemePreview(theme.palette, Modifier.fillMaxWidth().aspectRatio(1.2f).clip(RoundedCornerShape(14.dp)))
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(theme.name), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(theme.description), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                when {
                                    selected -> {
                                        Icon(Icons.Filled.Check, null, tint = Brand.SuccessGreen, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(stringResource(R.string.theme_selected), style = MaterialTheme.typography.labelMedium, color = Brand.SuccessGreen)
                                    }
                                    owned -> Text(stringResource(R.string.theme_tap_to_use), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    else -> {
                                        Icon(Icons.Filled.Lock, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Spacer(Modifier.width(4.dp))
                                        Icon(painterResource(R.drawable.ic_coin), null, tint = Color.Unspecified, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("${theme.tier.price}", style = MaterialTheme.typography.labelLarge)
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(theme.tier.label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        FloatingMessage(message != null, message?.let { stringResource(it) } ?: "", Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp))
    }

    confirm?.let { theme ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.unlock_theme_title, stringResource(theme.name))) },
            text = { Text(stringResource(R.string.unlock_theme_body, theme.tier.price, wallet.coins)) },
            confirmButton = {
                TextButton(onClick = { vm.unlock(theme); confirm = null }, enabled = wallet.coins >= theme.tier.price) {
                    Text(stringResource(R.string.unlock))
                }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

/** A tiny sample board rendered with a theme's palette. */
@Composable
fun ThemePreview(palette: BoardPalette, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRect(palette.background)
        val cell = size.minDimension / 5.2f
        val origin = Offset((size.width - cell * 4) / 2, (size.height - cell * 4) / 2)
        drawRoundRect(palette.board, origin - Offset(cell * 0.3f, cell * 0.3f), androidx.compose.ui.geometry.Size(cell * 4.6f, cell * 4.6f), CornerRadius(cell * 0.5f))
        if (palette.effect == BoardEffect.STARS) {
            listOf(0.1f to 0.15f, 0.85f to 0.1f, 0.92f to 0.8f, 0.05f to 0.9f, 0.5f to 0.05f).forEach { (x, y) ->
                drawCircle(Color.White.copy(alpha = 0.6f), 2f, Offset(size.width * x, size.height * y))
            }
        }
        val shapes = listOf(
            listOf(0 to 0, 1 to 0, 2 to 0),
            listOf(3 to 0, 3 to 1, 3 to 2),
            listOf(0 to 1, 0 to 2, 1 to 2, 1 to 1),
            listOf(2 to 3, 1 to 3, 0 to 3),
            listOf(2 to 1, 2 to 2),
            listOf(3 to 3, 3 to 3),
        )
        shapes.forEachIndexed { i, s ->
            if (s.size < 2 || s[0] == s[1]) return@forEachIndexed
            val pts = s.map { (x, y) -> origin + Offset((x + 0.5f) * cell, (y + 0.5f) * cell) }
            val color = palette.arrowColor(i)
            val path = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                pts.drop(1).forEach { lineTo(it.x, it.y) }
            }
            if (palette.effect == BoardEffect.GLOW) drawPath(path, color.copy(alpha = 0.25f), style = Stroke(cell * 0.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(path, color, style = Stroke(cell * 0.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            val a = pts[pts.size - 2]
            val b = pts.last()
            val d = (b - a) / (b - a).getDistance()
            val tip = b + d * (cell * 0.42f)
            val perp = Offset(-d.y, d.x) * (cell * 0.3f)
            val head = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(b.x + perp.x, b.y + perp.y)
                lineTo(b.x - perp.x, b.y - perp.y)
                close()
            }
            drawPath(head, color)
        }
    }
}
