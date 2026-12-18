package com.teamhub.presentation.theme

import androidx.compose.ui.graphics.Color

/**
 * Team Hub Brand Palette & Semantic Color Definitions.
 *
 * Brand Core:
 * - Deep Navy / Dark Slate: #0B132B, #0F172A, #1C2541
 * - Electric Blue: #3A86FF, #2563EB, #4361EE
 * - Off-White / Light Slate: #F8FAFC, #F1F5F9, #FFFFFF
 */
object TeamHubColors {
    // Brand Primaries
    val ElectricBlue = Color(0xFF3A86FF)
    val ElectricBlueDark = Color(0xFF2563EB)
    val ElectricBlueLight = Color(0xFF60A5FA)
    val ElectricBlueContainer = Color(0xFF1E3A8A)
    val LightElectricBlueContainer = Color(0xFFDBEAFE)

    // Deep Navy & Slates (Dark Foundation)
    val DeepNavy = Color(0xFF0B132B)
    val MidnightNavy = Color(0xFF0F172A)
    val SlateNavy = Color(0xFF1E293B)
    val SurfaceNavy = Color(0xFF1C2541)
    val BorderNavy = Color(0xFF334155)

    // Off-Whites & Light Slates (Light Foundation)
    val OffWhite = Color(0xFFF8FAFC)
    val PureWhite = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFF1F5F9)
    val LightBorder = Color(0xFFE2E8F0)
    val LightTextSecondary = Color(0xFF64748B)

    // Text & Content
    val TextPrimaryDark = Color(0xFFF8FAFC)
    val TextSecondaryDark = Color(0xFF94A3B8)
    val TextMutedDark = Color(0xFF64748B)

    val TextPrimaryLight = Color(0xFF0F172A)
    val TextSecondaryLight = Color(0xFF475569)
    val TextMutedLight = Color(0xFF94A3B8)

    // Semantic Accents
    val Success = Color(0xFF10B981)
    val SuccessContainer = Color(0xFF064E3B)
    val Warning = Color(0xFFF59E0B)
    val WarningContainer = Color(0xFF78350F)
    val Error = Color(0xFFEF4444)
    val ErrorContainer = Color(0xFF7F1D1D)
    val LightErrorContainer = Color(0xFFFEE2E2)
    val Info = Color(0xFF38BDF8)
}