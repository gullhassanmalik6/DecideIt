package com.decideit.app.feature.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import com.decideit.app.R
import com.decideit.app.domain.random.BunnyRaceRules
import kotlin.math.hypot
import kotlin.math.min

class BunnyBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    data class Bunny(
        val name: String,
        var cell: Int,
        val color: Int,
    )

    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val snakePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val board = RectF()
    private val cellRect = RectF()
    var bunnies: List<Bunny> = emptyList()
        set(value) {
            field = value
            invalidate()
        }
    var activeIndex: Int = 0
        set(value) {
            field = value
            invalidate()
        }
    var hissHead: Int? = null
        set(value) {
            field = value
            invalidate()
        }
    var onBunnyTapped: ((Int) -> Unit)? = null

    override fun onDraw(canvas: Canvas) {
        val size = min(width, height).toFloat()
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        board.set(left, top, left + size, top + size)
        val cell = size / 10f
        textPaint.textSize = cell * 0.28f
        for (number in 1..100) {
            val (col, row) = cellPos(number)
            cellRect.set(
                board.left + col * cell,
                board.top + row * cell,
                board.left + (col + 1) * cell,
                board.top + (row + 1) * cell,
            )
            val pink = (row + col) % 2 == 0
            cellPaint.color = context.getColor(if (pink) R.color.board_pink else R.color.board_blue)
            canvas.drawRect(cellRect, cellPaint)
            textPaint.color = context.getColor(R.color.md_theme_onSurface)
            canvas.drawText(number.toString(), cellRect.centerX(), cellRect.top + cell * 0.32f, textPaint)
        }
        drawSnakes(canvas, cell)
        bunnies.forEachIndexed { index, bunny ->
            if (bunny.cell <= 0) return@forEachIndexed
            val (cx, cy) = cellCenter(bunny.cell, cell)
            drawBunny(canvas, cx, cy + cell * 0.12f, cell * 0.28f, bunny.color, index == activeIndex)
        }
        hissHead?.let { head ->
            val (cx, cy) = cellCenter(head, cell)
            fill.color = 0x66E85A8C
            canvas.drawCircle(cx, cy, cell * 0.42f, fill)
        }
    }

    override fun performClick(): Boolean {
        super.performClick()
        if (activeIndex !in bunnies.indices) return false
        onBunnyTapped?.invoke(activeIndex)
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked != MotionEvent.ACTION_DOWN) return true
        val size = min(width, height).toFloat()
        val cell = size / 10f
        bunnies.forEachIndexed { index, bunny ->
            if (bunny.cell <= 0) return@forEachIndexed
            val (cx, cy) = cellCenter(bunny.cell, cell)
            if (hypot(event.x - cx, event.y - cy) <= cell * 0.48f) {
                if (index == activeIndex) performClick()
                return true
            }
        }
        return true
    }

    private fun drawSnakes(canvas: Canvas, cell: Float) {
        val colors = intArrayOf(0xFF2F8F6B.toInt(), 0xFF3D8BDB.toInt(), 0xFFD97706.toInt(), 0xFFB84D8A.toInt())
        BunnyRaceRules.snakes.entries.forEachIndexed { index, (head, tail) ->
            val (hx, hy) = cellCenter(head, cell)
            val (tx, ty) = cellCenter(tail, cell)
            snakePaint.color = colors[index % colors.size]
            snakePaint.strokeWidth = cell * 0.16f
            val path = Path()
            path.moveTo(hx, hy)
            path.cubicTo(hx + cell * 0.8f, hy + cell * 0.4f, tx - cell * 0.8f, ty - cell * 0.4f, tx, ty)
            canvas.drawPath(path, snakePaint)
            fill.color = colors[index % colors.size]
            canvas.drawCircle(hx, hy, cell * 0.16f, fill)
            canvas.drawCircle(hx - cell * 0.06f, hy - cell * 0.04f, cell * 0.035f, textPaint.apply { color = 0xFFFFFFFF.toInt() })
            canvas.drawCircle(hx + cell * 0.06f, hy - cell * 0.04f, cell * 0.035f, textPaint)
            if (hissHead == head) {
                snakePaint.strokeWidth = cell * 0.05f
                canvas.drawLine(hx, hy + cell * 0.12f, hx, hy + cell * 0.28f, snakePaint)
            }
        }
    }

    private fun drawBunny(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int, active: Boolean) {
        fill.color = 0x33000000
        canvas.drawCircle(cx + 2f, cy + 4f, radius, fill)
        fill.color = color
        canvas.drawOval(cx - radius * 0.38f, cy - radius * 1.35f, cx - radius * 0.08f, cy - radius * 0.35f, fill)
        canvas.drawOval(cx + radius * 0.08f, cy - radius * 1.35f, cx + radius * 0.38f, cy - radius * 0.35f, fill)
        canvas.drawCircle(cx, cy, radius, fill)
        fill.color = 0xFFFFFFFF.toInt()
        canvas.drawCircle(cx - radius * 0.28f, cy - radius * 0.08f, radius * 0.16f, fill)
        canvas.drawCircle(cx + radius * 0.28f, cy - radius * 0.08f, radius * 0.16f, fill)
        fill.color = 0xFF4A2434.toInt()
        canvas.drawCircle(cx - radius * 0.28f, cy - radius * 0.08f, radius * 0.07f, fill)
        canvas.drawCircle(cx + radius * 0.28f, cy - radius * 0.08f, radius * 0.07f, fill)
        fill.color = 0xFFFF8FB8.toInt()
        canvas.drawCircle(cx, cy + radius * 0.18f, radius * 0.1f, fill)
        if (active) {
            snakePaint.color = 0xFFE85A8C.toInt()
            snakePaint.strokeWidth = 4f
            snakePaint.style = Paint.Style.STROKE
            canvas.drawCircle(cx, cy, radius + 6f, snakePaint)
        }
    }

    private fun cellPos(number: Int): Pair<Int, Int> {
        val index = number - 1
        val rowFromBottom = index / 10
        val colInRow = index % 10
        val col = if (rowFromBottom % 2 == 0) colInRow else 9 - colInRow
        val row = 9 - rowFromBottom
        return col to row
    }

    private fun cellCenter(number: Int, cell: Float): Pair<Float, Float> {
        val (col, row) = cellPos(number)
        return board.left + (col + 0.5f) * cell to board.top + (row + 0.5f) * cell
    }
}
