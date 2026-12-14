package com.oneplus.newcolorxpsc.system

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsMediaStoreTest {
    @Test
    fun mediaSlotParsingAcceptsOnlyKnownSegments() {
        assertEquals(
            SettingsMediaStore.Slot.ABOUT_BANNER,
            SettingsMediaStore.Slot.fromSegment("about_banner"),
        )
        assertEquals(
            SettingsMediaStore.Slot.STORAGE_TIP,
            SettingsMediaStore.Slot.fromSegment("storage_tip"),
        )
        assertNull(SettingsMediaStore.Slot.fromSegment("current"))
        assertNull(SettingsMediaStore.Slot.fromSegment(null))
    }
}
