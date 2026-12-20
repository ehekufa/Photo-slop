package com.photoslop.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.photoslop.app.model.Lang

data class ThemeSpec(
    val id: String,
    val nameRu: String,
    val nameEn: String,
    val dark: Boolean,
    val bg: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val accent2: Color
) {
    fun displayName(lang: Lang): String = if (lang == Lang.EN) nameEn else nameRu
}

private fun mix(a: Color, b: Color, t: Float): Color = lerp(a, b, t.coerceIn(0f, 1f))

val BuiltInThemes = listOf(
    ThemeSpec(
        id = "slop",
        nameRu = "Слоп",
        nameEn = "Slop",
        dark = true,
        bg = Color(0xFF0E0B16),
        surface = Color(0xFF181327),
        surfaceAlt = Color(0xFF211A34),
        text = Color(0xFFF5F2FF),
        muted = Color(0xFF9B93B8),
        accent = Color(0xFFB8FF3D),
        accent2 = Color(0xFFA06BFF)
    ),
    ThemeSpec(
        id = "midnight",
        nameRu = "Полночь",
        nameEn = "Midnight",
        dark = true,
        bg = Color(0xFF070D1C),
        surface = Color(0xFF0E1730),
        surfaceAlt = Color(0xFF16224A),
        text = Color(0xFFEDF3FF),
        muted = Color(0xFF8FA3C8),
        accent = Color(0xFF4DA3FF),
        accent2 = Color(0xFFFF6BCB)
    ),
    ThemeSpec(
        id = "light",
        nameRu = "Дневная",
        nameEn = "Daylight",
        dark = false,
        bg = Color(0xFFF6F4EF),
        surface = Color(0xFFFFFFFF),
        surfaceAlt = Color(0xFFECE8DE),
        text = Color(0xFF1B1826),
        muted = Color(0xFF6F6880),
        accent = Color(0xFF6B4DFF),
        accent2 = Color(0xFFFF7A59)
    ),
    ThemeSpec(
        id = "neon",
        nameRu = "Неон",
        nameEn = "Neon",
        dark = true,
        bg = Color(0xFF07030F),
        surface = Color(0xFF120A22),
        surfaceAlt = Color(0xFF1B0F33),
        text = Color(0xFFF7F1FF),
        muted = Color(0xFFA18BC4),
        accent = Color(0xFF00FFD5),
        accent2 = Color(0xFFFF2FB3)
    ),
    ThemeSpec(
        id = "sunset",
        nameRu = "Закат",
        nameEn = "Sunset",
        dark = true,
        bg = Color(0xFF241226),
        surface = Color(0xFF331A31),
        surfaceAlt = Color(0xFF44213C),
        text = Color(0xFFFFF1EA),
        muted = Color(0xFFC9A0AE),
        accent = Color(0xFFFFB03A),
        accent2 = Color(0xFFFF4D6D)
    ),
    ThemeSpec(
        id = "forest",
        nameRu = "Лес",
        nameEn = "Forest",
        dark = true,
        bg = Color(0xFF0B1A13),
        surface = Color(0xFF12271C),
        surfaceAlt = Color(0xFF183424),
        text = Color(0xFFEAF6EE),
        muted = Color(0xFF8FB49F),
        accent = Color(0xFF7EE787),
        accent2 = Color(0xFFE3B341)
    ),
    ThemeSpec(
        id = "paper",
        nameRu = "Бумага",
        nameEn = "Paper",
        dark = false,
        bg = Color(0xFFEDE6D6),
        surface = Color(0xFFF8F3E7),
        surfaceAlt = Color(0xFFE2D8C2),
        text = Color(0xFF2A2118),
        muted = Color(0xFF7A6A55),
        accent = Color(0xFFB4542F),
        accent2 = Color(0xFF2F6F6B)
    )
)

val LocalAppTheme = staticCompositionLocalOf { BuiltInThemes[0] }

fun ThemeSpec.toColorScheme() = run {
    val onAccent = if (accent.luminance() > 0.5f) Color(0xFF12100A) else Color.White
    val onAccent2 = if (accent2.luminance() > 0.5f) Color(0xFF12100A) else Color.White
    val primaryContainer = mix(accent, surface, 0.74f)
    val secondaryContainer = mix(accent2, surface, 0.78f)
    val outline = mix(text, bg, 0.62f)
    val outlineVariant = mix(text, bg, 0.8f)
    if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = primaryContainer,
            onPrimaryContainer = text,
            secondary = accent2,
            onSecondary = onAccent2,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = accent2,
            onTertiary = onAccent2,
            background = bg,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceAlt,
            onSurfaceVariant = muted,
            outline = outline,
            outlineVariant = outlineVariant,
            error = Color(0xFFFF6B7F),
            onError = Color(0xFF1A0005),
            scrim = Color.Black
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = primaryContainer,
            onPrimaryContainer = text,
            secondary = accent2,
            onSecondary = onAccent2,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = text,
            tertiary = accent2,
            onTertiary = onAccent2,
            background = bg,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = surfaceAlt,
            onSurfaceVariant = muted,
            outline = outline,
            outlineVariant = outlineVariant,
            error = Color(0xFFFF6B7F),
            onError = Color(0xFF1A0005),
            scrim = Color.Black
        )
    }
}

@Composable
fun PhotoSlopTheme(spec: ThemeSpec, content: @Composable () -> Unit) {
    val scheme = rememberThemeScheme(spec)
    CompositionLocalProvider(LocalAppTheme provides spec) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

@Composable
private fun rememberThemeScheme(spec: ThemeSpec) = androidx.compose.runtime.remember(spec) {
    spec.toColorScheme()
}

fun checkerLight(spec: ThemeSpec): Color =
    if (spec.dark) mix(spec.surfaceAlt, Color.White, 0.055f) else Color(0xFFF1ECE0)

fun checkerDark(spec: ThemeSpec): Color =
    if (spec.dark) spec.surface else Color(0xFFDDD5C4)
