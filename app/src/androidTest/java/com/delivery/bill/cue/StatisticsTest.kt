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

@RunWith(AndroidJUnit4::class)
class StatisticsTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Before fun prepare() {
        val app = compose.activity.application as BillApplication
        runBlocking {
            app.repository.deleteAll()
            listOf(
                Bill("stats-a", "Music", BillKind.SUBSCRIPTION, 1549L, dueDate = LocalDate.now().toString(), cycle = Cycle.MONTHLY, reminderEnabled = false, anchorDay = 25, anchorMonth = 11),
                Bill("stats-b", "Music", BillKind.BILL, 1000L, dueDate = LocalDate.now().toString(), cycle = Cycle.YEARLY, reminderEnabled = false, anchorDay = 25, anchorMonth = 11),
                Bill("stats-c", "Water", BillKind.BILL, null, dueDate = LocalDate.now().toString(), cycle = Cycle.MONTHLY, active = false, reminderEnabled = false, anchorDay = 25, anchorMonth = 11)
            ).forEach { app.repository.save(it) }
        }
        compose.activityRule.scenario.onActivity { it.statisticsModel.reset(); it.primary("home") }
        compose.waitUntil(10_000) { compose.activity.model.bills.value?.size == 3 }
        compose.onNodeWithText(t(R.string.stats_title)).performClick()
        compose.onNodeWithTag("stats_category_ALL").assertExists()
    }
    @After fun cleanup() { runBlocking { (compose.activity.application as BillApplication).repository.deleteAll() } }

    @Test fun categoryTimeDatabaseSelectionTypedNameAndDetails() {
        capture("statistics-phone-filters")
        compose.onNodeWithTag("stats_category_BILLS").performClick()
        compose.onNodeWithTag("stats_period_THREE_WEEKS").performClick()
        apply()
        Assert.assertEquals(StatisticsCategory.BILLS, compose.activity.statisticsModel.applied.value.category)
        count(2)
        top()
        compose.onNodeWithTag("stats_project_picker").performScrollTo().performClick()
        compose.onNodeWithTag("stats_suggestion_stats-a").performScrollTo().performClick()
        apply()
        count(0) // A subscription selected while the category is Bills.
        top()
        compose.onNodeWithTag("stats_category_ALL").performClick()
        apply()
        count(1) // Same name as stats-b, but a chosen database ID is never merged.
        top()
        compose.onNodeWithTag("stats_project_picker").performScrollTo().performClick()
        compose.onNodeWithTag("stats_name_input").performTextReplacement("muS")
        compose.onNodeWithTag("stats_use_typed_name").performClick()
        apply()
        count(2)
        compose.onNodeWithTag("stats_list").performScrollToNode(hasTestTag("stats_row_stats-a"))
        compose.onNodeWithTag("stats_row_stats-a").performClick()
        compose.onNodeWithTag("stats_item_range").assertTextContains(compose.activity.statisticsModel.applied.value.start.toString(), substring = true)
        capture("statistics-item-sheet")
        compose.onNodeWithTag("stats_open_bill").performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.edit_item)).assertExists()
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        compose.activityRule.scenario.recreate()
        Assert.assertEquals("muS", compose.activity.statisticsModel.applied.value.name)
        count(2)
    }

    @Test fun presetsCustomRangeValidationResetAndWideLayout() {
        StatisticsPeriod.entries.filter { it != StatisticsPeriod.CUSTOM }.forEach { period ->
            top()
            compose.onNodeWithTag("stats_period_${period.name}").performScrollTo().performClick()
            apply()
            Assert.assertEquals(period, compose.activity.statisticsModel.applied.value.period)
        }
        top()
        compose.onNodeWithTag("stats_custom").performScrollTo().performClick()
        compose.onNodeWithTag("stats_start_date").assertExists()
        compose.onNodeWithTag("stats_end_date").assertExists()
        compose.onNodeWithTag("stats_confirm_range").performClick()
        apply()
        Assert.assertEquals(StatisticsPeriod.CUSTOM, compose.activity.statisticsModel.applied.value.period)
        compose.activityRule.scenario.onActivity { activity ->
            val draft = activity.statisticsModel.draft.value
            activity.statisticsModel.update(draft.copy(start = draft.end.plusDays(1)))
        }
        top()
        compose.onNodeWithTag("stats_apply").performScrollTo().assertIsNotEnabled()
        top()
        compose.onNodeWithTag("stats_reset").performClick()
        count(3) // Includes the inactive saved bill.
        compose.onNodeWithTag("stats_list").performScrollToNode(hasTestTag("stats_summary"))
        capture("statistics-phone-results")
        compose.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
        compose.waitUntil(10_000) { compose.activity.resources.configuration.screenWidthDp >= 840 }
        compose.onNodeWithTag("stats_category_ALL").assertExists()
        compose.onNodeWithTag("stats_applied_range").assertExists()
        capture("statistics-wide")
        compose.activityRule.scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
    }
    private fun top() { compose.onNodeWithTag("stats_list").performScrollToIndex(0) }
    private fun apply() {
        compose.onNodeWithTag("stats_apply").performScrollTo().performClick()
        compose.waitForIdle()
    }
    private fun count(value: Int) {
        compose.onNodeWithTag("stats_list").performScrollToNode(hasTestTag("stats_match_count"))
        compose.onNodeWithTag("stats_match_count").assertTextEquals(t(R.string.stats_match_count, value))
    }
    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.waitForIdleSync()
        android.os.SystemClock.sleep(800)
        val file = File(instrumentation.targetContext.getExternalFilesDir(null), "qa/$name.png")
        file.parentFile!!.mkdirs()
        file.outputStream().use { instrumentation.uiAutomation.takeScreenshot().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
