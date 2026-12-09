package com.nikhilsi.gitavani.logic

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The cut on the device, where BreakIterator is Android's ICU, not the JVM's (docs/android-1.2-spec.md 8.3). A
 * Devanagari conjunct with its vowel sign is one character as a reader sees it, so the cut never splits one.
 */
@RunWith(AndroidJUnit4::class)
class ReadingLogicDeviceTest {
    @Test fun cutKeepsDevanagariClustersWhole() {
        val cluster = "कि"          // ka with the i sign: two code points, one character on screen
        val text = cluster.repeat(11)
        val cut = ReadingLogic.cut(text, 10)!!
        assertEquals(cluster.repeat(10) + "...", cut)
        assertNull(ReadingLogic.cut(cluster.repeat(10), 10))
        assertTrue(cut.length == 2 * 10 + 3)
    }
}
