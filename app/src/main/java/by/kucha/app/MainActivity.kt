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
import by.kucha.app.ui.Onboarding
import by.kucha.app.ui.OnboardingScreen
import by.kucha.app.ui.UpdateSheetHost
import by.kucha.app.ui.theme.KuchaTheme

class MainActivity : ComponentActivity() {
    private val store by lazy { KuchaStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KuchaTheme {
                // При первом запуске — живые слайды о функциях, затем основной экран
                var onboarding by rememberSaveable { mutableStateOf(Onboarding.shouldShow(this)) }
                AnimatedContent(
                    targetState = onboarding,
                    transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith fadeOut() },
                    label = "onboarding",
                ) { show ->
                    if (show) OnboardingScreen(onDone = { Onboarding.markDone(this@MainActivity); onboarding = false })
                    else {
                        KuchaApp(store)
                        // Окно обновления (нижняя шторка) — поверх всего приложения
                        UpdateSheetHost()
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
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
