package by.kucha.app.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import by.kucha.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Обновления через GitHub Releases.
 * Репозиторий задаётся в gradle.properties: kucha.updateRepo=ВАШ_ЛОГИН/Kucha
 * В релизе (тег вида v1.2) должен быть приложен .apk — workflow делает это сам.
 */
object Updater {

    sealed interface CheckResult {
        data object UpToDate : CheckResult
        data object NotConfigured : CheckResult
        data class Available(
            val version: String,
            val apkUrl: String,
            val sizeBytes: Long,
            /** Пункты журнала изменений из описания релиза (CHANGELOG.md). */
            val changes: List<String> = emptyList(),
        ) : CheckResult
        data class Error(val message: String) : CheckResult
    }

    val repo: String get() = BuildConfig.UPDATE_REPO.trim()

    suspend fun check(): CheckResult = withContext(Dispatchers.IO) {
        if (repo.isEmpty() || !repo.contains('/')) return@withContext CheckResult.NotConfigured
        runCatching {
            val conn = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Kucha-Android")
            }
            try {
                when (conn.responseCode) {
                    404 -> return@runCatching CheckResult.UpToDate // релизов ещё нет
                    in 200..299 -> Unit
                    else -> return@runCatching CheckResult.Error("Сервер ответил ${conn.responseCode}")
                }
                val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
                val tag = json.optString("tag_name").removePrefix("v").removePrefix("V")
                val assets = json.optJSONArray("assets")
                var apkUrl: String? = null
                var size = 0L
                if (assets != null) for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk", ignoreCase = true)) {
                        apkUrl = a.optString("browser_download_url"); size = a.optLong("size"); break
                    }
                }
                if (apkUrl != null && isNewer(tag, BuildConfig.VERSION_NAME)) CheckResult.Available(tag, apkUrl, size, parseChanges(json.optString("body")))
                else CheckResult.UpToDate
            } finally {
                conn.disconnect()
            }
        }.getOrElse { CheckResult.Error("Нет соединения с интернетом") }
    }

    /**
     * Описание релиза (markdown) → список пунктов для показа в приложении.
     * Заголовки пропускаем, маркеры списков и разметку убираем.
     */
    fun parseChanges(body: String): List<String> = body.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && !it.startsWith("#") && !it.startsWith("<!--") && !it.startsWith("**Full Changelog") }
        .map { it.removePrefix("\\- ").removePrefix("- ").removePrefix("* ").removePrefix("• ").replace("**", "").replace("`", "").trim() }
        .filter { it.isNotEmpty() }
        .take(20)
        .toList()

    /** 1.10 > 1.9, 1.2 > 1.1.5 и т.д. */
    fun isNewer(remote: String, local: String): Boolean {
        val r = remote.split('.', '-').map { it.toIntOrNull() ?: 0 }
        val l = local.split('.', '-').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(r.size, l.size)) {
            val a = r.getOrElse(i) { 0 }
            val b = l.getOrElse(i) { 0 }
            if (a != b) return a > b
        }
        return false
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermissionSettings(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    /** Скачивает APK (с прогрессом 0..1) в кэш приложения. */
    suspend fun download(context: Context, url: String, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val out = File(context.cacheDir, "update.apk")
        var conn = URL(url).openConnection() as HttpURLConnection
        conn.instanceFollowRedirects = true
        conn.setRequestProperty("User-Agent", "Kucha-Android")
        // GitHub отдаёт редирект на другой хост — пройдём его вручную на всякий случай
        var redirects = 0
        while (conn.responseCode in 300..399 && redirects < 5) {
            val loc = conn.getHeaderField("Location")
            conn.disconnect()
            conn = URL(loc).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "Kucha-Android")
            redirects++
        }
        if (conn.responseCode !in 200..299) error("Ошибка загрузки: ${conn.responseCode}")
        val total = conn.contentLengthLong
        conn.inputStream.use { input ->
            out.outputStream().use { output ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    done += n
                    if (total > 0) onProgress(done.toFloat() / total)
                }
            }
        }
        conn.disconnect()
        out
    }

    /** Скачанное обновление (его готовит UpdateController). */
    fun downloadedApk(context: Context): File = File(File(context.cacheDir, "updates"), "Burt.apk")

    /** Xiaomi / Redmi / POCO (MIUI, HyperOS). */
    val isXiaomiFamily: Boolean
        get() = listOf(Build.MANUFACTURER, Build.BRAND).any {
            val v = it.orEmpty().lowercase()
            "xiaomi" in v || "redmi" in v || "poco" in v
        }

    private fun prefs(context: Context) = context.getSharedPreferences("kucha_update", Context.MODE_PRIVATE)

    /** Прошивка уже отказала в «тихой» установке (запоминаем до обновления системы). */
    fun silentRefused(context: Context): Boolean =
        prefs(context).getString("silent_refused_fp", null) == Build.FINGERPRINT

    fun markSilentRefused(context: Context) {
        prefs(context).edit().putString("silent_refused_fp", Build.FINGERPRINT).apply()
    }

    /** Можно ли просить установку без подтверждения. HyperOS/MIUI такие сессии обрывает: «Permission denied». */
    private fun canInstallSilently(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 31 && !isXiaomiFamily && !silentRefused(context)

    const val EXTRA_ATTEMPT = "by.kucha.app.update.ATTEMPT"

    /**
     * Устанавливает APK через PackageInstaller.
     *  - attempt 0: без лишних диалогов, если прошивка это позволяет;
     *  - attempt 1: с системным окном подтверждения «Установить» (так работает на Xiaomi).
     * Если и это не удалось, InstallReceiver откроет системный установщик ([openSystemInstaller]).
     */
    suspend fun install(context: Context, apk: File, attempt: Int = 0) = withContext(Dispatchers.IO) {
        val installer = context.packageManager.packageInstaller
        val silent = attempt == 0 && canInstallSilently(context)
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            if (Build.VERSION.SDK_INT >= 31) {
                setRequireUserAction(
                    if (silent) PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED
                    else PackageInstaller.SessionParams.USER_ACTION_REQUIRED
                )
            }
        }
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            session.openWrite("base.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val intent = Intent(context, InstallReceiver::class.java)
                .putExtra(EXTRA_ATTEMPT, if (silent) 0 else 1)
            val pending = PendingIntent.getBroadcast(
                context, sessionId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            session.commit(pending.intentSender)
        }
    }

    /** Запасной путь: отдать APK системному установщику (на Xiaomi — com.miui.packageinstaller). */
    fun openSystemInstaller(context: Context, apk: File) {
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.share", apk)
        context.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        )
    }
}
