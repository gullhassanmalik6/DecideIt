package com.decideit.app.feature.wheel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.text.TextPaint
import android.text.TextUtils
import android.util.AttributeSet
import android.view.View
import com.decideit.app.R
import com.decideit.app.domain.spin.WheelGeometry
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws a decision wheel. Rotation is applied by the view's rotation property so the spin
 * animator can reuse the prepared labels and weighted slice geometry.
 */
class WheelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val slicePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hubRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.LEFT
        isFakeBoldText = true
    }
    private val oval = RectF()
    private val rimOval = RectF()
    private var labels: List<String> = emptyList()
    private var colorIndexes: List<Int> = emptyList()
    private var weights: List<Int> = emptyList()
    private var paletteIndex = 0
    private var sweeps = FloatArray(0)
    private var starts = FloatArray(0)
    private var prepared: List<PreparedSlice> = emptyList()
    private var radius = 0f
    private var centerX = 0f
    private var centerY = 0f

    init {
        applySurfaceColors()
        dividerPaint.strokeWidth = resources.getDimension(R.dimen.wheel_divider)
        rimPaint.strokeWidth = resources.getDimension(R.dimen.spacing_sm)
        hubRingPaint.strokeWidth = resources.getDimension(R.dimen.spacing_xs)
        if (isInEditMode) {
            setSlices(listOf("Pizza", "Sushi", "Tacos", "Pasta"), listOf(0, 1, 2, 3))
        }
    }

    fun setSlices(
        texts: List<String>,
        colors: List<Int>,
        palette: Int = 0,
        sliceWeights: List<Int> = List(texts.size) { 1 },
    ) {
        if (texts == labels && colors == colorIndexes && palette == paletteIndex && sliceWeights == weights) return
        labels = texts
        colorIndexes = colors
        paletteIndex = palette
        weights = sliceWeights.ifEmpty { List(texts.size) { 1 } }
        rebuildLabels()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applySurfaceColors()
        dividerPaint.strokeWidth = resources.getDimension(R.dimen.wheel_divider)
        rebuildLabels()
    }

    private fun applySurfaceColors() {
        hubPaint.color = context.getColor(R.color.wheel_hub)
        hubRingPaint.color = context.getColor(R.color.wheel_hub_ring)
        rimPaint.color = context.getColor(R.color.wheel_rim)
        dividerPaint.color = context.getColor(R.color.wheel_hub)
        shadowPaint.color = 0x33000000
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val inset = min(resources.getDimension(R.dimen.spacing_md), min(w, h) * 0.06f)
        rimPaint.strokeWidth = inset * 0.33f
        hubRingPaint.strokeWidth = inset * 0.10f
        radius = min(w, h) / 2f - inset
        centerX = w / 2f
        centerY = h / 2f
        oval.set(centerX - radius, centerY - radius, centerX + radius, centerY + radius)
        val rim = radius + rimPaint.strokeWidth / 2f
        rimOval.set(centerX - rim, centerY - rim, centerX + rim, centerY + rim)
        rebuildLabels()
        super.onSizeChanged(w, h, oldw, oldh)
    }

    override fun setRotation(rotation: Float) {
        super.setRotation(rotation)
        // Counter-rotate short labels without changing the domain angle under the pointer.
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val count = prepared.size
        if (count == 0 || radius <= 0f) return
        canvas.drawCircle(centerX, centerY + resources.getDimension(R.dimen.spacing_xs), radius, shadowPaint)
        for (index in prepared.indices) {
            val slice = prepared[index]
            slicePaint.color = slice.color
            val start = starts[index]
            canvas.drawArc(oval, start, sweeps[index], true, slicePaint)
            val boundary = Math.toRadians(start.toDouble())
            canvas.drawLine(
                centerX,
                centerY,
                centerX + radius * cos(boundary).toFloat(),
                centerY + radius * sin(boundary).toFloat(),
                dividerPaint,
            )
            if (slice.label.isEmpty() || radius < 42 * resources.displayMetrics.density) continue
            canvas.save()
            val mid = start + sweeps[index] / 2f
            textPaint.color = slice.textColor
            textPaint.textSize = slice.textSize
            canvas.rotate(mid, centerX, centerY)
            canvas.translate(centerX + radius * 0.63f, centerY)
            if (sweeps[index] >= 55f) {
                canvas.rotate(-mid - rotation)
            } else if (cos(Math.toRadians((rotation + mid).toDouble())) < 0) {
                canvas.rotate(180f)
            }
            textPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(slice.label, 0f, -(textPaint.ascent() + textPaint.descent()) / 2f, textPaint)
            canvas.restore()
        }
        canvas.drawCircle(centerX, centerY, radius, rimPaint)
        canvas.drawCircle(centerX, centerY, radius * 0.17f, hubPaint)
        canvas.drawCircle(centerX, centerY, radius * 0.17f, hubRingPaint)
        hubRingPaint.style = Paint.Style.FILL
        textPaint.color = hubRingPaint.color
        textPaint.textSize = radius * 0.21f
        textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("✦", centerX, centerY + radius * 0.073f, textPaint)
        hubRingPaint.style = Paint.Style.STROKE
    }

    private fun rebuildLabels() {
        val count = labels.size
        if (count == 0 || radius <= 0f) {
            prepared = emptyList()
            return
        }
        val sliceWeights = weights.takeIf { it.size == count } ?: List(count) { 1 }
        sweeps = WheelGeometry.sweeps(sliceWeights)
        var angle = WheelGeometry.POINTER_DEGREES
        starts = FloatArray(count) { index -> angle.also { angle += sweeps[index] } }
        val minText = resources.getDimension(R.dimen.wheel_label_min)
        val maxText = resources.getDimension(R.dimen.wheel_label_max)
        val available = radius * 0.54f
        prepared = labels.mapIndexed { index, text ->
            val color = WheelColors.color(paletteIndex, colorIndexes.getOrElse(index) { index })
            val chord = (2.0 * radius * 0.62 * sin(Math.toRadians((sweeps[index] / 2f).toDouble()))).toFloat()
            val fittedSize = if (chord < minText * 1.4f) 0f else min(min(maxText, radius * 0.125f), chord * 0.7f)
            val number = (index + 1).toString()
            val useNumber = fittedSize <= 0f || text.isBlank()
            val textSize = if (useNumber) minText else fittedSize
            val label = if (useNumber) {
                number
            } else {
                textPaint.textSize = textSize
                TextUtils.ellipsize(text, textPaint, available, TextUtils.TruncateAt.END).toString()
            }
            PreparedSlice(
                color = color,
                textColor = WheelColors.textOn(color),
                label = label,
                textSize = textSize,
            )
        }
    }

    private data class PreparedSlice(
        val color: Int,
        val textColor: Int,
        val label: String,
        val textSize: Float,
    )
}
