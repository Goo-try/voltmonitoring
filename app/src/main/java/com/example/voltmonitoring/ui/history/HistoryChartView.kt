package com.example.voltmonitoring.ui.history

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import androidx.core.content.ContextCompat
import com.example.voltmonitoring.R
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import com.example.voltmonitoring.data.HistoryMinute
import java.util.Locale

class HistoryChartView @JvmOverloads constructor(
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
    private var samples: List<HistoryMinute>? = null

    fun setSamples(data: List<HistoryMinute>?) {
        samples = data
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val left = 33f * density
        val top = 8f * density
        val right = 8f * density
        val bottom = 22f * density
        val plotW = w - left - right
        val plotH = h - top - bottom
        if (plotW <= 0f || plotH <= 0f) return
        val plotRight = left + plotW
        val plotBottom = top + plotH

        val data = samples ?: return
        var minVolts = Float.MAX_VALUE
        var maxVolts = -Float.MAX_VALUE
        var firstEpoch = -1L
        var count = 0
        for (minute in data) {
            if (minute.avgTenths <= 0) continue
            val volts = minute.avgTenths / 10f
            if (volts < minVolts) minVolts = volts
            if (volts > maxVolts) maxVolts = volts
            if (firstEpoch < 0) firstEpoch = minute.epoch
            count++
        }
        if (count == 0) return

        val pad = maxOf((maxVolts - minVolts) * 0.15f, 2f)
        val yMin = floor(minVolts - pad)
        val yMax = ceil(maxVolts + pad)
        val ySpan = yMax - yMin

        // горизонтальные линии и шкала напряжения
        labelPaint.textAlign = Paint.Align.RIGHT
        for (i in 0..GRID_ROWS) {
            val y = top + plotH * i / GRID_ROWS
            canvas.drawLine(left, y, plotRight, y, gridPaint)

            val voltsValue = yMax - ySpan * i / GRID_ROWS
            val unit = if (i == 0) " В" else ""
            canvas.drawText(
                "${voltsValue.roundToInt()}$unit",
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

            labelPaint.textAlign = when (i) {
                0 -> Paint.Align.LEFT
                GRID_COLS -> Paint.Align.RIGHT
                else -> Paint.Align.CENTER
            }
            val hour = HOURS_PER_DAY * i / GRID_COLS % HOURS_PER_DAY
            canvas.drawText(
                String.format(Locale.ROOT, "%02d:00", hour),
                x,
                h - 4f * density,
                labelPaint
            )
        }

        val dayStart = (firstEpoch / SECONDS_PER_DAY) * SECONDS_PER_DAY
        path.reset()
        var prevEpoch = -1L
        var lastX = 0f
        var lastY = 0f
        var drawn = 0
        for (minute in data) {
            if (minute.avgTenths <= 0) continue
            val x = left + plotW * (minute.epoch - dayStart).toFloat() / SECONDS_PER_DAY
            val y = top + plotH * (yMax - minute.avgTenths / 10f) / ySpan
            if (prevEpoch >= 0 && minute.epoch - prevEpoch <= 60L) {
                path.lineTo(x, y)
            } else {
                path.moveTo(x, y)
            }
            prevEpoch = minute.epoch
            lastX = x
            lastY = y
            drawn++
        }

        if (drawn == 1) {
            canvas.drawPoint(lastX, lastY, linePaint)
        } else {
            canvas.drawPath(path, linePaint)
        }
    }

    private companion object {
        const val GRID_ROWS = 4
        const val GRID_COLS = 4
        const val HOURS_PER_DAY = 24
        const val SECONDS_PER_DAY = 86_400L
    }
}
