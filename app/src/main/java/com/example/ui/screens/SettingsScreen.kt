package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Surface
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import coil.compose.AsyncImage
import com.example.core.CsvParsedRow
import com.example.core.ExperienceProfile
import com.example.core.ExperienceProfileCatalog
import com.example.core.MoneyMath
import com.example.core.SupportedCurrency
import com.example.data.local.AccountEntity
import com.example.data.remote.HisabAuthManager
import com.example.i18n.AppLanguage
import com.example.ui.HisabUiState
import com.example.ui.components.BrandedEmptyState
import com.example.ui.components.EmptyStateKind
import com.example.ui.components.HisabButtonState
import com.example.ui.components.HisabCard
import com.example.ui.components.HisabDestructiveButton
import com.example.ui.components.HisabIconActionButton
import com.example.ui.components.HisabPillGlideGroup
import com.example.ui.components.HisabPrimaryButton
import com.example.ui.components.HisabProgressButton
import com.example.ui.components.HisabSecondaryButton
import com.example.ui.components.HisabStaggeredReveal
import com.example.ui.components.HisabSyncStatusChip
import com.example.ui.components.HisabTertiaryButton
import com.example.ui.components.HisabText
import com.example.ui.components.HisabToggleSwitch
import com.example.ui.components.MoneyText
import com.example.ui.components.HisabAccountBadge
import com.example.ui.components.ProfileSwitchPreviewSheet
import com.example.ui.components.ProfileThumbnailCard
import com.example.ui.components.accountIconFor
import com.example.ui.security.BiometricAvailability
import com.example.ui.security.BiometricLockHelper
import com.example.ui.theme.AccentPreset
import com.example.ui.theme.HisabMotion
import com.example.ui.theme.HisabSpacing
import com.example.ui.theme.LocalHisabExtraColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: HisabUiState,
    onBack: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentPreset) -> Unit,
    onBanglaDigitsChange: (Boolean) -> Unit,
    onPrivacyModeChange: (Boolean) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit = {},
    onBiometricLockChange: (Boolean) -> Unit = {},
    onSetPin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onSaveAccount: (AccountEntity) -> Unit,
    onGoogleSignedIn: (FirebaseUser) -> Unit,
    onSignOutComplete: () -> Unit,
    onSyncNow: () -> Unit,
    onDeleteAllData: () -> Unit,
    onImportCsv: (List<CsvParsedRow>, String) -> Unit,
    onExportJsonBackup: suspend () -> String,
    onOpenThemes: () -> Unit = {},
    onOpenRewards: () -> Unit = {},
    onChangeExperienceProfile: (ExperienceProfile) -> Unit = {},
) {
    BackHandler(onBack = onBack)

    val s = state.strings
    val extra = LocalHisabExtraColors.current
    val reduced = LocalReducedMotion.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var biometricNote by remember { mutableStateOf<String?>(null) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewCandidateProfile by remember { mutableStateOf<ExperienceProfile?>(null) }

    var appearanceExpanded by rememberSaveable { mutableStateOf(true) }
    var privacyExpanded by rememberSaveable { mutableStateOf(true) }
    var accountsExpanded by rememberSaveable { mutableStateOf(true) }
    var backupExpanded by rememberSaveable { mutableStateOf(false) }
    var aboutExpanded by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(extra.background)
            .testTag("settings_screen"),
        contentPadding = PaddingValues(
            start = HisabSpacing.screenHorizontal,
            end = HisabSpacing.screenHorizontal,
            top = 12.dp,
            bottom = 48.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HisabIconActionButton(
                        icon = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = s.back,
                        onClick = onBack,
                        tint = extra.textPrimary,
                        modifier = Modifier.testTag("settings_back_button"),
                    )
                    Spacer(Modifier.width(4.dp))
                    HisabText(
                        text = s.settings,
                        style = MaterialTheme.typography.headlineMedium,
                        color = extra.textPrimary,
                    )
                }
                HisabSyncStatusChip(
                    isSignedIn = state.currentUser != null,
                    isSyncing = state.isSyncing,
                    hasSyncError = state.syncError != null,
                    strings = s,
                    onClick = if (state.currentUser != null) onSyncNow else null,
                )
            }
        }

        // Account & Cloud Sync Card
        item {
            HisabStaggeredReveal(index = 0) {
            HisabCard(
                glass = true,
                modifier = Modifier.animateContentSize(HisabMotion.intSizeTween(reduced)),
            ) {
                val user = state.currentUser
                if (user != null) {
                    HisabText(s.signedInAs, style = MaterialTheme.typography.labelSmall, color = extra.textSecondary)
                    Spacer(Modifier.height(2.dp))
                    HisabText(
                        text = user.displayName ?: user.email ?: "Google User",
                        style = MaterialTheme.typography.titleMedium,
                        color = extra.textPrimary,
                    )
                    user.email?.let { HisabText(it, style = MaterialTheme.typography.bodySmall, color = extra.textSecondary) }
                    AnimatedVisibility(
                        visible = state.syncError != null,
                        enter = HisabMotion.expandableEnter(reduced),
                        exit = HisabMotion.expandableExit(reduced),
                    ) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            HisabText(
                                text = "${s.syncErrorTitle}: ${state.syncError ?: s.syncErrorBody}",
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.expense,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HisabProgressButton(
                            text = if (state.syncError != null) s.retry else s.syncNow,
                            state = when {
                                state.isSyncing -> HisabButtonState.LOADING
                                state.syncError != null -> HisabButtonState.ERROR
                                else -> HisabButtonState.IDLE
                            },
                            icon = Icons.Outlined.CloudSync,
                            loadingText = s.loading,
                            errorText = s.retry,
                            onClick = onSyncNow,
                            modifier = Modifier.weight(1f),
                            testTag = "settings_sync_button",
                        )
                        HisabSecondaryButton(
                            text = s.signOut,
                            onClick = {
                                scope.launch {
                                    HisabAuthManager.signOut(credentialManager)
                                    onSignOutComplete()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    HisabText(s.guestModeActive, style = MaterialTheme.typography.titleMedium, color = extra.textPrimary)
                    Spacer(Modifier.height(4.dp))
                    HisabText(s.guestModeNote, style = MaterialTheme.typography.bodySmall, color = extra.textSecondary)
                    AnimatedVisibility(
                        visible = authError != null,
                        enter = HisabMotion.expandableEnter(reduced),
                        exit = HisabMotion.expandableExit(reduced),
                    ) {
                        Column {
                            Spacer(Modifier.height(6.dp))
                            HisabText(authError.orEmpty(), color = extra.expense, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    HisabPrimaryButton(
                        text = s.continueWithGoogle,
                        loading = isSigningIn,
                        onClick = {
                            isSigningIn = true
                            authError = null
                            HisabAuthManager.launchGoogleSignIn(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = { u -> isSigningIn = false; onGoogleSignedIn(u) },
                                onAuthError = { err -> isSigningIn = false; authError = err },
                                onAuthCancelled = { isSigningIn = false },
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            }
        }

        // Experience Profile Switcher Card
        item {
            val activeCfg = state.profileConfig
            val activeAccent = Color(activeCfg.accentHex)
            val previewPainter = if (LocalInspectionMode.current) {
                painterResource(activeCfg.illustrationRes)
            } else null

            HisabStaggeredReveal(index = 1) {
                HisabCard(
                    modifier = Modifier.testTag("settings_experience_profile_card"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            HisabText(
                                text = s.profileSettingsSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = extra.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(2.dp))
                            HisabText(
                                text = "${s.profileCurrentLabel}: ${activeCfg.title(s)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = activeAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = activeAccent.copy(alpha = 0.14f),
                        ) {
                            HisabText(
                                text = activeCfg.badgeLabel(s),
                                style = MaterialTheme.typography.labelSmall,
                                color = activeAccent,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Active profile summary banner
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(extra.subtleSurface)
                            .border(1.dp, activeAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(78.dp)
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0B1526)),
                        ) {
                            AsyncImage(
                                model = activeCfg.illustrationRes,
                                contentDescription = activeCfg.title(s),
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            HisabText(
                                text = activeCfg.title(s),
                                style = MaterialTheme.typography.titleSmall,
                                color = extra.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            HisabText(
                                text = activeCfg.shortDescription(s),
                                style = MaterialTheme.typography.bodySmall,
                                color = extra.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Compact thumbnail switcher for all 3 profiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExperienceProfileCatalog.all.forEach { cfg ->
                            ProfileThumbnailCard(
                                config = cfg,
                                strings = s,
                                active = cfg.profile == state.prefs.experienceProfile,
                                onClick = { previewCandidateProfile = cfg.profile },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        HisabSecondaryButton(
                            text = s.profilePreviewAction,
                            icon = Icons.Outlined.Visibility,
                            onClick = { previewCandidateProfile = state.prefs.experienceProfile },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_preview_experience_button"),
                        )
                        HisabPrimaryButton(
                            text = s.profileChangeAction,
                            onClick = {
                                val nextProfile = when (state.prefs.experienceProfile) {
                                    ExperienceProfile.STUDENT -> ExperienceProfile.PERSONAL
                                    ExperienceProfile.PERSONAL -> ExperienceProfile.PROFESSIONAL
                                    ExperienceProfile.PROFESSIONAL -> ExperienceProfile.STUDENT
                                }
                                previewCandidateProfile = nextProfile
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("settings_change_experience_button"),
                        )
                    }
                }
            }
        }

        // Language, Currency, Appearance & Reduced Motion
        item {
            HisabStaggeredReveal(index = 2) {
            HisabCard(modifier = Modifier.animateContentSize(HisabMotion.intSizeTween(reduced))) {
                ExpandableSettingsHeader(
                    title = s.appearance,
                    expanded = appearanceExpanded,
                    onToggle = { appearanceExpanded = !appearanceExpanded },
                    testTag = "settings_section_appearance",
                )
                AnimatedVisibility(
                    visible = appearanceExpanded,
                    enter = HisabMotion.expandableEnter(reduced),
                    exit = HisabMotion.expandableExit(reduced),
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        HisabText(s.chooseLanguage, style = MaterialTheme.typography.titleSmall, color = extra.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        HisabPillGlideGroup(
                            options = AppLanguage.entries.map { it to it.label },
                            selected = state.prefs.language,
                            onSelect = onLanguageChange,
                        )
                        Spacer(Modifier.height(14.dp))
                        HisabText(s.chooseCurrency, style = MaterialTheme.typography.titleSmall, color = extra.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SupportedCurrency.entries.forEach { cur ->
                                FilterChip(
                                    selected = state.prefs.defaultCurrency == cur.code,
                                    onClick = { onCurrencyChange(cur.code) },
                                    label = { HisabText("${cur.symbol} ${cur.code}", style = MaterialTheme.typography.labelMedium) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        HisabText(s.chooseTheme, style = MaterialTheme.typography.titleSmall, color = extra.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        HisabPillGlideGroup(
                            options = listOf(
                                ThemeMode.DARK to s.themeDark,
                                ThemeMode.LIGHT to s.themeLight,
                                ThemeMode.SYSTEM to s.themeSystem,
                            ),
                            selected = state.prefs.themeMode,
                            onSelect = onThemeModeChange,
                            compact = true,
                        )
                        Spacer(Modifier.height(14.dp))
                        HisabText(s.accentColor, style = MaterialTheme.typography.titleSmall, color = extra.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AccentPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = state.prefs.accentPreset == preset,
                                    onClick = { onAccentChange(preset) },
                                    label = {
                                        HisabText(
                                            text = s.formatAccentPreset(preset.key),
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HisabText(s.banglaDigits, style = MaterialTheme.typography.bodyMedium, color = extra.textPrimary)
                            HisabToggleSwitch(state.prefs.useBanglaDigits, onBanglaDigitsChange)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                                HisabText(s.reducedMotion, style = MaterialTheme.typography.bodyMedium, color = extra.textPrimary)
                                HisabText(s.reducedMotionDesc, style = MaterialTheme.typography.bodySmall, color = extra.textSecondary)
                            }
                            HisabToggleSwitch(
                                checked = state.prefs.reducedMotion,
                                onCheckedChange = onReducedMotionChange,
                                modifier = Modifier.testTag("reduced_motion_switch"),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            HisabSecondaryButton(
                                text = s.openThemeStudio,
                                onClick = onOpenThemes,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_open_theme_studio"),
                            )
                            HisabSecondaryButton(
                                text = s.openRewardsCenter,
                                onClick = onOpenRewards,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_open_rewards"),
                            )
                        }
                    }
                }
            }
            }
        }

        // Privacy & PIN / Fingerprint Lock
        item {
            HisabStaggeredReveal(index = 2) {
            HisabCard(modifier = Modifier.animateContentSize(HisabMotion.intSizeTween(reduced))) {
                ExpandableSettingsHeader(
                    title = s.privacySecurity,
                    expanded = privacyExpanded,
                    onToggle = { privacyExpanded = !privacyExpanded },
                    testTag = "settings_section_privacy",
                )
                AnimatedVisibility(
                    visible = privacyExpanded,
                    enter = HisabMotion.expandableEnter(reduced),
                    exit = HisabMotion.expandableExit(reduced),
                ) {
                    Column {
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                HisabText(s.privacyMode, style = MaterialTheme.typography.bodyMedium, color = extra.textPrimary)
                                HisabText(s.privacyModeDesc, style = MaterialTheme.typography.bodySmall, color = extra.textSecondary)
                            }
                            HisabToggleSwitch(state.prefs.privacyMode, onPrivacyModeChange)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            HisabSecondaryButton(
                                text = if (state.prefs.hasPinLock) s.changePin else s.setPin,
                                icon = Icons.Outlined.Lock,
                                onClick = { showPinDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_set_pin_button"),
                            )
                            AnimatedVisibility(
                                visible = state.prefs.hasPinLock,
                                enter = HisabMotion.expandableEnter(reduced),
                                exit = HisabMotion.expandableExit(reduced),
                            ) {
                                HisabTertiaryButton(
                                    text = s.removePin,
                                    onClick = onRemovePin,
                                    color = extra.expense,
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        HorizontalDivider(color = extra.border.copy(alpha = 0.55f))
                        Spacer(Modifier.height(12.dp))
                        val bioAvailability = remember(context) { BiometricLockHelper.checkAvailability(context) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fingerprint,
                                    contentDescription = s.biometricLock,
                                    tint = extra.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    HisabText(s.biometricLock, style = MaterialTheme.typography.bodyMedium, color = extra.textPrimary)
                                    HisabText(
                                        text = when (bioAvailability) {
                                            BiometricAvailability.AVAILABLE -> s.biometricLockDesc
                                            BiometricAvailability.NONE_ENROLLED -> s.biometricNotEnrolled
                                            BiometricAvailability.UNAVAILABLE -> s.biometricUnavailable
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = extra.textSecondary,
                                    )
                                }
                            }
                            HisabToggleSwitch(
                                checked = state.prefs.biometricLockEnabled,
                                onCheckedChange = { wantEnabled ->
                                    biometricNote = null
                                    if (!wantEnabled) {
                                        onBiometricLockChange(false)
                                    } else {
                                        when (BiometricLockHelper.checkAvailability(context)) {
                                            BiometricAvailability.AVAILABLE -> {
                                                BiometricLockHelper.authenticate(
                                                    context = context,
                                                    title = s.biometricLock,
                                                    subtitle = s.biometricPromptSubtitle,
                                                    negativeButtonText = s.cancel,
                                                    allowDeviceCredentialFallback = false,
                                                    onSuccess = { onBiometricLockChange(true) },
                                                    onError = { err -> biometricNote = err },
                                                    onCancelled = {},
                                                )
                                            }
                                            BiometricAvailability.NONE_ENROLLED -> {
                                                biometricNote = s.biometricNotEnrolled
                                                BiometricLockHelper.launchEnrollmentSettings(context)
                                            }
                                            BiometricAvailability.UNAVAILABLE -> {
                                                biometricNote = s.biometricUnavailable
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("biometric_lock_switch"),
                            )
                        }
                        AnimatedVisibility(
                            visible = biometricNote != null,
                            enter = HisabMotion.expandableEnter(reduced),
                            exit = HisabMotion.expandableExit(reduced),
                        ) {
                            Column {
                                Spacer(Modifier.height(6.dp))
                                HisabText(biometricNote.orEmpty(), style = MaterialTheme.typography.bodySmall, color = extra.expense)
                            }
                        }
                    }
                }
            }
            }
        }

        // Accounts Manager
        item {
            HisabStaggeredReveal(index = 3) {
            HisabCard(modifier = Modifier.animateContentSize(HisabMotion.intSizeTween(reduced))) {
                ExpandableSettingsHeader(
                    title = s.manageAccounts,
                    leadingIcon = Icons.Outlined.AccountBalanceWallet,
                    expanded = accountsExpanded,
                    onToggle = { accountsExpanded = !accountsExpanded },
                    testTag = "settings_section_accounts",
                )
                AnimatedVisibility(
                    visible = accountsExpanded,
                    enter = HisabMotion.expandableEnter(reduced),
                    exit = HisabMotion.expandableExit(reduced),
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            HisabText(
                                s.manualTrackingNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = extra.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            HisabTertiaryButton(
                                text = s.add,
                                icon = Icons.Outlined.Add,
                                onClick = { showAccountDialog = true },
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        if (state.accounts.isEmpty()) {
                            BrandedEmptyState(
                                title = s.noAccountsTitle,
                                body = s.noAccountsBody,
                                kind = EmptyStateKind.NO_ACCOUNTS,
                                showIllustration = false,
                            )
                        } else {
                            state.accounts.forEachIndexed { idx, acc ->
                                if (idx > 0) HorizontalDivider(color = extra.border.copy(alpha = 0.5f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        HisabAccountBadge(
                                            accountType = acc.accountType,
                                            size = 36.dp,
                                            contentDescription = acc.name,
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            HisabText(acc.name, style = MaterialTheme.typography.bodyMedium, color = extra.textPrimary)
                                            HisabText(s.formatAccountType(acc.accountType), style = MaterialTheme.typography.labelSmall, color = extra.textSecondary)
                                        }
                                    }
                                    MoneyText(
                                        text = MoneyMath.formatMoney(
                                            state.accountBalances[acc.id] ?: 0L,
                                            acc.currency,
                                            state.prefs.useBanglaDigits,
                                            privacyMasked = state.prefs.privacyMode,
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = extra.textPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }
        }

        // Backup & Import Center (Expandable)
        item {
            HisabStaggeredReveal(index = 4) {
            HisabCard(modifier = Modifier.animateContentSize(HisabMotion.intSizeTween(reduced))) {
                ExpandableSettingsHeader(
                    title = s.backupRestore,
                    expanded = backupExpanded,
                    onToggle = { backupExpanded = !backupExpanded },
                    testTag = "settings_section_backup",
                )
                AnimatedVisibility(
                    visible = backupExpanded,
                    enter = HisabMotion.expandableEnter(reduced),
                    exit = HisabMotion.expandableExit(reduced),
                ) {
                    Column {
                        Spacer(Modifier.height(12.dp))
                        HisabSecondaryButton(
                            text = s.csvImportCenter,
                            icon = Icons.Outlined.UploadFile,
                            onClick = { showCsvDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        HisabSecondaryButton(
                            text = s.exportJsonBackup,
                            icon = Icons.Outlined.Share,
                            onClick = {
                                scope.launch {
                                    val json = onExportJsonBackup()
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/json"
                                        putExtra(Intent.EXTRA_SUBJECT, s.emailSubjectBackup)
                                        putExtra(Intent.EXTRA_TEXT, json)
                                    }
                                    context.startActivity(Intent.createChooser(intent, s.exportJsonBackup))
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            }
        }

        // About EdgarWorks (Expandable)
        item {
            HisabStaggeredReveal(index = 5) {
            HisabCard(modifier = Modifier.animateContentSize(HisabMotion.intSizeTween(reduced))) {
                ExpandableSettingsHeader(
                    title = s.aboutTitle,
                    expanded = aboutExpanded,
                    onToggle = { aboutExpanded = !aboutExpanded },
                    testTag = "settings_section_about",
                )
                AnimatedVisibility(
                    visible = aboutExpanded,
                    enter = HisabMotion.expandableEnter(reduced),
                    exit = HisabMotion.expandableExit(reduced),
                ) {
                    Column {
                        Spacer(Modifier.height(8.dp))
                        HisabText(s.aboutDescription, style = MaterialTheme.typography.bodySmall, color = extra.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        HisabText(
                            text = "${s.creatorBy} · ${s.studioName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = extra.primary,
                        )
                        Spacer(Modifier.height(6.dp))
                        HisabText(s.rewardsNote, style = MaterialTheme.typography.labelSmall, color = extra.textSecondary)
                        Spacer(Modifier.height(4.dp))
                        HisabText(s.localOnlyNotice, style = MaterialTheme.typography.labelSmall, color = extra.textSecondary)
                    }
                }
            }
            }
        }

        // Danger Zone — Delete Data
        item {
            HisabDestructiveButton(
                text = s.deleteAccount,
                icon = Icons.Outlined.DeleteForever,
                onClick = { showDeleteConfirm = true },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    if (showPinDialog) {
        SetPinDialog(
            strings = s,
            hasExistingPin = state.prefs.hasPinLock,
            onDismiss = { showPinDialog = false },
            onConfirmPin = onSetPin,
        )
    }

    if (showAccountDialog) {
        AddAccountDialog(
            strings = s,
            defaultCurrency = state.prefs.defaultCurrency,
            onDismiss = { showAccountDialog = false },
            onSaveAccount = onSaveAccount,
        )
    }

    if (showCsvDialog) {
        CsvImportDialog(
            state = state,
            onDismiss = { showCsvDialog = false },
            onImportCsv = onImportCsv,
        )
    }

    if (showDeleteConfirm) {
        DeleteDataConfirmDialog(
            strings = s,
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                showDeleteConfirm = false
                scope.launch {
                    onDeleteAllData()
                    HisabAuthManager.signOut(credentialManager)
                    onSignOutComplete()
                }
            },
        )
    }

    previewCandidateProfile?.let { initialCandidate ->
        ProfileSwitchPreviewSheet(
            currentProfile = state.prefs.experienceProfile,
            initialCandidate = initialCandidate,
            categories = state.categories,
            isBangla = state.prefs.language == AppLanguage.BN,
            strings = s,
            onDismiss = { previewCandidateProfile = null },
            onConfirmSwitch = { chosen ->
                previewCandidateProfile = null
                onChangeExperienceProfile(chosen)
            },
        )
    }
}

@Composable
private fun ExpandableSettingsHeader(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    leadingIcon: ImageVector? = null,
) {
    val extra = LocalHisabExtraColors.current
    val reduced = LocalReducedMotion.current
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HisabMotion.smallStateTween(reduced),
        label = "settings_chevron_rotation",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, tint = extra.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            HisabText(title, style = MaterialTheme.typography.titleMedium, color = extra.textPrimary)
        }
        Icon(
            imageVector = Icons.Outlined.KeyboardArrowDown,
            contentDescription = title,
            tint = extra.textSecondary,
            modifier = Modifier
                .size(22.dp)
                .rotate(rotation),
        )
    }
}
