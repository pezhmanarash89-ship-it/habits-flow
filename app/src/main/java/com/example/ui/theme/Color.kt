package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Light Theme - Botanical & Scholarly Studio
val ForestPrimary = Color(0xFF14533C)
val OnForestPrimary = Color(0xFFFFFFFF)
val MintContainer = Color(0xFFCFF4E0)
val OnMintContainer = Color(0xFF063826)

val TerracottaSecondary = Color(0xFFC85532)
val OnTerracottaSecondary = Color(0xFFFFFFFF)
val PeachContainer = Color(0xFFFFDFD3)
val OnPeachContainer = Color(0xFF4A190B)

val CobaltTertiary = Color(0xFF2B5BB8)
val OnCobaltTertiary = Color(0xFFFFFFFF)
val SkyContainer = Color(0xFFDCE6FF)
val OnSkyContainer = Color(0xFF0A245B)

val IvoryBackground = Color(0xFFFAF9F5)
val InkOnBackground = Color(0xFF171D1A)
val PureCardSurface = Color(0xFFFFFFFF)
val SoftStoneSurface = Color(0xFFF1EFE8)
val MutedSlateText = Color(0xFF54605A)
val HairlineOutline = Color(0xFFDFDDD4)

// Dark Theme
val MintPrimaryDark = Color(0xFF56D693)
val OnMintPrimaryDark = Color(0xFF003822)
val ForestContainerDark = Color(0xFF0B462E)
val OnForestContainerDark = Color(0xFFCFF4E0)

val CoralSecondaryDark = Color(0xFFFF8F6D)
val OnCoralSecondaryDark = Color(0xFF571C08)
val TerracottaContainerDark = Color(0xFF6B2813)
val OnTerracottaContainerDark = Color(0xFFFFDFD3)

val CobaltTertiaryDark = Color(0xFF8AB0FF)
val OnCobaltTertiaryDark = Color(0xFF0D2B6B)
val CobaltContainerDark = Color(0xFF1E3E85)
val OnCobaltContainerDark = Color(0xFFDCE6FF)

val DeepForestBackground = Color(0xFF0E1512)
val SoftIvoryOnDark = Color(0xFFEAECE7)
val SlateForestSurface = Color(0xFF17211C)
val SlateForestVariant = Color(0xFF212D27)
val MutedSageTextDark = Color(0xFF9FB0A7)
val HairlineDark = Color(0xFF2D3B34)

// Semantic Accent Colors
val DuolingoEmerald = Color(0xFF199D58)
val StreakAmber = Color(0xFFE08E16)
val AmberContainerLight = Color(0xFFFFF0D4)
val TealAccent = Color(0xFF0E8577)
val TealContainerLight = Color(0xFFD2F3EE)
val PlumAccent = Color(0xFF7445C7)
val PlumContainerLight = Color(0xFFEDE4FF)
val ErrorRed = Color(0xFFBA1A1A)
val ErrorRedDark = Color(0xFFFFB4AB)

data class AccentStyle(
    val primary: Color,
    val container: Color,
    val onContainer: Color,
)

fun resolveAccentStyle(accentKey: String, isDark: Boolean): AccentStyle {
    return when (accentKey) {
        "coral" -> if (isDark) {
            AccentStyle(CoralSecondaryDark, Color(0xFF4B2114), Color(0xFFFFD6C9))
        } else {
            AccentStyle(TerracottaSecondary, PeachContainer, OnPeachContainer)
        }
        "cobalt" -> if (isDark) {
            AccentStyle(CobaltTertiaryDark, Color(0xFF1A2F5E), Color(0xFFD8E4FF))
        } else {
            AccentStyle(CobaltTertiary, SkyContainer, OnSkyContainer)
        }
        "amber" -> if (isDark) {
            AccentStyle(Color(0xFFFFBD4A), Color(0xFF47330B), Color(0xFFFFE5B4))
        } else {
            AccentStyle(StreakAmber, AmberContainerLight, Color(0xFF4D2E00))
        }
        "teal" -> if (isDark) {
            AccentStyle(Color(0xFF4CD6C6), Color(0xFF0D3E38), Color(0xFFC2F5EE))
        } else {
            AccentStyle(TealAccent, TealContainerLight, Color(0xFF043832))
        }
        "plum" -> if (isDark) {
            AccentStyle(Color(0xFFC4A7FF), Color(0xFF33205C), Color(0xFFEADFFF))
        } else {
            AccentStyle(PlumAccent, PlumContainerLight, Color(0xFF2E1263))
        }
        else -> if (isDark) {
            AccentStyle(MintPrimaryDark, ForestContainerDark, OnForestContainerDark)
        } else {
            AccentStyle(DuolingoEmerald, MintContainer, OnMintContainer)
        }
    }
}
