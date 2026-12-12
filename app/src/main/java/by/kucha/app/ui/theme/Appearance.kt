package by.kucha.app.ui.theme

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Тема приложения: как в системе, светлая, тёмная или AMOLED (чистый чёрный). */
enum class AppThemeMode(val title: String, val description: String) {
    SYSTEM("Системная", "Следует системной светлой или тёмной теме."),
    LIGHT("Светлая", "Светлый фон и мягкие акценты."),
    DARK("Тёмная", "Тёмный фон без полностью чёрной подложки."),
    AMOLED("AMOLED", "Чистый чёрный фон — экономит заряд на OLED-экранах."),
}

/** Хранилище выбранной темы (общая для всего процесса). */
class AppearanceStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(
        runCatching { AppThemeMode.valueOf(prefs.getString("mode", null) ?: "SYSTEM") }.getOrDefault(AppThemeMode.SYSTEM)
    )
    val mode: StateFlow<AppThemeMode> = mutable.asStateFlow()

    fun select(mode: AppThemeMode) {
        prefs.edit().putString("mode", mode.name).apply()
        mutable.value = mode
    }

    companion object {
        @Volatile private var instance: AppearanceStore? = null
        fun get(context: Context): AppearanceStore = instance ?: synchronized(this) {
            instance ?: AppearanceStore(context).also { instance = it }
        }
    }
}

fun AppThemeMode.isDark(systemDark: Boolean): Boolean = when (this) {
    AppThemeMode.SYSTEM -> systemDark
    AppThemeMode.LIGHT -> false
    AppThemeMode.DARK, AppThemeMode.AMOLED -> true
}

/** AMOLED: фон и панели — чистый чёрный, карточки — едва заметный серый, акценты из Material You. */
internal fun amoledColors(base: ColorScheme) = base.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0B0B0C),
    surfaceContainer = Color.Black,
    surfaceContainerHigh = Color(0xFF17171A),
    surfaceContainerHighest = Color(0xFF222226),
)
