package by.kucha.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import by.kucha.app.data.KuchaStore
import by.kucha.app.ui.KuchaApp
import by.kucha.app.ui.theme.KuchaTheme

class MainActivity : ComponentActivity() {
    private val store by lazy { KuchaStore(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KuchaTheme {
                KuchaApp(store)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Обновить итог на плитке в шторке
        by.kucha.app.tile.KuchaTileService.requestRefresh(this)
    }
}
