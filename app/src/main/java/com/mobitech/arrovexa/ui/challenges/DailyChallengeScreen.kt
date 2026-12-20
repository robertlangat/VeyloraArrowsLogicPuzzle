package com.mobitech.arrovexa.ui.challenges

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.domain.models.labelRes
import com.mobitech.arrovexa.domain.repositories.GameRepository
import com.mobitech.arrovexa.game.levels.ModePuzzles
import com.mobitech.arrovexa.game.rules.DailyChallengeRules
import com.mobitech.arrovexa.ui.components.BackTopBar
import com.mobitech.arrovexa.ui.components.BrandGradient
import com.mobitech.arrovexa.ui.components.MenuCard
import com.mobitech.arrovexa.ui.components.PrimaryButton
import com.mobitech.arrovexa.ui.components.ScreenBackground
import com.mobitech.arrovexa.ui.components.SectionTitle
import com.mobitech.arrovexa.ui.theme.Brand
import com.mobitech.arrovexa.utils.Dates
import com.mobitech.arrovexa.utils.TimeProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.DayOfWeek
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class DailyChallengeViewModel @Inject constructor(repo: GameRepository, time: TimeProvider) : ViewModel() {
    val today: Long = time.today()
    val completed: StateFlow<Map<Long, Int>> = repo.dailyChallenges.map { l -> l.associate { it.epochDay to it.stars } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
}

@Composable
fun DailyChallengeScreen(onBack: () -> Unit, onPlay: (Long) -> Unit, vm: DailyChallengeViewModel = hiltViewModel()) {
    val completed by vm.completed.collectAsStateWithLifecycle()
    val today = vm.today
    val todayMonth = Dates.monthOf(today)
    var monthIndex by rememberSaveable { mutableStateOf(todayMonth.year * 12 + todayMonth.monthValue - 1) }
    val month = YearMonth.of(monthIndex / 12, monthIndex % 12 + 1)
    val days = completed.keys
    val streak = DailyChallengeRules.currentStreak(days, today)
    val best = DailyChallengeRules.longestStreak(days)
    val trophies = days.map { Dates.monthOf(it) }.distinct().filter { DailyChallengeRules.monthComplete(Dates.monthDays(it), days) }.sorted()
    val locale = Locale.getDefault()

    ScreenBackground {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            BackTopBar(stringResource(R.string.mode_daily), onBack)
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                // today's challenge
                MenuCard(Modifier.fillMaxWidth()) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.todays_challenge), style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(ModePuzzles.dailyDifficulty(today).labelRes()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(12.dp))
                        val doneToday = today in completed
                        PrimaryButton(
                            stringResource(if (doneToday) R.string.play_again else R.string.play),
                            { onPlay(today) },
                            Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            Stat(stringResource(R.string.current_streak), "$streak")
                            Stat(stringResource(R.string.best_streak), "$best")
                            Stat(stringResource(R.string.trophies), "${trophies.size}")
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                // calendar
                MenuCard(Modifier.fillMaxWidth()) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { monthIndex-- }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.previous_month))
                            }
                            Text(
                                month.month.getDisplayName(TextStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) } + " ${month.year}",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                            )
                            IconButton(onClick = { monthIndex++ }, enabled = month < todayMonth) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.next_month))
                            }
                        }
                        Row(Modifier.fillMaxWidth()) {
                            DayOfWeek.values().forEach { d ->
                                Text(
                                    d.getDisplayName(TextStyle.NARROW, locale),
                                    Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        val first = month.atDay(1)
                        val leading = first.dayOfWeek.value - 1 // Monday first
                        val cells = leading + month.lengthOfMonth()
                        val rows = (cells + 6) / 7
                        for (r in 0 until rows) {
                            Row(Modifier.fillMaxWidth()) {
                                for (c in 0 until 7) {
                                    val idx = r * 7 + c - leading
                                    if (idx < 0 || idx >= month.lengthOfMonth()) {
                                        Spacer(Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val day = first.plusDays(idx.toLong()).toEpochDay()
                                        DayCell(
                                            number = idx + 1,
                                            done = day in completed,
                                            isToday = day == today,
                                            playable = DailyChallengeRules.isPlayable(day, today),
                                            modifier = Modifier.weight(1f),
                                        ) { onPlay(day) }
                                    }
                                }
                            }
                        }
                        val monthDone = Dates.monthDays(month).count { it in completed }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            stringResource(R.string.month_progress, monthDone, month.lengthOfMonth()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (trophies.isNotEmpty()) {
                    SectionTitle(stringResource(R.string.monthly_trophies))
                    trophies.forEach { m ->
                        Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(R.drawable.ic_trophy), null, tint = Brand.HintGold)
                            Spacer(Modifier.width(8.dp))
                            Text(m.month.getDisplayName(TextStyle.FULL_STANDALONE, locale) + " ${m.year}")
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayCell(number: Int, done: Boolean, isToday: Boolean, playable: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val desc = when {
        done -> stringResource(R.string.day_completed, number)
        !playable -> stringResource(R.string.day_locked, number)
        else -> stringResource(R.string.day_available, number)
    }
    Box(
        modifier
            .aspectRatio(1f)
            .padding(3.dp)
            .clip(CircleShape)
            .then(
                when {
                    done -> Modifier.background(Brand.SuccessGreen)
                    isToday -> Modifier.background(BrandGradient)
                    else -> Modifier
                },
            )
            .then(if (playable && !done && !isToday) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape) else Modifier)
            .clickable(enabled = playable, onClick = onClick)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) {
        if (done) {
            Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
        } else {
            Text(
                "$number",
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    isToday -> Color.White
                    playable -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                },
            )
        }
    }
}
