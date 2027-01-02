package com.kidas.nigerstudy

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Écran n°9 Bibliothèque, recopié de la maquette téléphone
 * (maquettes/niger-study-telephone.html : reg('library'), courseCard,
 * illuBook). Aucun cours n'existe encore (import à un écran ultérieur) :
 * état vide réel, aucun faux cours, pas de badge « Données d'exemple ».
 * La recherche et les pilules filtrent déjà la liste (vide pour
 * l'instant) et la carte cours est codée aux mesures de la maquette,
 * prête pour les vrais cours.
 */

/** Cours de la bibliothèque (créé par l'import, écran ultérieur). */
internal data class LibraryCourse(
    val title: String,
    val subjectIndex: Int,
    val pages: Int,
    val cards: Int,
    val seenCards: Int,
    val icon: NigerIconKind = NigerIconKind.BookOpen
)

@Composable
fun LibraryScreen(courses: List<LibraryCourse> = emptyList()) {
    val scheme = MaterialTheme.colorScheme
    val subjects = stringArrayResource(R.array.subjects)
    var query by rememberSaveable { mutableStateOf("") }
    var selectedSubject by rememberSaveable { mutableStateOf<Int?>(null) }

    // Filtrage maquette : matière choisie + recherche sur titre et matière
    val presentSubjects = courses.map { it.subjectIndex }.distinct()
    val q = query.trim().lowercase()
    val list = courses.filter { course ->
        (selectedSubject == null || course.subjectIndex == selectedSubject) &&
            (q.isEmpty() || course.title.lowercase().contains(q) ||
                subjects.getOrElse(course.subjectIndex) { "" }.lowercase().contains(q))
    }

    // .input-wrap.lib-search : hauteur min 50, rayon 14, bordure 1,5, marge bas 2
    DashEnter(0) { LibrarySearch(query) { query = it } }

    // .chip-row : marge 12 haut / 4 bas, écart 8, défilement horizontal
    DashEnter(1) {
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 12.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NigerChip(
                stringResource(R.string.filter_all),
                selected = selectedSubject == null,
                onClick = { selectedSubject = null },
                small = true
            )
            presentSubjects.forEach { subject ->
                NigerChip(
                    subjects.getOrElse(subject) { "" },
                    selected = selectedSubject == subject,
                    onClick = { selectedSubject = subject },
                    small = true
                )
            }
        }
    }

    // .row-between : marge 10 haut / 8 bas, 2 côtés ; compteur .card-sub
    // (le badge « Données d'exemple » de la maquette est absent, décision du propriétaire)
    DashEnter(2) {
        Row(
            Modifier.fillMaxWidth().padding(start = 2.dp, end = 2.dp, top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(
                    if (list.size == 1) R.string.results_one else R.string.results_other,
                    list.size
                ),
                color = scheme.onSurfaceVariant,
                fontFamily = NigerFontFamily, fontSize = 13.sp, lineHeight = 18.85.sp
            )
        }
    }

    // .lib-list : cartes cours ou carte vide, puis bouton Importer
    DashEnter(3) {
        Column(Modifier.fillMaxWidth()) {
            if (list.isEmpty()) {
                // .card.card-pad.empty : padding 30/18, colonne centrée, écart 6
                NigerCard(
                    Modifier.fillMaxWidth(),
                    padding = PaddingValues(horizontal = 18.dp, vertical = 30.dp)
                ) {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IlluBook(150)
                        // .empty h3 : 16,5 px gras, interligne 1,25
                        Text(
                            stringResource(R.string.no_results), color = scheme.onSurface,
                            fontFamily = NigerFontFamily, fontSize = 16.5.sp, lineHeight = 20.6.sp,
                            fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                        )
                        // .empty p : 13,5 px muted, largeur max 34ch, interligne 1,5
                        Text(
                            stringResource(R.string.no_results_desc), color = scheme.onSurfaceVariant,
                            fontFamily = NigerFontFamily, fontSize = 13.5.sp, lineHeight = 20.25.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 252.dp)
                        )
                    }
                }
            } else {
                list.forEach { course -> CourseCard(course, subjects) }
            }
            ImportCta()
        }
    }
}

/**
 * .input-wrap : fond surface, bordure 1,5 --border-strong, rayon 14,
 * hauteur min 50, padding 0 14, icône 20 --faint, texte 15 ; focus
 * bordure --primary et anneau 3px --primary-soft.
 */
@Composable
private fun LibrarySearch(query: String, onQueryChange: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    var focused by rememberSaveable { mutableStateOf(false) }
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier.fillMaxWidth().padding(bottom = 2.dp)
            .border(
                3.dp,
                if (focused) scheme.primaryContainer else androidx.compose.ui.graphics.Color.Transparent,
                RoundedCornerShape(17.dp)
            )
            .padding(3.dp)
            .clip(shape)
            .background(scheme.surface)
            .border(1.5.dp, if (focused) scheme.primary else palette.borderStrong, shape)
            .heightIn(min = 44.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NigerIcon(NigerIconKind.Search, 20.dp, palette.faint)
            Box(Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        stringResource(R.string.search_placeholder),
                        color = palette.faint,
                        fontFamily = NigerFontFamily, fontSize = 15.sp, lineHeight = 21.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = scheme.onSurface, fontFamily = NigerFontFamily,
                        fontSize = 15.sp, lineHeight = 21.sp
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    cursorBrush = SolidColor(palette.primaryInk),
                    modifier = Modifier.fillMaxWidth()
                        .onFocusChanged { focused = it.isFocused }
                        .padding(vertical = 9.dp)
                )
            }
        }
    }
}

/**
 * .list-item.course-item : padding 13/14, rayon 16, fond surface, bordure
 * --border, écart 12, alignement haut, marge bas 10. Non affichée sans
 * cours ; prête pour l'import.
 */
@Composable
private fun CourseCard(course: LibraryCourse, subjects: Array<String>) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    val pct = if (course.cards > 0) (course.seenCards * 100 / course.cards) else 0
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier.fillMaxWidth().padding(bottom = 10.dp)
            .clip(shape)
            .background(scheme.surface)
            .border(1.dp, palette.border, shape)
            // Ouverture du cours : écran Lecture, plus tard dans l'ordre
            .clickable(role = Role.Button) {}
            .padding(horizontal = 14.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        // .li-icon : 42x42, rayon 13, fond --primary-soft, icône 22 --primary-ink
        Box(
            Modifier.size(42.dp).clip(RoundedCornerShape(13.dp))
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            NigerIcon(course.icon, 22.dp, palette.primaryInk)
        }
        // .li-body
        Column(Modifier.weight(1f)) {
            Text(
                course.title, color = scheme.onSurface,
                fontFamily = NigerFontFamily, fontSize = 14.5.sp, lineHeight = 21.75.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            Text(
                subjects.getOrElse(course.subjectIndex) { "" } + " · " +
                    stringResource(R.string.pages_n, course.pages) + " · " +
                    stringResource(R.string.cards_n, course.cards),
                color = scheme.onSurfaceVariant,
                fontFamily = NigerFontFamily, fontSize = 12.5.sp, lineHeight = 18.75.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 1.dp)
            )
            // .prog-row : marge haut 8, écart 10 ; .progress hauteur 8 rayon 4
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier.weight(1f).height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(scheme.surfaceContainerHighest)
                ) {
                    Box(
                        Modifier.fillMaxHeight()
                            .fillMaxWidth((pct / 100f).coerceIn(0f, 1f))
                            .clip(RoundedCornerShape(4.dp))
                            .background(scheme.secondary)
                    )
                }
                Text(
                    "$pct%",
                    color = scheme.onSurfaceVariant,
                    fontFamily = NigerFontFamily, fontSize = 11.5.sp, lineHeight = 17.25.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = 34.dp)
                )
            }
        }
        // .badge.badge-green : hauteur 22, pilule, chevron 14, marge haut 8
        Box(
            Modifier.padding(top = 8.dp).height(22.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(scheme.secondaryContainer)
                .padding(horizontal = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            NigerIcon(NigerIconKind.ChevronRight, 14.dp, palette.greenInk)
        }
    }
}

/**
 * .import-cta : hauteur min 56, rayon 16, bordure 2 pointillée
 * --border-strong, texte 14 semibold --muted, icône 22, écart 10,
 * marge haut 6. Sans action : l'écran Import vient plus tard dans l'ordre.
 */
@Composable
private fun ImportCta() {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier.fillMaxWidth().padding(top = 6.dp)
            .clip(shape)
            .drawBehind {
                drawRoundRect(
                    color = palette.borderStrong,
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                    style = Stroke(
                        width = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(7.dp.toPx(), 5.dp.toPx()))
                    )
                )
            }
            .clickable(role = Role.Button) {}
            .heightIn(min = 56.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            NigerIcon(NigerIconKind.Upload, 22.dp, scheme.onSurfaceVariant)
            Text(
                stringResource(R.string.import_cta),
                color = scheme.onSurfaceVariant,
                fontFamily = NigerFontFamily, fontSize = 14.sp, lineHeight = 21.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** illuBook de la maquette (viewBox 180x120), redessinée en Canvas. */
@Composable
private fun IlluBook(widthDp: Int) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    Canvas(Modifier.size(width = widthDp.dp, height = (widthDp * 120 / 180).dp)) {
        val u = size.width / 180f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun stroke(color: androidx.compose.ui.graphics.Color, w: Float) =
            Stroke(width = w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Soleil : cercle --primary-soft r18, cercle --primary r11
        drawCircle(scheme.primaryContainer, radius = 18f * u, center = p(140f, 28f))
        drawCircle(scheme.primary, radius = 11f * u, center = p(140f, 28f))

        // Livre : fond --surface, contour --text 2,5, opacité 0,9
        val book = Path().apply {
            moveTo(22f * u, 92f * u); lineTo(22f * u, 40f * u)
            cubicTo(22f * u, 36f * u, 25f * u, 33f * u, 29f * u, 33f * u)
            lineTo(79f * u, 33f * u)
            cubicTo(84f * u, 33f * u, 87f * u, 36f * u, 87f * u, 40f * u)
            lineTo(87f * u, 92f * u)
        }
        drawPath(book, scheme.surface.copy(alpha = 0.9f))
        drawPath(book, scheme.onSurface.copy(alpha = 0.9f), style = stroke(scheme.onSurface, 2.5f))

        // Pages intérieures et lignes : --border-strong 2
        val inner = Path().apply {
            moveTo(30f * u, 92f * u); lineTo(30f * u, 40f * u)
            cubicTo(30f * u, 36f * u, 33f * u, 33f * u, 37f * u, 33f * u)
            lineTo(79f * u, 33f * u)
            cubicTo(84f * u, 33f * u, 87f * u, 36f * u, 87f * u, 40f * u)
            lineTo(87f * u, 92f * u)
            moveTo(38f * u, 50f * u); lineTo(72f * u, 50f * u)
            moveTo(38f * u, 62f * u); lineTo(72f * u, 62f * u)
            moveTo(38f * u, 74f * u); lineTo(62f * u, 74f * u)
        }
        drawPath(inner, palette.borderStrong, style = stroke(palette.borderStrong, 2f))

        // Carte verte : rect 96,52 52x34 rayon 7, fond --surface, bordure --green 2
        drawRoundRect(
            scheme.surface, topLeft = p(96f, 52f), size = Size(52f * u, 34f * u),
            cornerRadius = CornerRadius(7f * u, 7f * u)
        )
        drawRoundRect(
            scheme.secondary, topLeft = p(96f, 52f), size = Size(52f * u, 34f * u),
            cornerRadius = CornerRadius(7f * u, 7f * u), style = stroke(scheme.secondary, 2f)
        )
        val cardLines = Path().apply {
            moveTo(104f * u, 62f * u); lineTo(134f * u, 62f * u)
            moveTo(104f * u, 72f * u); lineTo(124f * u, 72f * u)
        }
        drawPath(cardLines, scheme.secondary, style = stroke(scheme.secondary, 2f))

        // Petit arc vert, opacité 0,6
        val arc = Path().apply {
            moveTo(40f * u, 20f * u)
            cubicTo(45f * u, 26f * u, 52f * u, 29f * u, 58f * u, 29f * u)
        }
        drawPath(arc, scheme.secondary.copy(alpha = 0.6f), style = stroke(scheme.secondary, 2f))
    }
}
