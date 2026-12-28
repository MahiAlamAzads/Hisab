package com.example.ui.onboarding

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.ExperienceProfile
import com.example.i18n.OnboardingStrings
import com.example.ui.components.HisabText
import com.example.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Palette & visual identity driving the cinematic letter-fill mask animation
 * for each Experience Profile.
 */
private data class LetterFillPalette(
    val bgTop: Color,
    val bgBottom: Color,
    val ambientGlow: Color,
    val fillStart: Color,
    val fillMid: Color,
    val fillEnd: Color,
    val motifPrimary: Color,
    val motifSecondary: Color,
    val outlineColor: Color,
    val microcopyColor: Color,
)

private fun paletteFor(profile: ExperienceProfile): LetterFillPalette = when (profile) {
    ExperienceProfile.STUDENT -> LetterFillPalette(
        bgTop = Color(0xFF0A1B36),
        bgBottom = Color(0xFF0E2942),
        ambientGlow = Color(0xFF38BDF8),
        fillStart = Color(0xFF38BDF8),
        fillMid = Color(0xFF34D399),
        fillEnd = Color(0xFFFBBF24),
        motifPrimary = Color(0xFFFFFFFF),
        motifSecondary = Color(0xFFBAE6FD),
        outlineColor = Color(0xFF7DD3FC),
        microcopyColor = Color(0xFFE0F2FE),
    )
    ExperienceProfile.PERSONAL -> LetterFillPalette(
        bgTop = Color(0xFF0A211F),
        bgBottom = Color(0xFF132A2E),
        ambientGlow = Color(0xFF10B981),
        fillStart = Color(0xFF34D399),
        fillMid = Color(0xFF14B8A6),
        fillEnd = Color(0xFFFDE68A),
        motifPrimary = Color(0xFFFFFFFF),
        motifSecondary = Color(0xFFA7F3D0),
        outlineColor = Color(0xFF6EE7B7),
        microcopyColor = Color(0xFFECFDF5),
    )
    ExperienceProfile.PROFESSIONAL -> LetterFillPalette(
        bgTop = Color(0xFF090D16),
        bgBottom = Color(0xFF0D201A),
        ambientGlow = Color(0xFF10B981),
        fillStart = Color(0xFF10B981),
        fillMid = Color(0xFF6366F1),
        fillEnd = Color(0xFFF59E0B),
        motifPrimary = Color(0xFFFFFFFF),
        motifSecondary = Color(0xFFD1FAE5),
        outlineColor = Color(0xFF6EE7B7),
        microcopyColor = Color(0xFFE2E8F0),
    )
}

/**
 * Full-screen cinematic entry screen displaying the bold profile title (`STUDENT`,
 * `PERSONAL`, or `PROFESSIONAL`) revealed letter-by-letter while an animated,
 * theme-specific visual world fills inside the masked letter silhouettes using
 * native offscreen `saveLayer` + `PorterDuff.Mode.SRC_IN` compositing.
 *
 * Zero static images are substituted. Respects [LocalReducedMotion].
 */
@Composable
fun LetterFillCinematicScreen(
    profile: ExperienceProfile,
    strings: OnboardingStrings,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier,
    autoAdvance: Boolean = true,
) {
    val reduced = LocalReducedMotion.current
    val palette = remember(profile) { paletteFor(profile) }
    val word = strings.cinematicWord(profile)
    val microcopy = strings.cinematicMicrocopy(profile)

    val revealProgress = remember(profile, reduced) { Animatable(if (reduced) 1f else 0f) }
    val microAlpha = remember(profile, reduced) { Animatable(if (reduced) 1f else 0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "cinematic_world_phase")
    val ambientPhase by if (reduced) {
        remember { mutableStateOf(0.35f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ambient_world_phase",
        )
    }

    var completed by remember(profile) { mutableStateOf(false) }
    val finishOnce: () -> Unit = {
        if (!completed) {
            completed = true
            onComplete()
        }
    }

    LaunchedEffect(profile, reduced, autoAdvance) {
        if (reduced) {
            revealProgress.snapTo(1f)
            microAlpha.snapTo(1f)
            if (autoAdvance) {
                delay(900L)
                finishOnce()
            }
            return@LaunchedEffect
        }
        revealProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
        )
        microAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        )
        if (autoAdvance) {
            delay(750L)
            finishOnce()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(palette.bgTop, palette.bgBottom, palette.bgTop),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = finishOnce,
            )
            .testTag("cinematic_entry_screen"),
        contentAlignment = Alignment.Center,
    ) {
        // Subtle ambient atmospheric backdrop glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.ambientGlow.copy(alpha = 0.22f + 0.08f * sin(ambientPhase * 2f * PI).toFloat()),
                        Color.Transparent,
                    ),
                    center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.46f),
                    radius = size.minDimension * 0.72f,
                ),
                radius = size.minDimension * 0.72f,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.46f),
            )
            // Delicate architectural background lines for Pro/Personal or subtle dots for Student
            drawBackdropTexture(profile, palette, ambientPhase)
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Core letter-by-letter masked animation
            MaskedLetterFillCanvas(
                word = word,
                profile = profile,
                palette = palette,
                revealProgress = revealProgress.value,
                worldPhase = ambientPhase,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .testTag("cinematic_word_${profile.key}"),
            )

            Spacer(Modifier.height(18.dp))

            // Mode pill progress rule
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.32f)
                    .height(3.dp)
                    .alpha(microAlpha.value)
                    .background(
                        Brush.horizontalGradient(listOf(palette.fillStart, palette.fillMid, palette.fillEnd)),
                        shape = RoundedCornerShape(999.dp),
                    ),
            )

            Spacer(Modifier.height(20.dp))

            HisabText(
                text = microcopy,
                style = MaterialTheme.typography.titleLarge,
                color = palette.microcopyColor,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .alpha(microAlpha.value)
                    .padding(horizontal = 12.dp)
                    .testTag("cinematic_microcopy"),
            )

            Spacer(Modifier.height(42.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.08f * microAlpha.value),
                modifier = Modifier.alpha(microAlpha.value * 0.85f),
            ) {
                HisabText(
                    text = strings.cinematicTapToContinue,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.microcopyColor.copy(alpha = 0.78f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
    }
}

/**
 * Reusable ~2-second full-screen switching overlay shown when the user switches
 * between Student, Personal, and Professional modes from Settings.
 * Displays `SWITCHING` (EN) or `পরিবর্তন হচ্ছে` (BN) with letter-by-letter masked fill
 * styled in the destination profile palette.
 *
 * Debounced via [triggerNonce]; cleanly skips under [LocalReducedMotion].
 */
@Composable
fun ProfileSwitchingOverlay(
    destinationProfile: ExperienceProfile,
    triggerNonce: Int,
    strings: OnboardingStrings,
    modifier: Modifier = Modifier,
    onComplete: () -> Unit = {},
) {
    val reduced = LocalReducedMotion.current
    var activeNonce by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(false) }
    val overlayAlpha = remember { Animatable(0f) }
    val revealProgress = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "switching_world_phase")
    val ambientPhase by if (reduced) {
        remember { mutableStateOf(0.25f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "switching_ambient_phase",
        )
    }

    LaunchedEffect(triggerNonce, reduced) {
        if (triggerNonce <= 0 || triggerNonce == activeNonce) return@LaunchedEffect
        activeNonce = triggerNonce
        if (reduced) {
            visible = false
            onComplete()
            return@LaunchedEffect
        }
        visible = true
        overlayAlpha.snapTo(0f)
        revealProgress.snapTo(0f)
        overlayAlpha.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing))
        revealProgress.animateTo(1f, animationSpec = tween(1280, easing = FastOutSlowInEasing))
        delay(220L)
        overlayAlpha.animateTo(0f, animationSpec = tween(280, easing = FastOutSlowInEasing))
        visible = false
        onComplete()
    }

    if (!visible) return

    val palette = remember(destinationProfile) { paletteFor(destinationProfile) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.bgTop.copy(alpha = 0.96f),
                        palette.bgBottom.copy(alpha = 0.98f),
                    ),
                ),
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { /* absorb rapid stray clicks during switch */ },
            )
            .testTag("profile_switching_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MaskedLetterFillCanvas(
                word = strings.switchingWord,
                profile = destinationProfile,
                palette = palette,
                revealProgress = revealProgress.value,
                worldPhase = ambientPhase,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .testTag("profile_switching_word"),
            )

            Spacer(Modifier.height(14.dp))

            // Smooth destination progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.42f)
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(revealProgress.value.coerceIn(0.06f, 1f))
                        .height(4.dp)
                        .background(
                            Brush.horizontalGradient(listOf(palette.fillStart, palette.fillMid, palette.fillEnd)),
                            RoundedCornerShape(999.dp),
                        ),
                )
            }

            Spacer(Modifier.height(16.dp))

            HisabText(
                text = strings.switchingSubtitle(destinationProfile),
                style = MaterialTheme.typography.titleMedium,
                color = palette.microcopyColor,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Core Canvas engine using native `saveLayer` + `PorterDuff.Mode.SRC_IN` so each
 * letter of [word] reveals sequentially and clips an animated, theme-specific visual
 * world directly inside the letter geometry.
 */
@Composable
private fun MaskedLetterFillCanvas(
    word: String,
    profile: ExperienceProfile,
    palette: LetterFillPalette,
    revealProgress: Float,
    worldPhase: Float,
    modifier: Modifier = Modifier,
) {
    val srcInMode = remember { PorterDuffXfermode(PorterDuff.Mode.SRC_IN) }
    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
    }
    val strokePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            style = Paint.Style.STROKE
            letterSpacing = 0.08f
        }
    }
    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val motifPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }

    Canvas(
        modifier = modifier.semantics { contentDescription = word },
    ) {
        val w = size.width
        val h = size.height
        if (w <= 4f || h <= 4f || word.isEmpty()) return@Canvas

        // Auto-fit bold typography so long words (PROFESSIONAL / পরিবর্তন হচ্ছে) never clip
        val hasNonAscii = word.any { it.code > 127 }
        textPaint.letterSpacing = if (hasNonAscii) 0.02f else 0.09f
        strokePaint.letterSpacing = textPaint.letterSpacing
        var fittedSize = min(h * 0.72f, w * 0.24f).coerceAtLeast(24f)
        textPaint.textSize = fittedSize
        val maxAllowedWidth = w * 0.94f
        val measured = textPaint.measureText(word)
        if (measured > maxAllowedWidth && measured > 0f) {
            fittedSize *= (maxAllowedWidth / measured)
        }
        textPaint.textSize = fittedSize
        strokePaint.textSize = fittedSize
        strokePaint.strokeWidth = (fittedSize * 0.026f).coerceIn(1.5f, 4.2f)

        val fm = textPaint.fontMetrics
        val baseline = h * 0.5f - (fm.ascent + fm.descent) * 0.5f

        drawIntoCanvas { composeCanvas ->
            val nc = composeCanvas.nativeCanvas
            val totalWidth = textPaint.measureText(word)
            val startX = (w - totalWidth) * 0.5f

            // Split word cleanly into grapheme-safe chunks: for Bengali, render whole-word progressive reveal
            // so conjunct ligatures (যুক্তাক্ষর) shape accurately without breaking mid-cluster.
            if (hasNonAscii) {
                val clipRight = startX + (totalWidth * revealProgress.coerceIn(0f, 1f))
                // Outline pass
                strokePaint.color = palette.outlineColor.copy(alpha = 0.28f).toArgb()
                nc.drawText(word, w * 0.5f, baseline, strokePaint)

                // Offscreen layer for SRC_IN fill mask
                val layerCount = nc.saveLayer(0f, 0f, w, h, null)
                nc.clipRect(0f, 0f, clipRight, h)
                textPaint.color = android.graphics.Color.WHITE
                textPaint.xfermode = null
                nc.drawText(word, w * 0.5f, baseline, textPaint)

                // Switch to SRC_IN and paint animated world inside the text
                fillPaint.xfermode = srcInMode
                drawThemedWorldIntoMask(
                    canvas = nc,
                    w = w,
                    h = h,
                    baseline = baseline,
                    fittedSize = fittedSize,
                    profile = profile,
                    palette = palette,
                    worldPhase = worldPhase,
                    fillPaint = fillPaint,
                    motifPaint = motifPaint,
                    srcInMode = srcInMode,
                )
                fillPaint.xfermode = null
                nc.restoreToCount(layerCount)
            } else {
                val charCount = word.length
                val letterWidths = FloatArray(charCount) { i ->
                    textPaint.measureText(word[i].toString())
                }
                val summed = letterWidths.sum().coerceAtLeast(1f)
                val spacingAdjust = (totalWidth - summed) / (charCount.coerceAtLeast(1))
                var cursorX = startX

                // 1) Faint guide stroke pass for unrevealed letters
                for (i in 0 until charCount) {
                    val ch = word[i].toString()
                    val cw = letterWidths[i]
                    val centerX = cursorX + cw * 0.5f
                    val startFrac = (i.toFloat() / charCount.toFloat()) * 0.62f
                    val localReveal = ((revealProgress - startFrac) / 0.38f).coerceIn(0f, 1f)
                    strokePaint.color = palette.outlineColor.copy(alpha = 0.16f + 0.34f * localReveal).toArgb()
                    val rise = (1f - localReveal) * (fittedSize * 0.22f)
                    nc.drawText(ch, centerX, baseline + rise, strokePaint)
                    cursorX += cw + spacingAdjust
                }

                // 2) Offscreen masked fill pass drawing animated theme world INSIDE revealed letters
                val layerCount = nc.saveLayer(0f, 0f, w, h, null)
                cursorX = startX
                textPaint.xfermode = null
                for (i in 0 until charCount) {
                    val ch = word[i].toString()
                    val cw = letterWidths[i]
                    val centerX = cursorX + cw * 0.5f
                    val startFrac = (i.toFloat() / charCount.toFloat()) * 0.62f
                    val localReveal = ((revealProgress - startFrac) / 0.38f).coerceIn(0f, 1f)
                    if (localReveal > 0.01f) {
                        val rise = (1f - localReveal) * (fittedSize * 0.22f)
                        textPaint.color = android.graphics.Color.argb(
                            (localReveal * 255f).toInt().coerceIn(0, 255),
                            255,
                            255,
                            255,
                        )
                        nc.drawText(ch, centerX, baseline + rise, textPaint)
                    }
                    cursorX += cw + spacingAdjust
                }

                // Paint live animated themed world clipped strictly inside the letter shapes
                drawThemedWorldIntoMask(
                    canvas = nc,
                    w = w,
                    h = h,
                    baseline = baseline,
                    fittedSize = fittedSize,
                    profile = profile,
                    palette = palette,
                    worldPhase = worldPhase,
                    fillPaint = fillPaint,
                    motifPaint = motifPaint,
                    srcInMode = srcInMode,
                )
                fillPaint.xfermode = null
                motifPaint.xfermode = null
                nc.restoreToCount(layerCount)
            }
        }
    }
}

/**
 * Renders the animated profile-specific visual world inside the active `saveLayer` mask
 * using `PorterDuff.Mode.SRC_IN` so every stroke, bar, book, wave, and symbol shines
 * exclusively inside the letter silhouettes.
 */
private fun drawThemedWorldIntoMask(
    canvas: android.graphics.Canvas,
    w: Float,
    h: Float,
    baseline: Float,
    fittedSize: Float,
    profile: ExperienceProfile,
    palette: LetterFillPalette,
    worldPhase: Float,
    fillPaint: Paint,
    motifPaint: Paint,
    srcInMode: PorterDuffXfermode,
) {
    // Sliding rich gradient sweep inside letters
    val driftX = (worldPhase - 0.5f) * w * 0.65f
    fillPaint.shader = LinearGradient(
        driftX,
        0f,
        w + driftX,
        h,
        intArrayOf(
            palette.fillStart.toArgb(),
            palette.fillMid.toArgb(),
            palette.fillEnd.toArgb(),
            palette.fillStart.toArgb(),
        ),
        floatArrayOf(0f, 0.36f, 0.72f, 1f),
        Shader.TileMode.CLAMP,
    )
    fillPaint.xfermode = srcInMode
    canvas.drawRect(0f, 0f, w, h, fillPaint)
    fillPaint.shader = null

    // Inner animated motifs rendered using SRC_ATOP so they stay strictly clipped inside the letter shapes
    motifPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
    when (profile) {
        ExperienceProfile.STUDENT -> drawStudentInnerWorld(canvas, w, h, baseline, fittedSize, palette, worldPhase, motifPaint)
        ExperienceProfile.PERSONAL -> drawPersonalInnerWorld(canvas, w, h, baseline, fittedSize, palette, worldPhase, motifPaint)
        ExperienceProfile.PROFESSIONAL -> drawProfessionalInnerWorld(canvas, w, h, baseline, fittedSize, palette, worldPhase, motifPaint)
    }
    motifPaint.xfermode = null
}

/**
 * STUDENT world: ruled notebook lines, drifting math symbols (∑, π, ÷, √, +, =),
 * open book motif, pencil diagonal strokes, tiny graduation cap silhouette.
 */
private fun drawStudentInnerWorld(
    canvas: android.graphics.Canvas,
    w: Float,
    h: Float,
    baseline: Float,
    fittedSize: Float,
    palette: LetterFillPalette,
    phase: Float,
    paint: Paint,
) {
    // Subtle notebook horizontal ruled lines
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2f
    paint.color = palette.motifPrimary.copy(alpha = 0.24f).toArgb()
    val step = (h / 8f).coerceAtLeast(10f)
    val lineShift = (phase * step)
    var y = -step + lineShift
    while (y < h + step) {
        canvas.drawLine(0f, y, w, y, paint)
        y += step
    }

    // Floating academic/math symbols inside the letters
    paint.style = Paint.Style.FILL
    paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    paint.textSize = (fittedSize * 0.28f).coerceIn(14f, 30f)
    val symbols = listOf("∑", "π", "÷", "+", "√", "=", "★", "✎")
    symbols.forEachIndexed { idx, sym ->
        val baseFrac = (idx + 0.5f) / symbols.size
        val sx = w * baseFrac + sin((phase * 2f * PI) + idx * 1.1).toFloat() * 14f
        val sy = h * (0.28f + 0.44f * ((idx * 0.37f + phase) % 1f))
        paint.color = palette.motifPrimary.copy(alpha = 0.45f).toArgb()
        canvas.drawText(sym, sx, sy, paint)
    }

    // Moving open-book ribbon arcs + diagonal pencil highlight
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 3f
    paint.color = palette.motifSecondary.copy(alpha = 0.52f).toArgb()
    val bookPath = Path().apply {
        val bx = w * ((phase * 0.8f + 0.1f) % 0.9f)
        val by = baseline - fittedSize * 0.2f
        moveTo(bx - 18f, by)
        quadTo(bx - 9f, by - 12f, bx, by)
        quadTo(bx + 9f, by - 12f, bx + 18f, by)
    }
    canvas.drawPath(bookPath, paint)
}

/**
 * PERSONAL world: warm flowing balance waves, minimalist home arch,
 * calendar grid dots, and savings-jar coin bubbles drifting upward.
 */
private fun drawPersonalInnerWorld(
    canvas: android.graphics.Canvas,
    w: Float,
    h: Float,
    baseline: Float,
    fittedSize: Float,
    palette: LetterFillPalette,
    phase: Float,
    paint: Paint,
) {
    // Rising savings-wave ribbon inside letters
    paint.style = Paint.Style.FILL
    paint.color = palette.motifPrimary.copy(alpha = 0.20f).toArgb()
    val wavePath = Path().apply {
        val waveY = h * (0.56f + 0.08f * sin(phase * 2f * PI).toFloat())
        moveTo(0f, h)
        lineTo(0f, waveY)
        val segs = 6
        val segW = w / segs
        for (i in 0 until segs) {
            val x1 = i * segW + segW * 0.5f
            val y1 = waveY + sin((phase * 2f * PI) + i * 1.1).toFloat() * 14f
            val x2 = (i + 1) * segW
            val y2 = waveY + cos((phase * 2f * PI) + i * 0.9).toFloat() * 10f
            quadTo(x1, y1, x2, y2)
        }
        lineTo(w, h)
        close()
    }
    canvas.drawPath(wavePath, paint)

    // Minimalist calendar grid dots & rising savings bubbles
    for (i in 0 until 12) {
        val cx = w * ((i + 0.5f) / 12f)
        val riseProgress = (phase + i * 0.13f) % 1f
        val cy = h * (1f - riseProgress)
        val r = 4f + (i % 3) * 3f
        paint.color = palette.motifPrimary.copy(alpha = (0.35f * (1f - riseProgress)).coerceAtLeast(0.08f)).toArgb()
        canvas.drawCircle(cx, cy, r, paint)
    }

    // Subtle home/balance arcs
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 2.6f
    paint.color = palette.motifSecondary.copy(alpha = 0.45f).toArgb()
    val archCenterX = w * (0.2f + 0.6f * phase)
    val archRect = RectF(archCenterX - 36f, baseline - fittedSize * 0.55f, archCenterX + 36f, baseline + fittedSize * 0.25f)
    canvas.drawArc(archRect, 180f, 180f, false, paint)
}

/**
 * PROFESSIONAL world: precision analytical grid, animated rising financial bars,
 * glowing cash-flow bezier line, and subtle portfolio data nodes.
 */
private fun drawProfessionalInnerWorld(
    canvas: android.graphics.Canvas,
    w: Float,
    h: Float,
    baseline: Float,
    fittedSize: Float,
    palette: LetterFillPalette,
    phase: Float,
    paint: Paint,
) {
    // Precision coordinate grid lines
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 1.6f
    paint.color = palette.motifPrimary.copy(alpha = 0.18f).toArgb()
    val gridCols = 14
    for (c in 0..gridCols) {
        val x = w * (c.toFloat() / gridCols)
        canvas.drawLine(x, 0f, x, h, paint)
    }

    // Animated rising financial chart bars inside letters
    paint.style = Paint.Style.FILL
    val barCount = 16
    val barGap = w / barCount
    for (i in 0 until barCount) {
        val barH = h * (0.24f + 0.48f * (0.5f + 0.5f * sin(phase * 2f * PI + i * 0.72).toFloat()))
        val left = i * barGap + barGap * 0.2f
        val right = left + barGap * 0.6f
        paint.color = palette.motifPrimary.copy(alpha = 0.22f).toArgb()
        canvas.drawRect(left, h - barH, right, h, paint)
    }

    // Glowing smooth cash-flow bezier trendline cutting across the word
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = (fittedSize * 0.045f).coerceIn(2.5f, 5.5f)
    paint.color = palette.motifPrimary.copy(alpha = 0.72f).toArgb()
    val curvePath = Path().apply {
        val pts = 9
        for (i in 0..pts) {
            val fx = i.toFloat() / pts
            val px = w * fx
            val py = baseline - fittedSize * 0.18f - sin(phase * 2f * PI + fx * 4.2).toFloat() * (fittedSize * 0.24f)
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
    }
    canvas.drawPath(curvePath, paint)
}

/**
 * Subtle ambient geometric texture drawn behind the masked title on the full-screen canvas.
 */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBackdropTexture(
    profile: ExperienceProfile,
    palette: LetterFillPalette,
    phase: Float,
) {
    when (profile) {
        ExperienceProfile.STUDENT -> {
            // Soft floating study dots & angled sparkles
            for (i in 0 until 14) {
                val x = size.width * ((i * 0.19f + 0.07f) % 1f)
                val y = size.height * (((i * 0.29f + phase * 0.15f) % 0.85f) + 0.08f)
                drawCircle(
                    color = palette.outlineColor.copy(alpha = 0.14f),
                    radius = (3.dp.toPx() + (i % 3) * 2.dp.toPx()),
                    center = androidx.compose.ui.geometry.Offset(x, y),
                )
            }
        }
        ExperienceProfile.PERSONAL -> {
            // Warm concentric serenity rings
            val center = androidx.compose.ui.geometry.Offset(size.width * 0.5f, size.height * 0.48f)
            for (rIdx in 1..3) {
                drawCircle(
                    color = palette.outlineColor.copy(alpha = 0.06f / rIdx),
                    radius = size.minDimension * (0.28f * rIdx + 0.04f * sin(phase * 2f * PI).toFloat()),
                    center = center,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()),
                )
            }
        }
        ExperienceProfile.PROFESSIONAL -> {
            // Precision executive faint hairline grid
            val step = 56.dp.toPx()
            var gx = 0f
            while (gx < size.width) {
                drawLine(
                    color = palette.outlineColor.copy(alpha = 0.04f),
                    start = androidx.compose.ui.geometry.Offset(gx, 0f),
                    end = androidx.compose.ui.geometry.Offset(gx, size.height),
                    strokeWidth = 1f,
                )
                gx += step
            }
            var gy = 0f
            while (gy < size.height) {
                drawLine(
                    color = palette.outlineColor.copy(alpha = 0.04f),
                    start = androidx.compose.ui.geometry.Offset(0f, gy),
                    end = androidx.compose.ui.geometry.Offset(size.width, gy),
                    strokeWidth = 1f,
                )
                gy += step
            }
        }
    }
}
