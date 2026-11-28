package com.delivery.bill.cue

import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.delivery.bill.cue.data.Bill
import com.delivery.bill.cue.domain.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** Test-only fixtures; no demo rows are inserted by the production application. */
@RunWith(AndroidJUnit4::class)
class VisualSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun capturePhoneAndExpandedLayouts() {
        val app = compose.activity.application as BillApplication
        runBlocking {
            app.repository.deleteAll()
            listOf(Triple("Netflix", 1549L, BillKind.SUBSCRIPTION), Triple("Home internet", 5500L, BillKind.BILL), Triple("Music membership", 1099L, BillKind.SUBSCRIPTION), Triple("Cloud storage", 549L, BillKind.SUBSCRIPTION)).forEachIndexed { index, entry ->
                val date = LocalDate.now().plusDays(index * 4L + 1)
                app.repository.save(Bill("qa-$index", entry.first, entry.third, entry.second, dueDate = date.toString(), cycle = Cycle.MONTHLY, reminderEnabled = false, anchorDay = date.dayOfMonth, anchorMonth = date.monthValue))
            }
        }
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.size == 4 }
        compose.onNodeWithText("$86.97").assertExists()
        capture("phone-home")
        compose.onNodeWithText(t(R.string.nav_all), substring = false).performClick()
        compose.onNodeWithText(t(R.string.search_hint)).performTextInput("Netflix")
        compose.onNodeWithText(q(R.plurals.item_count, 1)).assertExists()
        capture("phone-search")
        compose.onNode(hasText("Netflix", substring = false) and !hasSetTextAction()).performClick()
        compose.onNodeWithText(t(R.string.next_steps)).assertExists()
        capture("phone-detail")
        compose.onNodeWithText(t(R.string.edit_item)).performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.name_label)).assertExists()
        capture("phone-editor")
        compose.onNodeWithText(t(R.string.back), substring = false).performClick()
        compose.activityRule.scenario.onActivity { it.primary("list") }
        compose.waitForIdle()
        compose.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.waitUntil(10_000) { compose.activity.resources.configuration.screenWidthDp >= 840 }
        compose.waitForIdle()
        compose.onNodeWithText(t(R.string.next_steps)).assertExists()
        capture("expanded-list-detail")
        compose.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT; it.primary("settings") }
        compose.waitUntil(10_000) { compose.activity.resources.configuration.screenWidthDp < 600 }
        compose.waitForIdle()
        compose.onNodeWithText(t(R.string.manage_notifications)).assertExists()
        capture("phone-settings")
        runBlocking { app.repository.deleteAll() }
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        android.os.SystemClock.sleep(800) // Let system window rotation animation finish before the screenshot.
        val file = File(instrumentation.targetContext.getExternalFilesDir(null), "qa/$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
