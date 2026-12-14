package com.example.roguesweeper.presentation.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.roguesweeper.R

/**
 * Dibuixa el panell descobert de color blau vibrant continu (100% sense vores internes)
 * en un únic Canvas darrere de totes les caselles del tauler.
 */
class SeamlessBoardDecoration(
    context: Context,
    private val adapter: BoardGridAdapter,
    visualTheme: StageVisualTheme? = null
) : RecyclerView.ItemDecoration() {

    private val density = context.resources.displayMetrics.density
    private val outerCornerRadius = 9f * density
    private val sunkenShadowHeight = 3.5f * density

    private val blueFloorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = visualTheme?.revealedFloorColor
            ?: ContextCompat.getColor(context, R.color.board_revealed_blue)
    }

    private val sunkenShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = visualTheme?.revealedShadowColor
            ?: ContextCompat.getColor(context, R.color.board_revealed_shadow)
    }

    private val path = Path()
    private val rect = RectF()
    private val shadowRect = RectF()

    override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val childCount = parent.childCount
        if (childCount == 0) return

        for (i in 0 until childCount) {
            val child = parent.getChildAt(i)
            val pos = parent.getChildAdapterPosition(child)
            val cell = adapter.getCellAt(pos) ?: continue

            if (!cell.isRevealed || cell.hasMine) continue

            val topOpen = adapter.isSafeRevealed(cell.row - 1, cell.col)
            val bottomOpen = adapter.isSafeRevealed(cell.row + 1, cell.col)
            val leftOpen = adapter.isSafeRevealed(cell.row, cell.col - 1)
            val rightOpen = adapter.isSafeRevealed(cell.row, cell.col + 1)

            // Slight 0.75px overlap on shared open edges prevents any anti-aliased hairline seam
            val left = child.left.toFloat() - if (leftOpen) 0.75f else 0f
            val top = child.top.toFloat() - if (topOpen) 0.75f else 0f
            val right = child.right.toFloat() + if (rightOpen) 0.75f else 0f
            val bottom = child.bottom.toFloat() + if (bottomOpen) 0.75f else 0f

            val tl = if (!topOpen && !leftOpen) outerCornerRadius else 0f
            val tr = if (!topOpen && !rightOpen) outerCornerRadius else 0f
            val br = if (!bottomOpen && !rightOpen) outerCornerRadius else 0f
            val bl = if (!bottomOpen && !leftOpen) outerCornerRadius else 0f

            val radii = floatArrayOf(tl, tl, tr, tr, br, br, bl, bl)

            rect.set(left, top, right, bottom)
            path.reset()
            path.addRoundRect(rect, radii, Path.Direction.CW)
            c.drawPath(path, blueFloorPaint)

            // Cartoon sunken rim shadow at top edge where dark stone blocks overhang the blue floor
            if (!topOpen) {
                c.save()
                c.clipPath(path)
                shadowRect.set(left, top, right, top + sunkenShadowHeight)
                c.drawRect(shadowRect, sunkenShadowPaint)
                c.restore()
            }
        }
    }
}
