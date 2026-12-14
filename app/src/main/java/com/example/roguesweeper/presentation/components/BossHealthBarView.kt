package com.example.roguesweeper.presentation.components

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import com.example.roguesweeper.domain.model.BossHpBarStyle

/**
 * Barra de vida cartoon per als Caps de cada món.
 * En el Món 2 (Bomba Poma), es dibuixa com la TIJA DE LA POMA amb fulla verda a la base
 * i una espurna de metxa encesa a la punta que es va consumint a mesura que baixa la vida!
 */
class BossHealthBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var barStyle: BossHpBarStyle = BossHpBarStyle.MILITARY
    private var displayedProgress: Float = 1.0f
    private var animator: ValueAnimator? = null

    private val density = resources.displayMetrics.density

    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#120D1D")
    }
    private val inkStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#120D1D")
        strokeWidth = 2.6f * density
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#1D162E")
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x45FFFFFF
    }
    private val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#4CE036")
    }
    private val sparkOuterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FF3B5C")
    }
    private val sparkCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FFF066")
    }

    private val rect = RectF()
    private val path = Path()

    fun setStyle(style: BossHpBarStyle) {
        barStyle = style
        invalidate()
    }

    fun setProgress(progress: Float, animate: Boolean = true) {
        val target = progress.coerceIn(0f, 1f)
        animator?.cancel()
        if (!animate) {
            displayedProgress = target
            invalidate()
            return
        }
        animator = ValueAnimator.ofFloat(displayedProgress, target).apply {
            duration = 240L
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                displayedProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width <= 0 || height <= 0) return

        if (barStyle == BossHpBarStyle.APPLE_STEM) {
            drawAppleStemBar(canvas)
        } else {
            drawStandardCartoonBar(canvas)
        }
    }

    private fun drawStandardCartoonBar(canvas: Canvas) {
        val stroke = 2.5f * density
        val radius = height * 0.48f
        val pad = 2f * density

        // Outer black comic border
        rect.set(pad, pad, width - pad, height - pad)
        canvas.drawRoundRect(rect, radius, radius, inkPaint)

        // Recessed dark track
        val innerL = pad + stroke
        val innerT = pad + stroke
        val innerR = width - pad - stroke
        val innerB = height - pad - stroke
        val innerRadius = (radius - stroke).coerceAtLeast(2f)
        rect.set(innerL, innerT, innerR, innerB)
        canvas.drawRoundRect(rect, innerRadius, innerRadius, trackPaint)

        if (displayedProgress <= 0.005f) return

        fillPaint.color = when (barStyle) {
            BossHpBarStyle.MILITARY -> Color.parseColor("#54D13B")
            BossHpBarStyle.DRAGON_FLAME -> Color.parseColor("#FF3B5C")
            BossHpBarStyle.APPLE_STEM -> Color.parseColor("#8A4F26")
        }

        val maxFillW = (innerR - innerL).coerceAtLeast(0f)
        val fillW = (maxFillW * displayedProgress).coerceAtLeast(innerRadius * 1.4f).coerceAtMost(maxFillW)
        rect.set(innerL, innerT, innerL + fillW, innerB)
        canvas.drawRoundRect(rect, innerRadius, innerRadius, fillPaint)

        // Top specular cartoon gloss strip
        val glossH = (innerB - innerT) * 0.34f
        rect.set(innerL + 2f * density, innerT + 1.2f * density, innerL + fillW - 2f * density, innerT + 1.2f * density + glossH)
        if (rect.width() > 4f) {
            canvas.drawRoundRect(rect, innerRadius * 0.6f, innerRadius * 0.6f, glossPaint)
        }
    }

    private fun drawAppleStemBar(canvas: Canvas) {
        val cy = height * 0.54f
        val stemH = (height * 0.46f).coerceAtLeast(7f * density)
        val stroke = 2.4f * density

        val startX = 16f * density
        val endX = width - 12f * density
        val totalLen = (endX - startX).coerceAtLeast(10f)

        // 1. Burned / Ash Stem Track (dark charred wood outline)
        rect.set(startX - stroke, cy - stemH / 2f - stroke, endX + stroke, cy + stemH / 2f + stroke)
        canvas.drawRoundRect(rect, stemH, stemH, inkPaint)

        trackPaint.color = Color.parseColor("#2A1B17")
        rect.set(startX, cy - stemH / 2f, endX, cy + stemH / 2f)
        canvas.drawRoundRect(rect, stemH * 0.8f, stemH * 0.8f, trackPaint)

        // 2. Remaining Wooden Apple Stem (shortens toward the apple leaf base as HP drops!)
        if (displayedProgress > 0.005f) {
            val activeLen = (totalLen * displayedProgress).coerceAtLeast(stemH * 0.8f).coerceAtMost(totalLen)
            val tipX = startX + activeLen

            // Outer comic outline around live wooden stem
            rect.set(startX - stroke * 0.6f, cy - stemH / 2f - stroke * 0.6f, tipX + stroke * 0.6f, cy + stemH / 2f + stroke * 0.6f)
            canvas.drawRoundRect(rect, stemH, stemH, inkPaint)

            // Warm wooden stem body
            fillPaint.color = Color.parseColor("#8F5126")
            rect.set(startX, cy - stemH / 2f, tipX, cy + stemH / 2f)
            canvas.drawRoundRect(rect, stemH * 0.8f, stemH * 0.8f, fillPaint)

            // Bark highlight along top of stem
            glossPaint.color = Color.parseColor("#BA7543")
            rect.set(startX + 2f * density, cy - stemH * 0.36f, tipX - 2f * density, cy - stemH * 0.06f)
            if (rect.width() > 3f) {
                canvas.drawRoundRect(rect, stemH * 0.4f, stemH * 0.4f, glossPaint)
            }

            // 3. Blazing Fuse Spark burning right at the tip of the stem!
            val sparkR = stemH * 0.92f
            drawCartoonSpark(canvas, tipX, cy, sparkR)
        }

        // 4. Cute Green Apple Leaf sprouting at the left root of the stem!
        path.reset()
        val lx = startX + 2f * density
        val ly = cy
        path.moveTo(lx, ly)
        path.cubicTo(
            lx - 6f * density, ly - 10f * density,
            lx - 15f * density, ly - 7f * density,
            lx - 14f * density, ly + 1f * density
        )
        path.cubicTo(
            lx - 10f * density, ly + 7f * density,
            lx - 3f * density, ly + 5f * density,
            lx, ly
        )
        path.close()
        canvas.drawPath(path, leafPaint)
        canvas.drawPath(path, inkStrokePaint)
    }

    private fun drawCartoonSpark(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        path.reset()
        val inner = r * 0.42f
        path.moveTo(cx, cy - r)
        path.lineTo(cx + inner, cy - inner)
        path.lineTo(cx + r, cy)
        path.lineTo(cx + inner, cy + inner)
        path.lineTo(cx, cy + r)
        path.lineTo(cx - inner, cy + inner)
        path.lineTo(cx - r, cy)
        path.lineTo(cx - inner, cy - inner)
        path.close()

        canvas.drawPath(path, sparkOuterPaint)
        canvas.drawPath(path, inkStrokePaint)
        canvas.drawCircle(cx, cy, r * 0.34f, sparkCorePaint)
    }
}
