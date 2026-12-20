package com.mobitech.arrovexa.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mobitech.arrovexa.R
import com.mobitech.arrovexa.ui.theme.Brand

val BrandGradient = Brush.linearGradient(listOf(Brand.PrimaryBlue, Brand.SecondaryPurple))

/** Soft background used behind every screen. */
@Composable
fun ScreenBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val bg = MaterialTheme.colorScheme.background
    val accent = MaterialTheme.colorScheme.primary.copy(alpha = 0.06f)
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(accent, bg, bg))),
        content = content,
    )
}

@Composable
private fun pressScale(source: MutableInteractionSource): Float {
    val pressed by source.collectIsPressedAsState()
    val s by animateFloatAsState(if (pressed) 0.95f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    return s
}

/** The main gradient call-to-action button. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 60.dp,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Box(
        modifier
            .scale(scale)
            .heightIn(min = height)
            .shadow(if (enabled) 10.dp else 0.dp, RoundedCornerShape(22.dp), ambientColor = Brand.PrimaryBlue, spotColor = Brand.PrimaryBlue)
            .clip(RoundedCornerShape(22.dp))
            .background(if (enabled) BrandGradient else Brush.linearGradient(listOf(Color.Gray, Color.Gray)))
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Text(text, color = Color.White, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        }
    }
}

/** Secondary rounded button on a surface. */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    vector: ImageVector? = null,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.surface,
    content: Color = MaterialTheme.colorScheme.onSurface,
) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Surface(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 52.dp)
            .alpha(if (enabled) 1f else 0.5f),
        shape = RoundedCornerShape(18.dp),
        color = container,
        shadowElevation = 3.dp,
        onClick = onClick,
        enabled = enabled,
        interactionSource = source,
    ) {
        Row(
            Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) Icon(painterResource(icon), null, tint = content, modifier = Modifier.size(22.dp))
            if (vector != null) Icon(vector, null, tint = content, modifier = Modifier.size(22.dp))
            if (icon != null || vector != null) Spacer(Modifier.width(10.dp))
            Text(text, color = content, style = MaterialTheme.typography.titleMedium)
        }
    }
}

/** Round icon button with an optional count badge, used in the gameplay toolbar. */
@Composable
fun ToolButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    vector: ImageVector? = null,
    badge: String? = null,
    enabled: Boolean = true,
    highlight: Color? = null,
) {
    val source = remember { MutableInteractionSource() }
    val scale = pressScale(source)
    Column(modifier.widthIn(min = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            Surface(
                onClick = onClick,
                enabled = enabled,
                interactionSource = source,
                shape = CircleShape,
                color = highlight ?: MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(56.dp)
                    .scale(scale)
                    .alpha(if (enabled) 1f else 0.45f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val tint = if (highlight != null) Color.White else MaterialTheme.colorScheme.onSurface
                    if (icon != null) Icon(painterResource(icon), label, tint = tint, modifier = Modifier.size(26.dp))
                    if (vector != null) Icon(vector, label, tint = tint, modifier = Modifier.size(26.dp))
                }
            }
            if (badge != null) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 4.dp, y = (-2).dp)
                        .clip(CircleShape)
                        .background(Brand.HintGold)
                        .padding(horizontal = 7.dp, vertical = 1.dp),
                ) {
                    Text(badge, color = Color(0xFF3B2A00), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun BackTopBar(title: String, onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
        }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Pill showing a currency or consumable balance. */
@Composable
fun BalanceChip(@DrawableRes icon: Int, value: String, modifier: Modifier = Modifier, tint: Color? = null, onClick: (() -> Unit)? = null) {
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = modifier.then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (tint != null) {
                Icon(painterResource(icon), null, tint = tint, modifier = Modifier.size(20.dp))
            } else {
                Icon(painterResource(icon), null, tint = Color.Unspecified, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(value, style = MaterialTheme.typography.titleSmall)
        }
    }
}

/** Row of hearts; lost hearts shrink and fade. */
@Composable
fun HeartsRow(lives: Int, max: Int, unlimited: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (unlimited) {
            Icon(painterResource(R.drawable.ic_heart), null, tint = Brand.ErrorRed, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(4.dp))
            Icon(painterResource(R.drawable.ic_infinity), stringResource(R.string.unlimited_lives), tint = Brand.ErrorRed, modifier = Modifier.size(22.dp))
            return@Row
        }
        val shown = maxOf(max, lives)
        for (i in 0 until shown) {
            val alive = i < lives
            val scale by animateFloatAsState(if (alive) 1f else 0.7f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow), label = "heart")
            val alpha by animateFloatAsState(if (alive) 1f else 0.25f, tween(350), label = "heartAlpha")
            Icon(
                painterResource(R.drawable.ic_heart),
                null,
                tint = if (alive) Brand.ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 2.dp)
                    .size(24.dp)
                    .scale(scale)
                    .alpha(alpha),
            )
        }
    }
}

@Composable
fun StarsRow(stars: Int, modifier: Modifier = Modifier, size: Dp = 16.dp, animated: Boolean = false) {
    Row(modifier, horizontalArrangement = Arrangement.Center) {
        for (i in 0 until 3) {
            val earned = i < stars
            val anim = remember { Animatable(if (animated) 0f else 1f) }
            LaunchedEffect(animated, earned) {
                if (animated) {
                    kotlinx.coroutines.delay(250L + i * 220L)
                    anim.animateTo(1f, spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessLow))
                }
            }
            Icon(
                Icons.Filled.Star,
                null,
                tint = if (earned) Brand.HintGold else MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .size(size)
                    .scale(if (earned) anim.value else 1f),
            )
        }
    }
}

/** Rounded card used for menus and lists. */
@Composable
fun MenuCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, contentPadding: PaddingValues = PaddingValues(16.dp), content: @Composable () -> Unit) {
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Box(Modifier.padding(contentPadding)) { content() }
        }
    } else {
        Surface(modifier = modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
            Box(Modifier.padding(contentPadding)) { content() }
        }
    }
}

/**
 * The Arrovexa mark: a blocky A made of a U-turn arrow and a crossbar arrow.
 * [progress] 0..1 draws the strokes progressively for the splash animation.
 */
@Composable
fun LogoMark(modifier: Modifier = Modifier, progress: Float = 1f, color: Color = Color.White, background: Boolean = true) {
    Canvas(modifier) {
        val s = size.minDimension / 108f
        fun p(x: Float, y: Float) = Offset((x + (size.width / s - 108f) / 2f) * s, (y + (size.height / s - 108f) / 2f) * s)
        if (background) {
            drawRoundRect(BrandGradient, cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.minDimension * 0.24f))
        }
        val stroke = Stroke(width = 9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val uProgress = (progress / 0.7f).coerceIn(0f, 1f)
        val barProgress = ((progress - 0.55f) / 0.45f).coerceIn(0f, 1f)
        // U-turn arrow, revealed segment by segment
        val pts = listOf(p(36f, 80f), p(36f, 38f), p(42f, 32f), p(66f, 32f), p(72f, 38f), p(72f, 68f))
        val lengths = pts.zipWithNext { a, b -> (b - a).getDistance() }
        val total = lengths.sum()
        var remaining = total * uProgress
        val path = Path().apply { moveTo(pts[0].x, pts[0].y) }
        var last = pts[0]
        for (i in lengths.indices) {
            if (remaining <= 0f) break
            val seg = lengths[i]
            val f = (remaining / seg).coerceAtMost(1f)
            last = pts[i] + (pts[i + 1] - pts[i]) * f
            path.lineTo(last.x, last.y)
            remaining -= seg
        }
        drawPath(path, color, style = stroke)
        if (uProgress >= 1f) {
            val head = Path().apply {
                moveTo(p(63f, 66f).x, p(63f, 66f).y)
                lineTo(p(81f, 66f).x, p(81f, 66f).y)
                lineTo(p(72f, 81f).x, p(72f, 81f).y)
                close()
            }
            drawPath(head, color)
        }
        if (barProgress > 0f) {
            val a = p(42f, 58f)
            val b = p(54f, 58f)
            val end = a + (b - a) * barProgress
            drawLine(color, a, end, strokeWidth = 9f * s, cap = StrokeCap.Round)
            if (barProgress >= 1f) {
                val head = Path().apply {
                    moveTo(p(53f, 50f).x, p(53f, 50f).y)
                    lineTo(p(66f, 58f).x, p(66f, 58f).y)
                    lineTo(p(53f, 66f).x, p(53f, 66f).y)
                    close()
                }
                drawPath(head, color)
            }
        }
    }
}

/** Small "+N" style floating toast used for rewards and errors. */
@Composable
fun FloatingMessage(visible: Boolean, text: String, modifier: Modifier = Modifier) {
    AnimatedVisibility(visible, modifier, enter = fadeIn() + scaleIn(initialScale = 0.9f, animationSpec = tween(220, easing = FastOutSlowInEasing)), exit = fadeOut() + scaleOut()) {
        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.inverseSurface, shadowElevation = 6.dp) {
            Text(text, Modifier.padding(horizontal = 18.dp, vertical = 12.dp), color = MaterialTheme.colorScheme.inverseOnSurface, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier.padding(top = 12.dp, bottom = 6.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun GradientBadge(text: String, modifier: Modifier = Modifier, color: Color = Brand.PrimaryBlue) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(text, color = color, style = MaterialTheme.typography.labelMedium)
    }
}
