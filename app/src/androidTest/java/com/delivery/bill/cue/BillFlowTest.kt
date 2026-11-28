package com.delivery.bill.cue

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BillFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Before fun reset() {
        runBlocking { (compose.activity.application as BillApplication).repository.deleteAll() }
        compose.activityRule.scenario.onActivity { it.primary("home") }
        compose.waitUntil(10_000) { compose.onAllNodesWithText(t(R.string.add_first)).fetchSemanticsNodes().isNotEmpty() }
    }
    @Test fun createEditHandleAndDelete() {
        compose.onNodeWithText(t(R.string.add_first)).performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.name_label)).performTextInput("Test Music")
        compose.onNodeWithText(t(R.string.amount_label, compose.activity.model.draft.value.currency)).performTextInput("15.49")
        compose.onNodeWithText(t(R.string.notify_on_save)).performScrollTo()
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText(t(R.string.save_item)).performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.size == 1 }
        compose.onNodeWithText(t(R.string.edit_item)).performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.name_label)).performTextClearance()
        compose.onNodeWithText(t(R.string.name_label)).performTextInput("Edited Music")
        compose.activityRule.scenario.onActivity { activity ->
            activity.currentFocus?.let { view ->
                activity.getSystemService(android.view.inputmethod.InputMethodManager::class.java).hideSoftInputFromWindow(view.windowToken, 0)
                view.clearFocus()
            }
        }
        compose.waitForIdle()
        compose.waitUntil(10_000) { compose.onAllNodesWithText(t(R.string.saved)).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(t(R.string.save_changes)).performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.firstOrNull()?.name == "Edited Music" }
        compose.waitUntil(10_000) { compose.onAllNodesWithText(t(R.string.saved)).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(t(R.string.mark_handled)).performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.firstOrNull()?.handledDate != null }
        compose.waitUntil(10_000) { compose.onAllNodesWithText(t(R.string.handled_message)).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(t(R.string.disable_reminder)).performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.firstOrNull()?.active == false }
        compose.waitUntil(10_000) { compose.onAllNodesWithText(t(R.string.disabled_message)).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(t(R.string.enable_reminder)).performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.firstOrNull()?.let { it.active && it.reminderEnabled } == true }
        compose.waitUntil(10_000) { compose.onAllNodesWithText(t(R.string.enabled_message)).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(t(R.string.disable_reminder)).performScrollTo().performClick()
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.firstOrNull()?.active == false }
        compose.waitUntil(10_000) { compose.onAllNodesWithText(t(R.string.disabled_message)).fetchSemanticsNodes().isEmpty() }
        compose.onNodeWithText(t(R.string.delete_item)).performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.delete), useUnmergedTree = true).performClick()
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.isEmpty() == true }
    }
    @Test fun invalidNameCannotBeSavedAndDraftSurvivesRecreation() {
        compose.onNodeWithText(t(R.string.add_first)).performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.save_remind)).performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.error_name)).assertExists()
        compose.onNodeWithText(t(R.string.name_label)).performScrollTo().performTextInput("Draft bill")
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10_000) { compose.activity.model.bills.value != null }
        compose.onNodeWithText("Draft bill").assertExists()
    }
}
