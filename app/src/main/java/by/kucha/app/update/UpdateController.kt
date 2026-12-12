package by.kucha.app.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import by.kucha.app.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Данные о доступном релизе. */
data class ReleaseInfo(
    val version: String,
    val apkUrl: String,
    val sizeBytes: Long,
    /** SHA-256 файла из GitHub (asset.digest), если GitHub его сообщил. */
    val sha256: String?,
    /** Изменения всех пропущенных версий: от установленной (не включая) до новой (включая). */
    val notes: List<String>,
)

/** Состояние обновления — общее для всего приложения. */
sealed interface UpdateState {
    data object Idle : UpdateState
    data class Checking(val manual: Boolean) : UpdateState
    data object UpToDate : UpdateState
    data object CheckError : UpdateState
    data class Available(val info: ReleaseInfo) : UpdateState
    data class Downloading(val info: ReleaseInfo, val read: Long, val total: Long, val speedBps: Long, val etaSec: Long) : UpdateState
    data class Ready(val info: ReleaseInfo) : UpdateState
    data class DownloadError(val info: ReleaseInfo) : UpdateState
}

/**
 * Механизм обновления (по образцу GomelBus):
 *  - проверка релизов GitHub, изменения пропущенных версий объединяются;
 *  - «Игнорировать» запоминает версию: автопроверка её больше не предлагает, ручная — предлагает;
 *  - загрузка в фоне приложения со скоростью и оставшимся временем, отмена в любой момент;
 *  - перед установкой проверяются размер, SHA-256, имя пакета и подпись (тот же ключ, что у установленного);
 *  - установка запускается только кнопкой «Установить».
 */
object UpdateController {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    @Volatile private var connection: HttpURLConnection? = null
    @Volatile private var generation = 0
    private var lastAutoCheck = 0L
    private val lock = Any()

    val installedVersion: String get() = BuildConfig.VERSION_NAME

    private fun prefs(context: Context) = context.getSharedPreferences("kucha_update", Context.MODE_PRIVATE)

    /**
     * Автопроверка при каждом запуске (каждом выходе приложения на экран).
     * Не чаще раза в 20 с — чтобы поворот экрана не запускал проверку заново —
     * и не тогда, когда окно обновления уже открыто.
     */
    fun autoCheck(context: Context) {
        val now = SystemClock.elapsedRealtime()
        if (lastAutoCheck != 0L && now - lastAutoCheck < 20_000L) return
        val s = _state.value
        if (s is UpdateState.Available || s is UpdateState.DownloadError) return
        lastAutoCheck = now
        check(context.applicationContext, manual = false, startDelayMs = 700)
    }

    fun check(context: Context, manual: Boolean, startDelayMs: Long = 0) {
        val app = context.applicationContext
        val busy = _state.value
        if (busy is UpdateState.Checking || busy is UpdateState.Downloading || busy is UpdateState.Ready) return
        checkJob?.cancel()
        checkJob = scope.launch {
            if (startDelayMs > 0) delay(startDelayMs)
            _state.value = UpdateState.Checking(manual)
            val started = SystemClock.elapsedRealtime()
            val result = runCatching { fetchRelease() }
            // «Червяк» должен успеть пробежать
            val minMs = if (manual) 1100 else 1200
            val elapsed = SystemClock.elapsedRealtime() - started
            if (elapsed < minMs) delay(minMs - elapsed)
            val info = result.getOrElse {
                _state.value = if (manual) UpdateState.CheckError else UpdateState.Idle
                return@launch
            }
            val ignored = prefs(app).getString("ignored_version", null)
            _state.value = when {
                info == null -> if (manual) UpdateState.UpToDate else UpdateState.Idle
                !manual && ignored != null && !Updater.isNewer(info.version, ignored) -> UpdateState.Idle
                else -> UpdateState.Available(info)
            }
        }
    }

    /** Сообщение «Эта версия актуальна» / «Невозможно проверить» прочитано. */
    fun clearNotice() {
        val s = _state.value
        if (s is UpdateState.UpToDate || s is UpdateState.CheckError) _state.value = UpdateState.Idle
    }

    /** «Позже»: скрыть окно, ничего не запоминая. */
    fun dismiss() {
        if (_state.value is UpdateState.Downloading) return
        _state.value = UpdateState.Idle
    }

    /** «Игнорировать»: автопроверка больше не предложит эту и более старые версии. */
    fun ignore(context: Context) {
        val s = _state.value
        if (s is UpdateState.Available) prefs(context).edit().putString("ignored_version", s.info.version).apply()
        _state.value = UpdateState.Idle
    }

    fun cancelDownload() {
        val s = _state.value as? UpdateState.Downloading ?: return
        synchronized(lock) { generation++ }
        downloadJob?.cancel()
        runCatching { connection?.disconnect() }
        _state.value = UpdateState.Available(s.info)
    }

    fun startDownload(context: Context) {
        val app = context.applicationContext
        val info = when (val s = _state.value) {
            is UpdateState.Available -> s.info
            is UpdateState.DownloadError -> s.info
            else -> return
        }
        val mine = synchronized(lock) { ++generation }
        _state.value = UpdateState.Downloading(info, 0, info.sizeBytes, 0, -1)
        downloadJob = scope.launch {
            val dir = File(app.cacheDir, "updates").apply { mkdirs() }
            val part = File(dir, "update-$mine.part")
            try {
                download(info, part, mine)
                verifyPackage(app, part)
                val target = File(dir, "Burt.apk")
                synchronized(lock) {
                    check(mine == generation) { "Отменено" }
                    target.delete()
                    check(part.renameTo(target)) { "Не удалось сохранить файл" }
                    _state.value = UpdateState.Ready(info)
                }
            } catch (e: Throwable) {
                synchronized(lock) {
                    if (mine == generation && isActive) _state.value = UpdateState.DownloadError(info)
                }
            } finally {
                part.delete()
                connection = null
            }
        }
    }

    /** Установка — только по кнопке пользователя. */
    fun install(context: Context) {
        val s = _state.value as? UpdateState.Ready ?: return
        if (!Updater.canInstall(context)) {
            Updater.openInstallPermissionSettings(context)
            return
        }
        val apk = File(File(context.cacheDir, "updates"), "Burt.apk")
        if (!apk.exists()) { _state.value = UpdateState.DownloadError(s.info); return }
        scope.launch {
            runCatching { Updater.install(context.applicationContext, apk) }
                .onFailure { _state.value = UpdateState.DownloadError(s.info) }
        }
    }

    // -----------------------------------------------------------------------------------------

    /** Новейший стабильный релиз с APK, если он новее установленного; иначе null. */
    private suspend fun fetchRelease(): ReleaseInfo? = withContext(Dispatchers.IO) {
        val repo = Updater.repo
        check(repo.contains('/')) { "Источник обновлений не указан" }
        val conn = (URL("https://api.github.com/repos/$repo/releases?per_page=50").openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "Burt-Android")
        }
        try {
            if (conn.responseCode == 404) return@withContext null
            check(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }
            val arr = JSONArray(conn.inputStream.bufferedReader().use { it.readText() })
            data class Rel(val version: String, val body: String, val apk: org.json.JSONObject?)
            val releases = (0 until arr.length()).map { arr.getJSONObject(it) }
                .filter { !it.optBoolean("draft") && !it.optBoolean("prerelease") }
                .map { r ->
                    val assets = r.optJSONArray("assets")
                    val apk = assets?.let { a ->
                        (0 until a.length()).map { a.getJSONObject(it) }
                            .firstOrNull { it.optString("name").endsWith(".apk", true) }
                    }
                    Rel(r.optString("tag_name").removePrefix("v").removePrefix("V"), r.optString("body"), apk)
                }
            val newest = releases.filter { it.apk != null }
                .maxWithOrNull { a, b -> if (Updater.isNewer(a.version, b.version)) 1 else if (a.version == b.version) 0 else -1 }
                ?: return@withContext null
            if (!Updater.isNewer(newest.version, installedVersion)) return@withContext null
            val apk = newest.apk!!
            val url = apk.optString("browser_download_url")
            check(url.startsWith("https://github.com/$repo/releases/download/")) { "Чужой адрес APK" }
            // Изменения всех версий после установленной до новой включительно, без повторов
            val notes = releases
                .filter { Updater.isNewer(it.version, installedVersion) && !Updater.isNewer(it.version, newest.version) }
                .sortedWith { a, b -> if (Updater.isNewer(a.version, b.version)) -1 else 1 }
                .flatMap { Updater.parseChanges(it.body) }
                .distinctBy { it.lowercase().trimEnd('.', ';', ' ') }
            ReleaseInfo(
                version = newest.version,
                apkUrl = url,
                sizeBytes = apk.optLong("size"),
                sha256 = apk.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"),
                notes = notes,
            )
        } finally {
            conn.disconnect()
        }
    }

    private fun download(info: ReleaseInfo, out: File, mine: Int) {
        var conn = open(info.apkUrl)
        var redirects = 0
        while (conn.responseCode in 300..399 && redirects < 5) {
            val loc = conn.getHeaderField("Location")
            conn.disconnect()
            conn = open(loc)
            redirects++
        }
        connection = conn
        check(conn.responseCode in 200..299) { "HTTP ${conn.responseCode}" }
        val total = conn.contentLengthLong.takeIf { it > 0 } ?: info.sizeBytes
        val hash = MessageDigest.getInstance("SHA-256")
        var read = 0L
        var speed = 0L
        var sampleAt = SystemClock.elapsedRealtime()
        var sampleBytes = 0L
        var publishedAt = 0L
        conn.inputStream.use { input ->
            out.outputStream().use { output ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    if (mine != generation) error("Отменено")
                    val n = input.read(buf)
                    if (n < 0) break
                    output.write(buf, 0, n)
                    hash.update(buf, 0, n)
                    read += n
                    if (total > 0) check(read <= total) { "Файл больше ожидаемого" }
                    val now = SystemClock.elapsedRealtime()
                    if (now - sampleAt >= 500) {
                        val instant = (read - sampleBytes) * 1000 / (now - sampleAt)
                        speed = if (speed == 0L) instant else (speed * 7 + instant * 3) / 10
                        sampleAt = now
                        sampleBytes = read
                    }
                    if (now - publishedAt >= 150) {
                        publishedAt = now
                        val eta = if (speed > 0 && total > 0) (total - read + speed - 1) / speed else -1
                        synchronized(lock) {
                            if (mine == generation) _state.value = UpdateState.Downloading(info, read, total, speed, eta)
                        }
                    }
                }
            }
        }
        conn.disconnect()
        check(read > 0) { "Пустой файл" }
        if (total > 0) check(read == total) { "Файл загружен не полностью" }
        val digest = hash.digest().joinToString("") { "%02x".format(it) }
        info.sha256?.let { check(digest.equals(it, true)) { "Контрольная сумма не совпала" } }
    }

    private fun open(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 15_000
        readTimeout = 20_000
        setRequestProperty("User-Agent", "Burt-Android")
    }

    /** Тот же пакет и тот же ключ подписи, что у установленного приложения. */
    @Suppress("DEPRECATION")
    private fun verifyPackage(context: Context, apk: File) {
        val pm = context.packageManager
        val flags = PackageManager.GET_SIGNING_CERTIFICATES
        val candidate = if (Build.VERSION.SDK_INT >= 33)
            pm.getPackageArchiveInfo(apk.path, PackageManager.PackageInfoFlags.of(flags.toLong()))
        else pm.getPackageArchiveInfo(apk.path, flags)
        checkNotNull(candidate) { "Файл не является приложением" }
        check(candidate.packageName == context.packageName) { "Другое приложение" }
        val installed = if (Build.VERSION.SDK_INT >= 33)
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
        else pm.getPackageInfo(context.packageName, flags)
        val old = installed.signingInfo?.apkContentsSigners.orEmpty().map { it.toCharsString() }.toSet()
        val new = candidate.signingInfo?.apkContentsSigners.orEmpty().map { it.toCharsString() }.toSet()
        check(old.isNotEmpty() && old == new) { "Другая подпись" }
    }
}
