package com.delivery.bill.cue

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room.withTransaction
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NewUiFlowTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Before fun isolate(){
        check(compose.activity.packageName.endsWith(".qa"))
        runBlocking{val db=(compose.activity.application as BillApplication).database;db.withTransaction{db.bills().deleteAll();db.expenses().clear();db.inbox().clear();db.templates().clearCustom()}}
        compose.activityRule.scenario.onActivity{AppLanguage.set(it,"en");AppAppearance.set(it,"light");AppCurrency.setCountry(it,"US");ReminderPreferences.set(it,"18:15")}
        compose.activityRule.scenario.recreate()
        compose.waitUntil(10000){compose.activity.model.bills.value!=null&&compose.activity.model.templates.value.size>=18}
    }
    @Test fun customTemplateCreatesIndependentBillAndRecordedStatistics(){
        compose.onNodeWithText(t(R.string.add_first)).performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.library_choose_button)).performScrollTo().performClick()
        compose.onNodeWithTag("new_template").performScrollTo().performClick()
        compose.onNodeWithTag("template_name").performTextInput("QA Custom Plan")
        compose.onNodeWithTag("item_icon_editor").performClick()
        compose.onNodeWithTag("icon_shield").performClick()
        compose.onNodeWithTag("save_template").performScrollTo().performClick()
        compose.waitUntil(10000){compose.activity.model.draft.value.name=="QA Custom Plan"}
        Assert.assertEquals("shield",compose.activity.model.draft.value.iconKey)
        Assert.assertEquals("18:15",compose.activity.model.draft.value.reminderTime)
        Assert.assertTrue(compose.activity.model.bills.value.orEmpty().isEmpty())
        compose.onNodeWithText(t(R.string.amount_label,"USD")).performTextInput("19.99")
        compose.onNodeWithText(t(R.string.notify_on_save)).performScrollTo()
        compose.onNode(isToggleable()).performClick()
        compose.onNodeWithText(t(R.string.save_item)).performScrollTo().performClick()
        compose.waitUntil(10000){compose.activity.model.bills.value?.size==1}
        compose.onNodeWithText(t(R.string.mark_handled)).performScrollTo().performClick()
        compose.waitUntil(10000){compose.activity.model.expenses.value.size==1}
        compose.waitUntil(15000){compose.activity.model.message.value==null&&listOf(R.string.saved,R.string.handled_message).all{key->compose.onAllNodesWithText(t(key)).fetchSemanticsNodes().isEmpty()}}
        compose.onNodeWithText(t(R.string.disable_reminder)).performScrollTo().performClick()
        compose.waitUntil(10000){compose.activity.model.bills.value?.singleOrNull()?.active==false}
        compose.activityRule.scenario.onActivity{it.primary("statistics")}
        compose.onNodeWithTag("stats_category").performScrollTo().performClick()
        compose.onNodeWithTag("stats_category_INACTIVE").performClick()
        compose.onNodeWithTag("stats_period").performScrollTo().performClick()
        compose.onNodeWithTag("stats_period_SIX_MONTHS").performClick()
        compose.onNodeWithTag("stats_apply").performScrollTo().performClick()
        compose.onAllNodesWithText("$19.99",substring=true).onFirst().assertExists()
    }
    @Test fun settingsExposeRealDataControlsAndTimeDialog(){
        compose.activityRule.scenario.onActivity{it.primary("settings")}
        compose.onNodeWithTag("manage_library").performScrollTo().assertExists()
        compose.onNodeWithTag("default_reminder_time").performScrollTo().performClick()
        compose.onNodeWithTag("save_reminder_time").performClick()
        Assert.assertEquals("18:15",ReminderPreferences.get(compose.activity))
        compose.onNodeWithTag("restore_csv").performScrollTo().performClick()
        compose.onNodeWithText(t(R.string.restore_description)).assertExists()
        compose.onNodeWithText(t(R.string.cancel)).performClick()
        compose.onNodeWithTag("drive_connect_sync").performScrollTo().assertExists()
        compose.onAllNodesWithText("demo",substring=true).assertCountEquals(0)
    }
}
