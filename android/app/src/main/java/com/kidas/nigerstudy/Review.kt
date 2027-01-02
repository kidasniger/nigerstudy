package com.kidas.nigerstudy

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Écran n°8 Révision, recopié de la maquette téléphone
 * (maquettes/niger-study-telephone.html : reg('review'), état vide).
 * Aucune carte ni aucun cours n'existe encore (import et flashcards aux
 * lots ultérieurs) : état vide réel, pas de carte « Points faibles »
 * (weakList vide), aucune fausse carte.
 */

@Composable
fun ReviewScreen(onOpenLibrary: () -> Unit) {
    val scheme = MaterialTheme.colorScheme

    // .card.card-pad.empty : padding 30/18, colonne centrée, écart 6
    DashEnter(0) {
        NigerCard(
            Modifier.fillMaxWidth(),
            padding = PaddingValues(horizontal = 18.dp, vertical = 30.dp)
        ) {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IlluDone(160)
                // .empty h3 : 16,5 px gras, interligne 1,25
                Text(
                    stringResource(R.string.empty_review), color = scheme.onSurface,
                    fontFamily = NigerFontFamily, fontSize = 16.5.sp, lineHeight = 20.6.sp,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center
                )
                // .empty p : 13,5 px muted, largeur max 34ch, interligne 1,5
                Text(
                    stringResource(R.string.empty_review_desc), color = scheme.onSurfaceVariant,
                    fontFamily = NigerFontFamily, fontSize = 13.5.sp, lineHeight = 20.25.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 252.dp)
                )
                // .btn-primary, marge haute 10 (écart 6 + 4)
                NigerButton(
                    stringResource(R.string.go_library), onOpenLibrary,
                    Modifier.padding(top = 4.dp), kind = NigerButtonKind.Primary
                )
            }
        }
    }
}
