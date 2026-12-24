package com.decideit.app.feature.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import com.decideit.app.R
import kotlin.math.min

class DiceBoardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val rect = RectF()
    private var faces: List<Int> = listOf(1, 1)
    private var sides: Int = 6
    var rolling: Boolean = false
        set(value) {
            field = value
            invalidate()
        }
    var wobble: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    fun show(faces: List<Int>, sides: Int) {
        this.faces = faces.ifEmpty { listOf(1) }
        this.sides = sides
        contentDescription = this.faces.joinToString()
        invalidate()
    }

    fun showIdle(count: Int, sides: Int) {
        show(List(count.coerceIn(1, 6)) { 1 }, sides)
    }

    override fun onDraw(canvas: Canvas) {
        val count = faces.size.coerceAtLeast(1)
        val columns = if (count <= 3) count else 3
        val rows = (count + columns - 1) / columns
        val gap = resources.getDimension(R.dimen.spacing_md)
        val cell = min(
            (width - gap * (columns + 1)) / columns,
            (height - gap * (rows + 1)) / rows,
        ).coerceAtLeast(1f)
        val totalWidth = columns * cell + (columns - 1) * gap
        val totalHeight = rows * cell + (rows - 1) * gap
        val originX = (width - totalWidth) / 2f
        val originY = (height - totalHeight) / 2f
        pipPaint.color = context.getColor(R.color.md_theme_onSurface)
        textPaint.color = context.getColor(R.color.md_theme_onSurface)
        textPaint.textSize = cell * 0.36f
        faces.forEachIndexed { index, value ->
            val column = index % columns
            val row = index / columns
            val left = originX + column * (cell + gap)
            val top = originY + row * (cell + gap)
            canvas.save()
            val cx = left + cell / 2f
            val cy = top + cell / 2f
            if (rolling) {
                canvas.rotate(wobble * (if (index % 2 == 0) 1f else -1f), cx, cy)
                canvas.scale(1f + wobble / 80f, 1f - wobble / 120f, cx, cy)
            }
            rect.set(left, top, left + cell, top + cell)
            canvas.drawRoundRect(rect.left + 4f, rect.top + 8f, rect.right + 4f, rect.bottom + 8f, cell * 0.18f, cell * 0.18f, shadowPaint)
            facePaint.shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                0xFFFFFFFF.toInt(),
                context.getColor(R.color.md_theme_primaryContainer),
                Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(rect, cell * 0.18f, cell * 0.18f, facePaint)
            facePaint.shader = null
            if (sides == 6 && value in 1..6) {
                drawPips(canvas, rect, value)
            } else {
                canvas.drawText(value.toString(), rect.centerX(), rect.centerY() + textPaint.textSize * 0.35f, textPaint)
            }
            canvas.restore()
        }
    }

    private fun drawPips(canvas: Canvas, face: RectF, value: Int) {
        val radius = face.width() * 0.07f
        val inset = face.width() * 0.24f
        val left = face.left + inset
        val right = face.right - inset
        val top = face.top + inset
        val bottom = face.bottom - inset
        val cx = face.centerX()
        val cy = face.centerY()
        fun pip(x: Float, y: Float) = canvas.drawCircle(x, y, radius, pipPaint)
        if (value % 2 == 1) pip(cx, cy)
        if (value >= 2) {
            pip(left, top)
            pip(right, bottom)
        }
        if (value >= 4) {
            pip(right, top)
            pip(left, bottom)
        }
        if (value == 6) {
            pip(left, cy)
            pip(right, cy)
        }
    }
}
