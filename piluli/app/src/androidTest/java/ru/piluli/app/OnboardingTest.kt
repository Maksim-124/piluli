package ru.piluli.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onAllNodesWithText
import ru.piluli.app.ui.courses.CourseEditScreen
import androidx.compose.ui.test.performScrollTo
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import ru.piluli.app.ui.onboarding.OnboardingScreen
import ru.piluli.app.ui.theme.PiluliTheme
import ru.piluli.app.domain.AppTheme

class OnboardingTest {
    @get:Rule val compose = createComposeRule()

    @Test fun newCourseDoesNotSuggestAPrescriptionLength() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        compose.setContent {
            PiluliTheme(theme = AppTheme.BURGUNDY, customTheme = null, darkTheme = false) {
                CourseEditScreen(courseId = -1L, onBack = {})
            }
        }
        val label = context.getString(R.string.course_edit2_days_count)
        compose.waitUntil(10_000) {
            compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(label).assertTextEquals(label, "")
    }

    @Test fun eitherChoiceIsExplicit() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val choices = mutableListOf<Boolean>()
        compose.setContent {
            PiluliTheme(theme = AppTheme.BURGUNDY, customTheme = null, darkTheme = false) {
                OnboardingScreen(busy = false, failed = false) { choices.add(it) }
            }
        }
        compose.runOnIdle { assertEquals(0, choices.size) }
        compose.onNodeWithText(context.getString(R.string.intro_create)).performScrollTo().performClick()
        compose.onNodeWithText(context.getString(R.string.intro_later)).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf(true, false), choices) }
    }
}
