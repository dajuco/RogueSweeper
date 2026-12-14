package com.example.roguesweeper.presentation.components

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout

/**
 * Contenidor de casella que garanteix una alçada exacta per fila dins del RecyclerView
 * per evitar qualsevol escletxa d'1 píxel entre columnes i files.
 */
class BoardCellLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    var gridRow: Int = 0
    var totalRows: Int = 8

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val widthSize = MeasureSpec.getSize(widthMeasureSpec)
        val parentView = parent as? View
        val usableParentHeight = if (parentView != null) {
            parentView.height - parentView.paddingTop - parentView.paddingBottom
        } else {
            0
        }

        val exactHeight = if (usableParentHeight > 0 && totalRows > 0) {
            val y0 = (usableParentHeight * gridRow) / totalRows
            val y1 = (usableParentHeight * (gridRow + 1)) / totalRows
            y1 - y0
        } else {
            widthSize
        }

        val exactHeightSpec = MeasureSpec.makeMeasureSpec(exactHeight, MeasureSpec.EXACTLY)
        super.onMeasure(widthMeasureSpec, exactHeightSpec)
    }
}
