package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.local.AccountEntity
import com.example.data.local.DebtEntity
import com.example.data.local.RecurringBillEntity
import com.example.data.local.UserPreferences
import com.example.i18n.EnglishStrings
import com.example.ui.HisabUiState
import com.example.ui.components.DueUrgency
import com.example.ui.components.HisabDueCalculator
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.theme.HisabTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h800dp-xxhdpi")
class HisabDuesAndOnboardingRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun dueCalculatorOrdersOverdueTodaySoonUpcomingAndNoDate() {
        val now = System.currentTimeMillis()
        val day = 86_400_000L
        val bills = listOf(
            RecurringBillEntity("b_soon", "Internet", 120_000L, "BDT", "acc_cash", "cat_bills", "MONTHLY", "EXPENSE", now + 4 * day),
            RecurringBillEntity("b_late", "Rent", 1_500_000L, "BDT", "acc_cash", "cat_bills", "MONTHLY", "EXPENSE", now - 2 * day),
        )
        val debts = listOf(
            DebtEntity("d_nodate", "Rafiq", "LENT", 50_000L, 50_000L, "BDT", dueDateMillis = null),
            DebtEntity("d_today", "Karim", "BORROWED", 80_000L, 80_000L, "BDT", dueDateMillis = now),
        )
        val cards = listOf(
            AccountEntity("acc_cc", "City Amex", "CREDIT_CARD", "BDT", 0L, creditLimitMinor = 10_000_000L, dueDay = 25),
        )

        val result = HisabDueCalculator.buildDueItems(
            bills = bills,
            debts = debts,
            accounts = cards,
            accountBalances = mapOf("acc_cc" to -200_000L),
            nowMillis = now,
        )

        assertEquals(DueUrgency.OVERDUE, result[0].urgency)
        assertEquals("Rent", result[0].title)
        assertEquals(DueUrgency.TODAY, result[1].urgency)
        assertEquals("Karim", result[1].title)
        assertEquals(DueUrgency.NO_DATE, result.last().urgency)
        assertEquals("Rafiq", result.last().title)
        assertTrue(HisabDueCalculator.activeUrgentCount(result) >= 3)
    }

    @Test
    fun homeDashboardShowsDuesCardAndAllowsMarkBillPaid() {
        val now = System.currentTimeMillis()
        val overdueBill = RecurringBillEntity(
            id = "bill_rent",
            title = "House Rent",
            amountMinor = 1_500_000L,
            currency = "BDT",
            accountId = "acc_cash",
            categoryId = "cat_bills",
            schedule = "MONTHLY",
            billType = "EXPENSE",
            nextDueMillis = now - 2L * 86_400_000L,
        )
        var paidBillId: String? = null
        val uiState = HisabUiState(
            ready = true,
            prefs = UserPreferences(themeMode = ThemeMode.DARK, reducedMotion = true),
            accounts = listOf(AccountEntity("acc_cash", "Cash", "CASH", "BDT", 0L)),
            bills = listOf(overdueBill),
        )

        composeRule.setContent {
            HisabTheme(themeMode = ThemeMode.DARK, userReducedMotion = true) {
                HomeDashboardScreen(
                    state = uiState,
                    onTogglePrivacy = {},
                    onOpenSettings = {},
                    onQuickAdd = { _, _, _ -> },
                    onOpenLedger = {},
                    onOpenBudgets = {},
                    onMarkBillPaid = { paidBillId = it.id },
                    onEditTransaction = {},
                )
            }
        }

        composeRule.onNodeWithTag("home_dues_card").assertIsDisplayed()
        composeRule.onNodeWithText("House Rent").assertIsDisplayed()
        composeRule.onNodeWithTag("home_due_pay_bill_rent").performClick()
        assertEquals("bill_rent", paidBillId)
    }

    @Test
    fun moreHubDisplaysDuesAndDebtsEntryOpeningTabTwo() {
        var openedTab: Int? = null
        val uiState = HisabUiState(
            ready = true,
            prefs = UserPreferences(themeMode = ThemeMode.DARK, reducedMotion = true),
            debts = listOf(DebtEntity("d1", "Nadia", "BORROWED", 100_000L, 100_000L, "BDT")),
        )

        composeRule.setContent {
            HisabTheme(themeMode = ThemeMode.DARK, userReducedMotion = true) {
                MoreHubScreen(
                    state = uiState,
                    onOpenPlan = { openedTab = it },
                    onOpenJournal = {},
                    onOpenAccounts = {},
                    onOpenRecurring = {},
                    onOpenSharedSplitter = {},
                    onOpenSettings = {},
                )
            }
        }

        composeRule.onNodeWithTag("more_item_dues").assertIsDisplayed().performClick()
        assertEquals(2, openedTab)
    }

    @Test
    fun onboardingHeroAndWalletSelectionWorkCleanly() {
        var finishedAccount: String? = null
        var finishedGuest: Boolean? = null

        composeRule.setContent {
            HisabTheme(themeMode = ThemeMode.DARK, userReducedMotion = true) {
                OnboardingScreen(
                    prefs = UserPreferences(themeMode = ThemeMode.DARK, reducedMotion = true),
                    strings = EnglishStrings,
                    onLanguageChange = {},
                    onCurrencyChange = {},
                    onThemeChange = {},
                    onGoogleSignedIn = {},
                    onFinish = { guest, acc ->
                        finishedGuest = guest
                        finishedAccount = acc
                    },
                )
            }
        }

        composeRule.onNodeWithTag("onboarding_hero_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding_next_button").performClick()
        composeRule.onNodeWithTag("onboarding_wallet_BKASH").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("continue_guest_button").performClick()

        assertEquals(true, finishedGuest)
        assertEquals("BKASH", finishedAccount)
    }
}
