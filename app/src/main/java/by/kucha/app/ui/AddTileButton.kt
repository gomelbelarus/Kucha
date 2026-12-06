package by.kucha.app.ui

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import by.kucha.app.R
import by.kucha.app.tile.KuchaTileService

/**
 * Кнопка «Добавить плитку в шторку» (Android 13+): показывает системный диалог
 * добавления плитки «Бурт» в быстрые настройки. Пропадает, когда плитка уже добавлена.
 */
@Composable
fun AddTileButton(modifier: Modifier = Modifier) {
    if (Build.VERSION.SDK_INT < 33 || LocalInspectionMode.current) return
    val context = LocalContext.current
    val haptics = rememberHaptics()
    var visible by remember { mutableStateOf(!KuchaTileService.isAdded(context)) }

    AnimatedVisibility(visible, modifier, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
        FilledTonalIconButton(
            onClick = {
                haptics.tap()
                val hint = "Откройте шторку → «Изменить» и перетащите плитку «Бурт»"
                runCatching {
                    val sbm = context.getSystemService(StatusBarManager::class.java)
                    sbm.requestAddTileService(
                        ComponentName(context, KuchaTileService::class.java),
                        context.getString(R.string.app_name),
                        Icon.createWithResource(context, R.drawable.ic_tile),
                        ContextCompat.getMainExecutor(context),
                    ) { result ->
                        when (result) {
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED,
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                                haptics.confirm()
                                KuchaTileService.setAdded(context, true)
                                visible = false
                                if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED) {
                                    Toast.makeText(context, "Плитка «Бурт» уже в шторке", Toast.LENGTH_SHORT).show()
                                }
                            }
                            StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED -> Unit
                            else -> Toast.makeText(context, hint, Toast.LENGTH_LONG).show()
                        }
                    }
                }.onFailure { Toast.makeText(context, hint, Toast.LENGTH_LONG).show() }
            },
            shapes = IconButtonDefaults.shapes(),
            modifier = Modifier
                .padding(end = 8.dp)
                .size(40.dp)
                .semantics { contentDescription = "Добавить плитку в шторку" },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_tile), contentDescription = null, modifier = Modifier.size(22.dp))
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 5.dp, y = (-5).dp)
                        .size(13.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(11.dp))
                }
            }
        }
    }
}
