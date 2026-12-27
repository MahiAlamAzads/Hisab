package com.example.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.core.SupportedCurrency
import com.example.data.local.UserPreferences
import com.example.data.remote.HisabAuthManager
import com.example.i18n.AppLanguage
import com.example.i18n.HisabStrings
import com.example.ui.components.HisabAccountBadge
import com.example.ui.components.HisabButtonState
import com.example.ui.components.HisabCard
import com.example.ui.components.HisabIconActionButton
import com.example.ui.components.HisabPillGlideGroup
import com.example.ui.components.HisabPrimaryButton
import com.example.ui.components.HisabProgressButton
import com.example.ui.components.HisabScrollablePillStrip
import com.example.ui.components.HisabSecondaryButton
import com.example.ui.components.HisabStaggeredReveal
import com.example.ui.components.HisabText
import com.example.ui.components.HisabToolBadge
import com.example.ui.components.rememberPressScale
import com.example.ui.components.toggleSquash
import com.example.ui.components.velocityTilt
import com.example.ui.theme.HisabMotion
import com.example.ui.theme.HisabSpacing
import com.example.ui.theme.LocalHisabExtraColors
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.ThemeMode
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    prefs: UserPreferences,
    strings: HisabStrings,
    onLanguageChange: (AppLanguage) -> Unit,
    onCurrencyChange: (String) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onGoogleSignedIn: (FirebaseUser) -> Unit,
    onFinish: (guestMode: Boolean, startingAccountType: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val extra = LocalHisabExtraColors.current
    val reduced = LocalReducedMotion.current

    var step by remember { mutableIntStateOf(0) }
    var startingAccount by remember { mutableStateOf("CASH") }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val logoAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val logoScale = remember { Animatable(if (reduced) 1f else 0.80f) }
    LaunchedEffect(reduced) {
        if (!reduced) {
            launch { logoAlpha.animateTo(1f, HisabMotion.enterTween(HisabMotion.ENTRANCE_MS, reduced = false)) }
            launch { logoScale.animateTo(1f, HisabMotion.BouncySpring) }
        }
    }
    val emblemFloatY = if (reduced) {
        0f
    } else {
        val inf = rememberInfiniteTransition(label = "onboarding_emblem_float")
        val y by inf.animateFloat(
            initialValue = -3.5f,
            targetValue = 3.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "emblem_float_y",
        )
        y
    }

    val heroPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_fintech_onboarding_hero_1798221388715)
    } else null
    val logoPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.ic_hisab_logo_art_1798219797280)
    } else null
    val journalPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_onboarding_journal_1798219798969)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        extra.primarySoft.copy(alpha = 0.52f),
                        extra.background,
                        extra.background,
                    ),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HisabSpacing.screenHorizontal, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Back (on step 1) / Language Toggle / Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (step == 1) {
                        HisabIconActionButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = strings.back,
                            onClick = { step = 0 },
                            tint = extra.textPrimary,
                            modifier = Modifier.testTag("onboarding_back_button"),
                        )
                        Spacer(Modifier.width(2.dp))
                    }
                    HisabPillGlideGroup(
                        options = AppLanguage.entries.map { it to it.label },
                        selected = prefs.language,
                        onSelect = onLanguageChange,
                        optionTestTags = AppLanguage.entries.associateWith { "lang_chip_${it.code}" },
                        compact = true,
                        modifier = Modifier.width(if (step == 1) 144.dp else 168.dp),
                    )
                }
                val (skipInteraction, skipScale) = rememberPressScale()
                TextButton(
                    onClick = { onFinish(true, startingAccount) },
                    interactionSource = skipInteraction,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .scale(skipScale)
                        .testTag("onboarding_skip_button"),
                ) {
                    HisabText(strings.skip, style = MaterialTheme.typography.labelLarge, color = extra.textSecondary)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Animated Step Progress Pills
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(2) { idx ->
                    val isActive = step == idx
                    val pillWidth by animateDpAsState(
                        targetValue = if (isActive) 34.dp else 10.dp,
                        animationSpec = HisabMotion.pillSpringOrSnap(reduced),
                        label = "step_dot_w",
                    )
                    val pillColor by animateColorAsState(
                        targetValue = if (isActive) extra.primary else extra.border,
                        animationSpec = HisabMotion.smallStateTween(reduced),
                        label = "step_dot_c",
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .clickable { step = idx },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = pillWidth, height = 7.dp)
                                .clip(CircleShape)
                                .background(pillColor),
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    if (reduced) {
                        fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                    } else {
                        val forward = targetState > initialState
                        val slideIn = slideInHorizontally(
                            animationSpec = tween(HisabMotion.NAV_MS, easing = HisabMotion.EnterEasing),
                        ) { fullWidth -> if (forward) fullWidth / 4 else -fullWidth / 4 }
                        val slideOut = slideOutHorizontally(
                            animationSpec = tween(HisabMotion.FAST_MS, easing = HisabMotion.ExitEasing),
                        ) { fullWidth -> if (forward) -fullWidth / 6 else fullWidth / 6 }
                        (slideIn + fadeIn(HisabMotion.enterTween(HisabMotion.NAV_MS, reduced = false))) togetherWith
                            (slideOut + fadeOut(HisabMotion.exitTween(HisabMotion.FAST_MS, reduced = false)))
                    }
                },
                label = "onboarding_step",
            ) { currentStep ->
                if (currentStep == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Glassmorphic Illustrated Hero Showcase
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                                .velocityTilt(maxDegrees = 5.5f)
                                .clip(RoundedCornerShape(26.dp))
                                .border(1.5.dp, extra.glassBorder, RoundedCornerShape(26.dp))
                                .testTag("onboarding_hero_banner"),
                        ) {
                            AsyncImage(
                                model = R.drawable.img_fintech_onboarding_hero_1798221388715,
                                contentDescription = strings.appTitle,
                                placeholder = heroPainter,
                                error = heroPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0x33070D1D),
                                                Color(0x88081228),
                                                Color(0xEB070E20),
                                            ),
                                        ),
                                    ),
                            )
                            // Top pill badge
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Black.copy(alpha = 0.42f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp),
                            ) {
                                HisabText(
                                    text = strings.onboardingWelcomeBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF93C5FD),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            // Bottom brand lockup
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .offset(y = emblemFloatY.dp)
                                        .scale(logoScale.value)
                                        .alpha(logoAlpha.value)
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AsyncImage(
                                        model = R.drawable.ic_hisab_logo_art_1798219797280,
                                        contentDescription = strings.appTitle,
                                        placeholder = logoPainter,
                                        error = logoPainter,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    HisabText(
                                        text = strings.appTitle,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    HisabText(
                                        text = strings.tagline,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFBFDBFE),
                                    )
                                }
                            }
                        }

                        // Bespoke Value-Prop Feature Cards
                        HisabStaggeredReveal(index = 0) {
                            OnboardingFeatureCard(
                                iconRes = R.drawable.ic_tool_accounts,
                                iconTint = extra.primary,
                                iconBg = extra.primarySoft,
                                title = strings.onboardingTitle1,
                                body = strings.onboardingBody1,
                            )
                        }
                        HisabStaggeredReveal(index = 1) {
                            OnboardingFeatureCard(
                                iconRes = R.drawable.ic_tool_bills,
                                iconTint = extra.warning,
                                iconBg = extra.warningSoft,
                                title = strings.onboardingFeatureDuesTitle,
                                body = strings.onboardingFeatureDuesBody,
                            )
                        }
                        HisabStaggeredReveal(index = 2) {
                            OnboardingFeatureCard(
                                iconRes = R.drawable.ic_status_synced,
                                iconTint = extra.income,
                                iconBg = extra.incomeSoft,
                                title = strings.onboardingTitle3,
                                body = strings.onboardingBody3,
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        HisabStaggeredReveal(index = 3) {
                            HisabPrimaryButton(
                                text = strings.next,
                                onClick = { step = 1 },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_next_button"),
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Step 1 Header Card with Journal Accent Art
                        HisabStaggeredReveal(index = 0) {
                            HisabCard(
                                glass = true,
                                elevated = true,
                                contentPadding = 14.dp,
                                modifier = Modifier.velocityTilt(maxDegrees = 3.5f),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        model = R.drawable.img_onboarding_journal_1798219798969,
                                        contentDescription = strings.onboardingSetupTitle,
                                        placeholder = journalPainter,
                                        error = journalPainter,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(60.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, extra.glassBorder, RoundedCornerShape(16.dp)),
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        HisabText(
                                            text = strings.onboardingSetupTitle,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = extra.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        HisabText(
                                            text = strings.onboardingSetupSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = extra.textSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        // Preferences Card: Currency, Theme, Starting Wallet with Real Account Badges
                        HisabStaggeredReveal(index = 1) {
                            HisabCard(contentPadding = 16.dp) {
                                HisabText(
                                    text = strings.chooseCurrency,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extra.textSecondary,
                                )
                                Spacer(Modifier.height(8.dp))
                                HisabScrollablePillStrip(
                                    options = SupportedCurrency.entries.map { cur ->
                                        cur.code to "${cur.symbol} ${cur.code}"
                                    },
                                    selected = prefs.defaultCurrency,
                                    onSelect = onCurrencyChange,
                                )

                                Spacer(Modifier.height(14.dp))
                                HisabText(
                                    text = strings.chooseTheme,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extra.textSecondary,
                                )
                                Spacer(Modifier.height(8.dp))
                                HisabPillGlideGroup(
                                    options = listOf(
                                        ThemeMode.DARK to strings.themeDark,
                                        ThemeMode.LIGHT to strings.themeLight,
                                        ThemeMode.SYSTEM to strings.themeSystem,
                                    ),
                                    selected = prefs.themeMode,
                                    onSelect = onThemeChange,
                                    compact = true,
                                )

                                Spacer(Modifier.height(14.dp))
                                HisabText(
                                    text = strings.chooseStartingAccount,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = extra.textSecondary,
                                )
                                Spacer(Modifier.height(8.dp))
                                val wallets = remember {
                                    listOf(
                                        "CASH" to "Cash",
                                        "BKASH" to "bKash",
                                        "NAGAD" to "Nagad",
                                        "BANK" to "Bank",
                                        "ROCKET" to "Rocket",
                                    )
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    wallets.forEach { (key, label) ->
                                        val isSelected = startingAccount == key
                                        val bgColor by animateColorAsState(
                                            targetValue = if (isSelected) extra.primarySoft else extra.subtleSurface,
                                            animationSpec = HisabMotion.smallStateTween(reduced),
                                            label = "wallet_bg_$key",
                                        )
                                        val borderColor by animateColorAsState(
                                            targetValue = if (isSelected) extra.primary else extra.border,
                                            animationSpec = HisabMotion.smallStateTween(reduced),
                                            label = "wallet_border_$key",
                                        )
                                        Surface(
                                            onClick = { startingAccount = key },
                                            shape = RoundedCornerShape(14.dp),
                                            color = bgColor,
                                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .toggleSquash(isSelected)
                                                .testTag("onboarding_wallet_$key"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                HisabAccountBadge(
                                                    accountType = key,
                                                    size = 26.dp,
                                                    contentDescription = label,
                                                )
                                                Spacer(Modifier.width(7.dp))
                                                HisabText(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (isSelected) extra.primary else extra.textPrimary,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (isSelected) {
                                                    Spacer(Modifier.width(4.dp))
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        tint = extra.primary,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        authError?.let { msg ->
                            HisabText(
                                text = msg,
                                color = extra.expense,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        val signInBtnState = when {
                            isSigningIn -> HisabButtonState.LOADING
                            authError != null -> HisabButtonState.ERROR
                            else -> HisabButtonState.IDLE
                        }
                        HisabStaggeredReveal(index = 2) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HisabProgressButton(
                                    text = strings.continueWithGoogle,
                                    state = signInBtnState,
                                    errorText = strings.failedRetryLabel,
                                    onClick = {
                                        isSigningIn = true
                                        authError = null
                                        HisabAuthManager.launchGoogleSignIn(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onAuthSuccess = { user ->
                                                isSigningIn = false
                                                onGoogleSignedIn(user)
                                                onFinish(false, startingAccount)
                                            },
                                            onAuthError = { err ->
                                                isSigningIn = false
                                                authError = err
                                            },
                                            onAuthCancelled = {
                                                isSigningIn = false
                                            },
                                        )
                                    },
                                    testTag = "google_sign_in_button",
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                HisabSecondaryButton(
                                    text = strings.continueAsGuest,
                                    onClick = { onFinish(true, startingAccount) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("continue_guest_button"),
                                )

                                HisabText(
                                    text = strings.guestModeNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun OnboardingFeatureCard(
    @DrawableRes iconRes: Int,
    iconTint: Color,
    iconBg: Color,
    title: String,
    body: String,
) {
    val extra = LocalHisabExtraColors.current
    HisabCard(
        glass = true,
        contentPadding = 14.dp,
        modifier = Modifier.velocityTilt(maxDegrees = 2.8f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HisabToolBadge(
                iconRes = iconRes,
                iconTint = iconTint,
                iconBg = iconBg,
                size = 44.dp,
                contentDescription = title,
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                HisabText(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = extra.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                HisabText(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = extra.textSecondary,
                )
            }
        }
    }
}
