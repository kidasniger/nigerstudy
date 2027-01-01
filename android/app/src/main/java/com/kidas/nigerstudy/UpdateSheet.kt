package com.kidas.nigerstudy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Feuille de mise à jour : pas d'équivalent direct dans la maquette,
 * alignée sur ses composants (.modal rayon 24 padding 22, titre 18,
 * corps 14 muted, .progress.orange 8px, boutons .btn écart 10).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheet(updater: Updater) {
    val r = updater.release ?: return
    val scheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = updater::dismiss,
        containerColor = scheme.surface,
        contentColor = scheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = { BottomSheetDefaults.DragHandle(color = LocalNigerPalette.current.borderStrong) }
    ) {
        Column(
            Modifier.navigationBarsPadding()
                .padding(start = 22.dp, end = 22.dp, bottom = 22.dp)
        ) {
            Text(
                stringResource(R.string.available),
                color = scheme.onSurface,
                fontSize = 18.sp, lineHeight = 22.5.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 6.dp)
            )
            Text(
                "v${BuildConfig.VERSION_NAME} → ${r.tag}  ·  %.1f Mo".format(r.size / 1048576.0),
                color = scheme.onSurfaceVariant,
                fontSize = 14.sp, lineHeight = 21.sp
            )
            Text(
                stringResource(R.string.changes),
                color = scheme.onSurface,
                fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
            )
            Text(
                r.notes.substringBefore("SHA-256").trim(),
                color = scheme.onSurfaceVariant,
                fontSize = 14.sp, lineHeight = 21.sp,
                modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp)
                    .verticalScroll(rememberScrollState())
            )
            val p = updater.progress
            if (p != null) {
                Text(
                    stringResource(R.string.downloading) + " $p %",
                    color = scheme.onSurfaceVariant,
                    fontSize = 13.sp, lineHeight = 18.85.sp,
                    modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
                )
                NigerProgressBar(fraction = p / 100f, height = 8.dp)
            }
            Row(
                Modifier.padding(top = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NigerButton(
                    stringResource(R.string.later), updater::dismiss,
                    Modifier.weight(1f), kind = NigerButtonKind.Secondary
                )
                val ready = updater.apk != null
                NigerButton(
                    stringResource(if (ready) R.string.install else R.string.download),
                    onClick = { if (ready) updater.install() else updater.download() },
                    modifier = Modifier.weight(1f),
                    enabled = p == null
                )
            }
        }
    }
}
