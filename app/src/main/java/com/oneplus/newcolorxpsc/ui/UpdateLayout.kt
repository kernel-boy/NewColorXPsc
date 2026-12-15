package com.oneplus.newcolorxpsc.ui

/** Use the current window, since a tablet or foldable can run in a narrow split. */
internal data class UpdateLayout(val topDp: Int, val numberSp: Int, val nameSp: Int)

internal fun updateLayout(widthDp: Int, heightDp: Int, fontScale: Float): UpdateLayout = when {
    heightDp < 420 || fontScale >= 1.6f -> UpdateLayout(12, 60, 20)
    widthDp < 360 || heightDp < 560 || fontScale >= 1.3f -> UpdateLayout(24, 84, 22)
    widthDp >= 600 && heightDp >= 720 -> UpdateLayout(64, 128, 32)
    else -> UpdateLayout(44, 112, 28)
}

internal fun wallpaperSample(width: Int, height: Int, maxSide: Int): Int {
    require(maxSide > 0 && width > 0 && height > 0)
    var sample = 1
    val longest = maxOf(width, height)
    while (longest.toLong() > maxSide.toLong() * sample && sample < (1 shl 30)) sample *= 2
    return sample
}
