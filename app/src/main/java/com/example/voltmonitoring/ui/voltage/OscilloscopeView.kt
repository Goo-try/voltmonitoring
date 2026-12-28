package com.example.voltmonitoring.ui.voltage

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.example.voltmonitoring.R
import kotlin.math.abs
import android.animation.ValueAnimator
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.withClip

class OscilloscopeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density

    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = density
        color = ContextCompat.getColor(context, R.color.scope_grid)
    }

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * density
        color = ContextCompat.getColor(context, R.color.scope_line)
    }

    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.on_surface_variant)
        textSize = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_SP, 9f, resources.displayMetrics
        )
    }

    private val path = Path()
    private var samples: FloatArray? = null
    private var revealAnimator: ValueAnimator? = null
    private var revealProgress = 1f
    var animateFirstReveal = true

    fun setSamples(data: FloatArray?) {
        val hadSamples = samples != null
        samples = data

        if (data == null) {
            revealAnimator?.cancel()
            revealAnimator = null
            revealProgress = 1f
        } else if (animateFirstReveal && !hadSamples && revealProgress >= 1f) {
            startReveal()
        }

        invalidate()
    }

    private fun startReveal() {
        animateFirstReveal = false
        revealProgress = 0f
        revealAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 3000
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                revealProgress = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val left = 33f * density
        val top = 8f * density
        val right = 33f * density
        val bottom = 18f * density
        val plotW = w - left - right
        val plotH = h - top - bottom
        if (plotW <= 0f || plotH <= 0f) return
        val plotRight = left + plotW
        val plotBottom = top + plotH

        // горизонтальные линии и шкала напряжения
        labelPaint.textAlign = Paint.Align.RIGHT
        for (i in 0..GRID_ROWS) {
            val y = top + plotH * i / GRID_ROWS
            canvas.drawLine(left, y, plotRight, y, gridPaint)

            val volts = (MAX_ABS_VOLTS * (1f - 2f * i / GRID_ROWS)).toInt()
            val sign = when {
                volts > 0 -> "+"
                volts < 0 -> "−"
                else -> ""
            }
            val unit = if (i == 0 || i == GRID_ROWS) " В" else ""
            val text = "$sign${abs(volts)}$unit"
            canvas.drawText(
                text,
                left - 4f * density,
                y - (labelPaint.ascent() + labelPaint.descent()) / 2f,
                labelPaint
            )
        }

        // вертикальные линии и шкала времени
        labelPaint.textAlign = Paint.Align.CENTER
        for (i in 0..GRID_COLS) {
            val x = left + plotW * i / GRID_COLS
            canvas.drawLine(x, top, x, plotBottom, gridPaint)

            if (i % 2 == 0) {
                val ms = WINDOW_MS * i / GRID_COLS
                if (i == GRID_COLS) {
                    labelPaint.textAlign = Paint.Align.RIGHT
                    canvas.drawText("$ms мс", x, h - 4f * density, labelPaint)
                    labelPaint.textAlign = Paint.Align.CENTER
                } else {
                    canvas.drawText("$ms", x, h - 4f * density, labelPaint)
                }
            }
        }

        val data = samples ?: return
        if (data.size < 2) return

        val count = minOf(WINDOW_SAMPLES, data.size)
        val start = data.size - count
        val centerY = top + plotH / 2f
        val half = plotH / 2f

        path.reset()
        for (i in 0 until count) {
            val x = left + plotW * i / (count - 1)
            val value = (data[start + i] / MAX_ABS_VOLTS).coerceIn(-1f, 1f)
            val y = centerY - value * half
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.withClip(left, top, left + plotW * revealProgress, plotBottom) {
            drawPath(path, linePaint)
        }
    }

    override fun onDetachedFromWindow() {
        revealAnimator?.cancel()
        revealAnimator = null
        super.onDetachedFromWindow()
    }

    private companion object {
        const val WINDOW_SAMPLES = 400
        const val WINDOW_MS = 80
        const val GRID_ROWS = 4
        const val GRID_COLS = 8
        const val MAX_ABS_VOLTS = 400f
    }
}
