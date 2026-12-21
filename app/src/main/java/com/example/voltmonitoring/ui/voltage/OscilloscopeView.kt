package com.example.voltmonitoring.ui.voltage

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.example.voltmonitoring.R

class OscilloscopeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f * resources.displayMetrics.density
        color = ContextCompat.getColor(context, R.color.scope_line)
    }

    private val path = Path()
    private var samples: FloatArray? = null

    fun setSamples(data: FloatArray?) {
        samples = data
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val data = samples ?: return
        if (data.size < 2) return

        val half = h / 2f
        path.reset()
        for (i in data.indices) {
            val x = w * i / (data.size - 1)
            val y = half - (data[i] / MAX_ABS_VOLTS).coerceIn(-1f, 1f) * half
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        canvas.drawPath(path, linePaint)
    }

    private companion object {
        const val MAX_ABS_VOLTS = 400f
    }
}
