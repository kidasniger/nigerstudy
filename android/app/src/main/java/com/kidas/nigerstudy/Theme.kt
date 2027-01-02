package com.kidas.nigerstudy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    val greenInk: Color,
    val amberInk: Color,
    val faint: Color
)

private val lightPalette = NigerPalette(
    border = Color(0xFFE3E9E2), borderStrong = Color(0xFFCBD5CC),
    primaryStrong = Color(0xFFE07A42), primaryInk = Color(0xFFA34715),
    greenStrong = Color(0xFF2E8B4A), greenInk = Color(0xFF20603A), amberInk = Color(0xFF8A5A14),
    faint = Color(0xFF66756B)
)
private val darkPalette = NigerPalette(
    border = Color(0xFF2E3B33), borderStrong = Color(0xFF44544A),
    primaryStrong = Color(0xFFF7A87F), primaryInk = Color(0xFFF5B48E),
    greenStrong = Color(0xFF8ADF9B), greenInk = Color(0xFFA5E5B3), amberInk = Color(0xFFE8C078),
    faint = Color(0xFF93A296)
)

/** Police maquette : Noto Sans embarquée (res/font/noto_sans.ttf). */
val NigerFontFamily: FontFamily get() = noto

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
    checkedColor = MaterialTheme.colorScheme.secondary,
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
    CompositionLocalProvider(
        LocalNigerPalette provides if (isDark) darkPalette else lightPalette
    ) {
        MaterialTheme(
            colorScheme = if (isDark) dark else light,
            // Tailles de la maquette : corps 15px/1.5, titres gras interlettrage -0.01em.
            typography = Typography(
                displayLarge = TextStyle(fontFamily = noto, fontSize = 30.sp, lineHeight = 37.5.sp, fontWeight = FontWeight.Bold),
                headlineLarge = TextStyle(fontFamily = noto, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold),
                headlineMedium = TextStyle(fontFamily = noto, fontSize = 22.sp, lineHeight = 27.5.sp, fontWeight = FontWeight.Bold),
                headlineSmall = TextStyle(fontFamily = noto, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold),
                titleLarge = TextStyle(fontFamily = noto, fontSize = 22.sp, lineHeight = 27.5.sp, fontWeight = FontWeight.Bold),
                titleMedium = TextStyle(fontFamily = noto, fontSize = 18.sp, lineHeight = 22.5.sp, fontWeight = FontWeight.Bold),
                titleSmall = TextStyle(fontFamily = noto, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold),
                bodyLarge = TextStyle(fontFamily = noto, fontSize = 15.sp, lineHeight = 22.5.sp),
                bodyMedium = TextStyle(fontFamily = noto, fontSize = 14.sp, lineHeight = 20.sp),
                bodySmall = TextStyle(fontFamily = noto, fontSize = 13.sp, lineHeight = 18.85.sp),
                labelLarge = TextStyle(fontFamily = noto, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
                labelMedium = TextStyle(fontFamily = noto, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
                labelSmall = TextStyle(fontFamily = noto, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
            ),
            // Rayons maquette : --r-s 12, --r-m 16, --r-l 20, --r-xl 24.
            shapes = Shapes(
                extraSmall = RoundedCornerShape(12.dp),
                small = RoundedCornerShape(14.dp),
                medium = RoundedCornerShape(16.dp),
                large = RoundedCornerShape(20.dp),
                extraLarge = RoundedCornerShape(24.dp)
            ),
            content = content
        )
    }
}

/* =====================================================================
 * Composants maquette (maquettes/niger-study-telephone.html)
 * Les valeurs ci-dessous recopient le CSS : .card, .btn, .chip, .badge,
 * .ck, .link-btn, .pw-meter/.ob-steps-bar, .list-item, .li-icon.
 * ===================================================================== */

/** .card : surface, bordure 1px --border, rayon --r-l (20), ombre --shadow-1. */
@Composable
fun NigerCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .shadow(2.dp, shape, clip = false, ambientColor = Color(0x1427332C), spotColor = Color(0x1427332C))
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, LocalNigerPalette.current.border, shape)
            .padding(padding),
        content = content
    )
}

enum class NigerButtonKind { Primary, Secondary, Green, Ghost, GhostSmall, Danger }

/**
 * .btn : hauteur min 48, padding 0 20, rayon 14, 15px semibold, écart icône 8.
 * Désactivé : opacité 0.45 de la même couleur (pas de gris Material).
 */
@Composable
fun NigerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: NigerButtonKind = NigerButtonKind.Primary,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    val small = kind == NigerButtonKind.GhostSmall
    val radius = if (small) 12.dp else 14.dp
    val shape = RoundedCornerShape(radius)
    val bg = when (kind) {
        NigerButtonKind.Primary -> scheme.primary
        NigerButtonKind.Secondary -> scheme.surface
        NigerButtonKind.Green -> scheme.secondary
        NigerButtonKind.Danger -> scheme.errorContainer
        NigerButtonKind.Ghost, NigerButtonKind.GhostSmall -> Color.Transparent
    }
    val fg = when (kind) {
        NigerButtonKind.Primary, NigerButtonKind.Green -> scheme.onPrimary
        NigerButtonKind.Danger -> scheme.onErrorContainer
        else -> scheme.onSurface
    }
    val shadowColor = when (kind) {
        NigerButtonKind.Primary -> Color(0x59F0925F)
        NigerButtonKind.Green -> Color(0x4D5CC672)
        else -> Color.Transparent
    }
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .then(
                if (shadowColor != Color.Transparent)
                    Modifier.shadow(4.dp, shape, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
                else Modifier
            )
            .clip(shape)
            .background(bg)
            .then(
                if (kind == NigerButtonKind.Secondary)
                    Modifier.border(1.dp, palette.borderStrong, shape)
                else Modifier
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = if (small) 40.dp else 48.dp)
            .padding(horizontal = if (small) 14.dp else 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            leading?.invoke()
            Text(
                text,
                color = fg,
                fontFamily = noto,
                fontSize = if (small) 13.5.sp else 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
            trailing?.invoke()
        }
    }
}

/** .link-btn : encre orange, 13.5px semibold, padding 6x4, rayon 8. */
@Composable
fun NigerLinkButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            color = LocalNigerPalette.current.primaryInk,
            fontFamily = noto,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

/** .chip : pilule rayon 999, hauteur min 40, padding 0 14, 13.5px semibold. */
@Composable
fun NigerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    small: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(999.dp)
    Box(
        modifier
            .clip(shape)
            .background(if (selected) scheme.primaryContainer else scheme.surface)
            .border(1.dp, if (selected) scheme.primary else LocalNigerPalette.current.borderStrong, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = if (small) 32.dp else 40.dp)
            .padding(horizontal = if (small) 11.dp else 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = scheme.onSurface,
            fontFamily = noto,
            fontSize = if (small) 12.5.sp else 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

/** .badge : hauteur 22, padding 0 9, pilule, 11.5px gras. */
@Composable
fun NigerBadge(text: String, green: Boolean = true, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (green) scheme.secondaryContainer else scheme.primaryContainer)
            .height(22.dp)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        NigerIcon(NigerIconKind.Check, 14.dp, if (green) LocalNigerPalette.current.greenInk else LocalNigerPalette.current.primaryInk)
        Text(
            text,
            color = if (green) LocalNigerPalette.current.greenInk else LocalNigerPalette.current.primaryInk,
            fontFamily = noto,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/** Barre maquette (.ob-steps-bar/.pw-meter) : piste --surface-3, sans point final. */
@Composable
fun NigerProgressBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    color: Color? = null,
    height: Dp = 6.dp
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(height / 2))
                .background(color ?: MaterialTheme.colorScheme.primary)
        )
    }
}

/** .ck-box : 22x22, rayon 7, bordure 2 --border-strong ; coché fond --green. */
@Composable
fun NigerCheckboxRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    text: String,
    modifier: Modifier = Modifier,
    alignTop: Boolean = false
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Checkbox) { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = if (alignTop) Alignment.Top else Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .padding(top = if (alignTop) 1.dp else 0.dp)
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (checked) scheme.secondary else Color.Transparent)
                .border(
                    2.dp,
                    if (checked) scheme.secondary else LocalNigerPalette.current.borderStrong,
                    RoundedCornerShape(7.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) NigerIcon(NigerIconKind.Check, 14.dp, scheme.onPrimary)
        }
        Text(
            text,
            color = scheme.onSurface,
            fontFamily = noto,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
    }
}

/** .banner : padding 12x14, rayon 16, 13.5px medium, interligne 1.45. */
@Composable
fun NigerBanner(text: String, modifier: Modifier = Modifier, error: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (error) scheme.errorContainer else scheme.secondaryContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        NigerIcon(
            if (error) NigerIconKind.Alert else NigerIconKind.Info, 18.dp,
            if (error) scheme.onErrorContainer else LocalNigerPalette.current.greenInk
        )
        Text(
            text,
            color = if (error) scheme.onErrorContainer else LocalNigerPalette.current.greenInk,
            fontFamily = noto,
            fontSize = 13.5.sp,
            lineHeight = 19.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
    }
}

enum class NigerIconKind {
    ChevronLeft, ChevronRight, Check, User, Mail, Lock, Eye, EyeOff,
    Calendar, Info, Alert, BookOpen, Refresh, Chart, Logout, Flame, Plus, Clock, Cards,
    Search, Upload
}

/**
 * Icônes au trait de la maquette (viewBox 24, trait 1.8, bouts arrondis),
 * redessinées en Canvas : aucune dépendance ajoutée.
 */
@Composable
fun NigerIcon(kind: NigerIconKind, size: Dp, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(vararg pts: Pair<Float, Float>) {
            val path = Path().apply {
                moveTo(pts[0].first * u, pts[0].second * u)
                for (i in 1 until pts.size) lineTo(pts[i].first * u, pts[i].second * u)
            }
            drawPath(path, tint, style = stroke)
        }
        fun circle(cx: Float, cy: Float, r: Float) =
            drawCircle(tint, radius = r * u, center = p(cx, cy), style = stroke)
        fun rect(x: Float, y: Float, w: Float, h: Float, r: Float) =
            drawRoundRect(tint, topLeft = p(x, y), size = Size(w * u, h * u),
                cornerRadius = CornerRadius(r * u, r * u), style = stroke)
        when (kind) {
            NigerIconKind.ChevronLeft -> line(14.5f to 5.5f, 8f to 12f, 14.5f to 18.5f)
            NigerIconKind.ChevronRight -> line(9.5f to 5.5f, 16f to 12f, 9.5f to 18.5f)
            NigerIconKind.Check -> line(5f to 12.5f, 10f to 17.5f, 19f to 7f)
            NigerIconKind.User -> {
                circle(12f, 8f, 3.6f)
                val path = Path().apply {
                    moveTo(5f * u, 20f * u)
                    cubicTo(5.9f * u, 16.6f * u, 8.7f * u, 14.6f * u, 12f * u, 14.6f * u)
                    cubicTo(15.3f * u, 14.6f * u, 18.1f * u, 16.6f * u, 19f * u, 20f * u)
                }
                drawPath(path, tint, style = stroke)
            }
            NigerIconKind.Mail -> {
                rect(3.5f, 5.5f, 17f, 13f, 2.5f)
                line(4.5f to 7.5f, 12f to 13f, 19.5f to 7.5f)
            }
            NigerIconKind.Lock -> {
                rect(5.5f, 10.5f, 13f, 9.5f, 2.5f)
                val path = Path().apply {
                    moveTo(8f * u, 10.5f * u); lineTo(8f * u, 8f * u)
                    arcTo(androidx.compose.ui.geometry.Rect(8f * u, 4f * u, 16f * u, 12f * u), 180f, 180f, false)
                    lineTo(16f * u, 10.5f * u)
                }
                drawPath(path, tint, style = stroke)
                line(12f to 14.5f, 12f to 16.5f)
            }
            NigerIconKind.Eye -> {
                val path = Path().apply {
                    moveTo(3.5f * u, 12f * u)
                    cubicTo(7f * u, 5.5f * u, 17f * u, 5.5f * u, 20.5f * u, 12f * u)
                    cubicTo(17f * u, 18.5f * u, 7f * u, 18.5f * u, 3.5f * u, 12f * u)
                    close()
                }
                drawPath(path, tint, style = stroke)
                circle(12f, 12f, 3f)
            }
            NigerIconKind.EyeOff -> {
                line(4f to 4f, 20f to 20f)
                val path = Path().apply {
                    moveTo(6.3f * u, 8f * u)
                    cubicTo(4.6f * u, 9.9f * u, 3.5f * u, 12f * u, 3.5f * u, 12f * u)
                    cubicTo(7f * u, 18.5f * u, 17f * u, 18.5f * u, 20.5f * u, 12f * u)
                    cubicTo(19.4f * u, 10.2f * u, 17.9f * u, 8.3f * u, 16.1f * u, 7.1f * u)
                }
                drawPath(path, tint, style = stroke)
                circle(12f, 12f, 3f)
            }
            NigerIconKind.Calendar -> {
                rect(4f, 5.5f, 16f, 15f, 3f)
                line(4f to 10.5f, 20f to 10.5f)
                line(8.5f to 3.5f, 8.5f to 7.5f)
                line(15.5f to 3.5f, 15.5f to 7.5f)
            }
            NigerIconKind.Info -> {
                circle(12f, 12f, 8.5f)
                line(12f to 11f, 12f to 16f)
                drawCircle(tint, radius = 1.1f * u, center = p(12f, 8f))
            }
            NigerIconKind.Alert -> {
                line(12f to 4f, 21f to 19.5f, 3f to 19.5f, 12f to 4f)
                line(12f to 10f, 12f to 14.5f)
                drawCircle(tint, radius = 1.1f * u, center = p(12f, 17.4f))
            }
            NigerIconKind.BookOpen -> {
                val path = Path().apply {
                    moveTo(12f * u, 6.5f * u)
                    cubicTo(10.5f * u, 5f * u, 8.5f * u, 4.5f * u, 4.5f * u, 4.5f * u)
                    lineTo(4.5f * u, 17.5f * u)
                    cubicTo(8.5f * u, 17.5f * u, 10.5f * u, 18f * u, 12f * u, 19.5f * u)
                    cubicTo(13.5f * u, 18f * u, 15.5f * u, 17.5f * u, 19.5f * u, 17.5f * u)
                    lineTo(19.5f * u, 4.5f * u)
                    cubicTo(15.5f * u, 4.5f * u, 13.5f * u, 5f * u, 12f * u, 6.5f * u)
                    close()
                }
                drawPath(path, tint, style = stroke)
                line(12f to 6.5f, 12f to 19.5f)
            }
            NigerIconKind.Refresh -> {
                line(20f to 5f, 20f to 10f, 15f to 10f)
                drawArc(tint, startAngle = -40f, sweepAngle = 300f, useCenter = false,
                    topLeft = p(4.4f, 4.4f), size = Size(15.2f * u, 15.2f * u), style = stroke)
            }
            NigerIconKind.Chart -> {
                line(5f to 20f, 5f to 12f)
                line(10f to 20f, 10f to 5.5f)
                line(15f to 20f, 15f to 10f)
                line(20f to 20f, 20f to 14f)
                line(3.5f to 20f, 20.5f to 20f)
            }
            NigerIconKind.Flame -> {
                val path = Path().apply {
                    moveTo(12f * u, 3.5f * u)
                    cubicTo(14.8f * u, 6.5f * u, 17.5f * u, 9.1f * u, 17.5f * u, 12.6f * u)
                    cubicTo(17.5f * u, 15.64f * u, 15.04f * u, 18.1f * u, 12f * u, 18.1f * u)
                    cubicTo(8.96f * u, 18.1f * u, 6.5f * u, 15.64f * u, 6.5f * u, 12.6f * u)
                    cubicTo(6.5f * u, 10.9f * u, 7f * u, 9.5f * u, 8f * u, 8.2f * u)
                    cubicTo(8.3f * u, 9.2f * u, 8.9f * u, 10.1f * u, 9.8f * u, 10.6f * u)
                    cubicTo(9.8f * u, 7.6f * u, 10.8f * u, 5.3f * u, 12f * u, 3.5f * u)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            NigerIconKind.Plus -> {
                line(12f to 5f, 12f to 19f)
                line(5f to 12f, 19f to 12f)
            }
            NigerIconKind.Clock -> {
                circle(12f, 12f, 8f)
                line(12f to 7.5f, 12f to 12f, 15f to 14.5f)
            }
            NigerIconKind.Cards -> {
                rect(4f, 7.5f, 12.5f, 12.5f, 2.5f)
                val path = Path().apply {
                    moveTo(8f * u, 4.2f * u); lineTo(17.8f * u, 4f * u)
                    quadraticBezierTo(20f * u, 4f * u, 20f * u, 6.3f * u)
                    lineTo(20f * u, 17.3f * u)
                }
                drawPath(path, tint, style = stroke)
            }
            NigerIconKind.Search -> {
                circle(11f, 11f, 6.5f)
                line(16f to 16f, 21f to 21f)
            }
            NigerIconKind.Upload -> {
                line(12f to 15.5f, 12f to 5f)
                line(7.5f to 9.5f, 12f to 5f, 16.5f to 9.5f)
                val path = Path().apply {
                    moveTo(4.5f * u, 16.5f * u); lineTo(4.5f * u, 18.5f * u)
                    quadraticBezierTo(4.5f * u, 20.5f * u, 6.5f * u, 20.5f * u)
                    lineTo(17.5f * u, 20.5f * u)
                    quadraticBezierTo(19.5f * u, 20.5f * u, 19.5f * u, 18.5f * u)
                    lineTo(19.5f * u, 16.5f * u)
                }
                drawPath(path, tint, style = stroke)
            }
            NigerIconKind.Logout -> {
                val path = Path().apply {
                    moveTo(14.5f * u, 4.5f * u); lineTo(18f * u, 4.5f * u)
                    quadraticBezierTo(20f * u, 4.5f * u, 20f * u, 6.5f * u)
                    lineTo(20f * u, 17.5f * u)
                    quadraticBezierTo(20f * u, 19.5f * u, 18f * u, 19.5f * u)
                    lineTo(14.5f * u, 19.5f * u)
                }
                drawPath(path, tint, style = stroke)
                line(4f to 12f, 13f to 12f)
                line(9.5f to 8.5f, 6f to 12f, 9.5f to 15.5f)
            }
        }
    }
}
