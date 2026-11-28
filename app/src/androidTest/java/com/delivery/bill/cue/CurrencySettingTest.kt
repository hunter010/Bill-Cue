package com.delivery.bill.cue

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CurrencySettingTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @After fun resetPreference() { AppCurrency.setCountry(compose.activity, "US") }

    @Test fun searchSelectPersistAndUseForNewDraftOnly() {
        compose.activityRule.scenario.onActivity {
            AppCurrency.setCountry(it, "US")
            it.primary("settings")
        }
        compose.onNodeWithTag("currency_setting").performScrollTo().performClick()
        compose.onNodeWithTag("currency_search").performTextInput("China")
        compose.onNodeWithTag("currency_option_CN").assertIsNotSelected().performClick()
        Assert.assertEquals("CNY", AppCurrency.code(compose.activity))
        compose.activityRule.scenario.onActivity {
            it.model.beginEdit(null)
            Assert.assertEquals("CNY", it.model.draft.value.currency)
            val existing = com.delivery.bill.cue.data.Bill("currency-test", "Existing", com.delivery.bill.cue.domain.BillKind.BILL,
                1234, "USD", "2026-12-01", com.delivery.bill.cue.domain.Cycle.MONTHLY, anchorDay = 1, anchorMonth = 12)
            it.model.beginEdit(existing)
            Assert.assertEquals("USD", it.model.draft.value.currency)
            Assert.assertEquals("12.34", it.model.draft.value.amount)
        }
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("currency_setting").performScrollTo().performClick()
        compose.onNodeWithTag("currency_search").performTextInput("CNY")
        compose.onNodeWithTag("currency_option_CN").assertIsSelected()
        compose.onNodeWithTag("currency_search").performTextReplacement("no-such-currency")
        compose.onNodeWithText(t(R.string.currency_no_results)).assertExists()
    }
}
