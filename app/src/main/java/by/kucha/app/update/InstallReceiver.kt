package by.kucha.app.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import kotlinx.coroutines.runBlocking

/** Получает статус установки обновления от PackageInstaller. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                confirm?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit // приложение перезапустится в новой версии
            else -> {
                val msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
                val attempt = intent.getIntExtra(Updater.EXTRA_ATTEMPT, 0)
                // HyperOS / MIUI: «INSTALL_FAILED_ABORTED: Permission denied» — прошивка не пустила установку
                // ещё до окна подтверждения. Это не отмена пользователем: пробуем дальше сами.
                val refused = msg.contains("Permission denied", ignoreCase = true)
                val apk = Updater.downloadedApk(context)
                if (refused && apk.exists()) {
                    Updater.markSilentRefused(context)
                    val app = context.applicationContext
                    val pending = goAsync()
                    Thread {
                        try {
                            if (attempt == 0) {
                                // повтор с обычным системным окном «Установить»
                                runCatching { runBlocking { Updater.install(app, apk, attempt = 1) } }
                                    .onFailure { Updater.openSystemInstaller(app, apk) }
                            } else {
                                // и это не пустили — отдаём файл системному установщику
                                Updater.openSystemInstaller(app, apk)
                            }
                        } catch (t: Throwable) {
                            toast(app, "Обновление не установлено: ${t.message ?: msg}")
                        } finally {
                            pending.finish()
                        }
                    }.start()
                    return
                }
                val text = when {
                    status == PackageInstaller.STATUS_FAILURE_ABORTED && !refused -> "Установка обновления отменена"
                    msg.isNotEmpty() -> "Обновление не установлено: $msg"
                    else -> "Обновление не установлено"
                }
                toast(context, text)
            }
        }
    }

    private fun toast(context: Context, text: String) {
        Handler(Looper.getMainLooper()).post { Toast.makeText(context.applicationContext, text, Toast.LENGTH_LONG).show() }
    }
}
