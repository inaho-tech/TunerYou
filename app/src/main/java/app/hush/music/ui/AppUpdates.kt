package app.hush.music.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import app.hush.music.BuildConfig
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

internal data class AppUpdateActions(val check: () -> Unit, val busy: Boolean, val status: String?)

@Composable
internal fun rememberAppUpdates(): AppUpdateActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var update by remember { mutableStateOf<ReleaseUpdate?>(null) }
    var checkedAtStartup by rememberSaveable { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf<Float?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingApk by rememberSaveable { mutableStateOf<String?>(null) }

    fun openInstaller(file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
            update = null
        } catch (_: Exception) {
            error = "Androidのインストーラーを開けませんでした。"
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val path = pendingApk
        pendingApk = null
        if (path != null && context.packageManager.canRequestPackageInstalls()) openInstaller(File(path))
        else if (path != null) error = "インストールするには、この提供元からのアプリを許可してください。"
    }

    suspend fun check(manual: Boolean) {
        if (checking || downloading) return
        checking = true
        if (manual) status = "更新を確認中…"
        try {
            update = GitHubUpdates.latest()
            if (manual) status = if (update == null) "新しいバージョンはありません。" else null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            if (manual) status = "更新を確認できませんでした。通信状況を確認して再試行してください。"
        } finally {
            checking = false
        }
    }

    LaunchedEffect(Unit) {
        if (!checkedAtStartup) {
            check(manual = false)
            checkedAtStartup = true
        }
    }

    update?.let { release ->
        AlertDialog(
            onDismissRequest = { if (!downloading) { update = null; error = null } },
            properties = DialogProperties(dismissOnBackPress = !downloading, dismissOnClickOutside = !downloading),
            title = { Text("TunerYou ${release.version} が利用できます") },
            text = {
                Column {
                    Text(when {
                        downloading -> progress?.let { "ダウンロード中 ${(it * 100).toInt()}%" } ?: "ダウンロード中…"
                        release.url == null -> "リリースページで配布状況を確認できます。"
                        else -> "APKを取得し、Androidのインストーラーを開きます。"
                    })
                    if (downloading) {
                        val fraction = progress
                        if (fraction == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                        else LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                    }
                    error?.let { Text(it) }
                }
            },
            confirmButton = {
                if (!downloading) TextButton(onClick = {
                    if (release.url == null) {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubUpdates.RELEASES)))
                        } catch (_: Exception) {
                            error = "リリースページを開けませんでした。"
                        }
                    } else {
                        downloading = true
                        progress = null
                        error = null
                        scope.launch {
                            try {
                                val apk = GitHubUpdates.download(context, release) { progress = it }
                                if (context.packageManager.canRequestPackageInstalls()) openInstaller(apk)
                                else {
                                    pendingApk = apk.absolutePath
                                    permission.launch(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                                }
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (failure: Exception) {
                                pendingApk = null
                                error = (failure as? InvalidUpdate)?.message ?: "APKを取得できませんでした。再試行してください。"
                            } finally {
                                downloading = false
                            }
                        }
                    }
                }) { Text(if (release.url == null) "リリースを開く" else "ダウンロード") }
            },
            dismissButton = { if (!downloading) TextButton(onClick = { update = null; error = null }) { Text("あとで") } },
        )
    }

    return AppUpdateActions({ scope.launch { check(manual = true) } }, checking || downloading, status)
}

private data class ReleaseUpdate(val version: String, val url: String?, val size: Long?, val digest: String?)
private class InvalidUpdate(message: String) : IllegalStateException(message)

private object GitHubUpdates {
    const val RELEASES = "https://github.com/inaho-tech/TunerYou/releases"
    private val client = OkHttpClient.Builder().followSslRedirects(false)
        .connectTimeout(12, TimeUnit.SECONDS).readTimeout(25, TimeUnit.SECONDS).build()
    private val versionPattern = Regex("""v?(\d+(?:\.\d+){1,3})""", RegexOption.IGNORE_CASE)

    suspend fun latest(): ReleaseUpdate? = withContext(Dispatchers.IO) {
        val request = Request.Builder().url("https://api.github.com/repos/inaho-tech/TunerYou/releases/latest")
            .header("Accept", "application/vnd.github+json").header("User-Agent", "TunerYou/${BuildConfig.VERSION_NAME}").build()
        client.newCall(request).execute().use { response ->
            if (response.code == 404) return@withContext null
            check(response.isSuccessful)
            val json = JSONObject(checkNotNull(response.body).string())
            val version = versionPattern.matchEntire(json.optString("tag_name"))?.groupValues?.get(1) ?: return@withContext null
            val latest = version.split('.').map { it.toIntOrNull() ?: return@withContext null }
            val installed = BuildConfig.VERSION_NAME.split('.').map { it.toInt() }
            val comparison = (0 until maxOf(latest.size, installed.size)).asSequence()
                .map { latest.getOrElse(it) { 0 }.compareTo(installed.getOrElse(it) { 0 }) }
                .firstOrNull { it != 0 } ?: 0
            if (comparison <= 0) return@withContext null
            val assets = json.optJSONArray("assets")
            val apk = (0 until (assets?.length() ?: 0)).mapNotNull { assets?.optJSONObject(it) }
                .filter {
                    val name = it.optString("name")
                    name.endsWith(".apk", true) && !name.contains("debug", true) &&
                        it.optString("state") == "uploaded" &&
                        it.optString("browser_download_url").startsWith("$RELEASES/download/", ignoreCase = true)
                }
                .maxByOrNull { if (it.optString("name").contains("universal", true)) 1 else 0 }
            ReleaseUpdate(version, apk?.optString("browser_download_url"), apk?.optLong("size")?.takeIf { it > 0 },
                apk?.optString("digest")?.takeIf { it.startsWith("sha256:") }?.substringAfter(':'))
        }
    }

    @Suppress("DEPRECATION")
    suspend fun download(context: Context, update: ReleaseUpdate, report: (Float?) -> Unit): File = withContext(Dispatchers.IO) {
        val directory = File(context.cacheDir, "updates").apply { mkdirs() }
        val partial = File.createTempFile("update-", ".apk", directory)
        try {
            val request = Request.Builder().url(checkNotNull(update.url)).build()
            val digest = MessageDigest.getInstance("SHA-256")
            client.newCall(request).execute().use { response ->
                check(response.isSuccessful && response.request.url.isHttps)
                val body = checkNotNull(response.body)
                val total = update.size ?: body.contentLength().takeIf { it > 0 }
                var copied = 0L
                var lastReport = 0L
                body.byteStream().use { input ->
                    partial.outputStream().buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count < 0) break
                            copied += count
                            check(copied <= (total ?: 512L * 1024 * 1024))
                            output.write(buffer, 0, count)
                            digest.update(buffer, 0, count)
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (now - lastReport >= 100) {
                                withContext(Dispatchers.Main) { report(total?.let { copied.toFloat() / it }) }
                                lastReport = now
                            }
                        }
                    }
                }
                check(total == null || copied == total)
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (update.digest != null && !actual.equals(update.digest, ignoreCase = true)) {
                throw InvalidUpdate("APKの整合性を確認できませんでした。")
            }
            val archive = context.packageManager.getPackageArchiveInfo(partial.absolutePath, 0)
            val code = if (android.os.Build.VERSION.SDK_INT >= 28) archive?.longVersionCode else archive?.versionCode?.toLong()
            if (archive?.packageName != context.packageName || code == null || code <= BuildConfig.VERSION_CODE) {
                throw InvalidUpdate("このアプリを更新できるAPKではありません。")
            }
            val output = File(directory, "TunerYou-${update.version}.apk")
            check(partial.renameTo(output) || run { partial.copyTo(output, overwrite = true); true })
            output
        } finally {
            partial.delete()
        }
    }
}
