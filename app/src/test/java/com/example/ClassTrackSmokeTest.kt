package com.example

import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClassTrackSmokeTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun ensureInDemoApp() {
        composeTestRule.waitUntil(timeoutMillis = 10_000) {
            composeTestRule.onAllNodesWithTag("launch_demo_mode_button").fetchSemanticsNodes().isNotEmpty() ||
                composeTestRule.onAllNodesWithTag("bottom_nav_dashboard").fetchSemanticsNodes().isNotEmpty() ||
                composeTestRule.onAllNodesWithTag("sidebar_nav_dashboard").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        if (composeTestRule.onAllNodesWithTag("launch_demo_mode_button").fetchSemanticsNodes().isNotEmpty()) {
            // Verify Sign Up & Forgot Password transitions render cleanly
            composeTestRule.onNodeWithTag("auth_goto_signup_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("auth_back_to_login_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("auth_forgot_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("auth_back_to_login_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()

            // Verify Sign In without Supabase keys shows inline message (no crash)
            composeTestRule.onNodeWithTag("auth_email_input").performScrollTo().performTextInput("student@campus.edu")
            composeTestRule.onNodeWithTag("auth_password_input").performScrollTo().performTextInput("password123")
            composeTestRule.onNodeWithTag("auth_submit_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()

            // Verify in-app Configure Supabase dialog renders & saves cleanly
            composeTestRule.onNodeWithTag("configure_supabase_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("supabase_key_input").performTextInput("sb_publishable_dummy_test_key_12345")
            composeTestRule.onNodeWithTag("save_supabase_config_button").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.waitUntil(timeoutMillis = 5_000) {
                composeTestRule.onAllNodesWithTag("configure_supabase_button").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.onNodeWithText("Supabase Auth Connected").assertExists()

            // Enter Demo Mode
            composeTestRule.onNodeWithTag("launch_demo_mode_button")
                .performScrollTo()
                .performClick()

            composeTestRule.waitUntil(timeoutMillis = 10_000) {
                composeTestRule.onAllNodesWithTag("bottom_nav_dashboard").fetchSemanticsNodes().isNotEmpty() ||
                    composeTestRule.onAllNodesWithTag("sidebar_nav_dashboard").fetchSemanticsNodes().isNotEmpty()
            }
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun launchAuthAndEnterDemoAndVisitAllScreens() {
        ensureInDemoApp()

        // Scroll Dashboard LazyColumn to Extra/Proxy button and open/dismiss dialog
        composeTestRule.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasTestTag("add_extra_proxy_button"))
        composeTestRule.onNodeWithTag("add_extra_proxy_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Toggle theme
        if (composeTestRule.onAllNodesWithTag("topbar_theme_toggle").fetchSemanticsNodes().isNotEmpty()) {
            composeTestRule.onNodeWithTag("topbar_theme_toggle").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("topbar_theme_toggle").performClick()
            composeTestRule.waitForIdle()
        }

        // Navigate to Timetable + tabs + dialogs
        composeTestRule.onNodeWithTag("bottom_nav_timetable").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_subject_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_period_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("AI Upload").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Batch Share").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("generate_share_code_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mon–Sat Grid").performClick()
        composeTestRule.waitForIdle()

        // Navigate to Attendance
        composeTestRule.onNodeWithTag("bottom_nav_attendance").performClick()
        composeTestRule.waitForIdle()

        // Navigate to Assessments + Exams tab + filters
        composeTestRule.onNodeWithTag("bottom_nav_assessments").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("filter_overdue").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("filter_completed").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tab_exams").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("add_exam_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Cancel").performClick()
        composeTestRule.waitForIdle()

        // Open drawer and navigate to Labs, Vault, Settings
        composeTestRule.onNodeWithTag("bottom_nav_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_nav_labs").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_nav_vault").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("bottom_nav_more").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_nav_settings").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    @Config(sdk = [36], qualifiers = "w800dp-h1280dp-xhdpi")
    fun wideScreenSidebarAndNavigationRenderCleanly() {
        ensureInDemoApp()
        composeTestRule.onNodeWithTag("sidebar_collapse_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_collapse_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_nav_timetable").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sidebar_nav_labs").performClick()
        composeTestRule.waitForIdle()
    }
}
