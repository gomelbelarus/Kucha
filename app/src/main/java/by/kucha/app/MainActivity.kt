package by.kucha.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import by.kucha.app.data.KuchaStore
import by.kucha.app.tile.KuchaTileService
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import by.kucha.app.ui.KuchaApp
import by.kucha.app.update.UpdateController
import by.kucha.app.ui.Onboarding
import by.kucha.app.ui.OnboardingScreen
import by.kucha.app.ui.UpdateSheetHost
import by.kucha.app.ui.theme.KuchaTheme
import by.kucha.app.ui.theme.LocalAppDark
import by.kucha.app.weather.WeatherEffectsLayer
import by.kucha.app.weather.WeatherRuntime
import android.graphics.Color
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier

// Полупрозрачные подложки навигации, как у enableEdgeToEdge() по умолчанию
private val LIGHT_SCRIM = Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DARK_SCRIM = Color.argb(0x80, 0x1b, 0x1b, 0x1b)

class MainActivity : ComponentActivity() {
    private val store by lazy { KuchaStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KuchaTheme {
                // Строка состояния и навигации — под выбранную тему (а не только под системную)
                val dark = LocalAppDark.current
                DisposableEffect(dark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                        navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
                    )
                    onDispose {}
                }
                // Погода обновляется, пока приложение на экране
                WeatherRuntime()
                // При первом запуске — живые слайды о функциях, затем основной экран
                var onboarding by rememberSaveable { mutableStateOf(Onboarding.shouldShow(this)) }
                AnimatedContent(
                    targetState = onboarding,
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut() },
                    label = "onboarding",
                ) { show ->
                    if (show) OnboardingScreen(onDone = { Onboarding.markDone(this@MainActivity); onboarding = false })
                    else Box(Modifier.fillMaxSize()) {
                        KuchaApp(store)
                        // Погодные эффекты — декоративный слой поверх, касания проходят насквозь
                        WeatherEffectsLayer(Modifier.fillMaxSize())
                        // Окно обновления (нижняя шторка) — поверх всего приложения
                        UpdateSheetHost()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Проверка новой версии при каждом запуске / возврате в приложение
        UpdateController.autoCheck(this)
        // Плитка в шторке подсвечивается, пока приложение открыто
        KuchaTileService.appVisible = true
        KuchaTileService.requestRefresh(this)
    }

    override fun onStop() {
        super.onStop()
        // Погасить плитку и обновить итог на ней
        KuchaTileService.appVisible = false
        KuchaTileService.requestRefresh(this)
    }
}
