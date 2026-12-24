package com.decideit.app.core.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin
import kotlin.random.Random

class ConfettiView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {
    private data class Bit(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        val color: Int,
        val size: Float,
        var spin: Float,
    )

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bits = mutableListOf<Bit>()
    private var running = false
    private val colors = intArrayOf(
        0xFFE85A8C.toInt(),
        0xFFFF8FB8.toInt(),
        0xFF7EB6E8.toInt(),
        0xFFF4B942.toInt(),
        0xFFFFFFFF.toInt(),
        0xFFB388FF.toInt(),
    )

    fun burst() {
        bits.clear()
        val w = width.coerceAtLeast(1).toFloat()
        repeat(72) {
            bits += Bit(
                x = w * Random.nextFloat(),
                y = -Random.nextFloat() * 80f,
                vx = (Random.nextFloat() - 0.5f) * 10f,
                vy = 6f + Random.nextFloat() * 10f,
                color = colors[Random.nextInt(colors.size)],
                size = 8f + Random.nextFloat() * 10f,
                spin = Random.nextFloat() * 12f,
            )
        }
        running = true
        invalidate()
        postDelayed({
            running = false
            bits.clear()
            invalidate()
        }, 1800L)
    }

    override fun onDraw(canvas: Canvas) {
        if (!running) return
        bits.forEach { bit ->
            bit.x += bit.vx
            bit.y += bit.vy
            bit.vy += 0.18f
            bit.spin += 0.2f
            paint.color = bit.color
            canvas.save()
            canvas.rotate(bit.spin * 18f, bit.x, bit.y)
            canvas.drawRoundRect(
                bit.x,
                bit.y,
                bit.x + bit.size,
                bit.y + bit.size * 0.55f,
                3f,
                3f,
                paint,
            )
            canvas.restore()
            if (bit.y > height) {
                bit.y = -10f
                bit.x += sin(bit.spin) * 8f
            }
        }
        postInvalidateOnAnimation()
    }
}
