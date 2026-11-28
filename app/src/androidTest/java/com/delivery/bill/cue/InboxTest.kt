package com.delivery.bill.cue

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.data.InboxNotification
import com.delivery.bill.cue.domain.BillKind
import com.delivery.bill.cue.domain.Cycle
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class InboxTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val app get() = compose.activity.application as BillApplication
    @Before fun prepare() {
        runBlocking {
            app.repository.deleteAll()
            app.inboxRepository.clear()
            val due = LocalDate.now().plusMonths(1)
            app.database.bills().upsert(Bill("inbox-project", "Music", BillKind.SUBSCRIPTION, 1549, dueDate = due.toString(), cycle = Cycle.MONTHLY, reminderEnabled = false, anchorDay = due.dayOfMonth, anchorMonth = due.monthValue))
            val now = System.currentTimeMillis()
            app.database.inbox().insert(InboxNotification("inbox-old", "inbox-project", "Older Music", due.minusMonths(2).toString(), 1099, "USD", now - 7200000, true))
            app.database.inbox().insert(InboxNotification("inbox-new", "inbox-project", "Music", due.minusMonths(1).toString(), 1549, "USD", now))
            app.database.inbox().insert(InboxNotification("inbox-deleted", "missing-project", "Home internet", due.minusMonths(1).toString(), 5500, "USD", now - 3600000))
        }
        compose.activityRule.scenario.onActivity { it.primary("home") }
        compose.waitUntil(10_000) { compose.activity.inboxModel.unreadCount.value == 2 && compose.onAllNodesWithTag("home_notifications").fetchSemanticsNodes().isNotEmpty() }
    }
    @After fun cleanup() { runBlocking { app.repository.deleteAll(); app.inboxRepository.clear() } }

    @Test fun bellUnreadLatestFirstOpenDeleteAndClear() {
        compose.onNodeWithTag("home_notifications").assertTextContains("2")
        compose.onNodeWithTag("home_notifications").performClick()
        compose.waitUntil(10_000) { compose.activity.inboxModel.notifications.value?.size == 3 }
        Assert.assertEquals(listOf("inbox-new", "inbox-deleted", "inbox-old"), compose.activity.inboxModel.notifications.value!!.map { it.id })
        capture("notifications-list")
        compose.onNodeWithTag("inbox_row_inbox-new").performClick()
        compose.waitUntil(10_000) { compose.activity.inboxModel.unreadCount.value == 1 }
        compose.onNodeWithTag("inbox_open_project").performClick()
        compose.onNodeWithText(t(R.string.edit_item)).assertExists()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("inbox_list").performScrollToNode(hasTestTag("inbox_delete_inbox-new"))
        compose.onNodeWithTag("inbox_delete_inbox-new").performClick()
        compose.waitUntil(10_000) { compose.activity.inboxModel.notifications.value?.size == 2 }
        compose.onNodeWithTag("inbox_list").performScrollToNode(hasTestTag("inbox_row_inbox-deleted"))
        compose.onNodeWithTag("inbox_row_inbox-deleted").performClick()
        compose.onNodeWithText(t(R.string.inbox_project_deleted)).assertExists()
        compose.onNodeWithText(t(R.string.inbox_close)).performClick()
        compose.onNodeWithTag("inbox_list").performScrollToIndex(0)
        compose.onNodeWithTag("inbox_clear_all").performClick()
        compose.onNodeWithText(t(R.string.cancel)).performClick()
        Assert.assertEquals(2, compose.activity.inboxModel.notifications.value!!.size)
        compose.onNodeWithTag("inbox_clear_all").performClick()
        compose.onNodeWithTag("inbox_confirm_clear").performClick()
        compose.waitUntil(10_000) { compose.activity.inboxModel.notifications.value?.isEmpty() == true }
        compose.onNodeWithTag("inbox_empty").assertExists()
        Assert.assertNotNull(runBlocking { app.database.bills().get("inbox-project") })
        Assert.assertFalse(runBlocking { app.database.bills().get("inbox-project")!!.reminderEnabled })
        capture("notifications-empty")
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithTag("home_unread_badge", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun backgroundReminderIsSavedAndClearedOccurrenceIsNotRegenerated() {
        runBlocking { app.inboxRepository.clear() }
        compose.waitUntil(10_000) { compose.activity.inboxModel.unreadCount.value == 0 }
        val due = LocalDate.now()
        val bill = Bill("inbox-worker", "Worker reminder", BillKind.BILL, 5000, dueDate = due.toString(), cycle = Cycle.MONTHLY, remindDays = 3, anchorDay = due.dayOfMonth, anchorMonth = due.monthValue)
        runBlocking { app.repository.save(bill) }
        compose.waitUntil(20_000) { compose.activity.inboxModel.notifications.value?.any { it.billId == bill.id } == true }
        Assert.assertEquals(due.toString(), runBlocking { app.database.bills().get(bill.id)!!.notifiedDate })
        runBlocking { app.inboxRepository.clear(); app.repository.reschedule() }
        compose.waitUntil(10_000) { compose.activity.inboxModel.notifications.value?.isEmpty() == true }
        Assert.assertTrue(runBlocking { app.database.bills().get(bill.id)!!.active })
        Assert.assertTrue(runBlocking { app.database.bills().get(bill.id)!!.reminderEnabled })
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        android.os.SystemClock.sleep(600)
        val file = File(instrumentation.targetContext.getExternalFilesDir(null), "qa/$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
