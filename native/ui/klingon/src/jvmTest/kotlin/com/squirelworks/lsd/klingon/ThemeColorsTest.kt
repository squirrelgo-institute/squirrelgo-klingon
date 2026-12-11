package com.squirelworks.lsd.klingon

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.runComposeUiTest
import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class ThemeColorsTest {
    private fun luminance(argb: Int): Double {
        val r = (argb shr 16) and 0xff
        val g = (argb shr 8) and 0xff
        val b = argb and 0xff
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    @OptIn(ExperimentalTestApi::class)
    private fun render(dark: Boolean): IntArray {
        val dir = File("../../build/generated-klingon")
        val bundle = loadKlingonBundle(
            File(dir, "klingon.json").readText(),
            File(dir, "strokes.json").readText(),
            File(dir, "suite.json").readText(),
        )
        lateinit var pixels: IntArray
        runComposeUiTest {
            setContent {
                KlingonApp(
                    bundle, dark = dark, hand = FontFamily.Default, classic = FontFamily.Default,
                    progressStore = null, playClip = { _, _ -> }, onStopAudio = {},
                )
            }
            waitForIdle()
            val img = onRoot().captureToImage()
            pixels = IntArray(img.width * img.height)
            img.readPixels(pixels)
        }
        return pixels
    }

    private fun dominant(pixels: IntArray): Int =
        pixels.toList().groupingBy { it }.eachCount().maxByOrNull { it.value }!!.key

    @Test
    fun lightModeHasALightBackgroundWithDarkText() {
        val pixels = render(dark = false)
        val bg = dominant(pixels)
        assertTrue(bg == lightColorScheme().background.toArgb(), "light background expected, was %08x".format(bg))
        val darkText = pixels.count { (it ushr 24) > 0x80 && it != bg && luminance(it) < luminance(bg) - 60 }
        assertTrue(darkText > 200, "expected dark text on the light background, found $darkText pixels")
    }

    @Test
    fun darkModeHasADarkBackgroundWithLightText() {
        val pixels = render(dark = true)
        val bg = dominant(pixels)
        assertTrue(bg == darkColorScheme().background.toArgb(), "dark background expected, was %08x".format(bg))
        val lightText = pixels.count { (it ushr 24) > 0x80 && it != bg && luminance(it) > luminance(bg) + 60 }
        val darkText = pixels.count { (it ushr 24) > 0x80 && it != bg && luminance(it) < luminance(bg) }
        assertTrue(lightText > 200, "expected light text on the dark background, found $lightText pixels")
        assertTrue(lightText > darkText, "dark mode text should be light, light=$lightText dark=$darkText")
    }
}
