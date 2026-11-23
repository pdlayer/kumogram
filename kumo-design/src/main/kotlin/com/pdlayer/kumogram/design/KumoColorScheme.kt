package com.pdlayer.kumogram.design

/**
 * Platform-independent M3 color roles used by both the View and Compose layers.
 * Values are ARGB packed into a Long so the design module stays free of Android/Compose APIs.
 */
data class KumoColorScheme(
    val primary: Long,
    val onPrimary: Long,
    val primaryContainer: Long,
    val onPrimaryContainer: Long,
    val secondary: Long,
    val onSecondary: Long,
    val secondaryContainer: Long,
    val onSecondaryContainer: Long,
    val tertiary: Long,
    val onTertiary: Long,
    val tertiaryContainer: Long,
    val onTertiaryContainer: Long,
    val error: Long,
    val onError: Long,
    val errorContainer: Long,
    val onErrorContainer: Long,
    val surface: Long,
    val onSurface: Long,
    val surfaceVariant: Long,
    val onSurfaceVariant: Long,
    val surfaceContainerLowest: Long,
    val surfaceContainerLow: Long,
    val surfaceContainer: Long,
    val surfaceContainerHigh: Long,
    val surfaceContainerHighest: Long,
    val outline: Long,
    val outlineVariant: Long
)

object KumoPalettes {

    /** Placeholder brand palette until the Kumo seed color is chosen. */
    val Light = KumoColorScheme(
        primary = 0xFF4F6378,
        onPrimary = 0xFFFFFFFF,
        primaryContainer = 0xFFD2E4F9,
        onPrimaryContainer = 0xFF0B1D2E,
        secondary = 0xFF54626F,
        onSecondary = 0xFFFFFFFF,
        secondaryContainer = 0xFFD7E4F2,
        onSecondaryContainer = 0xFF111D28,
        tertiary = 0xFF6B5D7A,
        onTertiary = 0xFFFFFFFF,
        tertiaryContainer = 0xFFF2DAFF,
        onTertiaryContainer = 0xFF251431,
        error = 0xFFBA1A1A,
        onError = 0xFFFFFFFF,
        errorContainer = 0xFFFFDAD6,
        onErrorContainer = 0xFF410002,
        surface = 0xFFF8F9FC,
        onSurface = 0xFF191C20,
        surfaceVariant = 0xFFDDE3EA,
        onSurfaceVariant = 0xFF41474D,
        surfaceContainerLowest = 0xFFFFFFFF,
        surfaceContainerLow = 0xFFF2F4F8,
        surfaceContainer = 0xFFECEEF3,
        surfaceContainerHigh = 0xFFE6E8ED,
        surfaceContainerHighest = 0xFFE0E2E7,
        outline = 0xFF72787E,
        outlineVariant = 0xFFC1C7CE
    )

    val Dark = KumoColorScheme(
        primary = 0xFFB6C9DE,
        onPrimary = 0xFF213243,
        primaryContainer = 0xFF37495C,
        onPrimaryContainer = 0xFFD2E4F9,
        secondary = 0xFFBBC9D8,
        onSecondary = 0xFF25323E,
        secondaryContainer = 0xFF3B4855,
        onSecondaryContainer = 0xFFD7E4F2,
        tertiary = 0xFFD5C0E4,
        onTertiary = 0xFF3A2947,
        tertiaryContainer = 0xFF52405F,
        onTertiaryContainer = 0xFFF2DAFF,
        error = 0xFFFFB4AB,
        onError = 0xFF690005,
        errorContainer = 0xFF93000A,
        onErrorContainer = 0xFFFFDAD6,
        surface = 0xFF111418,
        onSurface = 0xFFE1E2E6,
        surfaceVariant = 0xFF41474D,
        onSurfaceVariant = 0xFFC1C7CE,
        surfaceContainerLowest = 0xFF0C0F12,
        surfaceContainerLow = 0xFF191C20,
        surfaceContainer = 0xFF1D2024,
        surfaceContainerHigh = 0xFF272A2E,
        surfaceContainerHighest = 0xFF323539,
        outline = 0xFF8B9198,
        outlineVariant = 0xFF41474D
    )
}
