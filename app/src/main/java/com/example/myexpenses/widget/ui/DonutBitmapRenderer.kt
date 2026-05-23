package com.example.myexpenses.widget.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import java.util.concurrent.ConcurrentHashMap

object DonutBitmapRenderer {

    private data class Key(val income: Long, val expense: Long, val sizePx: Int)

    private val cache = ConcurrentHashMap<Key, Bitmap>()

    fun render(income: Long, expense: Long, sizePx: Int): Bitmap {
        val key = Key(income, expense, sizePx)
        cache[key]?.takeUnless { it.isRecycled }?.let { return it }

        val bmp = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bmp)

        val strokePx = sizePx * (10f / 110f)
        val inset = strokePx / 2f
        val rect = RectF(inset, inset, sizePx - inset, sizePx - inset)

        // Track
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = WidgetTokens.DonutTrack.toArgb()
        }
        canvas.drawCircle(sizePx / 2f, sizePx / 2f, rect.width() / 2f, track)

        val total = income + expense
        if (total > 0L) {
            val incomeSweep = (income.toFloat() / total) * 360f
            val expenseSweep = (expense.toFloat() / total) * 360f
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                strokeCap = Paint.Cap.ROUND
            }
            if (income > 0L) {
                arcPaint.color = WidgetTokens.Income.toArgb()
                canvas.drawArc(rect, -90f, incomeSweep, false, arcPaint)
            }
            if (expense > 0L) {
                arcPaint.color = WidgetTokens.Expense.toArgb()
                canvas.drawArc(rect, -90f + incomeSweep, expenseSweep, false, arcPaint)
            }
        }

        cache[key] = bmp
        return bmp
    }
}
