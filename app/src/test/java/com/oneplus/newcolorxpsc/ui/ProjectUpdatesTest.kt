package com.oneplus.newcolorxpsc.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectUpdatesTest {
    @Test fun showOnlyVersionFromReleaseTitle() {
        assertEquals("1.1.2", releaseVersion("NewColorXPsc 1.1.2 · build 4"))
        assertEquals("", releaseVersion("NewColorXPsc #1004"))
        assertEquals("", releaseVersion("NewColorXPsc 1.1.2fake"))
    }

    @Test fun onlyOfferNewerBuilds() {
        assertEquals(ReleaseResult(Check.AVAILABLE, 1002), compareBuild("build-1002", true, 1001))
        assertEquals(Check.CURRENT, compareBuild("build-1001", true, 1001).state)
        assertEquals(Check.CURRENT, compareBuild("build-1000", true, 1001).state)
    }

    @Test fun rejectUnusableReleases() {
        assertEquals(Check.ERROR, compareBuild("build-1001", false, 1).state)
        for (tag in listOf("1001", "build-0", "build-../", "build-2147483648", "v1.1.1")) {
            assertEquals(Check.ERROR, compareBuild(tag, true, 1).state)
        }
    }
}
