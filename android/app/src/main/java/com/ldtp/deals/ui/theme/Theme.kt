package com.ldtp.deals.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.ldtp.deals.model.AccentPalette
import com.ldtp.deals.model.ThemeMode

@Composable
fun DealsTheme(
    themeMode: ThemeMode,
    accentPalette: AccentPalette,
    useDynamicColors: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val supportsDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val accent = Color(accentPalette.hex)
    val accentDark = Color(accentPalette.darkHex)

    val colorScheme = if (useDynamicColors && supportsDynamic) {
        when (themeMode) {
            ThemeMode.AMOLED -> dynamicDarkColorScheme(context).copy(
                background = Color(0xFF000000),
                surface = Color(0xFF0A0A0A),
                surfaceVariant = Color(0xFF141414),
                outline = Color(0xFF262626)
            )
            ThemeMode.DARK -> dynamicDarkColorScheme(context)
            ThemeMode.LIGHT -> dynamicLightColorScheme(context)
        }
    } else {
        when (themeMode) {
            ThemeMode.AMOLED -> darkColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = accentDark.copy(alpha = 0.25f),
                onPrimaryContainer = Color.White,
                secondary = accent,
                onSecondary = Color.White,
                background = Color(0xFF000000),
                onBackground = Color(0xFFF8FAFC),
                surface = Color(0xFF0A0A0A),
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = Color(0xFF141414),
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = Color(0xFF262626)
            )

            ThemeMode.DARK -> darkColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = accentDark.copy(alpha = 0.28f),
                onPrimaryContainer = Color.White,
                secondary = accent,
                onSecondary = Color.White,
                background = Color(0xFF020617),
                onBackground = Color(0xFFF8FAFC),
                surface = Color(0xFF0F172A),
                onSurface = Color(0xFFF8FAFC),
                surfaceVariant = Color(0xFF1E293B),
                onSurfaceVariant = Color(0xFF94A3B8),
                outline = Color(0xFF334155)
            )

            ThemeMode.LIGHT -> lightColorScheme(
                primary = accent,
                onPrimary = Color.White,
                primaryContainer = accent.copy(alpha = 0.14f),
                onPrimaryContainer = accentDark,
                secondary = accent,
                onSecondary = Color.White,
                background = Color(0xFFF8FAFC),
                onBackground = Color(0xFF0F172A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0F172A),
                surfaceVariant = Color(0xFFF1F5F9),
                onSurfaceVariant = Color(0xFF475569),
                outline = Color(0xFFE2E8F0)
            )
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
