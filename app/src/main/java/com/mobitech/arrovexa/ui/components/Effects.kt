package com.mobitech.arrovexa.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.game.rules.Achievement
import com.mobitech.arrovexa.ui.theme.Brand
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var rot: Float,
    val vr: Float,
    val w: Float,
    val h: Float,
    val color: Color,
)

private val ConfettiColors = listOf(
    Brand.PrimaryBlue, Brand.SecondaryPurple, Brand.HintGold, Brand.SuccessGreen, Brand.ErrorRed, Color(0xFF4DABF7),
)

/** Lightweight confetti burst drawn on a Canvas. Stops requesting frames when finished. */
@Composable
fun ConfettiOverlay(trigger: Any?, modifier: Modifier = Modifier, count: Int = 120, reducedMotion: Boolean = false) {
    var particles by remember { mutableStateOf<List<Particle>>(emptyList()) }
    var frame by remember { mutableLongStateOf(0L) }
    var canvasSize by remember { mutableStateOf(Size.Zero) }
    LaunchedEffect(trigger, canvasSize) {
        if (trigger == null || canvasSize == Size.Zero || reducedMotion) return@LaunchedEffect
        val rnd = Random(System.nanoTime())
        particles = List(count) {
            val angle = (-90f + (rnd.nextFloat() - 0.5f) * 110f) * (Math.PI / 180f).toFloat()
            val speed = canvasSize.height * (0.9f + rnd.nextFloat() * 0.8f)
            Particle(
                x = canvasSize.width * (0.2f + rnd.nextFloat() * 0.6f),
                y = canvasSize.height * 0.72f,
                vx = cos(angle) * speed * 0.6f,
                vy = sin(angle) * speed,
                rot = rnd.nextFloat() * 360f,
                vr = (rnd.nextFloat() - 0.5f) * 720f,
                w = 8f + rnd.nextFloat() * 10f,
                h = 4f + rnd.nextFloat() * 6f,
                color = ConfettiColors[rnd.nextInt(ConfettiColors.size)],
            )
        }
        var last = 0L
        var elapsed = 0f
        while (elapsed < 3.2f) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
                elapsed += dt
                for (p in particles) {
                    p.vy += canvasSize.height * 1.1f * dt
                    p.vx *= 0.985f
                    p.x += p.vx * dt
                    p.y += p.vy * dt
                    p.rot += p.vr * dt
                }
                frame = now
            }
        }
        particles = emptyList()
    }
    Canvas(modifier.fillMaxSize().onSizeChanged { canvasSize = Size(it.width.toFloat(), it.height.toFloat()) }) {
        @Suppress("UNUSED_EXPRESSION") frame
        for (p in particles) {
            if (p.y > size.height + 40f) continue
            rotate(p.rot, Offset(p.x, p.y)) {
                drawRect(p.color, Offset(p.x - p.w / 2, p.y - p.h / 2), Size(p.w, p.h))
            }
        }
    }
}

/** Slide-down banner announcing unlocked achievements. */
@Composable
fun AchievementBanner(flow: SharedFlow<Achievement>, titleOf: @Composable (Achievement) -> String, modifier: Modifier = Modifier) {
    var current by remember { mutableStateOf<Achievement?>(null) }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(flow) {
        flow.collect { a ->
            current = a
            visible = true
            delay(2600)
            visible = false
            delay(400)
        }
    }
    Box(modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(visible, enter = slideInVertically { -it } + fadeIn(), exit = slideOutVertically { -it } + fadeOut()) {
            val a = current
            if (a != null) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 10.dp,
                    modifier = Modifier.padding(12.dp),
                ) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brand.HintGold.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(painterResource(R.drawable.ic_trophy), null, tint = Brand.HintGold, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(androidx.compose.ui.res.stringResource(R.string.achievement_unlocked), style = MaterialTheme.typography.labelMedium, color = Brand.HintGold)
                            Text(titleOf(a), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }
    }
}
