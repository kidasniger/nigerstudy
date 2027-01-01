package com.kidas.nigerstudy

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdateSheet(updater: Updater) {
    val r = updater.release ?: return
    ModalBottomSheet(
        onDismissRequest = updater::dismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = LocalNigerPalette.current.borderStrong) }
    ) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.available), style = MaterialTheme.typography.titleLarge)
            Text("v${BuildConfig.VERSION_NAME} → ${r.tag}  ·  %.1f Mo".format(r.size / 1048576.0))
            Text(stringResource(R.string.changes), style = MaterialTheme.typography.labelLarge)
            Text(r.notes.substringBefore("SHA-256").trim(),
                Modifier.fillMaxWidth().heightIn(max = 160.dp).verticalScroll(rememberScrollState()))
            val p = updater.progress
            if (p != null) {
                Text(stringResource(R.string.downloading) + " $p %")
                LinearProgressIndicator(progress = { p / 100f }, modifier = Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.primary, trackColor = MaterialTheme.colorScheme.surfaceContainerHighest)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = updater::dismiss, modifier = Modifier.weight(1f), colors = nigerOutlinedButtonColors(), border = nigerOutlinedButtonBorder()) { Text(stringResource(R.string.later)) }
                val ready = updater.apk != null
                Button(onClick = { if (ready) updater.install() else updater.download() }, enabled = p == null, modifier = Modifier.weight(1.5f)) {
                    Text(stringResource(if (ready) R.string.install else R.string.download))
                }
            }
        }
    }
}
