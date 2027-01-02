package com.kidas.nigerstudy

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

/*
 * Écran Tableau de bord, recopié de la maquette téléphone
 * (maquettes/niger-study-telephone.html : reg('dashboard'), dashDueCard,
 * dashGoalCard, dashStreakCard, dashWeekCard, dashPlanCard, dashLibCard).
 * Données réelles : prénom et objectif du profil ; activité, série et
 * semaine à 0 tant qu'aucune source n'existe (cours au lot 4, cartes au
 * lot 5, planning au lot 7). Aucun faux cours, aucun badge d'exemple.
 */

/** .anim-tab>* : montée 14px + fondu, 320 ms, délai 26 ms par élément. */
@Composable
internal fun DashEnter(index: Int, content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val p by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(
            durationMillis = 320, delayMillis = index * 26,
            easing = CubicBezierEasing(0.22f, 0.7f, 0.3f, 1f)
        ),
        label = "dashEnter"
    )
    Box(Modifier.alpha(p).offset(y = ((1f - p) * 14f).dp)) { content() }
}

/** .card-title des cartes du tableau : 13,5 px gras, couleur muted. */
@Composable
private fun DashCardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontFamily = NigerFontFamily, fontSize = 13.5.sp, lineHeight = 17.sp,
        fontWeight = FontWeight.Bold, modifier = modifier
    )
}

@Composable
fun DashboardScreen(profile: UserProfile, onOpenLibrary: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    val now = remember { Calendar.getInstance() }
    val firstName = profile.name.trim().substringBefore(' ').ifBlank { profile.name.trim() }
    val daysFull = stringArrayResource(R.array.days_full)
    val months = stringArrayResource(R.array.months_short)
    val daysShort = stringArrayResource(R.array.days_short)
    // fmtDate maquette : « vendredi 1 janv. » (jour complet, quantième, mois court)
    val mondayFirst = (now.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val dateText = "${daysFull[mondayFirst]} ${now.get(Calendar.DAY_OF_MONTH)} ${months[now.get(Calendar.MONTH)]}"
    // 7 derniers jours, aujourd'hui en dernier (dashStreakCard/dashWeekCard)
    val last7 = remember {
        (6 downTo 0).map { back ->
            val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -back) }
            (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
        }
    }

    // .dash-head : marge 6 haut / 12 bas ; .row écart 10
    DashEnter(0) {
        Row(
            Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // .avatar : 48, fond primary-soft, initiale 17 gras primary-ink
            Box(
                Modifier.size(48.dp).clip(CircleShape).background(scheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    firstName.firstOrNull()?.uppercase() ?: "?",
                    color = palette.primaryInk, fontFamily = NigerFontFamily,
                    fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
            }
            Column {
                // .dash-hi : 21 px gras ; bonjour avant 17 h, bonsoir ensuite
                Text(
                    stringResource(
                        if (now.get(Calendar.HOUR_OF_DAY) < 17) R.string.greet_am else R.string.greet_pm,
                        firstName
                    ),
                    color = scheme.onSurface, fontFamily = NigerFontFamily,
                    fontSize = 21.sp, lineHeight = 26.25.sp, fontWeight = FontWeight.Bold
                )
                // .card-sub : 13 px muted
                Text(
                    dateText, color = scheme.onSurfaceVariant, fontFamily = NigerFontFamily,
                    fontSize = 13.sp, lineHeight = 18.85.sp
                )
            }
        }
    }

    // Carte À faire : état vide réel (.empty padding 30/18, écart 6)
    DashEnter(1) {
        NigerCard(
            Modifier.fillMaxWidth().padding(bottom = 12.dp),
            padding = PaddingValues(horizontal = 18.dp, vertical = 30.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IlluDone(150)
                Text(
                    stringResource(R.string.all_done), color = scheme.onSurface,
                    fontFamily = NigerFontFamily, fontSize = 16.5.sp, lineHeight = 20.6.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.all_done_desc), color = scheme.onSurfaceVariant,
                    fontFamily = NigerFontFamily, fontSize = 13.5.sp, lineHeight = 20.25.sp,
                    textAlign = TextAlign.Center
                )
                NigerButton(
                    stringResource(R.string.go_library), onOpenLibrary,
                    Modifier.padding(top = 2.dp), kind = NigerButtonKind.Secondary
                )
            }
        }
    }

    // Carte Objectif du jour : anneau 116, trait 10, couleur primary
    DashEnter(2) {
        NigerCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                DashCardTitle(stringResource(R.string.goal_today))
                GoalRing(minutes = 0, goal = profile.goalMinutes)
            }
        }
    }

    // Carte Série de jours
    DashEnter(3) {
        NigerCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                DashCardTitle(stringResource(R.string.streak))
                NigerIcon(NigerIconKind.Flame, 20.dp, scheme.onSurface)
            }
            // .streak-n : marge haut 4, écart 8, nombre 30 gras primary-ink
            Row(
                Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "0", color = palette.primaryInk, fontFamily = NigerFontFamily,
                    fontSize = 30.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.streak_lbl_one), color = scheme.onSurfaceVariant,
                    fontFamily = NigerFontFamily, fontSize = 13.sp, lineHeight = 18.85.sp,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            // .dot-days : points 26, rayon 9, écart 6, marge haut 8
            Row(
                Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                last7.forEachIndexed { i, dayIndex ->
                    val today = i == 6
                    Box(
                        Modifier.size(26.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (today) scheme.primaryContainer else scheme.surfaceContainerHighest),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            daysShort[dayIndex].take(1),
                            color = if (today) palette.primaryInk else palette.faint,
                            fontFamily = NigerFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Carte Cette semaine : badge minutes, 7 barres (.mini-bars hauteur 88)
    DashEnter(4) {
        NigerCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 10.dp),
                Arrangement.SpaceBetween, Alignment.CenterVertically
            ) {
                DashCardTitle(stringResource(R.string.week))
                Row(
                    Modifier.clip(RoundedCornerShape(999.dp)).background(scheme.primaryContainer)
                        .height(22.dp).padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    NigerIcon(NigerIconKind.Clock, 14.dp, palette.primaryInk)
                    Text(
                        stringResource(R.string.total_min, 0), color = palette.primaryInk,
                        fontFamily = NigerFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.Bold
                    )
                }
            }
            WeekBars(last7.map { daysShort[it] })
        }
    }

    // Carte Planning du jour : vide, bouton présent sans action (lot 7)
    DashEnter(5) {
        NigerCard(Modifier.fillMaxWidth().padding(bottom = 12.dp), padding = PaddingValues(16.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                DashCardTitle(stringResource(R.string.plan_today))
                Text(
                    stringResource(R.string.no_tasks), color = scheme.onSurfaceVariant,
                    fontFamily = NigerFontFamily, fontSize = 13.sp, lineHeight = 18.85.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp, bottom = 12.dp)
                )
                NigerButton(
                    stringResource(R.string.add_task), {},
                    Modifier.fillMaxWidth(), kind = NigerButtonKind.Secondary,
                    leading = { NigerIcon(NigerIconKind.Plus, 18.dp, scheme.onSurface) }
                )
            }
        }
    }

    // Carte Ma bibliothèque : titre + Tout voir, état vide réel sans cours
    DashEnter(6) {
        NigerCard(Modifier.fillMaxWidth(), padding = PaddingValues(16.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 6.dp),
                Arrangement.SpaceBetween, Alignment.CenterVertically
            ) {
                DashCardTitle(stringResource(R.string.lib_recent))
                NigerLinkButton(stringResource(R.string.see_all), onOpenLibrary)
            }
            Column(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    stringResource(R.string.lib_empty), color = scheme.onSurface,
                    fontFamily = NigerFontFamily, fontSize = 16.5.sp, lineHeight = 20.6.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.lib_empty_desc), color = scheme.onSurfaceVariant,
                    fontFamily = NigerFontFamily, fontSize = 13.5.sp, lineHeight = 20.25.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** ringSVG(116, 10, pct, primary) + animateRing (1 s) ; centre .ring-big/.ring-sm. */
@Composable
private fun GoalRing(minutes: Int, goal: Int) {
    val scheme = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fraction by animateFloatAsState(
        targetValue = if (shown && goal > 0) (minutes.toFloat() / goal).coerceIn(0f, 1f) else 0f,
        animationSpec = tween(1000, easing = CubicBezierEasing(0.25f, 0.7f, 0.3f, 1f)),
        label = "goalRing"
    )
    Box(Modifier.size(116.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 10.dp.toPx()
            val inset = stroke / 2
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = scheme.surfaceContainerHighest, startAngle = 0f, sweepAngle = 360f,
                useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke)
            )
            if (fraction > 0f) drawArc(
                color = scheme.primary, startAngle = -90f, sweepAngle = 360f * fraction,
                useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                minutes.toString(), color = scheme.onSurface, fontFamily = NigerFontFamily,
                fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.goal_of, goal),
                color = scheme.onSurfaceVariant, fontFamily = NigerFontFamily,
                fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/** .mini-bars : hauteur 88, colonnes écart 8, barres max 26 rayon 6/3, piste surface-3. */
@Composable
private fun WeekBars(labels: List<String>) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val grow by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(700, easing = CubicBezierEasing(0.25f, 0.7f, 0.3f, 1f)),
        label = "weekBars"
    )
    Row(
        Modifier.fillMaxWidth().height(88.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { i, label ->
            val today = i == labels.lastIndex
            val minutes = 0 // aucune activité enregistrée pour l'instant
            Column(
                Modifier.weight(1f).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Box(
                        Modifier.widthIn(max = 26.dp).fillMaxWidth().fillMaxHeight()
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                            .background(scheme.surfaceContainerHighest),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (minutes > 0) Box(
                            Modifier.fillMaxWidth()
                                .fillMaxHeight((minutes / 60f).coerceIn(0f, 1f) * grow)
                                .background(if (today) scheme.primary else scheme.secondary)
                        )
                    }
                }
                // .mb-val : 10 px semibold faint, vide si 0 (maquette)
                Text(
                    if (minutes > 0) minutes.toString() else " ",
                    color = palette.faint, fontFamily = NigerFontFamily,
                    fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold
                )
                // .mb-label : 10,5 px gras majuscules faint, aujourd'hui primary-ink
                Text(
                    label.uppercase(),
                    color = if (today) palette.primaryInk else palette.faint,
                    fontFamily = NigerFontFamily, fontSize = 10.5.sp, lineHeight = 13.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1
                )
            }
        }
    }
}

/** illuDone(150) de la maquette, redessinée en Canvas (viewBox 180x120). */
@Composable
internal fun IlluDone(widthDp: Int) {
    val scheme = MaterialTheme.colorScheme
    val palette = LocalNigerPalette.current
    Canvas(Modifier.size(width = widthDp.dp, height = (widthDp * 120 / 180).dp)) {
        val u = size.width / 180f
        fun p(x: Float, y: Float) = Offset(x * u, y * u)
        fun arcStroke(color: androidx.compose.ui.graphics.Color, cx: Float, cy: Float, r: Float, w: Float) {
            drawArc(
                color = color, startAngle = 180f, sweepAngle = 180f, useCenter = false,
                topLeft = p(cx - r, cy - r), size = Size(2 * r * u, 2 * r * u),
                style = Stroke(width = w * u, cap = StrokeCap.Round)
            )
        }
        arcStroke(scheme.primary, 90f, 60f, 30f, 3f)
        arcStroke(scheme.primaryContainer, 90f, 60f, 20f, 3f)
        arcStroke(scheme.primaryContainer, 90f, 60f, 12f, 3f)
        drawCircle(scheme.primary, radius = 4f * u, center = p(90f, 60f))
        val hill = Path().apply {
            moveTo(10f * u, 104f * u)
            cubicTo(50f * u, 82f * u, 70f * u, 90f * u, 94f * u, 98f * u)
            cubicTo(120f * u, 107f * u, 140f * u, 102f * u, 170f * u, 88f * u)
            lineTo(170f * u, 120f * u); lineTo(10f * u, 120f * u); close()
        }
        drawPath(hill, scheme.secondaryContainer)
        val check = Path().apply {
            moveTo(52f * u, 74f * u); lineTo(62f * u, 84f * u); lineTo(80f * u, 64f * u)
        }
        drawPath(
            check, palette.greenStrong,
            style = Stroke(width = 4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
