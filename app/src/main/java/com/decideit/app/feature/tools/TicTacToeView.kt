package com.decideit.app.feature.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.decideit.app.R
import com.decideit.app.domain.random.TicTacToeGame

class TicTacToeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    val game = TicTacToeGame()
    var onMove: (() -> Unit)? = null
    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 8f
        strokeCap = Paint.Cap.ROUND
    }
    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 12f
        strokeCap = Paint.Cap.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    fun reset() {
        game.reset()
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        val cell = size / 3f
        fill.color = context.getColor(R.color.md_theme_surfaceContainerHigh)
        canvas.drawRoundRect(left, top, left + size, top + size, 28f, 28f, fill)
        linePaint.color = context.getColor(R.color.md_theme_primary)
        for (i in 1..2) {
            canvas.drawLine(left + cell * i, top + 16f, left + cell * i, top + size - 16f, linePaint)
            canvas.drawLine(left + 16f, top + cell * i, left + size - 16f, top + cell * i, linePaint)
        }
        for (index in 0..8) {
            val col = index % 3
            val row = index / 3
            val cx = left + col * cell + cell / 2f
            val cy = top + row * cell + cell / 2f
            when (game.cells[index]) {
                1 -> {
                    markPaint.color = 0xFFE85A8C.toInt()
                    val inset = cell * 0.28f
                    canvas.drawLine(cx - inset, cy - inset, cx + inset, cy + inset, markPaint)
                    canvas.drawLine(cx + inset, cy - inset, cx - inset, cy + inset, markPaint)
                }
                2 -> {
                    markPaint.color = 0xFF3D8BDB.toInt()
                    canvas.drawCircle(cx, cy, cell * 0.24f, markPaint)
                }
            }
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return true
        val size = minOf(width, height).toFloat()
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        if (event.x < left || event.y < top || event.x > left + size || event.y > top + size) return true
        val cell = size / 3f
        val col = ((event.x - left) / cell).toInt().coerceIn(0, 2)
        val row = ((event.y - top) / cell).toInt().coerceIn(0, 2)
        if (game.play(row * 3 + col)) {
            invalidate()
            onMove?.invoke()
        }
        return true
    }
}
