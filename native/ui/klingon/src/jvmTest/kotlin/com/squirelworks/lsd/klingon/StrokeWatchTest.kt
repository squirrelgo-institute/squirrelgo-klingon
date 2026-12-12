package com.squirelworks.lsd.klingon

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import com.squirelworks.lsd.core.languages.TextStore
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class MemoryStore(var text: String) : TextStore {
    override fun read(): String = text
    override fun write(text: String) {
        this.text = text
    }
}

class StrokeSpeedTest {
    @Test
    fun aSavedFileWithoutASpeedUsesNormalSpeed() {
        // Written on first launch after the old progress was checked for import.
        assertEquals(90, parseKlingonProgress("""{"importedWebView":true}""")!!.speed)
        assertEquals(90, parseKlingonProgress("""{"stats":{"a":{"c":1,"w":0,"s":1}}}""")!!.speed)
    }

    @Test
    fun aSavedSpeedOfZeroFromTheOldBugUsesNormalSpeed() {
        assertEquals(90, parseKlingonProgress("""{"speed":0,"importedWebView":true}""")!!.speed)
    }

    @Test
    fun aChosenSpeedIsKept() {
        assertEquals(55, parseKlingonProgress("""{"speed":55}""")!!.speed)
        assertEquals(150, parseKlingonProgress("""{"speed":150}""")!!.speed)
    }
}

class StrokeWatchTest {
    private fun guidePixels(arr: IntArray): Int = arr.count { p ->
        val r = (p shr 16) and 0xff
        val g = (p shr 8) and 0xff
        val b = p and 0xff
        r in 0xD0..0xE2 && g in 0xCA..0xDC && b in 0xBC..0xCE
    }

    // Opens the page of letter I with the given saved progress and returns how many
    // guide-stroke pixels are left 700 ms after tapping Watch (few means the
    // strokes have been drawn in; many means the animation has barely moved).
    @OptIn(ExperimentalTestApi::class)
    private fun guideLeftAfterWatch(saved: String): Int {
        val dir = File("../../build/generated-klingon")
        val bundle = loadKlingonBundle(
            File(dir, "klingon.json").readText(),
            File(dir, "strokes.json").readText(),
            File(dir, "suite.json").readText(),
        )
        var left = -1
        runComposeUiTest {
            setContent {
                KlingonApp(
                    bundle, dark = false, hand = FontFamily.Default, classic = FontFamily.Default,
                    progressStore = MemoryStore(saved), playClip = { _, _ -> }, onStopAudio = {},
                )
            }
            onNodeWithText("Vowels").performClick()
            waitForIdle()
            onNodeWithText("I", useUnmergedTree = true).performClick()
            mainClock.autoAdvance = false
            mainClock.advanceTimeBy(3000)
            onNodeWithText("Watch").performClick()
            mainClock.advanceTimeBy(700)
            val img = onRoot().captureToImage()
            val arr = IntArray(img.width * img.height)
            img.readPixels(arr)
            left = guidePixels(arr)
        }
        return left
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun watchPlaysTheStrokeAnimationWithProgressSavedWithoutASpeed() {
        val left = guideLeftAfterWatch("""{"importedWebView":true}""")
        assertTrue(left < 1500, "strokes should be mostly drawn 700 ms after Watch, guide pixels left: $left")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun watchPlaysTheStrokeAnimationWithNoSavedProgress() {
        val left = guideLeftAfterWatch("")
        assertTrue(left < 1500, "strokes should be mostly drawn 700 ms after Watch, guide pixels left: $left")
    }
}
