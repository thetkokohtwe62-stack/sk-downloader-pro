package com.skdownloader.pro

import android.app.DownloadManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Bg = Color(0xFF050B09)
private val Panel = Color(0xFF0B1713)
private val Green = Color(0xFF00E58A)
private val Cyan = Color(0xFF20D8E8)
private val Muted = Color(0xFF8FA49B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val shared = if (intent?.action == Intent.ACTION_SEND) intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty() else ""
        setContent { DownloaderScreen(this, shared) }
    }
}

data class QueueItem(val title: String, val url: String, val host: String, val note: String, val headers: Map<String, String> = emptyMap(), val id: Long? = null)

@Composable
fun DownloaderScreen(context: Context, sharedText: String) {
    var link by remember { mutableStateOf(sharedText) }
    var message by remember { mutableStateOf("Paste a link to detect it automatically") }
    var queue by remember { mutableStateOf(listOf<QueueItem>()) }
    var tab by remember { mutableStateOf("HOME") }

    fun addLink(raw: String) {
        val candidate = raw.trim()
        if (candidate.isBlank()) return
        message = "Link စစ်ဆေးနေပါတယ်…"
        (context as? ComponentActivity)?.lifecycleScope?.launch {
            val parsed = withContext(Dispatchers.IO) { runCatching { resolveSupportedLink(candidate) }.getOrNull() }
            if (parsed == null) {
                message = "Link ကို resolve မလုပ်နိုင်ပါ။ Link သည် public ဖြစ်/မဖြစ် စစ်ဆေးပါ။"
                return@launch
            }
            if (queue.any { it.url == parsed.url }) {
                message = "ဒီ Link က Queue ထဲမှာ ရှိပြီးသားပါ။"
                return@launch
            }
            queue = listOf(parsed) + queue
            message = "${parsed.host} ကို resolve လုပ်ပြီး Queue ထဲ ထည့်ပြီးပါပြီ။"
            link = ""
        }
    }

    LaunchedEffect(sharedText) { if (sharedText.isNotBlank()) addLink(sharedText) }

    MaterialTheme(colorScheme = darkColorScheme(background = Bg, surface = Panel, primary = Green, onBackground = Color.White, onSurface = Color.White)) {
        Scaffold(containerColor = Bg, bottomBar = {
            NavigationBar(containerColor = Panel, contentColor = Green) {
                listOf("HOME", "QUEUE", "SETTINGS").forEach { name ->
                    NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = {
                        Icon(if (name == "HOME") Icons.Default.Link else if (name == "QUEUE") Icons.Default.Download else Icons.Default.FolderOpen, null)
                    }, label = { Text(name, fontFamily = FontFamily.Monospace) }, colors = NavigationBarItemDefaults.colors(selectedIconColor = Bg, indicatorColor = Green, selectedTextColor = Green, unselectedTextColor = Muted))
                }
            }
        }) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("SK Downloader", fontSize = 25.sp, fontWeight = FontWeight.Medium, color = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text("PRO", color = Green, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
                Text("● READY  •  AUTO LINK DETECT", color = Muted, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                when (tab) {
                    "HOME" -> {
                        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("TARGET LINK", color = Muted, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                            OutlinedTextField(value = link, onValueChange = { value ->
                                link = value
                                val candidate = runCatching { Uri.parse(value.trim()) }.getOrNull()
                                if (candidate?.host?.contains('.') == true &&
                                    (candidate.path.orEmpty().let { it.isNotBlank() && it != "/" } || candidate.query != null)) {
                                    addLink(value)
                                }
                            }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Paste video or file link…", color = Muted) }, trailingIcon = {
                                IconButton(onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip: ClipData? = clipboard.primaryClip
                                    val pasted = clip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                                    link = pasted
                                    if (pasted.isNotBlank()) addLink(pasted)
                                }) { Icon(Icons.Default.ContentPaste, null, tint = Cyan) }
                            }, colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, unfocusedBorderColor = Color(0xFF29443A), focusedTextColor = Color.White, unfocusedTextColor = Color.White))
                            Text(message, color = if (message.contains("Queue") || message.contains("သိရှိ")) Green else Muted, fontSize = 12.sp)
                            Button(onClick = { addLink(link) }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Bg)) {
                                Icon(Icons.Default.Download, null); Spacer(Modifier.width(8.dp)); Text("ADD TO DOWNLOAD QUEUE", fontWeight = FontWeight.Bold)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("QUEUE", queue.size.toString(), Modifier.weight(1f))
                            StatCard("ENGINE", "ANDROID", Modifier.weight(1f))
                        }
                        Text("SUPPORTED AUTO DETECTION", color = Cyan, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                        Text("Google Drive • MediaFire • Dropbox • Direct HTTP/HTTPS files • Android Share", color = Muted, fontSize = 13.sp)
                        Text("Note: Some sites require sign-in or their own approved download flow.", color = Muted, fontSize = 11.sp)
                    }
                    "QUEUE" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) { Text("Transfer Queue", fontSize = 23.sp); Spacer(Modifier.width(10.dp)); Text("${queue.size} TOTAL", color = Cyan, fontFamily = FontFamily.Monospace) }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(queue) { item ->
                                Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) { Text(item.title, modifier = Modifier.weight(1f), color = Color.White); Text("READY", color = Green, fontFamily = FontFamily.Monospace, fontSize = 12.sp) }
                                    Text(item.host.uppercase(Locale.ROOT), color = Cyan, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                                    Text(item.note, color = Muted, fontSize = 12.sp)
                                    Button(onClick = { startDownload(context, item) { id -> queue = queue.map { if (it == item) it.copy(id = id) else it }; message = "Download စတင်ပါပြီ" } }, colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Bg)) { Text(if (item.id == null) "DOWNLOAD" else "SENT TO ANDROID DOWNLOADS") }
                                }
                            }
                        }
                    }
                    else -> {
                        Text("ENGINE & PREFERENCES", fontSize = 21.sp)
                        Text("Download engine: Android DownloadManager", color = Green)
                        Text("Save location: Downloads/SK_Downloads", color = Muted)
                        Text("Auto detection: Google Drive public share + direct file URLs", color = Muted)
                        Text("More website-specific adapters can be added without bypassing logins, DRM, or access controls.", color = Muted, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(14.dp)) {
        Text(label, color = Muted, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 21.sp, fontFamily = FontFamily.Monospace)
    }
}

private fun resolveSupportedLink(raw: String): QueueItem? {
    val source = Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(raw)?.value
        ?.trimEnd('.', ',', ')', ']', '}', '"', '\'') ?: return null
    val uri = runCatching { Uri.parse(source) }.getOrNull() ?: return null
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    if (uri.scheme !in listOf("http", "https")) return null

    return when {
        host == "drive.google.com" || host == "docs.google.com" -> resolveGoogleDrive(uri)
        host == "dropbox.com" || host.endsWith(".dropbox.com") -> resolveDropbox(uri)
        host == "mediafire.com" || host.endsWith(".mediafire.com") -> resolveMediaFire(source, host)
        else -> {
            val fileLike = uri.lastPathSegment?.contains('.') == true ||
                uri.getQueryParameter("download") == "1" || uri.getQueryParameter("raw") == "1"
            if (fileLike) QueueItem(uri.lastPathSegment ?: host, source, host, "Direct URL detected; server will verify it when downloading.") else null
        }
    }
}

private fun resolveGoogleDrive(uri: Uri): QueueItem? {
    val id = uri.getQueryParameter("id")
        ?: Regex("/(?:file|document|spreadsheets|presentation)/d/([^/]+)").find(uri.path.orEmpty())?.groupValues?.getOrNull(1)
        ?: return null
    val downloadUrl = "https://drive.google.com/uc?export=download&id=$id"
    // Resolve Google's public-file confirmation interstitial when present. Cookies are forwarded to DownloadManager.
    val connection = (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 15000
        readTimeout = 20000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
    }
    return try {
        val contentType = connection.contentType.orEmpty()
        val finalUrl = connection.url.toString()
        val headers = mutableMapOf("User-Agent" to "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
        val cookies = connection.getHeaderField("Set-Cookie")
        if (!cookies.isNullOrBlank()) headers["Cookie"] = cookies.substringBefore(';')
        if (!contentType.contains("text/html", ignoreCase = true)) {
            QueueItem("Google Drive $id", finalUrl, "Google Drive", "Public Drive file endpoint resolved; download server response will verify access.", headers)
        } else {
            val body = connection.inputStream.bufferedReader().use { it.readText().take(1_500_000) }
            val confirm = Regex("[?&]confirm=([0-9A-Za-z_-]+)").find(body)?.groupValues?.getOrNull(1)
                ?: Regex("name=\"confirm\" value=\"([^\"]+)\"").find(body)?.groupValues?.getOrNull(1)
            if (confirm == null) null else QueueItem(
                "Google Drive $id", "https://drive.google.com/uc?export=download&confirm=$confirm&id=$id",
                "Google Drive", "Public Drive confirmation token resolved; account-restricted files still need permission.", headers
            )
        }
    } catch (_: Exception) {
        // Google may reject automated requests or require account authentication; never pretend the URL is ready.
        null
    } finally { connection.disconnect() }
}

private fun resolveDropbox(uri: Uri): QueueItem? {
    val host = uri.host.orEmpty().lowercase(Locale.ROOT)
    val builder = uri.buildUpon().clearQuery()
    uri.queryParameterNames.filterNot { it == "dl" }.forEach { key ->
        uri.getQueryParameters(key).forEach { value -> builder.appendQueryParameter(key, value) }
    }
    builder.appendQueryParameter("dl", "1")
    val resolved = builder.build().toString()
    return QueueItem(uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: "Dropbox file", resolved, "Dropbox", "Dropbox shared link converted to its download form. Link permissions still apply.")
}

private fun resolveMediaFire(source: String, host: String): QueueItem? {
    val connection = (URL(source).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 15000
        readTimeout = 20000
        setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36")
    }
    return try {
        val html = connection.inputStream.bufferedReader().use { it.readText().take(2_000_000) }
        val page = org.jsoup.Jsoup.parse(html, connection.url.toString())
        val href = page.selectFirst("a#downloadButton, a.input popsok, a[aria-label*=Download], a.download_link")?.absUrl("href")
            ?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: Regex("https?://download[0-9]+\\.mediafire\\.com/[^\\\"'\\s<>]+")
                .find(html)?.value?.replace("&amp;", "&")
        if (href.isNullOrBlank()) null else {
            val filename = page.selectFirst("div.filename, .dl-btn-label, title")?.text()?.takeIf { it.isNotBlank() }
                ?: Uri.parse(href).lastPathSegment ?: "MediaFire file"
            QueueItem(filename, href, "MediaFire", "MediaFire download target extracted from the public download page.")
        }
    } catch (_: Exception) { null } finally { connection.disconnect() }
}

private fun startDownload(context: Context, item: QueueItem, onQueued: (Long) -> Unit) {
    runCatching {
        val request = DownloadManager.Request(Uri.parse(item.url))
            .setTitle(item.title)
            .setDescription("SK Downloader Pro")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(false)
            .apply { item.headers.forEach { (key, value) -> addRequestHeader(key, value) } }
            .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "SK_Downloads/${safeFileName(item.title)}")
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        onQueued(manager.enqueue(request))
    }.onFailure {
        android.widget.Toast.makeText(context, "Download မစနိုင်ပါ: ${it.message}", android.widget.Toast.LENGTH_LONG).show()
    }
}

private fun safeFileName(value: String): String = value.replace(Regex("[^A-Za-z0-9._-]"), "_").take(100).ifBlank { "download_file" }
