package com.squirelworks.lsd.klingon

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.text.font.FontFamily
import com.squirelworks.lsd.core.languages.TextStore
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SwipeNavStepTest {
    @Test
    fun swipeLeftIsPreviousAndSwipeRightIsNext() {
        assertEquals(-1, swipeNavStep(-200f, 100f))
        assertEquals(1, swipeNavStep(200f, 100f))
        assertEquals(0, swipeNavStep(40f, 100f))
        assertEquals(0, swipeNavStep(-40f, 100f))
    }
}

class SwipeNavUiTest {
    private class MemoryStore : TextStore {
        override fun read(): String = ""
        override fun write(text: String) {}
    }

    private fun bundle(): KlingonBundle {
        val dir = File("../../build/generated-klingon")
        return loadKlingonBundle(File(dir, "klingon.json").readText(), File(dir, "strokes.json").readText(), File(dir, "suite.json").readText())
    }

    private fun walk(n: SemanticsNode): List<String> =
        (n.config.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) + n.children.flatMap { walk(it) }

    /** All texts on screen, read from the unmerged tree. */
    @OptIn(ExperimentalTestApi::class)
    private fun androidx.compose.ui.test.ComposeUiTest.texts(): List<String> =
        onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().flatMap { walk(it) }

    @OptIn(ExperimentalTestApi::class)
    private fun androidx.compose.ui.test.ComposeUiTest.assertText(text: String) {
        val all = texts()
        assertTrue(text in all, "expected \"$text\" on screen, saw $all")
    }

    @OptIn(ExperimentalTestApi::class)
    private fun androidx.compose.ui.test.ComposeUiTest.openLetterA() {
        setContent {
            KlingonApp(bundle(), dark = false, hand = FontFamily.Default, classic = FontFamily.Default, progressStore = MemoryStore(), playClip = { _, _ -> }, onStopAudio = {})
        }
        waitForIdle()
        onNodeWithText("Vowels").performClick()
        waitForIdle()
        onNodeWithText("a", useUnmergedTree = true).performClick()
        waitForIdle()
        assertText("a as in father, open and short")
    }

    @OptIn(ExperimentalTestApi::class)
    private fun androidx.compose.ui.test.ComposeUiTest.swipeRight(y: Float = 0.7f) {
        onRoot().performTouchInput { swipe(Offset(width * 0.35f, height * y), Offset(width * 0.9f, height * y), 300) }
        waitForIdle()
    }

    @OptIn(ExperimentalTestApi::class)
    private fun androidx.compose.ui.test.ComposeUiTest.swipeLeft(y: Float = 0.7f) {
        onRoot().performTouchInput { swipe(Offset(width * 0.75f, height * y), Offset(width * 0.25f, height * y), 300) }
        waitForIdle()
    }



    @OptIn(ExperimentalTestApi::class)
    @Test
    fun detailScreenSwipesLeftToPreviousAndRightToNext() = runComposeUiTest {
        openLetterA()
        swipeRight()
        assertText("e as in bet")
        swipeRight()
        assertText("Sounds like: ih")
        swipeLeft(0.12f)
        assertText("e as in bet")
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun writeScreenSwipesTheSameWay() = runComposeUiTest {
        openLetterA()
        onNodeWithText("Write it").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("Write a").assertIsDisplayed()
        // Swipe near the top so the writing pad does not take the drag.
        swipeRight(0.12f)
        onNodeWithText("Write e").assertIsDisplayed()
        swipeLeft(0.12f)
        onNodeWithText("Write a").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun drawingOnTheWritePadDoesNotNavigate() = runComposeUiTest {
        openLetterA()
        onNodeWithText("Write it").performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("Write a").assertIsDisplayed()
        onRoot().performTouchInput { swipe(Offset(width * 0.3f, height * 0.5f), Offset(width * 0.8f, height * 0.5f), 300) }
        waitForIdle()
        onNodeWithText("Write a").assertIsDisplayed()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun swipeLeftGoesBackFromALesson() = runComposeUiTest {
        setContent {
            KlingonApp(bundle(), dark = false, hand = FontFamily.Default, classic = FontFamily.Default, progressStore = MemoryStore(), playClip = { _, _ -> }, onStopAudio = {})
        }
        waitForIdle()
        onNodeWithText("Vowels").performClick()
        waitForIdle()
        val lesson = texts()
        // Swipe right on a lesson does nothing.
        swipeRight()
        assertEquals(lesson, texts())
        // Swipe left goes back to home.
        swipeLeft()
        assertFalse(texts() == lesson, "swipe left should leave the lesson")
        assertText("Vowels")
    }
}
