package com.kidas.nigerstudy

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalTextApi::class)
private val noto = FontFamily(listOf(400, 500, 600, 700).map {
    Font(R.font.noto_sans, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
})

/**
 * Couleurs de la maquette (maquettes/niger-study-telephone.html) qui n'ont pas
 * d'équivalent direct dans les rôles Material3 : bordures, orange/vert renforcés,
 * encre orange des liens, ambre de la jauge de mot de passe.
 */
data class NigerPalette(
    val border: Color,
    val borderStrong: Color,
    val primaryStrong: Color,
    val primaryInk: Color,
    val greenStrong: Color,
    val amberInk: Color,
    val faint: Color
)

private val lightPalette = NigerPalette(
    border = Color(0xFFE3E9E2), borderStrong = Color(0xFFCBD5CC),
    primaryStrong = Color(0xFFE07A42), primaryInk = Color(0xFFA34715),
    greenStrong = Color(0xFF2E8B4A), amberInk = Color(0xFF8A5A14),
    faint = Color(0xFF66756B)
)
private val darkPalette = NigerPalette(
    border = Color(0xFF2E3B33), borderStrong = Color(0xFF44544A),
    primaryStrong = Color(0xFFF7A87F), primaryInk = Color(0xFFF5B48E),
    greenStrong = Color(0xFF8ADF9B), amberInk = Color(0xFFE8C078),
    faint = Color(0xFF93A296)
)

val LocalNigerPalette = staticCompositionLocalOf { lightPalette }

/*
 * Tous les rôles Material3 sont définis depuis la palette de la maquette, pour
 * qu'aucune couleur par défaut (cartes gris-violet, conteneurs lavande) ne subsiste.
 * Clair : fond #FAFBF9, surface #FFFFFF, surface-2 #F2F5F1, surface-3 #E9EFE9.
 * Sombre : fond #131C17, surface #1B2620, surface-2 #222E27, surface-3 #2A372F.
 */
private val light = lightColorScheme(
    primary = Color(0xFFF0925F), onPrimary = Color(0xFF27332C),
    primaryContainer = Color(0xFFFBE4D3), onPrimaryContainer = Color(0xFFA34715),
    inversePrimary = Color(0xFFF7A87F),
    secondary = Color(0xFF5CC672), onSecondary = Color(0xFF27332C),
    secondaryContainer = Color(0xFFE1F3E6), onSecondaryContainer = Color(0xFF20603A),
    tertiary = Color(0xFF33506E), onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3ECF6), onTertiaryContainer = Color(0xFF33506E),
    background = Color(0xFFFAFBF9), onBackground = Color(0xFF27332C),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF27332C),
    surfaceVariant = Color(0xFFF2F5F1), onSurfaceVariant = Color(0xFF5A6B60),
    surfaceTint = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF27332C), inverseOnSurface = Color(0xFFFAFBF9),
    error = Color(0xFFBC4632), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBE6E1), onErrorContainer = Color(0xFF9C3524),
    outline = Color(0xFFCBD5CC), outlineVariant = Color(0xFFE3E9E2),
    scrim = Color(0xFF27332C),
    surfaceBright = Color(0xFFFFFFFF), surfaceDim = Color(0xFFF2F5F1),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFF2F5F1),
    surfaceContainerHighest = Color(0xFFE9EFE9)
)
private val dark = darkColorScheme(
    primary = Color(0xFFF0925F), onPrimary = Color(0xFF201409),
    primaryContainer = Color(0xFF3A2617), onPrimaryContainer = Color(0xFFF5B48E),
    inversePrimary = Color(0xFFE07A42),
    secondary = Color(0xFF6FD486), onSecondary = Color(0xFF201409),
    secondaryContainer = Color(0xFF1C3527), onSecondaryContainer = Color(0xFFA5E5B3),
    tertiary = Color(0xFFA9C4DE), onTertiary = Color(0xFF131C17),
    tertiaryContainer = Color(0xFF20303F), onTertiaryContainer = Color(0xFFA9C4DE),
    background = Color(0xFF131C17), onBackground = Color(0xFFE9EFE8),
    surface = Color(0xFF1B2620), onSurface = Color(0xFFE9EFE8),
    surfaceVariant = Color(0xFF222E27), onSurfaceVariant = Color(0xFFA6B3A8),
    surfaceTint = Color(0xFF1B2620),
    inverseSurface = Color(0xFFE9EFE8), inverseOnSurface = Color(0xFF131C17),
    error = Color(0xFFE28573), onError = Color(0xFF131C17),
    errorContainer = Color(0xFF3A211C), onErrorContainer = Color(0xFFF0A897),
    outline = Color(0xFF44544A), outlineVariant = Color(0xFF2E3B33),
    scrim = Color(0xFF131C17),
    surfaceBright = Color(0xFF2A372F), surfaceDim = Color(0xFF131C17),
    surfaceContainerLowest = Color(0xFF131C17), surfaceContainerLow = Color(0xFF1B2620),
    surfaceContainer = Color(0xFF1B2620), surfaceContainerHigh = Color(0xFF222E27),
    surfaceContainerHighest = Color(0xFF2A372F)
)

/** Carte maquette : fond surface (blanc en clair), bordure border, rayon 20dp. */
@Composable
fun nigerCardColors() = CardDefaults.outlinedCardColors(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    disabledContainerColor = MaterialTheme.colorScheme.surface,
    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
fun nigerCardBorder() = BorderStroke(1.dp, LocalNigerPalette.current.border)

/** Champ maquette : fond surface, bordure border-strong, focus primary-strong. */
@Composable
fun nigerTextFieldColors(): TextFieldColors {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = scheme.onSurface,
        unfocusedTextColor = scheme.onSurface,
        disabledTextColor = scheme.onSurfaceVariant,
        errorTextColor = scheme.onSurface,
        focusedContainerColor = scheme.surface,
        unfocusedContainerColor = scheme.surface,
        disabledContainerColor = scheme.surface,
        errorContainerColor = scheme.surface,
        cursorColor = palette.primaryStrong,
        errorCursorColor = scheme.error,
        focusedBorderColor = palette.primaryStrong,
        unfocusedBorderColor = palette.borderStrong,
        disabledBorderColor = palette.border,
        errorBorderColor = scheme.error,
        focusedLeadingIconColor = scheme.onSurfaceVariant,
        unfocusedLeadingIconColor = scheme.onSurfaceVariant,
        disabledLeadingIconColor = scheme.onSurfaceVariant,
        errorLeadingIconColor = scheme.error,
        focusedTrailingIconColor = palette.primaryInk,
        unfocusedTrailingIconColor = palette.primaryInk,
        disabledTrailingIconColor = scheme.onSurfaceVariant,
        errorTrailingIconColor = scheme.error,
        focusedLabelColor = palette.primaryInk,
        unfocusedLabelColor = scheme.onSurfaceVariant,
        disabledLabelColor = scheme.onSurfaceVariant,
        errorLabelColor = scheme.error,
        focusedPlaceholderColor = palette.faint,
        unfocusedPlaceholderColor = palette.faint,
        disabledPlaceholderColor = palette.faint,
        errorPlaceholderColor = palette.faint,
        focusedSupportingTextColor = scheme.onSurfaceVariant,
        unfocusedSupportingTextColor = scheme.onSurfaceVariant,
        disabledSupportingTextColor = scheme.onSurfaceVariant,
        errorSupportingTextColor = scheme.error
    )
}

/** Bouton secondaire maquette : fond surface, bordure border-strong, texte plein. */
@Composable
fun nigerOutlinedButtonColors() = ButtonDefaults.outlinedButtonColors(
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
    disabledContainerColor = MaterialTheme.colorScheme.surface,
    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
fun nigerOutlinedButtonBorder() = BorderStroke(1.dp, LocalNigerPalette.current.borderStrong)

/** Lien / bouton texte : encre orange maquette, lisible sur surface. */
@Composable
fun nigerLinkButtonColors() = ButtonDefaults.textButtonColors(
    contentColor = LocalNigerPalette.current.primaryInk,
    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
)

@Composable
fun nigerCheckboxColors() = CheckboxDefaults.colors(
    checkedColor = MaterialTheme.colorScheme.primary,
    checkmarkColor = MaterialTheme.colorScheme.onPrimary,
    uncheckedColor = LocalNigerPalette.current.borderStrong,
    disabledCheckedColor = MaterialTheme.colorScheme.surfaceVariant,
    disabledUncheckedColor = LocalNigerPalette.current.border,
    disabledIndeterminateColor = MaterialTheme.colorScheme.surfaceVariant
)

/** Chip maquette : surface bordée, sélection primary-soft bordée primary. */
@Composable
fun nigerChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surface,
    labelColor = MaterialTheme.colorScheme.onSurface,
    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledContainerColor = MaterialTheme.colorScheme.surface,
    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onSurface,
    selectedLeadingIconColor = LocalNigerPalette.current.primaryInk,
    selectedTrailingIconColor = LocalNigerPalette.current.primaryInk
)

@Composable
fun nigerChipBorder(selected: Boolean) = FilterChipDefaults.filterChipBorder(
    enabled = true,
    selected = selected,
    borderColor = LocalNigerPalette.current.borderStrong,
    selectedBorderColor = MaterialTheme.colorScheme.primary,
    disabledBorderColor = LocalNigerPalette.current.border,
    disabledSelectedBorderColor = LocalNigerPalette.current.border,
    borderWidth = 1.dp,
    selectedBorderWidth = 1.dp
)

@Composable
fun NigerTheme(isDark: Boolean, content: @Composable () -> Unit) {
    val t = Typography()
    CompositionLocalProvider(
        LocalNigerPalette provides if (isDark) darkPalette else lightPalette
    ) {
        MaterialTheme(
            colorScheme = if (isDark) dark else light,
            typography = Typography(
                titleLarge = t.titleLarge.copy(fontFamily = noto, fontWeight = FontWeight.Bold),
                titleMedium = t.titleMedium.copy(fontFamily = noto, fontWeight = FontWeight.SemiBold),
                bodyLarge = t.bodyLarge.copy(fontFamily = noto),
                bodyMedium = t.bodyMedium.copy(fontFamily = noto),
                labelLarge = t.labelLarge.copy(fontFamily = noto, fontWeight = FontWeight.SemiBold),
                labelMedium = t.labelMedium.copy(fontFamily = noto)
            ),
            content = content
        )
    }
}
