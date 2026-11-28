package com.delivery.bill.cue

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LanguageTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun englishChineseAndSystemChoicesPersist() {
        compose.activityRule.scenario.onActivity { it.primary("settings") }
        compose.onNodeWithTag("language_setting").performScrollTo().performClick()
        compose.onNodeWithTag("language_option_en").assertIsNotSelected().performClick()
        compose.waitUntil(10_000) { AppLanguage.preference(compose.activity) == "en" }
        compose.onAllNodesWithText("Settings", substring = false).onFirst().assertExists()
        compose.onNodeWithTag("language_setting").performScrollTo().performClick()
        compose.onNodeWithTag("language_option_en").assertIsSelected()
        compose.onNodeWithTag("language_option_zh").assertIsNotSelected().performClick()
        compose.waitUntil(10_000) { AppLanguage.preference(compose.activity) == "zh" }
        compose.onNodeWithText("通知权限").assertExists()
        compose.activityRule.scenario.recreate()
        compose.onNodeWithText("通知权限").assertExists()
        compose.onNodeWithTag("language_setting").performScrollTo().performClick()
        compose.onNodeWithTag("language_option_zh").assertIsSelected()
        compose.onNodeWithTag("language_option_system").performClick()
        compose.waitUntil(10_000) { AppLanguage.preference(compose.activity) == "system" }
        val expectedLanguage = if (android.content.res.Resources.getSystem().configuration.locales[0].language == "zh") "简体中文" else "English"
        compose.onNodeWithText(expectedLanguage).assertExists()
        compose.onNodeWithText(t(R.string.language_system)).assertDoesNotExist()
        compose.onNodeWithTag("language_setting").performScrollTo().performClick()
        compose.onNodeWithTag("language_option_system").assertIsSelected()
    }
}
