package com.example.ui

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.CsvParsedRow
import com.example.core.ExperienceProfile
import com.example.core.ExperienceProfileCatalog
import com.example.core.ExperienceProfileConfig
import com.example.core.FinancialInsightsEngine
import com.example.core.InsightItem
import com.example.core.SafeToSpendBreakdown
import com.example.core.SafeToSpendEngine
import com.example.core.TxSnapshot
import com.example.data.HisabRepository
import com.example.data.local.AccountEntity
import com.example.data.local.BudgetEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.DebtEntity
import com.example.data.local.HisabDatabase
import com.example.data.local.JournalEntryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.RecurringBillEntity
import com.example.data.local.SavingsGoalEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserPreferences
import com.example.data.remote.FirestoreSyncRepository
import com.example.data.remote.HisabAuthManager
import com.example.i18n.AppLanguage
import com.example.i18n.HisabStrings
import com.example.i18n.stringsFor
import com.example.monetization.AdAvailabilityStatus
import com.example.monetization.AdMobRewardedAdManager
import com.example.monetization.RewardItemType
import com.example.monetization.RewardUnlockOutcome
import com.example.monetization.RewardedAdController
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.HisabFontId
import com.example.ui.theme.HisabThemeId
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

data class HisabUiState(
    val prefs: UserPreferences = UserPreferences(),
    val strings: HisabStrings = stringsFor(AppLanguage.EN),
    val accounts: List<AccountEntity> = emptyList(),
    val accountBalances: Map<String, Long> = emptyMap(),
    val liquidBalanceMinor: Long = 0L,
    val creditCardDebtMinor: Long = 0L,
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val monthIncomeMinor: Long = 0L,
    val monthExpenseMinor: Long = 0L,
    val prevMonthExpenseMinor: Long = 0L,
    val safeToSpend: SafeToSpendBreakdown = SafeToSpendBreakdown(0, 0, 0, null, 30, 0),
    val budgets: List<BudgetEntity> = emptyList(),
    val budgetSpentMap: Map<String, Long> = emptyMap(),
    val debts: List<DebtEntity> = emptyList(),
    val bills: List<RecurringBillEntity> = emptyList(),
    val annualRecurringMinor: Long = 0L,
    val goals: List<SavingsGoalEntity> = emptyList(),
    val journal: List<JournalEntryEntity> = emptyList(),
    val insights: List<InsightItem> = emptyList(),
    val currentUser: FirebaseUser? = null,
    val isPinUnlocked: Boolean = false,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val statusBanner: String? = null,
    val lastDeletedTx: TransactionEntity? = null,
    val themeSwitchNonce: Int = 0,
    val profileSwitchNonce: Int = 0,
    val adAvailability: AdAvailabilityStatus = AdAvailabilityStatus.IDLE,
    val adError: String? = null,
    val isTestAdMode: Boolean = true,
    val ready: Boolean = false,
) {
    val profileConfig: ExperienceProfileConfig
        get() = ExperienceProfileCatalog.configFor(prefs.experienceProfile)
}

private data class BaseDataBundle(
    val prefs: UserPreferences,
    val accounts: List<AccountEntity>,
    val categories: List<CategoryEntity>,
    val transactions: List<TransactionEntity>,
)

private data class PlanDataBundle(
    val budgets: List<BudgetEntity>,
    val debts: List<DebtEntity>,
    val bills: List<RecurringBillEntity>,
    val goals: List<SavingsGoalEntity>,
    val journal: List<JournalEntryEntity>,
)

private data class MetaState(
    val user: FirebaseUser? = HisabAuthManager.currentUser,
    val pinUnlocked: Boolean = false,
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val statusBanner: String? = null,
    val lastDeletedTx: TransactionEntity? = null,
    val themeSwitchNonce: Int = 0,
    val profileSwitchNonce: Int = 0,
    val adAvailability: AdAvailabilityStatus = AdAvailabilityStatus.IDLE,
    val adError: String? = null,
)

class HisabViewModel(
    private val repository: HisabRepository,
    private val prefsRepo: PreferencesRepository,
    private val cloudSync: FirestoreSyncRepository,
    private val rewardedAdController: RewardedAdController? = null,
) : ViewModel() {

    private val metaState = MutableStateFlow(MetaState(user = HisabAuthManager.currentUser))

    private val baseFlow = combine(
        prefsRepo.preferences,
        repository.accounts,
        repository.categories,
        repository.transactions,
    ) { prefs, accounts, cats, txs ->
        BaseDataBundle(prefs, accounts, cats, txs)
    }

    private val planFlow = combine(
        repository.budgets,
        repository.debts,
        repository.bills,
        repository.goals,
        repository.journal,
    ) { budgets, debts, bills, goals, journal ->
        PlanDataBundle(budgets, debts, bills, goals, journal)
    }

    private data class FinancialProjection(
        val base: BaseDataBundle,
        val plan: PlanDataBundle,
        val strings: HisabStrings,
        val balances: Map<String, Long>,
        val liquidBalance: Long,
        val cardDebt: Long,
        val monthIncome: Long,
        val monthExpense: Long,
        val prevMonthExpense: Long,
        val budgetSpentMap: Map<String, Long>,
        val annualRecurring: Long,
        val safeToSpend: SafeToSpendBreakdown,
        val insights: List<InsightItem>,
    )

    private val projectionFlow = combine(
        baseFlow,
        planFlow,
    ) { base, plan ->
        buildProjection(base, plan)
    }.distinctUntilChanged()
        .flowOn(Dispatchers.Default)

    val uiState: StateFlow<HisabUiState> = combine(
        projectionFlow,
        metaState,
    ) { proj, meta ->
        val lockRequired = proj.base.prefs.hasPinLock || proj.base.prefs.biometricLockEnabled
        val pinOk = !lockRequired || meta.pinUnlocked
        HisabUiState(
            prefs = proj.base.prefs,
            strings = proj.strings,
            accounts = proj.base.accounts,
            accountBalances = proj.balances,
            liquidBalanceMinor = proj.liquidBalance,
            creditCardDebtMinor = proj.cardDebt,
            categories = proj.base.categories,
            transactions = proj.base.transactions,
            monthIncomeMinor = proj.monthIncome,
            monthExpenseMinor = proj.monthExpense,
            prevMonthExpenseMinor = proj.prevMonthExpense,
            safeToSpend = proj.safeToSpend,
            budgets = proj.plan.budgets,
            budgetSpentMap = proj.budgetSpentMap,
            debts = proj.plan.debts,
            bills = proj.plan.bills,
            annualRecurringMinor = proj.annualRecurring,
            goals = proj.plan.goals,
            journal = proj.plan.journal,
            insights = proj.insights,
            currentUser = meta.user,
            isPinUnlocked = pinOk,
            isSyncing = meta.isSyncing,
            syncError = meta.syncError,
            statusBanner = meta.statusBanner,
            lastDeletedTx = meta.lastDeletedTx,
            themeSwitchNonce = meta.themeSwitchNonce,
            profileSwitchNonce = meta.profileSwitchNonce,
            adAvailability = meta.adAvailability,
            adError = meta.adError,
            isTestAdMode = rewardedAdController?.isTestMode ?: true,
            ready = true,
        )
    }.distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = HisabUiState(),
        )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        rewardedAdController?.let { controller ->
            viewModelScope.launch {
                controller.availability.collect { status ->
                    metaState.value = metaState.value.copy(adAvailability = status)
                }
            }
            viewModelScope.launch {
                controller.lastError.collect { err ->
                    metaState.value = metaState.value.copy(adError = err)
                }
            }
        }
    }

    /**
     * Derives immutable dashboard, ledger, budget, and insight projections from Room flows
     * using exact integer minor units and precomputed month timestamp boundaries.
     */
    private fun buildProjection(base: BaseDataBundle, plan: PlanDataBundle): FinancialProjection {
        val prefs = base.prefs
        val strings = stringsFor(prefs.language)
        val catsById = base.categories.associateBy { it.id }

        val curMonthStart = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val curMonthStartMillis = curMonthStart.timeInMillis
        val curMonthEndMillis = (curMonthStart.clone() as Calendar).apply { add(Calendar.MONTH, 1) }.timeInMillis
        val prevMonthStartMillis = (curMonthStart.clone() as Calendar).apply { add(Calendar.MONTH, -1) }.timeInMillis

        // Single pass over all transactions for balances, monthly totals, and budget spend aggregation
        val balances = HashMap<String, Long>(base.accounts.size * 2)
        for (acc in base.accounts) {
            balances[acc.id] = acc.openingBalanceMinor
        }
        val currentMonthTxs = ArrayList<TransactionEntity>(base.transactions.size / 2 + 4)
        var monthIncome = 0L
        var monthExpense = 0L
        var prevMonthExpense = 0L
        var overallCurMonthExpense = 0L
        val expenseByCategory = HashMap<String, Long>(base.categories.size * 2)

        for (tx in base.transactions) {
            val amt = tx.reportingAmountMinor
            when (tx.txType) {
                "INCOME", "REFUND", "DEBT_RECEIVED" -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) + amt
                }
                "EXPENSE", "DEBT_REPAYMENT" -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) - amt
                }
                "TRANSFER", "CREDIT_CARD_PAYMENT" -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) - amt
                    val dest = tx.toAccountId
                    if (!dest.isNullOrBlank()) {
                        balances[dest] = (balances[dest] ?: 0L) + amt
                    }
                }
                "ADJUSTMENT" -> {
                    balances[tx.accountId] = (balances[tx.accountId] ?: 0L) + amt
                }
            }
            val ts = tx.txTimestampMillis
            if (ts in curMonthStartMillis until curMonthEndMillis) {
                currentMonthTxs.add(tx)
                if (tx.txType == "INCOME" || tx.txType == "REFUND") {
                    monthIncome += amt
                } else if (tx.txType == "EXPENSE") {
                    monthExpense += amt
                    overallCurMonthExpense += amt
                    tx.categoryId?.let { catId ->
                        expenseByCategory[catId] = (expenseByCategory[catId] ?: 0L) + amt
                    }
                }
            } else if (ts in prevMonthStartMillis until curMonthStartMillis && tx.txType == "EXPENSE") {
                prevMonthExpense += amt
            }
        }

        var liquidBalance = 0L
        var cardDebt = 0L
        for (acc in base.accounts) {
            if (!acc.archived) {
                val b = balances[acc.id] ?: 0L
                if (acc.accountType == "CREDIT_CARD") {
                    if (b < 0L) cardDebt += -b
                } else {
                    liquidBalance += b
                }
            }
        }

        val budgetSpentMap = plan.budgets.associate { b ->
            val spent = if (b.categoryId == null) overallCurMonthExpense else (expenseByCategory[b.categoryId] ?: 0L)
            b.id to spent
        }

        val overallBudget = plan.budgets.firstOrNull { it.categoryId == null }
        val overallRemaining = overallBudget?.let { (it.limitMinor - (budgetSpentMap[it.id] ?: 0L)) }

        val now = System.currentTimeMillis()
        val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000
        val upcomingBillsMinor = plan.bills
            .filter { it.active && it.billType == "EXPENSE" && it.nextDueMillis <= now + thirtyDaysMs }
            .sumOf { it.amountMinor }

        val annualRecurring = plan.bills
            .filter { it.active && it.billType == "EXPENSE" }
            .sumOf { bill ->
                when (bill.schedule) {
                    "DAILY" -> bill.amountMinor * 365L
                    "WEEKLY" -> bill.amountMinor * 52L
                    "YEARLY" -> bill.amountMinor
                    else -> bill.amountMinor * 12L
                }
            }

        val savingsReserved = plan.goals.filter { !it.completed }.sumOf {
            (it.targetMinor - it.savedMinor).coerceAtLeast(0L) / 6L // gentle monthly reserve estimate
        }.coerceAtMost(liquidBalance.coerceAtLeast(0L) / 2L)

        val safeToSpend = SafeToSpendEngine.calculate(
            liquidBalanceMinor = liquidBalance,
            upcomingBillsMinor = upcomingBillsMinor,
            savingsReserveMinor = savingsReserved,
            overallBudgetRemainingMinor = overallRemaining,
            nowMillis = now,
        )

        val txSnapshots = currentMonthTxs.map { tx ->
            val c = catsById[tx.categoryId]
            TxSnapshot(
                id = tx.id,
                txType = tx.txType,
                reportingAmountMinor = tx.reportingAmountMinor,
                categoryNameEn = c?.nameEn ?: "Other",
                categoryNameBn = c?.nameBn ?: "অন্যান্য",
                timestampMillis = tx.txTimestampMillis,
            )
        }
        val budgetTriples = plan.budgets.map { b ->
            Triple(b.name, budgetSpentMap[b.id] ?: 0L, b.limitMinor)
        }
        val insights = FinancialInsightsEngine.generate(
            currentMonthTxs = txSnapshots,
            previousMonthExpenseMinor = prevMonthExpense,
            currencyCode = prefs.defaultCurrency,
            useBanglaDigits = prefs.useBanglaDigits,
            budgetUtilizations = budgetTriples,
            annualRecurringMinor = annualRecurring,
        )

        return FinancialProjection(
            base = base,
            plan = plan,
            strings = strings,
            balances = balances,
            liquidBalance = liquidBalance,
            cardDebt = cardDebt,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            prevMonthExpense = prevMonthExpense,
            budgetSpentMap = budgetSpentMap,
            annualRecurring = annualRecurring,
            safeToSpend = safeToSpend,
            insights = insights,
        )
    }

    // Auth Actions
    fun onAuthStateChanged(user: FirebaseUser?) {
        metaState.value = metaState.value.copy(user = user)
        if (user != null) {
            viewModelScope.launch {
                prefsRepo.setGuestMode(false)
            }
        }
    }

    fun triggerCloudSync() {
        val state = uiState.value
        val user = metaState.value.user ?: return
        viewModelScope.launch {
            metaState.value = metaState.value.copy(isSyncing = true, syncError = null)
            cloudSync.fetchAppearancePreferences().getOrNull()?.let { remote ->
                prefsRepo.mergeCloudAppearance(
                    remoteAppliedThemeId = remote.appliedThemeId,
                    remoteUnlockedThemes = remote.unlockedThemeIds,
                    remoteSelectedFontId = remote.selectedFontId,
                    remoteUnlockedFonts = remote.unlockedFontIds,
                )
                prefsRepo.mergeCloudExperienceProfile(
                    remoteProfileKey = remote.experienceProfile,
                    remoteUpdatedAtMillis = remote.experienceProfileUpdatedAt,
                )
            }
            val latestPrefs = uiState.value.prefs
            val res = repository.syncAllToCloud(latestPrefs, user.displayName)
            val err = if (res.isFailure) {
                res.exceptionOrNull()?.localizedMessage ?: state.strings.syncErrorBody
            } else null
            val msg = if (res.isSuccess) {
                state.strings.migrateGuestSuccess
            } else {
                state.strings.syncErrorTitle
            }
            metaState.value = metaState.value.copy(
                isSyncing = false,
                syncError = err,
                statusBanner = msg,
            )
        }
    }

    fun clearStatusBanner() {
        metaState.value = metaState.value.copy(statusBanner = null)
    }

    fun deleteAccountDataAndReset() {
        viewModelScope.launch {
            if (HisabAuthManager.currentUser != null) {
                cloudSync.deleteUserCloudRoot()
            }
            repository.clearAllLocalData()
            repository.ensureSeeded()
            metaState.value = metaState.value.copy(statusBanner = uiState.value.strings.dataCleared)
        }
    }

    // Preferences
    fun setLanguage(lang: AppLanguage) = viewModelScope.launch { prefsRepo.setLanguage(lang) }
    fun setCurrency(code: String) = viewModelScope.launch { prefsRepo.setCurrency(code) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    fun setAccentPreset(preset: AccentPreset) = viewModelScope.launch { prefsRepo.setAccentPreset(preset) }
    fun setBanglaDigits(enabled: Boolean) = viewModelScope.launch { prefsRepo.setBanglaDigits(enabled) }
    fun setPrivacyMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setPrivacyMode(enabled) }
    fun setZeroBased(enabled: Boolean) = viewModelScope.launch { prefsRepo.setZeroBasedBudgeting(enabled) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { prefsRepo.setReducedMotion(enabled) }
    fun toggleFavoriteId(id: String) = viewModelScope.launch { prefsRepo.toggleFavoriteId(id) }

    fun setExperienceProfile(profile: ExperienceProfile, triggerAnimation: Boolean = true) {
        viewModelScope.launch {
            val prev = uiState.value.prefs.experienceProfile
            prefsRepo.setExperienceProfile(profile)
            val cfg = ExperienceProfileCatalog.configFor(profile)
            val curMeta = metaState.value
            metaState.value = curMeta.copy(
                profileSwitchNonce = if (triggerAnimation && prev != profile) curMeta.profileSwitchNonce + 1 else curMeta.profileSwitchNonce,
                statusBanner = cfg.switchDoneMessage(uiState.value.strings),
            )
            // Safely sync preference update when signed in without touching any financial records
            val user = metaState.value.user
            if (user != null) {
                runCatching {
                    cloudSync.syncProfile(
                        uiState.value.prefs.copy(
                            experienceProfile = profile,
                            experienceProfileUpdatedAt = System.currentTimeMillis(),
                        ),
                        user.displayName,
                    )
                }
            }
        }
    }

    fun applyTheme(themeId: HisabThemeId, triggerAnimation: Boolean = true) {
        viewModelScope.launch {
            val applied = prefsRepo.setAppliedTheme(themeId)
            if (applied) {
                val cur = metaState.value
                metaState.value = cur.copy(
                    themeSwitchNonce = if (triggerAnimation) cur.themeSwitchNonce + 1 else cur.themeSwitchNonce,
                    statusBanner = uiState.value.strings.themeAppliedMsg,
                )
            }
        }
    }

    fun applyFont(fontId: HisabFontId) {
        viewModelScope.launch {
            if (prefsRepo.setSelectedFont(fontId)) {
                metaState.value = metaState.value.copy(statusBanner = uiState.value.strings.fontAppliedMsg)
            }
        }
    }

    fun resetAppearance() {
        viewModelScope.launch {
            prefsRepo.resetAppearanceToDefault()
            val cur = metaState.value
            metaState.value = cur.copy(
                themeSwitchNonce = cur.themeSwitchNonce + 1,
                statusBanner = uiState.value.strings.appearanceResetDone,
            )
        }
    }

    fun refreshRewardedAd() {
        rewardedAdController?.initializeAndPreload()
    }

    fun requestRewardUnlock(
        activity: Activity?,
        itemType: RewardItemType,
        itemId: String,
        itemLabel: String,
        applyAfterUnlock: Boolean = true,
    ) {
        val controller = rewardedAdController
        if (controller == null) {
            metaState.value = metaState.value.copy(
                adAvailability = AdAvailabilityStatus.UNAVAILABLE,
                statusBanner = uiState.value.strings.adStatusUnavailable,
            )
            return
        }
        controller.showRewardedAd(activity, itemType, itemId) { eventId, earned, errMsg ->
            viewModelScope.launch {
                val s = uiState.value.strings
                if (!earned) {
                    metaState.value = metaState.value.copy(
                        statusBanner = errMsg ?: s.rewardCancelledMsg,
                    )
                    return@launch
                }
                val source = if (controller.isTestMode) "admob_test" else "admob_live"
                when (prefsRepo.grantRewardUnlock(eventId, itemType, itemId, itemLabel, source)) {
                    is RewardUnlockOutcome.Granted -> {
                        if (applyAfterUnlock) {
                            when (itemType) {
                                RewardItemType.THEME -> {
                                    val themeId = HisabThemeId.fromKey(itemId)
                                    prefsRepo.setAppliedTheme(themeId)
                                    metaState.value = metaState.value.copy(
                                        themeSwitchNonce = metaState.value.themeSwitchNonce + 1,
                                        statusBanner = "$itemLabel · ${s.rewardUnlockedMsg}",
                                    )
                                }
                                RewardItemType.FONT -> {
                                    val fontId = HisabFontId.fromKey(itemId)
                                    prefsRepo.setSelectedFont(fontId)
                                    metaState.value = metaState.value.copy(
                                        statusBanner = "$itemLabel · ${s.rewardUnlockedMsg}",
                                    )
                                }
                            }
                        } else {
                            metaState.value = metaState.value.copy(statusBanner = "$itemLabel · ${s.rewardUnlockedMsg}")
                        }
                    }
                    is RewardUnlockOutcome.DuplicateIgnored -> {
                        metaState.value = metaState.value.copy(statusBanner = s.rewardDuplicateMsg)
                    }
                    else -> {
                        metaState.value = metaState.value.copy(statusBanner = s.rewardCancelledMsg)
                    }
                }
            }
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBiometricLock(enabled)
            metaState.value = metaState.value.copy(pinUnlocked = true)
        }
    }

    fun completeOnboarding(
        guestMode: Boolean,
        startingAccountType: String,
        profile: ExperienceProfile = ExperienceProfile.PERSONAL,
    ) {
        viewModelScope.launch {
            val cur = uiState.value.prefs.defaultCurrency
            repository.ensureSeeded(cur, startingAccountType)
            prefsRepo.completeOnboarding(guestMode, profile)
        }
    }

    fun setPinLock(pin: String) {
        val cleaned = pin.filter { it.isDigit() }
        if (cleaned.length != 4) return
        viewModelScope.launch {
            prefsRepo.setPin(cleaned)
            metaState.value = metaState.value.copy(pinUnlocked = true)
        }
    }

    fun removePinLock() {
        viewModelScope.launch {
            prefsRepo.clearPin()
            metaState.value = metaState.value.copy(pinUnlocked = true)
        }
    }

    fun attemptUnlockPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        val ok = prefsRepo.verifyPin(pin, uiState.value.prefs)
        if (ok) metaState.value = metaState.value.copy(pinUnlocked = true)
        return ok
    }

    fun unlockWithBiometric() {
        metaState.value = metaState.value.copy(pinUnlocked = true)
    }

    // CRUD
    fun saveTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.saveTransaction(tx)
            prefsRepo.rememberLastEntryDefaults(tx.accountId, tx.categoryId)
            metaState.value = metaState.value.copy(statusBanner = uiState.value.strings.transactionSaved)
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            repository.deleteTransaction(tx)
            metaState.value = metaState.value.copy(lastDeletedTx = tx, statusBanner = uiState.value.strings.transactionDeleted)
        }
    }

    fun undoLastDelete() {
        val tx = metaState.value.lastDeletedTx ?: return
        viewModelScope.launch {
            repository.saveTransaction(tx)
            metaState.value = metaState.value.copy(lastDeletedTx = null)
        }
    }

    fun duplicateTransaction(tx: TransactionEntity) {
        val copy = tx.copy(
            id = "tx_${UUID.randomUUID().toString().replace("-", "").take(12)}",
            txTimestampMillis = System.currentTimeMillis(),
            createdAtMillis = System.currentTimeMillis(),
            updatedAtMillis = System.currentTimeMillis(),
            syncState = "PENDING",
        )
        saveTransaction(copy)
    }

    fun saveAccount(account: AccountEntity) = viewModelScope.launch { repository.saveAccount(account) }
    fun saveCategory(cat: CategoryEntity) = viewModelScope.launch { repository.saveCategory(cat) }
    fun saveBudget(budget: BudgetEntity) = viewModelScope.launch { repository.saveBudget(budget) }
    fun deleteBudget(id: String) = viewModelScope.launch { repository.deleteBudget(id) }
    fun saveDebt(debt: DebtEntity) = viewModelScope.launch { repository.saveDebt(debt) }
    fun deleteDebt(id: String) = viewModelScope.launch { repository.deleteDebt(id) }

    fun recordDebtRepayment(debt: DebtEntity, repayMinor: Long, accountId: String) {
        viewModelScope.launch {
            val newRemaining = (debt.remainingMinor - repayMinor).coerceAtLeast(0L)
            repository.saveDebt(debt.copy(remainingMinor = newRemaining, settled = newRemaining == 0L))
            val txType = if (debt.direction == "LENT") "DEBT_RECEIVED" else "DEBT_REPAYMENT"
            repository.saveTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                    txType = txType,
                    amountMinor = repayMinor,
                    originalCurrency = debt.currency,
                    reportingAmountMinor = repayMinor,
                    reportingCurrency = uiState.value.prefs.defaultCurrency,
                    exchangeRate = "1.00",
                    accountId = accountId,
                    description = "${debt.personName} (${debt.direction})",
                    notes = "Debt repayment linked to ${debt.personName}",
                )
            )
        }
    }

    fun saveBill(bill: RecurringBillEntity) = viewModelScope.launch { repository.saveBill(bill) }
    fun deleteBill(id: String) = viewModelScope.launch { repository.deleteBill(id) }

    fun markBillPaid(bill: RecurringBillEntity) {
        viewModelScope.launch {
            val cal = Calendar.getInstance().apply { timeInMillis = bill.nextDueMillis }
            when (bill.schedule) {
                "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
                "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                "YEARLY" -> cal.add(Calendar.YEAR, 1)
                else -> cal.add(Calendar.MONTH, 1)
            }
            repository.saveBill(bill.copy(nextDueMillis = cal.timeInMillis, lastPaidMillis = System.currentTimeMillis()))
            repository.saveTransaction(
                TransactionEntity(
                    id = "tx_${UUID.randomUUID().toString().replace("-", "").take(12)}",
                    txType = bill.billType,
                    amountMinor = bill.amountMinor,
                    originalCurrency = bill.currency,
                    reportingAmountMinor = bill.amountMinor,
                    reportingCurrency = uiState.value.prefs.defaultCurrency,
                    exchangeRate = "1.00",
                    categoryId = bill.categoryId ?: if (bill.billType == "INCOME") "cat_salary" else "cat_bills",
                    accountId = bill.accountId,
                    description = bill.title,
                    merchant = bill.title,
                )
            )
        }
    }

    fun saveGoal(goal: SavingsGoalEntity) = viewModelScope.launch { repository.saveGoal(goal) }
    fun deleteGoal(id: String) = viewModelScope.launch { repository.deleteGoal(id) }

    fun adjustGoal(goal: SavingsGoalEntity, deltaMinor: Long) {
        viewModelScope.launch {
            val next = (goal.savedMinor + deltaMinor).coerceAtLeast(0L)
            repository.saveGoal(goal.copy(savedMinor = next, completed = next >= goal.targetMinor))
        }
    }

    fun saveJournal(entry: JournalEntryEntity) = viewModelScope.launch { repository.saveJournal(entry) }
    fun deleteJournal(id: String) = viewModelScope.launch { repository.deleteJournal(id) }

    fun importCsv(rows: List<CsvParsedRow>, accountId: String) {
        viewModelScope.launch {
            val current = uiState.value
            val imported = repository.importCsvRows(rows, accountId, current.prefs.defaultCurrency)
            val msg = current.strings.formatImportedEntries(imported, current.prefs.useBanglaDigits)
            metaState.value = metaState.value.copy(statusBanner = msg)
        }
    }

    suspend fun exportCsvString(): String = repository.buildCsvStatement()
    suspend fun exportJsonBackup(): String = repository.buildJsonBackup()

    companion object {
        fun provideFactory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val appCtx = context.applicationContext
                val db = HisabDatabase.getInstance(appCtx)
                val cloud = FirestoreSyncRepository(appCtx)
                val repo = HisabRepository(db.hisabDao(), cloud)
                val prefs = PreferencesRepository(appCtx)
                val adManager = AdMobRewardedAdManager(appCtx)
                return HisabViewModel(repo, prefs, cloud, adManager) as T
            }
        }
    }
}
