package com.oneplus.newcolorxpsc.ui

import org.junit.Assert.*
import org.junit.Test

class IconPaletteTest {
    @Test fun resolvesBackgroundBeforeForegroundForEachStyle() {
        val raw = "style,seed,-1,-2,-3,-4"
        assertEquals(-2 to -1, wallpaperIconColors(raw, false))
        assertEquals(-4 to -3, wallpaperIconColors(raw, true))
        assertNull(wallpaperIconColors("style,seed,-1,-2", true))
        assertNull(wallpaperIconColors("style,seed,-1,-2,bad,-4", true))
    }
}
