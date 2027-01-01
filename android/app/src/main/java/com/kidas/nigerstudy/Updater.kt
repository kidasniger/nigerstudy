package com.kidas.nigerstudy

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.core.content.FileProvider
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class Release(val tag: String, val build: Int, val notes: String, val url: String, val size: Long)

class Updater(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val manager = context.getSystemService(DownloadManager::class.java)
    private val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)

    var release by mutableStateOf<Release?>(null)
        private set
    var progress by mutableStateOf<Int?>(null)
        private set
    var apk by mutableStateOf<File?>(null)
        private set

    init {
        // Supprime les APK deja installees
        dir?.listFiles()?.forEach { f ->
            val build = f.name.removeSuffix(".apk").substringAfterLast("-b", "").toIntOrNull()
            if (build != null && build <= BuildConfig.VERSION_CODE) f.delete()
        }
    }

    private fun toast(id: Int) = Toast.makeText(context, context.getString(id), Toast.LENGTH_SHORT).show()

    fun dismiss() { release = null }

    fun check(manual: Boolean) {
        scope.launch {
            val found = runCatching { withContext(Dispatchers.IO) { fetch() } }
            val r = found.getOrNull()
            if (r != null && r.build > BuildConfig.VERSION_CODE) release = r
            else if (manual) toast(if (found.isSuccess && BuildConfig.MAJ_URL.isNotBlank()) R.string.uptodate else R.string.checkfail)
        }
    }

    private fun fetch(): Release? {
        if (BuildConfig.MAJ_URL.isBlank()) return null
        val c = URL(BuildConfig.MAJ_URL.trimEnd('/') + "/maj").openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 15000
        try {
            if (c.responseCode == 404) return null
            val o = JSONObject(c.inputStream.bufferedReader().readText())
            val a = o.getJSONArray("assets").getJSONObject(0)
            val tag = o.getString("tag_name")
            return Release(tag, tag.substringAfterLast("-b").toIntOrNull() ?: 0, o.optString("body"),
                a.getString("browser_download_url"), a.optLong("size"))
        } finally {
            c.disconnect()
        }
    }

    fun download() {
        val r = release ?: return
        if (progress != null) return
        val file = File(dir, "NigerStudy-b${r.build}.apk")
        file.delete()
        progress = 0
        val id = manager.enqueue(
            DownloadManager.Request(Uri.parse(r.url))
                .setTitle("Niger Study " + r.tag)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, file.name)
        )
        scope.launch {
            while (progress != null) {
                delay(400)
                manager.query(DownloadManager.Query().setFilterById(id)).use { q ->
                    if (!q.moveToFirst()) { progress = null; return@use }
                    fun long(col: String) = q.getLong(q.getColumnIndexOrThrow(col))
                    when (long(DownloadManager.COLUMN_STATUS).toInt()) {
                        DownloadManager.STATUS_SUCCESSFUL -> { apk = file; progress = null }
                        DownloadManager.STATUS_FAILED -> { progress = null; toast(R.string.dlfail) }
                        else -> {
                            val total = long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                            if (total > 0) progress = (long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR) * 100 / total).toInt()
                        }
                    }
                }
            }
        }
    }

    fun install() {
        val file = apk ?: return
        val intent = if (!context.packageManager.canRequestPackageInstalls()) {
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))
        } else {
            val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
            Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
