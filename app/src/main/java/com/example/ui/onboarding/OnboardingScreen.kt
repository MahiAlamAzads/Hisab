package com.example.ui.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.core.AccountFormController
import com.example.core.AccountNameValidationError
import com.example.core.ExperienceProfile
import com.example.core.ExperienceProfileCatalog
import com.example.core.HisabAccountType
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
import com.example.ui.components.ProfileSelectionCard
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
    onProfileSelected: (ExperienceProfile) -> Unit = {},
    initialStep: Int = 0,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val extra = LocalHisabExtraColors.current
    val reduced = LocalReducedMotion.current

    var step by remember { mutableIntStateOf(initialStep.coerceIn(0, 2)) }
    var startingAccountForm by remember {
        mutableStateOf(
            AccountFormController.initialState(
                initialType = HisabAccountType.CASH,
                existingAccounts = emptyList(),
                strings = strings,
                useBanglaDigits = prefs.useBanglaDigits,
            ),
        )
    }
    LaunchedEffect(strings, prefs.useBanglaDigits) {
        startingAccountForm = AccountFormController.syncLanguageIfAutoGenerated(
            state = startingAccountForm,
            existingAccounts = emptyList(),
            strings = strings,
            useBanglaDigits = prefs.useBanglaDigits,
        )
    }
    var selectedProfile by remember { mutableStateOf(prefs.experienceProfile) }
    val scrollState = remember(step) { androidx.compose.foundation.ScrollState(0) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val logoAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val logoScale = remember { Animatable(if (reduced) 1f else 0.78f) }
    val titleAlpha = remember { Animatable(if (reduced) 1f else 0f) }
    val titleOffsetY = remember { Animatable(if (reduced) 0f else 18f) }
    LaunchedEffect(reduced) {
        if (!reduced) {
            launch { logoAlpha.animateTo(1f, HisabMotion.enterTween(HisabMotion.ENTRANCE_MS, reduced = false)) }
            launch { logoScale.animateTo(1f, HisabMotion.BouncySpring) }
            launch {
                kotlinx.coroutines.delay(90L)
                titleAlpha.animateTo(1f, HisabMotion.enterTween(HisabMotion.ENTRANCE_MS, reduced = false))
            }
            launch {
                kotlinx.coroutines.delay(90L)
                titleOffsetY.animateTo(0f, HisabMotion.InteractiveSpring)
            }
        }
    }

    val onboardingInf = if (reduced) null else rememberInfiniteTransition(label = "onboarding_ambient")
    val emblemFloatY = if (onboardingInf == null) {
        0f
    } else {
        val y by onboardingInf.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "emblem_float_y",
        )
        y
    }
    val auraPhase = if (onboardingInf == null) {
        0.5f
    } else {
        val p by onboardingInf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 7600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "aura_phase",
        )
        p
    }
    val kenBurns = if (onboardingInf == null) {
        0f
    } else {
        val k by onboardingInf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "hero_ken_burns",
        )
        k
    }
    val sheenProgress = if (onboardingInf == null) {
        -1f
    } else {
        val s by onboardingInf.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "hero_sheen",
        )
        s
    }
    val livePulse = if (onboardingInf == null) {
        0.5f
    } else {
        val lp by onboardingInf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "live_pulse",
        )
        lp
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

    val orbPrimary = extra.primary.copy(alpha = 0.22f)
    val orbAccent = extra.accent.copy(alpha = 0.16f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        extra.primarySoft.copy(alpha = 0.56f),
                        extra.background,
                        extra.background,
                    ),
                ),
            )
            .drawBehind {
                val topOrb = Offset(
                    x = size.width * (0.18f + 0.18f * auraPhase),
                    y = size.height * (0.12f + 0.06f * auraPhase),
                )
                val lowerOrb = Offset(
                    x = size.width * (0.86f - 0.16f * auraPhase),
                    y = size.height * (0.48f + 0.12f * auraPhase),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbPrimary, Color.Transparent),
                        center = topOrb,
                        radius = size.width * 0.72f,
                    ),
                    radius = size.width * 0.72f,
                    center = topOrb,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orbAccent, Color.Transparent),
                        center = lowerOrb,
                        radius = size.width * 0.62f,
                    ),
                    radius = size.width * 0.62f,
                    center = lowerOrb,
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(scrollState)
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
                    if (step > 0) {
                        HisabIconActionButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = strings.back,
                            onClick = { step = (step - 1).coerceAtLeast(0) },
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
                        modifier = Modifier.width(if (step > 0) 144.dp else 168.dp),
                    )
                }
                val (skipInteraction, skipScale) = rememberPressScale()
                TextButton(
                    onClick = {
                        val skipArg = when {
                            startingAccountForm.selectedType.isPreset -> startingAccountForm.selectedType.key
                            startingAccountForm.name.isNotBlank() -> "CUSTOM:${startingAccountForm.name.trim()}"
                            else -> HisabAccountType.CASH.key
                        }
                        onProfileSelected(selectedProfile)
                        onFinish(true, skipArg)
                    },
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

            // Animated Step Progress Pills (3 steps: Welcome -> Profile -> Setup)
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                repeat(3) { idx ->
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
                        val enterSpec = slideInHorizontally(
                            animationSpec = tween(HisabMotion.NAV_MS + 40, easing = HisabMotion.EnterEasing),
                        ) { fullWidth -> if (forward) fullWidth / 3 else -fullWidth / 3 } +
                            scaleIn(
                                initialScale = 0.94f,
                                animationSpec = tween(HisabMotion.NAV_MS + 40, easing = HisabMotion.EnterEasing),
                            ) +
                            fadeIn(HisabMotion.enterTween(HisabMotion.NAV_MS + 40, reduced = false))
                        val exitSpec = slideOutHorizontally(
                            animationSpec = tween(HisabMotion.SMALL_STATE_MS, easing = HisabMotion.ExitEasing),
                        ) { fullWidth -> if (forward) -fullWidth / 5 else fullWidth / 5 } +
                            scaleOut(
                                targetScale = 0.97f,
                                animationSpec = tween(HisabMotion.SMALL_STATE_MS, easing = HisabMotion.ExitEasing),
                            ) +
                            fadeOut(HisabMotion.exitTween(HisabMotion.FAST_MS, reduced = false))
                        (enterSpec togetherWith exitSpec).using(SizeTransform(clip = false))
                    }
                },
                label = "onboarding_step",
            ) { currentStep ->
                if (currentStep == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Glassmorphic Illustrated Hero Showcase with Ken Burns motion & sweeping sheen
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(228.dp)
                                .velocityTilt(maxDegrees = 5.5f)
                                .clip(RoundedCornerShape(26.dp))
                                .drawWithContent {
                                    drawContent()
                                    if (!reduced && sheenProgress in -0.25f..1.35f) {
                                        val centerX = size.width * sheenProgress
                                        val band = size.width * 0.34f
                                        drawRect(
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    Color.White.copy(alpha = 0.16f),
                                                    Color.Transparent,
                                                ),
                                                start = Offset(centerX - band, 0f),
                                                end = Offset(centerX + band, size.height),
                                            ),
                                        )
                                    }
                                }
                                .border(1.5.dp, extra.glassBorder, RoundedCornerShape(26.dp))
                                .testTag("onboarding_hero_banner"),
                        ) {
                            AsyncImage(
                                model = R.drawable.img_fintech_onboarding_hero_1798221388715,
                                contentDescription = strings.appTitle,
                                placeholder = heroPainter,
                                error = heroPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        val kbScale = 1.0f + 0.08f * kenBurns
                                        scaleX = kbScale
                                        scaleY = kbScale
                                        translationX = (kenBurns - 0.5f) * 18f
                                        translationY = (0.5f - kenBurns) * 10f
                                    },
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
                            // Top pill badge with pulsing live dot
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.Black.copy(alpha = 0.44f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f + 0.14f * livePulse)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(14.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .graphicsLayer {
                                                val s = 0.85f + 0.35f * livePulse
                                                scaleX = s
                                                scaleY = s
                                                alpha = 0.72f + 0.28f * livePulse
                                            }
                                            .clip(CircleShape)
                                            .background(Color(0xFF34D399)),
                                    )
                                    HisabText(
                                        text = strings.onboardingWelcomeBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF93C5FD),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            // Bottom brand lockup with staggered slide-fade reveal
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
                                        .border(
                                            1.5.dp,
                                            Color.White.copy(alpha = 0.32f + 0.22f * livePulse),
                                            RoundedCornerShape(16.dp),
                                        ),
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
                                Column(
                                    modifier = Modifier.graphicsLayer {
                                        alpha = titleAlpha.value
                                        translationY = titleOffsetY.value
                                    },
                                ) {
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        if (!reduced) {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        extra.primary.copy(alpha = 0.14f + 0.14f * livePulse),
                                                        Color.Transparent,
                                                    ),
                                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                    radius = size.width * (0.48f + 0.08f * livePulse),
                                                ),
                                                radius = size.width * 0.56f,
                                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                            )
                                        }
                                    },
                            ) {
                                HisabPrimaryButton(
                                    text = strings.next,
                                    onClick = { step = 1 },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_next_button"),
                                )
                            }
                        }
                    }
                } else if (currentStep == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HisabStaggeredReveal(index = 0) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                HisabText(
                                    text = strings.profileOnboardingTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = extra.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                HisabText(
                                    text = strings.profileOnboardingSubtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = extra.textSecondary,
                                )
                            }
                        }

                        ExperienceProfileCatalog.all.forEachIndexed { idx, cfg ->
                            HisabStaggeredReveal(index = idx + 1) {
                                ProfileSelectionCard(
                                    config = cfg,
                                    strings = strings,
                                    selected = selectedProfile == cfg.profile,
                                    compact = true,
                                    onSelect = {
                                        selectedProfile = cfg.profile
                                        onProfileSelected(cfg.profile)
                                    },
                                    testTag = "onboarding_profile_card_${cfg.profile.key}",
                                )
                            }
                        }

                        HisabStaggeredReveal(index = 4) {
                            val profileAccent = Color(ExperienceProfileCatalog.configFor(selectedProfile).accentHex)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        if (!reduced) {
                                            drawCircle(
                                                brush = Brush.radialGradient(
                                                    colors = listOf(
                                                        profileAccent.copy(alpha = 0.16f + 0.12f * livePulse),
                                                        Color.Transparent,
                                                    ),
                                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                    radius = size.width * (0.48f + 0.08f * livePulse),
                                                ),
                                                radius = size.width * 0.56f,
                                                center = Offset(size.width * 0.5f, size.height * 0.5f),
                                            )
                                        }
                                    },
                            ) {
                                HisabPrimaryButton(
                                    text = strings.profileContinueCta,
                                    onClick = {
                                        onProfileSelected(selectedProfile)
                                        step = 2
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_profile_continue_button"),
                                )
                            }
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
                                    Box(
                                        modifier = Modifier
                                            .size(62.dp)
                                            .graphicsLayer {
                                                val s = 1f + 0.035f * livePulse
                                                scaleX = s
                                                scaleY = s
                                            }
                                            .clip(RoundedCornerShape(17.dp))
                                            .border(
                                                1.5.dp,
                                                extra.primary.copy(alpha = 0.28f + 0.35f * livePulse),
                                                RoundedCornerShape(17.dp),
                                            ),
                                    ) {
                                        AsyncImage(
                                            model = R.drawable.img_onboarding_journal_1798219798969,
                                            contentDescription = strings.onboardingSetupTitle,
                                            placeholder = journalPainter,
                                            error = journalPainter,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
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
                                val wallets = remember(strings) {
                                    (HisabAccountType.onboardingWallets + HisabAccountType.CUSTOM).map { type ->
                                        type to AccountFormController.displayNameFor(type, strings)
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    wallets.forEach { (type, label) ->
                                        val key = type.key
                                        val isSelected = startingAccountForm.selectedType == type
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
                                            onClick = {
                                                startingAccountForm = AccountFormController.onSelectType(
                                                    state = startingAccountForm,
                                                    newType = type,
                                                    existingAccounts = emptyList(),
                                                    strings = strings,
                                                    useBanglaDigits = prefs.useBanglaDigits,
                                                )
                                            },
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
                                                AnimatedVisibility(
                                                    visible = isSelected,
                                                    enter = HisabMotion.popConfirmEnter(reduced),
                                                    exit = fadeOut(HisabMotion.fastTween(reduced)),
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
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

                                if (startingAccountForm.selectedType == HisabAccountType.CUSTOM) {
                                    val customError = AccountFormController.errorMessage(startingAccountForm.nameError, strings)
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = startingAccountForm.name,
                                        onValueChange = {
                                            startingAccountForm = AccountFormController.onNameChanged(startingAccountForm, it)
                                        },
                                        label = { HisabText(strings.accountName, style = MaterialTheme.typography.bodySmall) },
                                        placeholder = {
                                            HisabText(strings.customAccountPlaceholder, style = MaterialTheme.typography.bodySmall)
                                        },
                                        singleLine = true,
                                        isError = customError != null,
                                        trailingIcon = if (startingAccountForm.name.isNotEmpty()) {
                                            {
                                                IconButton(
                                                    onClick = {
                                                        startingAccountForm = AccountFormController.onNameChanged(startingAccountForm, "")
                                                    },
                                                    modifier = Modifier.testTag("onboarding_clear_custom_wallet_button"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Clear,
                                                        contentDescription = strings.clearField,
                                                        tint = extra.textSecondary,
                                                    )
                                                }
                                            }
                                        } else null,
                                        supportingText = customError?.let { msg ->
                                            { HisabText(msg, style = MaterialTheme.typography.labelSmall, color = extra.expense) }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_custom_wallet_input"),
                                    )
                                }

                                // Live morphing preview strip reacting instantly to every preference change
                                Spacer(Modifier.height(14.dp))
                                val selectedCur = remember(prefs.defaultCurrency) {
                                    SupportedCurrency.entries.find { it.code == prefs.defaultCurrency }
                                        ?: SupportedCurrency.BDT
                                }
                                val selectedWalletLabel = remember(
                                    startingAccountForm.selectedType,
                                    startingAccountForm.name,
                                    strings,
                                ) {
                                    if (startingAccountForm.name.isNotBlank()) {
                                        startingAccountForm.name.trim()
                                    } else {
                                        AccountFormController.displayNameFor(startingAccountForm.selectedType, strings)
                                    }
                                }
                                val themeLabel = when (prefs.themeMode) {
                                    ThemeMode.DARK -> strings.themeDark
                                    ThemeMode.LIGHT -> strings.themeLight
                                    ThemeMode.SYSTEM -> strings.themeSystem
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = extra.primarySoft.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, extra.primary.copy(alpha = 0.28f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    AnimatedContent(
                                        targetState = Triple(startingAccountForm.selectedType.key, selectedWalletLabel, "${selectedCur.symbol} ${selectedCur.code}::$themeLabel"),
                                        transitionSpec = {
                                            if (reduced) {
                                                fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                                            } else {
                                                (fadeIn(HisabMotion.enterTween(HisabMotion.SMALL_STATE_MS, reduced = false)) +
                                                    slideInVertically(HisabMotion.enterTween(HisabMotion.SMALL_STATE_MS, reduced = false)) { it / 3 }) togetherWith
                                                    (fadeOut(HisabMotion.exitTween(HisabMotion.FAST_MS, reduced = false)) +
                                                        slideOutVertically(HisabMotion.exitTween(HisabMotion.FAST_MS, reduced = false)) { -it / 3 })
                                            }
                                        },
                                        label = "onboarding_live_preview",
                                    ) { (accKey, walletNameLabel, curAndTheme) ->
                                        val (curCodeDisplay, tLabel) = curAndTheme.split("::", limit = 2)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                HisabAccountBadge(
                                                    accountType = accKey,
                                                    size = 24.dp,
                                                    contentDescription = walletNameLabel,
                                                )
                                                Column {
                                                    HisabText(
                                                        text = "$walletNameLabel · $curCodeDisplay",
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = extra.textPrimary,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    val pCfg = ExperienceProfileCatalog.configFor(selectedProfile)
                                                    HisabText(
                                                        text = pCfg.title(strings),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color(pCfg.accentHex),
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = extra.surface,
                                                border = BorderStroke(1.dp, extra.border),
                                            ) {
                                                HisabText(
                                                    text = tLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = extra.primary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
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
                        fun resolveStartingAccountArgument(): String? {
                            if (startingAccountForm.selectedType.isPreset) {
                                return startingAccountForm.selectedType.key
                            }
                            val customName = startingAccountForm.name.trim()
                            if (customName.isEmpty()) {
                                startingAccountForm = startingAccountForm.copy(
                                    nameError = AccountNameValidationError.EMPTY_CUSTOM,
                                )
                                return null
                            }
                            return "CUSTOM:$customName"
                        }

                        HisabStaggeredReveal(index = 2) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .drawBehind {
                                            if (!reduced && signInBtnState == HisabButtonState.IDLE) {
                                                drawCircle(
                                                    brush = Brush.radialGradient(
                                                        colors = listOf(
                                                            extra.primary.copy(alpha = 0.14f + 0.14f * livePulse),
                                                            Color.Transparent,
                                                        ),
                                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                        radius = size.width * (0.48f + 0.08f * livePulse),
                                                    ),
                                                    radius = size.width * 0.56f,
                                                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                                                )
                                            }
                                        },
                                ) {
                                    HisabProgressButton(
                                        text = strings.continueWithGoogle,
                                        state = signInBtnState,
                                        errorText = strings.failedRetryLabel,
                                        onClick = {
                                            val startArg = resolveStartingAccountArgument() ?: return@HisabProgressButton
                                            isSigningIn = true
                                            authError = null
                                            HisabAuthManager.launchGoogleSignIn(
                                                context = context,
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onAuthSuccess = { user ->
                                                    isSigningIn = false
                                                    onProfileSelected(selectedProfile)
                                                    onGoogleSignedIn(user)
                                                    onFinish(false, startArg)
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
                                }

                                HisabSecondaryButton(
                                    text = strings.continueAsGuest,
                                    onClick = {
                                        val startArg = resolveStartingAccountArgument() ?: return@HisabSecondaryButton
                                        onProfileSelected(selectedProfile)
                                        onFinish(true, startArg)
                                    },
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
