package com.kidas.nigerstudy

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.*

@OptIn(ExperimentalTextApi::class)
private val noto = FontFamily(listOf(400, 500, 600, 700).map {
    Font(R.font.noto_sans, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})

private val light = lightColorScheme(
    primary = Color(0xFFF0925F), onPrimary = Color(0xFF27332C), secondary = Color(0xFF5CC672),
    background = Color(0xFFFAFBF9), onBackground = Color(0xFF27332C),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF27332C),
    surfaceVariant = Color(0xFFF2F5F1), onSurfaceVariant = Color(0xFF5A6B60), outline = Color(0xFFE3E9E2),
    secondaryContainer = Color(0xFFF2F5F1), surfaceContainer = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF)
)
private val dark = darkColorScheme(
    primary = Color(0xFFF0925F), onPrimary = Color(0xFF201409), secondary = Color(0xFF6FD486),
    background = Color(0xFF131C17), onBackground = Color(0xFFE9EFE8),
    surface = Color(0xFF1B2620), onSurface = Color(0xFFE9EFE8),
    surfaceVariant = Color(0xFF222E27), onSurfaceVariant = Color(0xFFA6B3A8), outline = Color(0xFF2E3B33),
    secondaryContainer = Color(0xFF222E27), surfaceContainer = Color(0xFF1B2620), surfaceContainerLow = Color(0xFF1B2620)
)

@Composable
fun NigerTheme(isDark: Boolean, content: @Composable () -> Unit) {
    val t = Typography()
    MaterialTheme(
        colorScheme = if (isDark) dark else light,
        typography = Typography(
            titleLarge = t.titleLarge.copy(fontFamily = noto, fontWeight = FontWeight.Bold),
            bodyLarge = t.bodyLarge.copy(fontFamily = noto),
            bodyMedium = t.bodyMedium.copy(fontFamily = noto),
            labelLarge = t.labelLarge.copy(fontFamily = noto, fontWeight = FontWeight.SemiBold),
            labelMedium = t.labelMedium.copy(fontFamily = noto)
        ),
        content = content
    )
}
