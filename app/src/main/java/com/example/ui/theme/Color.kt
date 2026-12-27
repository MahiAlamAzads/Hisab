package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// DARK THEME TOKENS — OLED Glassmorphism + Swiss Minimalism
// =========================================================================
val DarkBackground = Color(0xFF0F172A)          // Deep OLED Slate-Navy
val DarkSurface = Color(0xFF192134)             // Primary Card Surface
val DarkElevated = Color(0xFF1E293B)            // Elevated Sheet / Modal Surface
val DarkSubtleSurface = Color(0xFF101A34)       // Muted Recessed Container
val DarkGlassSurface = Color(0xD9192134)        // Selective Frosted Glass Panel (85%)
val DarkGlassElevated = Color(0xE61E293B)       // Selective Frosted Glass Overlay (90%)

val DarkTextPrimary = Color(0xFFFFFFFF)         // Pure Crisp Foreground
val DarkTextSecondary = Color(0xFF94A3B8)       // Muted Slate Foreground (>= 4.5:1)

val DarkPrimary = Color(0xFF1E40AF)             // Primary Brand Cobalt (CTA fills w/ White text)
val DarkSecondary = Color(0xFF3B82F6)           // Electric Sapphire Accent
val DarkInteractive = Color(0xFF60A5FA)         // AA-accessible Interactive Link/Icon Tint on Dark
val DarkPrimarySoft = Color(0x333B82F6)         // Translucent Electric Pill Fill
val DarkAccent = Color(0xFF059669)              // Emerald Success Accent

val DarkIncome = Color(0xFF10B981)              // Semantic Income
val DarkIncomeSoft = Color(0x2610B981)
val DarkExpense = Color(0xFFEF4444)             // Semantic Expense
val DarkExpenseSoft = Color(0x26EF4444)
val DarkTransfer = Color(0xFF3B82F6)            // Semantic Transfer
val DarkTransferSoft = Color(0x263B82F6)
val DarkWarning = Color(0xFFF59E0B)             // Semantic Warning
val DarkWarningSoft = Color(0x26F59E0B)
val DarkInfo = Color(0xFF60A5FA)                // Semantic Info
val DarkInfoSoft = Color(0x2660A5FA)
val DarkDestructive = Color(0xFFDC2626)         // Semantic Destructive Fill

val DarkBorder = Color(0x14FFFFFF)              // rgba(255,255,255,0.08) Hairline Border
val DarkGlassBorder = Color(0x2EFFFFFF)         // rgba(255,255,255,0.18) Glass Rim Highlight
val DarkHeroStart = Color(0xFF1E3A8A)           // Glass Hero Cobalt Gradient Start
val DarkHeroMid = Color(0xFF172554)             // Glass Hero Deep Sapphire Mid
val DarkHeroEnd = Color(0xFF131D36)             // Glass Hero OLED Slate End

// =========================================================================
// LIGHT THEME TOKENS — Swiss Minimalism + Editorial Precision
// =========================================================================
val LightBackground = Color(0xFFF8FAFC)         // Crisp Porcelain Canvas
val LightSurface = Color(0xFFFFFFFF)            // Pure White Card Surface
val LightElevated = Color(0xFFFFFFFF)           // Elevated White Sheet
val LightSubtleSurface = Color(0xFFF1F5F9)      // Muted Cool Slate Track
val LightGlassSurface = Color(0xECFFFFFF)       // Selective Frosted Light Glass (92%)
val LightGlassElevated = Color(0xF5F8FAFC)      // Selective Light Overlay Glass

val LightTextPrimary = Color(0xFF0F172A)        // Ink Slate-Black Foreground
val LightTextSecondary = Color(0xFF475569)      // High-Contrast Secondary Slate (>= 7:1)

val LightPrimary = Color(0xFF1E40AF)            // Primary Brand Cobalt
val LightSecondary = Color(0xFF3B82F6)          // Secondary Electric Sapphire
val LightInteractive = Color(0xFF1E40AF)        // Crisp AA/AAA Link & Icon Tint on Light
val LightPrimarySoft = Color(0xFFE0E7FF)        // Soft Cobalt Wash
val LightAccent = Color(0xFF059669)             // Emerald Success Accent

val LightIncome = Color(0xFF047857)             // High-Contrast Semantic Income
val LightIncomeSoft = Color(0xFFD1FAE5)
val LightExpense = Color(0xFFDC2626)            // High-Contrast Semantic Expense
val LightExpenseSoft = Color(0xFFFEE2E2)
val LightTransfer = Color(0xFF1D4ED8)           // Semantic Transfer
val LightTransferSoft = Color(0xFFDBEAFE)
val LightWarning = Color(0xFFD97706)            // Semantic Warning
val LightWarningSoft = Color(0xFFFEF3C7)
val LightInfo = Color(0xFF2563EB)               // Semantic Info
val LightInfoSoft = Color(0xFFDBEAFE)
val LightDestructive = Color(0xFFDC2626)        // Semantic Destructive Fill

val LightBorder = Color(0xFFE2E8F0)             // Crisp Editorial Hairline Border
val LightGlassBorder = Color(0xFFD6E0F5)        // Cool Glass Rim Highlight
val LightHeroStart = Color(0xFF1E40AF)          // Signature Cobalt Hero Start
val LightHeroMid = Color(0xFF1E3A8A)            // Deep Sapphire Mid
val LightHeroEnd = Color(0xFF0F172A)            // Anchored Slate Navy End

// =========================================================================
// ACCENT PRESETS (Compatible with PreferencesRepository)
// =========================================================================
val IndigoAccentLight = Color(0xFF1E40AF)
val IndigoAccentDark = Color(0xFF60A5FA)
val IndigoBrandDark = Color(0xFF1E40AF)

val TealAccentLight = Color(0xFF0E7490)
val TealAccentDark = Color(0xFF22D3EE)
val TealBrandDark = Color(0xFF0E7490)

val EmeraldAccentLight = Color(0xFF047857)
val EmeraldAccentDark = Color(0xFF10B981)
val EmeraldBrandDark = Color(0xFF059669)
