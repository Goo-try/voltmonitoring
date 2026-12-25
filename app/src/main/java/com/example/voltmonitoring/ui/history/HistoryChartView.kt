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
import kotlin.math.abs
import kotlin.math.roundToInt
import com.example.voltmonitoring.data.HistoryMinute
import java.util.Locale
import com.example.voltmonitoring.data.OutageEvent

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

    private val outagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = ContextCompat.getColor(context, R.color.event_red)
    }

    private val path = Path()
    private var samples: List<HistoryMinute>? = null
    private var outages: List<OutageEvent> = emptyList()

    fun setSamples(data: List<HistoryMinute>?) {
        samples = data
        invalidate()
    }

    fun setOutages(data: List<OutageEvent>) {
        outages = data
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
        val points = mutableListOf<ChartPoint>()
        var bucket = 0L
        var sum = 0
        var count = 0
        for (minute in data) {
            if (minute.avgTenths <= 0) continue
            val currentBucket = minute.epoch - minute.epoch % BUCKET_SECONDS
            if (count > 0 && currentBucket != bucket) {
                points += ChartPoint(bucket, sum / 10f / count)
                sum = 0
                count = 0
            }
            bucket = currentBucket
            sum += minute.avgTenths
            count++
        }
        if (count > 0) points += ChartPoint(bucket, sum / 10f / count)
        if (points.isEmpty()) return

        val ySpan = Y_MAX - Y_MIN

        // горизонтальные линии и шкала напряжения
        labelPaint.textAlign = Paint.Align.RIGHT
        for (i in 0..GRID_ROWS) {
            val y = top + plotH * i / GRID_ROWS
            canvas.drawLine(left, y, plotRight, y, gridPaint)

            val voltsValue = Y_MAX - ySpan * i / GRID_ROWS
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

        val dayStart = (points.first().epoch / SECONDS_PER_DAY) * SECONDS_PER_DAY
        path.reset()
        var prevEpoch = -1L
        for (point in points) {
            val x = left + plotW * (point.epoch - dayStart).toFloat() / SECONDS_PER_DAY
            val y = (top + plotH * (Y_MAX - point.volts) / ySpan).coerceIn(top, plotBottom)
            if (prevEpoch >= 0 && point.epoch - prevEpoch <= BUCKET_SECONDS) {
                path.lineTo(x, y)
            } else {
                path.moveTo(x, y)
            }
            prevEpoch = point.epoch
        }

        if (points.size == 1) {
            val point = points.first()
            val x = left + plotW * (point.epoch - dayStart).toFloat() / SECONDS_PER_DAY
            val y = (top + plotH * (Y_MAX - point.volts) / ySpan).coerceIn(top, plotBottom)
            canvas.drawPoint(x, y, linePaint)
        } else {
            canvas.drawPath(path, linePaint)
        }

        for (event in outages) {
            val point = points.minByOrNull { abs(it.epoch - event.epoch) } ?: continue
            if (abs(point.epoch - event.epoch) > BUCKET_SECONDS) continue
            val x = left + plotW * (point.epoch - dayStart).toFloat() / SECONDS_PER_DAY
            val y = (top + plotH * (Y_MAX - point.volts) / ySpan).coerceIn(top, plotBottom)
            canvas.drawCircle(x, y, OUTAGE_RADIUS * density, outagePaint)
        }
    }

    private data class ChartPoint(val epoch: Long, val volts: Float)

    private companion object {
        const val GRID_ROWS = 4
        const val GRID_COLS = 4
        const val HOURS_PER_DAY = 24
        const val SECONDS_PER_DAY = 86_400L
        const val BUCKET_SECONDS = 600L
        const val Y_MIN = 210f
        const val Y_MAX = 250f
        const val OUTAGE_RADIUS = 3f
    }
}
