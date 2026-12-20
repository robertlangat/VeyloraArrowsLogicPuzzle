package com.mobitech.arrovexa.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.ui.components.BrandGradient
import com.mobitech.arrovexa.ui.components.LogoMark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Animated splash: arrows draw the letter A, then the name and tagline fade in. */
@Composable
fun SplashScreen(reducedMotion: Boolean, onFinished: () -> Unit) {
    val draw = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val fade = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val pop = remember { Animatable(if (reducedMotion) 1f else 0.85f) }
    val finish by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            launch { pop.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
            draw.animateTo(1f, tween(1100, easing = LinearEasing))
            fade.animateTo(1f, tween(450))
            delay(550)
        } else {
            delay(500)
        }
        finish()
    }
    Box(Modifier.fillMaxSize().background(BrandGradient), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            LogoMark(Modifier.size(150.dp).scale(pop.value), progress = draw.value, background = false)
            Spacer(Modifier.height(18.dp))
            Text(
                stringResource(R.string.app_short_name),
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                modifier = Modifier.alpha(fade.value),
            )
            Text(
                stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(fade.value),
            )
        }
    }
}
