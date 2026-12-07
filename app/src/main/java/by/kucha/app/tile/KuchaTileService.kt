package by.kucha.app.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import by.kucha.app.MainActivity
import by.kucha.app.R
import by.kucha.app.data.KuchaStore
import by.kucha.app.data.fmt

/**
 * Плитка «Бурт» в шторке (панели быстрых настроек / «Ярлыки приложений»).
 * Нажатие открывает приложение, а подпись показывает общий итог по всем буртам.
 */
class KuchaTileService : TileService() {

    override fun onTileAdded() {
        super.onTileAdded()
        setAdded(this, true)
        refresh()
    }

    override fun onTileRemoved() {
        super.onTileRemoved()
        setAdded(this, false)
    }

    override fun onStartListening() {
        super.onStartListening()
        setAdded(this, true)
        refresh()
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val total = runCatching { KuchaStore(applicationContext).piles.sumOf { it.totalTons } }.getOrDefault(0.0)
        tile.label = getString(R.string.app_name)
        tile.subtitle = "Всего ${fmt(total)} т"
        tile.contentDescription = "Бурт, всего ${fmt(total)} тонн"
        tile.icon = Icon.createWithResource(this, R.drawable.ic_tile)
        // Подсвечиваем плитку только пока приложение открыто
        tile.state = if (appVisible) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val open = {
            if (Build.VERSION.SDK_INT >= 34) {
                val pi = PendingIntent.getActivity(
                    this, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                startActivityAndCollapse(pi)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        }
        // На заблокированном экране сначала просим разблокировать
        if (isLocked) unlockAndRun(open) else open()
    }

    companion object {
        private const val PREFS = "kucha_tile"

        /** Приложение сейчас на экране (меняет MainActivity в onStart/onStop). */
        @Volatile
        var appVisible: Boolean = false
        private const val KEY_ADDED = "added"

        fun isAdded(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ADDED, false)

        fun setAdded(context: Context, added: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ADDED, added).apply()
        }

        /** Обновить подпись плитки (например, после изменения буртов). */
        fun requestRefresh(context: Context) {
            runCatching {
                requestListeningState(context, android.content.ComponentName(context, KuchaTileService::class.java))
            }
        }
    }
}
