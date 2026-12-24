package com.decideit.app.feature.tools

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.decideit.app.R
import kotlin.math.min

class MagicOrbView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
        typeface = ResourcesCompat.getFont(context, R.font.fredoka_family) ?: Typeface.DEFAULT_BOLD
    }
    var label: String = "?"
        set(value) {
            field = value
            invalidate()
        }
    var glow: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        val radius = min(width, height) / 2f - 16f
        val cx = width / 2f
        val cy = height / 2f
        paint.color = 0x33000000
        canvas.drawCircle(cx + 4f, cy + 10f, radius, paint)
        paint.shader = LinearGradient(
            cx,
            cy - radius,
            cx,
            cy + radius,
            0xFFFFD6E6.toInt(),
            0xFFE85A8C.toInt(),
            Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, radius + glow * 8f, paint)
        paint.shader = null
        paint.color = 0x66FFFFFF
        canvas.drawCircle(cx - radius * 0.28f, cy - radius * 0.3f, radius * 0.18f, paint)
        textPaint.color = 0xFFFFFFFF.toInt()
        textPaint.textSize = radius * 0.28f
        canvas.drawText(label, cx, cy + textPaint.textSize * 0.35f, textPaint)
    }
}
