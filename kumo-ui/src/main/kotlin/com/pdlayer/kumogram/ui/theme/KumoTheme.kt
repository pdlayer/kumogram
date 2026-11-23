package com.pdlayer.kumogram.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.pdlayer.kumogram.design.KumoColorScheme
import com.pdlayer.kumogram.design.KumoPalettes

enum class KumoThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    BLACK
}

@Composable
fun KumoTheme(
    mode: KumoThemeMode = KumoThemeMode.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    val dark = when (mode) {
        KumoThemeMode.SYSTEM -> systemDark
        KumoThemeMode.LIGHT -> false
        KumoThemeMode.DARK, KumoThemeMode.BLACK -> true
    }

    val base = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> KumoPalettes.Dark.toColorScheme(dark = true)
        else -> KumoPalettes.Light.toColorScheme(dark = false)
    }

    val scheme = if (mode == KumoThemeMode.BLACK) base.asBlack() else base

    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        shapes = KumoShapes,
        content = content
    )
}

private fun KumoColorScheme.toColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary.toComposeColor(),
        onPrimary = onPrimary.toComposeColor(),
        primaryContainer = primaryContainer.toComposeColor(),
        onPrimaryContainer = onPrimaryContainer.toComposeColor(),
        secondary = secondary.toComposeColor(),
        onSecondary = onSecondary.toComposeColor(),
        secondaryContainer = secondaryContainer.toComposeColor(),
        onSecondaryContainer = onSecondaryContainer.toComposeColor(),
        tertiary = tertiary.toComposeColor(),
        onTertiary = onTertiary.toComposeColor(),
        tertiaryContainer = tertiaryContainer.toComposeColor(),
        onTertiaryContainer = onTertiaryContainer.toComposeColor(),
        error = error.toComposeColor(),
        onError = onError.toComposeColor(),
        errorContainer = errorContainer.toComposeColor(),
        onErrorContainer = onErrorContainer.toComposeColor(),
        background = surface.toComposeColor(),
        onBackground = onSurface.toComposeColor(),
        surface = surface.toComposeColor(),
        onSurface = onSurface.toComposeColor(),
        surfaceVariant = surfaceVariant.toComposeColor(),
        onSurfaceVariant = onSurfaceVariant.toComposeColor(),
        surfaceContainerLowest = surfaceContainerLowest.toComposeColor(),
        surfaceContainerLow = surfaceContainerLow.toComposeColor(),
        surfaceContainer = surfaceContainer.toComposeColor(),
        surfaceContainerHigh = surfaceContainerHigh.toComposeColor(),
        surfaceContainerHighest = surfaceContainerHighest.toComposeColor(),
        outline = outline.toComposeColor(),
        outlineVariant = outlineVariant.toComposeColor()
    )
}

private fun ColorScheme.asBlack(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A.toInt()),
    surfaceContainer = Color(0xFF101010.toInt()),
    surfaceContainerHigh = Color(0xFF161616.toInt()),
    surfaceContainerHighest = Color(0xFF1C1C1C.toInt()),
    surfaceBright = Color(0xFF2A2A2A.toInt())
)

private fun Long.toComposeColor() = Color(toInt())
