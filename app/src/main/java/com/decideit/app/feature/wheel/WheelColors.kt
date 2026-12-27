package com.decideit.app.feature.wheel

import androidx.core.graphics.ColorUtils
import com.decideit.app.R

object WheelColors {
    data class Palette(
        val nameRes: Int,
        val colors: IntArray,
    )

    val palettes: List<Palette> = listOf(
        Palette(
            R.string.palette_warm,
            intArrayOf(
                0xFFCA88FF.toInt(),
                0xFF79CAFF.toInt(),
                0xFF7DEFBF.toInt(),
                0xFFFFDA70.toInt(),
                0xFFFF928E.toInt(),
                0xFFFBA6D8.toInt(),
                0xFFB56576.toInt(),
                0xFF4C956C.toInt(),
                0xFF3D5A80.toInt(),
                0xFFEE6C4D.toInt(),
                0xFF7B2CBF.toInt(),
                0xFF1982C4.toInt(),
            ),
        ),
        Palette(
            R.string.palette_ocean,
            intArrayOf(
                0xFF0077B6.toInt(),
                0xFF00B4D8.toInt(),
                0xFF90E0EF.toInt(),
                0xFF023E8A.toInt(),
                0xFF48CAE4.toInt(),
                0xFF0096C7.toInt(),
                0xFFCAF0F8.toInt(),
                0xFF03045E.toInt(),
            ),
        ),
        Palette(
            R.string.palette_forest,
            intArrayOf(
                0xFF2D6A4F.toInt(),
                0xFF40916C.toInt(),
                0xFF52B788.toInt(),
                0xFF74C69D.toInt(),
                0xFF1B4332.toInt(),
                0xFF95D5B2.toInt(),
                0xFF081C15.toInt(),
                0xFFB7E4C7.toInt(),
            ),
        ),
        Palette(
            R.string.palette_berry,
            intArrayOf(
                0xFF9B2226.toInt(),
                0xFFBB3E03.toInt(),
                0xFFCA6702.toInt(),
                0xFFEE9B00.toInt(),
                0xFF005F73.toInt(),
                0xFF0A9396.toInt(),
                0xFFAE2012.toInt(),
                0xFF94D2BD.toInt(),
            ),
        ),
    )

    fun paletteCount(): Int = palettes.size

    fun color(paletteIndex: Int, colorIndex: Int): Int {
        val palette = palettes[Math.floorMod(paletteIndex, palettes.size)].colors
        return palette[Math.floorMod(colorIndex, palette.size)]
    }

    fun textOn(background: Int): Int =
        if (ColorUtils.calculateContrast(-1, background) >=
            ColorUtils.calculateContrast(android.graphics.Color.BLACK, background)
        ) android.graphics.Color.WHITE else android.graphics.Color.BLACK
}
