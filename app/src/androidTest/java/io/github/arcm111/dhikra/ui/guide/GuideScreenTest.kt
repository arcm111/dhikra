package io.github.arcm111.dhikra.ui.guide

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.arcm111.dhikra.ui.UiState
import io.github.arcm111.dhikra.ui.home.HomeActions
import io.github.arcm111.dhikra.ui.theme.DhikraTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The guide, on the bundled content: topics → sections → steps, a step's evidence sheet, the
 * walkthrough, and the layout read right to left.
 *
 * Note: running instrumented tests installs over the debug app and removes it afterwards (with its
 * data); run them on an emulator, not on a phone in use.
 */
@RunWith(AndroidJUnit4::class)
class GuideScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var textSizeOpened = false

    @Before
    fun show() {
        rule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                DhikraTheme {
                    GuideScreen(
                        state = UiState(loading = false),
                        actions = HomeActions(
                            onSelectSection = {}, onSelectProgram = {}, onCreateProgram = {}, onEdit = {},
                            onOpenCollection = {}, onOpenSettings = {}, onTextSize = { textSizeOpened = true },
                            onResetToday = {}, onIncrement = {}, onDecrement = {}, onRepetitionRead = { _, _ -> },
                            onSetComplete = { _, _ -> }, onResetItem = {},
                        ),
                        onBack = {},
                    )
                }
            }
        }
        rule.waitUntil(5_000) { rule.onAllNodesWithText("الوضوء").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun opensATopicASectionAndItsSteps() {
        rule.onNodeWithText("الوضوء").performClick()
        rule.onNodeWithText("صفة الوضوء").assertIsDisplayed().performClick()
        rule.onNodeWithText("يغسل كفيه.").assertIsDisplayed()
    }

    @Test
    fun aStepOpensItsEvidence() {
        rule.onNodeWithText("الوضوء").performClick()
        rule.onNodeWithText("صفة الوضوء").performClick()
        rule.onNodeWithText("يغسل كفيه.").performClick()
        rule.waitUntil(3_000) { rule.onAllNodesWithText("رواه البخاري", substring = true).fetchSemanticsNodes().isNotEmpty() }
        rule.onAllNodesWithText("رواه البخاري", substring = true)[0].assertIsDisplayed()
    }

    @Test
    fun theWalkthroughGoesStepByStep() {
        rule.onNodeWithText("الوضوء").performClick()
        rule.onNodeWithText("صفة الوضوء").performClick()
        rule.onNodeWithText("اتّبع الخطوات واحدة واحدة").performClick()
        rule.onNodeWithText("ينوي الوضوء بقلبه.").assertIsDisplayed()
        rule.onNodeWithText("التالي").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("يسمّي الله.").assertIsDisplayed()
    }

    @Test
    fun topicsAreLaidOutRightToLeft() {
        // The first topic is on the right half of the screen.
        val first = rule.onNodeWithText("الوضوء").fetchSemanticsNode().boundsInRoot
        val width = rule.onRoot().fetchSemanticsNode().boundsInRoot.width
        assertTrue("first topic at ${first.left} of $width", first.left > width / 2)
    }
}
