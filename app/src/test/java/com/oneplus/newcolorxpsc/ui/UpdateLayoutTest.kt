package com.oneplus.newcolorxpsc.ui

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test
import org.w3c.dom.Element

class UpdateLayoutTest {
    @Test fun smallWindowsAndLargeTextUseCompactHeader() {
        val phone = updateLayout(412, 800, 1f)
        assertTrue(updateLayout(320, 800, 1f).numberSp < phone.numberSp)
        assertTrue(updateLayout(412, 800, 1.8f).numberSp < phone.numberSp)
        assertTrue(updateLayout(800, 360, 1f).topDp < phone.topDp)
        assertTrue(updateLayout(800, 980, 1f).numberSp > phone.numberSp)
    }

    @Test fun bitmapSamplingCapsEitherOrientationWithoutUpscaling() {
        assertEquals(1, wallpaperSample(720, 960, 1080))
        assertEquals(2, wallpaperSample(1440, 3200, 2048))
        assertEquals(4, wallpaperSample(3200, 1440, 1080))
        assertEquals(8, wallpaperSample(8192, 4096, 1080))
    }

    @Test fun updateWindowNeverShowsLauncherDuringExit() {
        val file = File("src/main/res/values/themes.xml")
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val styles = doc.getElementsByTagName("style")
        val theme = (0 until styles.length).map { styles.item(it) as Element }
            .single { it.getAttribute("name") == "Theme.NewColorXPsc.SoftwareUpdate" }
        val items = theme.getElementsByTagName("item")
        val attrs = (0 until items.length).map { items.item(it) as Element }
            .associate { it.getAttribute("name") to it.textContent.trim() }
        assertEquals("false", attrs["android:windowIsTranslucent"])
        assertEquals("false", attrs["android:windowShowWallpaper"])
        assertTrue(attrs["android:windowBackground"].orEmpty().matches(Regex("#[0-9A-Fa-f]{6}")))
    }
}
