package com.example.roguesweeper.presentation.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import com.example.roguesweeper.R

/**
 * TextView amb contorn negre gruixut d'estil còmic / cartoon (estil Grindstone)
 * i ombra dura inferior per fer que números, títols i botons tinguin molta personalitat.
 */
class CartoonTextView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.textViewStyle
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var strokeColor: Int = ContextCompat.getColor(context, R.color.cartoon_ink)
    private var strokeWidthPx: Float = 3.5f * resources.displayMetrics.density
    private var shadowOffsetPx: Float = 2f * resources.displayMetrics.density
    private var isDrawingOutline = false

    init {
        if (attrs != null) {
            val a = context.obtainStyledAttributes(attrs, R.styleable.CartoonTextView)
            strokeColor = a.getColor(R.styleable.CartoonTextView_cartoonStrokeColor, strokeColor)
            strokeWidthPx = a.getDimension(R.styleable.CartoonTextView_cartoonStrokeWidth, strokeWidthPx)
            shadowOffsetPx = a.getDimension(R.styleable.CartoonTextView_cartoonShadowOffset, shadowOffsetPx)
            a.recycle()
        }
        // Extra breathing room so thick comic strokes never clip at view edges
        val extraPad = (strokeWidthPx * 0.6f).toInt()
        setPadding(
            paddingLeft + extraPad,
            paddingTop + extraPad,
            paddingRight + extraPad,
            paddingBottom + extraPad + shadowOffsetPx.toInt()
        )
    }

    override fun invalidate() {
        if (isDrawingOutline) return
        super.invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (strokeWidthPx <= 0f || text.isNullOrEmpty()) {
            super.onDraw(canvas)
            return
        }

        val fillColor = currentTextColor
        val textPaint = paint
        isDrawingOutline = true

        try {
            textPaint.strokeJoin = Paint.Join.ROUND
            textPaint.strokeCap = Paint.Cap.ROUND

            // 1. Hard cartoon drop-shadow pass
            if (shadowOffsetPx > 0f) {
                canvas.save()
                canvas.translate(0f, shadowOffsetPx)
                textPaint.style = Paint.Style.FILL_AND_STROKE
                textPaint.strokeWidth = strokeWidthPx
                setTextColor(strokeColor)
                super.onDraw(canvas)
                canvas.restore()
            }

            // 2. Thick comic ink outline pass
            textPaint.style = Paint.Style.STROKE
            textPaint.strokeWidth = strokeWidthPx
            setTextColor(strokeColor)
            super.onDraw(canvas)

            // 3. Vibrant interior fill pass
            textPaint.style = Paint.Style.FILL
            textPaint.strokeWidth = 0f
            setTextColor(fillColor)
            super.onDraw(canvas)
        } finally {
            isDrawingOutline = false
        }
    }
}
