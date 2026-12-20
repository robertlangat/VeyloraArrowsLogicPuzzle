package com.mobitech.arrovexa.game.animation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.ArrowPath
import com.mobitech.arrovexa.game.engine.Board
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** Events the game logic sends to the board so it can animate them. */
sealed interface BoardEvent {
    data class Escaped(val arrowId: Int) : BoardEvent
    data class Blocked(val arrowId: Int, val blockerId: Int?, val freeSteps: Int) : BoardEvent
    data class Restored(val arrowId: Int) : BoardEvent
    data object Reset : BoardEvent
}

/** Accelerates away like a released spring: slow start, fast exit. */
private val EscapeEasing = CubicBezierEasing(0.55f, 0f, 0.9f, 0.55f)

/**
 * Drives all per-arrow animations. Motion offsets are measured in cells along each arrow's
 * exit track, so the renderer can draw snake-like movement around corners.
 */
@Stable
class BoardAnimator(private val scope: CoroutineScope) {

    class Motion(val arrowId: Int, val escaping: Boolean) {
        val offset = Animatable(0f)
        val flash = Animatable(0f)
    }

    val motions = mutableStateMapOf<Int, Motion>()
    val blockerFlash = mutableStateMapOf<Int, Animatable<Float, AnimationVector1D>>()
    val entrance = Animatable(0f)
    var lastBlocked by mutableStateOf<Int?>(null)
        private set

    fun isAnimating(id: Int): Boolean = motions.containsKey(id)

    fun escape(arrow: Arrow, board: Board, reducedMotion: Boolean) {
        val m = Motion(arrow.id, escaping = true)
        motions[arrow.id] = m
        if (lastBlocked == arrow.id) lastBlocked = null
        scope.launch {
            val target = ArrowPath.exitDistance(arrow, board) + 0.6f
            val duration = if (reducedMotion) 140 else (200 + target * 34).toInt().coerceAtMost(820)
            m.offset.animateTo(target, tween(duration, easing = EscapeEasing))
            if (motions[arrow.id] === m) motions.remove(arrow.id)
        }
    }

    fun blocked(arrow: Arrow, freeSteps: Int, blockerId: Int?, reducedMotion: Boolean) {
        val m = Motion(arrow.id, escaping = false)
        motions[arrow.id] = m
        lastBlocked = arrow.id
        scope.launch {
            coroutineScope {
                launch {
                    if (!reducedMotion) {
                        val reach = freeSteps + 0.3f
                        m.offset.animateTo(reach, tween((70 * (freeSteps + 1)).coerceIn(90, 300), easing = FastOutSlowInEasing))
                        m.offset.animateTo(0f, spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow))
                    }
                }
                launch {
                    repeat(2) {
                        m.flash.animateTo(1f, tween(110))
                        m.flash.animateTo(0f, tween(170))
                    }
                }
                if (blockerId != null) {
                    launch {
                        val f = Animatable(0f)
                        blockerFlash[blockerId] = f
                        f.animateTo(1f, tween(140))
                        f.animateTo(0f, tween(420))
                        if (blockerFlash[blockerId] === f) blockerFlash.remove(blockerId)
                    }
                }
            }
            if (motions[arrow.id] === m) motions.remove(arrow.id)
        }
    }

    fun restore(id: Int) {
        motions.remove(id)
    }

    fun reset(reducedMotion: Boolean) {
        motions.clear()
        blockerFlash.clear()
        lastBlocked = null
        scope.launch {
            entrance.snapTo(0f)
            entrance.animateTo(1f, tween(if (reducedMotion) 120 else 520, easing = FastOutSlowInEasing))
        }
    }

    fun clearGuide() {
        lastBlocked = null
    }
}
