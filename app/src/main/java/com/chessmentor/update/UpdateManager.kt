package com.chessmentor.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

data class AppUpdate(val version: String, val apkUrl: String)

object UpdateManager {
    private const val RELEASES_URL = "https://api.github.com/repos/GlushkoIlya/Chess-Mentor/releases/latest"
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    suspend fun check(context: Context): AppUpdate? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "ChessMentorAndroid")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("GitHub вернул HTTP ${response.code}")
            val release = JSONObject(response.body?.string().orEmpty())
            val version = release.optString("tag_name").removePrefix("v")
            val apkUrl = release.optJSONArray("assets")
                ?.let { assets -> (0 until assets.length()).map { assets.getJSONObject(it) } }
                ?.firstOrNull { it.optString("name").endsWith(".apk", ignoreCase = true) }
                ?.optString("browser_download_url")
                .orEmpty()
            if (version.isBlank() || apkUrl.isBlank()) error("В последнем релизе пока нет APK")
            val current = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
            if (isNewer(version, current)) AppUpdate(version, apkUrl) else null
        }
    }

    suspend fun download(context: Context, update: AppUpdate): Uri = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(update.apkUrl)
            .header("User-Agent", "ChessMentorAndroid").build()
        val file = File(context.cacheDir, "chess-mentor-update.apk")
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("Не удалось скачать APK: HTTP ${response.code}")
            val body = response.body ?: error("Пустой файл обновления")
            body.byteStream().use { input ->
                file.outputStream().use { output -> input.copyTo(output) }
            }
        }
        if (!file.exists() || file.length() < 1_000_000L) {
            file.delete()
            error("Скачанный APK повреждён или слишком мал")
        }
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    fun install(context: Context, apkUri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun isNewer(candidate: String, current: String): Boolean {
        fun parts(value: String) = value.split('.', '-', '+').map { it.toIntOrNull() ?: 0 }
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(i) { 0 }
            val right = b.getOrElse(i) { 0 }
            if (left != right) return left > right
        }
        return false
    }
}
