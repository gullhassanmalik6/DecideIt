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

class LudoDiceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private val facePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pipPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33000000 }
    private val rect = RectF()
    var face: Int = 1
        set(value) {
            field = value.coerceIn(1, 6)
            contentDescription = context.getString(R.string.bunny_dice_value, field)
            invalidate()
        }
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

    init {
        isClickable = true
        isFocusable = true
        contentDescription = context.getString(R.string.bunny_dice_value, 1)
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat() * 0.78f
        val left = (width - size) / 2f
        val top = (height - size) / 2f
        rect.set(left, top, left + size, top + size)
        canvas.save()
        if (rolling) {
            canvas.rotate(wobble, rect.centerX(), rect.centerY())
            canvas.scale(1.04f, 0.96f, rect.centerX(), rect.centerY())
        }
        canvas.drawRoundRect(rect.left + 5f, rect.top + 8f, rect.right + 5f, rect.bottom + 8f, size * 0.2f, size * 0.2f, shadowPaint)
        facePaint.shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, 0xFFFFFFFF.toInt(), 0xFFFFD6E6.toInt(), Shader.TileMode.CLAMP)
        canvas.drawRoundRect(rect, size * 0.2f, size * 0.2f, facePaint)
        facePaint.shader = null
        pipPaint.color = context.getColor(R.color.md_theme_onSurface)
        drawPips(canvas, rect, face)
        canvas.restore()
    }

    private fun drawPips(canvas: Canvas, faceRect: RectF, value: Int) {
        val radius = faceRect.width() * 0.08f
        val inset = faceRect.width() * 0.24f
        val left = faceRect.left + inset
        val right = faceRect.right - inset
        val top = faceRect.top + inset
        val bottom = faceRect.bottom - inset
        val cx = faceRect.centerX()
        val cy = faceRect.centerY()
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
