package by.kucha.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import by.kucha.app.R
import by.kucha.app.weather.WeatherKind
import by.kucha.app.weather.WeatherRepository
import by.kucha.app.weather.precipitationLabel
import by.kucha.app.weather.temperatureLabel
import kotlinx.coroutines.delay
import java.util.Calendar

/** Время суток: 0 — утро, 1 — день, 2 — вечер, 3 — ночь (как в GomelBus). */
internal fun timeOfDaySlot(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Int = when (hour) {
    in 5..10 -> 0
    in 11..16 -> 1
    in 17..22 -> 2
    else -> 3
}

internal fun timeOfDayTitle(slot: Int) = when (slot) {
    0 -> "Утро"
    1 -> "День"
    2 -> "Вечер"
    else -> "Ночь"
}

internal fun timeOfDayIcon(slot: Int) = when (slot) {
    0 -> R.drawable.ic_tod_morning
    1 -> R.drawable.ic_tod_day
    2 -> R.drawable.ic_tod_evening
    else -> R.drawable.ic_tod_night
}

internal fun precipitationIcon(kind: WeatherKind): Int? = when (kind) {
    WeatherKind.RAIN -> R.drawable.ic_precip_rain
    WeatherKind.SNOW -> R.drawable.ic_precip_snow
    WeatherKind.SLEET -> R.drawable.ic_precip_sleet
    WeatherKind.STORM -> R.drawable.ic_precip_storm
    else -> null
}

/**
 * Время суток и погода в шапке (слева): «ВЕЧЕР» + значок, под ним температура воздуха и осадки.
 * Время суток пересчитывается каждую минуту; погода — из [WeatherRepository] (Open-Meteo, Гомель).
 * Если данных о погоде нет или они устарели, показывается только время суток.
 */
@Composable
fun DayWeather(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val weather by remember(context) { WeatherRepository.get(context) }.state.collectAsState()
    var slot by remember { mutableIntStateOf(timeOfDaySlot()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            slot = timeOfDaySlot()
        }
    }
    val current = weather.current
    val title = timeOfDayTitle(slot)
    val line = current?.let { c -> listOfNotNull(c.temperatureLabel(), c.precipitationLabel()).joinToString(" · ") }
    val color = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier.clearAndSetSemantics { contentDescription = listOfNotNull(title, line).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedContent(slot, transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(400)) }, label = "todIcon") {
            Icon(painterResource(timeOfDayIcon(it)), contentDescription = null, tint = color, modifier = Modifier.size(30.dp))
        }
        Column {
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 16.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Light,
                color = color,
                maxLines = 1,
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = line != null,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                AnimatedContent(line.orEmpty() to current?.kind, transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) }, label = "wLine") { (text, kind) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        kind?.let { precipitationIcon(it) }?.let {
                            Icon(painterResource(it), contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text,
                            style = MaterialTheme.typography.labelMedium,
                            color = color,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
