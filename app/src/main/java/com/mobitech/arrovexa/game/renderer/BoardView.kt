package com.mobitech.arrovexa.game.renderer

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.mobitech.arrovexa.game.animation.BoardAnimator
import com.mobitech.arrovexa.game.engine.Arrow
import com.mobitech.arrovexa.game.engine.ArrowPath
import com.mobitech.arrovexa.game.engine.Cell
import com.mobitech.arrovexa.game.engine.Direction
import com.mobitech.arrovexa.game.engine.Puzzle
import com.mobitech.arrovexa.ui.theme.Brand
import com.mobitech.arrovexa.ui.themes.BoardEffect
import com.mobitech.arrovexa.ui.themes.BoardPalette
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Pan/zoom state shared between the board and the "reset zoom" button. */
class BoardViewport {
    var zoom by mutableFloatStateOf(1f)
    var pan by mutableStateOf(Offset.Zero)
    var lastGestureAt by mutableLongStateOf(0L)

    suspend fun reset() {
        val startZoom = zoom
        val startPan = pan
        animate(0f, 1f, animationSpec = tween(320)) { t, _ ->
            zoom = startZoom + (1f - startZoom) * t
            pan = Offset(startPan.x * (1 - t), startPan.y * (1 - t))
        }
    }
}

/** Geometry of the board inside the canvas at zoom 1. */
private data class Layout(val cell: Float, val origin: Offset, val size: Size)

private fun layoutFor(puzzle: Puzzle, canvas: Size, maxCell: Float = Float.MAX_VALUE): Layout {
    val b = puzzle.board
    val cell = min(min(canvas.width / (b.width + 1.4f), canvas.height / (b.height + 1.4f)), maxCell)
    val w = cell * b.width
    val h = cell * b.height
    return Layout(cell, Offset((canvas.width - w) / 2f, (canvas.height - h) / 2f), canvas)
}

/**
 * The interactive puzzle board. Draws arrows with Compose Canvas, animates escapes along each
 * arrow's own track, and distinguishes taps from pan / pinch-zoom gestures.
 *
 * @param onTap called with fractional board coordinates (cells) of a tap.
 */
@Composable
fun BoardView(
    puzzle: Puzzle,
    removed: Set<Int>,
    animator: BoardAnimator,
    palette: BoardPalette,
    arrowOverride: Color?,
    hintArrow: Int?,
    guideLines: Boolean,
    viewport: BoardViewport,
    onTap: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    contentDescription: String = "",
) {
    val density = LocalDensity.current
    val minTouchPx = with(density) { 44.dp.toPx() }
    // Small early boards would otherwise blow arrows up to giant sizes.
    val maxCellPx = with(density) { 64.dp.toPx() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val currentOnTap by rememberUpdatedState(onTap)
    // The pulse only runs while a hint is shown, so an idle board requests no frames.
    val glowState: State<Float> = if (hintArrow != null) {
        rememberInfiniteTransition(label = "hint").animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(650, easing = LinearEasing), RepeatMode.Reverse),
            label = "hintGlow",
        )
    } else {
        NoGlow
    }

    LaunchedEffect(puzzle.key) { viewport.zoom = 1f; viewport.pan = Offset.Zero }

    fun maxZoom(): Float {
        if (canvasSize == IntSize.Zero) return 3f
        val l = layoutFor(puzzle, Size(canvasSize.width.toFloat(), canvasSize.height.toFloat()), maxCellPx)
        return max(2.5f, minTouchPx * 1.25f / l.cell).coerceAtMost(8f)
    }

    fun clampPan(p: Offset, zoom: Float): Offset {
        val maxX = canvasSize.width * (zoom - 1f) / 2f + canvasSize.width * 0.15f * (zoom - 1f)
        val maxY = canvasSize.height * (zoom - 1f) / 2f + canvasSize.height * 0.15f * (zoom - 1f)
        return Offset(p.x.coerceIn(-maxX, maxX), p.y.coerceIn(-maxY, maxY))
    }

    // Static geometry is built once per puzzle and canvas size, never per frame.
    val geometry = remember(puzzle.key, canvasSize, palette.effect, maxCellPx) {
        if (canvasSize == IntSize.Zero) null else buildGeometry(puzzle, Size(canvasSize.width.toFloat(), canvasSize.height.toFloat()), palette.effect, maxCellPx)
    }

    Box(
        modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .semantics { this.contentDescription = contentDescription }
            .pointerInput(puzzle.key, interactive) {
                if (!interactive) return@pointerInput
                detectTransformGestures { centroid, panChange, zoomChange, _ ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val oldZoom = viewport.zoom
                    val newZoom = (oldZoom * zoomChange).coerceIn(1f, maxZoom())
                    // keep the content under the fingers fixed while zooming
                    val q = (centroid - center - viewport.pan) / oldZoom
                    var newPan = centroid - center - q * newZoom
                    if (newZoom > 1.001f) newPan += panChange else newPan = Offset.Zero
                    viewport.zoom = newZoom
                    viewport.pan = clampPan(newPan, newZoom)
                    if (zoomChange != 1f || panChange.getDistance() > 1f) {
                        viewport.lastGestureAt = System.currentTimeMillis()
                    }
                }
            }
            .pointerInput(puzzle.key, interactive) {
                if (!interactive) return@pointerInput
                detectTapGestures(
                    onTap = { p ->
                        if (System.currentTimeMillis() - viewport.lastGestureAt < 220) return@detectTapGestures
                        val canvas = Size(size.width.toFloat(), size.height.toFloat())
                        val l = layoutFor(puzzle, canvas, maxCellPx)
                        val center = Offset(canvas.width / 2f, canvas.height / 2f)
                        val q = (p - center - viewport.pan) / viewport.zoom + center
                        val bx = (q.x - l.origin.x) / l.cell
                        val by = (q.y - l.origin.y) / l.cell
                        currentOnTap(bx, by)
                    },
                )
            }
            .drawBehind {
                val g = geometry ?: return@drawBehind
                val l = g.layout
                val cell = l.cell
                val stroke = cell * 0.18f
                val staticPaths = g.staticPaths
                val dots = g.dots
                val maskTiles = g.maskTiles
                val stars = g.stars
                run {
                    val hintGlow = if (hintArrow != null) glowState.value else 0f
                    val entrance = animator.entrance.value
                    if (stars.isNotEmpty()) {
                        stars.forEach { (o, r) -> drawCircle(Color.White.copy(alpha = 0.18f + (r % 0.5f)), r, o) }
                    }
                    val center = Offset(size.width / 2f, size.height / 2f)
                    withTransform({
                        translate(viewport.pan.x, viewport.pan.y)
                        val s = viewport.zoom * (0.94f + 0.06f * entrance)
                        scale(s, s, center)
                    }) {
                        val boardAlpha = (0.2f + 0.8f * entrance).coerceIn(0f, 1f)
                        // board surface
                        val pad = cell * 0.4f
                        drawRoundRect(
                            color = palette.board.copy(alpha = palette.board.alpha * boardAlpha),
                            topLeft = l.origin - Offset(pad, pad),
                            size = Size(cell * puzzle.board.width + pad * 2, cell * puzzle.board.height + pad * 2),
                            cornerRadius = CornerRadius(cell * 0.6f),
                        )
                        if (puzzle.board.hasMask) drawPath(maskTiles, palette.backgroundAccent.copy(alpha = 0.55f * boardAlpha))
                        drawPoints(dots, PointMode.Points, palette.dot.copy(alpha = boardAlpha), strokeWidth = cell * 0.09f, cap = StrokeCap.Round)

                        // guide line for the hint and for the last blocked arrow
                        if (guideLines) {
                            listOfNotNull(hintArrow, animator.lastBlocked).distinct().forEach { id ->
                                if (id in puzzle.arrows.indices && id !in removed) {
                                    drawGuide(puzzle.arrows[id], l, puzzle.board.width, puzzle.board.height,
                                        if (id == hintArrow) Brand.HintGold else Brand.ErrorRed)
                                }
                            }
                        }

                        // hint glow underneath the arrow
                        if (hintArrow != null && hintArrow in puzzle.arrows.indices && hintArrow !in removed && !animator.isAnimating(hintArrow)) {
                            drawPath(
                                staticPaths[hintArrow].body,
                                Brand.HintGold.copy(alpha = 0.25f + 0.45f * hintGlow),
                                style = Stroke(width = stroke * (2.2f + 0.8f * hintGlow), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                            drawPath(staticPaths[hintArrow].head, Brand.HintGold.copy(alpha = 0.35f + 0.4f * hintGlow))
                        }

                        for (a in puzzle.arrows) {
                            val motion = animator.motions[a.id]
                            val isRemoved = a.id in removed
                            if (isRemoved && (motion == null || !motion.escaping)) continue
                            var color = arrowOverride ?: palette.arrowColor(a.id)
                            animator.blockerFlash[a.id]?.let { color = lerp(color, Brand.ErrorRed, 0.55f * it.value) }
                            if (motion != null) {
                                color = lerp(color, Brand.ErrorRed, motion.flash.value)
                                if (a.id == hintArrow) color = lerp(color, Brand.HintGold, 0.5f)
                                drawMovingArrow(a, motion.offset.value, motion.escaping, l, puzzle, color, stroke, palette, boardAlpha)
                            } else {
                                if (a.id == hintArrow) color = lerp(color, Brand.HintGold, 0.35f + 0.35f * hintGlow)
                                drawArrowPaths(staticPaths[a.id], color.copy(alpha = color.alpha * boardAlpha), stroke, palette)
                            }
                        }
                    }
                }
            },
    )
}

private class Geometry(
    val layout: Layout,
    val staticPaths: List<ArrowPaths>,
    val dots: List<Offset>,
    val maskTiles: Path,
    val stars: List<Pair<Offset, Float>>,
)

private fun buildGeometry(puzzle: Puzzle, size: Size, effect: BoardEffect, maxCell: Float): Geometry {
    val l = layoutFor(puzzle, size, maxCell)
    val cell = l.cell
    val staticPaths = puzzle.arrows.map { buildArrowPath(it.cells.map { c -> centerOf(c, l) }, it.direction, cell) }
    val dots = ArrayList<Offset>()
    val maskTiles = Path()
    for (i in 0 until puzzle.board.cellCount) {
        val c = puzzle.board.cellAt(i)
        if (!puzzle.board.isPlayable(c)) continue
        dots += centerOf(c, l)
        if (puzzle.board.hasMask) {
            val tl = Offset(l.origin.x + c.x * cell + cell * 0.06f, l.origin.y + c.y * cell + cell * 0.06f)
            maskTiles.addRoundRect(
                androidx.compose.ui.geometry.RoundRect(tl.x, tl.y, tl.x + cell * 0.88f, tl.y + cell * 0.88f, CornerRadius(cell * 0.22f)),
            )
        }
    }
    val stars = if (effect == BoardEffect.STARS) starField(size, puzzle.key.hashCode()) else emptyList()
    return Geometry(l, staticPaths, dots, maskTiles, stars)
}

private val NoGlow: State<Float> = mutableFloatStateOf(0f)

private class ArrowPaths(val body: Path, val head: Path)

private fun centerOf(c: Cell, l: Layout) = Offset(l.origin.x + (c.x + 0.5f) * l.cell, l.origin.y + (c.y + 0.5f) * l.cell)

private fun toPx(x: Float, y: Float, l: Layout) = Offset(l.origin.x + x * l.cell, l.origin.y + y * l.cell)

/** Builds a polyline body ending at the head centre plus a triangular arrowhead. */
private fun buildArrowPath(points: List<Offset>, dir: Direction, cell: Float): ArrowPaths {
    val body = Path()
    val headCenter = points.last()
    val d = Offset(dir.dx.toFloat(), dir.dy.toFloat())
    val tip = headCenter + d * (cell * 0.42f)
    val base = headCenter - d * (cell * 0.06f)
    body.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size - 1) body.lineTo(points[i].x, points[i].y)
    body.lineTo(base.x, base.y)
    val perp = Offset(-d.y, d.x) * (cell * 0.3f)
    val head = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(base.x + perp.x, base.y + perp.y)
        lineTo(base.x - perp.x, base.y - perp.y)
        close()
    }
    return ArrowPaths(body, head)
}

private fun DrawScope.drawArrowPaths(p: ArrowPaths, color: Color, stroke: Float, palette: BoardPalette) {
    if (palette.effect == BoardEffect.GLOW) {
        drawPath(p.body, color.copy(alpha = color.alpha * 0.22f), style = Stroke(stroke * 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(p.head, color.copy(alpha = color.alpha * 0.22f), style = Stroke(stroke * 1.2f, join = StrokeJoin.Round))
    }
    drawPath(p.body, color, style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(p.head, color)
    drawPath(p.head, color, style = Stroke(stroke * 0.35f, join = StrokeJoin.Round))
}

/** Draws an arrow that has slid [offset] cells along its exit track (snake-like motion). */
private fun DrawScope.drawMovingArrow(
    a: Arrow,
    offset: Float,
    escaping: Boolean,
    l: Layout,
    puzzle: Puzzle,
    color: Color,
    stroke: Float,
    palette: BoardPalette,
    boardAlpha: Float,
) {
    val track = ArrowPath.exitTrack(a, puzzle.board)
    val start = offset.coerceAtLeast(0f)
    val end = start + a.length - 1
    val pts = ArrayList<Offset>(a.length + 2)
    fun at(t: Float): Offset {
        val (x, y) = ArrowPath.pointAt(track, t)
        return toPx(x, y, l)
    }
    pts += at(start)
    for (i in ceil(start).toInt()..floor(end).toInt()) {
        if (i > start && i < end && i < track.size) pts += toPx(track[i].x + 0.5f, track[i].y + 0.5f, l)
    }
    pts += at(end)
    if (pts.size < 2) return
    var alpha = boardAlpha
    if (escaping) {
        val edge = ArrowPath.distanceToEdge(a, puzzle.board).toFloat()
        val beyond = (offset - edge) / a.length
        alpha *= (1f - beyond.coerceIn(0f, 1f) * 0.95f)
    }
    drawArrowPaths(buildArrowPath(pts, a.direction, l.cell), color.copy(alpha = color.alpha * alpha), stroke, palette)
}

private fun DrawScope.drawGuide(a: Arrow, l: Layout, w: Int, h: Int, color: Color) {
    val start = centerOf(a.head, l)
    val endCell = when (a.direction) {
        Direction.UP -> Cell(a.head.x, -1)
        Direction.DOWN -> Cell(a.head.x, h)
        Direction.LEFT -> Cell(-1, a.head.y)
        Direction.RIGHT -> Cell(w, a.head.y)
    }
    val end = centerOf(endCell, l)
    drawLine(
        color.copy(alpha = 0.55f),
        start + Offset(a.direction.dx.toFloat(), a.direction.dy.toFloat()) * (l.cell * 0.5f),
        end,
        strokeWidth = l.cell * 0.07f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(l.cell * 0.18f, l.cell * 0.22f)),
    )
}

private fun starField(size: Size, seed: Int): List<Pair<Offset, Float>> {
    val rnd = java.util.Random(seed.toLong())
    return List(70) {
        Offset(rnd.nextFloat() * size.width, rnd.nextFloat() * size.height) to (0.8f + rnd.nextFloat() * 2.2f)
    }
}
