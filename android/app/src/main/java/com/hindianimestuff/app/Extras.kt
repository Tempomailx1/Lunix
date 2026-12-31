package com.hindianimestuff.app

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

/** One opening or ending, in milliseconds. */
class SkipRange(val start: Long, val end: Long, val label: String)

private fun getJson(url: String): JSONObject {
    val c = URL(url).openConnection()
    c.connectTimeout = 8000; c.readTimeout = 8000
    return JSONObject(c.getInputStream().bufferedReader().use { it.readText() })
}

/** MyAnimeList id from Jikan, then skip times from AniSkip. Empty when nothing matches. */
suspend fun skipTimes(title: String, episode: Int, durationMs: Long): List<SkipRange> = withContext(Dispatchers.IO) {
    runCatching {
        val q = URLEncoder.encode(title, "UTF-8")
        val id = getJson("https://api.jikan.moe/v4/anime?limit=1&q=$q").getJSONArray("data").getJSONObject(0).getInt("mal_id")
        val r = getJson("https://api.aniskip.com/v2/skip-times/$id/$episode?types[]=op&types[]=ed&episodeLength=${durationMs / 1000}")
        val a = r.getJSONArray("results")
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            val t = o.getJSONObject("interval")
            SkipRange((t.getDouble("startTime") * 1000).toLong(), (t.getDouble("endTime") * 1000).toLong(),
                if (o.getString("skipType") == "op") "Skip Intro" else "Skip Outro")
        }
    }.getOrDefault(emptyList())
}

private class Dl(val id: Long, val title: String, val status: Int, val progress: Float)

/** This app's own entries in Android's DownloadManager. */
private fun readDownloads(dm: DownloadManager): List<Dl> {
    val out = ArrayList<Dl>()
    dm.query(DownloadManager.Query())?.use { c ->
        fun long(n: String) = c.getLong(c.getColumnIndexOrThrow(n))
        while (c.moveToNext()) {
            val total = long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val done = long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            out.add(Dl(long(DownloadManager.COLUMN_ID),
                c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE)) ?: "Download",
                long(DownloadManager.COLUMN_STATUS).toInt(),
                if (total > 0) done.toFloat() / total else 0f))
        }
    }
    return out.sortedByDescending { it.id }
}

@Composable
fun DownloadsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val dm = remember { ctx.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager }
    var list by remember { mutableStateOf(emptyList<Dl>()) }
    LaunchedEffect(Unit) {
        while (true) {
            list = withContext(Dispatchers.IO) { runCatching { readDownloads(dm) }.getOrDefault(emptyList()) }
            delay(1000)
        }
    }
    fun play(id: Long) {
        val uri: Uri? = dm.getUriForDownloadedFile(id)
        if (uri == null) { Toast.makeText(ctx, "File not found", Toast.LENGTH_SHORT).show(); return }
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "video/*")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Toast.makeText(ctx, "No video player found", Toast.LENGTH_SHORT).show() }
    }
    Column(Modifier.fillMaxSize().background(C.Bg)) {
        TopRow("Downloads", onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (list.isEmpty()) item { Text("No downloads yet. Download an episode and it will show here.", color = C.Muted, fontSize = 14.sp) }
            items(list, key = { it.id }) { d ->
                val done = d.status == DownloadManager.STATUS_SUCCESSFUL
                Column(Modifier.fillMaxWidth()) {
                    Text(d.title, color = C.Text, fontSize = 14.sp, maxLines = 2)
                    if (!done) LinearProgressIndicator(progress = { d.progress }, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), color = C.Accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        Text(when {
                            done -> "Play"
                            d.status == DownloadManager.STATUS_FAILED -> "Failed"
                            else -> "${(d.progress * 100).toInt()}%"
                        }, color = C.Accent, fontSize = 13.sp, modifier = Modifier.clickable(enabled = done) { play(d.id) }.padding(vertical = 8.dp))
                        Text(if (done) "Delete" else "Cancel", color = C.Muted, fontSize = 13.sp,
                            modifier = Modifier.clickable { dm.remove(d.id) }.padding(vertical = 8.dp))
                    }
                }
            }
        }
    }
}
