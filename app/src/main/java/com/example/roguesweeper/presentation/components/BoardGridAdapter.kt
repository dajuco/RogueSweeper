package com.example.roguesweeper.presentation.components

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.example.roguesweeper.R
import com.example.roguesweeper.databinding.ItemBoardCellBinding
import com.example.roguesweeper.domain.model.Cell
import com.example.roguesweeper.presentation.InputController

class BoardGridAdapter(
    private var cells: List<Cell>,
    private val cols: Int = 8,
    private val visualTheme: StageVisualTheme? = null,
    private val onCellClick: (row: Int, col: Int) -> Unit,
    private val onCellLongClick: (row: Int, col: Int) -> Unit
) : RecyclerView.Adapter<BoardGridAdapter.CellViewHolder>() {

    private val bounceInterpolator = OvershootInterpolator(2.4f)

    private val inputController = InputController(
        onCellClick = { r, c -> onCellClick(r, c) },
        onCellLongClick = { r, c -> onCellLongClick(r, c) }
    )

    val rowsCount: Int
        get() = if (cols > 0) cells.size / cols else 8

    fun updateCells(newCells: List<Cell>) {
        cells = newCells
        notifyDataSetChanged()
    }

    fun getCellAt(position: Int): Cell? = cells.getOrNull(position)

    fun isSafeRevealed(row: Int, col: Int): Boolean {
        val rCount = rowsCount
        if (row !in 0 until rCount || col !in 0 until cols) return false
        val idx = row * cols + col
        val c = cells.getOrNull(idx) ?: return false
        return c.isRevealed && !c.hasMine
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CellViewHolder {
        val binding = ItemBoardCellBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return CellViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CellViewHolder, position: Int) {
        holder.bind(cells[position])
    }

    override fun getItemCount(): Int = cells.size

    inner class CellViewHolder(private val binding: ItemBoardCellBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(cell: Cell) {
            val context = binding.root.context
            val root = binding.cellRoot
            val container = binding.cellContainer
            val tv = binding.tvCell
            val iv = binding.ivCellIcon

            root.gridRow = cell.row
            root.totalRows = rowsCount

            val density = context.resources.displayMetrics.density
            val (gapDp, textSizeSp, iconPaddingDp) = when {
                cols <= 8 -> Triple(2.0f, 20f, 7)
                cols <= 10 -> Triple(1.6f, 16.5f, 5)
                else -> Triple(1.3f, 13.5f, 4)
            }
            val (cornerDp, strokeDp, lipDp) = when {
                cols <= 8 -> Triple(10f, 2.2f, 4.0f)
                cols <= 10 -> Triple(8.5f, 1.9f, 3.2f)
                else -> Triple(7f, 1.6f, 2.6f)
            }

            tv.textSize = textSizeSp
            val iconPadPx = (iconPaddingDp * density).toInt()
            val lipOffsetPx = (lipDp * 0.5f * density).toInt()
            iv.setPadding(iconPadPx, iconPadPx, iconPadPx, iconPadPx + lipOffsetPx)

            // Squishy cartoon press physics (Grindstone bounce!)
            container.setOnTouchListener { v, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        if (!cell.isRevealed || cell.adjacentMines > 0) {
                            v.animate()
                                .scaleX(0.86f)
                                .scaleY(0.86f)
                                .setDuration(55)
                                .start()
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setInterpolator(bounceInterpolator)
                            .setDuration(180)
                            .start()
                    }
                }
                false
            }

            inputController.attachTo(
                view = container,
                row = cell.row,
                col = cell.col
            )

            val inkColor = ContextCompat.getColor(context, R.color.cartoon_ink)

            if (cell.isRevealed) {
                if (cell.hasMine) {
                    // Chunky Crimson Cartoon Bomb Tile
                    container.background = CartoonBlockDrawable(
                        inkColor = inkColor,
                        faceColor = ContextCompat.getColor(context, R.color.cell_mine_bg),
                        lipColor = ContextCompat.getColor(context, R.color.cell_mine_lip),
                        rimColor = ContextCompat.getColor(context, R.color.cell_mine_stroke),
                        insetPx = gapDp * density,
                        cornerRadiusPx = cornerDp * density,
                        strokeWidthPx = strokeDp * density,
                        lipHeightPx = lipDp * density
                    )
                    tv.visibility = View.GONE
                    iv.visibility = View.VISIBLE
                    iv.setImageResource(R.drawable.ic_mine)
                    iv.clearColorFilter()
                } else {
                    // SEAMLESS REVEALED FLOOR: Transparent over SeamlessBoardDecoration's continuous vibrant blue!
                    container.setBackgroundColor(Color.TRANSPARENT)
                    iv.visibility = View.GONE
                    if (cell.adjacentMines > 0) {
                        tv.visibility = View.VISIBLE
                        tv.text = cell.adjacentMines.toString()
                        val colorRes = when (cell.adjacentMines) {
                            1 -> R.color.num_1
                            2 -> R.color.num_2
                            3 -> R.color.num_3
                            4 -> R.color.num_4
                            5 -> R.color.num_5
                            6 -> R.color.num_6
                            7 -> R.color.num_7
                            else -> R.color.num_8
                        }
                        tv.setTextColor(ContextCompat.getColor(context, colorRes))
                    } else {
                        tv.visibility = View.GONE
                        tv.text = ""
                    }
                }
            } else {
                tv.visibility = View.GONE
                if (cell.isFlagged) {
                    // Chunky Treasure-Gold Cartoon Block with Crimson Battle Flag!
                    container.background = CartoonBlockDrawable(
                        inkColor = inkColor,
                        faceColor = ContextCompat.getColor(context, R.color.cell_flag_face),
                        lipColor = ContextCompat.getColor(context, R.color.cell_flag_lip),
                        rimColor = ContextCompat.getColor(context, R.color.cell_flag_rim),
                        insetPx = gapDp * density,
                        cornerRadiusPx = cornerDp * density,
                        strokeWidthPx = strokeDp * density,
                        lipHeightPx = lipDp * density
                    )
                    iv.visibility = View.VISIBLE
                    iv.setImageResource(R.drawable.ic_flag_marker)
                    iv.clearColorFilter()
                } else {
                    // Chunky Biome Cartoon Block (Prat grass / Pomerar bark / Castell stone!)
                    val faceColor = visualTheme?.coveredFaceColor
                        ?: ContextCompat.getColor(context, R.color.cell_covered_face)
                    val lipColor = visualTheme?.coveredLipColor
                        ?: ContextCompat.getColor(context, R.color.cell_covered_lip)
                    val rimColor = visualTheme?.coveredRimColor
                        ?: ContextCompat.getColor(context, R.color.cell_covered_rim)
                    container.background = CartoonBlockDrawable(
                        inkColor = inkColor,
                        faceColor = faceColor,
                        lipColor = lipColor,
                        rimColor = rimColor,
                        insetPx = gapDp * density,
                        cornerRadiusPx = cornerDp * density,
                        strokeWidthPx = strokeDp * density,
                        lipHeightPx = lipDp * density
                    )
                    iv.visibility = View.GONE
                }
            }
        }
    }

    /**
     * Draws an individual chunky cartoon dungeon block with:
     * - Thick dark comic ink outline
     * - Solid 3D bottom lip
     * - Rich stone/gold/crimson face
     * - Top inner highlight rim + cute cartoon corner gloss dot!
     */
    private class CartoonBlockDrawable(
        inkColor: Int,
        faceColor: Int,
        lipColor: Int,
        rimColor: Int,
        private val insetPx: Float,
        private val cornerRadiusPx: Float,
        private val strokeWidthPx: Float,
        private val lipHeightPx: Float
    ) : Drawable() {

        private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = inkColor
        }
        private val lipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = lipColor
        }
        private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = rimColor
        }
        private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = faceColor
        }
        private val shinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = 0x3AFFFFFF
        }

        private val rect = RectF()

        override fun draw(canvas: Canvas) {
            val b = bounds
            if (b.isEmpty) return

            // 1. Thick black comic outline silhouette
            val outerL = b.left + insetPx
            val outerT = b.top + insetPx
            val outerR = b.right - insetPx
            val outerB = b.bottom - insetPx
            if (outerR <= outerL || outerB <= outerT) return

            rect.set(outerL, outerT, outerR, outerB)
            canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, inkPaint)

            // 2. Inner 3D bottom lip
            val innerL = outerL + strokeWidthPx
            val innerT = outerT + strokeWidthPx
            val innerR = outerR - strokeWidthPx
            val innerB = outerB - strokeWidthPx
            val innerRadius = (cornerRadiusPx - strokeWidthPx * 0.7f).coerceAtLeast(2f)
            if (innerR <= innerL || innerB <= innerT) return

            rect.set(innerL, innerT, innerR, innerB)
            canvas.drawRoundRect(rect, innerRadius, innerRadius, lipPaint)

            // 3. Top inner specular rim
            val faceB = (innerB - lipHeightPx).coerceAtLeast(innerT + 4f)
            rect.set(innerL, innerT, innerR, faceB)
            canvas.drawRoundRect(rect, innerRadius, innerRadius, rimPaint)

            // 4. Main chunky tile face
            val rimThickness = (strokeWidthPx * 0.85f).coerceAtLeast(1.5f)
            rect.set(innerL, (innerT + rimThickness).coerceAtMost(faceB), innerR, faceB)
            canvas.drawRoundRect(rect, innerRadius, innerRadius, facePaint)

            // 5. Cute cartoon top-left gloss oval
            val tileW = innerR - innerL
            if (tileW > 18f) {
                val shineW = (tileW * 0.24f).coerceAtMost(14f)
                val shineH = (shineW * 0.55f).coerceAtLeast(3f)
                val sx = innerL + tileW * 0.14f
                val sy = innerT + rimThickness + tileW * 0.08f
                rect.set(sx, sy, sx + shineW, sy + shineH)
                canvas.drawOval(rect, shinePaint)
            }
        }

        override fun setAlpha(alpha: Int) {
            facePaint.alpha = alpha
        }

        override fun setColorFilter(colorFilter: ColorFilter?) {
            facePaint.colorFilter = colorFilter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
